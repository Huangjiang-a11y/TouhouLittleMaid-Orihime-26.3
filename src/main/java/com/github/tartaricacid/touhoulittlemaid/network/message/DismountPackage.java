package com.github.tartaricacid.touhoulittlemaid.network.message;

import com.github.tartaricacid.touhoulittlemaid.entity.item.EntityBroom;
import com.github.tartaricacid.touhoulittlemaid.entity.passive.EntityMaid;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;

import java.util.List;

import static com.github.tartaricacid.touhoulittlemaid.util.IdentifierUtil.modLoc;

public record DismountPackage(int action) implements CustomPacketPayload {
    public static final int DISMOUNT_BROOM = 1;
    /**
     * 玩家骑着女仆、手里拿鞍再右键时，请求服务端把她放下。
     * 客户端本地已经放下（CancelSaddleMaidEvent 返回 FAIL），但 Fabric 的 UseItemCallback
     * 在 FAIL 时不会把这次右键发给服务端，服务端不放下的话两只女仆的位置就对不上。
     */
    public static final int EJECT_MAID = 2;
    public static final CustomPacketPayload.Type<DismountPackage> TYPE = new CustomPacketPayload.Type<>(modLoc("dismount"));
    public static final StreamCodec<RegistryFriendlyByteBuf, DismountPackage> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.VAR_INT, DismountPackage::action,
            DismountPackage::new
    );

    public static void handle(DismountPackage message, ServerPlayNetworking.Context context) {
        ServerPlayer sender = context.player();
        context.server().execute(() -> onHandle(message, sender));
    }

    private static void onHandle(DismountPackage message, ServerPlayer sender) {
        // 处理卸载扫帚的逻辑
        if (message.action() == DISMOUNT_BROOM && sender.getVehicle() instanceof EntityBroom) {
            sender.stopRiding();
        }
        if (message.action() == EJECT_MAID) {
            for (Entity passenger : List.copyOf(sender.getPassengers())) {
                if (passenger instanceof EntityMaid) {
                    passenger.stopRiding();
                }
            }
        }
    }

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}