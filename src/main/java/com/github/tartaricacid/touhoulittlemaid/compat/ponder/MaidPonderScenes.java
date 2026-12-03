package com.github.tartaricacid.touhoulittlemaid.compat.ponder;

import com.github.tartaricacid.touhoulittlemaid.init.InitItems;
import com.zurrtum.create.client.ponder.api.PonderPalette;
import com.zurrtum.create.client.ponder.api.registration.PonderSceneRegistrationHelper;
import com.zurrtum.create.client.ponder.api.scene.SceneBuilder;
import com.zurrtum.create.client.ponder.api.scene.SceneBuildingUtil;
import com.zurrtum.create.client.ponder.api.scene.Selection;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Blocks;

public class MaidPonderScenes {
    private static void logPonder(String where, Object state) {
        com.github.tartaricacid.touhoulittlemaid.TouhouLittleMaid.LOGGER.info(
                "[TLM-PONDER] {} = {}", where, state);
    }

    public static void register(PonderSceneRegistrationHelper<Identifier> registrationHelper) {
        // DIAG：自己按 Create 的路径读一次 altar.nbt，确认资源到底找没找到、解出多大
        try {
            var template = com.zurrtum.create.client.ponder.foundation.registration.PonderSceneRegistry
                    .loadSchematic(Identifier.fromNamespaceAndPath("touhou_little_maid", "altar"));
            com.github.tartaricacid.touhoulittlemaid.TouhouLittleMaid.LOGGER.info(
                    "[TLM-PONDER] altar.nbt size={}", template.getSize());
        } catch (Throwable t) {
            com.github.tartaricacid.touhoulittlemaid.TouhouLittleMaid.LOGGER.error("[TLM-PONDER] altar.nbt 读取失败", t);
        }
        PonderSceneRegistrationHelper<Item> helper = registrationHelper.withKeyFunction(BuiltInRegistries.ITEM::getKey);

        helper.forComponents(InitItems.HAKUREI_GOHEI, InitItems.SANAE_GOHEI)
                .addStoryBoard("altar", MaidPonderScenes::altar);
    }

    public static void altar(SceneBuilder scene, SceneBuildingUtil util) {
        scene.title("altar", "How to build an altar");
        scene.scaleSceneView(0.5f);
        scene.showBasePlate();
        // DIAG：不依赖 altar.nbt，直接往思索世界里放一块石头。
        // 石头能看见 -> 思索场景渲染没问题，空场景是结构没加载进来；
        // 石头也看不见 -> 问题在渲染/世界这一层。验证完删掉。
        scene.world().setBlock(new BlockPos(2, 4, 2), Blocks.GLASS.defaultBlockState(), false);
        scene.world().setBlock(new BlockPos(3, 4, 2), Blocks.STONE.defaultBlockState(), false);

        // DIAG：探针二版——createEntity 的 Function 在播放时拿到真正的 PonderLevel，
        // 直接看它里面到底有多少方块、范围在哪、几处关键坐标是什么。
        // modifyBlock 那版没打出日志，它受 getBounds().isInside 限制，bounds 为空就直接跳过，
        // 所以不能用来判断“结构在不在”。
        scene.world().createEntity(level -> {
            if (level instanceof com.zurrtum.create.client.ponder.api.level.PonderLevel ponderLevel) {
                var map = ponderLevel.getBlockMap();
                logPonder("blockMap.size", map.size());
                logPonder("bounds", ponderLevel.getBounds());
                int shown = 0;
                for (var entry : map.entrySet()) {
                    if (shown++ >= 6) {
                        break;
                    }
                    logPonder("entry" + shown, entry.getKey() + " -> " + entry.getValue());
                }
                logPonder("(0,0,0)", ponderLevel.getBlockState(new BlockPos(0, 0, 0)));
                logPonder("(5,4,1)", ponderLevel.getBlockState(new BlockPos(5, 4, 1)));
            }
            return new net.minecraft.world.entity.item.ItemEntity(level, 0.5, 1, 0.5, net.minecraft.world.item.ItemStack.EMPTY);
        });
        // DIAG：另一条路径——独立区段，一次性露出整块结构（0..9, 0..7, 0..9）
        scene.world().showIndependentSectionImmediately(util.select().fromTo(0, 0, 0, 9, 7, 9));
        for (int i = 1; i < 9; i++) {
            scene.world().showSection(util.select().layer(i), Direction.DOWN);
            scene.addKeyframe();
            scene.idle(10);
        }

        // DIAG：探针三版
        // 1) 露出后（区段展开之后）再读一次方块状态，判断"露出来"有没有把方块从 air 恢复
        // 2) 让那块玻璃改走区段路径：showSection 会把方块从世界挪进 WorldSectionElement。
        //    玻璃随即消失且不再回来 -> 区段渲染这条链坏了；玻璃还在 -> 区段路径本身没问题
        scene.world().createEntity(level -> {
            if (level instanceof com.zurrtum.create.client.ponder.api.level.PonderLevel ponderLevel) {
                logPonder("after-reveal (0,0,0)", ponderLevel.getBlockState(new BlockPos(0, 0, 0)));
                logPonder("after-reveal (1,1,1)", ponderLevel.getBlockState(new BlockPos(1, 1, 1)));
                logPonder("after-reveal (5,4,1)", ponderLevel.getBlockState(new BlockPos(5, 4, 1)));
            }
            return new net.minecraft.world.entity.item.ItemEntity(level, 0.5, 1, 0.5, net.minecraft.world.item.ItemStack.EMPTY);
        });
        scene.world().showSection(util.select().fromTo(2, 4, 2, 2, 4, 2), Direction.DOWN);
        scene.addKeyframe();
        scene.idle(20);

        BlockPos pos = new BlockPos(5, 4, 1);
        Selection clickPos = util.select().position(pos);

        scene.overlay().showOutlineWithText(clickPos, 50)
                .colored(PonderPalette.BLUE)
                .placeNearTarget()
                .pointAt(util.vector().blockSurface(pos, Direction.NORTH, 0.25f))
                .text("Use Gohei click here to build the altar");

        scene.idle(60);

        scene.overlay().showOutlineWithText(clickPos, 50)
                .colored(PonderPalette.BLUE)
                .placeNearTarget()
                .pointAt(util.vector().blockSurface(pos, Direction.NORTH, 0.25f))
                .text("Paying attention to the direction of the click");
    }
}
