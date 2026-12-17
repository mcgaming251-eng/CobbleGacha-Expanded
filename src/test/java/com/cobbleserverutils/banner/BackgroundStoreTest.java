package com.cobbleserverutils.banner;

import static org.junit.jupiter.api.Assertions.*;

import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.zip.ZipFile;
import javax.imageio.ImageIO;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class BackgroundStoreTest {
    @TempDir Path world;

    private static byte[] picture(int rgb) throws Exception {
        var image = new BufferedImage(8, 8, BufferedImage.TYPE_INT_RGB);
        for (int x = 0; x < 8; x++) for (int y = 0; y < 8; y++) image.setRGB(x, y, rgb);
        var out = new ByteArrayOutputStream();
        ImageIO.write(image, "png", out);
        return out.toByteArray();
    }

    /** A running server keeps the world's datapacks open, which on Windows stops them being replaced. */
    @Test void everyPictureExportsWhileTheDatapackOfAnOlderVersionIsOpen() throws Exception {
        Path pack = world.resolve("datapacks/cobblegacha-background-library.zip");
        Files.createDirectories(pack.getParent());
        try (var zip = new java.util.zip.ZipOutputStream(Files.newOutputStream(pack))) { zip.putNextEntry(new java.util.zip.ZipEntry("pack.mcmeta")); }
        try (var held = new ZipFile(pack.toFile())) {
            assertEquals(1, held.size());
            var store = new BackgroundStore39(world);
            for (int rgb : new int[] {0xff0000, 0x00ff00, 0x0000ff}) {
                store.add("Picture", picture(rgb));
                store.export();
            }
            assertEquals(3, new BackgroundStore39(world).catalog().size());
            try (var exported = new ZipFile(world.resolve("data/cobblegacha-backgrounds/exports/cobblegacha-backgrounds-resourcepack.zip").toFile())) { assertEquals(5, exported.size()); }
            assertTrue(Files.exists(world.resolve("data/cobblegacha-backgrounds/exports/cobblegacha-background-library.zip")));
        }
    }
}
