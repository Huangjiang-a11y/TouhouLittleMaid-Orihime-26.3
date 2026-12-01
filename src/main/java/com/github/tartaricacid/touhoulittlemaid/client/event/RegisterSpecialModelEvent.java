package com.github.tartaricacid.touhoulittlemaid.client.event;

import com.github.tartaricacid.touhoulittlemaid.client.renderer.item.ChairItemRenderer;
import com.github.tartaricacid.touhoulittlemaid.client.renderer.item.GameTimeCycleProperty;
import com.github.tartaricacid.touhoulittlemaid.client.renderer.item.GarageKitItemRenderer;
import com.github.tartaricacid.touhoulittlemaid.client.renderer.item.ReplaceableSpriteProperty;
import net.minecraft.client.renderer.item.properties.conditional.ConditionalItemModelProperties;
import com.github.tartaricacid.touhoulittlemaid.TouhouLittleMaid;
import com.github.tartaricacid.touhoulittlemaid.mixin.accessor.RangeSelectItemModelPropertiesAccessor;
import net.minecraft.client.renderer.special.SpecialModelRenderers;
import net.minecraft.resources.Identifier;

public class RegisterSpecialModelEvent {
    public static void registerSpecialModelRenderers() {
        var mapper = SpecialModelRenderers.ID_MAPPER;
        int before = mapper.values().size();
        mapper.put(ChairItemRenderer.CHAIR_ITEM_RENDERER, ChairItemRenderer.Unbaked.MAP_CODEC);
        mapper.put(GarageKitItemRenderer.GARAGE_KIT_ITEM_RENDERER, GarageKitItemRenderer.Unbaked.MAP_CODEC);
        // 注册台账：注册前后各记一次总数，谁多塞了东西当场能看出来
        TouhouLittleMaid.LOGGER.info("[tlm:reg] specialRenderers {} -> {} ({}), 本模组={}",
                before, mapper.values().size(), mapper.values().size() - before,
                java.util.List.of(ChairItemRenderer.CHAIR_ITEM_RENDERER,
                        GarageKitItemRenderer.GARAGE_KIT_ITEM_RENDERER));
    }

    /**
     * 注册读 VanillaConfig 的物品模型属性（原版 minecraft:condition 模型使用）。
     * <p>
     * 属性注册表是 LateBoundIdMapper，its codec 捕获的是活引用（idResolverCodec 用的是同一
     * 个 BiMap），所以可以在这里晚注册，不需要混入原版 bootstrap。
     */
    /** 动画图标用：range_dispatch 的取值来源，gameTime / frametime % frames */
    public static void registerRangeProperties() {
        int before = RangeSelectItemModelPropertiesAccessor.tlm$idMapper().values().size();
        Identifier id = Identifier.fromNamespaceAndPath("touhou_little_maid", "game_time_cycle");
        RangeSelectItemModelPropertiesAccessor.tlm$idMapper().put(id, GameTimeCycleProperty.CODEC);
        TouhouLittleMaid.LOGGER.info("[tlm:reg] rangeProps {} -> {} (+{}), 本模组={}",
                before, RangeSelectItemModelPropertiesAccessor.tlm$idMapper().values().size(),
                RangeSelectItemModelPropertiesAccessor.tlm$idMapper().values().size() - before,
                java.util.List.of(id));
    }

    public static void registerItemModelProperties() {
        int before = ConditionalItemModelProperties.ID_MAPPER.values().size();
        ConditionalItemModelProperties.ID_MAPPER
                .put(ReplaceableSpriteProperty.REPLACE_TOTEM_TEXTURE, ReplaceableSpriteProperty.TOTEM_CODEC);
        ConditionalItemModelProperties.ID_MAPPER
                .put(ReplaceableSpriteProperty.REPLACE_XP_BOTTLE_TEXTURE, ReplaceableSpriteProperty.XP_BOTTLE_CODEC);
        TouhouLittleMaid.LOGGER.info("[tlm:reg] conditionalProps {} -> {} (+{}), 本模组={}",
                before, ConditionalItemModelProperties.ID_MAPPER.values().size(),
                ConditionalItemModelProperties.ID_MAPPER.values().size() - before,
                java.util.List.of(ReplaceableSpriteProperty.REPLACE_TOTEM_TEXTURE,
                        ReplaceableSpriteProperty.REPLACE_XP_BOTTLE_TEXTURE));
    }
}
