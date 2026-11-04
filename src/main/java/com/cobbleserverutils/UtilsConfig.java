package com.cobbleserverutils;

import com.cobbleserverutils.banner.ConfigPathHooks;
import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import java.io.BufferedReader;
import java.io.BufferedWriter;
import java.nio.file.CopyOption;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.List;
import kotlin.Metadata;
import kotlin.Result;
import kotlin.ResultKt;
import kotlin.Unit;
import kotlin.collections.CollectionsKt;
import kotlin.io.CloseableKt;
import kotlin.jvm.internal.DefaultConstructorMarker;
import kotlin.jvm.internal.Intrinsics;
import kotlin.jvm.internal.SourceDebugExtension;
import com.cobbleserverutils.platform.loader.PlatformLoader;
import org.jetbrains.annotations.NotNull;
import org.slf4j.Logger;

public final class UtilsConfig {
   @NotNull
   public static final UtilsConfig.Companion Companion = new UtilsConfig.Companion(null);
   private int configVersion;
   private int rtpRadiusBlocks = 10000;
   private int rtpCooldownSeconds = 300;
   private int rtpMaxAttempts = 24;
   private int dailyResetHour = 5;
   private int streakMilestoneDays = 7;
   @NotNull
   private List<ItemReward> dailyRewards;
   @NotNull
   private List<ItemReward> streakMilestoneRewards;
   @NotNull
   private String arceusWishItemId;
   private double trainerDropChancePercent;
   @NotNull
   private List<String> bossTrainerTypeIds;
   private int normalDropCount;
   private int bossDropCount;
   private int pokeVialMaxCharge;
   private int pokeVialUseCost;
   private int pokeVialRedstoneRestore;
   private boolean wishChestLootEnabled;
   private double wishChestLootChancePercent;
   private int wishChestMinCount;
   private int wishChestMaxCount;
   private double silverCapChestLootChancePercent;
   @NotNull
   private List<String> wishChestLootTables;
   private int gachaWishCostCount;
   private int gachaCooldownSeconds;
   private int gachaHistorySize;
   private int gachaPokemonLevel;
   private double chanceCommonPercent;
   private double chanceRarePercent;
   private double chanceEpicPercent;
   private double chanceUltraPercent;
   private double chanceLegendaryPercent;
   private int pityEpicPulls;
   private int pityUltraPulls;
   private int pityLegendaryPulls;
   private int legendaryPokemonLevel;
   private double legendaryShinyChancePercent;
   @NotNull
   private List<String> legendaryLabels;
   private double epicMegaStoneChancePercent;
   private double epicMaterialChancePercent;
   @NotNull
   private List<ItemReward> epicMaterials;
   @NotNull
   private List<String> megaStoneNamespaces;
   @NotNull
   private List<String> megaStonePathSuffixes;
   @NotNull
   private List<String> megaStoneExtraItemIds;
   private int multiPullCount;
   private boolean multiPullGuaranteeRare;
   private double rareTierPokemonChancePercent;
   @NotNull
   private List<ItemReward> commonRewards;
   @NotNull
   private List<String> rareBattleItems;
   private double rareMaterialChancePercent;
   @NotNull
   private List<ItemReward> rareMaterials;
   public static final int CURRENT_VERSION = 4;
   private static final Gson GSON = new GsonBuilder().setPrettyPrinting().disableHtmlEscaping().create();
   @NotNull
   private static final Path PATH;

