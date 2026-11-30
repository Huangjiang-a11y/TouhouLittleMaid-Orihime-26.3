package com.github.tartaricacid.touhoulittlemaid.mixin.accessor;

import net.minecraft.client.renderer.texture.SpriteContents;
import net.minecraft.client.renderer.texture.TextureAtlas;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

import java.util.List;

/** 只给调试用：看物品图集里到底登记了多少个动画 sprite。 */
@Mixin(TextureAtlas.class)
public interface TextureAtlasAccessor {
    @Accessor("animatedTexturesStates")
    List<SpriteContents.AnimationState> tlm$animatedStates();
}
