package com.github.tartaricacid.touhoulittlemaid.client.renderer.item;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.special.SpecialModelRenderer;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.resources.Identifier;

/**
 * 自己画「竖向拼帧」物品图标的一帧，不依赖 mcmeta 贴图动画，也不往仓库里塞拆帧后的贴图。
 * <p>
 * 前提是把对应纹理的 .png.mcmeta 删掉：这样图集会把整条 16x(16N) 当作一个普通 sprite 打包，
 * 我们才能按帧号在 v 轴上切一段采样。26.3 的 GUI 物品图集只按渲染状态的 identity 重新烘，
 * 所以帧号由 {@link AnimatedIconItemModel} 写进 identity，换帧时才会重烘一次。
 */
public class AnimatedIconRenderer implements SpecialModelRenderer<Integer> {
    /** 模型空间是 0..16（渲染时由物品变换统一缩到 1/16），和 item/generated 的平面位置一致 */
    private static final float MIN_Z = 7.5F;
    private static final float MAX_Z = 8.5F;

    private static boolean DEBUGGED;
    private final Identifier texture;
    private final int frames;

    public AnimatedIconRenderer(Identifier texture, int frames) {
        this.texture = texture;
        this.frames = Math.max(1, frames);
    }

    @Override
    public void submit(Integer frame, PoseStack poseStack, SubmitNodeCollector collector,
                       int light, int overlay, boolean foil, int outline) {
        TextureAtlasSprite sprite = this.sprite();
        if (sprite == null) {
            return;
        }
        float v0 = sprite.getV0();
        float step = (sprite.getV1() - v0) / this.frames;
        int index = Math.max(0, Math.min(this.frames - 1, frame == null ? 0 : frame));
        float top = v0 + step * index;
        float bottom = top + step;
        float u0 = sprite.getU0();
        float u1 = sprite.getU1();
        if (!DEBUGGED) {
            DEBUGGED = true;
            com.github.tartaricacid.touhoulittlemaid.TouhouLittleMaid.LOGGER.info(
                    "[tlm:icon] texture={} frame={} sprite={} u=[{},{}] v=[{},{}] step={}",
                    this.texture, index, sprite.contents().name(), u0, u1, v0, sprite.getV1(), step);
        }

        collector.submitCustomGeometry(poseStack, RenderTypes.itemCutout(TextureAtlas.LOCATION_ITEMS),
                (pose, buffer) -> {
                    buffer.addVertex(pose, 0.0F, 16.0F, MIN_Z).setColor(255, 255, 255, 255)
                            .setUv(u0, bottom).setLight(light).setOverlay(overlay).setNormal(pose, 0.0F, 0.0F, 1.0F);
                    buffer.addVertex(pose, 16.0F, 16.0F, MIN_Z).setColor(255, 255, 255, 255)
                            .setUv(u1, bottom).setLight(light).setOverlay(overlay).setNormal(pose, 0.0F, 0.0F, 1.0F);
                    buffer.addVertex(pose, 16.0F, 0.0F, MIN_Z).setColor(255, 255, 255, 255)
                            .setUv(u1, top).setLight(light).setOverlay(overlay).setNormal(pose, 0.0F, 0.0F, 1.0F);
                    buffer.addVertex(pose, 0.0F, 0.0F, MIN_Z).setColor(255, 255, 255, 255)
                            .setUv(u0, top).setLight(light).setOverlay(overlay).setNormal(pose, 0.0F, 0.0F, 1.0F);
                });
    }

    private TextureAtlasSprite sprite() {
        if (Minecraft.getInstance().getTextureManager().getTexture(TextureAtlas.LOCATION_ITEMS)
                instanceof TextureAtlas atlas) {
            try {
                return atlas.getSprite(this.texture);
            } catch (IllegalStateException notReady) {
                return null;
            }
        }
        return null;
    }

    @Override
    public void getExtents(java.util.function.Consumer<org.joml.Vector3fc> consumer) {
        consumer.accept(new org.joml.Vector3f(0.0F, 0.0F, MIN_Z));
        consumer.accept(new org.joml.Vector3f(16.0F, 16.0F, MAX_Z));
    }

    @Override
    public Integer extractArgument(net.minecraft.world.item.ItemStack stack) {
        return 0;
    }

    public record Unbaked(Identifier texture, int frames) implements SpecialModelRenderer.Unbaked<Integer> {
        public static final MapCodec<Unbaked> CODEC = RecordCodecBuilder.mapCodec(instance -> instance.group(
                Identifier.CODEC.fieldOf("texture").forGetter(Unbaked::texture),
                Codec.INT.fieldOf("frames").forGetter(Unbaked::frames)
        ).apply(instance, Unbaked::new));

        @Override
        public SpecialModelRenderer<Integer> bake(SpecialModelRenderer.BakingContext context) {
            return new AnimatedIconRenderer(this.texture, this.frames);
        }

        @Override
        public MapCodec<? extends SpecialModelRenderer.Unbaked<Integer>> type() {
            return CODEC;
        }
    }
}