   public UtilsConfig() {
      ItemReward[] var1 = new ItemReward[]{
         new ItemReward("cobblemon:poke_ball", 3, 8),
         new ItemReward("cobblemon:great_ball", 2, 4),
         new ItemReward("cobblemon:ultra_ball", 1, 2),
         new ItemReward("cobblemon:potion", 2, 4),
         new ItemReward("cobblemon:super_potion", 1, 3),
         new ItemReward("cobblemon:revive", 1, 2),
         new ItemReward("cobblemon:exp_candy_s", 2, 4),
         new ItemReward("cobblemon:red_apricorn", 2, 4),
         new ItemReward("cobblemon:blue_apricorn", 2, 4),
         new ItemReward("cobblemon:black_apricorn", 2, 4),
         new ItemReward("cobblemon:rare_candy", 1, 1),
         new ItemReward("minecraft:iron_ingot", 3, 6)
      };
      this.dailyRewards = CollectionsKt.listOf(var1);
      var1 = new ItemReward[]{
         new ItemReward("cobblemon:rare_candy", 3, 3), new ItemReward("cobblemon:ultra_ball", 5, 5), new ItemReward("cobblemon:max_revive", 1, 1)
      };
      this.streakMilestoneRewards = CollectionsKt.listOf(var1);
      this.arceusWishItemId = "cobbleserverutils:desejo_de_arceus";
      this.trainerDropChancePercent = 10.0;
      String[] var3 = new String[]{"leader", "e4", "champ"};
      this.bossTrainerTypeIds = CollectionsKt.listOf(var3);
      this.normalDropCount = 1;
      this.bossDropCount = 1;
      this.pokeVialMaxCharge = 100;
      this.pokeVialUseCost = 20;
      this.pokeVialRedstoneRestore = 20;
      this.wishChestLootEnabled = true;
      this.wishChestLootChancePercent = 15.0;
      this.wishChestMinCount = 1;
      this.wishChestMaxCount = 1;
      this.silverCapChestLootChancePercent = 5.0;
      String[] var4 = new String[]{
         "minecraft:chests/simple_dungeon",
         "minecraft:chests/abandoned_mineshaft",
         "minecraft:chests/stronghold_corridor",
         "minecraft:chests/stronghold_crossing",
         "minecraft:chests/stronghold_library",
         "minecraft:chests/desert_pyramid",
         "minecraft:chests/jungle_temple",
         "minecraft:chests/igloo_chest",
         "minecraft:chests/pillager_outpost",
         "minecraft:chests/woodland_mansion",
         "minecraft:chests/nether_bridge",
         "minecraft:chests/bastion_treasure",
         "minecraft:chests/bastion_other",
         "minecraft:chests/ruined_portal",
         "minecraft:chests/buried_treasure",
         "minecraft:chests/shipwreck_treasure",
         "minecraft:chests/end_city_treasure",
         "minecraft:chests/ancient_city"
      };
      this.wishChestLootTables = CollectionsKt.listOf(var4);
      this.gachaWishCostCount = 1;
      this.gachaCooldownSeconds = 5;
      this.gachaHistorySize = 20;
      this.gachaPokemonLevel = 5;
      this.chanceCommonPercent = 94.43157;
      this.chanceRarePercent = 4.761905;
      this.chanceEpicPercent = 0.694444;
      this.chanceUltraPercent = 0.092081;
      this.chanceLegendaryPercent = 0.02;
      this.pityEpicPulls = 60;
      this.pityUltraPulls = 90;
      this.pityLegendaryPulls = 135;
      this.legendaryPokemonLevel = 50;
      this.legendaryShinyChancePercent = 20.0;
      String[] var5 = new String[]{"legendary", "mythical", "ultra_beast"};
      this.legendaryLabels = CollectionsKt.listOf(var5);
      this.epicMegaStoneChancePercent = 35.0;
      this.epicMaterialChancePercent = 25.0;
      var1 = new ItemReward[]{
         new ItemReward("minecraft:netherite_ingot", 1, 2),
         new ItemReward("minecraft:netherite_scrap", 1, 3),
         new ItemReward("obc:bottle_cap_hp", 1, 1),
         new ItemReward("obc:bottle_cap_attack", 1, 1),
         new ItemReward("obc:bottle_cap_defence", 1, 1),
         new ItemReward("obc:bottle_cap_special_attack", 1, 1),
         new ItemReward("obc:bottle_cap_special_defence", 1, 1),
         new ItemReward("obc:bottle_cap_speed", 1, 1)
      };
      this.epicMaterials = CollectionsKt.listOf(var1);
      this.megaStoneNamespaces = CollectionsKt.listOf("mega_showdown");
      String[] var7 = new String[]{"ite", "ite_x", "ite_y"};
      this.megaStonePathSuffixes = CollectionsKt.listOf(var7);
      this.megaStoneExtraItemIds = CollectionsKt.emptyList();
      this.multiPullCount = 10;
      this.multiPullGuaranteeRare = true;
      this.rareTierPokemonChancePercent = 50.0;
      var1 = new ItemReward[]{
         new ItemReward("cobblemon:red_apricorn", 2, 5),
         new ItemReward("cobblemon:yellow_apricorn", 2, 5),
         new ItemReward("cobblemon:green_apricorn", 2, 5),
         new ItemReward("cobblemon:blue_apricorn", 2, 5),
         new ItemReward("cobblemon:pink_apricorn", 2, 5),
         new ItemReward("cobblemon:white_apricorn", 2, 5),
         new ItemReward("cobblemon:black_apricorn", 2, 5),
         new ItemReward("minecraft:iron_ingot", 3, 8),
         new ItemReward("cobblemon:poke_ball", 5, 10),
         new ItemReward("cobblemon:great_ball", 3, 5),
         new ItemReward("cobblemon:ultra_ball", 1, 3),
         new ItemReward("cobblemon:potion", 2, 4),
         new ItemReward("cobblemon:super_potion", 2, 3),
         new ItemReward("cobblemon:hyper_potion", 1, 2),
         new ItemReward("cobblemon:revive", 1, 2),
         new ItemReward("cobblemon:full_heal", 1, 2),
         new ItemReward("cobblemon:exp_candy_xs", 3, 5),
         new ItemReward("cobblemon:exp_candy_s", 2, 4),
         new ItemReward("minecraft:gold_ingot", 2, 5),
         new ItemReward("minecraft:copper_ingot", 3, 8),
         new ItemReward("minecraft:emerald", 2, 5),
         new ItemReward("minecraft:lapis_lazuli", 4, 10),
         new ItemReward("minecraft:redstone", 4, 12),
         new ItemReward("minecraft:coal", 4, 12),
         new ItemReward("cobblemon:oran_berry", 2, 5),
         new ItemReward("cobblemon:sitrus_berry", 1, 3),
         new ItemReward("cobblemon:lum_berry", 1, 3),
         new ItemReward("cobblemon:leppa_berry", 2, 4),
         new ItemReward("cobblemon:cheri_berry", 2, 4),
         new ItemReward("cobblemon:chesto_berry", 2, 4),
         new ItemReward("cobblemon:pecha_berry", 2, 4),
         new ItemReward("cobblemon:rawst_berry", 2, 4),
         new ItemReward("cobblemon:aspear_berry", 2, 4),
         new ItemReward("cobblemon:persim_berry", 2, 4),
         new ItemReward("cobblemon:pomeg_berry", 1, 3),
         new ItemReward("cobblemon:kelpsy_berry", 1, 3),
         new ItemReward("cobblemon:qualot_berry", 1, 3),
         new ItemReward("cobblemon:hondew_berry", 1, 3),
         new ItemReward("cobblemon:grepa_berry", 1, 3),
         new ItemReward("cobblemon:tamato_berry", 1, 3)
      };
      this.commonRewards = CollectionsKt.listOf(var1);
      String[] var9 = new String[]{
         "cobblemon:leftovers",
         "cobblemon:choice_specs",
         "cobblemon:choice_band",
         "cobblemon:choice_scarf",
         "cobblemon:focus_sash",
         "cobblemon:life_orb",
         "cobblemon:assault_vest",
         "cobblemon:rocky_helmet",
         "cobblemon:expert_belt",
         "cobblemon:muscle_band",
         "cobblemon:wise_glasses",
         "cobblemon:ability_patch",
         "cobblemon:ability_capsule",
         "cobblemon:lonely_mint",
         "cobblemon:adamant_mint",
         "cobblemon:naughty_mint",
         "cobblemon:brave_mint",
         "cobblemon:bold_mint",
         "cobblemon:impish_mint",
         "cobblemon:lax_mint",
         "cobblemon:relaxed_mint",
         "cobblemon:modest_mint",
         "cobblemon:mild_mint",
         "cobblemon:rash_mint",
         "cobblemon:quiet_mint",
         "cobblemon:calm_mint",
         "cobblemon:gentle_mint",
         "cobblemon:careful_mint",
         "cobblemon:sassy_mint",
         "cobblemon:timid_mint",
         "cobblemon:hasty_mint",
         "cobblemon:jolly_mint",
         "cobblemon:naive_mint",
         "cobblemon:serious_mint"
      };
      this.rareBattleItems = CollectionsKt.listOf(var9);
      this.rareMaterialChancePercent = 30.0;
      var1 = new ItemReward[]{
         new ItemReward("obc:bottle_cap", 1, 1),
         new ItemReward("minecraft:diamond", 2, 4),
         new ItemReward("minecraft:emerald", 3, 6),
         new ItemReward("minecraft:amethyst_shard", 3, 8),
         new ItemReward("minecraft:ender_pearl", 2, 5),
         new ItemReward("minecraft:blaze_rod", 2, 4),
         new ItemReward("minecraft:echo_shard", 1, 3),
         new ItemReward("minecraft:experience_bottle", 4, 10),
         new ItemReward("minecraft:gold_block", 1, 2),
         new ItemReward("minecraft:iron_block", 1, 3),
         new ItemReward("minecraft:quartz", 6, 14),
         new ItemReward("minecraft:name_tag", 1, 2),
         new ItemReward("minecraft:heart_of_the_sea", 1, 1)
      };
      this.rareMaterials = CollectionsKt.listOf(var1);
   }

