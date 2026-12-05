package com.github.tartaricacid.touhoulittlemaid.api.task;

import com.github.tartaricacid.touhoulittlemaid.entity.passive.EntityMaid;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.behavior.BehaviorUtils;
import net.minecraft.world.entity.ai.memory.MemoryModuleType;
import net.minecraft.world.entity.ai.targeting.TargetingConditions;
import net.neoforged.neoforge.common.ModConfigSpec;

import java.util.List;
import java.util.Optional;

public interface IRangedAttackTask extends IAttackTask {
    /**
     * 可见性校验工具，来自于 Sensor
     */
    TargetingConditions TARGET_CONDITIONS = TargetingConditions.forCombat();

    /**
     * 寻找第一个可见目标，使用独立的方法，区别于 IAttackTask
     * <p>
     * 距离判据与保目标（farAway）共用 IAttackTask#isTargetTooFar：之前这里完全不判距离，
     * 只看传感器给的范围，锁定后下一 tick 又因为"太远"被 StopAttackingIfTargetInvalid 清掉，
     * 和近战是同一类抖动。
     *
     * @param maid 女仆
     * @return 第一个可视对象
     */
    static Optional<? extends LivingEntity> findFirstValidAttackTarget(EntityMaid maid) {
        // 先检查刚攻击女仆自己的对象（报复优先）
        Optional<? extends LivingEntity> revenge = IAttackTask.findRevengeTarget(maid);
        if (revenge.isPresent()) {
            return revenge;
        }
        // 再检查记忆中的可见对象
        var memory = maid.getBrain().getMemory(MemoryModuleType.NEAREST_LIVING_ENTITIES);
        if (memory.isEmpty()) {
            return Optional.empty();
        }
        // 首先尝试寻找不在岩浆中的目标
        for (LivingEntity e : memory.get()) {
            if (maid.canAttack(e) && maid.canSee(e) && !e.isInLava() && !IAttackTask.isTargetTooFar(maid, e)) {
                return Optional.of(e);
            }
        }
        // 如果未找到则尝试任何目标（包括岩浆中的）
        for (LivingEntity e : memory.get()) {
            if (maid.canAttack(e) && maid.canSee(e) && !IAttackTask.isTargetTooFar(maid, e)) {
                return Optional.of(e);
            }
        }
        return Optional.empty();
    }

    /**
     * 依据配置文件和 TargetingConditions 来检验攻击目标是否符合条件
     *
     * @param maid        女仆
     * @param target      女仆将要攻击的对象
     * @param configRange 相关距离的配置文件
     * @return 能够攻击
     */
    static boolean targetConditionsTest(EntityMaid maid, LivingEntity target, ModConfigSpec.IntValue configRange) {
        TARGET_CONDITIONS.range(configRange.get());
        if (maid.level() instanceof ServerLevel serverLevel) {
            return TARGET_CONDITIONS.test(serverLevel, maid, target);
        }
        return false;
    }

    /**
     * 执行射击动作
     *
     * @param shooter        射击者
     * @param target         射击目标
     * @param distanceFactor 距离因素，即弓箭的蓄力值
     */
    void performRangedAttack(EntityMaid shooter, LivingEntity target, float distanceFactor);

    /**
     * 女仆是否能看到敌人
     * <p>
     * 因为原版默认的攻击识别范围是固定死的 16 格，但是一些远程武器我们希望获得超视距打击
     * 通过修改此处来获得更远的攻击距离
     *
     * @param maid   女仆
     * @param target 攻击目标
     * @return 是否在可视范围内
     */
    default boolean canSee(EntityMaid maid, LivingEntity target) {
        return BehaviorUtils.canSee(maid, target);
    }
}
