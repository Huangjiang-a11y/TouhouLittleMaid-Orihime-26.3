package com.github.tartaricacid.touhoulittlemaid.event;

import com.github.tartaricacid.touhoulittlemaid.entity.passive.EntityMaid;
import com.github.tartaricacid.touhoulittlemaid.network.message.DismountPackage;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;

public class CancelSaddleMaidEvent {
    public static InteractionResult onItemRightClick(Player player, Level world, InteractionHand hand) {
        ItemStack itemStack = player.getItemInHand(hand);
        if (player.getFirstPassenger() instanceof EntityMaid && itemStack.is(Items.SADDLE)) {
            player.ejectPassengers();
            if (world.isClientSide()) {
                sendEjectToServer();
            }
            return InteractionResult.FAIL;
        }
        return InteractionResult.PASS;
    }

    /**
     * 把这次右键补发给服务端，让服务端也放下女仆。
     * <p>
     * Fabric 的 {@code UseItemCallback} 只在返回 SUCCESS 时才把使用物品的包发出去，返回 FAIL 时
     * 只在客户端生效。服务端不知道要放下，客户端那只女仆的位置又不会从服务端同步回来，
     * 于是抱着跳起再放下时她会定格在半空，而服务端那边她还骑在玩家身上。
     * <p>
     * 客户端仍然返回 FAIL，所以不挥手、也不会把这次右键交给副手；服务端收到包后只做
     * “把女仆乘客放下来”这一件事。
     */
    @Environment(EnvType.CLIENT)
    private static void sendEjectToServer() {
        ClientPlayNetworking.send(new DismountPackage(DismountPackage.EJECT_MAID));
    }
}
