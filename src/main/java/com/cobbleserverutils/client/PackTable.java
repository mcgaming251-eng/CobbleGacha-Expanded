package com.cobbleserverutils.client;

import java.util.List;
import java.util.Locale;
import java.util.stream.IntStream;

/** Which design a card has, where up to five cards lie and when each one lands and turns over. Times are sixtieths of a second, as in GPT's film. */
final class PackTable {
    static final int MOST = 5, ENTER = 199, FLIP = 249, LANDED = 39, TURNING = 36;

    /** Cobblemon's own order, which is also that of its icon sheet. */
    static final List<String> TYPES = List.of("normal", "fire", "water", "grass", "electric", "ice", "fighting", "poison", "ground", "flying", "psychic", "bug", "rock", "ghost", "dragon", "dark", "steel", "fairy");
    static final String[] RARITIES = {"common", "rare", "epic", "ultra", "legendary"};

    /** side runs from -1 at the left to 1 at the right; the card is height high and 0.7 times as wide. */
    record Place(double side, double x, double y, double height) {}

    final int count;
    private final double[] flips;

    PackTable(int count) {
        this.count = Math.clamp(count, 1, MOST);
        flips = IntStream.range(0, this.count).mapToDouble(slot -> FLIP + 42 * slot).toArray();
    }

    /** The outer cards come first and the middle one last, so the film ends on it. */
    static Place place(int count, int slot) {
        double side = switch (count) {
            case 1 -> 0;
            case 2 -> slot == 0 ? -1 : 1;
            case 3 -> new double[] {-1, 1, 0}[slot];
            case 4 -> new double[] {-1, 1, -1 / 3d, 1 / 3d}[slot];
            default -> new double[] {-1, 1, -.5, .5, 0}[slot];
        };
        double reach = switch (count) { case 2 -> 106; case 3 -> 199; case 4 -> 232; default -> 250; };
        double height = switch (count) {
            case 1 -> 282;
            case 2 -> 264;
            case 3 -> side == 0 ? 268 : 251;
            case 4 -> 210;
            default -> side == 0 ? 190 : 166;
        };
        double x = count == 5 && Math.abs(side) == .5 ? Math.signum(side) * 127 : side * reach;
        return new Place(side, 320 + x, (count == 1 ? 178 : 181) + Math.abs(side) * 5, height);
    }

    /** Which reward lies where: as they were won, except that the best of them takes the last place. */
    static int[] order(int[] rarities) {
        int best = 0;
        for (int i = 1; i < rarities.length; i++) if (rarities[i] >= rarities[best]) best = i;
        int last = best;
        return IntStream.concat(IntStream.range(0, rarities.length).filter(i -> i != last), IntStream.of(last)).limit(rarities.length).toArray();
    }

    /** The design for one or two types, whichever order they come in. */
    static String key(List<String> types) {
        return types.isEmpty() || types.size() > 2 ? null : String.join("_", types.stream().map(type -> type.toLowerCase(Locale.ROOT)).distinct().sorted().toList());
    }

    static double clamp(double v) { return Math.max(0, Math.min(1, v)); }

    static double ease(double v) {
        v = clamp(v);
        return v * v * (3 - 2 * v);
    }

    /** Since the card came out of the pack; negative while it is still inside. */
    double age(int slot, double now) { return now - ENTER - slot * 9; }

    /** Since the card began to turn. */
    double turned(int slot, double now) { return now - flips[slot]; }

    double turn(int slot, double now) { return ease(turned(slot, now) / TURNING); }

    boolean front(int slot, double now) { return turned(slot, now) >= TURNING / 2d; }

    /** Turns what is still face down over quickly, one shortly after the other. */
    void hurry(double now) {
        double next = now;
        for (int slot = 0; slot < count; slot++) if (turned(slot, now) < 0) {
            flips[slot] = Math.min(flips[slot], Math.max(next, ENTER + slot * 9 + LANDED * .6));
            next = flips[slot] + 7;
        }
    }

    boolean waiting(double now) { return IntStream.range(0, count).anyMatch(slot -> turned(slot, now) < 0); }

    boolean done(double now) { return IntStream.range(0, count).allMatch(slot -> turned(slot, now) >= TURNING + 6); }
}
