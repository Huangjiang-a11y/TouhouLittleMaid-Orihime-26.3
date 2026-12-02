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

public class MaidPonderScenes {
    public static void register(PonderSceneRegistrationHelper<Identifier> registrationHelper) {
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
        scene.world().setBlock(new net.minecraft.core.BlockPos(2, 4, 2),
                net.minecraft.world.level.block.Blocks.GLASS.defaultBlockState(), false);
        scene.world().setBlock(new net.minecraft.core.BlockPos(3, 4, 2),
                net.minecraft.world.level.block.Blocks.RED_CONCRETE.defaultBlockState(), false);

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
