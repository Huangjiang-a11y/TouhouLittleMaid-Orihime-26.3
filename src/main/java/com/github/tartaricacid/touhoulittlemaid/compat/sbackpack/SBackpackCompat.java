package com.github.tartaricacid.touhoulittlemaid.compat.sbackpack;

import cn.sh1rocu.touhoulittlemaid.TouhouLittleMaidFabric;
import com.github.tartaricacid.touhoulittlemaid.api.event.InteractMaidEvent;
import com.github.tartaricacid.touhoulittlemaid.api.event.MaidTickEvent;
import com.github.tartaricacid.touhoulittlemaid.compat.extracontainer.BackpackProvider;
import com.github.tartaricacid.touhoulittlemaid.compat.extracontainer.ContainerRef;
import com.github.tartaricacid.touhoulittlemaid.compat.extracontainer.ExtraContainerManager;
import com.github.tartaricacid.touhoulittlemaid.compat.sbackpack.curios.SBackpackSlotRef;
import net.minecraft.world.item.ItemStack;

/**
 * 精妙背包（Sophisticated Backpacks，非官方 Fabric 续作）兼容。
 * <p>
 * 与上游 1.21 的差别只在两处，都写在各自的实现里：
 * 一是 NeoForge 事件总线换成 Fabric 的 {@link InteractMaidEvent} 回调；
 * 二是流体接口换成 Fabric Transfer API（见 {@link BackpackRightClickMaidEvent}）。
 */
public final class SBackpackCompat {
    public static final String ID = "sophisticatedbackpacks";
    private static boolean loaded = false;

    private SBackpackCompat() {
    }

    public static void init() {
        loaded = true;
        // 放在 HIGH 阶段：先于女仆自己的背包/开界面处理器，避免被提前取消
        InteractMaidEvent.CALLBACK.register(TouhouLittleMaidFabric.HIGH, BackpackRightClickMaidEvent::onClickMaid);
        MaidTickEvent.CALLBACK.register(MaidXpPumpHandler::onMaidTick);
        ExtraContainerManager.register(new SBackpackProvider());
    }

    public static boolean isLoaded() {
        return loaded;
    }

    public static boolean isBackpack(ItemStack stack) {
        return loaded && SBackpackCompatInner.isBackpack(stack);
    }

    private static final class SBackpackProvider implements BackpackProvider {
        @Override
        public boolean isBackpack(ItemStack stack) {
            return SBackpackCompatInner.isBackpack(stack);
        }

        @Override
        public ContainerRef createSlotRef(String slotType, int slotIndex) {
            return new SBackpackSlotRef(slotType, slotIndex);
        }
    }
}
