package com.github.tartaricacid.touhoulittlemaid.client.renderer.item;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.item.properties.numeric.RangeSelectItemModelProperty;
import net.minecraft.world.entity.ItemOwner;
import net.minecraft.world.item.ItemStack;

/**
 * 给「逐帧贴图 + 逐帧模型」的动画图标提供帧号，配合原版 {@code minecraft:range_dispatch} 使用。
 * <p>
 * 26.3 的原版物品没有一个依赖 .png.mcmeta 的贴图动画（items 图集里只有我们那 19 个 animated
 * sprite，而它们在 GUI 图标快照里永远停在第 0 帧），钟表/指南针用的是「每帧一张贴图 + 一个模型 +
 * range_dispatch 按值选模型」这条路。这里照抄同一套，值换成 {@code gameTime / frametime % frames}。
 * <p>
 * 模型 JSON：{@code {"type":"minecraft:range_dispatch","property":"touhou_little_maid:game_time_cycle",
 * "frametime":4,"frames":10,"entries":[{"threshold":0,"model":{...}},...]}}
 */
public record GameTimeCycleProperty(int frametime, int frames) implements RangeSelectItemModelProperty {
    public static final MapCodec<GameTimeCycleProperty> CODEC = RecordCodecBuilder.mapCodec(instance -> instance.group(
            Codec.INT.optionalFieldOf("frametime", 4).forGetter(GameTimeCycleProperty::frametime),
            Codec.INT.fieldOf("frames").forGetter(GameTimeCycleProperty::frames)
    ).apply(instance, GameTimeCycleProperty::new));

    @Override
    public float get(ItemStack stack, ClientLevel level, ItemOwner owner, int seed) {
        if (level == null || this.frames <= 1) {
            return 0.0F;
        }
        long step = level.getGameTime() / Math.max(1, this.frametime);
        return Math.floorMod((int) step, this.frames);
    }

    @Override
    public MapCodec<? extends RangeSelectItemModelProperty> type() {
        return CODEC;
    }
}
