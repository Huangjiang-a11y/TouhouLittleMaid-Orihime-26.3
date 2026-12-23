package com.github.tartaricacid.touhoulittlemaid.client.event;

import com.github.tartaricacid.touhoulittlemaid.TouhouLittleMaid;
import com.github.tartaricacid.touhoulittlemaid.client.renderer.item.ChairItemRenderer;
import com.github.tartaricacid.touhoulittlemaid.client.renderer.item.GameTimeCycleProperty;
import com.github.tartaricacid.touhoulittlemaid.client.renderer.item.GarageKitItemRenderer;
import com.github.tartaricacid.touhoulittlemaid.client.renderer.item.ReplaceableSpriteProperty;
import net.minecraft.client.core.registries.BuiltInClientRegistries;
import net.minecraft.core.Registry;
import net.minecraft.resources.Identifier;

public class RegisterSpecialModelEvent {
    public static void registerSpecialModelRenderers() {
        Registry.register(BuiltInClientRegistries.SPECIAL_MODEL_RENDERER_TYPE,
                ChairItemRenderer.CHAIR_ITEM_RENDERER, ChairItemRenderer.Unbaked.MAP_CODEC);
        Registry.register(BuiltInClientRegistries.SPECIAL_MODEL_RENDERER_TYPE,
                GarageKitItemRenderer.GARAGE_KIT_ITEM_RENDERER, GarageKitItemRenderer.Unbaked.MAP_CODEC);
        TouhouLittleMaid.LOGGER.info("[tlm:reg] specialRenderers registered: {}",
                java.util.List.of(ChairItemRenderer.CHAIR_ITEM_RENDERER,
                        GarageKitItemRenderer.GARAGE_KIT_ITEM_RENDERER));
    }

    /**
     * 注册读 VanillaConfig 的物品模型属性（原版 minecraft:condition 模型使用）。
     */
    public static void registerItemModelProperties() {
        Registry.register(BuiltInClientRegistries.CONDITIONAL_ITEM_MODEL_PROPERTY_TYPE,
                ReplaceableSpriteProperty.REPLACE_TOTEM_TEXTURE, ReplaceableSpriteProperty.TOTEM_CODEC);
        Registry.register(BuiltInClientRegistries.CONDITIONAL_ITEM_MODEL_PROPERTY_TYPE,
                ReplaceableSpriteProperty.REPLACE_XP_BOTTLE_TEXTURE, ReplaceableSpriteProperty.XP_BOTTLE_CODEC);
        TouhouLittleMaid.LOGGER.info("[tlm:reg] conditionalProps registered: {}",
                java.util.List.of(ReplaceableSpriteProperty.REPLACE_TOTEM_TEXTURE,
                        ReplaceableSpriteProperty.REPLACE_XP_BOTTLE_TEXTURE));
    }

    /**
     * 动画图标用：range_dispatch 的取值来源，gameTime / frametime % frames
     */
    public static void registerRangeProperties() {
        Identifier id = Identifier.fromNamespaceAndPath("touhou_little_maid", "game_time_cycle");
        Registry.register(BuiltInClientRegistries.RANGE_SELECT_ITEM_MODEL_PROPERTY_TYPE,
                id, GameTimeCycleProperty.CODEC);
        TouhouLittleMaid.LOGGER.info("[tlm:reg] rangeProps registered: {}", id);
    }
}
