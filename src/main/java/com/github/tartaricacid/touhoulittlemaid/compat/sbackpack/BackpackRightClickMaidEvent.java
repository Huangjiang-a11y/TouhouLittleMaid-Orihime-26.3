package com.github.tartaricacid.touhoulittlemaid.compat.sbackpack;

import com.github.tartaricacid.touhoulittlemaid.api.event.InteractMaidEvent;
import com.github.tartaricacid.touhoulittlemaid.entity.passive.EntityMaid;
import net.fabricmc.fabric.api.transfer.v1.transaction.Transaction;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.p3pp3rf1y.sophisticatedbackpacks.backpack.BackpackItem;
import net.p3pp3rf1y.sophisticatedbackpacks.backpack.wrapper.BackpackWrapper;
import net.p3pp3rf1y.sophisticatedbackpacks.backpack.wrapper.IBackpackWrapper;
import net.p3pp3rf1y.sophisticatedcore.init.ModFluids;
import net.p3pp3rf1y.sophisticatedcore.util.XpHelper;

/**
 * 潜行 + 手持精妙背包右击女仆：把她身上的经验抽进背包的 XP 泵（需要同时装经验泵与储罐升级）。
 * <p>
 * 迁移到 Fabric 的两处：事件从 NeoForge 总线改成 {@link InteractMaidEvent}；流体从
 * NeoForge 的 {@code IFluidHandler} 改成 Fabric Transfer API + Sophisticated Core 的
 * {@code IStorageFluidHandler}，事务用 {@code Transaction.openOuter()}，失败不提交即回滚。
 * <p>
 * 与上游的写法差异：上游先 simulate 再扣经验，这里改成实际插入后按真实注入量扣经验，
 * 避免储罐容量不足时经验被凭空扣掉。
 */
public final class BackpackRightClickMaidEvent {
    private BackpackRightClickMaidEvent() {
    }

    public static void onClickMaid(InteractMaidEvent event) {
        Player player = event.getPlayer();
        EntityMaid maid = event.getMaid();
        ItemStack stack = event.getStack();
        if (!player.isShiftKeyDown() || !(stack.getItem() instanceof BackpackItem)) {
            return;
        }
        int maidXp = maid.getExperience();
        if (maidXp <= 0) {
            return;
        }
        IBackpackWrapper backpack = BackpackWrapper.fromStack(stack);
        // 不再硬性检查升级项：只要背包确实有流体处理器（经验泵 + 储罐）就尝试注入。
        // 之前 hasUpgrade(TankUpgradeItem.TYPE) 在某些储罐变体/升级组合下会误判，
        // 直接导致经验泵右键完全没反应。
        // 客户端只做“这次交互由我吞掉”的镜像判断，不碰物品与经验
        if (player.level().isClientSide()) {
            if (backpack.getFluidHandler().isPresent()) {
                event.setCanceled(true);
            }
            return;
        }
        backpack.getFluidHandler().ifPresent(fluid -> {
            long count = XpHelper.experienceToLiquid(maidXp);
            try (Transaction tx = Transaction.openOuter()) {
                long filled = fluid.insert(ModFluids.EXPERIENCE_TAG, count, ModFluids.XP_STILL.get(), tx, false);
                if (filled < count) {
                    // 之前是“能装多少装多少”，结果女仆身上剩一截、背包里装一截，
                    // 看起来就是经验被分到两个地方。这里改成全有或全无：装不下就不动，
                    // 攒够空间再来一次。
                    long canStore = Math.round(XpHelper.liquidToExperience(filled));
                    player.displayClientMessage(Component.translatable(
                            "message.touhou_little_maid.xp_pump.not_enough_space", canStore), true);
                    event.setCanceled(true);
                    return;
                }
                maid.setExperience(0);
                tx.commit();
                player.displayClientMessage(Component.translatable(
                        "message.touhou_little_maid.xp_pump.extracted", maidXp), true);
                // 罐满/成功都把这次右击吞掉，避免退化成打开女仆界面
                event.setCanceled(true);
            }
        });
    }
}
