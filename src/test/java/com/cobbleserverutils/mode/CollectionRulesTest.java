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
        assertEquals(200, data.legendary.most);
        assertEquals(2, data.legendary.pulls);
        assertEquals(1, data.species.pulls);
        // No region has more Pokemon than its rewards can pay for.
        assertEquals(1, CollectionRules.next(data.species, 155));
        for (var track : List.of(data.companions, data.pokemon)) {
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

    @Test void theFilesOfTheFirstVersionStillWork() {
        var data = usual();
        data.companions.pulls = 301;
        int[] shares = {5, 10, 20, 25, 40};
        for (int i = 0; i < shares.length; i++) {
            data.companions.steps.get(i).pulls = 0;
            data.companions.steps.get(i).share = shares[i];
        }
        CollectionRules.validate(data);
        assertEquals(301, data.companions.pulls);
        assertEquals(15, data.companions.steps.get(0).pulls);
        assertNull(data.companions.steps.get(0).share);
    }

    @Test void aNewTotalIsSpreadOverTheRewards() {
        var data = usual();
        CollectionRules.spread(data.companions, 100);
        CollectionRules.validate(data);
        assertEquals(100, data.companions.pulls);
        assertEquals(List.of(5, 10, 20, 25, 40), data.companions.steps.stream().map(step -> step.pulls).toList());
        CollectionRules.spread(data.companions, 0);
        CollectionRules.spread(data.companions, 7);
        assertEquals(7, data.companions.steps.get(4).pulls);
    }

    @Test void legendariesStopAtTheirMost() {
        var each = usual().legendary;
        each.pulls = 3;
        each.most = 10;
        int sum = 0;
        for (int claimed = 0; claimed < 97; claimed++) sum += CollectionRules.next(each, claimed);
        assertEquals(10, sum);
        assertEquals(1, CollectionRules.next(each, 3));
        assertEquals(0, CollectionRules.next(each, 4));
        var wrong = usual();
        wrong.legendary.wish = "NONE";
        assertThrows(IllegalArgumentException.class, () -> CollectionRules.validate(wrong));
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
        var much = usual();
        much.companions.steps.get(0).pulls = CollectionRules.MOST_PULLS;
        assertThrows(IllegalArgumentException.class, () -> CollectionRules.validate(much));
        var wish = usual();
        wish.species.wish = "NONE";
        assertThrows(IllegalArgumentException.class, () -> CollectionRules.validate(wish));
        var many = usual();
        many.species.pulls = -1;
        assertThrows(IllegalArgumentException.class, () -> CollectionRules.validate(many));
        var unused = usual();
        unused.companions.steps.get(1).percent = 0;
        CollectionRules.validate(unused);
        assertEquals(0, CollectionRules.pulls(unused.companions, 1, 300));
    }
}
