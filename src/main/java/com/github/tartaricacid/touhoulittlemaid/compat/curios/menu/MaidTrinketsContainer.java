package com.github.tartaricacid.touhoulittlemaid.compat.curios.menu;

import com.github.tartaricacid.touhoulittlemaid.compat.curios.CuriosCompat;
import com.github.tartaricacid.touhoulittlemaid.entity.passive.EntityMaid;
import com.github.tartaricacid.touhoulittlemaid.inventory.container.MaidMainContainer;
import eu.pb4.trinkets.api.TrinketAttachment;
import eu.pb4.trinkets.api.TrinketInventory;
import eu.pb4.trinkets.api.TrinketSlotAccess;
import eu.pb4.trinkets.api.TrinketsApi;
import eu.pb4.trinkets.api.event.TrinketEquipmentChangedCallback;
import net.fabricmc.fabric.api.menu.v1.ExtendedMenuProvider;
import net.fabricmc.fabric.api.menu.v1.ExtendedMenuType;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/**
 * 女仆 Trinkets 饰品页。Curios 在 Fabric 侧的等价物是 Trinkets，
 * 槽位数据来自 data/trinkets/entities/touhou_little_maid.json。
 * 这里不照搬 NeoForge 那套分页容器：默认只定义 12 个槽位，一页足够；
 * 万一数据包把槽位加超过 36 个，多余部分直接不显示（不挤到玩家背包上）。
 */
public class MaidTrinketsContainer extends MaidMainContainer {
    public static final MenuType<MaidTrinketsContainer> TYPE =
            new ExtendedMenuType<>(MaidTrinketsContainer::new, ByteBufCodecs.INT);

    private static final int SLOTS_PER_ROW = 6;
    private static final int MAX_SLOTS = 36;
    private static final int SLOT_X = 143;
    private static final int SLOT_Y = 37;

    private int trinketSlotCount;

    public MaidTrinketsContainer(int id, Inventory inventory, int entityId) {
        super(TYPE, id, inventory, entityId);
        if (maid == null || !CuriosCompat.isLoadedOrEnable()) {
            return;
        }

        TrinketAttachment attachment = TrinketsApi.getAttachment(maid);
        List<TrinketInventory> inventories = new ArrayList<>(attachment.getInventories().values());
        // 客户端和服务端都必须按同一顺序枚举，否则槽位索引会错位。
        inventories.sort(Comparator
                .comparing((TrinketInventory inv) -> inv.slotType().group())
                .thenComparingInt(inv -> inv.slotType().order())
                .thenComparing(inv -> inv.slotType().getId()));

        int displayIndex = 0;
        for (TrinketInventory trinketInventory : inventories) {
            for (int i = 0; i < trinketInventory.getContainerSize() && displayIndex < MAX_SLOTS; i++) {
                if (!trinketInventory.isVisible(i)) {
                    continue;
                }
                int x = SLOT_X + (displayIndex % SLOTS_PER_ROW) * 18;
                int y = SLOT_Y + (displayIndex / SLOTS_PER_ROW) * 18;
                this.addSlot(new TrinketSlot(maid, trinketInventory, i, x, y));
                displayIndex++;
            }
        }
        this.trinketSlotCount = displayIndex;
    }

    @Override
    protected void addMainDefaultInv() {
        // 饰品页不显示女仆的工作背包，给饰品槽腾位置
    }

    @Override
    protected void addBackpackInv(Inventory inventory) {
        // 同上，顺序由父类构造函数决定，这里留空
    }

    public int getTrinketSlotCount() {
        return trinketSlotCount;
    }

    public static ExtendedMenuProvider<Integer> create(EntityMaid maid) {
        return new ExtendedMenuProvider<>() {
            @Override
            public boolean shouldCloseCurrentScreen() {
                return false;
            }

            @Override
            public Integer getScreenOpeningData(ServerPlayer player) {
                return maid.getId();
            }

            @Override
            public Component getDisplayName() {
                return Component.translatable("gui.touhou_little_maid.trinkets");
            }

            @Override
            public AbstractContainerMenu createMenu(int id, Inventory inventory, Player player) {
                return new MaidTrinketsContainer(id, inventory, maid.getId());
            }
        };
    }

    public static class TrinketSlot extends Slot {
        private final EntityMaid maid;
        private final TrinketInventory inventory;
        private final int index;

        public TrinketSlot(EntityMaid maid, TrinketInventory inventory, int index, int x, int y) {
            super(inventory, index, x, y, Slot.Section.EQUIPMENT);
            this.maid = maid;
            this.inventory = inventory;
            this.index = index;
        }

        @Override
        public boolean mayPlace(ItemStack stack) {
            TrinketSlotAccess access = inventory.getSlotAccess(index);
            return access != null && access.isValid()
                    && inventory.slotType().validatorCheck(stack, access, maid);
        }

        @Override
        public int getMaxStackSize() {
            return inventory.getMaxStackSize();
        }

        @Override
        public Identifier getNoItemIcon() {
            // 空槽时画 Trinkets 的槽位图标（戒指/项链/背包…），不然只有底板没有图案
            return inventory.slotType().icon();
        }

        @Override
        public void set(ItemStack stack) {
            ItemStack old = this.getItem();
            super.set(stack);
            // TrinketInventory#setItem 本身不触发装备变化事件；精妙背包/旅行者背包
            // 的容器缓存靠这个事件更新，所以这里手动补一次（只服务端做）。
            if (!maid.level().isClientSide() && !ItemStack.matches(old, stack)) {
                TrinketSlotAccess access = inventory.getSlotAccess(index);
                if (access != null) {
                    TrinketEquipmentChangedCallback.EVENT.invoker()
                            .onEquipmentChanged(old, stack, access, maid);
                }
            }
        }
    }
}
