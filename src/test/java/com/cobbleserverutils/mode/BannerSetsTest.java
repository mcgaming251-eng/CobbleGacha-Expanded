package com.cobbleserverutils.mode;

import static org.junit.jupiter.api.Assertions.*;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Properties;
import org.junit.jupiter.api.Test;

class BannerSetsTest {
    /** A server that has everything, or nothing from one mod. */
    private static BannerSetFile.Stock stock(String missing) {
        return new BannerSetFile.Stock() {
            @Override public List<String> items(String id, boolean featured) { return !missing.isEmpty() && id.startsWith(missing) ? List.of() : List.of(featured ? "!" + id : id); }
            @Override public boolean pokemon(String id) { return !missing.equals("cobblemon"); }
        };
    }

    private static BannerSetFile.Set set(String id) { return BannerSetFile.all().stream().filter(set -> set.id().equals(id)).findFirst().orElseThrow(); }
    private static BannerSetPlan plan(List<String> file, Properties notes) { return new BannerSetPlan(file, notes, stock(""), id -> false, id -> false); }
    private static List<String> fresh() { return new ArrayList<>(List.of("banner.order=standard", "banner.standard.name=Standard")); }

    @Test void everyBannerIsComplete() {
        var ids = new HashSet<String>();
        for (var set : BannerSetFile.all()) for (var banner : set.banners()) {
            assertTrue(ids.add(banner.id()), banner.id() + " is there twice");
            assertTrue(banner.name().length() <= 48 && banner.accent().matches("#[0-9A-F]{6}") && banner.duration().matches("\\d+[dh]"), banner.id());
            assertEquals(BannerSetFile.TIERS, List.copyOf(banner.rewards().keySet()), banner.id());
            var lines = BannerSetFile.write(set, banner, stock(""));
            assertNotNull(lines, banner.id());
            assertTrue(banner.rewards().get("legendary").stream().anyMatch(BannerSetFile.Reward::featured), banner.id());
            assertTrue(banner.rewards().values().stream().flatMap(List::stream).allMatch(reward -> reward.min() >= 1 && reward.max() >= reward.min() && reward.max() <= 64), banner.id());
            assertTrue(banner.style().isEmpty() ? getClass().getResource("/assets/cobbleserverutils/textures/gui/banners/" + banner.id() + ".png") != null : banner.colours().length == 5, banner.id());
        }
    }

    @Test void theThreeAnimationsAreSpreadEvenly() {
        var count = new java.util.HashMap<String, Integer>();
        for (var set : BannerSetFile.all()) {
            String before = "";
            for (var banner : set.banners()) {
                String animation = BannerSetFile.animation(set, banner.id());
                assertNotEquals(before, animation, banner.id());
                count.merge(before = animation, 1, Integer::sum);
            }
        }
        assertEquals(java.util.Set.of("COSMIC", "PACK", "ASTRAL"), count.keySet());
        assertTrue(count.values().stream().allMatch(many -> many >= 25), count.toString());
    }

    @Test void olderBannersGetAnotherAnimationOnce() {
        var file = fresh();
        var notes = new Properties();
        var all = List.of(set("vanilla"));
        plan(file, notes).run(all, set -> true);
        // As the version before wrote them: one is running, one was changed and one had its animation chosen.
        notes.remove(BannerSetPlan.MIXED);
        file.replaceAll(line -> line.matches("banner\\..*\\.animation=.*") ? line.substring(0, line.indexOf('=')) + "=FORGE" : line.equals("banner.lost_relics.name=Lost Relics") ? "banner.lost_relics.name=Mine" : line);
        file.replaceAll(line -> line.equals("banner.miners_cache.animation=FORGE") ? "banner.miners_cache.animation=ASTRAL" : line);
        for (var one : BannerSetFile.read(file).entrySet()) if (!one.getKey().equals("standard") && !one.getKey().equals("lost_relics")) notes.setProperty(BannerSetPlan.GIVEN + one.getKey(), BannerSetFile.print(one.getValue()));
        var plan = new BannerSetPlan(file, notes, stock(""), id -> id.equals("harvest_moon"), id -> false);
        plan.run(all, set -> true);
        var now = BannerSetFile.read(file);
        for (String id : List.of("harvest_moon", "lost_relics", "sunken_kingdom")) assertEquals(BannerSetFile.animation(set("vanilla"), id), now.get(id).get("animation"), id);
        assertEquals("Mine", now.get("lost_relics").get("name"));
        assertTrue(plan(file, notes).untouched("harvest_moon"));
        // A choice made after that is kept.
        file.replaceAll(line -> line.startsWith("banner.lost_relics.animation=") ? "banner.lost_relics.animation=FORGE" : line);
        plan(file, notes).run(all, set -> true);
        assertEquals("FORGE", BannerSetFile.read(file).get("lost_relics").get("animation"));
    }

