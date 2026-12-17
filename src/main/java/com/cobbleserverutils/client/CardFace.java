package com.cobbleserverutils.client;

import com.mojang.blaze3d.pipeline.TextureTarget;
import com.mojang.blaze3d.platform.GlStateManager;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.VertexSorting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import org.joml.Matrix4f;
import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL33;

/** One side of a card, drawn flat into its own picture so that it can then be turned in perspective. */
final class CardFace {
    /** How much the shine leans, and how far it reaches to each side of its middle. */
    static final double SLANT = .55, BEAM = 150;
    private TextureTarget target;
    private boolean painted;
    /** Shown without its colours, for a card the player does not have. */
    boolean grey;

    boolean painted() { return painted; }

    /**
     * Draws the side in units of 168 x 240. The picture is laid over the window's lower left corner, so that everything
     * which clips by the window's own pixels, such as the Pokemon previews, still clips in the right place.
     */
    void paint(GuiGraphics g, int height, String mask, Runnable drawing) {
        int outline = PrismArt.get(mask);
        if (outline == 0) return;
        int width = Math.round(height * .7f);
        var window = Minecraft.getInstance().getWindow();
        double gui = window.getGuiScale();
        g.flush();
        int bound = GlStateManager.getBoundFramebuffer();
        int[] view = {GlStateManager.Viewport.x(), GlStateManager.Viewport.y(), GlStateManager.Viewport.width(), GlStateManager.Viewport.height()};
        var pose = g.pose();
        pose.pushPose();
        RenderSystem.backupProjectionMatrix();
        float fade = ResonanceArt.fade;
        ResonanceArt.fade = 1;
        try {
            if (target == null) target = new TextureTarget(width, height, true, Minecraft.ON_OSX);
            else if (target.width != width || target.height != height) target.resize(width, height, Minecraft.ON_OSX);
            target.setClearColor(0, 0, 0, 1);
            target.clear(Minecraft.ON_OSX);
            target.bindWrite(true);
            var flat = new Matrix4f(RenderSystem.getProjectionMatrix());
            flat.m00((float) (2 * gui / width)).m30(-1).m11((float) (-2 * gui / height)).m31((float) (1 + 2d * (window.getHeight() - height) / height));
            RenderSystem.setProjectionMatrix(flat, VertexSorting.ORTHOGRAPHIC_Z);
            pose.last().pose().identity();
            pose.last().normal().identity();
            pose.translate(0, (window.getHeight() - height) / gui, 0);
            pose.scale((float) (height / gui / 240), (float) (height / gui / 240), 1);
            drawing.run();
            g.flush();
            // Makes the card solid, then wipes away what the mask shows to be outside its rounded outline. The mask has to
            // be of the outside, as the game's shader skips the faint parts of a texture.
            PrismPen.begin(g, 1, false);
            RenderSystem.blendFuncSeparate(GlStateManager.SourceFactor.ZERO, GlStateManager.DestFactor.ONE, GlStateManager.SourceFactor.ONE, GlStateManager.DestFactor.ZERO);
            PrismPen.across(-1, -1, 170, 242, 0xffffffff, 0xffffffff);
            PrismPen.end();
            ResonanceArt.begin(g, outline);
            RenderSystem.blendFuncSeparate(GlStateManager.SourceFactor.ZERO, GlStateManager.DestFactor.ONE_MINUS_SRC_ALPHA, GlStateManager.SourceFactor.ZERO, GlStateManager.DestFactor.ONE_MINUS_SRC_ALPHA);
            ResonanceArt.corner(0, 0, 0, 0, 0xffffff, 1, false);
            ResonanceArt.corner(0, 240, 0, 1, 0xffffff, 1, false);
            ResonanceArt.corner(168, 240, 1, 1, 0xffffff, 1, false);
            ResonanceArt.corner(168, 0, 1, 0, 0xffffff, 1, false);
            ResonanceArt.end();
            GlStateManager._bindTexture(target.getColorTextureId());
            PrismArt.smooth();
            // The card's green stands in for all three colours, which comes closest to how bright they look.
            GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL33.GL_TEXTURE_SWIZZLE_R, grey ? GL11.GL_GREEN : GL11.GL_RED);
            GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL33.GL_TEXTURE_SWIZZLE_B, grey ? GL11.GL_GREEN : GL11.GL_BLUE);
            painted = true;
        } finally {
            ResonanceArt.fade = fade;
            RenderSystem.restoreProjectionMatrix();
            pose.popPose();
            GlStateManager._glBindFramebuffer(0x8D40, bound);
            GlStateManager._viewport(view[0], view[1], view[2], view[3]);
        }
    }

    /**
     * Shows the side around the pose's origin. width is how wide it looks while turning; depth is how much farther its
     * right edge is than its left, as a share of the viewing distance.
     */
    void show(GuiGraphics g, double width, double height, double depth, double alpha) {
        if (!painted || alpha <= 0) return;
        int steps = Math.abs(depth) < 1e-4 ? 1 : 48, tint = grey ? 0x7f8aa0 : 0xffffff;
        ResonanceArt.begin(g, target.getColorTextureId());
        for (int i = 0; i < steps; i++) {
            double a = i / (double) steps - .5, b = (i + 1d) / steps - .5, k = 1 / (1 + a * depth), l = 1 / (1 + b * depth);
            ResonanceArt.corner((float) (a * width * k), (float) (-height * k / 2), (float) (a + .5), 1, tint, (float) alpha, false);
            ResonanceArt.corner((float) (a * width * k), (float) (height * k / 2), (float) (a + .5), 0, tint, (float) alpha, false);
            ResonanceArt.corner((float) (b * width * l), (float) (height * l / 2), (float) (b + .5), 0, tint, (float) alpha, false);
            ResonanceArt.corner((float) (b * width * l), (float) (-height * l / 2), (float) (b + .5), 1, tint, (float) alpha, false);
        }
        ResonanceArt.end();
    }

    /**
     * The part of a foil shine that crosses this card. The beam belongs to the page, so cards next to each other catch it
     * as one: x and y say where the card's middle is on the page, and at how far the beam has come along its diagonal.
     */
    void shine(GuiGraphics g, double width, double height, double depth, double x, double y, double at, double alpha) {
        double reach = width / 2 + height / 2 * SLANT + 20;
        if (!painted || alpha <= 0 || at + BEAM < x + y * SLANT - reach || at - BEAM > x + y * SLANT + reach) return;
        int picture = target.getColorTextureId(), columns = 30, rows = 42;
        // White all over, so that only the card's outline is left of its picture.
        GlStateManager._bindTexture(picture);
        for (int part : new int[] {GL33.GL_TEXTURE_SWIZZLE_R, GL33.GL_TEXTURE_SWIZZLE_G, GL33.GL_TEXTURE_SWIZZLE_B}) GL11.glTexParameteri(GL11.GL_TEXTURE_2D, part, GL11.GL_ALPHA);
        ResonanceArt.begin(g, picture);
        // The game's shader skips whatever is see-through, so the light is added by the blending and stays solid itself.
        RenderSystem.blendFuncSeparate(GlStateManager.SourceFactor.ONE, GlStateManager.DestFactor.ONE, GlStateManager.SourceFactor.ZERO, GlStateManager.DestFactor.ONE);
        for (int i = 0; i < columns; i++) for (int j = 0; j < rows; j++) {
            double away = x + ((i + .5) / columns - .5) * width + (y + ((j + .5) / rows - .5) * height) * SLANT - at;
            if (Math.abs(away) > BEAM + 12) continue;
            for (int k = 0; k < 4; k++) {
                double a = (i + (k == 1 || k == 2 ? 1d : 0)) / columns - .5, b = (j + (k > 1 ? 1d : 0)) / rows - .5, near = 1 / (1 + a * depth);
                double px = a * width * near, py = b * height * near, d = (x + px + (y + py) * SLANT - at) / BEAM;
                // A bright core with a faint rainbow on both sides of it, and a thin second streak behind.
                double core = Math.exp(-d * d * 60), wide = Math.exp(-d * d * 5) - .0067, second = Math.exp(-(d + .62) * (d + .62) * 260);
                int hue = PrismPen.at(Math.clamp((d + 1) / 2, 0, 1), 0xff8f7bff, 0xff63e6ff, 0xffffffff, 0xffffd9a0, 0xffff8fd0);
                ResonanceArt.corner((float) px, (float) py, (float) (a + .5), (float) (.5 - b), PrismPen.mix(0xff000000, hue, Math.clamp(alpha * (core * .27 + wide * .15 + second * .15), 0, 1)) & 0xffffff, 1, false);
            }
        }
        ResonanceArt.end();
        GlStateManager._bindTexture(picture);
        GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL33.GL_TEXTURE_SWIZZLE_R, grey ? GL11.GL_GREEN : GL11.GL_RED);
        GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL33.GL_TEXTURE_SWIZZLE_G, GL11.GL_GREEN);
        GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL33.GL_TEXTURE_SWIZZLE_B, grey ? GL11.GL_GREEN : GL11.GL_BLUE);
    }

    /** Deleting a picture makes the game draw to the bare window, which in the middle of a frame loses the rest of that frame. */
    static void release(TextureTarget picture) {
        int bound = GlStateManager.getBoundFramebuffer();
        picture.destroyBuffers();
        GlStateManager._glBindFramebuffer(0x8D40, bound);
    }

    void close() {
        if (target != null) release(target);
        target = null;
        painted = false;
    }
}
