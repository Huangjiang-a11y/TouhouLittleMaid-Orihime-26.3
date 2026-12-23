package com.github.tartaricacid.touhoulittlemaid.client.renderer.texture;

import net.minecraft.resources.Identifier;

import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

public abstract class SizeTexture {
    private static final Set<Identifier> REGISTERED = ConcurrentHashMap.newKeySet();
    private static final Map<Identifier, int[]> SIZES = new ConcurrentHashMap<>();

    private final Identifier resourceId;

    protected SizeTexture(Identifier resourceId) {
        this.resourceId = resourceId;
    }

    public Identifier resourceId() {
        return this.resourceId;
    }

    /**
     * 获取材质宽度
     *
     * @return 宽度（像素）
     */
    abstract public int getWidth();

    /**
     * 获取材质高度
     *
     * @return 高度（像素）
     */
    abstract public int getHeight();

    /**
     * 给定路径的文件是否存在
     *
     * @return 存在与否
     */
    abstract public boolean isExist();

    public static void markRegistered(Identifier id) {
        REGISTERED.add(id);
    }

    public static boolean isRegistered(Identifier id) {
        return REGISTERED.contains(id);
    }

    public static void putSize(Identifier id, int width, int height) {
        SIZES.put(id, new int[]{width, height});
    }

    public static int[] getSize(Identifier id) {
        return SIZES.get(id);
    }

    public static void clear() {
        REGISTERED.clear();
        SIZES.clear();
    }
}
