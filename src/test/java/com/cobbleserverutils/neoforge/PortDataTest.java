package com.cobbleserverutils.neoforge;

import com.cobbleserverutils.ConfigFiles56;
import com.cobbleserverutils.economy.*;
import com.cobbleserverutils.client.WishMotion;
import java.nio.file.*;
import java.util.*;
import org.junit.jupiter.api.*;
import org.junit.jupiter.api.io.TempDir;
import static org.junit.jupiter.api.Assertions.*;

class PortDataTest {
    @TempDir Path temp;

    @Test void alpha59WalletRoundTripPreservesAllFields() throws Exception {
        Path file = BankPaths.wallet(temp, UUID.randomUUID());
        var w = new ShopModel67.Wallet();
        w.wishes = 12; w.solarWishes = 23; w.lunarWishes = 34; w.verdantWishes = 45;
        w.wishlight = 56; w.wishprism = 67; w.wishstone = 12345;
        w.questReceipts.add("daily-123:quest-7");
        w.weeklyPurchases.put("solar_wish", 3); w.purchaseWeekStart = 987654;
        w.prismUsePeriod = "WEEKLY"; w.prismUsePeriodStart = 1234; w.prismUseCount = 2;
        BankStore67.write(file, w);
        String before = Files.readString(file);
        var read = BankStore67.read(file);
        assertEquals(12, read.wishes); assertEquals(23, read.solarWishes);
        assertEquals(34, read.lunarWishes); assertEquals(45, read.verdantWishes);
        assertEquals(56, read.wishlight); assertEquals(67, read.wishprism); assertEquals(12345, read.wishstone);
        assertEquals(w.questReceipts, read.questReceipts); assertEquals(w.weeklyPurchases, read.weeklyPurchases);
        assertEquals(987654, read.purchaseWeekStart); assertEquals("WEEKLY", read.prismUsePeriod);
        assertEquals(1234, read.prismUsePeriodStart); assertEquals(2, read.prismUseCount);
        assertEquals(before, Files.readString(file), "Reading must never rewrite the source wallet");
    }
    @Test void corruptWalletNeverSilentlyResets() throws Exception {
        for (String json : List.of("{broken", "null", "{\"wishes\":-1}", "{\"solarWishes\":1000000001}")) {
            Path file = temp.resolve("bad.json"); Files.writeString(file, json);
            assertThrows(Exception.class, () -> BankStore67.read(file));
            assertEquals(json, Files.readString(file));
        }
    }
    @Test void readingUnknownPlayerCreatesNoFile() throws Exception {
        Path file = BankPaths.wallet(temp, UUID.randomUUID());
        assertEquals(0, BankStore67.read(file).wishes);
        assertFalse(Files.exists(file));
    }
    @Test void allFourConversionsRetainThe160RateAndRollbackOnSaveFailure() {
        for (WishKind27 kind : WishKind27.values()) {
            var w = new ShopModel67.Wallet(); w.wishstone = 480;
            kind.convert(w, 2, wallet -> {});
            assertEquals(2, kind.balance(w)); assertEquals(160, w.wishstone);
            assertThrows(IllegalStateException.class, () -> kind.convert(w, 1, wallet -> { throw new IllegalStateException("disk full"); }));
            assertEquals(2, kind.balance(w)); assertEquals(160, w.wishstone);
            assertThrows(IllegalArgumentException.class, () -> kind.convert(w, 2, wallet -> {}));
        }
    }
    @Test void legacyConfigMigrationPreservesExistingConsolidatedSettings() throws Exception {
        Path config = temp.resolve("config"); Files.createDirectories(config.resolve("cobblegacha"));
        Files.writeString(config.resolve("cobblegacha-shop.json"), "legacy");
        Files.writeString(config.resolve("cobblegacha/cobblegacha-shop.json"), "current");
        Files.writeString(config.resolve("unrelated.json"), "other mod");
        ConfigFiles56.prepare(config);
        assertEquals("current", Files.readString(config.resolve("cobblegacha/cobblegacha-shop.json")));
        try (var files = Files.list(config.resolve("cobblegacha/legacy-conflicts"))) {
            var archived = files.toList(); assertEquals(1, archived.size()); assertEquals("legacy", Files.readString(archived.getFirst()));
        }
        assertEquals("other mod", Files.readString(config.resolve("unrelated.json")));
        ConfigFiles56.prepare(config);
        assertEquals(config.resolve("cobblegacha/cobblegacha-quests.json"), ConfigFiles56.relocate(config.resolve("cobblegacha-quests.json")));
    }
    @Test void renderingCurvesStayFiniteAndAllModelsExist() throws Exception {
        for (String model : new String[]{"orrery", "cosmic"}) assertNotNull(getClass().getResource("/assets/cobbleserverutils/wish/" + model + ".bin"), model);
        for (String look : new String[]{"orrery", "cosmic"}) for (String kind : new String[]{"gacha", "solar", "lunar", "verdant"})
            assertNotNull(getClass().getResource("/assets/cobbleserverutils/textures/item/wish_flat_" + look + "_" + kind + ".png"), look + " " + kind);
        for (int part = 0; part <= 6; part++) for (double t : new double[]{0, .01, 1, 100, 1_000_000}) {
            float[] p = WishMotion.pose(part, t);
            for (float value : p) assertTrue(Float.isFinite(value));
            assertTrue(p[3] > 0);
        }
    }
    @Test void rankingRevisionFixSurvivesPort() {
        var current = new RankingFlow59.Version(true, 3);
        assertEquals(current, RankingFlow59.accept(current, new RankingFlow59.Version(false, 2)));
        assertFalse(RankingFlow59.accept(current, new RankingFlow59.Version(false, 4)).enabled());
        assertTrue(RankingFlow59.expired(true, 1000, 16000));
        assertFalse(RankingFlow59.applies(0, 0));
    }
    @Test void nativePackUsesFiveRewardsWithoutChangingCosmicPulls() {
        assertEquals(5, com.cobbleserverutils.banner.BannerPack46.normalize(10, true));
        assertEquals(1, com.cobbleserverutils.banner.BannerPack46.normalize(1, true));
        assertEquals(10, com.cobbleserverutils.banner.BannerPack46.normalize(10, false));
    }
    @Test void chestRulesRecognizeModdedChestTablesAndRejectInvalidQuantities() {
        var config = new com.cobbleserverutils.loot.ChestLoot55.Config();
        var rule = new com.cobbleserverutils.loot.ChestLoot55.Rule();
        rule.scope = "ALL_CHESTS"; rule.chance = 100; rule.min = 2; rule.max = 2;
        config.rules.add(rule);
        assertTrue(com.cobbleserverutils.loot.ChestLoot55.matches(rule, "othermod:structures/chests/treasure"));
        assertFalse(com.cobbleserverutils.loot.ChestLoot55.matches(rule, "minecraft:entities/zombie"));
        assertEquals(2, com.cobbleserverutils.loot.ChestLoot55.sample(rule, new Random(1)));
        rule.max = 65;
        assertThrows(IllegalArgumentException.class, () -> com.cobbleserverutils.loot.ChestLoot55.validate(config, id -> true, id -> true));
    }
}
