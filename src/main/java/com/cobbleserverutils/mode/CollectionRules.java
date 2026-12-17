package com.cobbleserverutils.mode;

import java.util.ArrayList;
import java.util.List;

/** The settings of the card collection and the arithmetic behind its rewards. Knows nothing of the game, so it can be tested alone. */
public final class CollectionRules {
    public static final int STEPS = 5, MOST_PULLS = 10_000, MOST_EXTRA = 10_000, MOST_ITEMS = 64 * 9;
    public static final List<String> WISHES = List.of("GACHA", "SOLAR", "LUNAR", "VERDANT");

    public static final class Data {
        /** Cards stay grey until the player has what they show. */
        public boolean locked = true;
        public boolean rewards = true;
        /** Whether Pokemon and companions that did not come from a banner count as well. */
        public boolean outsidePokemon, outsideCompanions;
        /** Smaller collections, as with fewer companion mods, give fewer pulls. */
        public boolean scale = true;
        /** Tells players in chat when a reward is ready. */
        public boolean notify = true;
        public Track companions = track(300, new int[][] {{10, 5}, {25, 10}, {50, 20}, {75, 25}, {100, 40}});
        public Track pokemon = track(400, new int[][] {{10, 5}, {25, 10}, {50, 20}, {75, 25}, {100, 40}});
        public Track generations = track(40, new int[][] {{25, 10}, {50, 20}, {75, 30}, {100, 40}});
    }

    /** One collection: its pulls, and the steps on the way that hand them out. */
    public static final class Track {
        public boolean on = true;
        public int pulls;
        public String wish = "GACHA";
        public List<Step> steps = new ArrayList<>();
    }

    /** At this share of the cards, this share of the pulls and whatever else comes with it. A step at 0 percent is not used. */
    public static final class Step {
        public int percent, share, light, prism, count = 1;
        public String item = "";
    }

    private CollectionRules() {}

    private static Track track(int pulls, int[][] steps) {
        var track = new Track();
        track.pulls = pulls;
        for (int[] each : steps) {
            var step = new Step();
            step.percent = each[0];
            step.share = each[1];
            track.steps.add(step);
        }
        return track;
    }

    /** Throws with the reason when something cannot be right. Adds the steps that are missing. */
    public static void validate(Data data) {
        if (data == null || data.companions == null || data.pokemon == null || data.generations == null) throw new IllegalArgumentException("The collection settings are incomplete.");
        check("Companions", data.companions);
        check("Pokédex", data.pokemon);
        check("Generations", data.generations);
    }

    private static void check(String name, Track track) {
        range(name + ": pulls", track.pulls, 0, MOST_PULLS);
        if (!WISHES.contains(track.wish)) throw new IllegalArgumentException(name + ": unknown kind of wish.");
        if (track.steps == null || track.steps.size() > STEPS) throw new IllegalArgumentException(name + ": there can be up to " + STEPS + " steps.");
        while (track.steps.size() < STEPS) track.steps.add(new Step());
        int shares = 0, last = 0;
        for (int i = 0; i < STEPS; i++) {
            var step = track.steps.get(i);
            String where = name + ", step " + (i + 1) + ": ";
            if (step == null) throw new IllegalArgumentException(where + "it is missing.");
            range(where + "cards", step.percent, 0, 100);
            range(where + "share of the pulls", step.share, 0, 100);
            range(where + "Wishlight", step.light, 0, MOST_EXTRA);
            range(where + "Wishprism", step.prism, 0, MOST_EXTRA);
            range(where + "item amount", step.count, 1, MOST_ITEMS);
            step.item = step.item == null ? "" : step.item.strip();
            if (step.percent == 0) continue;
            if (step.percent <= last) throw new IllegalArgumentException(where + "it needs more cards than the step before.");
            last = step.percent;
            shares += step.share;
        }
        if (shares > 100) throw new IllegalArgumentException(name + ": the steps give " + shares + "% of the pulls. Together they can give 100%.");
    }

    private static void range(String name, int value, int min, int max) {
        if (value < min || value > max) throw new IllegalArgumentException(name + " must be between " + min + " and " + max + ".");
    }

    /** The pulls a whole collection gives. full is how many cards it would have with everything installed. */
    public static int total(Data data, Track track, int cards, int full) {
        if (!data.scale || full <= 0 || cards >= full) return track.pulls;
        return cards <= 0 ? 0 : Math.max(Math.min(1, track.pulls), (int) Math.round(track.pulls * (double) cards / full));
    }

    /** The pulls of one step. Rounding never loses or adds any over the whole collection. */
    public static int pulls(Track track, int step, int total) {
        int before = 0;
        for (int i = 0; i < step; i++) if (track.steps.get(i).percent > 0) before += track.steps.get(i).share;
        int here = track.steps.get(step).percent > 0 ? track.steps.get(step).share : 0;
        return (int) (Math.round(total * (before + here) / 100d) - Math.round(total * before / 100d));
    }

    /** How many cards a step asks for. */
    public static int need(int percent, int cards) { return Math.clamp((long) Math.ceil(cards * percent / 100d), 1, Math.max(1, cards)); }
}
