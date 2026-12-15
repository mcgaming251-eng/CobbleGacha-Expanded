package com.cobbleserverutils.client;

import com.mojang.blaze3d.platform.GlStateManager;
import com.mojang.blaze3d.systems.RenderSystem;
import java.io.IOException;
import java.io.InputStream;
import java.nio.ByteBuffer;
import java.nio.IntBuffer;
import java.util.HashMap;
import java.util.Iterator;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.resources.ResourceLocation;
import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL12;
import org.lwjgl.stb.STBImage;
import org.lwjgl.system.MemoryStack;
import org.lwjgl.system.MemoryUtil;

/**
 * GPT's Blender opening layers, rendered at 48 fps and streamed. Frames are decoded straight to raw RGBA on background
 * threads several frames ahead, then uploaded as plain OpenGL textures on the render thread. Each frame is a crop of
 * the render with its position kept in an index file. The crystal is premultiplied colour (JPEG) with an alpha mask
 * (PNG); the glow effects are light over black (JPEG) and are added to the stage.
 */
final class AstralFrames {
    private AstralFrames() {}

    static final int FPS = 48;
    private static final int AHEAD = 10;
    private static final ExecutorService DECODER = Executors.newFixedThreadPool(
            Math.max(2, Math.min(4, Runtime.getRuntime().availableProcessors() - 2)), task -> {
                Thread thread = new Thread(task, "CobbleGacha Astral frames");
                thread.setDaemon(true);
                return thread;
            });

    static final Sequence GEM = new Sequence("gem", false);
    static final Sequence FX = new Sequence("fx", true);

    /** The pull's highest rarity ("" for legendary, GPT's own red): its recoloured shatter frames replace the base ones. */
    private static String variant = "";

    static String variant() { return variant; }

    static void variant(String name) {
        String next = name == null ? "" : name;
        if (next.equals(variant)) return;
        variant = next;
        GEM.release();
        FX.release();
    }

    /** Blender's 48 fps frame for a moment of the opening (frame 2 is the 24 fps timeline's first frame). */
    static double frameAt(double seconds) { return 2 + seconds * FPS; }

    /** A decoded frame waiting for upload: RGBA pixels owned by STB. */
    private record Pixels(ByteBuffer rgba, int width, int height) {
        void free() { STBImage.stbi_image_free(rgba); }
    }

    static final class Sequence {
        final String name;
        final boolean additive;
        private int[][] boxes;
        private float canvasScale = .5f;
        private boolean loaded;
        private final Map<String, int[][]> overrides = new HashMap<>();
        private final Map<Integer, CompletableFuture<Pixels>> decoding = new HashMap<>();
        private final Map<Integer, Integer> uploaded = new HashMap<>();

        Sequence(String name, boolean additive) {
            this.name = name;
            this.additive = additive;
        }

        private boolean index() {
            if (!loaded) {
                loaded = true;
                boxes = readIndex("scene/" + name + "48.txt", true);
            }
            return boxes != null;
        }

        /** Reads an index: a "count width" header, then "frame x y width height" per frame with content. */
        private int[][] readIndex(String path, boolean base) {
            try (var reader = Minecraft.getInstance().getResourceManager()
                    .openAsReader(ResourceLocation.fromNamespaceAndPath(AstralLoom.NS, path))) {
                var lines = reader.lines().toList();
                String[] head = lines.get(0).trim().split("\\s+");
                int count = Integer.parseInt(head[0]);
                if (base) canvasScale = 960f / Integer.parseInt(head[1]);
                int[][] list = new int[count + 1][];
                for (String line : lines.subList(1, lines.size())) {
                    String[] v = line.trim().split("\\s+");
                    if (v.length < 5) continue;
                    int f = Integer.parseInt(v[0]);
                    if (f > 0 && f <= count) list[f] = new int[] {Integer.parseInt(v[1]), Integer.parseInt(v[2]), Integer.parseInt(v[3]), Integer.parseInt(v[4])};
                }
                return list;
            } catch (IOException | RuntimeException missing) {
                return null;
            }
        }

