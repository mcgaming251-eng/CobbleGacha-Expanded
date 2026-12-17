package com.cobbleserverutils.client;

import static org.junit.jupiter.api.Assertions.*;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Random;
import org.junit.jupiter.api.Test;

class PackTableTest {
    private static final Path ART = Path.of("src/main/resources/assets/cobbleserverutils/cardpack");

    @Test void threeCardsFollowTheFilm() {
        var table = new PackTable(3);
        assertEquals(0, table.age(0, 199));
        assertEquals(0, table.age(2, 217));
        assertFalse(table.front(0, 266.9));
        assertTrue(table.front(0, 267));
        assertTrue(table.front(1, 309) && !table.front(2, 350) && table.front(2, 351));
        assertEquals(121, PackTable.place(3, 0).x());
        assertEquals(519, PackTable.place(3, 1).x());
        assertEquals(320, PackTable.place(3, 2).x());
    }

    @Test void cardsStayOnTheStageAndApart() {
        for (int count = 1; count <= PackTable.MOST; count++) for (int a = 0; a < count; a++) {
            var one = PackTable.place(count, a);
            assertTrue(one.x() - one.height() * .35 > 4 && one.x() + one.height() * .35 < 636 && one.y() + one.height() / 2 < 331, count + "/" + a);
            for (int b = 0; b < a; b++) {
                var other = PackTable.place(count, b);
                assertTrue(Math.abs(one.x() - other.x()) > (one.height() + other.height()) * .35, count + ": " + a + " over " + b);
            }
        }
    }

    @Test void everyRewardIsShownOnceAndTheBestLast() {
        var random = new Random(7);
        for (int round = 0; round < 500; round++) {
            int[] rarity = random.ints(1 + random.nextInt(5), 0, 5).toArray(), order = PackTable.order(rarity);
            var seen = new HashSet<Integer>();
            for (int i : order) {
                assertTrue(seen.add(i));
                assertTrue(rarity[i] <= rarity[order[order.length - 1]]);
            }
            assertEquals(rarity.length, seen.size());
        }
    }

    @Test void hurryingTurnsEveryCardOverSoon() {
        for (int at = 100; at < 480; at += 3) {
            var table = new PackTable(5);
            table.hurry(at);
            table.hurry(at + 2);
            for (int slot = 0; slot < 5; slot++) assertTrue(table.age(slot, at) < 0 || !table.front(slot, at) || at >= PackTable.FLIP, "no card may jump to its front");
            assertTrue(table.done(Math.max(at, PackTable.ENTER) + 130));
        }
    }

    @Test void typesFindTheirDesignInAnyOrder() {
        assertEquals("flying_ice", PackTable.key(List.of("Ice", "Flying")));
        assertEquals("flying_ice", PackTable.key(List.of("flying", "ice")));
        assertEquals("fire", PackTable.key(List.of("fire", "Fire")));
        assertNull(PackTable.key(List.of()));
    }

    @Test void everyPictureIsThere() throws Exception {
        var keys = new ArrayList<String>();
        for (int a = 0; a < 18; a++) for (int b = a; b < 18; b++) keys.add(PackTable.key(a == b ? List.of(PackTable.TYPES.get(a)) : List.of(PackTable.TYPES.get(a), PackTable.TYPES.get(b))));
        var listed = Files.readAllLines(ART.resolve("fronts.txt"));
        assertEquals(171, listed.size());
        assertEquals(new HashSet<>(keys), new HashSet<>(listed));
        for (String key : keys) for (String part : List.of("a", "b", "s")) assertTrue(Files.size(ART.resolve("front/" + key + "_" + part + ".jpg")) > 2000, key);
        for (String kind : List.of("pokemon", "waifu", "item")) for (String rarity : PackTable.RARITIES) {
            assertTrue(Files.exists(ART.resolve("back/" + kind + "_" + rarity + ".jpg")));
            assertTrue(Files.readAllLines(ART.resolve("wrappers.txt")).stream().anyMatch(line -> line.endsWith(" " + kind + " " + rarity)), kind + " " + rarity);
        }
        for (String line : Files.readAllLines(ART.resolve("wrappers.txt"))) assertTrue(Files.exists(ART.resolve("wrapper/" + line.split(" ")[0] + ".jpg")), line);
    }
}
