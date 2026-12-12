package com.cobbleserverutils.client;

import net.minecraft.client.gui.GuiGraphics;

/** Alternate approaches to the shared reward cards. */
final class ModeReveal {
    private static final int[][] STARS = {{-81,-29},{-43,-66},{2,-38},{39,-72},{82,-27},{54,17},{-13,42},{-54,16}};
    private ModeReveal() {}

    static void render(GuiGraphics graphics, double time, int tier, boolean ready, int count, Object owner, boolean forge) {
        int variant = PackOpening45.variant(tier);
        int rare = PackOpening45.color(variant);
        int theme = forge ? 0xffa45d : 0xc3a5ff;
        int accent = ready && time >= 2.45 ? rare : theme;
        PackScene46.background(graphics, time, theme);

        double appear = PackOpening45.ease((time - .25) / .9);
        double release = ready ? PackOpening45.ease((time - 3.22) / .7) : 0;
        double fade = appear * (1 - release);
        if (forge) engrave(graphics, time, appear, release, accent);
        else signal(graphics, time, fade, accent);

        if (ready && time >= 3.22) {
            double wave = PackOpening45.ease((time - 3.22) / .95);
            PackOpening45.sprite(graphics, forge ? "spark_01" : "capture_ring33",
                320, 166, 116 + 360 * wave, forge ? 35 : 95 + 120 * wave, Math.sin(wave * Math.PI) * .7, rare, 0);
            int[] rarities = PackScene46.rarities(owner, count);
            double out = 1 - PackOpening45.ease((time - (PackOpening45.duration(tier) - .48)) / .36);
            for (int i = rarities.length - 1; i >= 0; i--) {
                var card = PackBurst49.card(time, variant, i, count);
                PackScene46.card(graphics, card.x(), card.y(), 73, 105, card.angle(),
                    PackClient46.rarityColor(rarities[i]), card.alpha() * out);
            }
        }
        PackOpening45.label(graphics, forge ? "WISH FORGE" : "COMPANION CONSTELLATION", 31, 0xff000000 | theme);
        String status = !ready ? "Awaiting your rewards"
                : time < 3.25 ? (forge ? "The forge is heating" : "The stars are aligning")
                : "Your reward cards are ready";
        PackOpening45.label(graphics, status, 291, 0xffd7e5ee);
    }

    private static void engrave(GuiGraphics graphics, double time, double appear, double release, int rgb) {
        int y = 159 + (int) ((1 - appear) * 40);
        if (release >= 1) return;
        int opacity = (int) ((1 - release) * appear * 255) << 24;
        int spread = (int) (release * 73);
        for (int side = -1; side <= 1; side += 2) {
            int center = 320 + side * (42 + spread);
            graphics.fillGradient(center - 41, y - 37, center + 41, y + 40,
                opacity | 0x343240, opacity | 0x172836);
            graphics.renderOutline(center - 41, y - 37, 82, 77, opacity | 0xa87557);
            graphics.renderOutline(center - 33, y - 29, 66, 61, opacity | 0x73584d);
            for (int rib = 0; rib < 4; rib++) {
                int left = center - 24 + rib * 12;
                graphics.fill(left, y + 19, left + 3, y + 27, opacity | 0xb48259);
            }
        }
        double heat = appear * (1 - release) * (.35 + .25 * Math.sin(time * 3));
        PackOpening45.sprite(graphics, "light_01", 320, y, 118, 96, heat, rgb, 0);
        PackOpening45.sprite(graphics, "spark_01", 320, y, 10 + heat * 17, 78, heat, rgb, 0);
        for (int i = 0; i < 18; i++) {
            double p = (time * .52 + i * .381966) % 1;
            PackOpening45.sprite(graphics, "spark_01", 235 + (i * 73 % 170), y + 36 - p * 96,
                4, 6, heat * Math.sin(p * Math.PI), rgb, i);
        }
    }

    private static void signal(GuiGraphics graphics, double time, double fade, int rgb) {
        PackOpening45.sprite(graphics, "light_01", 320, 159, 265, 225, fade * .22, rgb, 0);
        PackOpening45.sprite(graphics, "capture_ring33", 320, 185, 252, 125, fade * .47, rgb, time * .07);
        PackOpening45.sprite(graphics, "star_04", 320, 159, 53, 53, fade * .85, rgb, time * .32);
        for (int i = 0; i < STARS.length; i++) {
            int[] point = STARS[i];
            int[] next = STARS[(i + 1) % STARS.length];
            double glow = fade * (.7 + .3 * Math.sin(time * 2 - i));
            for (int d = 1; d < 10; d++) {
                double fraction = d / 10d;
                double x = point[0] + (next[0] - point[0]) * fraction;
                double y = point[1] + (next[1] - point[1]) * fraction;
                PackOpening45.sprite(graphics, "light_01", 320+x, 159+y, 3, 3, glow * .56, rgb, 0);
            }
            PackOpening45.sprite(graphics, "star_04", 320+point[0], 159+point[1],
                i % 3 == 0 ? 16 : 10, i % 3 == 0 ? 16 : 10, glow, rgb, time * .18);
        }
    }
}

