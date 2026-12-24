package com.github.tartaricacid.touhoulittlemaid.entity.ai.brain.task;

import com.github.tartaricacid.touhoulittlemaid.entity.passive.EntityMaid;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.behavior.EntityTracker;
import net.minecraft.world.entity.ai.behavior.OneShot;
import net.minecraft.world.entity.ai.behavior.declarative.BehaviorBuilder;
import net.minecraft.world.entity.ai.memory.MemoryModuleType;
import net.minecraft.world.entity.ai.memory.WalkTarget;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ProjectileWeaponItem;
import net.minecraft.world.item.component.AttackRange;
import net.minecraft.world.item.component.PiercingWeapon;
import net.minecraft.world.item.component.SwingAnimation;
import net.minecraft.world.phys.Vec3;

public class MaidMeleeAttack {
    /**
     * 修改原版的近战攻击，将冷却时间修改为 Attribute
     */
    public static OneShot<EntityMaid> create(int cooldownBetweenAttacks) {
        return BehaviorBuilder.create((context) -> context.group(
                context.registered(MemoryModuleType.LOOK_TARGET),
                context.present(MemoryModuleType.ATTACK_TARGET),
                context.absent(MemoryModuleType.ATTACK_COOLING_DOWN),
                context.present(MemoryModuleType.NEAREST_VISIBLE_LIVING_ENTITIES)
        ).apply(context, (lookTarget,
                          attackTarget,
                          attackCoolingDown,
                          nearestVisibleLivingEntities
        ) -> (level, maid, gameTime) -> {
            LivingEntity target = context.get(attackTarget);
            ItemStack weapon = maid.getMainHandItem();
            boolean hasAttackRange = weapon.has(DataComponents.ATTACK_RANGE);
            boolean attackInRange = maid.isWithinMeleeAttackRange(target);
            // 有最小攻击距离的武器（长矛）：贴脸时既不在合法出手区间，也不能继续往前挤，
            // 要主动后撤。阈值直接按武器 AttackRange 计算，别再拿玩家的 2 格硬编码。
            boolean spearTooClose = hasAttackRange && !attackInRange && isTooCloseForSpear(maid, target, weapon);
            if (!isHoldingUsableProjectileWeapon(maid)
                && (attackInRange || spearTooClose)
                && context.get(nearestVisibleLivingEntities).contains(target)
            ) {
                lookTarget.set(new EntityTracker(target, true));
                if (spearTooClose) {
                    retreatFrom(maid, target);
                    return true;
                }
                PiercingWeapon piercing = weapon.get(DataComponents.PIERCING_WEAPON);
                if (piercing != null) {
                    // 贯通刺击沿视线发射，而女仆的头部转向每 tick 只转 10 度；
                    // 刚停步/刚后撤完就出手时视线还在旧方向，会直接刺空。
                    // 出手前先对准目标，保证这一下一定能打到。
                    aimAt(maid, target);
                    piercing.attack(maid, EquipmentSlot.MAINHAND);
                    // 玩家攻击后的耐久消耗在 Player 的攻击流程里；生物走 stabAttack
                    // 不带这一步，长矛会一直不掉耐久。一次挥击只扣 1 点，贯通多目标也不重复扣。
                    weapon.hurtAndBreak(1, maid, EquipmentSlot.MAINHAND);
                } else {
                    maid.swing(InteractionHand.MAIN_HAND, SwingAnimation.DEFAULT, true);
                    maid.doHurtTarget(level, target);
                }
                double attackSpeed = maid.getAttributeValue(Attributes.ATTACK_SPEED);
                long cooldown = attackSpeed > 0
                        ? (long) (cooldownBetweenAttacks / attackSpeed)
                        : cooldownBetweenAttacks;
                // 26.x 里 attackStrengthTicker 只有 Player 每 tick 累加，生物拿不到蓄力进度，
                // 于是用冷却下限等价表达 MINIMUM_ATTACK_CHARGE：矛至少蓄到该比例才允许再刺。
                float requiredCharge = weapon.getOrDefault(DataComponents.MINIMUM_ATTACK_CHARGE, 0.0F);
                if (requiredCharge > 0.0F) {
                    long chargedCooldown = (long) Math.ceil(requiredCharge * cooldownBetweenAttacks
                            / Math.max(attackSpeed, 1.0E-4));
                    cooldown = Math.max(cooldown, chargedCooldown);
                }
                attackCoolingDown.setWithExpiry(true, cooldown);
                return true;
            } else {
                return false;
            }
        }));
    }

    private static boolean isTooCloseForSpear(EntityMaid maid, LivingEntity target, ItemStack weapon) {
        AttackRange range = weapon.get(DataComponents.ATTACK_RANGE);
        if (range == null) {
            return false;
        }
        double minReach = range.effectiveMinRange(maid);
        if (minReach <= 0.0) {
            return false;
        }
        // 与 Mob#isWithinMeleeAttackRange 的最小距离判定完全一致：
        // 攻击盒按最小距离膨胀后已经和目标碰撞箱重叠，说明贴太近。
        return maid.getBoundingBox().inflate(minReach, 0.0, minReach).intersects(target.getBoundingBox());
    }

    /**
     * 让女仆的视线（yHeadRot / xRot）立即指向目标眼睛，和玩家瞄准后刺击一致。
     */
    private static void aimAt(EntityMaid maid, LivingEntity target) {
        Vec3 eye = maid.getEyePosition();
        Vec3 aim = target.getEyePosition();
        double dx = aim.x - eye.x;
        double dy = aim.y - eye.y;
        double dz = aim.z - eye.z;
        double horizontal = Math.sqrt(dx * dx + dz * dz);
        float yaw = (float) (Mth.atan2(dz, dx) * (180.0 / Math.PI)) - 90.0F;
        float pitch = (float) (-(Mth.atan2(dy, horizontal) * (180.0 / Math.PI)));
        maid.setYRot(yaw);
        maid.setYHeadRot(yaw);
        maid.setYBodyRot(yaw);
        maid.setXRot(pitch);
    }

    private static void retreatFrom(EntityMaid maid, LivingEntity target) {
        Vec3 away = maid.position().subtract(target.position());
        if (away.lengthSqr() < 1.0E-4) {
            away = new Vec3(1, 0, 0);
        }
        Vec3 destination = maid.position().add(away.normalize().scale(3.0));
        maid.getBrain().setMemory(MemoryModuleType.WALK_TARGET,
                new WalkTarget(BlockPos.containing(destination), 0.8F, 1));
    }

    private static boolean isHoldingUsableProjectileWeapon(EntityMaid maid) {
        return maid.isHolding((itemStack) -> {
            Item item = itemStack.getItem();
            return item instanceof ProjectileWeaponItem && maid.canUseNonMeleeWeapon(itemStack);
        });
    }
}