        /** The recoloured frames for the current rarity, or null when the base frames serve. */
        private int[][] override() {
            if (variant.isEmpty()) return null;
            return overrides.computeIfAbsent(variant, v -> {
                int[][] list = readIndex("scene/" + name + "48_" + v + ".txt", false);
                return list == null ? new int[0][] : list;
            });
        }

        /** The crop for a frame: the rarity's own render where it has one (within its range), else the base one. */
        private int[] box(int f) {
            int[][] o = override();
            if (o != null && f < o.length && f >= first(o)) return o[f];
            return f < boxes.length ? boxes[f] : null;
        }

        private static int first(int[][] list) {
            for (int i = 1; i < list.length; i++) if (list[i] != null) return i;
            return Integer.MAX_VALUE;
        }

        private boolean overridden(int f) {
            int[][] o = override();
            return o != null && f < o.length && f >= first(o) && o[f] != null;
        }

        boolean present() { return index(); }

        private ResourceLocation file(int frame, String suffix) {
            String folder = overridden(frame) ? name + "48_" + variant : name + "48";
            return ResourceLocation.fromNamespaceAndPath(AstralLoom.NS,
                    String.format(Locale.ROOT, "textures/scene/%s/%s_%03d%s", folder, name, frame, suffix));
        }

        /** Starts decoding the frames from the given one onward. */
        void prefetch(int from) {
            if (!index()) return;
            for (int f = Math.max(1, from); f < from + AHEAD && f < boxes.length; f++) {
                if (box(f) == null || decoding.containsKey(f) || uploaded.containsKey(f)) continue;
                ResourceLocation colour = file(f, ".jpg"), mask = additive ? null : file(f, "_a.png");
                decoding.put(f, CompletableFuture.supplyAsync(() -> decode(colour, mask), DECODER));
            }
        }

        /** Decodes a frame to RGBA: the crystal gets its mask as alpha, the light layer its brightest channel. */
        private static Pixels decode(ResourceLocation colourFile, ResourceLocation maskFile) {
            ByteBuffer colour = null, mask = null;
            try {
                colour = read(colourFile);
                mask = maskFile == null ? null : read(maskFile);
                try (MemoryStack stack = MemoryStack.stackPush()) {
                    IntBuffer w = stack.mallocInt(1), h = stack.mallocInt(1), channels = stack.mallocInt(1);
                    ByteBuffer rgba = STBImage.stbi_load_from_memory(colour, w, h, channels, 4);
                    if (rgba == null) throw new IOException(STBImage.stbi_failure_reason());
                    int width = w.get(0), height = h.get(0), count = width * height;
                    if (mask != null) {
                        ByteBuffer alpha = STBImage.stbi_load_from_memory(mask, w, h, channels, 1);
                        if (alpha == null || w.get(0) != width || h.get(0) != height) {
                            if (alpha != null) STBImage.stbi_image_free(alpha);
                            STBImage.stbi_image_free(rgba);
                            throw new IOException("mask does not fit " + colourFile);
                        }
                        for (int i = 0; i < count; i++) {
                            int a = alpha.get(i) & 255, o = i * 4;
                            // Premultiplied colour can never exceed its alpha; this also clears JPEG ringing.
                            if ((rgba.get(o) & 255) > a) rgba.put(o, (byte) a);
                            if ((rgba.get(o + 1) & 255) > a) rgba.put(o + 1, (byte) a);
                            if ((rgba.get(o + 2) & 255) > a) rgba.put(o + 2, (byte) a);
                            rgba.put(o + 3, (byte) a);
                        }
                        STBImage.stbi_image_free(alpha);
                    } else {
                        for (int i = 0; i < count; i++) {
                            int o = i * 4;
                            int m = Math.max(rgba.get(o) & 255, Math.max(rgba.get(o + 1) & 255, rgba.get(o + 2) & 255));
                            rgba.put(o + 3, (byte) m);
                        }
                    }
                    return new Pixels(rgba, width, height);
                }
            } catch (IOException error) {
                throw new RuntimeException(error);
            } finally {
                if (colour != null) MemoryUtil.memFree(colour);
                if (mask != null) MemoryUtil.memFree(mask);
            }
        }

