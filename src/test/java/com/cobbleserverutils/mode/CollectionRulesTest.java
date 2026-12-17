package com.cobbleserverutils.mode;

import static org.junit.jupiter.api.Assertions.*;

import java.util.List;
import org.junit.jupiter.api.Test;

class CollectionRulesTest {
    private static CollectionRules.Data usual() {
        var data = new CollectionRules.Data();
        CollectionRules.validate(data);
        return data;
    }

    @Test void theUsualSettingsHandOutEverything() {
        var data = usual();
        assertTrue(data.locked && data.rewards && data.scale && !data.outsidePokemon && !data.outsideCompanions);
        assertEquals(300, data.companions.pulls);
        for (var track : List.of(data.companions, data.pokemon, data.generations)) {
            assertEquals(CollectionRules.STEPS, track.steps.size());
            // No pull is lost or added by rounding, however small the collection is.
            for (int total : new int[] {0, 1, 7, 40, 133, 300, 9999}) {
                int sum = 0;
                for (int i = 0; i < CollectionRules.STEPS; i++) sum += CollectionRules.pulls(track, i, total);
                assertEquals(total, sum);
            }
        }
    }

    @Test void fewerCardsGiveFewerPulls() {
        var data = usual();
        assertEquals(300, CollectionRules.total(data, data.companions, 276, 276));
        assertEquals(150, CollectionRules.total(data, data.companions, 138, 276));
        assertEquals(1, CollectionRules.total(data, data.companions, 1, 10_000));
        assertEquals(0, CollectionRules.total(data, data.companions, 0, 276));
        data.scale = false;
        assertEquals(300, CollectionRules.total(data, data.companions, 138, 276));
    }

    @Test void aStepAsksForWholeCards() {
        assertEquals(1, CollectionRules.need(10, 3));
        assertEquals(3, CollectionRules.need(25, 10));
        assertEquals(10, CollectionRules.need(100, 10));
        assertEquals(1, CollectionRules.need(50, 0));
    }

    @Test void wrongSettingsAreRefused() {
        assertThrows(IllegalArgumentException.class, () -> CollectionRules.validate(null));
        var order = usual();
        order.pokemon.steps.get(1).percent = 5;
        assertThrows(IllegalArgumentException.class, () -> CollectionRules.validate(order));
        var shares = usual();
        shares.companions.steps.get(0).share = 50;
        assertThrows(IllegalArgumentException.class, () -> CollectionRules.validate(shares));
        var wish = usual();
        wish.generations.wish = "NONE";
        assertThrows(IllegalArgumentException.class, () -> CollectionRules.validate(wish));
        var many = usual();
        many.generations.pulls = -1;
        assertThrows(IllegalArgumentException.class, () -> CollectionRules.validate(many));
        var unused = usual();
        unused.companions.steps.get(1).percent = 0;
        CollectionRules.validate(unused);
        assertEquals(0, CollectionRules.pulls(unused.companions, 1, 300));
    }
}
