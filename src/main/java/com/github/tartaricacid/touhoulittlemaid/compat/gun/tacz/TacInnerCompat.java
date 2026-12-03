package com.github.tartaricacid.touhoulittlemaid.compat.gun.tacz;

import com.github.tartaricacid.touhoulittlemaid.TouhouLittleMaid;
import com.github.tartaricacid.touhoulittlemaid.config.subconfig.MaidConfig;
import com.github.tartaricacid.touhoulittlemaid.entity.passive.EntityMaid;
import com.github.tartaricacid.touhoulittlemaid.util.ItemsUtil;
import com.tacz.guns.api.TimelessAPI;
import com.tacz.guns.api.entity.IGunOperator;
import com.tacz.guns.api.entity.ShootResult;
import com.tacz.guns.api.item.GunTabType;
import com.tacz.guns.api.item.IAmmo;
import com.tacz.guns.api.item.IGun;
import com.tacz.guns.api.item.gun.FireMode;
import com.tacz.guns.resource.index.CommonGunIndex;
import com.tacz.guns.resource.pojo.data.gun.GunData;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.behavior.BehaviorUtils;
import net.minecraft.world.item.ItemStack;

import javax.annotation.Nullable;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.WeakHashMap;

import static com.github.tartaricacid.touhoulittlemaid.api.task.IRangedAttackTask.targetConditionsTest;

public class TacInnerCompat {
    @Nullable
    static Identifier getGunId(ItemStack stack) {
        IGun iGun = IGun.getIGunOrNull(stack);
        if (iGun != null) {
            return iGun.getGunId(stack);
        }
        return null;
    }

    static boolean isGun(ItemStack itemStack) {
        return itemStack.getItem() instanceof IGun;
    }

    static boolean canSee(EntityMaid maid, LivingEntity target) {
        ItemStack handItem = maid.getMainHandItem();
        IGun iGun = IGun.getIGunOrNull(handItem);
        if (iGun == null) {
            return BehaviorUtils.canSee(maid, target);
        }
        Identifier gunId = iGun.getGunId(handItem);
        return TimelessAPI.getCommonGunIndex(gunId).map(index -> {
            String type = index.getType();
            // 狙击枪？用远距离模式
            String sniper = GunTabType.SNIPER.name().toLowerCase(Locale.ENGLISH);
            if (sniper.equals(type)) {
                return targetConditionsTest(maid, target, MaidConfig.MAID_GUN_LONG_DISTANCE);
            }
            // 霰弹枪？手枪？冲锋枪？近距离模式
            String shotgun = GunTabType.SHOTGUN.name().toLowerCase(Locale.ENGLISH);
            String pistol = GunTabType.PISTOL.name().toLowerCase(Locale.ENGLISH);
            String smg = GunTabType.SMG.name().toLowerCase(Locale.ENGLISH);
            if (shotgun.equals(type) || pistol.equals(type) || smg.equals(type)) {
                return targetConditionsTest(maid, target, MaidConfig.MAID_GUN_NEAR_DISTANCE);
            }
            // 其他情况，中等距离
            return targetConditionsTest(maid, target, MaidConfig.MAID_GUN_MEDIUM_DISTANCE);
        }).orElse(BehaviorUtils.canSee(maid, target));
    }

