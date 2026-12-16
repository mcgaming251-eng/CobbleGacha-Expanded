package com.cobbleserverutils.machine;

import org.junit.jupiter.api.Test;
import java.util.*;
import static org.junit.jupiter.api.Assertions.*;

class BannerCheckTest {
    private static BannerCheck.Reward reward(int tier) { return new BannerCheck.Reward(tier, "Reward " + tier, false, false, ""); }
    private static BannerCheck.Draft draft(boolean fifty, BannerCheck.Reward... rewards) { return new BannerCheck.Draft("Spring", fifty, List.of(rewards)); }
    private static BannerCheck.Facts live() {
        var facts = new BannerCheck.Facts();
        facts.saved = facts.running = true;
        facts.mode = "MANUAL";
        return facts;
    }
    private static String titles(List<BannerCheck.Finding> found) { return String.join("|", found.stream().map(BannerCheck.Finding::title).toList()); }

    @Test void completeBannerHasNothingToReport() {
        assertEquals(List.of(), BannerCheck.run(draft(false, reward(0), reward(1), reward(2), reward(3), reward(4)), live()));
    }

    @Test void emptyRarityIsAnErrorUntilItIsDisabled() {
        var facts = live();
        var draft = draft(false, reward(0), reward(1), reward(2), reward(3));
        var found = BannerCheck.run(draft, facts);
        assertTrue(BannerCheck.broken(found));
        assertTrue(titles(found).startsWith("Legendary has no rewards"));
        facts.enabled[4] = false;
        assertEquals(List.of(), BannerCheck.run(draft, facts));
    }

    @Test void brokenItemLeavesItsRarityEmpty() {
        var missing = new BannerCheck.Reward(4, "Lost sword", false, false, "missing");
        var found = BannerCheck.run(draft(false, reward(0), reward(1), reward(2), reward(3), missing), live());
        assertTrue(titles(found).contains("Legendary has no working rewards"));
        assertTrue(titles(found).contains("Lost sword cannot be given"));
        assertEquals(BannerCheck.Level.ERROR, found.getFirst().level());
    }

    @Test void pokemonDoNotCountWhereTheyAreTurnedOff() {
        var facts = live();
        var mon = new BannerCheck.Reward(4, "Mewtwo", true, true, "");
        var draft = draft(false, reward(0), reward(1), reward(2), reward(3), mon);
        assertFalse(BannerCheck.broken(BannerCheck.run(draft, facts)));
        facts.pokemon = false;
        assertTrue(BannerCheck.broken(BannerCheck.run(draft, facts)));
    }

    @Test void fiftyFiftyNeedsAFeaturedReward() {
        var facts = live();
        assertTrue(titles(BannerCheck.run(draft(true, reward(0), reward(1), reward(2), reward(3), reward(4)), facts)).contains("marked Rate-up"));
        var featured = new BannerCheck.Reward(4, "Star", false, true, "");
        assertEquals(List.of(), BannerCheck.run(draft(true, reward(0), reward(1), reward(2), reward(3), featured), facts));
    }

    @Test void builtInRewardsAreNotCalledBroken() {
        var facts = live();
        facts.custom = false;
        assertFalse(BannerCheck.broken(BannerCheck.run(draft(false, reward(0)), facts)));
        assertFalse(BannerCheck.broken(BannerCheck.run(null, facts)));
    }

    @Test void availabilityIsExplained() {
        var facts = live();
        facts.running = false;
        facts.rewards = new int[]{1, 1, 1, 1, 1};
        facts.mode = "DRAFT";
        assertTrue(titles(BannerCheck.run(null, facts)).contains("is a draft"));
        facts.mode = "AUTO";
        assertTrue(titles(BannerCheck.run(null, facts)).contains("automatic rotation"));
        facts.automatic = true;
        assertEquals(List.of(), BannerCheck.run(null, facts));
        facts.taken = facts.slots;
        assertTrue(titles(BannerCheck.run(null, facts)).contains("places are taken"));
    }
}
