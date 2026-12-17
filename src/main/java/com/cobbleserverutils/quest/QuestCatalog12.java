package com.cobbleserverutils.quest;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;

public final class QuestCatalog12 {
   public static final Set<String> TYPES = Set.of(
      "CAPTURE",
      "HATCH",
      "FOSSIL",
      "EVOLVE",
      "LEVEL_UP",
      "BATTLE_WIN",
      "BREAK_BLOCK",
      "MINE_ORE",
      "CHOP_LOG",
      "QUARRY_STONE",
      "DIG_SOIL",
      "HARVEST_CROP",
      "DEFEAT_HOSTILE",
      "DEFEAT_MOB", "DEFEAT_BOSS", "WIN_RAID",
      "CATCH_FISH", "TRAVEL",
      "CRAFT_ITEM", "PLACE_BLOCK", "ENCHANT_ITEM", "TRADE_VILLAGER", "BREED_ANIMAL", "EAT_FOOD", "PLAY_TIME",
      "PULL", "PULL_COMPANION", "LIGHT_STAR", "PLAY_MACHINE", "DAILY_REWARD", "BUY_OFFER", "CLAIM_QUEST"
   );
   public static final Set<String> MODES = Set.of("ITEM", "COBBLEMON", "WAIFU", "MIXED");
   /** The most quests one server keeps, over all modes. */
   public static final int MOST = 256;
   public static final List<String> CATEGORIES = List.of("COLLECTION", "TRAINING", "BATTLES", "ADVENTURE", "SURVIVAL", "GACHA");
   public static final List<QuestCatalog12.Template> TEMPLATES = List.of(
      new QuestCatalog12.Template("COLLECTION", "Catch Pokemon", "Any successful capture", "CAPTURE", "", "", 5),
      new QuestCatalog12.Template("COLLECTION", "Shiny hunt", "Catch shiny Pokemon", "CAPTURE", "SHINY", "true", 1),
      new QuestCatalog12.Template("COLLECTION", "Species hunt", "Choose a species in Filters", "CAPTURE", "SPECIES", "pikachu", 3),
      new QuestCatalog12.Template("COLLECTION", "Type specialist", "Choose an element in Filters", "CAPTURE", "TYPE", "fire", 5),
      new QuestCatalog12.Template("COLLECTION", "Legendary hunt", "Catch a legendary Pokemon", "CAPTURE", "LABEL", "legendary", 1),
      new QuestCatalog12.Template("COLLECTION", "Hatch eggs", "Hatch Pokemon from eggs", "HATCH", "", "", 1),
      new QuestCatalog12.Template("COLLECTION", "Fossil revival", "Revive a fossil Pokemon", "FOSSIL", "", "", 1),
      new QuestCatalog12.Template("TRAINING", "Evolution", "Complete Pokemon evolutions", "EVOLVE", "", "", 1),
      new QuestCatalog12.Template("TRAINING", "Gain levels", "Total Pokemon levels gained", "LEVEL_UP", "", "", 5),
      new QuestCatalog12.Template("BATTLES", "Win battles", "Win Pokemon battles; catches excluded", "BATTLE_WIN", "", "", 3),
      new QuestCatalog12.Template("ADVENTURE", "Break blocks", "Break blocks in survival", "BREAK_BLOCK", "", "", 64),
      new QuestCatalog12.Template("ADVENTURE", "Ore prospector", "Mine vanilla ore blocks in survival", "MINE_ORE", "", "", 16),
      new QuestCatalog12.Template("ADVENTURE", "Woodcutter", "Break vanilla logs or stems in survival", "CHOP_LOG", "", "", 32),
      new QuestCatalog12.Template("ADVENTURE", "Stone quarry", "Mine natural stone blocks in survival", "QUARRY_STONE", "", "", 64),
      new QuestCatalog12.Template("ADVENTURE", "Groundwork", "Dig soil, sand or gravel in survival", "DIG_SOIL", "", "", 64),
      new QuestCatalog12.Template("ADVENTURE", "Harvest crops", "Break fully grown crop plants in survival", "HARVEST_CROP", "", "", 16),
      new QuestCatalog12.Template("BATTLES", "Monster hunter", "Defeat hostile mobs in survival", "DEFEAT_HOSTILE", "", "", 10),
      new QuestCatalog12.Template("BATTLES", "Defeat mobs", "Any mob, or choose one in Filters", "DEFEAT_MOB", "", "", 20),
      new QuestCatalog12.Template("BATTLES", "Boss fight", "Dragon, Wither, Warden, Elder Guardian", "DEFEAT_BOSS", "", "", 1),
      new QuestCatalog12.Template("BATTLES", "Win a raid", "Help a village win a raid", "WIN_RAID", "", "", 1),
      new QuestCatalog12.Template("ADVENTURE", "Go fishing", "Catch anything with a fishing rod", "CATCH_FISH", "", "", 5),
      new QuestCatalog12.Template("ADVENTURE", "Travel", "Blocks travelled, on foot or by ride", "TRAVEL", "", "", 2000),
      new QuestCatalog12.Template("SURVIVAL", "Craft items", "Craft or smelt; pick an item in Filters", "CRAFT_ITEM", "", "", 32),
      new QuestCatalog12.Template("SURVIVAL", "Build", "Place blocks; pick a block in Filters", "PLACE_BLOCK", "", "", 64),
      new QuestCatalog12.Template("SURVIVAL", "Enchant items", "Use an enchanting table", "ENCHANT_ITEM", "", "", 3),
      new QuestCatalog12.Template("SURVIVAL", "Trade with villagers", "Each finished trade counts", "TRADE_VILLAGER", "", "", 8),
      new QuestCatalog12.Template("SURVIVAL", "Breed animals", "Breed two animals together", "BREED_ANIMAL", "", "", 4),
      new QuestCatalog12.Template("SURVIVAL", "Eat food", "Eat meals; pick a food in Filters", "EAT_FOOD", "", "", 8),
      new QuestCatalog12.Template("SURVIVAL", "Play time", "Minutes spent on the server", "PLAY_TIME", "", "", 60),
      new QuestCatalog12.Template("GACHA", "Make wishes", "Any banner; a x10 counts as ten", "PULL", "", "", 10),
      new QuestCatalog12.Template("GACHA", "Lucky wish", "Wish a Legendary or choose a rarity", "PULL", "RARITY", "LEGENDARY", 1),
      new QuestCatalog12.Template("GACHA", "Wish a companion", "Companions from banners", "PULL_COMPANION", "", "", 2),
      new QuestCatalog12.Template("GACHA", "Light a star", "Raise a companion's constellation", "LIGHT_STAR", "", "", 1),
      new QuestCatalog12.Template("GACHA", "Play wish machines", "Machines placed in the world", "PLAY_MACHINE", "", "", 3),
      new QuestCatalog12.Template("GACHA", "Daily reward", "Claim the daily reward", "DAILY_REWARD", "", "", 1),
      new QuestCatalog12.Template("GACHA", "Wish Exchange", "Buy something in the shop", "BUY_OFFER", "", "", 1),
      new QuestCatalog12.Template("GACHA", "Finish quests", "Claim rewards of other quests", "CLAIM_QUEST", "", "", 5)
   );

