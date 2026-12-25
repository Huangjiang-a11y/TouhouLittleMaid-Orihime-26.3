package com.github.tartaricacid.touhoulittlemaid.geckolib3.geo;

import com.mojang.renderpearl.api.pipeline.ColorTargetState;
import com.mojang.renderpearl.api.pipeline.DepthStencilState;
import net.minecraft.client.renderer.pipeline.RenderPipelines;
import net.minecraft.client.renderer.pipeline.variant.EntityRenderPipelineVariant;
import net.minecraft.client.renderer.rendertype.RenderSetup;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.resources.Identifier;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Gecko 模型专用的实体渲染类型。
 * <p>
 * 26.4 的 entity_cutout 管线使用 PER_FACE_LIGHTING，shader 会依据 gl_FrontFacing 在
 * {@code +light} / {@code -light} 之间切换。不同后端的正面判定方向不同，而 Gecko 的
 * 镜像 cube、bone 旋转等又让绕序不再是可靠的朝向依据。这里改用同一套 entity 着色器的
 * DEFAULT 光照分支：只按顶点法线计算 {@code minecraft_mix_light}，不读取 gl_FrontFacing；
 * 同时保持无背面剔除、alpha cutout、lightmap 和 overlay，与原 entity_cutout 外观一致。
 */
public final class GeckoRenderTypes {
    private static final EntityRenderPipelineVariant LIT_CUTOUT = new EntityRenderPipelineVariant(
            "tlm_lit_cutout",
            ColorTargetState.DEFAULT,
            DepthStencilState.DEFAULT,
            EntityRenderPipelineVariant.Lighting.DEFAULT,
            false, // supportsOit
            true,  // hasOverlay
            true,  // hasAlphaCutout
            false, // hasBackFaceCulling
            false, // hasGlint
            false, // isEmissive
            false, // applyTextureMatrix
            false, // dissolve
            false  // additive
    );

    private static final Map<Identifier, RenderType> CUTOUT_CACHE = new ConcurrentHashMap<>();

    private GeckoRenderTypes() {
    }

    public static RenderType entityCutout(Identifier texture) {
        return CUTOUT_CACHE.computeIfAbsent(texture, GeckoRenderTypes::createCutout);
    }

    private static RenderType createCutout(Identifier texture) {
        RenderSetup setup = RenderSetup.nonOitBuilder(
                        RenderPipelines.entity(new RenderPipelines.EntityParameters(LIT_CUTOUT, null)))
                .withTexture("Sampler0", texture)
                .useLightmap()
                .useOverlay()
                .affectsCrumbling()
                .setOutline(RenderSetup.OutlineProperty.AFFECTS_OUTLINE)
                .createRenderSetup();
        return RenderType.create("tlm_lit_cutout", setup);
    }
}
