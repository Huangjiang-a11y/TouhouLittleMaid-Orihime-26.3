package com.github.tartaricacid.touhoulittlemaid.client.gui.block;

import com.github.tartaricacid.touhoulittlemaid.api.client.render.MaidRenderState;
import com.github.tartaricacid.touhoulittlemaid.blockentity.BlockEntityModelSwitcher;
import com.github.tartaricacid.touhoulittlemaid.client.gui.entity.detail.MaidModelDetailsGui;
import com.github.tartaricacid.touhoulittlemaid.client.gui.entity.model.AbstractModelGui;
import com.github.tartaricacid.touhoulittlemaid.client.resource.loader.CustomPackLoader;
import com.github.tartaricacid.touhoulittlemaid.client.resource.pojo.MaidModelInfo;
import com.github.tartaricacid.touhoulittlemaid.client.util.PreviewRenderStateCache;
import com.github.tartaricacid.touhoulittlemaid.entity.passive.EntityMaid;
import com.github.tartaricacid.touhoulittlemaid.util.EntityCacheUtil;
import com.github.tartaricacid.touhoulittlemaid.util.migrate.ScreenUtil;
import net.fabricmc.fabric.api.client.screen.v1.Screens;
import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.level.Level;
import org.apache.commons.lang3.StringUtils;

import java.util.List;

import static com.github.tartaricacid.touhoulittlemaid.client.resource.models.SpecialMaidModelResolver.EASTER_EGG_MODEL;
import static com.github.tartaricacid.touhoulittlemaid.util.EntityCacheUtil.clearMaidDataResidue;

public class ModelSwitcherModelGui extends AbstractModelGui<EntityMaid, MaidModelInfo> {
    private static int PAGE_INDEX = 0;
    private static int PACK_INDEX = 0;
    private static int ROW_INDEX = 0;
    private final BlockEntityModelSwitcher.ModeInfo infoIn;
    private final ModelSwitcherGui modelSwitcherGui;

    public ModelSwitcherModelGui(EntityMaid maid, BlockEntityModelSwitcher.ModeInfo infoIn, ModelSwitcherGui modelSwitcherGui) {
        super(maid, CustomPackLoader.MAID_MODELS.getPackList());
        this.infoIn = infoIn;
        this.modelSwitcherGui = modelSwitcherGui;
    }

    @Override
    protected void drawLeftEntity(GuiGraphicsExtractor graphics, int middleX, int middleY, float mouseX, float mouseY) {
        float renderItemScale = CustomPackLoader.MAID_MODELS.getModelRenderItemScale(entity.getModelId());
        int centerX = (middleX - 256 / 2) / 2;
        int yOffset = (int) (45 * (renderItemScale - 1));
        PreviewRenderStateCache.extractEntityInInventoryFollowsMouse(
                graphics,
                centerX - 100,
                middleY - 100,
                centerX + 100,
                middleY + 200 - yOffset,
                (int) (45 * renderItemScale),
                0.1F,
                mouseX,
                mouseY,
                entity);
    }

    @Override
    protected void drawRightEntity(GuiGraphicsExtractor graphics, int posX, int posY, MaidModelInfo modelItem) {
        drawEntity(graphics, posX, posY, modelItem);
    }

    @Override
    protected void openDetailsGui(EntityMaid maid, MaidModelInfo modelInfo) {
        if (minecraft != null && modelInfo.getEasterEgg() == null) {
            ScreenUtil.setScreen(new MaidModelDetailsGui(maid, modelInfo));
        }
    }

    @Override
    protected void notifyModelChange(EntityMaid maid, MaidModelInfo info) {
        if (info.getEasterEgg() == null) {
            maid.setModelId(info.getModelId().toString());
            infoIn.setModelId(info.getModelId());
            ScreenUtil.setScreen(this.modelSwitcherGui);
        }
    }

    @Override
    protected void addModelCustomTips(MaidModelInfo modelItem, List<Component> tooltips) {
        String useSoundPackId = modelItem.getUseSoundPackId();
        if (StringUtils.isNotBlank(useSoundPackId)) {
            tooltips.add(Component.translatable("gui.touhou_little_maid.skin.tooltips.maid_use_sound_pack_id", useSoundPackId)
                    .withStyle(ChatFormatting.GOLD));
        }
    }

    @Override
    protected int getPageIndex() {
        return PAGE_INDEX;
    }

    @Override
    protected void setPageIndex(int pageIndex) {
        PAGE_INDEX = pageIndex;
    }

    @Override
    protected int getPackIndex() {
        return PACK_INDEX;
    }

    @Override
    protected void setPackIndex(int packIndex) {
        PACK_INDEX = packIndex;
    }

    @Override
    protected int getRowIndex() {
        return ROW_INDEX;
    }

    @Override
    protected void setRowIndex(int rowIndex) {
        ROW_INDEX = rowIndex;
    }

    private void drawEntity(GuiGraphicsExtractor graphics, int posX, int posY, MaidModelInfo modelItem) {
        Level world = Screens.getMinecraft(this).level;
        if (world == null) {
            return;
        }

        String modelId = modelItem.getEasterEgg() != null ? EASTER_EGG_MODEL : modelItem.getModelId().toString();
        // 每个模型一份预览实体：GeckoLib 的渲染数据按实体实例池化，共用一个实例会互相污染
        EntityMaid maid = EntityCacheUtil.getMaidPreview(modelId, world);
        maid.renderState = MaidRenderState.GUI;

        clearMaidDataResidue(maid, false);
        maid.setModelId(modelId);

        int x1 = posX - 10;
        int y1 = posY - 32;
        int x2 = posX + 10;
        int y2 = posY + 12;
        int scale = (int) (12 * modelItem.getRenderItemScale());
        float yOffset = 0.1F;
        float mouseX = posX + 25;
        float mouseY = posY + 5;

        boolean gecko = CustomPackLoader.MAID_MODELS.getInfo(modelId)
                .map(MaidModelInfo::isGeckoModel).orElse(false);
        if (gecko) {
            // Gecko 的渲染数据在 submit 里画完就 close，活不过一帧，只能每帧重新提取
            PreviewRenderStateCache.extractEntityInInventoryFollowsMouse(
                    graphics, x1, y1, x2, y2, scale, yOffset, mouseX, mouseY, maid);
            return;
        }

        // 基岩模型：渲染状态是值拷贝，按 modelId 缓存，省掉每帧的 extract
        EntityRenderState state = PreviewRenderStateCache.getOrExtract("maid|" + modelId, world,
                () -> {
                    EntityRenderState fresh = Screens.getMinecraft(this).getEntityRenderDispatcher()
                            .extractEntity(maid, 1.0F);
                    fresh.shadowPieces.clear();
                    fresh.outlineColor = 0;
                    return fresh;
                },
                s -> true);
        if (state != null) {
            PreviewRenderStateCache.drawFollowsMouse(graphics, x1, y1, x2, y2, scale, yOffset, mouseX, mouseY, state);
        }
    }
}