    @Test void givesOnceAndTakesBackWhatNobodyTouched() {
        var file = fresh();
        var notes = new Properties();
        var all = List.of(set("vanilla"));
        plan(file, notes).run(all, set -> true);
        assertEquals(11, BannerSetFile.order(file).size());
        var before = List.copyOf(file);
        var again = plan(file, notes);
        again.run(all, set -> true);
        assertFalse(again.report.changed());
        assertEquals(before, file);

        // One deleted, one changed: neither comes back nor goes away.
        file.removeIf(line -> line.startsWith("banner.harvest_moon."));
        file.replaceAll(line -> line.startsWith("banner.order=") ? line.replace(",harvest_moon", "") : line.equals("banner.lost_relics.name=Lost Relics") ? "banner.lost_relics.name=Mine" : line);
        plan(file, notes).run(all, set -> true);
        assertFalse(BannerSetFile.order(file).contains("harvest_moon"));
        var gone = plan(file, notes);
        gone.run(all, set -> false);
        assertEquals(List.of("standard", "lost_relics"), BannerSetFile.order(file));
        assertEquals(List.of("Lost Relics"), gone.report.kept);

        // Choosing the set again brings the deleted one back; restoring also undoes the change.
        plan(file, notes).run(all, set -> true);
        assertTrue(BannerSetFile.order(file).contains("harvest_moon") && file.contains("banner.lost_relics.name=Mine"));
        plan(file, notes).restore(set("vanilla"));
        assertTrue(file.contains("banner.lost_relics.name=Lost Relics"));
        assertEquals(11, BannerSetFile.order(file).size());
    }

    @Test void anAdministratorsOwnBannerStays() {
        var file = fresh();
        file.set(0, "banner.order=standard,harvest_moon");
        file.add("banner.harvest_moon.name=My farm");
        var notes = new Properties();
        for (boolean on : new boolean[] {true, false}) plan(file, notes).run(List.of(set("vanilla")), set -> on);
        plan(file, notes).restore(set("vanilla"));
        assertTrue(file.contains("banner.harvest_moon.name=My farm"));
    }

    @Test void oldBannersAreBroughtUpToDate() throws Exception {
        List<String> file;
        try (var old = getClass().getResourceAsStream("/defaults/cobblegacha/cobbleserverutils-banners.properties")) {
            file = new ArrayList<>(new String(old.readAllBytes(), java.nio.charset.StandardCharsets.UTF_8).lines().toList());
        }
        // Deleted before there were sets, and running right now.
        file.removeIf(line -> line.startsWith("banner.dragon."));
        file.replaceAll(line -> line.startsWith("banner.order=") ? line.replace(",dragon,", ",") : line);
        var notes = new Properties();
        var plan = new BannerSetPlan(file, notes, stock(""), id -> id.equals("starter"), id -> false);
        plan.remember(BannerSetFile.all());
        plan.run(List.of(set("cobblemon")), set -> true);
        assertEquals(28, plan.report.updated.size());
        assertEquals(8, plan.report.added.size());
        assertEquals(List.of("First Steps"), plan.report.running);
        assertFalse(BannerSetFile.order(file).contains("dragon"));
        assertTrue(file.stream().anyMatch(line -> line.startsWith("active.arcane_clash.")));
        assertTrue(BannerSetFile.order(file).contains("standard"));
    }

    @Test void aBannerWaitsForWhatItIsAbout() {
        var set = set("cobblemon");
        for (var banner : set.banners()) if (!banner.id().equals("super_duper") && !banner.id().equals("ballsmiths_workshop")) assertNull(BannerSetFile.write(set, banner, stock("cobblemon")), banner.id());
        var workshop = set("armourers_workshop");
        assertNull(BannerSetFile.write(workshop, workshop.banners().getFirst(), stock("armourers_workshop")));
    }
}