   public final int getConfigVersion() {
      return this.configVersion;
   }

   public final void setConfigVersion(int value) {
      this.configVersion = value;
   }

   public final int getRtpRadiusBlocks() {
      return this.rtpRadiusBlocks;
   }

   public final void setRtpRadiusBlocks(int value) {
      this.rtpRadiusBlocks = value;
   }

   public final int getRtpCooldownSeconds() {
      return this.rtpCooldownSeconds;
   }

   public final void setRtpCooldownSeconds(int value) {
      this.rtpCooldownSeconds = value;
   }

   public final int getRtpMaxAttempts() {
      return this.rtpMaxAttempts;
   }

   public final void setRtpMaxAttempts(int value) {
      this.rtpMaxAttempts = value;
   }

   public final int getDailyResetHour() {
      return this.dailyResetHour;
   }

   public final void setDailyResetHour(int value) {
      this.dailyResetHour = value;
   }

   public final int getStreakMilestoneDays() {
      return this.streakMilestoneDays;
   }

   public final void setStreakMilestoneDays(int value) {
      this.streakMilestoneDays = value;
   }

   @NotNull
   public final List<ItemReward> getDailyRewards() {
      return this.dailyRewards;
   }

   public final void setDailyRewards(@NotNull List<ItemReward> value) {
      Intrinsics.checkNotNullParameter(value, "value");
      this.dailyRewards = value;
   }

