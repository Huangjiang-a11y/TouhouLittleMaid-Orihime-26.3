package com.github.tartaricacid.touhoulittlemaid.client.renderer.texture;

import com.github.tartaricacid.touhoulittlemaid.api.client.decoder.GifDecoder;
import com.mojang.blaze3d.platform.NativeImage;
import com.mojang.logging.LogUtils;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.texture.TextureContents;
import net.minecraft.client.renderer.texture.TextureManager;
import net.minecraft.client.renderer.texture.TextureProvider;
import net.minecraft.client.renderer.texture.TextureProvider2d;
import net.minecraft.client.renderer.texture.TextureResources;
import net.minecraft.resources.Identifier;
import net.minecraft.server.packs.resources.ResourceManager;
import org.slf4j.Logger;

import java.awt.Dimension;
import java.awt.image.BufferedImage;
import java.io.InputStream;
import java.nio.file.Path;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * gif 表情动图。
 * <p>
 * 26.4.1 起原版贴图系统改为按需 {@link TextureProvider} + 不可变 GPU 贴图句柄，
 * 旧的 {@code DynamicTexture}/{@code TickableTexture} 已移除。这里把每帧注册成独立贴图，
 * 渲染时按帧延时选择对应的贴图标识符，帧数据依旧交给仓库里现成的 {@link GifDecoder} 解码。
 */
public final class GifTexture {
    private static final Logger LOGGER = LogUtils.getLogger();
    private static final Map<Identifier, GifData> GIFS = new ConcurrentHashMap<>();

    private GifTexture() {
    }

    private record GifData(int[] delays, Identifier[] frameIds) {
        int totalDelay() {
            int total = 0;
            for (int delay : delays) {
                total += delay;
            }
            return Math.max(total, 1);
        }
    }

    /**
     * 把 gif 的每一帧注册成独立纹理（可重复调用，已注册过的会被忽略）。
     * 解码与纹理注册都必须在渲染线程做，不在渲染线程时交给 {@link Minecraft#execute} 排队。
     */
    public static void register(Identifier texturePath) {
        if (GIFS.containsKey(texturePath)) {
            return;
        }
        Minecraft.getInstance().execute(() -> doRegister(texturePath));
    }

    private static void doRegister(Identifier texturePath) {
        if (GIFS.containsKey(texturePath)) {
            return;
        }
        try (InputStream stream = Minecraft.getInstance().getResourceManager().open(texturePath)) {
            GifDecoder decoder = new GifDecoder();
            if (decoder.read(stream) != GifDecoder.STATUS_OK) {
                LOGGER.warn("[TLM] gif 表情解码失败: {}", texturePath);
                return;
            }
            int total = decoder.getFrameCount();
            Dimension size = decoder.getFrameSize();
            BufferedImage[] frames = new BufferedImage[total];
            int[] delays = new int[total];
            Identifier[] frameIds = new Identifier[total];
            TextureManager textureManager = Minecraft.getInstance().getTextureManager();
            for (int i = 0; i < total; i++) {
                frames[i] = decoder.getFrame(i);
                // gif 的 delay 单位是 ms，原版按 50ms 一 tick 走
                delays[i] = Math.max(decoder.getDelay(i) / 50, 1);
                Identifier frameId = Identifier.fromNamespaceAndPath(texturePath.getNamespace(),
                        texturePath.getPath() + "_tlm_gif_" + i);
                frameIds[i] = frameId;
                textureManager.registerProvider(frameId, new FrameProvider(frames[i], size.width, size.height));
            }
            GIFS.put(texturePath, new GifData(delays, frameIds));
        } catch (Exception e) {
            LOGGER.error("[TLM] gif 表情加载失败: {}", texturePath, e);
        }
    }

    /**
     * 根据当前时间返回 gif 应显示的帧贴图；不是已注册的 gif 时原样返回。
     */
    public static Identifier currentFrame(Identifier texturePath) {
        GifData data = GIFS.get(texturePath);
        if (data == null) {
            return texturePath;
        }
        int totalDelay = data.totalDelay();
        long tick = System.currentTimeMillis() / 50;
        int pos = (int) (tick % totalDelay);
        for (int i = 0; i < data.delays().length; i++) {
            pos -= data.delays()[i];
            if (pos < 0) {
                return data.frameIds()[i];
            }
        }
        return data.frameIds()[0];
    }

    private static NativeImage toNativeImage(BufferedImage image, int width, int height) {
        NativeImage nativeImage = new NativeImage(width, height, true);
        for (int y = 0; y < height; y++) {
            for (int x = 0; x < width; x++) {
                int argb = y < image.getHeight() && x < image.getWidth() ? image.getRGB(x, y) : 0;
                // BufferedImage#getRGB 就是 ARGB，NativeImage#setPixel 也吃 ARGB（内部转 ABGR）
                nativeImage.setPixel(x, y, argb);
            }
        }
        return nativeImage;
    }

    private static final class FrameProvider implements TextureProvider<TextureContents, TextureResources> {
        private final BufferedImage frame;
        private final int width;
        private final int height;

        private FrameProvider(BufferedImage frame, int width, int height) {
            this.frame = frame;
            this.width = width;
            this.height = height;
        }

        @Override
        public TextureContents prepareState(ResourceManager resourceManager, Identifier id) {
            return new TextureContents(toNativeImage(this.frame, this.width, this.height), null);
        }

        @Override
        public TextureContents missingState() {
            return TextureContents.createMissing();
        }

        @Override
        public TextureResources createTexture(TextureContents contents, Identifier id) {
            return TextureProvider2d.INSTANCE.createTexture(contents, id);
        }

        @Override
        public void dumpContents(Identifier id, Path path, TextureResources resources) {
            TextureProvider2d.INSTANCE.dumpContents(id, path, resources);
        }

        @Override
        public void releaseTexture(TextureResources resources) {
            TextureProvider2d.INSTANCE.releaseTexture(resources);
        }
    }
}
