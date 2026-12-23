package com.github.tartaricacid.touhoulittlemaid.client.renderer.texture;

import com.github.tartaricacid.touhoulittlemaid.client.resource.accessor.ResourceAccessor;
import com.mojang.blaze3d.platform.NativeImage;
import net.minecraft.client.renderer.texture.TextureContents;
import net.minecraft.client.renderer.texture.TextureProvider;
import net.minecraft.client.renderer.texture.TextureProvider2d;
import net.minecraft.client.renderer.texture.TextureResources;
import net.minecraft.resources.Identifier;
import net.minecraft.server.packs.resources.ResourceManager;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Path;

public class CustomPackTexture extends SizeTexture implements TextureProvider<TextureContents, TextureResources> {
    private final ResourceAccessor accessor;
    private int width = 16;
    private int height = 16;

    public CustomPackTexture(ResourceAccessor accessor, Identifier texturePath) {
        super(texturePath);
        this.accessor = accessor;
    }

    @Override
    public boolean isExist() {
        Identifier id = resourceId();
        String path = "assets/%s/%s".formatted(id.getNamespace(), id.getPath());
        return accessor.exists(path);
    }

    @Override
    public TextureContents prepareState(ResourceManager resourceManager, Identifier id) throws IOException {
        String path = "assets/%s/%s".formatted(id.getNamespace(), id.getPath());
        if (accessor.exists(path)) {
            try (InputStream stream = accessor.open(path)) {
                NativeImage imageIn = NativeImage.read(stream);
                width = imageIn.getWidth();
                height = imageIn.getHeight();
                SizeTexture.putSize(id, width, height);
                return new TextureContents(imageIn, null);
            }
        }
        return TextureContents.createMissing();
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

    @Override
    public int getWidth() {
        return width;
    }

    @Override
    public int getHeight() {
        return height;
    }
}
