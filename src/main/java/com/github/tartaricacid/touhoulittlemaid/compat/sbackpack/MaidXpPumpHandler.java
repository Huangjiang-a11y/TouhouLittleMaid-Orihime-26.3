package com.github.tartaricacid.touhoulittlemaid.compat.sbackpack;

import com.github.tartaricacid.touhoulittlemaid.api.event.MaidTickEvent;
import com.github.tartaricacid.touhoulittlemaid.entity.passive.EntityMaid;
import eu.pb4.trinkets.api.TrinketsApi;
import net.fabricmc.fabric.api.transfer.v1.transaction.Transaction;
import net.minecraft.world.item.ItemStack;
import net.p3pp3rf1y.sophisticatedbackpacks.backpack.wrapper.BackpackWrapper;
import net.p3pp3rf1y.sophisticatedbackpacks.backpack.wrapper.IBackpackWrapper;
import net.p3pp3rf1y.sophisticatedcore.init.ModFluids;
import net.p3pp3rf1y.sophisticatedcore.upgrades.xppump.XpPumpUpgradeItem;
import net.p3pp3rf1y.sophisticatedcore.util.XpHelper;

/**
 * 女仆饰品栏里的精妙背包自动经验泵。
 * <p>
 * 原版精妙背包的 XP 泵只在背包的持有者是 {@code Player} 时才会 tick
 * （{@code BackpackItem#inventoryTick} 对非玩家直接 return），女仆穿在
 * Trinkets 槽里时永远走不到抽取逻辑，所以只能由 TLM 替它驱动。
 */
public final class MaidXpPumpHandler {
    /**
     * 和精妙核心 XP 泵自己的冷却对齐：5 tick 一次。这里放慢到 20 tick（1 秒），
     * 够快又不会每 tick 扫升级列表。
     */
    private static final int INTERVAL = 20;

    private MaidXpPumpHandler() {
    }

    public static void onMaidTick(MaidTickEvent event) {
        EntityMaid maid = event.getMaid();
        if (maid.level().isClientSide() || maid.tickCount % INTERVAL != 0) {
            return;
        }
        int maidXp = maid.getExperience();
        if (maidXp <= 0) {
            return;
        }
        ItemStack backpackStack = findBackpack(maid);
        if (backpackStack.isEmpty()) {
            return;
        }
        IBackpackWrapper backpack = BackpackWrapper.fromStack(backpackStack);
        if (!backpack.getUpgradeHandler().hasUpgrade(XpPumpUpgradeItem.TYPE)) {
            return;
        }
        backpack.getFluidHandler().ifPresent(fluid -> {
            long count = XpHelper.experienceToLiquid(maidXp);
            try (Transaction tx = Transaction.openOuter()) {
                long filled = fluid.insert(ModFluids.EXPERIENCE_TAG, count, ModFluids.XP_STILL.get(), tx, false);
                if (filled <= 0) {
                    return;
                }
                // 液体量换算回经验点；偶尔不足 0.5 点，至少扣 1 点避免卡住
                int moved = Math.max(1, Math.round(XpHelper.liquidToExperience(filled)));
                maid.setExperience(Math.max(0, maidXp - moved));
                tx.commit();
            }
        });
    }

    private static ItemStack findBackpack(EntityMaid maid) {
        for (var access : TrinketsApi.getAttachment(maid).allEquipped(false)) {
            ItemStack stack = access.get();
            if (SBackpackCompat.isBackpack(stack)) {
                return stack;
            }
        }
        return ItemStack.EMPTY;
    }
}
