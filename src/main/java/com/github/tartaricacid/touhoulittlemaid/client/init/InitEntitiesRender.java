package com.github.tartaricacid.touhoulittlemaid.client.init;

import com.github.tartaricacid.touhoulittlemaid.client.model.DebugFloorModel;
import com.github.tartaricacid.touhoulittlemaid.client.renderer.blockentity.*;
import com.github.tartaricacid.touhoulittlemaid.client.renderer.entity.*;
import com.github.tartaricacid.touhoulittlemaid.entity.item.*;
import com.github.tartaricacid.touhoulittlemaid.entity.monster.EntityFairy;
import com.github.tartaricacid.touhoulittlemaid.entity.passive.EntityMaid;
import com.github.tartaricacid.touhoulittlemaid.entity.projectile.EntityDanmaku;
import com.github.tartaricacid.touhoulittlemaid.entity.projectile.EntityThrowPowerPoint;
import com.github.tartaricacid.touhoulittlemaid.entity.projectile.MaidFishingHook;
import com.github.tartaricacid.touhoulittlemaid.init.InitBlocks;
import net.fabricmc.fabric.api.client.rendering.v1.ModelLayerRegistry;
import net.minecraft.client.core.registries.BuiltInClientRegistries;
import net.minecraft.client.core.registries.ClientRegistries;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.client.renderer.entity.ThrownItemRenderer;
import net.minecraft.world.entity.EntityTypes;

public final class InitEntitiesRender {
    public static void onEntityRenderers() {
        registerEntity(EntityMaid.TYPE, EntityMaidRenderer::new);
        registerEntity(EntityChair.TYPE, EntityChairRenderer::new);
        registerEntity(EntityFairy.TYPE, EntityFairyRenderer::new);
        registerEntity(EntityDanmaku.TYPE, EntityDanmakuRenderer::new);
        registerEntity(EntityPowerPoint.TYPE, EntityPowerPointRenderer::new);
        registerEntity(EntityExtinguishingAgent.TYPE, EntityExtinguishingAgentRenderer::new);
        registerEntity(EntityBox.TYPE, EntityBoxRender::new);
        registerEntity(EntityThrowPowerPoint.TYPE, ThrownItemRenderer::new);
        registerEntity(EntityTombstone.TYPE, EntityTombstoneRenderer::new);
        registerEntity(EntitySit.TYPE, EntitySitRenderer::new);
        registerEntity(EntityBroom.TYPE, EntityBroomRender::new);
        registerEntity(MaidFishingHook.TYPE, MaidFishingHookRenderer::new);

        // 原版替换（由 VanillaConfig 控制开关，与 1.21.1 一致）
        registerEntity(EntityTypes.SLIME, EntityYukkuriSlimeRender::new);
        registerEntity(EntityTypes.MAGMA_CUBE, EntityMarisaYukkuriSlimeRender::new);
        registerEntity(EntityTypes.EXPERIENCE_ORB, ReplaceExperienceOrbRenderer::new);

        registerBlockEntity(InitBlocks.ALTAR_BE, AltarRenderer::new);
        registerBlockEntity(InitBlocks.STATUE_BE, StatueRenderer::new);
        registerBlockEntity(InitBlocks.GARAGE_KIT_BE, GarageKitRenderer::new);
        registerBlockEntity(InitBlocks.GOMOKU_BE, GomokuRenderer::new);
        registerBlockEntity(InitBlocks.CCHESS_BE, CChessRenderer::new);
        registerBlockEntity(InitBlocks.WCHESS_BE, WChessRenderer::new);
        registerBlockEntity(InitBlocks.KEYBOARD_BE, KeyboardRenderer::new);
        registerBlockEntity(InitBlocks.BOOKSHELF_BE, BookshelfRenderer::new);
        registerBlockEntity(InitBlocks.COMPUTER_BE, ComputerRenderer::new);
        registerBlockEntity(InitBlocks.SHRINE_BE, ShrineRenderer::new);
        registerBlockEntity(InitBlocks.PICNIC_MAT_BE, PicnicMatRender::new);
        registerBlockEntity(InitBlocks.MAID_BED_BE, MaidBedRenderer::new);
        registerBlockEntity(InitBlocks.SNACK_CABINET_BE, SnackCabinetRenderer::new);
    }

    @SuppressWarnings({"unchecked", "rawtypes"})
    private static void registerEntity(EntityType type, EntityRendererProvider provider) {
        ResourceKey key = ResourceKey.create(ClientRegistries.ENTITY_RENDERER, BuiltInRegistries.ENTITY_TYPE.getKey(type));
        Registry.register(BuiltInClientRegistries.ENTITY_RENDERER, key, provider);
    }

    @SuppressWarnings({"unchecked", "rawtypes"})
    private static void registerBlockEntity(BlockEntityType type, BlockEntityRendererProvider provider) {
        ResourceKey key = ResourceKey.create(ClientRegistries.BLOCK_ENTITY_RENDERER, BuiltInRegistries.BLOCK_ENTITY_TYPE.getKey(type));
        Registry.register(BuiltInClientRegistries.BLOCK_ENTITY_RENDERER, key, provider);
    }

    public static void onRegisterLayers() {
        ModelLayerRegistry.registerModelLayer(DebugFloorModel.LAYER, DebugFloorModel::createBodyLayer);
    }
}
