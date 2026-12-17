package com.cobbleserverutils.mode;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Properties;
import java.util.function.Predicate;

/**
 * Brings the banner file in line with the sets a server wants. Banners an administrator made, changed or deleted are
 * left alone; the notes say which banners came from a set and how they looked then.
 */
final class BannerSetPlan {
    static final String GIVEN = "given.", MIXED = "animations.mixed";

    /** What happened to the banners, by name. */
    static final class Report {
        final List<String> added = new ArrayList<>(), updated = new ArrayList<>(), removed = new ArrayList<>(), kept = new ArrayList<>(), running = new ArrayList<>();
        int animated;
        boolean changed() { return animated > 0 || !added.isEmpty() || !updated.isEmpty() || !removed.isEmpty(); }
    }

    private final List<String> file;
    private final Properties notes;
    private final BannerSetFile.Stock stock;
    /** Banners that players can pull on now, and those that start by themselves later. */
    private final Predicate<String> running, scheduled;
    private final Map<String, Map<String, String>> banners;
    private final List<String> order;
    final Report report = new Report();

    BannerSetPlan(List<String> file, Properties notes, BannerSetFile.Stock stock, Predicate<String> running, Predicate<String> scheduled) {
        this.file = file;
        this.notes = notes;
        this.stock = stock;
        this.running = running;
        this.scheduled = scheduled;
        banners = BannerSetFile.read(file);
        order = BannerSetFile.order(file);
    }

    /** On a server that had these banners before there were sets, the missing ones were deleted on purpose. */
    void remember(List<BannerSetFile.Set> sets) {
        for (var set : sets) {
            var old = set.banners().stream().map(BannerSetFile.Banner::id).filter(BannerSetFile::known).toList();
            if (old.stream().noneMatch(order::contains)) continue;
            for (String id : old) if (!order.contains(id)) notes.setProperty(GIVEN + id, "deleted");
        }
    }

    /**
     * All banners once came with the same animation. This spreads them over the showcases a single time, also the running
     * and changed ones, as it touches nobody's odds. A showcase that somebody chose stays.
     */
    private void mix(List<BannerSetFile.Set> sets) {
        if (notes.containsKey(MIXED)) return;
        notes.setProperty(MIXED, "true");
        for (var set : sets) for (var banner : set.banners()) {
            var now = banners.get(banner.id());
            String fresh = BannerSetFile.animation(set, banner.id());
            if (now == null || !order.contains(banner.id()) || !notes.containsKey(GIVEN + banner.id()) && !BannerSetFile.known(banner.id())
                    || !List.of("COSMIC", "FORGE", "CONSTELLATION").contains(now.getOrDefault("animation", "COSMIC")) || fresh.equals(now.get("animation"))) continue;
            boolean untouched = untouched(banner.id());
            String key = "banner." + banner.id() + ".animation=";
            file.removeIf(line -> line.startsWith(key));
            file.add(key + fresh);
            now.put("animation", fresh);
            if (untouched) notes.setProperty(GIVEN + banner.id(), BannerSetFile.print(now));
            report.animated++;
        }
    }

    void run(List<BannerSetFile.Set> sets, Predicate<BannerSetFile.Set> wanted) {
        mix(sets);
        for (var set : sets) {
            boolean want = wanted.test(set);
            for (var banner : set.banners()) {
                if (want) give(set, banner, false);
                else take(banner);
            }
        }
    }

    /** Puts a set back the way it came, with everything that was deleted or changed. */
    void restore(BannerSetFile.Set set) {
        for (var banner : set.banners()) {
            if (!order.contains(banner.id())) notes.remove(GIVEN + banner.id());
            give(set, banner, true);
        }
    }

    boolean untouched(String id) {
        var now = banners.get(id);
        if (now == null) return false;
        String print = BannerSetFile.print(now);
        return print.equals(notes.getProperty(GIVEN + id)) || BannerSetFile.older(id, print);
    }

    private void give(BannerSetFile.Set set, BannerSetFile.Banner banner, boolean force) {
        String id = banner.id();
        boolean here = order.contains(id);
        if (!here && notes.containsKey(GIVEN + id)) return;
        if (here && !force && !untouched(id)) return;
        // An administrator's own banner can have the same id; it never came from a set.
        if (here && force && !notes.containsKey(GIVEN + id) && !BannerSetFile.known(id)) return;
        var fresh = BannerSetFile.write(set, banner, stock);
        if (fresh == null) return;
        String print = BannerSetFile.print(fresh);
        if (here && print.equals(BannerSetFile.print(banners.get(id)))) {
            notes.setProperty(GIVEN + id, print);
            return;
        }
        if (here && running.test(id)) {
            // Nobody's odds change in the middle of a banner.
            report.running.add(banner.name());
            return;
        }
        if (here) file.removeIf(line -> line.startsWith("banner." + id + "."));
        else order.add(id);
        fresh.forEach((key, value) -> file.add("banner." + id + "." + key + "=" + value));
        banners.put(id, new LinkedHashMap<>(fresh));
        notes.setProperty(GIVEN + id, print);
        (here ? report.updated : report.added).add(banner.name());
        writeOrder();
    }

    private void take(BannerSetFile.Banner banner) {
        String id = banner.id();
        if (!order.contains(id)) {
            // Choosing the set again brings it back.
            notes.remove(GIVEN + id);
            return;
        }
        if (!untouched(id)) {
            if (notes.containsKey(GIVEN + id) || BannerSetFile.known(id)) report.kept.add(banner.name());
            return;
        }
        if (running.test(id) || scheduled.test(id)) {
            report.running.add(banner.name());
            return;
        }
        file.removeIf(line -> line.startsWith("banner." + id + ".") || line.startsWith("active." + id + ".") || line.startsWith("schedule." + id + "."));
        order.remove(id);
        banners.remove(id);
        notes.remove(GIVEN + id);
        report.removed.add(banner.name());
        writeOrder();
    }

    private void writeOrder() {
        String line = "banner.order=" + String.join(",", order);
        for (int i = 0; i < file.size(); i++) if (file.get(i).startsWith("banner.order=")) {
            file.set(i, line);
            return;
        }
        file.add(0, line);
    }
}
