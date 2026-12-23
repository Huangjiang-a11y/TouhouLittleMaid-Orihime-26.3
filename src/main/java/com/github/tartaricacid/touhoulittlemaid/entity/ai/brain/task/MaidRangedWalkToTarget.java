package com.github.tartaricacid.touhoulittlemaid.entity.ai.brain.task;

import com.github.tartaricacid.touhoulittlemaid.util.MathUtil;
import com.github.tartaricacid.touhoulittlemaid.entity.passive.EntityMaid;
import com.mojang.datafixers.kinds.IdF;
import com.mojang.datafixers.kinds.OptionalBox;
import net.minecraft.core.BlockPos;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.behavior.BehaviorControl;
import net.minecraft.world.entity.ai.behavior.EntityTracker;
import net.minecraft.world.entity.ai.behavior.PositionTracker;
import net.minecraft.world.entity.ai.behavior.declarative.BehaviorBuilder;
import net.minecraft.world.entity.ai.behavior.declarative.MemoryAccessor;
import net.minecraft.world.entity.ai.behavior.declarative.Trigger;
import net.minecraft.world.entity.ai.memory.MemoryModuleType;
import net.minecraft.world.entity.ai.memory.NearestVisibleLivingEntities;
import net.minecraft.world.entity.ai.memory.WalkTarget;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.NotNull;

import java.util.function.Function;

/**
 * 修改了原版的走向攻击目标的 AI，现在能够依据超远视距和 home 范围进行行走判断
 * <p>
 * 主要用于远程射击，近战的还是请走 SetWalkTargetFromAttackTargetIfTargetOutOfReach
 */
public class MaidRangedWalkToTarget {
    /**
     * 远程武器没有长矛那种硬性最小距离，但贴脸时弹道/走位都会很难受；
     * 目标进到这个距离以内就主动后撤，别让它把女仆逼成近战。
     */
    private static final double MIN_RANGED_DISTANCE = 4.0;

    public static BehaviorControl<EntityMaid> create(float speedModifier) {
        return create(entity -> speedModifier);
    }

    public static BehaviorControl<EntityMaid> create(Function<LivingEntity, Float> speedModifier) {
        return BehaviorBuilder.create(maidInstance -> maidInstance.group(
                        maidInstance.registered(MemoryModuleType.WALK_TARGET),
                        maidInstance.registered(MemoryModuleType.LOOK_TARGET),
                        maidInstance.present(MemoryModuleType.ATTACK_TARGET),
                        maidInstance.registered(MemoryModuleType.NEAREST_VISIBLE_LIVING_ENTITIES))
                .apply(maidInstance, (walkTargetMemory, positionMemory, entityMemory, livingEntitiesMemory)
                        -> setTarget(speedModifier, maidInstance, walkTargetMemory, positionMemory, entityMemory, livingEntitiesMemory)));
    }

    @NotNull
    private static Trigger<EntityMaid> setTarget(Function<LivingEntity, Float> speedModifier,
                                                 BehaviorBuilder.Instance<EntityMaid> maidInstance,
                                                 MemoryAccessor<OptionalBox.Mu, WalkTarget> walkTargetMemory,
                                                 MemoryAccessor<OptionalBox.Mu, PositionTracker> positionMemory,
                                                 MemoryAccessor<IdF.Mu, LivingEntity> entityMemory,
                                                 MemoryAccessor<OptionalBox.Mu, NearestVisibleLivingEntities> livingEntitiesMemory) {
        return (level, maid, gameTime) -> {
            LivingEntity target = maidInstance.get(entityMemory);
            if (maid.distanceTo(target) < MIN_RANGED_DISTANCE) {
                // 贴脸：和长矛一样往反方向退，退到安全距离再恢复正常的接近/站定逻辑
                Vec3 away = maid.position().subtract(target.position());
                if (away.lengthSqr() < 1.0E-4) {
                    away = new Vec3(1, 0, 0);
                }
                Vec3 destination = maid.position().add(away.normalize().scale(5.0));
                positionMemory.set(new EntityTracker(target, true));
                walkTargetMemory.set(new WalkTarget(BlockPos.containing(destination), speedModifier.apply(maid), 1));
            } else if (maid.canSee(target) && shouldEraseWalkTarget(maid, target)) {
                walkTargetMemory.erase();
            } else {
                positionMemory.set(new EntityTracker(target, true));
                walkTargetMemory.set(new WalkTarget(new EntityTracker(target, true), speedModifier.apply(maid), 0));
            }
            return true;
        };
    }

    private static boolean shouldEraseWalkTarget(EntityMaid maid, LivingEntity target) {
        // 已经进到自己的有效射程里，就别再往目标身上凑了（否则远程女仆会一路走成近战，
        // 因为 WalkTarget 的 closeEnough 是 0，MoveToTargetSink 会一直走到目标所在方块）。
        // 交给 GunAttackStrafingTask / MaidAttackStrafingTask 保持距离即可。
        float engageDistance = MathUtil.clamp(maid.searchRadius() * 0.25F, 8.0F, 16.0F);
        if (maid.distanceTo(target) <= engageDistance) {
            return true;
        }
        // 未开家模式：能走多远由"自己武器的射程"决定（弓 48 / 弩 64 / 三叉戟 48 / 弹幕 64 / 枪 64），
        // 而不是家半径（未开家模式时 = MAID_NON_HOME_RANGE = 8）—— 否则目标一旦离主人超过 6 格，
        // 远程女仆就再也不迈步，只会站桩。
        // 开家模式：寻路本身就出不了家范围，这里也必须以家半径为上限，否则会给女仆一个永远走不到的走位目标。
        float maxWalkRange = (maid.hasHome() ? maid.getHomeRadius() : maid.searchRadius()) - 2;
        double checkRadius = 8;
        if (maid.hasHome()) {
            BlockPos center = maid.getHomePosition();
            checkRadius = Math.sqrt(target.distanceToSqr(center.getX(), center.getY(), center.getZ()));
        } else if (maid.getOwner() instanceof Player player) {
            checkRadius = target.distanceTo(player);
        }
        // 如果目标在 4 格外，在自己武器射程-2 内，可以直接走过去，否则清除目标
        return checkRadius <= 4 || checkRadius >= maxWalkRange;
    }
}
