package com.cobbleserverutils.client;

import com.cobbleserverutils.GachaTier;
import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;

/** The opening of the Wish Forge and the Companion Constellation, from the click to the first card. */
public final class AstralPull65 {
    private static final int DARK = 0x02040b;
    /** Read by name by the openings, which also read the fields of a scene. */
    private static final Map<Object, Scene> SCENES = new WeakHashMap<>();
    private static boolean warned, underlay;

    private static final class Scene {
        long start, arrival, skipAt;
        double stall;
        boolean ready, skip;
        int tier, count = 1;
        double scale, left, top;

        boolean over(double x, double y) {
            x = (x - left) / scale;
            y = (y - top) / scale;
            return x >= 510 && x < 628 && y >= 326 && y < 351;
        }
    }

    private AstralPull65() {}

    public static void start(Object owner) {
        var scene = new Scene();
        scene.start = System.nanoTime();
        SCENES.put(owner, scene);
    }

    static double timeline(double time, boolean ready, double stall) { return ready ? Math.max(0, time - stall) : Math.min(2.4, time); }

    public static double arrival(Object owner) {
        Scene scene = SCENES.get(owner);
        return scene != null && scene.arrival != 0 ? Math.min(1, (System.nanoTime() - scene.arrival) / 8.5e8) : 1;
    }

    public static boolean click(Object owner, double x, double y, int button) {
        Scene scene = SCENES.get(owner);
        if (scene == null || scene.arrival != 0) return false;
        if (button == 0 && scene.scale > 0 && scene.over(x, y)) scene.skip = true;
        return true;
    }

    public static boolean render(Object owner, GuiGraphics g, int mx, int my) {
        Scene scene = SCENES.get(owner);
        if (underlay || scene == null || scene.arrival != 0) return false;
        try {
            WishHud30.invoke(owner, "advance");
            String phase = WishHud30.str(owner, "phase");
            if (phase.equals("IDLE")) {
                SCENES.remove(owner);
                return false;
            }
            PackOpening45.phase(owner, phase);
            long now = System.nanoTime();
            double age = (now - scene.start) / 1e9;
            if (scene.ready) {
                if (scene.skip && scene.skipAt == 0) scene.skipAt = now;
            } else if (phase.equals("FLASH") || phase.equals("REVEAL")) {
                scene.ready = true;
                scene.stall = Math.max(0, age - 2.4);
                scene.tier = ((GachaTier) WishHud30.get(owner, "revealTier")).ordinal();
                scene.count = Math.max(1, ((List<?>) WishHud30.get(owner, "revealResults")).size());
            } else scene.count = Math.max(1, (Integer) WishHud30.invoke(owner, "mult"));
            double time = timeline(age, scene.ready, scene.stall), end = PackOpening45.duration(scene.tier);
            if (scene.ready && (scene.skipAt != 0 && now - scene.skipAt >= 250_000_000L || time >= end)) {
                @SuppressWarnings({"unchecked", "rawtypes"}) Object shown = Enum.valueOf((Class) WishHud30.get(owner, "phase").getClass(), "REVEAL");
                WishHud30.set(owner, "phase", shown);
                WishHud30.set(owner, "revealStart", net.minecraft.Util.getMillis());
                scene.arrival = now;
                return false;
            }
            var screen = (Screen) owner;
            if (age < .34) {
                underlay = true;
                try {
                    Cosmic33.menuUnderlay(owner, g, mx, my);
                } finally {
                    underlay = false;
                }
                veil(g, screen.width, screen.height, Cosmic33.smooth(age / .34));
                return true;
            }
            g.fill(0, 0, screen.width, screen.height, 0xff000000 | DARK);
            scene.scale = Math.min(screen.width / 640d, screen.height / 360d);
            scene.left = (screen.width - 640 * scene.scale) / 2;
            scene.top = (screen.height - 360 * scene.scale) / 2;
            var pose = g.pose();
            pose.pushPose();
            try {
                pose.translate(scene.left, scene.top, 0);
                pose.scale((float) scene.scale, (float) scene.scale, 1);
                PackOpening45.draw(owner, g, scene, time);
                NeonSkin.button(g, 510, 326, 118, 25, scene.skip && !scene.ready ? "Waiting for result" : "Skip to cards", NeonSkin.Tone.ICE, true, scene.over(mx, my));
                double dark = age < .78 ? 1 - Cosmic33.smooth((age - .34) / .44) : Cosmic33.smooth((time - (end - .28)) / .28);
                if (scene.skipAt != 0) dark = Math.max(dark, Cosmic33.smooth((now - scene.skipAt) / 2.5e8));
                veil(g, 640, 360, dark);
            } finally {
                g.flush();
                pose.popPose();
            }
            return true;
        } catch (RuntimeException failure) {
            if (!warned) {
                warned = true;
                System.err.println("[CobbleGacha] This pull goes straight to its cards: " + failure);
                failure.printStackTrace();
            }
            SCENES.remove(owner);
            return false;
        }
    }

    /** Over text and items as well. */
    private static void veil(GuiGraphics g, int width, int height, double strength) {
        int alpha = (int) (255 * Math.clamp(strength, 0, 1));
        if (alpha < 4) return;
        g.flush();
        g.pose().pushPose();
        g.pose().translate(0, 0, 1000);
        g.fill(0, 0, width, height, alpha << 24 | DARK);
        g.flush();
        g.pose().popPose();
    }
}
