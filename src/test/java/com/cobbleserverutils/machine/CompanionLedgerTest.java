package com.cobbleserverutils.machine;

import com.google.gson.Gson;
import org.junit.jupiter.api.Test;
import java.util.*;
import static org.junit.jupiter.api.Assertions.*;

class CompanionLedgerTest {
    private static final String KIND = "evowaifucompanion:akira_waifu";
    private static final Gson JSON = new Gson();

    private static CompanionLedger.Fallen dead(String id, String life, long at) {
        var one = new CompanionLedger.Fallen();
        one.id = id; one.life = life; one.key = KIND; one.name = id; one.died = at; one.body = "gear";
        return one;
    }
    private static void bind(CompanionLedger ledger, String id) {
        var bond = new CompanionLedger.Bond();
        bond.id = id;
        ledger.bonds.put(KIND, bond);
    }

    @Test void revivedOnceAndOldBodyIsALeftover() {
        var ledger = new CompanionLedger();
        ledger.fall(dead("a", "", 10));
        var one = ledger.latest(KIND);
        ledger.revive(one, "new", 20);
        assertNull(ledger.latest(KIND));
        assertTrue(ledger.leftover("a", ""));
        assertFalse(ledger.leftover("a", "new"));
        assertThrows(IllegalArgumentException.class, () -> ledger.revive(one, "again", 21));
        assertFalse(ledger.fall(dead("a", "", 30)), "an old body cannot die for a second record");
    }

    @Test void refundNeedsAWinAndHappensOnce() {
        var ledger = new CompanionLedger();
        ledger.fall(dead("a", "", 1));
        assertThrows(IllegalArgumentException.class, () -> ledger.refund(ledger.latest(KIND)));
        assertEquals(1, ledger.count(KIND), "a refused refund keeps the record");
        ledger.credit(KIND, 1);
        ledger.fall(dead("b", "", 2));
        bind(ledger, "b");
        var one = ledger.latest(KIND);
        assertEquals("b", one.id, "the one with the stars comes first");
        ledger.refund(one);
        assertTrue(ledger.leftover("b", ""));
        assertNull(ledger.bonds.get(KIND));
        assertThrows(IllegalArgumentException.class, () -> ledger.refund(one));
        assertThrows(IllegalArgumentException.class, () -> ledger.refund(ledger.latest(KIND)), "one win, one refund");
    }

    @Test void olderPlayersGetOneRefundPerKindOnlyOnce() {
        var ledger = new CompanionLedger();
        ledger.count(Set.of(KIND, KIND + "#abc"));
        assertEquals(Map.of(KIND, 1), ledger.credits);
        ledger.fall(dead("a", "", 1));
        ledger.refund(ledger.latest(KIND));
        var again = JSON.fromJson(JSON.toJson(ledger), CompanionLedger.class);
        again.count(Set.of(KIND));
        assertTrue(again.credits.isEmpty());
    }

    @Test void theFallenAreLimitedAndTheStarsStay() {
        var ledger = new CompanionLedger();
        bind(ledger, "0");
        for (int i = 0; i < 50; i++) ledger.fall(dead("" + i, "", i));
        assertEquals(CompanionLedger.PER_KIND, ledger.count(KIND));
        assertEquals("0", ledger.latest(KIND).id);
        for (int i = 0; i < 40; i++) {
            var big = dead("big" + i, "", i);
            big.key = "kind:" + i;
            big.body = "x".repeat(200_000);
            ledger.fall(big);
        }
        assertTrue(ledger.fallen.stream().mapToLong(one -> one.body.length()).sum() <= CompanionLedger.MOST_TEXT);
    }

    @Test void standingCompanionIsNotDead() {
        var ledger = new CompanionLedger();
        ledger.fall(dead("a", "", 5));
        assertTrue(ledger.stands("a"));
        assertNull(ledger.latest(KIND));
    }

    @Test void crashBeforeARevivalWasSaved() {
        var ledger = new CompanionLedger();
        ledger.fall(dead("a", "", 100));
        ledger.revive(ledger.latest(KIND), "l1", 200);
        ledger.restart(150); // Dead in the saved world, and the player has paid.
        assertTrue(ledger.latest(KIND).paid);
        ledger.revive(ledger.latest(KIND), "l2", 160);
        assertTrue(ledger.leftover("a", "l1") && ledger.leftover("a", ""));
        ledger.restart(50); // Now from before she ever fell.
        assertFalse(ledger.leftover("a", "l1") && ledger.leftover("a", ""), "the body in the world stays valid");
        assertNull(ledger.latest(KIND));
    }

