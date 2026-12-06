package com.github.tartaricacid.touhoulittlemaid.compat.extracontainer.curios;

import com.github.tartaricacid.touhoulittlemaid.api.event.InteractMaidEvent;
import com.github.tartaricacid.touhoulittlemaid.compat.extracontainer.ExtraContainerManager;
import com.github.tartaricacid.touhoulittlemaid.entity.passive.EntityMaid;
import eu.pb4.trinkets.api.TrinketSlotAccess;
import eu.pb4.trinkets.api.TrinketsApi;
import net.minecraft.util.Prediction;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

/**
 * 女仆的饰品栏在当前移植里没有可打开的界面（CuriosContainer 被注释掉了），
 * 于是士力架/精妙背包这类“装备后当额外容器”的背包根本没有入口。
 * 这里补一条最小交互：非潜行状态拿着外部背包右击自己的女仆，装进 chest/back 槽，
 * 槽里原有的物品还给玩家（玩家背包满了就掉落）。潜行右击留给各背包自己的交互。
 */
public final class ExtraContainerEquipInteract {
    public static final String BACK_SLOT = "chest/back";

    private ExtraContainerEquipInteract() {
    }

    public static void onInteractMaid(InteractMaidEvent event) {
        Player player = event.getPlayer();
        EntityMaid maid = event.getMaid();
        ItemStack stack = event.getStack();
        if (player.isShiftKeyDown() || !maid.isOwnedBy(player)) {
            return;
        }
        if (!ExtraContainerManager.isAnyBackpack(stack)) {
            return;
        }
        TrinketSlotAccess slot = TrinketsApi.getAttachment(maid).getSlotAccess(BACK_SLOT, 0);
        if (slot == null || !slot.isValid()) {
            return;
        }
        // 客户端只做镜像判断，不碰物品与经验，免得和服务端抢着改
        if (player.level().isClientSide()) {
            event.setCanceled(true);
            return;
        }
        ItemStack old = slot.get();
        ItemStack toEquip = stack.copyWithCount(1);
        if (!slot.set(toEquip)) {
            return;
        }
        // 创造模式也扣掉手持的这一格：否则“换背包”会变成复制——
        // 新手上的背包不消失，旧背包又被 placeItemBackInInventory 还回来。
        stack.shrink(1);
        if (!old.isEmpty()) {
            player.getInventory().placeItemBackInInventory(old, Prediction.SERVER_ONLY);
        }
        event.setCanceled(true);
    }
}