   @NotNull
   public final List<ItemReward> getStreakMilestoneRewards() {
      return this.streakMilestoneRewards;
   }

   public final void setStreakMilestoneRewards(@NotNull List<ItemReward> value) {
      Intrinsics.checkNotNullParameter(value, "value");
      this.streakMilestoneRewards = value;
   }

   @NotNull
   public final String getArceusWishItemId() {
      return this.arceusWishItemId;
   }

   public final void setArceusWishItemId(@NotNull String value) {
      Intrinsics.checkNotNullParameter(value, "value");
      this.arceusWishItemId = value;
   }

   public final double getTrainerDropChancePercent() {
      return this.trainerDropChancePercent;
   }

   public final void setTrainerDropChancePercent(double value) {
      this.trainerDropChancePercent = value;
   }

   @NotNull
   public final List<String> getBossTrainerTypeIds() {
      return this.bossTrainerTypeIds;
   }

   public final void setBossTrainerTypeIds(@NotNull List<String> value) {
      Intrinsics.checkNotNullParameter(value, "value");
      this.bossTrainerTypeIds = value;
   }

   public final int getNormalDropCount() {
      return this.normalDropCount;
   }

   public final void setNormalDropCount(int value) {
      this.normalDropCount = value;
   }

   public final int getBossDropCount() {
      return this.bossDropCount;
   }

   public final void setBossDropCount(int value) {
      this.bossDropCount = value;
   }

   public final int getPokeVialMaxCharge() {
      return this.pokeVialMaxCharge;
   }

   public final void setPokeVialMaxCharge(int value) {
      this.pokeVialMaxCharge = value;
   }

   public final int getPokeVialUseCost() {
      return this.pokeVialUseCost;
   }

   public final void setPokeVialUseCost(int value) {
      this.pokeVialUseCost = value;
   }

   public final int getPokeVialRedstoneRestore() {
      return this.pokeVialRedstoneRestore;
   }

   public final void setPokeVialRedstoneRestore(int value) {
      this.pokeVialRedstoneRestore = value;
   }

   public final boolean getWishChestLootEnabled() {
      return this.wishChestLootEnabled;
   }

   public final void setWishChestLootEnabled(boolean value) {
      this.wishChestLootEnabled = value;
   }

   public final double getWishChestLootChancePercent() {
      return this.wishChestLootChancePercent;
   }

   public final void setWishChestLootChancePercent(double value) {
      this.wishChestLootChancePercent = value;
   }