    static int performGunAttack(EntityMaid shooter, LivingEntity target, ItemStack gunItem) {
        IGun iGun = IGun.getIGunOrNull(gunItem);
        if (iGun == null) {
            return 100;
        }
        Identifier gunId = iGun.getGunId(gunItem);
        Optional<CommonGunIndex> optional = TimelessAPI.getCommonGunIndex(gunId);
        if (optional.isEmpty()) {
            return 100;
        }
        CommonGunIndex gunIndex = optional.get();
        GunData gunData = gunIndex.getGunData();

        double x = target.getX() - shooter.getX();
        double y = target.getEyeY() - shooter.getEyeY();
        double z = target.getZ() - shooter.getZ();

        float yaw = (float) -Math.toDegrees(Math.atan2(x, z));
        float pitch = (float) -Math.toDegrees(Math.atan2(y, Math.sqrt(x * x + z * z)));

        float radius = shooter.getHomeRadius();

        IGunOperator gunOperator = IGunOperator.fromLivingEntity(shooter);

        // TaCZ 1.2.0 的 gunScriptFailed：枪包 Lua 脚本抛错后，该实体的整套枪械操作会被冻结，
        // 直到下一次 draw（对玩家来说是重新切枪，对女仆来说就得玩家手动装卸武器）才恢复。
        // 女仆没有人替她按这个键，这里代替 draw 做一次状态初始化，避免「一枪不开」。
        if (gunOperator.getDataHolder().gunScriptFailed && tryRecoverGunState(shooter, gunOperator, "gun script failed")) {
            return Math.round(gunData.getDrawTime() * 20) + 2;
        }

        ShootResult result = gunOperator.shoot(() -> pitch, () -> yaw);

        // 1.2.0 新增的身份/代际守卫在状态没初始化好时统一返回 UNKNOWN_FAIL；
        // 与 NOT_DRAW 一样，属于「重装一次武器就能好」的那类状态问题，替女仆自动重来一次。
        if (result == ShootResult.UNKNOWN_FAIL && tryRecoverGunState(shooter, gunOperator, "shoot returned UNKNOWN_FAIL")) {
            return Math.round(gunData.getDrawTime() * 20) + 2;
        }

        if (result == ShootResult.ID_NOT_EXIST || result == ShootResult.NOT_GUN) {
            return 100;
        }

        // 如果是狙击枪，应用瞄准
        String sniper = GunTabType.SNIPER.name().toLowerCase(Locale.ENGLISH);
        if (gunIndex.getType().equals(sniper) && !gunOperator.getSynIsAiming()) {
            gunOperator.aim(true);
            // 多加 2 tick，用来平衡延迟
            return Math.round(gunData.getAimTime() * 20) + 2;
        }

        // 如果是非狙击枪，超出 radius 范围，那么也瞄准
        if (!gunIndex.getType().equals(sniper)) {
            float distance = shooter.distanceTo(target);
            if (distance <= radius && gunOperator.getSynIsAiming()) {
                gunOperator.aim(false);
                // 多加 2 tick，用来平衡延迟
                return Math.round(gunData.getAimTime() * 20) + 2;
            }
            if (distance > radius && !gunOperator.getSynIsAiming()) {
                gunOperator.aim(true);
                // 多加 2 tick，用来平衡延迟
                return Math.round(gunData.getAimTime() * 20) + 2;
            }
        }

        if (result == ShootResult.NOT_DRAW) {
            gunOperator.draw(shooter::getMainHandItem);
            // 多加 2 tick，用来平衡延迟
            return Math.round(gunData.getDrawTime() * 20) + 2;
        }

        if (result == ShootResult.NEED_BOLT) {
            gunOperator.bolt();
            return Math.round(gunData.getBoltActionTime() * 20) + 2;
        }

        if (result == ShootResult.NO_AMMO) {
            // reload 不会触发 MaidRequestItemEvent，此处手动请求弹药
            var availableInv = shooter.getAvailableInv(true);
            ItemsUtil.findStackSlot(availableInv, stack -> {
                IAmmo ammo = IAmmo.getIAmmoOrNull(stack);
                return ammo != null && ammo.isAmmoOfGun(gunItem, stack);
            });
            gunOperator.reload();
            float emptyTime = gunData.getReloadData().getCooldown().getEmptyTime();
            return Math.round(emptyTime * 20) + 2;
        }

        FireMode fireMode = iGun.getFireMode(gunItem);
        if (fireMode == FireMode.SEMI || fireMode == FireMode.BURST) {
            return 10 + shooter.getRandom().nextInt(5);
        }

        return 2;
    }

    private static final Map<EntityMaid, Integer> LAST_RECOVER_TICK = new WeakHashMap<>();
    private static final int RECOVER_INTERVAL_TICKS = 40;

    /**
     * 女仆版「重新切一次枪」：只做 initialData()，重置 1.2.0 的状态机字段并把 currentGunItem
     * 重新绑定到主手，不产生切枪冷却、不发网络包。按 40 tick 限流，避免脚本持续报错时每 tick 重来。
     */
    private static boolean tryRecoverGunState(EntityMaid maid, IGunOperator operator, String reason) {
        int now = maid.tickCount;
        Integer last = LAST_RECOVER_TICK.get(maid);
        if (last != null && now >= last && now - last < RECOVER_INTERVAL_TICKS) {
            return false;
        }
        LAST_RECOVER_TICK.put(maid, now);
        operator.initialData();
        TouhouLittleMaid.LOGGER.warn("Maid {} gun operation state re-initialized: {}", maid.getUUID(), reason);
        return true;
    }

    static void stopAim(EntityMaid maid) {
        ItemStack mainHandItem = maid.getMainHandItem();
        IGun iGun = IGun.getIGunOrNull(mainHandItem);
        if (iGun == null) {
            return;
        }
        Identifier gunId = iGun.getGunId(mainHandItem);
        TimelessAPI.getCommonGunIndex(gunId).ifPresent(gunIndex -> {
            IGunOperator gunOperator = IGunOperator.fromLivingEntity(maid);
            if (gunOperator.getSynIsAiming()) {
                gunOperator.aim(false);
            }
        });
    }
}