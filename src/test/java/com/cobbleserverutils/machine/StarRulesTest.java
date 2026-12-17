package com.cobbleserverutils.machine;

import static org.junit.jupiter.api.Assertions.*;

import org.junit.jupiter.api.Test;

class StarRulesTest {
    @Test void starsAddUp() {
        var rules = new StarRules();
        assertArrayEquals(new int[] {0, 0, 0, 0, 0}, rules.total(0));
        assertArrayEquals(new int[] {35, 60, 4, 20, 10}, rules.total(6));
        assertArrayEquals(rules.total(6), rules.total(9));
    }
    @Test void weakCompanionsGetAtLeastALittle() {
        assertEquals(6, StarRules.health(20, 15));
        assertEquals(15, StarRules.health(100, 15), 1e-9);
        assertEquals(1, StarRules.damage(3, 15, true), 1e-9);
        assertEquals(.45, StarRules.damage(3, 15, false), 1e-9);
        assertEquals(0, StarRules.damage(3, 0, true));
    }
    @Test void refusesNonsense() {
        assertDoesNotThrow(() -> StarRules.validate(new StarRules()));
        assertThrows(IllegalArgumentException.class, () -> StarRules.validate(null));
        var empty = new StarRules();
        empty.stars.get(2)[0] = -1;
        assertThrows(IllegalArgumentException.class, () -> StarRules.validate(empty));
        var rich = new StarRules();
        rich.refund = StarRules.MAX_REFUND + 1;
        assertThrows(IllegalArgumentException.class, () -> StarRules.validate(rich));
        for (int price : new int[] {-1, StarRules.MOST_PRICE + 1}) {
            var odd = new StarRules();
            odd.price = price;
            assertThrows(IllegalArgumentException.class, () -> StarRules.validate(odd));
            var refund = new StarRules();
            refund.payback = price;
            assertThrows(IllegalArgumentException.class, () -> StarRules.validate(refund));
        }
        var coins = new StarRules();
        coins.currency = "DIAMONDS";
        assertThrows(IllegalArgumentException.class, () -> StarRules.validate(coins));
        var old = new com.google.gson.Gson().fromJson("{\"cooldownMs\":700}", ServerSettings.Data.class);
        assertDoesNotThrow(() -> ServerSettings.validate(old));
    }
}
