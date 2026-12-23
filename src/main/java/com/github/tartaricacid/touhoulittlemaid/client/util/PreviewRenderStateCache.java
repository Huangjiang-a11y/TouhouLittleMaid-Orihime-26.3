package com.github.tartaricacid.touhoulittlemaid.client.util;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.level.Level;
import org.joml.Quaternionf;
import org.joml.Vector3f;
import org.jspecify.annotations.Nullable;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.function.Predicate;
import java.util.function.Supplier;

/**
 * GUI 预览用的实体渲染状态缓存。
 * <p>
 * 能缓存的前提是这份 {@link EntityRenderState} 是「从实体拷出来的值」：基岩模型的渲染状态里
 * 只有模型/纹理/姿态等值字段，跨帧留着不会被人改写。Gecko 模型不行，它的渲染数据
 * （{@code GeckoRenderData}）持有从 AnimatableEntity 池子里借出来的 {@code GeoModelState}，
 * 而且在 {@code IGeoRenderer#submit} 里画完就 {@code close()} —— 那份数据活不过一帧，
 * 缓存下来拿到的只会是 {@code isClosed()} 的空壳，模型直接不显示。所以判定为不可缓存的 key
 * 会被记进 {@link #UNCACHEABLE}，之后每次重新提取。
 * <p>
 * key 由调用方决定：椅子用 {@code "chair|" + modelId}，手办直接用 {@code CustomData} 实例。
 */
public final class PreviewRenderStateCache {
    private static final int LIMIT = 256;
    private static final Map<Object, EntityRenderState> CACHE = new HashMap<>();
    private static final Set<Object> UNCACHEABLE = new HashSet<>();
    private static @Nullable Level cachedLevel;

    private PreviewRenderStateCache() {
    }

    public static @Nullable EntityRenderState getOrExtract(Object key, @Nullable Level level,
                                                           Supplier<@Nullable EntityRenderState> extractor,
                                                           Predicate<EntityRenderState> cacheable) {
        if (level == null) {
            // 主菜单之类没有世界的场景：实体本身属于旧世界，直接现取，不缓存
            return extractor.get();
        }
        if (level != cachedLevel) {
            clear();
            cachedLevel = level;
        }
        if (!UNCACHEABLE.contains(key)) {
            EntityRenderState cached = CACHE.get(key);
            if (cached != null) {
                return cached;
            }
        }
        EntityRenderState fresh = extractor.get();
        if (fresh == null) {
            return null;
        }
        if (cacheable.test(fresh)) {
            if (CACHE.size() >= LIMIT) {
                CACHE.clear();
            }
            CACHE.put(key, fresh);
        } else {
            UNCACHEABLE.add(key);
        }
        return fresh;
    }

    /**
     * 复刻 {@code InventoryScreen#extractEntityInInventoryFollowsMouse} 的变换，区别是允许直接喂一份
     * 已经提取好的渲染状态，这样基岩模型每帧不必重新 extract。
     * <p>
     * 注意：这段会把 {@code boundingBoxWidth/Height} 除以 {@code scale} 并把 scale 归一成 1，
     * 对同一份缓存状态重复调用是幂等的（第二次除的是 1）。
     */
    public static void drawFollowsMouse(GuiGraphicsExtractor graphics,
                                        int x1, int y1, int x2, int y2,
                                        float scale, float yOffset,
                                        float mouseX, float mouseY,
                                        EntityRenderState state) {
        float centerX = (float) (x1 + x2) / 2.0F;
        float centerY = (float) (y1 + y2) / 2.0F;
        float rotY = (float) Math.atan((centerX - mouseX) / 40.0F);
        float rotX = (float) Math.atan((centerY - mouseY) / 40.0F);

        Quaternionf zRot = new Quaternionf().rotateZ((float) Math.PI);
        Quaternionf xRot = new Quaternionf().rotateX(rotX * 20.0F * (float) (Math.PI / 180.0));
        zRot.mul(xRot);

        if (state instanceof LivingEntityRenderState living) {
            living.bodyRot = 180.0F + rotY * 20.0F;
            living.yRot = rotY * 20.0F;
            if (living.pose != Pose.FALL_FLYING) {
                living.xRot = -rotX * 20.0F;
            } else {
                living.xRot = 0.0F;
            }
            living.boundingBoxWidth /= living.scale;
            living.boundingBoxHeight /= living.scale;
            living.scale = 1.0F;
        }

        Vector3f translation = new Vector3f(0.0F, state.boundingBoxHeight / 2.0F + yOffset, 0.0F);
        graphics.entity(state, (float) scale, translation, zRot, xRot, x1, y1, x2, y2);
    }


    /**
     * 等价于 26.3 的 {@code InventoryScreen#extractEntityInInventoryFollowsMouse}：
     * 26.4 原生实现改为直接读取 {@code graphics.mouseX()/mouseY()}，这里保留调用方显式传入的
     * 鼠标坐标，以维持各界面原有的固定预览朝向。Gecko 模型渲染数据活不过一帧，所以每次现取状态。
     */
    public static void extractEntityInInventoryFollowsMouse(GuiGraphicsExtractor graphics,
                                                            int x1, int y1, int x2, int y2,
                                                            float scale, float yOffset,
                                                            float mouseX, float mouseY,
                                                            net.minecraft.world.entity.Entity entity) {
        var mc = net.minecraft.client.Minecraft.getInstance();
        EntityRenderState state = mc.getEntityRenderDispatcher().extractEntity(entity, 1.0F);
        state.shadowPieces.clear();
        state.outlineColor = 0;
        if (state instanceof LivingEntityRenderState living) {
            living.boundingBoxWidth /= living.scale;
            living.boundingBoxHeight /= living.scale;
            living.eyeHeight /= living.scale;
            living.scale = 1.0F;
        }
        com.github.tartaricacid.touhoulittlemaid.geckolib3.geo.RenderContextManager.setRenderingInInventory(true);
        try {
            drawFollowsMouse(graphics, x1, y1, x2, y2, scale, yOffset, mouseX, mouseY, state);
        } finally {
            com.github.tartaricacid.touhoulittlemaid.geckolib3.geo.RenderContextManager.setRenderingInInventory(false);
        }
        if (entity instanceof com.github.tartaricacid.touhoulittlemaid.entity.passive.EntityMaid maid) {
            var animatable = maid.getAttached(com.github.tartaricacid.touhoulittlemaid.client.entity.GeckoMaidEntity.TYPE);
            if (animatable != null && animatable.getLastUpdateTask() != null) {
                animatable.getLastUpdateTask().start();
            }
        } else if (entity instanceof com.github.tartaricacid.touhoulittlemaid.entity.item.EntityChair chair) {
            if (chair.getAnimatableEntity().getLastUpdateTask() != null) {
                chair.getAnimatableEntity().getLastUpdateTask().start();
            }
        }
    }

    public static void clear() {
        CACHE.clear();
        UNCACHEABLE.clear();
        cachedLevel = null;
    }
}
