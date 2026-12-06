package com.github.tartaricacid.touhoulittlemaid.compat.extracontainer;

import cn.sh1rocu.touhoulittlemaid.util.transfer.ItemUtil;
import com.github.tartaricacid.touhoulittlemaid.entity.passive.EntityMaid;
import net.fabricmc.fabric.api.transfer.v1.item.ItemVariant;
import net.fabricmc.fabric.api.transfer.v1.transaction.Transaction;
import net.minecraft.world.item.ItemStack;

import java.util.function.Predicate;

public class MaidInventoryRef implements ContainerRef {
    @Override
    public boolean containing(EntityMaid maid, ItemStack itemToCheck) {
        // 女仆物品栏不存在 O(1) 复杂度的物品包含方法，只能遍历
        var inv = maid.getAvailableInv(false);
        for (int i = 0; i < inv.size(); i++) {
            ItemStack stackInSlot = ItemUtil.getStack(inv, i);
            if (stackInSlot.isEmpty()) {
                continue;
            }
            if (ItemStack.isSameItemSameComponents(stackInSlot, itemToCheck)) {
                return true;
            }
        }
        return false;
    }

    @Override
    public ItemStack insert(EntityMaid maid, ItemStack itemstack, boolean simulate) {
        try (Transaction tx = Transaction.openOuter()) {
            ItemVariant resource = ItemVariant.of(itemstack);
            var inv = maid.getAvailableInv(false);
            int inserted = (int) inv.insert(resource, itemstack.count(), tx);
            if (!simulate) {
                tx.commit();
            }
            // ContainerRef 的约定是返回“没塞进去的剩余”，不是已插入量；
            // 返回已插入量会让 ExtraContainerPickupHandler 以为物品还在手上，
            // 接着往下一个容器里再塞一遍（女仆物品栏 + 背包同时存在时就是复制）
            int leftover = itemstack.count() - inserted;
            return leftover <= 0 ? ItemStack.EMPTY : itemstack.copyWithCount(leftover);
        }
    }

    @Override
    public ItemStack extract(EntityMaid maid, Predicate<ItemStack> filter, int maxCount) {
        return ItemStack.EMPTY;
    }
}
