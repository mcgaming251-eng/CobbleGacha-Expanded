package com.cobbleserverutils.client;

import com.mojang.blaze3d.platform.GlStateManager;
import com.mojang.blaze3d.platform.TextureUtil;
import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import net.minecraft.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.resources.ResourceLocation;
import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL30;
import org.lwjgl.stb.STBImage;
import org.lwjgl.system.MemoryStack;
import org.lwjgl.system.MemoryUtil;

/**
 * The pack opening's pictures. There are hundreds, so they are stored small, read away from the game's own thread,
 * and only those of the pack being opened are kept.
 */
final class PrismArt {
    record Wrapper(String id, String category, String rarity) {}

    /** 0 while it is being read, -1 when it could not be. */
    private static final Map<String, Integer> LOADED = new HashMap<>();
    private static List<String> fronts;
    private static List<Wrapper> wrappers;

    private PrismArt() {}

    static ResourceLocation file(String name) { return ResourceLocation.fromNamespaceAndPath("cobbleserverutils", "cardpack/" + name); }

    /** The texture, or 0 until it has been read. */
    static int get(String name) {
        Integer known = LOADED.get(name);
        if (known == null) {
            LOADED.put(name, 0);
            read(name);
            return 0;
        }
        return Math.max(0, known);
    }

    static boolean settled(String name) {
        get(name);
        return LOADED.get(name) != 0;
    }

    /** Frees everything that is not named. A picture still being read is freed when it arrives. */
    static void keep(Set<String> names) {
        for (String name : List.copyOf(LOADED.keySet())) if (!names.contains(name)) {
            int id = LOADED.remove(name);
            if (id > 0) TextureUtil.releaseTextureId(id);
        }
    }

    /** How many pictures are held, for tests. */
    static int held() { return LOADED.size(); }

    private static void read(String name) {
        var client = Minecraft.getInstance();
        Util.backgroundExecutor().execute(() -> {
            ByteBuffer pixels = null;
            int[] size = new int[2];
            try (var stream = client.getResourceManager().open(file(name)); MemoryStack stack = MemoryStack.stackPush()) {
                byte[] bytes = stream.readAllBytes();
                ByteBuffer raw = MemoryUtil.memAlloc(bytes.length);
                try {
                    raw.put(bytes).flip();
                    var w = stack.mallocInt(1);
                    var h = stack.mallocInt(1);
                    pixels = STBImage.stbi_load_from_memory(raw, w, h, stack.mallocInt(1), 4);
                    if (pixels == null) throw new IllegalStateException(STBImage.stbi_failure_reason());
                    size[0] = w.get(0);
                    size[1] = h.get(0);
                } finally {
                    MemoryUtil.memFree(raw);
                }
            } catch (Exception | LinkageError failure) {
                System.err.println("[CobbleGacha] Could not read card picture " + name + ": " + failure);
            }
            ByteBuffer ready = pixels;
            client.execute(() -> {
                try {
                    // Nobody may want it any more.
                    if (!Integer.valueOf(0).equals(LOADED.get(name))) return;
                    LOADED.put(name, ready == null ? -1 : upload(ready, size[0], size[1]));
                } finally {
                    if (ready != null) STBImage.stbi_image_free(ready);
                }
            });
        });
    }

    private static int upload(ByteBuffer pixels, int width, int height) {
        int id = TextureUtil.generateTextureId();
        TextureUtil.prepareImage(id, 31 - Integer.numberOfLeadingZeros(Math.max(width, height)), width, height);
        GlStateManager._bindTexture(id);
        plainUnpack();
        GL11.glTexSubImage2D(GL11.GL_TEXTURE_2D, 0, 0, 0, width, height, GL11.GL_RGBA, GL11.GL_UNSIGNED_BYTE, pixels);
        smooth();
        GlStateManager._texParameter(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_WRAP_S, 0x812F);
        GlStateManager._texParameter(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_WRAP_T, 0x812F);
        return id;
    }

    static void plainUnpack() {
        GlStateManager._pixelStore(GL11.GL_UNPACK_ROW_LENGTH, 0);
        GlStateManager._pixelStore(GL11.GL_UNPACK_SKIP_PIXELS, 0);
        GlStateManager._pixelStore(GL11.GL_UNPACK_SKIP_ROWS, 0);
        GlStateManager._pixelStore(GL11.GL_UNPACK_ALIGNMENT, 4);
    }

    /** Makes the bound texture look right at any smaller size. */
    static void smooth() {
        GL30.glGenerateMipmap(GL11.GL_TEXTURE_2D);
        GlStateManager._texParameter(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_MIN_FILTER, GL11.GL_LINEAR_MIPMAP_LINEAR);
        GlStateManager._texParameter(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_MAG_FILTER, GL11.GL_LINEAR);
    }

    // ------------------------------------------------------------------ lists

    private static List<String> lines(String name) {
        var result = new ArrayList<String>();
        try (var reader = new BufferedReader(new InputStreamReader(Minecraft.getInstance().getResourceManager().open(file(name)), StandardCharsets.UTF_8))) {
            for (String line; (line = reader.readLine()) != null; ) if (!line.isBlank()) result.add(line.strip());
        } catch (Exception failure) {
            System.err.println("[CobbleGacha] Could not read " + name + ": " + failure);
        }
        return result;
    }

    /** The card designs, in the order of their numbers. */
    static List<String> fronts() { return fronts == null ? fronts = lines("fronts.txt") : fronts; }

    static List<Wrapper> wrappers() {
        if (wrappers == null) wrappers = lines("wrappers.txt").stream().map(line -> line.split(" ")).filter(part -> part.length == 3).map(part -> new Wrapper(part[0], part[1], part[2])).toList();
        return wrappers;
    }
}
