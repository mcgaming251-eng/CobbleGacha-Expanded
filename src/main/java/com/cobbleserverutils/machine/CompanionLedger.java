package com.cobbleserverutils.machine;

import java.util.*;

/**
 * Which companion carries the stars, who has fallen, and who may come back. Plain records without the game, so every rule
 * against cheating can be tested. Each companion has an id that stays with her for good, and a life that changes whenever
 * she is revived: a body with an id but an old life is a leftover, and the game removes it.
 */
public final class CompanionLedger {
    static final int PER_KIND = 5;
    static final long MOST_TEXT = 1_000_000;
    /** Ticks after which a revival is surely part of the saved world: two automatic saves. */
    static final long SAFE = 12_000;
    /** The life of a companion that was refunded. Nobody has it. */
    static final String CLOSED = "closed";

    /** The one companion of a kind that has the stars, and where she was last. */
    public static final class Bond {
        String id = "", seen = "", world = "";
        int x, y, z;
        /** When the stars came to her, and who had them before, in case a crash undoes it. */
        long at;
        String before = "", beforeSeen = "";
    }
    public static final class Fallen {
        String id = "", key = "", name = "", life = "", body = "";
        /** The world's age when she fell. */
        long died;
        /** Already paid for: the world was restored to a moment before the revival. */
        boolean paid;
    }
    static final class Revival {
        Fallen before;
        long at;
    }

    Map<String, Bond> bonds = new TreeMap<>();
    List<Fallen> fallen = new ArrayList<>();
    Map<String, String> lives = new HashMap<>();
    List<Revival> revived = new ArrayList<>();
    /** Summon items won from the gacha and not refunded yet. Only those are ever refunded. */
    Map<String, Integer> credits = new TreeMap<>();
    private boolean counted;

    boolean complete() { return bonds != null && fallen != null && lives != null && revived != null && credits != null; }

    /** Players from before refunds existed get one for each kind they had. */
    void count(Collection<String> owned) {
        if (counted) return;
        counted = true;
        for (String key : owned) if (key.indexOf('#') < 0) credits.putIfAbsent(key, 1);
    }

    void credit(String key, int amount) { credits.merge(key, amount, Integer::sum); }

    /** Gives the stars of a kind to somebody else in one step. Until then whoever had them keeps them. */
    void bind(String key, String id, String body, long now) {
        var old = bonds.get(key);
        if (old != null && old.id.equals(id)) {
            old.seen = body;
            return;
        }
        var next = new Bond();
        next.id = id;
        next.seen = body;
        next.at = now;
        if (old != null) {
            // After several changes in a short time, the first owner is the one the saved world surely knows.
            boolean recent = !old.before.isEmpty() && now - old.at <= SAFE;
            next.before = recent ? old.before : old.id;
            next.beforeSeen = recent ? old.beforeSeen : old.seen;
        }
        bonds.put(key, next);
    }

    /** Whether a body in the world is a leftover of a companion that was revived or refunded since. */
    boolean leftover(String id, String life) {
        String now = lives.get(id);
        return now != null && !now.equals(life);
    }

    /** She stands in the world, so she cannot be dead. */
    boolean stands(String id) { return fallen.removeIf(one -> one.id.equals(id)); }

    boolean fall(Fallen one) {
        if (leftover(one.id, one.life)) return false;
        fallen.removeIf(old -> old.id.equals(one.id));
        fallen.add(one);
        while (fallen.stream().filter(old -> old.key.equals(one.key)).count() > PER_KIND) drop(one.key, one);
        while (fallen.size() > 1 && fallen.stream().mapToLong(old -> old.body.length()).sum() > MOST_TEXT) drop(null, one);
        return true;
    }

    /** Forgets the longest fallen, and the one with the stars only when nobody else is left. */
    private void drop(String key, Fallen except) {
        Fallen chosen = null;
        for (var one : fallen) {
            if (one == except || key != null && !one.key.equals(key)) continue;
            if (chosen == null || bound(chosen) && !bound(one)) chosen = one;
        }
        fallen.remove(chosen);
    }
    private boolean bound(Fallen one) {
        var bond = bonds.get(one.key);
        return bond != null && bond.id.equals(one.id);
    }

    /** The one a button on the page is about: whoever had the stars, else the last to fall. */
    Fallen latest(String key) {
        Fallen found = null;
        for (var one : fallen) if (one.key.equals(key) && (found == null || !bound(found))) found = one;
        return found;
    }
    int count(String key) { return (int) fallen.stream().filter(one -> one.key.equals(key)).count(); }

    void revive(Fallen one, String life, long now) {
        if (!fallen.remove(one)) throw new IllegalArgumentException("This companion is not among the fallen any more.");
        lives.put(one.id, life);
        var revival = new Revival();
        revival.before = one;
        revival.at = now;
        revived.add(revival);
    }

    void refund(Fallen one) {
        int left = credits.getOrDefault(one.key, 0);
        if (left < 1) throw new IllegalArgumentException("Only companions won from the gacha are refunded.");
        if (!fallen.remove(one)) throw new IllegalArgumentException("This companion is not among the fallen any more.");
        if (left == 1) credits.remove(one.key); else credits.put(one.key, left - 1);
        lives.put(one.id, CLOSED);
        if (bound(one)) bonds.remove(one.key);
    }

    /**
     * A server that crashed starts again from its last save, while these records were written at once. Everything here
     * that is younger than the world has not happened there.
     */
    void restart(long world) {
        for (String key : List.copyOf(bonds.keySet())) {
            var bond = bonds.get(key);
            if (bond.at <= world) continue;
            // Whoever got the stars may not exist there. They go back, or to the next one seen.
            bonds.remove(key);
            if (bond.before.isEmpty() || bond.before.equals(bond.id) || CLOSED.equals(lives.get(bond.before))) continue;
            var old = new Bond();
            old.id = bond.before;
            old.seen = bond.beforeSeen;
            bonds.put(key, old);
        }
        fallen.removeIf(one -> one.died > world);
        // Backwards, as one companion may have fallen and come back several times since.
        for (var revival : List.copyOf(revived).reversed()) {
            if (revival.at <= world) continue;
            revived.remove(revival);
            var one = revival.before;
            if (CLOSED.equals(lives.get(one.id))) continue;
            if (one.died > world) {
                // She still stands there, as she was before all this.
                fallen.removeIf(old -> old.id.equals(one.id));
                lives.put(one.id, one.life);
            } else if (fallen.stream().noneMatch(old -> old.id.equals(one.id))) {
                one.paid = true;
                // Any body the crash left of her has the life given then. Her own comes with the next revival.
                one.life = lives.get(one.id);
                fallen.add(one);
            }
        }
    }

    /** Before saving: what the world surely has by now need not be kept. */
    void tidy(long now) { revived.removeIf(revival -> now - revival.at > SAFE); }
}