   /** Set by the quest editor: whether the server's gacha mode has Pokemon objectives. */
   public static boolean pokemonObjectives = true;

   public static boolean companionObjectives = true;
   /** The server's gacha mode in the quest editor, and whether the editor lists the other modes' quests as well. */
   public static String editorMode = "";
   public static boolean allModes;

   /** Whether the quest editor lists this quest. */
   public static boolean shown(QuestDefinition67 quest) {
      return allModes || inUse(quest);
   }

   /** Whether the running mode uses this quest, whatever the editor lists. */
   public static boolean inUse(QuestDefinition67 quest) {
      return offeredType(quest.type) && (quest.mode == null || quest.mode.isEmpty() || editorMode.isEmpty() || quest.mode.equals(editorMode));
   }

   private static boolean offeredType(String type) { return (pokemonObjectives || vanillaObjective(type)) && (companionObjectives || !companionObjective(type)); }
   public static boolean offered(Template template) { return offeredType(template.type()); }
   public static boolean offered(String category) { return TEMPLATES.stream().anyMatch(template -> template.category().equals(category) && offered(template)); }

   public static boolean available(QuestDefinition67 quest) {
      if (quest.mode != null && !quest.mode.isEmpty() && !quest.mode.equals(com.cobbleserverutils.mode.GachaProfiles.current().name())) return false;
      if (companionObjective(quest.type) && !com.cobbleserverutils.mode.GachaProfiles.usesCompanions()) return false;
      if ("LIGHT_STAR".equals(quest.type) && !com.cobbleserverutils.machine.Constellations.enabled()) return false;
      // A quest that pays with something of another gacha mode waits until that mode is used.
      if (quest.extraReward != null && "ITEM".equals(quest.extraReward.kind) && !com.cobbleserverutils.mode.ModeRules.item(quest.extraReward.value)) return false;
      if (com.cobbleserverutils.mode.GachaProfiles.usesPokemon()) return true;
      if (!vanillaObjective(quest.type)) return false;
      if (quest.extraReward == null) return true;
      return "ITEM".equals(quest.extraReward.kind) && quest.extraReward.value != null && !quest.extraReward.value.startsWith("cobblemon:");
   }

