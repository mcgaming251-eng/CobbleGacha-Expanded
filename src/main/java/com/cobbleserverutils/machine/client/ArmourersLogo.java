package com.cobbleserverutils.machine.client;

import com.mojang.blaze3d.platform.NativeImage;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.resources.ResourceLocation;

/**
 * The Armourer's Workshop logo, read from AW's own jar when AW is installed. The black artwork is turned
 * into light strokes so it reads on the dark schedule theme.
 */
final class ArmourersLogo {
    private static final ResourceLocation ID = ResourceLocation.fromNamespaceAndPath("cobbleserverutils", "dynamic/armourers_logo");
    private static boolean tried;
    private static ResourceLocation loaded;

    private ArmourersLogo() {}

    /** The logo texture, or null when AW or its icon is missing. Square, 256 by 256. */
    static ResourceLocation texture() {
        if (tried) return loaded;
        tried = true;
        try {
            var path = com.cobbleserverutils.platform.loader.PlatformLoader.getInstance().getModContainer("armourers_workshop")
                    .flatMap(container -> container.findPath("icon.png"));
            if (path.isEmpty()) return null;
            NativeImage image;
            try (var in = java.nio.file.Files.newInputStream(path.get())) {
                image = NativeImage.read(in);
            }
            for (int y = 0; y < image.getHeight(); y++) {
                for (int x = 0; x < image.getWidth(); x++) {
                    int abgr = image.getPixelRGBA(x, y);
                    int alpha = abgr >>> 24, red = abgr & 255, green = abgr >> 8 & 255, blue = abgr >> 16 & 255;
                    float light = (red + green + blue) / 765f;
                    int strokes = Math.round(alpha * (1 - light));
                    // Theme ink 0xe1e9ea, stored as ABGR.
                    image.setPixelRGBA(x, y, strokes << 24 | 0xea << 16 | 0xe9 << 8 | 0xe1);
                }
            }
            Minecraft.getInstance().getTextureManager().register(ID, new DynamicTexture(image));
            loaded = ID;
        } catch (Exception | LinkageError missing) {
            loaded = null;
        }
        return loaded;
    }
}
