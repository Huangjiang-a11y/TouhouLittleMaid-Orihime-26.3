package com.github.tartaricacid.touhoulittlemaid.entity.ai.brain.task;

import com.github.tartaricacid.touhoulittlemaid.entity.passive.EntityMaid;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.behavior.EntityTracker;
import net.minecraft.world.entity.ai.behavior.OneShot;
import net.minecraft.world.entity.ai.behavior.declarative.BehaviorBuilder;
import net.minecraft.world.entity.ai.memory.MemoryModuleType;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ProjectileWeaponItem;
import net.minecraft.world.item.component.PiercingWeapon;
import net.minecraft.world.item.component.SwingAnimation;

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
            if (!isHoldingUsableProjectileWeapon(maid)
                && maid.isWithinMeleeAttackRange(target)
                && context.get(nearestVisibleLivingEntities).contains(target)
            ) {
                lookTarget.set(new EntityTracker(target, true));
                ItemStack weapon = maid.getMainHandItem();
                PiercingWeapon piercing = weapon.get(DataComponents.PIERCING_WEAPON);
                if (piercing != null) {
                    // 26.3 的矛不是“打一下单体”：沿视线贯通、伤害/击退/下马都写在组件里，
                    // 原版玩家的左键走的就是 PiercingWeapon#attack，它会自己 swing。
                    piercing.attack(maid, EquipmentSlot.MAINHAND);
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

    private static boolean isHoldingUsableProjectileWeapon(EntityMaid maid) {
        return maid.isHolding((itemStack) -> {
            Item item = itemStack.getItem();
            return item instanceof ProjectileWeaponItem && maid.canUseNonMeleeWeapon(itemStack);
        });
    }
}