   public static boolean vanillaObjective(String type) {
      return !pokemonFilters(type) && !"BATTLE_WIN".equals(type);
   }

   public static boolean companionObjective(String type) { return "PULL_COMPANION".equals(type) || "LIGHT_STAR".equals(type); }

   public static boolean pokemonFilters(String var0) {
      return Set.of("CAPTURE", "HATCH", "FOSSIL", "EVOLVE", "LEVEL_UP").contains(var0);
   }

   public static String category(String var0) {
      return switch (var0) {
         case "EVOLVE", "LEVEL_UP" -> "TRAINING";
         case "BATTLE_WIN", "DEFEAT_HOSTILE", "DEFEAT_MOB", "DEFEAT_BOSS", "WIN_RAID" -> "BATTLES";
         case "BREAK_BLOCK", "MINE_ORE", "CHOP_LOG", "QUARRY_STONE", "DIG_SOIL", "HARVEST_CROP", "CATCH_FISH", "TRAVEL" -> "ADVENTURE";
         case "CRAFT_ITEM", "PLACE_BLOCK", "ENCHANT_ITEM", "TRADE_VILLAGER", "BREED_ANIMAL", "EAT_FOOD", "PLAY_TIME" -> "SURVIVAL";
         case "PULL", "PULL_COMPANION", "LIGHT_STAR", "PLAY_MACHINE", "DAILY_REWARD", "BUY_OFFER", "CLAIM_QUEST" -> "GACHA";
         default -> "COLLECTION";
      };
   }

   public static String icon(String var0) {
      return switch (var0) {
         case "CHOP_LOG" -> "TREE";
         case "HARVEST_CROP" -> "WHEAT";
         case "MINE_ORE" -> "ORE";
         case "QUARRY_STONE" -> "BLOCK";
         case "DIG_SOIL" -> "SOIL";
         case "HATCH" -> "EGG";
         case "FOSSIL" -> "FOSSIL";
         case "PLACE_BLOCK" -> "BLOCK";
         case "LIGHT_STAR" -> "STAR";
         case "DEFEAT_MOB", "DEFEAT_BOSS", "WIN_RAID", "CATCH_FISH", "TRAVEL", "CRAFT_ITEM", "ENCHANT_ITEM", "TRADE_VILLAGER", "BREED_ANIMAL",
            "EAT_FOOD", "PLAY_TIME", "PULL", "PULL_COMPANION", "PLAY_MACHINE", "DAILY_REWARD", "BUY_OFFER", "CLAIM_QUEST" -> var0;
         default -> category(var0);
      };
   }

