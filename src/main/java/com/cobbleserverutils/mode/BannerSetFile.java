package com.cobbleserverutils.mode;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.HexFormat;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.regex.Pattern;

/** The banner sets that come with the mod, as written in banner-sets.txt. Nothing here needs the game. */
public final class BannerSetFile {
    public static final List<String> TIERS = List.of("common", "rare", "epic", "ultra", "legendary");
    private static final Pattern AMOUNT = Pattern.compile("~(\\d+)(?:-(\\d+))?$");

    public record Set(String id, String mod, String title, String animation, String about, List<Banner> banners) {}

    /** {@code style} is empty for banners that have their own scene. Five colours: the sky's three, then the two lights. */
    public record Banner(String id, String name, String accent, String duration, String style, int[] colours, Map<String, List<Reward>> rewards) {}

    public record Reward(boolean featured, boolean pokemon, String id, int min, int max) {}

    /** What a server has. */
    public interface Stock {
        /** The reward texts for an item, or for every item that fits an id with a star. Empty when the server has none. */
        List<String> items(String id, boolean featured);
        /** Whether a Pokemon, or its form, exists here and has a model. */
        boolean pokemon(String id);
    }

    private static final List<String> SHOWCASES = List.of("COSMIC", "PACK", "ASTRAL");
    private static List<Set> sets;
    private static Map<String, List<String>> older;

    private BannerSetFile() {}

    public static synchronized List<Set> all() {
        if (sets == null) sets = parse(lines("banner-sets.txt"));
        return sets;
    }

    /** Whether a banner is written like one that came with an earlier version. */
    static synchronized boolean older(String banner, String print) {
        if (older == null) {
            older = new LinkedHashMap<>();
            for (String line : lines("older-banners.txt")) {
                int cut = line.indexOf('=');
                if (cut > 0 && !line.startsWith("#")) older.put(line.substring(0, cut), List.of(line.substring(cut + 1).split(",")));
            }
        }
        return older.getOrDefault(banner, List.of()).contains(print);
    }

    /** Whether earlier versions came with this banner. */
    static synchronized boolean known(String banner) {
        older(banner, "");
        return older.containsKey(banner);
    }

    private static List<String> lines(String name) {
        try (var stream = BannerSetFile.class.getResourceAsStream("/defaults/cobblegacha/" + name)) {
            if (stream == null) throw new IOException("It is missing from the mod");
            return new BufferedReader(new InputStreamReader(stream, StandardCharsets.UTF_8)).lines().toList();
        } catch (IOException failure) {
            throw new IllegalStateException("Cannot read " + name, failure);
        }
    }

    static List<Set> parse(List<String> lines) {
        var found = new ArrayList<Set>();
        for (String raw : lines) {
            String line = raw.strip();
            if (line.isEmpty() || line.startsWith("#")) continue;
            if (line.startsWith("=")) {
                String[] part = line.substring(1).strip().split("\\s*\\|\\s*", 5);
                found.add(new Set(part[0], part[1], part[2], part[3], part[4], new ArrayList<>()));
            } else if (line.startsWith("+")) {
                String[] part = line.substring(1).strip().split("\\s*\\|\\s*");
                String style = "";
                int[] colours = {};
                if (part.length > 4) {
                    String[] look = part[4].split("\\s+");
                    style = look[0];
                    colours = new int[5];
                    for (int i = 0; i < 5; i++) colours[i] = Integer.parseInt(look[i + 1], 16);
                }
                found.getLast().banners.add(new Banner(part[0], part[1], part[2], part[3], style, colours, new LinkedHashMap<>()));
            } else {
                String[] part = line.split("\\s+");
                if (!TIERS.contains(part[0])) throw new IllegalArgumentException("Unknown rarity in banner-sets.txt: " + line);
                var rewards = new ArrayList<Reward>();
                for (int i = 1; i < part.length; i++) rewards.add(reward(part[i], found.getLast().mod));
                found.getLast().banners.getLast().rewards.put(part[0], List.copyOf(rewards));
            }
        }
        return List.copyOf(found);
    }

    /** The pull animation of a banner. In a mixed set neighbours never share one, and where a set starts differs as well. */
    static String animation(Set set, String banner) {
        if (!set.animation.equals("MIX")) return set.animation;
        int at = 0;
        while (at < set.banners.size() && !set.banners.get(at).id.equals(banner)) at++;
        return SHOWCASES.get(Math.floorMod(set.id.hashCode() + at, SHOWCASES.size()));
    }

