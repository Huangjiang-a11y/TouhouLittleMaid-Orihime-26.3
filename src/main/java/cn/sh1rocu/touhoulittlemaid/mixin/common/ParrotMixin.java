package cn.sh1rocu.touhoulittlemaid.mixin.common;

import com.github.tartaricacid.touhoulittlemaid.entity.passive.EntityMaid;
import com.github.tartaricacid.touhoulittlemaid.init.InitSounds;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.animal.parrot.Parrot;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Mutable;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.HashMap;
import java.util.Map;

@Mixin(Parrot.class)
public class ParrotMixin {
    @Shadow
    @Final
    @Mutable
    private static Map<EntityType<?>, SoundEvent> MOB_SOUND_MAP;

    @Inject(method = "<clinit>", at = @At("TAIL"))
    private static void tlm$addSound(CallbackInfo ci) {
        // 26.4.1 原版 MOB_SOUND_MAP 是 ImmutableMap，先复制为可变 Map 再替换字段
        Map<EntityType<?>, SoundEvent> map = new HashMap<>(MOB_SOUND_MAP);
        map.put(EntityMaid.TYPE, InitSounds.MAID_IDLE);
        MOB_SOUND_MAP = map;
    }
}
