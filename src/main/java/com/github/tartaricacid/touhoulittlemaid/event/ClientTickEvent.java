package com.github.tartaricacid.touhoulittlemaid.event;

import com.github.tartaricacid.touhoulittlemaid.TouhouLittleMaid;
import com.github.tartaricacid.touhoulittlemaid.mixin.accessor.TextureAtlasAccessor;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.resources.Identifier;

public class ClientTickEvent {
    private static final String[] ICON_DEBUG = {
            "camera", "drown_protect_bauble", "explosion_protect_bauble", "fall_protect_bauble",
            "favorability_tool_add", "favorability_tool_full", "favorability_tool_reduce",
            "fire_protect_bauble", "item_magnet_bauble", "kappa_compass", "keyboard",
            "magic_protect_bauble", "nimble_fabric", "projectile_protect_bauble",
            "reborn_maid", "scarecrow", "smart_slab_has_maid", "spawn_box", "wireless_io"
    };
    private static int tickCount;
    private static int refreshRate = 60;
    private static boolean spriteDebugDone;

    public static void onClientTick(Minecraft client) {
        tickCount++;
        refreshRate = (int) client.getWindow().getActiveVideoMode().getRefreshRate();
        // 一次性探针：确认这 19 张物品纹理有没有被登记成动画 sprite（诊断完就删）
        if (!spriteDebugDone && tickCount % 60 == 0) {
            spriteDebugDone = true;
            debugItemSprites();
        }
    }

    private static void debugItemSprites() {
        try {
            if (!(Minecraft.getInstance().getTextureManager().getTexture(TextureAtlas.LOCATION_ITEMS)
                    instanceof TextureAtlas atlas)) {
                return;
            }
            int animated = ((TextureAtlasAccessor) atlas).tlm$animatedStates().size();
            StringBuilder sb = new StringBuilder();
            int ours = 0;
            for (String name : ICON_DEBUG) {
                boolean isAnimated = atlas.getSprite(Identifier.parse("touhou_little_maid:item/" + name))
                        .contents().isAnimated();
                if (isAnimated) {
                    ours++;
                }
                sb.append(name).append('=').append(isAnimated ? 'Y' : 'N').append(' ');
            }
            TouhouLittleMaid.LOGGER.info("[tlm:sprite] items atlas animatedStates={} oursAnimated={}/19 {}",
                    animated, ours, sb);
        } catch (Throwable t) {
            TouhouLittleMaid.LOGGER.error("[tlm:sprite] debug failed", t);
        }
    }

    public static int getTickCount() {
        return tickCount;
    }

    public static int getRefreshRate() {
        return refreshRate;
    }
}