    private static Reward reward(String text, String mod) {
        boolean featured = text.startsWith("!");
        if (featured) text = text.substring(1);
        int min = 1, max = 1;
        var amount = AMOUNT.matcher(text);
        if (amount.find()) {
            min = Integer.parseInt(amount.group(1));
            max = amount.group(2) == null ? min : Integer.parseInt(amount.group(2));
            text = text.substring(0, amount.start());
        }
        if (text.startsWith("%")) {
            text = text.substring(1);
            return new Reward(featured, true, text.contains(":") ? text : "cobblemon:" + text, min, max);
        }
        int data = text.indexOf('[');
        String id = data < 0 ? text : text.substring(0, data);
        if (id.startsWith(":")) text = mod + text;
        else if (id.startsWith("c:")) text = "cobblemon" + text.substring(1);
        else if (!id.contains(":")) text = "minecraft:" + text;
        return new Reward(featured, false, text, min, max);
    }

    /**
     * The banner as the banner file holds it, without the "banner.id." in front, or null while the server lacks what the
     * banner is about: everything legendary, or every featured reward.
     */
    static Map<String, String> write(Set set, Banner banner, Stock stock) {
        var lines = new LinkedHashMap<String, String>();
        lines.put("name", banner.name);
        lines.put("permanent", "false");
        lines.put("defaultDuration", banner.duration);
        lines.put("texture", "cobbleserverutils:textures/gui/banners/" + banner.id + ".png");
        lines.put("accent", banner.accent);
        lines.put("animation", animation(set, banner.id));
        lines.put("customPools", "true");
        lines.put("rateUpMultiplier", "1.50");
        lines.put("fiftyFiftyTier", "legendary");
        lines.put("guaranteeGroup", "limited");
        var allow = new LinkedHashSet<String>();
        var featuredPokemon = new LinkedHashSet<String>();
        // A reward that a star also covers belongs where it was written by name.
        var named = new HashSet<String>();
        for (var tier : banner.rewards.values()) for (var reward : tier) named.add(reward.id);
        boolean featured = false, others = false;
        for (String tier : TIERS) {
            var pokemon = new LinkedHashSet<String>();
            var items = new LinkedHashMap<String, String>();
            for (var reward : banner.rewards.getOrDefault(tier, List.of())) {
                boolean got = false;
                if (reward.pokemon) {
                    if (stock.pokemon(reward.id)) {
                        got = true;
                        pokemon.add(reward.id);
                        if (reward.featured) featuredPokemon.add(reward.id);
                    }
                } else {
                    for (String item : stock.items(reward.id, reward.featured)) {
                        if (reward.id.contains("*") && named.contains(item)) continue;
                        got = true;
                        items.putIfAbsent(item, item + "~" + reward.min + "~" + reward.max);
                    }
                }
                if (got && tier.equals("legendary")) {
                    if (reward.featured) featured = true;
                    else others = true;
                }
            }
            allow.addAll(pokemon);
            lines.put("pokemon." + tier, String.join(",", pokemon));
            lines.put("items." + tier, String.join(",", items.keySet()));
            lines.put("itemAmounts." + tier, String.join(";", items.values()));
            if (pokemon.isEmpty() && items.isEmpty()) lines.put("rarityEnabled." + tier, "false");
        }
        if (!featured) return null;
        lines.put("fiftyFifty", String.valueOf(others));
        lines.put("pokemon", String.join(",", allow));
        lines.put("rateUpPokemon", String.join(",", featuredPokemon));
        return lines;
    }

    /** What tells a banner nobody changed from one somebody did. When it runs is not part of it. */
    static String print(Map<String, String> banner) {
        var text = new StringBuilder();
        for (var line : new TreeMap<>(banner).entrySet()) {
            if (line.getKey().equals("startAt") || line.getKey().equals("scheduledDuration")) continue;
            text.append(line.getKey()).append('=').append(line.getValue().strip()).append('\n');
        }
        try {
            return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(text.toString().getBytes(StandardCharsets.UTF_8))).substring(0, 16);
        } catch (NoSuchAlgorithmException impossible) {
            throw new IllegalStateException(impossible);
        }
    }

    /** The lines of every banner in a banner file, by banner. */
    static Map<String, Map<String, String>> read(List<String> file) {
        var found = new LinkedHashMap<String, Map<String, String>>();
        for (String line : file) {
            int dot = line.startsWith("banner.") ? line.indexOf('.', 7) : -1, cut = line.indexOf('=');
            if (dot < 0 || cut < dot) continue;
            found.computeIfAbsent(line.substring(7, dot), id -> new LinkedHashMap<>()).put(line.substring(dot + 1, cut), line.substring(cut + 1));
        }
        return found;
    }

    static List<String> order(List<String> file) {
        for (String line : file) if (line.startsWith("banner.order=")) {
            return new ArrayList<>(java.util.Arrays.stream(line.substring(13).split(",")).map(id -> id.strip().toLowerCase(Locale.ROOT)).filter(id -> !id.isEmpty()).toList());
        }
        return new ArrayList<>();
    }
}
