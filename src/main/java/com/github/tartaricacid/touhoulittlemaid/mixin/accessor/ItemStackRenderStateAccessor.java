package com.github.tartaricacid.touhoulittlemaid.mixin.accessor;

import net.minecraft.client.renderer.item.ItemStackRenderState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

/**
 * {@code animated} 是 private 字段，SpecialModelWrapper 里无脑置 true。
 * 我们的椅子/手办图标是静态内容，需要把它改回 false，让 GUI 图集只烘一次。
 */
@Mixin(ItemStackRenderState.class)
public interface ItemStackRenderStateAccessor {
    @Accessor("animated")
    void tlm$setAnimated(boolean animated);
}