   public static String name(String var0) {
      return switch (var0) {
         case "CAPTURE" -> "Catch Pokemon";
         case "HATCH" -> "Hatch eggs";
         case "FOSSIL" -> "Revive fossils";
         case "EVOLVE" -> "Evolve Pokemon";
         case "LEVEL_UP" -> "Gain Pokemon levels";
         case "BATTLE_WIN" -> "Win Pokemon battles";
         case "BREAK_BLOCK" -> "Break blocks";
         case "MINE_ORE" -> "Mine ore";
         case "CHOP_LOG" -> "Chop logs";
         case "QUARRY_STONE" -> "Quarry stone";
         case "DIG_SOIL" -> "Dig soil";
         case "HARVEST_CROP" -> "Harvest crops";
         case "DEFEAT_HOSTILE" -> "Defeat hostile mobs";
         case "DEFEAT_MOB" -> "Defeat mobs";
         case "DEFEAT_BOSS" -> "Defeat bosses";
         case "WIN_RAID" -> "Win raids";
         case "CATCH_FISH" -> "Go fishing";
         case "TRAVEL" -> "Travel";
         case "CRAFT_ITEM" -> "Craft items";
         case "PLACE_BLOCK" -> "Place blocks";
         case "ENCHANT_ITEM" -> "Enchant items";
         case "TRADE_VILLAGER" -> "Trade with villagers";
         case "BREED_ANIMAL" -> "Breed animals";
         case "EAT_FOOD" -> "Eat food";
         case "PLAY_TIME" -> "Play time";
         case "PULL" -> "Make wishes";
         case "PULL_COMPANION" -> "Wish companions";
         case "LIGHT_STAR" -> "Light stars";
         case "PLAY_MACHINE" -> "Play wish machines";
         case "DAILY_REWARD" -> "Claim daily rewards";
         case "BUY_OFFER" -> "Buy in the Wish Exchange";
         case "CLAIM_QUEST" -> "Finish other quests";
         default -> var0;
      };
   }