   public final int getWishChestMinCount() {
      return this.wishChestMinCount;
   }

   public final void setWishChestMinCount(int value) {
      this.wishChestMinCount = value;
   }

   public final int getWishChestMaxCount() {
      return this.wishChestMaxCount;
   }

   public final void setWishChestMaxCount(int value) {
      this.wishChestMaxCount = value;
   }

   public final double getSilverCapChestLootChancePercent() {
      return this.silverCapChestLootChancePercent;
   }

   public final void setSilverCapChestLootChancePercent(double value) {
      this.silverCapChestLootChancePercent = value;
   }

   @NotNull
   public final List<String> getWishChestLootTables() {
      return this.wishChestLootTables;
   }

   public final void setWishChestLootTables(@NotNull List<String> value) {
      Intrinsics.checkNotNullParameter(value, "value");
      this.wishChestLootTables = value;
   }

   public final int getGachaWishCostCount() {
      return this.gachaWishCostCount;
   }

   public final void setGachaWishCostCount(int value) {
      this.gachaWishCostCount = value;
   }

   public final int getGachaCooldownSeconds() {
      return this.gachaCooldownSeconds;
   }

   public final void setGachaCooldownSeconds(int value) {
      this.gachaCooldownSeconds = value;
   }

   public final int getGachaHistorySize() {
      return this.gachaHistorySize;
   }

   public final void setGachaHistorySize(int value) {
      this.gachaHistorySize = value;
   }

   public final int getGachaPokemonLevel() {
      return this.gachaPokemonLevel;
   }

   public final void setGachaPokemonLevel(int value) {
      this.gachaPokemonLevel = value;
   }

   public final double getChanceCommonPercent() {
      return this.chanceCommonPercent;
   }

   public final void setChanceCommonPercent(double value) {
      this.chanceCommonPercent = value;
   }

   public final double getChanceRarePercent() {
      return this.chanceRarePercent;
   }

   public final void setChanceRarePercent(double value) {
      this.chanceRarePercent = value;
   }

   public final double getChanceEpicPercent() {
      return this.chanceEpicPercent;
   }

   public final void setChanceEpicPercent(double value) {
      this.chanceEpicPercent = value;
   }

   public final double getChanceUltraPercent() {
      return this.chanceUltraPercent;
   }

   public final void setChanceUltraPercent(double value) {
      this.chanceUltraPercent = value;
   }

   public final double getChanceLegendaryPercent() {
      return this.chanceLegendaryPercent;
   }

   public final void setChanceLegendaryPercent(double value) {
      this.chanceLegendaryPercent = value;
   }

   public final int getPityEpicPulls() {
      return this.pityEpicPulls;
   }

   public final void setPityEpicPulls(int value) {
      this.pityEpicPulls = value;
   }

   public final int getPityUltraPulls() {
      return this.pityUltraPulls;
   }

   public final void setPityUltraPulls(int value) {
      this.pityUltraPulls = value;
   }

   public final int getPityLegendaryPulls() {
      return this.pityLegendaryPulls;
   }

   public final void setPityLegendaryPulls(int value) {
      this.pityLegendaryPulls = value;
   }

   public final int getLegendaryPokemonLevel() {
      return this.legendaryPokemonLevel;
   }

   public final void setLegendaryPokemonLevel(int value) {
      this.legendaryPokemonLevel = value;
   }

   public final double getLegendaryShinyChancePercent() {
      return this.legendaryShinyChancePercent;
   }

   public final void setLegendaryShinyChancePercent(double value) {
      this.legendaryShinyChancePercent = value;
   }

   @NotNull
   public final List<String> getLegendaryLabels() {
      return this.legendaryLabels;
   }

   public final void setLegendaryLabels(@NotNull List<String> value) {
      Intrinsics.checkNotNullParameter(value, "value");
      this.legendaryLabels = value;
   }

   public final double getEpicMegaStoneChancePercent() {
      return this.epicMegaStoneChancePercent;
   }

   public final void setEpicMegaStoneChancePercent(double value) {
      this.epicMegaStoneChancePercent = value;
   }

   public final double getEpicMaterialChancePercent() {
      return this.epicMaterialChancePercent;
   }

   public final void setEpicMaterialChancePercent(double value) {
      this.epicMaterialChancePercent = value;
   }

   @NotNull
   public final List<ItemReward> getEpicMaterials() {
      return this.epicMaterials;
   }

