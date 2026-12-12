package com.cobbleserverutils.neoforge.client;

import java.util.*;

/** Animation curves retained from Alpha59; no loader or Minecraft dependency. */
public final class WishMotion {
    public static final List<String> PARTS;
    static {
        List<String> names = new ArrayList<>(List.of("core", "solar", "azure", "astral"));
        for (int comet = 0; comet < 3; comet++) for (int frame = 0; frame < 8; frame++) names.add("comet_" + comet + "_" + frame);
        for (String species : List.of("pikachu", "eevee", "gengar", "charizard", "lucario", "mew")) names.add("holo_" + species);
        names.addAll(List.of("flat_gacha", "flat_solar", "flat_lunar", "flat_verdant"));
        PARTS = List.copyOf(names);
    }
    public static float[] pose(int part, double t) {
        double x = 0, y = 0, z = 0, scale = 1;
        switch (part) {
            case 0 -> { x = .10 * Math.sin(t * .7); y = t * .32; scale = 1 + .014 * Math.sin(t * 2.2); }
            case 1 -> { x = .42 * Math.sin(t * .55) + .06 * Math.sin(t * 1.1); y = .7 * Math.sin(t * .38); z = t * .65 + .09 * Math.sin(t * .92); }
            case 2 -> { x = t * .8 + .10 * Math.sin(t * .74); y = .12 * Math.sin(t * .48 + 1); z = .50 * Math.sin(t * .62 + 1); }
            case 3 -> { x = .45 * Math.sin(t * .5); y = -t * .72 + .08 * Math.sin(t * .85); z = .13 * Math.sin(t * .41 + 2); }
            case 4 -> { x = .40; z = 2.25 * t + .34 * Math.sin(2.25 * t); }
            case 5 -> { y = 1.8 - 2.8 * t - .30 * Math.sin(2.8 * t); z = -.32; }
            case 6 -> { x = 3.6 + 1.95 * t + .28 * Math.sin(1.95 * t); y = .38; }
            default -> throw new IllegalArgumentException("Unknown Wish part: " + part);
        }
        return new float[]{(float)(x % (2 * Math.PI)), (float)(y % (2 * Math.PI)), (float)(z % (2 * Math.PI)), (float)scale};
    }
    private WishMotion() {}
}
