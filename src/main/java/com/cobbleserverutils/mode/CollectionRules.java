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
        /** Each legendary and mythical Pokemon has a reward of its own. */
        public Each legendary = new Each(2);
        /** So has every Pokemon of a region. The most pulls are those of one region. */
        public Each species = new Each(1);
    }

    /** One collection: the steps on the way that hand out its pulls. pulls is always their sum. */
    public static final class Track {
        public boolean on = true;
        public int pulls;
        public String wish = "GACHA";
        public List<Step> steps = new ArrayList<>();
    }

    /** At this share of the cards, these pulls and whatever else comes with them. A step at 0 percent is not used. */
    public static final class Step {
        public int percent, pulls, light, prism, count = 1;
        /** Only in files of alpha.76, where a step had a share of the pulls instead. */
        public Integer share;
        public String item = "";
    }

    /** What every single card of a collection gives. Once most pulls were given, the remaining cards give none. */
    public static final class Each {
        public boolean on = true;
        public String wish = "GACHA", item = "";
        public int pulls, most = 200, light, prism, count = 1;

        Each() {}
        Each(int pulls) { this.pulls = pulls; }
    }

    private CollectionRules() {}

    private static Track track(int pulls, int[][] steps) {
        var track = new Track();
        track.pulls = pulls;
        for (int[] each : steps) {
            var step = new Step();
            step.percent = each[0];
            step.pulls = pulls * each[1] / 100;
            track.steps.add(step);
        }
        return track;
    }

    /** Throws with the reason when something cannot be right. Adds the steps that are missing. */
    public static void validate(Data data) {
        if (data == null || data.companions == null || data.pokemon == null || data.legendary == null || data.species == null) throw new IllegalArgumentException("The collection settings are incomplete.");
        check("Companions", data.companions);
        check("Pokédex", data.pokemon);
        check("Legendaries", data.legendary);
        check("Regions", data.species);
    }

    private static void check(String name, Each each) {
        if (!WISHES.contains(each.wish)) throw new IllegalArgumentException(name + ": unknown kind of wish.");
        range(name + ": pulls for each", each.pulls, 0, MOST_PULLS);
        range(name + ": pulls at most", each.most, 0, MOST_PULLS);
        range(name + ": Wishlight", each.light, 0, MOST_EXTRA);
        range(name + ": Wishprism", each.prism, 0, MOST_EXTRA);
        range(name + ": item amount", each.count, 1, MOST_ITEMS);
        each.item = each.item == null ? "" : each.item.strip();
    }

    /** The pulls of the next card after this many were claimed. */
    public static int next(Each each, int claimed) { return (int) Math.clamp(each.most - (long) claimed * each.pulls, 0, each.pulls); }

    private static void check(String name, Track track) {
        if (!WISHES.contains(track.wish)) throw new IllegalArgumentException(name + ": unknown kind of wish.");
        if (track.steps == null || track.steps.size() > STEPS) throw new IllegalArgumentException(name + ": there can be up to " + STEPS + " rewards.");
        while (track.steps.size() < STEPS) track.steps.add(new Step());
        if (track.steps.stream().anyMatch(step -> step != null && step.share != null)) {
            range(name + ": pulls", track.pulls, 0, MOST_PULLS);
            double before = 0;
            for (var step : track.steps) {
                if (step == null) continue;
                int share = step.share == null || step.percent <= 0 ? 0 : Math.clamp(step.share, 0, 100);
                step.pulls = (int) (Math.round(track.pulls * (before + share) / 100) - Math.round(track.pulls * before / 100));
                step.share = null;
                before += share;
            }
        }
        int pulls = 0, last = 0;
        for (int i = 0; i < STEPS; i++) {
            var step = track.steps.get(i);
            String where = name + ", reward " + (i + 1) + ": ";
            if (step == null) throw new IllegalArgumentException(where + "it is missing.");
            range(where + "cards", step.percent, 0, 100);
            range(where + "pulls", step.pulls, 0, MOST_PULLS);
            range(where + "Wishlight", step.light, 0, MOST_EXTRA);
            range(where + "Wishprism", step.prism, 0, MOST_EXTRA);
            range(where + "item amount", step.count, 1, MOST_ITEMS);
            step.item = step.item == null ? "" : step.item.strip();
            if (step.percent == 0) continue;
            if (step.percent <= last) throw new IllegalArgumentException(where + "it needs more cards than the reward before.");
            last = step.percent;
            pulls += step.pulls;
        }
        range(name + ": pulls in all", pulls, 0, MOST_PULLS);
        track.pulls = pulls;
    }

    private static void range(String name, int value, int min, int max) {
        if (value < min || value > max) throw new IllegalArgumentException(name + " must be between " + min + " and " + max + ".");
    }

    /** The pulls a whole collection gives. full is how many cards it would have with everything installed. */
    public static int total(Data data, Track track, int cards, int full) {
        if (!data.scale || full <= 0 || cards >= full) return track.pulls;
        return cards <= 0 ? 0 : Math.max(Math.min(1, track.pulls), (int) Math.round(track.pulls * (double) cards / full));
    }

    /** The pulls of one step when the collection gives total. Rounding never loses or adds any over the whole collection. */
    public static int pulls(Track track, int step, int total) {
        long all = 0, before = 0;
        for (int i = 0; i < track.steps.size(); i++) {
            if (track.steps.get(i).percent <= 0) continue;
            all += track.steps.get(i).pulls;
            if (i < step) before += track.steps.get(i).pulls;
        }
        if (all == 0 || track.steps.get(step).percent <= 0) return 0;
        return (int) (Math.round(total * (double) (before + track.steps.get(step).pulls) / all) - Math.round(total * (double) before / all));
    }

    /** Gives the collection this many pulls, spread over its steps as before. Without any yet, the last step gets them. */
    public static void spread(Track track, int total) {
        var next = new int[track.steps.size()];
        int given = 0, last = -1;
        for (int i = 0; i < next.length; i++) {
            given += next[i] = pulls(track, i, total);
            if (track.steps.get(i).percent > 0) last = i;
        }
        if (last >= 0) next[last] += total - given;
        for (int i = 0; i < next.length; i++) if (track.steps.get(i).percent > 0) track.steps.get(i).pulls = next[i];
        track.pulls = last < 0 ? 0 : total;
    }

    /** How many cards a step asks for. */
    public static int need(int percent, int cards) { return Math.clamp((long) Math.ceil(cards * percent / 100d), 1, Math.max(1, cards)); }
}
