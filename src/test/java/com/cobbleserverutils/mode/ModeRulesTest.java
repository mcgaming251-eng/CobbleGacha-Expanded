package com.cobbleserverutils.mode;

import java.util.Properties;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class ModeRulesTest {
    private static Properties banner(String... pairs) {
        var properties = new Properties();
        for (int i = 0; i < pairs.length; i += 2) properties.setProperty("banner.test." + pairs[i], pairs[i + 1]);
        return properties;
    }

    @Test void aBannerWithoutItsOwnRewardsGivesTheServersPokemon() {
        assertEquals(new ModeRules.Kinds(true, false), ModeRules.kinds(banner(), "test"));
    }

    @Test void onlyRaritiesThatAreSwitchedOnCount() {
        assertEquals(new ModeRules.Kinds(true, false), ModeRules.kinds(banner("customPools", "true", "pokemon.rare", "eevee"), "test"));
        assertEquals(new ModeRules.Kinds(false, false), ModeRules.kinds(banner("customPools", "true", "pokemon.rare", "eevee", "rarityEnabled.rare", "false"), "test"));
        assertEquals(new ModeRules.Kinds(false, false), ModeRules.kinds(banner("customPools", "true", "pokemon.rare", " , "), "test"));
    }

    @Test void aBannerNeedsOneKindOfCharacterTheModeUses() {
        assertTrue(new ModeRules.Kinds(true, true).fits(true, false));
        assertTrue(new ModeRules.Kinds(true, true).fits(false, true));
        assertFalse(new ModeRules.Kinds(false, true).fits(true, false));
        assertFalse(new ModeRules.Kinds(true, false).fits(false, true));
        assertFalse(new ModeRules.Kinds(true, true).fits(false, false));
    }

    @Test void theItemIsFoundInEveryWayARewardIsWritten() throws Exception {
        assertEquals("minecraft:bread", ModeRules.itemId(" minecraft:bread "));
        assertEquals("minecraft:bread", ModeRules.itemId("minecraft:bread[max_stack_size=1]"));
        assertEquals("minecraft:bread", ModeRules.itemId("cobblegacha:stack/q" + java.util.HexFormat.of().formatHex("minecraft:bread{a:1}".getBytes())));
    }
}