   public final void setEpicMaterials(@NotNull List<ItemReward> value) {
      Intrinsics.checkNotNullParameter(value, "value");
      this.epicMaterials = value;
   }

   @NotNull
   public final List<String> getMegaStoneNamespaces() {
      return this.megaStoneNamespaces;
   }

   public final void setMegaStoneNamespaces(@NotNull List<String> value) {
      Intrinsics.checkNotNullParameter(value, "value");
      this.megaStoneNamespaces = value;
   }

   @NotNull
   public final List<String> getMegaStonePathSuffixes() {
      return this.megaStonePathSuffixes;
   }

   public final void setMegaStonePathSuffixes(@NotNull List<String> value) {
      Intrinsics.checkNotNullParameter(value, "value");
      this.megaStonePathSuffixes = value;
   }

   @NotNull
   public final List<String> getMegaStoneExtraItemIds() {
      return this.megaStoneExtraItemIds;
   }

   public final void setMegaStoneExtraItemIds(@NotNull List<String> value) {
      Intrinsics.checkNotNullParameter(value, "value");
      this.megaStoneExtraItemIds = value;
   }

   public final int getMultiPullCount() {
      return this.multiPullCount;
   }

   public final void setMultiPullCount(int value) {
      this.multiPullCount = value;
   }

   public final boolean getMultiPullGuaranteeRare() {
      return this.multiPullGuaranteeRare;
   }

   public final void setMultiPullGuaranteeRare(boolean value) {
      this.multiPullGuaranteeRare = value;
   }

   public final double getRareTierPokemonChancePercent() {
      return this.rareTierPokemonChancePercent;
   }

   public final void setRareTierPokemonChancePercent(double value) {
      this.rareTierPokemonChancePercent = value;
   }

   @NotNull
   public final List<ItemReward> getCommonRewards() {
      return this.commonRewards;
   }

   public final void setCommonRewards(@NotNull List<ItemReward> value) {
      Intrinsics.checkNotNullParameter(value, "value");
      this.commonRewards = value;
   }

   @NotNull
   public final List<String> getRareBattleItems() {
      return this.rareBattleItems;
   }

   public final void setRareBattleItems(@NotNull List<String> value) {
      Intrinsics.checkNotNullParameter(value, "value");
      this.rareBattleItems = value;
   }

   public final double getRareMaterialChancePercent() {
      return this.rareMaterialChancePercent;
   }

   public final void setRareMaterialChancePercent(double value) {
      this.rareMaterialChancePercent = value;
   }

   @NotNull
   public final List<ItemReward> getRareMaterials() {
      return this.rareMaterials;
   }

   public final void setRareMaterials(@NotNull List<ItemReward> value) {
      Intrinsics.checkNotNullParameter(value, "value");
      this.rareMaterials = value;
   }

   public final void save() { try { saveChecked(); } catch (java.io.IOException e) { UtilsConfig.<RuntimeException>rethrow(e); } }
   @SuppressWarnings("unchecked") private static <E extends Throwable> void rethrow(Throwable e) throws E { throw (E)e; }
   private void saveChecked() throws java.io.IOException {
      Files.createDirectories(PATH.getParent());
      var var1 = Files.newBufferedWriter(PATH);
      Throwable var2 = null;

      try {
         BufferedWriter it = var1;
         int $i$a$_use_UtilsConfig$save$1 = 0;
         GSON.toJson(this, it);
         Unit var9 = Unit.INSTANCE;
      } catch (Throwable var7) {
         var2 = var7;
         throw var7;
      } finally {
         CloseableKt.closeFinally(var1, var2);
      }
   }

   static {
      Path var10000 = com.cobbleserverutils.ConfigFiles56.relocate(ConfigPathHooks.relocate(com.cobbleserverutils.ConfigFiles56.relocate(PlatformLoader.getInstance().getConfigDir().resolve("cobbleserverutils.json"))));
      Intrinsics.checkNotNullExpressionValue(var10000, "resolve(...)");
      PATH = var10000;
   }

