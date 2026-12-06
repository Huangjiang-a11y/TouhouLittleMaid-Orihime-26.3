package com.github.tartaricacid.touhoulittlemaid.compat.sbackpack.curios;

import com.github.tartaricacid.touhoulittlemaid.compat.extracontainer.curios.CuriosSlotRef;
import com.github.tartaricacid.touhoulittlemaid.compat.sbackpack.SBackpackCompat;
import com.github.tartaricacid.touhoulittlemaid.entity.passive.EntityMaid;
import net.minecraft.world.item.ItemStack;
import net.p3pp3rf1y.sophisticatedbackpacks.backpack.wrapper.BackpackWrapper;
import net.p3pp3rf1y.sophisticatedcore.inventory.ITrackedContentsItemHandler;
import net.p3pp3rf1y.sophisticatedcore.inventory.ItemStackKey;
import net.p3pp3rf1y.sophisticatedcore.util.InventoryHelper;

import java.util.Set;
import java.util.function.Predicate;

/**
 * 把女仆饰品栏（Trinkets 的 back 槽）里的精妙背包当作额外容器。
 * <p>
 * 上游用的是 NeoForge 的 {@code IItemHandler} + {@code ItemHandlerHelper.insertItemStacked}；
 * Fabric 续作的背包库存是 {@code ITrackedContentsItemHandler}（Fabric Transfer API 的
 * {@code SlottedStackStorage}），所以插入/取出改走 Sophisticated Core 自带的
 * {@link InventoryHelper}，语义与上游一致。
 */
public class SBackpackSlotRef extends CuriosSlotRef {
    public SBackpackSlotRef(String slotType, int slotIndex) {
        super(slotType, slotIndex);
    }

    public ItemStack getBackpackStack(EntityMaid maid) {
        ItemStack stack = getCuriosStack(maid);
        return SBackpackCompat.isBackpack(stack) ? stack : ItemStack.EMPTY;
    }

    @Override
    public boolean containing(EntityMaid maid, ItemStack itemToCheck) {
        ItemStack backpackStack = getBackpackStack(maid);
        if (backpackStack.isEmpty()) {
            return false;
        }
        ITrackedContentsItemHandler inv = BackpackWrapper.fromStack(backpackStack).getInventoryForUpgradeProcessing();
        Set<ItemStackKey> trackedStacks = inv.getTrackedStacks();
        return trackedStacks.stream()
                .anyMatch(key -> ItemStack.isSameItemSameComponents(key.getStack(), itemToCheck));
    }

    @Override
    public ItemStack insert(EntityMaid maid, ItemStack itemStack, boolean simulate) {
        ItemStack backpackStack = getBackpackStack(maid);
        if (backpackStack.isEmpty()) {
            return itemStack;
        }
        ITrackedContentsItemHandler inv = BackpackWrapper.fromStack(backpackStack).getInventoryForUpgradeProcessing();
        return InventoryHelper.insertIntoInventory(itemStack, inv, simulate);
    }

    @Override
    public ItemStack extract(EntityMaid maid, Predicate<ItemStack> filter, int maxCount) {
        ItemStack backpackStack = getBackpackStack(maid);
        if (backpackStack.isEmpty()) {
            return ItemStack.EMPTY;
        }
        ITrackedContentsItemHandler inv = BackpackWrapper.fromStack(backpackStack).getInventoryForUpgradeProcessing();
        // 上游约定 maxCount == -1 表示不限量；Core 的 extractFromInventory 把 maxCount 当上限值比较，
        // 直接传 -1 会一次也取不出来，所以这里换成 Integer.MAX_VALUE
        int limit = maxCount < 0 ? Integer.MAX_VALUE : maxCount;
        return InventoryHelper.extractFromInventory(filter, limit, inv, false);
    }
}
