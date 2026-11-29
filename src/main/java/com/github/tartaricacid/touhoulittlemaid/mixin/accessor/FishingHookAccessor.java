package com.github.tartaricacid.touhoulittlemaid.mixin.accessor;

import net.minecraft.world.entity.projectile.FishingHook;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

/**
 * FishingHook 的 biting / nibble 都是 private，没有公开读取口；YSM 的 is_biting 需要它。
 */
@Mixin(value = FishingHook.class)
public interface FishingHookAccessor {
    @Accessor("biting")
    boolean tlmBiting();
}
