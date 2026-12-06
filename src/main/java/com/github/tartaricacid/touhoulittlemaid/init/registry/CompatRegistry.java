package com.github.tartaricacid.touhoulittlemaid.init.registry;

import com.github.tartaricacid.touhoulittlemaid.compat.curios.CuriosCompat;
import com.github.tartaricacid.touhoulittlemaid.compat.patchouli.PatchouliCompat;
import com.github.tartaricacid.touhoulittlemaid.compat.sbackpack.SBackpackCompat;
import com.github.tartaricacid.touhoulittlemaid.compat.tbackpack.TBackpackCompat;
import net.fabricmc.loader.api.FabricLoader;

/**
 * 26.3 移植的模组兼容初始化入口，按依赖顺序排：
 * trinkets（饰品层，必须最先）→ patchouli → 外部背包（travelersbackpack / sophisticatedbackpacks）。
 * JEI、Jade、TACZ、Farmer's Delight、Kaleidoscope 等各自从 entrypoint 或调用点自行守卫。
 */
public final class CompatRegistry {
    public static final String PATCHOULI = "patchouli";
    // 为什么 Fabric 端的 id 要改（
    public static final String CLOTH_CONFIG = "cloth-config";
    public static final String TRINKETS = "trinkets";
    public static final String TBACKPACK = "travelersbackpack";
    public static final String SBACKPACK = "sophisticatedbackpacks";

    public static void onEnqueue() {
        // 饰品层必须最先初始化：后面的背包 provider 会依据 isLoadedOrEnable() 决定要不要注册
        checkModLoad(TRINKETS, CuriosCompat::init);
        checkModLoad(PATCHOULI, PatchouliCompat::init);
        checkModLoad(TBACKPACK, TBackpackCompat::init);
        checkModLoad(SBACKPACK, CompatRegistry::initSBackpack);
    }

    /**
     * 单独包一层：类里直接引用背包类，没装这个模组时不能让它被加载
     */
    private static void initSBackpack() {
        SBackpackCompat.init();
    }

    private static void checkModLoad(String modId, Runnable runnable) {
        if (FabricLoader.getInstance().isModLoaded(modId)) {
            runnable.run();
        }
    }
}
