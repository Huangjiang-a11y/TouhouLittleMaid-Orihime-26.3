package com.github.tartaricacid.touhoulittlemaid.compat.sbackpack;

import net.minecraft.world.item.ItemStack;
import net.p3pp3rf1y.sophisticatedbackpacks.backpack.BackpackItem;

/**
 * 与精妙背包类直接打交道的那一层单独放这里，只有确认模组存在后才会被加载。
 */
public final class SBackpackCompatInner {
    private SBackpackCompatInner() {
    }

    static boolean isBackpack(ItemStack stack) {
        return stack.getItem() instanceof BackpackItem;
    }
}
