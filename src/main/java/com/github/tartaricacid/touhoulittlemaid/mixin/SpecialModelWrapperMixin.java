package com.github.tartaricacid.touhoulittlemaid.mixin;

import com.github.tartaricacid.touhoulittlemaid.item.ItemChair;
import com.github.tartaricacid.touhoulittlemaid.item.ItemGarageKit;
import com.github.tartaricacid.touhoulittlemaid.mixin.accessor.ItemStackRenderStateAccessor;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.item.ItemModelResolver;
import net.minecraft.client.renderer.item.ItemStackRenderState;
import net.minecraft.client.renderer.item.SpecialModelWrapper;
import net.minecraft.world.entity.ItemOwner;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * 26.3 的 {@code SpecialModelWrapper#update} 会无条件 {@code state.setAnimated()}，
 * 于是任何带 SpecialModelRenderer 的物品在界面里都会被 GUI 物品图集当成"每帧都要重画"，
 * 一个图标一份 pass（实测约 0.8ms/份）。椅子/手办图标的内容是静态的（模型 + 纹理固定），
 * 不需要每帧重画，所以这里把 animated 清回 false，让图集烘一次就复用。
 * <p>
 * 只针对我们自己的两个物品，不碰其它模组的 special 模型。
 */
@Mixin(SpecialModelWrapper.class)
public class SpecialModelWrapperMixin {
    @Inject(method = "update", at = @At("TAIL"))
    private void tlm$clearAnimatedForStaticIcon(ItemStackRenderState state, ItemStack stack,
                                                ItemModelResolver resolver, ItemDisplayContext context,
                                                ClientLevel level, ItemOwner owner, int seed,
                                                CallbackInfo ci) {
        if (stack.getItem() instanceof ItemChair || stack.getItem() instanceof ItemGarageKit) {
            ((ItemStackRenderStateAccessor) state).tlm$setAnimated(false);
        }
    }
}
