package com.cobbleserverutils.client;

import com.cobbleserverutils.banner.Backgrounds39;
import java.io.ByteArrayInputStream;
import java.io.IOException;
import com.mojang.blaze3d.platform.NativeImage;

/** The stream overload uses a growable native buffer instead of the LWJGL stack. */
public final class BackgroundImage40 {
    private BackgroundImage40() {}
    public static com.mojang.blaze3d.platform.NativeImage read(byte[] png) throws IOException {
        if (png == null || png.length == 0 || png.length > Backgrounds39.MAX_BYTES)
            throw new IOException("Background image exceeds the upload limit.");
        try (ByteArrayInputStream input = new ByteArrayInputStream(png)) {
            return com.mojang.blaze3d.platform.NativeImage.read(input);
        }
    }
}