    @Test void movedStarsSurviveACrash() {
        var ledger = new CompanionLedger();
        ledger.bind(KIND, "a", "body a", 10);
        ledger.bind(KIND, "b", "body b", 100);
        ledger.restart(150);
        assertEquals("b", ledger.bonds.get(KIND).id, "saved in the world, so it stays");
        ledger.bind(KIND, "c", "body c", 200);
        ledger.bind(KIND, "d", "body d", 210);
        ledger.restart(150);
        assertEquals("a", ledger.bonds.get(KIND).id, "back to somebody the saved world has");
        assertEquals("body a", ledger.bonds.get(KIND).seen);
        ledger.bind(KIND, "e", "body e", 20_000);
        ledger.bind(KIND, "e", "body e2", 20_001);
        ledger.lives.put("a", CompanionLedger.CLOSED);
        ledger.restart(160);
        assertNull(ledger.bonds.get(KIND), "a refunded companion gets nothing back; the next one seen does");
    }

    /** Plays random lives, saves, crashes, revivals and refunds, and looks for anyone or anything that exists twice. */
    @Test void nothingIsEverDuplicated() {
        for (int seed = 0; seed < 3000; seed++) {
            var random = new Random(seed);
            var ledger = new CompanionLedger();
            int wins = random.nextInt(4), eggs = 4, refunds = 0, free = 0, crashes = 0;
            ledger.credit(KIND, wins);
            // A body is its id and life. The world is what is loaded; the save is what a crash returns to.
            List<String[]> world = new ArrayList<>(), save = new ArrayList<>();
            Set<String> refunded = new HashSet<>(), born = new TreeSet<>(), bornSaved = new TreeSet<>();
            long now = 1, savedAt = 0;
            int lives = 0;
            for (int step = 0; step < 120; step++) {
                now += 1 + random.nextInt(50);
                switch (random.nextInt(8)) {
                    case 0 -> { if (born.size() < eggs) { String id = "c" + step; world.add(new String[] {id, ""}); born.add(id); } }
                    case 1, 2 -> {
                        if (world.isEmpty()) break;
                        var body = world.remove(random.nextInt(world.size()));
                        ledger.fall(dead(body[0], body[1], now));
                    }
                    case 3, 4 -> {
                        var one = ledger.latest(KIND);
                        if (one == null) break;
                        if (one.paid) free++;
                        String life = "L" + ++lives;
                        ledger.revive(one, life, now);
                        world.add(new String[] {one.id, life});
                    }
                    case 5 -> {
                        var one = ledger.latest(KIND);
                        if (one == null) break;
                        try {
                            ledger.refund(one);
                            refunds++;
                            assertTrue(refunded.add(one.id), "refunded twice");
                        } catch (IllegalArgumentException refused) {
                            assertEquals(wins, refunds);
                        }
                    }
                    case 6 -> { save = new ArrayList<>(world); bornSaved = new TreeSet<>(born); savedAt = now; ledger.tidy(now); }
                    default -> {
                        if (random.nextInt(3) > 0) break;
                        crashes++;
                        // Single places of the world may have been written later than the rest of it.
                        var late = new ArrayList<>(save);
                        for (var body : world) if (random.nextInt(4) == 0 && late.stream().noneMatch(old -> old[0].equals(body[0]) && old[1].equals(body[1]))) late.add(body);
                        world = late;
                        born = new TreeSet<>(bornSaved);
                        for (var body : world) born.add(body[0]);
                        now = savedAt;
                        ledger = JSON.fromJson(JSON.toJson(ledger), CompanionLedger.class);
                        ledger.restart(savedAt);
                    }
                }
                // Every body that is loaded gets looked at, as the game does in its first tick.
                var book = ledger;
                world.removeIf(body -> book.leftover(body[0], body[1]));
                world.forEach(body -> book.stands(body[0]));
                var seen = new HashSet<String>();
                for (var body : world) {
                    assertTrue(seen.add(body[0]), "two of " + body[0] + ", seed " + seed + " step " + step);
                    assertFalse(refunded.contains(body[0]), "refunded but alive, seed " + seed);
                }
                for (var one : ledger.fallen) {
                    assertTrue(seen.add(one.id), "alive and fallen, seed " + seed + " step " + step);
                    assertFalse(refunded.contains(one.id), "refunded but still fallen, seed " + seed);
                }
                for (String id : born) assertTrue(seen.contains(id) || refunded.contains(id) || crashes > 0, "lost " + id + ", seed " + seed + " step " + step);
                assertTrue(refunds <= wins);
                assertTrue(free == 0 || crashes > 0, "free revivals only follow a crash");
            }
        }
    }
}
