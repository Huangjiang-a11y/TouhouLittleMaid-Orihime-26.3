package com.github.tartaricacid.touhoulittlemaid.item.bauble;

import cn.sh1rocu.touhoulittlemaid.util.transfer.ItemUtil;
import com.github.tartaricacid.touhoulittlemaid.advancements.maid.TriggerType;
import com.github.tartaricacid.touhoulittlemaid.api.bauble.IMaidBauble;
import com.github.tartaricacid.touhoulittlemaid.api.event.MaidAttackEvent;
import com.github.tartaricacid.touhoulittlemaid.entity.passive.EntityMaid;
import com.github.tartaricacid.touhoulittlemaid.init.InitTrigger;
import com.github.tartaricacid.touhoulittlemaid.util.ItemsUtil;
import com.github.tartaricacid.touhoulittlemaid.util.TeleportHelper;
import net.fabricmc.fabric.api.transfer.v1.item.ItemVariant;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.item.ItemStack;

import static cn.sh1rocu.touhoulittlemaid.TouhouLittleMaidFabric.HIGH;

public class NimbleFabricBauble implements IMaidBauble {
    private static final int MAX_RETRY = 16;

    public NimbleFabricBauble() {
        MaidAttackEvent.CALLBACK.register(HIGH, this::onLivingDamage);
    }

    public void onLivingDamage(MaidAttackEvent event) {
        EntityMaid maid = event.getMaid();
        DamageSource source = event.getSource();
        if (!source.is(DamageTypeTags.IS_PROJECTILE)) {
            return;
        }

        int slot = ItemsUtil.getBaubleSlotInMaid(maid, this);
        if (slot < 0) {
            return;
        }
        event.setCanceled(true);

        ItemStack stack = ItemUtil.getStack(maid.getMaidBauble(), slot);
        maid.hurtAndBreak(stack, 1);
        // 最后一点耐久被打掉时 stack 会变成空堆叠；这时必须写回 amount=0，
        // 否则 Fabric 的 ItemVariant.of(空堆叠) + 数量 1 会触发空资源正数量异常。
        maid.getMaidBauble().set(slot,
                stack.isEmpty() ? ItemVariant.blank() : ItemVariant.of(stack),
                stack.getCount());

        for (int i = 0; i < MAX_RETRY; i++) {
            if (TeleportHelper.teleport(maid)) {
                if (maid.getOwner() instanceof ServerPlayer serverPlayer) {
                    InitTrigger.MAID_EVENT.trigger(serverPlayer, TriggerType.USE_NIMBLE_FABRIC);
                }
                return;
            }
        }
    }
}
