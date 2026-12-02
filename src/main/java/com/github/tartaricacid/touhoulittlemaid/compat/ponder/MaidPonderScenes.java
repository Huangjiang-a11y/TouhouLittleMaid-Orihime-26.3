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

        // DIAG：探针——结构理论上落在 (0,0,0)=白混凝土、(5,4,1)=红羊毛。
        // 播放时把这两个位置的真实状态打进日志，从而判断 placeInWorld 到底放了没放。
        scene.world().modifyBlock(new BlockPos(0, 0, 0), st -> {
            logPonder("(0,0,0)", st);
            return st;
        }, false);
        scene.world().modifyBlock(new BlockPos(5, 4, 1), st -> {
            logPonder("(5,4,1)", st);
            return st;
        }, false);
        // DIAG：另一条路径——独立区段，一次性露出整块结构（0..9, 0..7, 0..9）
        scene.world().showIndependentSectionImmediately(util.select().fromTo(0, 0, 0, 9, 7, 9));
        for (int i = 1; i < 9; i++) {
            scene.world().showSection(util.select().layer(i), Direction.DOWN);
            scene.addKeyframe();
            scene.idle(10);
        }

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
