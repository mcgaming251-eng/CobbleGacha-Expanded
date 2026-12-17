package com.cobbleserverutils.client;

import net.minecraft.client.gui.GuiGraphics;

/** The menu behind a pull that is just starting. */
final class Cosmic33 {
    /** While the menu is drawn for a pull, which keeps it from drawing the pull itself. */
    static boolean transition;

    private Cosmic33() {}

    static double smooth(double p) {
        p = Math.max(0, Math.min(1, p));
        return p * p * (3 - 2 * p);
    }

    /** The menu as it was when the wish was made, for an animation to fade in over. */
    static void menuUnderlay(Object owner, GuiGraphics g, int mx, int my) {
        transition = true;
        try {
            WishHud30.render(owner, g, mx, my, 0f);
        } finally {
            transition = false;
            WishHud30.ui(owner).hits.clear();
        }
    }
}
