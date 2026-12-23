package com.github.tartaricacid.touhoulittlemaid.client.resource.loader;

import com.github.tartaricacid.touhoulittlemaid.client.renderer.texture.CustomPackTexture;
import com.github.tartaricacid.touhoulittlemaid.client.renderer.texture.SizeTexture;
import com.github.tartaricacid.touhoulittlemaid.client.resource.accessor.ResourceAccessor;
import com.google.common.collect.Maps;
import net.minecraft.client.Minecraft;
import net.minecraft.resources.Identifier;

import java.util.Map;

final class CustomPackTextureLoader {
    /**
     * 用于标记已经注册过的材质，避免反复注册同一个材质
     */
    private static final Map<Identifier, CustomPackTexture> TMP_REGISTER_TEXTURE = Maps.newHashMap();

    static void clear() {
        TMP_REGISTER_TEXTURE.clear();
        SizeTexture.clear();
    }

    static void register(ResourceAccessor accessor, Identifier texturePath) {
        if (!TMP_REGISTER_TEXTURE.containsKey(texturePath)) {
            CustomPackTexture texture = new CustomPackTexture(accessor, texturePath);
            if (texture.isExist()) {
                Minecraft.getInstance().getTextureManager().registerProvider(texturePath, texture);
                TMP_REGISTER_TEXTURE.put(texturePath, texture);
                SizeTexture.markRegistered(texturePath);
            }
        }
    }
}
