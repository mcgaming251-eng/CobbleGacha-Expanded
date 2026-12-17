package com.cobbleserverutils.client;

import net.minecraft.client.gui.screens.Screen;

/** Where the pointer is on the banner editor, which is drawn at a scale of its own. */
public final class MenuEffects {
    private static int mouseX, mouseY, width, height;

    private MenuEffects() {}

    public static int editorMouseX() { return mouseX; }
    public static int editorMouseY() { return mouseY; }

    public static void begin(Screen screen, int x, int y) {
        var view = ResponsiveUi66.editor(screen.width, screen.height);
        mouseX = (int) view.mouse(x);
        mouseY = (int) view.mouse(y);
        width = view.width();
        height = view.height();
    }

    /** Whether a point is on an editor button. The buttons below a banner are drawn narrower than their callers say. */
    public static boolean inside(double mx, double my, int x, int y, int w, int h) {
        if (y == 12 && w == 72 && h == 22) y = 10;
        if (y == height - 68 && h == 20) {
            int left = 28 + Math.min(220, Math.max(180, width / 4)), wide = Math.max(50, (width - left - 16 - 30) / 7);
            if (x >= left && w == wide) {
                int at = (x - left) / (wide + 5);
                w = Math.max(24, (width - left - 16 - 24 - 30) / 7);
                x = left + 12 + at * (w + 5);
                y = height - 76;
            }
        }
        return mx >= x && mx <= x + w && my >= y && my <= y + h;
    }
}
