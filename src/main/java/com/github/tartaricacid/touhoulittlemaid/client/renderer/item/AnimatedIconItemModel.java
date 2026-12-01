package com.github.tartaricacid.touhoulittlemaid.client.renderer.item;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.item.ItemModel;
import net.minecraft.client.renderer.item.ItemModelResolver;
import net.minecraft.client.renderer.item.ItemStackRenderState;
import net.minecraft.client.resources.model.ResolvableModel;
import net.minecraft.client.resources.model.cuboid.ItemTransform;
import net.minecraft.client.renderer.special.SpecialModelRenderer;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.ItemOwner;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import org.joml.Matrix4fc;
import org.joml.Vector3f;
import org.joml.Vector3fc;

/**
 * 动画图标的物品模型：自己算帧号，交给 {@link AnimatedIconRenderer} 画。
 * <p>
 * 关键一点是把帧号写进渲染状态的 identity —— 26.3 的 GUI 物品图集是按 identity 决定要不要重烘的，
 * 帧号不变就不重烘（省掉每帧 19 份假重画），帧号一变就重烘一次，于是画面跟着动。
 * 这里不调 setAnimated()，否则又退回「每帧都重画」的老路。
 */
public class AnimatedIconItemModel implements ItemModel {
    private final SpecialModelRenderer<Integer> renderer;
    private final int frames;
    private final int frametime;

    public AnimatedIconItemModel(Identifier texture, int frames, int frametime) {
        this.renderer = new AnimatedIconRenderer(texture, frames);
        this.frames = Math.max(1, frames);
        this.frametime = Math.max(1, frametime);
    }

    @Override
    public void update(ItemStackRenderState state, ItemStack stack, ItemModelResolver resolver,
                       ItemDisplayContext context, ClientLevel level, ItemOwner owner, int seed) {
        int frame = 0;
        if (level != null && this.frames > 1) {
            long step = level.getGameTime() / this.frametime;
            frame = (int) Math.floorMod(step, (long) this.frames);
        }
        state.appendModelIdentityElement(this);
        state.appendModelIdentityElement(frame);
        ItemStackRenderState.LayerRenderState layer = state.newLayer();
        layer.setUsesBlockLight(false);
        // 没有 extents 的物品层会被剔除掉，表现为「图标直接不显示」
        layer.setExtents(() -> new Vector3fc[]{new Vector3f(0.0F, 0.0F, 7.5F), new Vector3f(16.0F, 16.0F, 8.5F)});
        // 对齐原版 SpecialModelWrapper：special 模型层要自己把变换也补齐
        layer.setLocalTransform(new org.joml.Matrix4f());
        layer.setItemTransform(ItemTransform.NO_TRANSFORM);
        layer.setupSpecialModel(this.renderer, frame);
    }

    public record Unbaked(Identifier texture, int frames, int frametime) implements ItemModel.Unbaked {
        public static final MapCodec<Unbaked> CODEC = RecordCodecBuilder.mapCodec(instance -> instance.group(
                Identifier.CODEC.fieldOf("texture").forGetter(Unbaked::texture),
                Codec.INT.fieldOf("frames").forGetter(Unbaked::frames),
                Codec.INT.optionalFieldOf("frametime", 4).forGetter(Unbaked::frametime)
        ).apply(instance, Unbaked::new));

        @Override
        public MapCodec<? extends ItemModel.Unbaked> type() {
            return CODEC;
        }

        @Override
        public void resolveDependencies(ResolvableModel.Resolver resolver) {
            // 纹理在渲染时按 id 现查（图集可能晚于模型烘焙就绪），这里不声明依赖
        }

        @Override
        public ItemModel bake(BakingContext context, Matrix4fc transform) {
            return new AnimatedIconItemModel(this.texture, this.frames, this.frametime);
        }
    }
}
