package com.github.tartaricacid.touhoulittlemaid.mixin.client;

import com.github.tartaricacid.touhoulittlemaid.client.renderer.entity.EntityMarisaYukkuriSlimeRender;
import com.github.tartaricacid.touhoulittlemaid.client.renderer.entity.EntityYukkuriSlimeRender;
import com.github.tartaricacid.touhoulittlemaid.client.renderer.entity.ReplaceExperienceOrbRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.EntityRenderers;
import net.minecraft.core.Registry;
import net.minecraft.resources.ResourceKey;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/**
 * 26.4 客户端实体渲染器改成了 BuiltInClientRegistries.ENTITY_RENDERER 注册表，
 * 重复 register 原版实体键会抛 IllegalStateException。
 * 这里在 createEntityRenderers 构建渲染器映射时直接替换原版提供者。
 */
@Mixin(EntityRenderers.class)
public class EntityRenderersMixin {
    @Redirect(
            method = "createEntityRenderers",
            at = @At(
                    value = "INVOKE",
                    target = "Lnet/minecraft/core/Registry;getValue(Lnet/minecraft/resources/ResourceKey;)Ljava/lang/Object;"
            )
    )
    @SuppressWarnings({"unchecked", "rawtypes"})
    private static Object tlm$replaceVanillaRenderer(Registry registry, ResourceKey key) {
        String id = key.identifier().toString();
        if ("minecraft:slime".equals(id)) {
            return (EntityRendererProvider) context -> new EntityYukkuriSlimeRender(context);
        }
        if ("minecraft:magma_cube".equals(id)) {
            return (EntityRendererProvider) context -> new EntityMarisaYukkuriSlimeRender(context);
        }
        if ("minecraft:experience_orb".equals(id)) {
            return (EntityRendererProvider) context -> new ReplaceExperienceOrbRenderer(context);
        }
        return registry.getValue(key);
    }
}