        private static ByteBuffer read(ResourceLocation file) throws IOException {
            try (InputStream in = Minecraft.getInstance().getResourceManager().open(file)) {
                byte[] bytes = in.readAllBytes();
                ByteBuffer buffer = MemoryUtil.memAlloc(bytes.length);
                buffer.put(bytes).flip();
                return buffer;
            }
        }

        private static int upload(Pixels pixels) {
            int id = GlStateManager._genTexture();
            RenderSystem.bindTexture(id);
            GlStateManager._texParameter(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_MIN_FILTER, GL11.GL_LINEAR);
            GlStateManager._texParameter(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_MAG_FILTER, GL11.GL_LINEAR);
            GlStateManager._texParameter(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_WRAP_S, GL12.GL_CLAMP_TO_EDGE);
            GlStateManager._texParameter(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_WRAP_T, GL12.GL_CLAMP_TO_EDGE);
            GlStateManager._pixelStore(GL11.GL_UNPACK_ROW_LENGTH, 0);
            GlStateManager._pixelStore(GL11.GL_UNPACK_SKIP_PIXELS, 0);
            GlStateManager._pixelStore(GL11.GL_UNPACK_SKIP_ROWS, 0);
            GlStateManager._pixelStore(GL11.GL_UNPACK_ALIGNMENT, 4);
            GL11.glTexImage2D(GL11.GL_TEXTURE_2D, 0, GL11.GL_RGBA8, pixels.width(), pixels.height(), 0, GL11.GL_RGBA,
                    GL11.GL_UNSIGNED_BYTE, pixels.rgba());
            pixels.free();
            return id;
        }

        /** Draws the frame for this moment, holding the newest earlier frame while a late one is still decoding. */
        void draw(GuiGraphics g, double frame) {
            if (!index()) return;
            int f = (int) Math.floor(frame);
            prefetch(f);
            // Upload every decoded frame still useful; free those already passed.
            for (Iterator<Map.Entry<Integer, CompletableFuture<Pixels>>> it = decoding.entrySet().iterator(); it.hasNext(); ) {
                var entry = it.next();
                int key = entry.getKey();
                CompletableFuture<Pixels> future = entry.getValue();
                if (!future.isDone()) continue;
                it.remove();
                if (future.isCompletedExceptionally()) continue;
                Pixels pixels = future.getNow(null);
                if (pixels == null) continue;
                if (key < f - 2 || key > f + AHEAD) { pixels.free(); continue; }
                uploaded.put(key, upload(pixels));
            }
            int best = -1;
            for (int key : uploaded.keySet()) if (key <= f && key > best) best = key;
            for (Iterator<Map.Entry<Integer, Integer>> it = uploaded.entrySet().iterator(); it.hasNext(); ) {
                var entry = it.next();
                if (entry.getKey() < Math.min(best, f - 1) || entry.getKey() > f + AHEAD) {
                    GlStateManager._deleteTexture(entry.getValue());
                    it.remove();
                }
            }
            if (best < 0 || f >= boxes.length || box(f) == null && best != f) return;
            int[] box = box(best);
            if (box == null) return;
            float k = canvasScale;
            AstralGfx.textureRaw(g, uploaded.get(best), box[0] * k, box[1] * k, box[2] * k, box[3] * k, additive);
        }

        void release() {
            for (int id : uploaded.values()) GlStateManager._deleteTexture(id);
            uploaded.clear();
            for (CompletableFuture<Pixels> future : decoding.values())
                future.thenAccept(pixels -> { if (pixels != null) pixels.free(); });
            decoding.clear();
        }
    }

    /** Begins decoding the opening's first frames, so the crystal is ready when it starts. */
    static void prepare() {
        GEM.prefetch(1);
        FX.prefetch(1);
    }

    static void release() {
        GEM.release();
        FX.release();
    }
}