   /** What a player reads under the quest's name. */
   public static String describe(String type, int n) {
      boolean one = n == 1;
      return switch (type) {
         case "CAPTURE" -> "Catch " + n + " Pokemon.";
         case "HATCH" -> one ? "Hatch an egg." : "Hatch " + n + " eggs.";
         case "FOSSIL" -> one ? "Revive a fossil." : "Revive " + n + " fossils.";
         case "EVOLVE" -> "Evolve " + n + " Pokemon.";
         case "LEVEL_UP" -> "Gain " + n + " Pokemon levels in total.";
         case "BATTLE_WIN" -> "Win " + n + " Pokemon battle" + (one ? "." : "s.");
         case "BREAK_BLOCK" -> "Break " + n + " blocks in survival.";
         case "MINE_ORE" -> "Break " + n + " vanilla ore blocks.";
         case "CHOP_LOG" -> "Gather " + n + " unstripped logs or stems.";
         case "QUARRY_STONE" -> "Quarry " + n + " stone-family blocks.";
         case "DIG_SOIL" -> "Dig " + n + " soil, sand or gravel blocks.";
         case "HARVEST_CROP" -> "Break " + n + " fully grown crops.";
         case "DEFEAT_HOSTILE" -> "Defeat " + n + " hostile Minecraft mobs.";
         case "DEFEAT_MOB" -> one ? "Defeat a mob of any kind." : "Defeat " + n + " mobs of any kind.";
         case "DEFEAT_BOSS" -> one ? "Defeat a boss: Ender Dragon, Wither, Warden or Elder Guardian." : "Defeat " + n + " bosses, such as Elder Guardians or the Wither.";
         case "WIN_RAID" -> one ? "Win a village raid." : "Win " + n + " village raids.";
         case "CATCH_FISH" -> "Reel in " + n + " catch" + (one ? "" : "es") + " with a fishing rod.";
         case "TRAVEL" -> "Travel " + n + " blocks, on foot or by any ride.";
         case "CRAFT_ITEM" -> "Craft or smelt " + n + " item" + (one ? "." : "s.");
         case "PLACE_BLOCK" -> "Place " + n + " block" + (one ? "." : "s.");
         case "ENCHANT_ITEM" -> one ? "Enchant an item at an enchanting table." : "Enchant " + n + " items at an enchanting table.";
         case "TRADE_VILLAGER" -> "Trade with villagers " + n + " time" + (one ? "." : "s.");
         case "BREED_ANIMAL" -> "Breed animals " + n + " time" + (one ? "." : "s.");
         case "EAT_FOOD" -> "Eat " + n + " meal" + (one ? "." : "s.");
         case "PLAY_TIME" -> "Spend " + n + " minute" + (one ? "" : "s") + " on the server.";
         case "PULL" -> one ? "Make a wish on any banner." : "Make " + n + " wishes on any banner.";
         case "PULL_COMPANION" -> one ? "Wish a companion from a banner." : "Wish " + n + " companions from banners.";
         case "LIGHT_STAR" -> one ? "Light a star of a companion." : "Light " + n + " stars of your companions.";
         case "PLAY_MACHINE" -> one ? "Play a wish machine." : "Play wish machines " + n + " times.";
         case "DAILY_REWARD" -> one ? "Claim your daily reward." : "Claim your daily reward " + n + " times.";
         case "BUY_OFFER" -> one ? "Buy something in the Wish Exchange." : "Buy " + n + " things in the Wish Exchange.";
         case "CLAIM_QUEST" -> "Finish " + n + " other quest" + (one ? "" : "s") + " and claim the reward.";
         default -> "Complete the objective.";
      };
   }

   public static void apply(QuestDefinition67 var0, int var1) {
      QuestCatalog12.Template var2 = TEMPLATES.get(var1);
      var0.type = var2.type();
      var0.title = var2.title();
      var0.description = var2.key().isEmpty() ? describe(var2.type(), var2.target()) : var2.type().equals("PULL") ? "Wish a Legendary from any banner." : var2.hint();
      var0.target = var2.target();
      var0.conditions.clear();
      if (!var2.key().isEmpty()) {
         QuestDefinition67.Condition var3 = new QuestDefinition67.Condition();
         var3.key = var2.key();
         var3.value = var2.value();
         var3.operator = QuestFilters.operator(var3.key).isEmpty() ? "EQUALS" : QuestFilters.operator(var3.key);
         var0.conditions.add(var3);
      }
   }

   public static String rewards(QuestDefinition67 var0) {
      ArrayList var1 = new ArrayList();
      if (var0.rewardWishstone > 0) {
         var1.add(var0.rewardWishstone + " Wishstone");
      }

      if (var0.rewardWishes > 0) {
         var1.add(var0.rewardWishes + " Wishes");
      }

      if (var0.rewardWishlight > 0) {
         var1.add(var0.rewardWishlight + " Wishlight");
      }

      if (var0.rewardWishprism > 0) {
         var1.add(var0.rewardWishprism + " Wishprism");
      }

      if (var0.extraReward != null) {
         var1.add(var0.extraReward.quantity + "x " + var0.extraReward.name);
      }

      return var1.isEmpty() ? "No reward configured" : String.join(" + ", var1);
   }

   public record Template(String category, String title, String hint, String type, String key, String value, int target) {
   }
}
