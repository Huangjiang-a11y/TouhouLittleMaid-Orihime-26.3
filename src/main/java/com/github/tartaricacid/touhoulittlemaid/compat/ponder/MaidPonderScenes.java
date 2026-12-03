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

        // 结构从 y=0 开始：第 0 层就是那 100 块白混凝土底座，原来从 1 开始，
        // 底座一直没露过面。每层方块数：0 层 100、1~3 层各 8、4 层 6、5 层 2、6 层 6，共 138。
        for (int i = 0; i < 7; i++) {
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
