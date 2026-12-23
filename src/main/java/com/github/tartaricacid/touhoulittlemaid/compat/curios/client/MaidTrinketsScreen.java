package com.github.tartaricacid.touhoulittlemaid.compat.curios.client;

import com.github.tartaricacid.touhoulittlemaid.client.gui.entity.maid.AbstractMaidContainerGui;
import com.github.tartaricacid.touhoulittlemaid.client.gui.entity.maid.backpack.IBackpackContainerScreen;
import com.github.tartaricacid.touhoulittlemaid.compat.curios.menu.MaidTrinketsContainer;
import com.github.tartaricacid.touhoulittlemaid.entity.passive.TabIndex;
import com.github.tartaricacid.touhoulittlemaid.network.message.OpenMaidGuiPackage;
import com.github.tartaricacid.touhoulittlemaid.util.GuiTools;
import com.github.tartaricacid.touhoulittlemaid.util.IdentifierUtil;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.player.Inventory;

/**
 * 女仆饰品页：背景复用官方 26.1 的 maid_gui_curios.png，
 * 左侧是盔甲/主副手槽，右侧是 6 列 × N 行的 Trinkets 槽位。
 */
public class MaidTrinketsScreen extends AbstractMaidContainerGui<MaidTrinketsContainer> implements IBackpackContainerScreen {
    private static final Identifier CURIOS_BG = IdentifierUtil.modLoc("textures/gui/maid_gui_curios.png");

    public MaidTrinketsScreen(MaidTrinketsContainer container, Inventory inventory, Component title) {
        super(container, inventory, title, 256, 256);
    }

    @Override
    protected void initAdditionWidgets() {
        // 回到女仆饰品（Bauble）页
        this.addRenderableWidget(this.getBaubleButton(menu.getMaid(), leftPos, topPos));
        // 关闭饰品页，回到背包主页
        this.addRenderableWidget(new CuriosButton(leftPos, topPos, true, button -> {
            OpenMaidGuiPackage message = new OpenMaidGuiPackage(menu.getMaid().getId(), TabIndex.MAIN);
            ClientPlayNetworking.send(message);
        }));
    }

    @Override
    public void extractBackground(GuiGraphicsExtractor graphics) {
        int mouseX = graphics.mouseX();
        int mouseY = graphics.mouseY();
        float partialTick = graphics.partialTicks();
        super.extractBackground(graphics);

        // 护甲、主手、副手背景
        GuiTools.guiBlit(graphics, CURIOS_BG, leftPos + 85, topPos + 36, 0, 0, 57, 58);

        int slotCount = menu.getTrinketSlotCount();
        if (slotCount <= 0) {
            return;
        }
        int rows = (slotCount - 1) / 6;
        int width = (slotCount - 1) % 6 * 18 + 18;
        if (rows > 0) {
            // 前 n-1 行完整行
            int height = rows * 18;
            GuiTools.guiBlit(graphics, CURIOS_BG, leftPos + 142, topPos + 36, 57, 0, 108, height);
            // 最后一行只画实际槽位宽度
            GuiTools.guiBlit(graphics, CURIOS_BG, leftPos + 142, topPos + 36 + height, 57, height, width, 18);
        } else {
            GuiTools.guiBlit(graphics, CURIOS_BG, leftPos + 142, topPos + 36, 57, 0, width, 18);
        }
    }
}
