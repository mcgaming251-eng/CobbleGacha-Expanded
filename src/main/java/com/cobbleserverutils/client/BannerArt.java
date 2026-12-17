package com.cobbleserverutils.client;

import com.mojang.blaze3d.platform.NativeImage;
import com.mojang.blaze3d.platform.TextureUtil;
import com.mojang.blaze3d.systems.RenderSystem;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.texture.AbstractTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.ResourceManager;
import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL12;
import org.lwjgl.opengl.GL30;

/**
 * One of the mod's own banner pictures, moving. It takes the place of the picture's file in the game's list of textures,
 * so every page that shows the banner shows it moving without knowing. Only pictures on the screen are drawn anew, and
 * with menu motion off they stand still. A resource pack that replaces a banner's file keeps its own picture.
 */
public final class BannerArt extends AbstractTexture {
    /** GPT's own stills were taken at this point of the loop. */
    static final double STILL = 25 / 180d;
    private static final int WIDTH = 1904, HEIGHT = 416, LOOP = 6000, EVERY = 32, FORGET = 30000;
    private static final List<BannerArt> ALL = new ArrayList<>();
    private static final BannerPen PEN = new BannerPen();
    private static final CosmicGl.Target CANVAS = new CosmicGl.Target(false, false);
    private static boolean broken;

    private final String name;
    private final ResourceLocation file;
    private ResourceManager resources;
    private boolean replaced, asked, drawn, stood;
    private long painted, used;

    private BannerArt(String name) {
        this.name = name;
        file = ResourceLocation.fromNamespaceAndPath("cobbleserverutils", "textures/gui/" + (name.equals("standard") ? "banner_standard" : "banners/" + name) + ".png");
    }

    /** Once the game is running. Calling it again does nothing. */
    public static void install() {
        if (!ALL.isEmpty()) return;
        for (String name : BannerScenes.ids()) {
            var art = new BannerArt(name);
            ALL.add(art);
            Minecraft.getInstance().getTextureManager().register(art.file, art);
        }
    }

    /** Also called when resource packs change; the picture is read when it is next needed. */
    @Override public void load(ResourceManager manager) {
        resources = manager;
        replaced = manager.getResourceStack(file).size() > 1;
        releaseId();
    }

    @Override public int getId() {
        if (id == -1) still();
        long now = used = Util.getMillis();
        boolean stand = NeonSkin.still();
        if (!asked && !replaced && !broken && (!drawn || stand != stood || !stand && now - painted >= EVERY)) {
            asked = true;
            // After this frame, when nothing else is being drawn.
            RenderSystem.recordRenderCall(this::paint);
        }
        return id;
    }

    /** The picture's file, which shows until the first drawing is there. */
    private void still() {
        id = TextureUtil.generateTextureId();
        drawn = false;
        try (var stream = resources.open(file); var image = NativeImage.read(NativeImage.Format.RGBA, stream)) {
            TextureUtil.prepareImage(id, 0, image.getWidth(), image.getHeight());
            image.upload(0, 0, 0, 0, 0, image.getWidth(), image.getHeight(), true, false, false, false);
        } catch (Exception failure) {
            System.err.println("[CobbleGacha] Could not read " + file + ": " + failure);
            TextureUtil.prepareImage(id, 0, 1, 1);
        }
    }

    /** Smooth at every size, whatever a page asks for. */
    @Override public void setFilter(boolean smooth, boolean mipmaps) {
        if (!drawn) super.setFilter(true, false);
    }

    private void paint() {
        asked = false;
        if (id == -1 || broken) return;
        long now = Util.getMillis();
        boolean stand = NeonSkin.still();
        try (var state = new CosmicGl.State()) {
            draw(name, stand ? STILL : now % LOOP / (double) LOOP);
            CosmicGl.bind(0, id);
            if (!drawn) {
                GL11.glTexImage2D(GL11.GL_TEXTURE_2D, 0, GL11.GL_RGBA8, WIDTH, HEIGHT, 0, GL11.GL_RGBA, GL11.GL_UNSIGNED_BYTE, (java.nio.ByteBuffer) null);
                GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL12.GL_TEXTURE_MAX_LEVEL, 4);
                GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL12.GL_TEXTURE_MAX_LOD, 4);
                GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_MIN_FILTER, GL11.GL_LINEAR_MIPMAP_LINEAR);
                GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_MAG_FILTER, GL11.GL_LINEAR);
            }
            GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_WRAP_S, GL12.GL_CLAMP_TO_EDGE);
            GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_WRAP_T, GL12.GL_CLAMP_TO_EDGE);
            GL30.glBindFramebuffer(GL30.GL_READ_FRAMEBUFFER, CANVAS.readable());
            GL11.glCopyTexSubImage2D(GL11.GL_TEXTURE_2D, 0, 0, 0, 0, 0, WIDTH, HEIGHT);
            GL30.glGenerateMipmap(GL11.GL_TEXTURE_2D);
            drawn = true;
            stood = stand;
            painted = now;
        } catch (RuntimeException | LinkageError failure) {
            broken = true;
            System.err.println("[CobbleGacha] The banners will not move, as they could not be drawn: " + failure);
        }
        // Twelve megabytes for one nobody has looked at for a while is better given back.
        for (var other : ALL) if (other.id != -1 && now - other.used > FORGET) other.releaseId();
    }

    /** Draws a banner onto the shared canvas, which can then be read. */
    static void draw(String name, double time) {
        PEN.start();
        BannerScenes.draw(PEN, name, time);
        CANVAS.bind(WIDTH, HEIGHT, 4);
        CANVAS.clear(0, 0, 0, 1);
        PEN.finish(BannerScenes.W, BannerScenes.H);
        CANVAS.resolved();
    }
}
