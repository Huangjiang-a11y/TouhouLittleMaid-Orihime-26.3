package com.github.tartaricacid.touhoulittlemaid.mixin.accessor;

import net.minecraft.world.entity.projectile.arrow.AbstractArrow;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;
import org.spongepowered.asm.mixin.gen.Invoker;

@Mixin(value = AbstractArrow.class)
public interface ArrowAccessor {
    @Invoker("isInGround")
    boolean tlmInGround();

    @Invoker("getPickupItem")
    ItemStack getTlmPickupItem();

    @Accessor("baseDamage")
    double getTlmBaseDamage();

    /** inGroundTime 是 protected，Molang 的 on_ground_time 要读它。 */
    @Accessor("inGroundTime")
    int tlmInGroundTime();
}
