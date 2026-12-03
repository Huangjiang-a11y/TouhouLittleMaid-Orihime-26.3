package com.github.tartaricacid.touhoulittlemaid.entity.misc;

import com.github.tartaricacid.touhoulittlemaid.entity.passive.EntityMaid;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.TamableAnimal;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.npc.Npc;

public final class DefaultMonsterType {
    public static MonsterType getMonsterType(LivingEntity target) {
        // 如果继承了 Enemy 接口，那就是敌对生物
        if (target instanceof Enemy) {
            return MonsterType.HOSTILE;
        }

        // 如果是玩家、宠物、NPC、归为友好
        if (target instanceof TamableAnimal || target instanceof Npc) {
            return MonsterType.FRIENDLY;
        }

        // 否则归为中立
        return MonsterType.NEUTRAL;
    }

    public static boolean canAttack(EntityMaid maid, LivingEntity target, MonsterType monsterType) {
        // 友好生物，无论什么情况不攻击
        if (monsterType == MonsterType.FRIENDLY) {
            return false;
        }

        // 中立生物，只有玩家攻击的，或者攻击过玩家的才会攻击
        if (monsterType == MonsterType.NEUTRAL) {
            return checkNeutral(maid, target);
        }

        // 其他的，那只有敌对了，攻击
        return true;
    }

    private static boolean checkNeutral(EntityMaid maid, LivingEntity target) {
        // 只看女仆自己有没有被这个中立生物打过，不再继承主人的恩怨：
        // 主人打过 / 打过主人的中立生物，女仆都不再主动去找它算账。
        LivingEntity maidLastHurtByMob = maid.getLastHurtByMob();
        return target.equals(maidLastHurtByMob);
    }
}
