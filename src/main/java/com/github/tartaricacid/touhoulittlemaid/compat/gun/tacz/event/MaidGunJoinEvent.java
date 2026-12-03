package com.github.tartaricacid.touhoulittlemaid.compat.gun.tacz.event;

import com.github.tartaricacid.touhoulittlemaid.entity.passive.EntityMaid;
import com.tacz.guns.api.entity.IGunOperator;
import com.tacz.guns.api.item.IGun;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;

/**
 * 女仆进入世界（首次加载、换维度、从存档重新载入）时，给手里的枪做一次操作状态初始化。
 * <p>
 * TaCZ 1.2.0 起，{@code ShooterDataHolder} 里的 {@code currentGunItem} / {@code currentGunId} /
 * {@code drawGeneration} 全部是「必须在 draw（切枪）之后才有值」的运行时状态；玩家靠客户端补发的
 * draw 包、重生与换维度时上游自己的 {@code initialData()} 补齐，而女仆这种非玩家实体没有任何地方
 * 替她补 —— 于是刚进世界时 {@code shoot} 一路返回 {@code NOT_DRAW}，表现就是「女仆不开枪，
 * 重新装卸一次武器才开火」（装卸会触发 {@code MaidGunEquipEvent} 里的 draw）。
 * <p>
 * 这里在实体加载事件里对持枪女仆调用一次 {@code initialData()}：它只重置状态机并把
 * {@code currentGunItem} 重新绑定为 {@code () -> getMainHandItem()}，不产生切枪冷却，
 * 也不发网络包，等价于上游给玩家在重生/换维度时做的那一步。
 */
public class MaidGunJoinEvent {
    public void onEntityJoin(Entity entity, ServerLevel level) {
        if (!(entity instanceof EntityMaid maid)) {
            return;
        }
        if (!(maid.getMainHandItem().getItem() instanceof IGun)) {
            return;
        }
        IGunOperator.fromLivingEntity(maid).initialData();
    }
}