   @Metadata(
      mv = {2, 2, 0},
      k = 1,
      xi = 48,
      d1 = "\u0000,\n\u0002\u0018\u0002\n\u0002\u0010\u0000\n\u0002\b\u0002\n\u0002\u0018\u0002\n\u0002\b\u0002\n\u0002\u0010\b\n\u0002\b\u0002\n\u0002\u0018\u0002\n\u0002\b\u0003\n\u0002\u0018\u0002\n\u0002\b\u0003\b\u0086\u0003\u0018\u00002\u00020\u0001B\t\b\u0002¢\u0006\u0004\b\u0002\u0010\u0003J\r\u0010\u0005\u001a\u00020\u0004¢\u0006\u0004\b\u0005\u0010\u0006R\u0014\u0010\b\u001a\u00020\u00078\u0006X\u0086T¢\u0006\u0006\n\u0004\b\b\u0010\tR\u001c\u0010\f\u001a\n \u000b*\u0004\u0018\u00010\n0\n8\u0002X\u0082\u0004¢\u0006\u0006\n\u0004\b\f\u0010\rR\u0014\u0010\u000f\u001a\u00020\u000e8\u0002X\u0082\u0004¢\u0006\u0006\n\u0004\b\u000f\u0010\u0010¨\u0006\u0011",
      d2 = {
            "Lcom/cobbleserverutils/UtilsConfig$Companion;",
            "",
            "<init>",
            "()V",
            "Lcom/cobbleserverutils/UtilsConfig;",
            "load",
            "()Lcom/cobbleserverutils/UtilsConfig;",
            "",
            "CURRENT_VERSION",
            "I",
            "Lcom/google/gson/Gson;",
            "kotlin.jvm.PlatformType",
            "GSON",
            "Lcom/google/gson/Gson;",
            "Ljava/nio/file/Path;",
            "PATH",
            "Ljava/nio/file/Path;",
            "GachaAndServerUtils"
      }
   )
   @SourceDebugExtension(
      "SMAP\nUtilsConfig.kt\nKotlin\n*S Kotlin\n*F\n+ 1 UtilsConfig.kt\ncom/cobbleserverutils/UtilsConfig$Companion\n+ 2 fake.kt\nkotlin/jvm/internal/FakeKt\n*L\n1#1,279:1\n1#2:280\n*E\n"
   )
   public static final class Companion {
      private Companion() {
      }

      @NotNull
      public final UtilsConfig load() {
         if (Files.exists(UtilsConfig.PATH)) {
            UtilsConfig var2;
            try {
               var var16 = Files.newBufferedReader(UtilsConfig.PATH);
               Throwable $this$load_u24lambda_u241 = null;

               UtilsConfig var21;
               try {
                  BufferedReader it = var16;
                  int $i$a$_use_UtilsConfig$Companion$load$loaded$1 = 0;
                  var21 = (UtilsConfig)UtilsConfig.GSON.fromJson(it, UtilsConfig.class);
               } catch (Throwable var12) {
                  $this$load_u24lambda_u241 = var12;
                  throw var12;
               } finally {
                  CloseableKt.closeFinally(var16, $this$load_u24lambda_u241);
               }

               var2 = var21;
            } catch (Exception var14) {
               ServerUtils.INSTANCE.getLOGGER().error("Config inválida em {}, usando valores padrão", UtilsConfig.PATH, var14);
               var2 = null;
            }

            UtilsConfig loaded = var2;
            if (var2 != null && var2.getConfigVersion() == 4) {
               var2.save();
               return var2;
            }

            UtilsConfig.Companion var17 = this;

            try {
               Object $this$load_u24lambda_u241 = var17;
               int $i$a$_runCatching_UtilsConfig$Companion$load$1 = 0;
               Path backup = UtilsConfig.PATH.resolveSibling("cobbleserverutils.json.v" + (loaded != null ? loaded.getConfigVersion() : "unknown") + ".bak");
               Path var10000 = UtilsConfig.PATH;
               CopyOption[] var6 = new CopyOption[]{StandardCopyOption.REPLACE_EXISTING};
               Files.copy(var10000, backup, var6);
               Logger var25 = ServerUtils.INSTANCE.getLOGGER();
               Object[] var24 = new Object[]{loaded != null ? loaded.getConfigVersion() : "?", 4, backup.getFileName()};
               var25.warn("Config antiga (v{}) regenerada para v{}. Backup salvo em {}", var24);
               $this$load_u24lambda_u241 = (Unit.INSTANCE);
            } catch (Throwable var11) {
               Object var18 = (ResultKt.createFailure(var11));
            }
         }

         UtilsConfig fresh = new UtilsConfig();
         fresh.setConfigVersion(4);
         fresh.save();
         return fresh;
      }

      // $VF: synthetic method
      public Companion(DefaultConstructorMarker $constructor_marker) {
         this();
      }
   }
}
