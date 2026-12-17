package com.cobbleserverutils.machine;

import java.util.ArrayList;
import java.util.List;

/** What each star of a constellation gives, edited in Server settings. */
public final class StarRules {
    public static final int STARS = 6, HEAL_STAR = 4, GUARD_STAR = 6, MAX_REFUND = 640;
    /** The most one star may give: health %, damage %, armor, knockback resistance %, speed %. */
    public static final int[] MOST = {100, 100, 20, 100, 50};
    public static final List<String> NAMES = List.of("Health %", "Damage %", "Armor", "Knockback %", "Speed %");

    public boolean enabled = true, duplicates = true, players, perks = true;
    /** Wishlight for another copy of a companion whose stars are all lit. */
    public int refund = 25;
    /** Whether the fallen may be brought back, what that costs, and what they are worth when it is off. */
    public boolean revive = true;
    public int price = 100, payback = 50;
    public String currency = "WISHLIGHT";
    public static final int MOST_PRICE = 1_000_000;
    public static final List<String> CURRENCIES = List.of("WISHLIGHT", "WISHPRISM", "WISHSTONE");
    public static String currencyName(String id) { return id.charAt(0) + id.substring(1).toLowerCase(java.util.Locale.ROOT); }
    public List<int[]> stars = defaults();

    private static List<int[]> defaults() {
        return new ArrayList<>(List.of(new int[] {15, 0, 0, 0, 0}, new int[] {0, 15, 0, 0, 0}, new int[] {0, 0, 4, 20, 0},
                new int[] {0, 0, 0, 0, 10}, new int[] {20, 20, 0, 0, 0}, new int[] {0, 25, 0, 0, 0}));
    }

    /** Everything the first stars give together. */
    public int[] total(int lit) {
        int[] sum = new int[MOST.length];
        for (int i = 0; i < Math.min(lit, stars.size()); i++) for (int k = 0; k < sum.length; k++) sum[k] += stars.get(i)[k];
        return sum;
    }

    /** A percentage of almost nothing is nothing, so weak companions get at least a few hearts. */
    public static double health(double base, int percent) { return percent <= 0 ? 0 : Math.max(base * percent / 100, percent * .4); }
    /** The same for her own blows: at least one damage for every 15%. */
    public static double damage(double amount, int percent, boolean blow) {
        return percent <= 0 ? 0 : Math.max(amount * percent / 100, blow ? percent / 15.0 : 0);
    }

    static void validate(StarRules rules) {
        if (rules == null || rules.stars == null || rules.stars.size() != STARS) throw new IllegalArgumentException("The constellation settings need six stars.");
        if (rules.refund < 0 || rules.refund > MAX_REFUND) throw new IllegalArgumentException("Wishlight for extra copies must be between 0 and " + MAX_REFUND + ".");
        if (rules.price < 0 || rules.price > MOST_PRICE) throw new IllegalArgumentException("The price of a revival must be between 0 and " + MOST_PRICE + ".");
        if (rules.payback < 0 || rules.payback > MOST_PRICE) throw new IllegalArgumentException("The refund must be between 0 and " + MOST_PRICE + ".");
        if (rules.currency == null || !CURRENCIES.contains(rules.currency)) throw new IllegalArgumentException("Choose Wishlight, Wishprism or Wishstone for revivals.");
        for (int i = 0; i < STARS; i++) {
            int[] star = rules.stars.get(i);
            if (star == null || star.length != MOST.length) throw new IllegalArgumentException("Star " + (i + 1) + " is incomplete.");
            for (int k = 0; k < MOST.length; k++) if (star[k] < 0 || star[k] > MOST[k])
                throw new IllegalArgumentException("Star " + (i + 1) + ": " + NAMES.get(k) + " must be between 0 and " + MOST[k] + ".");
        }
    }
}
