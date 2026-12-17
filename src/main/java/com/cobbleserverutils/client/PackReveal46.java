package com.cobbleserverutils.client;

import net.minecraft.client.gui.GuiGraphics;

/** Hands a pull's window to the animation that the banner plays. */
public final class PackReveal46 {
    private PackReveal46() {}

    public static boolean cinematic(Object owner, Object graphics, int mx, int my) {
        var g = (GuiGraphics) graphics;
        return PackStage.render(owner, g, mx, my) || AstralPull65.render(owner, g, mx, my) || render(owner, g, mx, my);
    }

    public static boolean render(Object owner, GuiGraphics g, int mx, int my) { return !PackStage.active(owner) && PackDeck48.render(owner, g, mx, my); }
    public static boolean click(Object owner, double x, double y, int button) { return PackStage.click(owner, x, y, button) || PackDeck48.click(owner, x, y, button); }
}
