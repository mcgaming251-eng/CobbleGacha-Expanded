package com.cobbleserverutils.quest;

import com.cobbleserverutils.economy.ShopModel67;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;

/** The quests that come with the mod: one set for each gacha mode, of which only the running mode's is used. */
public final class QuestStarterPack17 {
   public static final int VERSION = 2;
   private static final String FIRST = "cobblegacha:journey_";

   private QuestStarterPack17() {}

   public static List<QuestDefinition67> quests() {
      var all = new ArrayList<QuestDefinition67>();
      cobblemon(new Board(all, "COBBLEMON", FIRST));
      item(new Board(all, "ITEM", "cobblegacha:item_"));
      waifu(new Board(all, "WAIFU", "cobblegacha:waifu_"));
      mixed(new Board(all, "MIXED", "cobblegacha:mixed_"));
      return all;
   }

   public static List<QuestDefinition67> quests(String mode) {
      return quests().stream().filter(quest -> quest.mode.equals(mode)).toList();
   }

   private static void cobblemon(Board s) {
      s.daily("CAPTURE", 3, "New companions");
      s.daily("LEVEL_UP", 5, "A little stronger");
      s.daily("BATTLE_WIN", 3, "Friendly competition");
      s.daily("MINE_ORE", 16, "Pocket prospector");
      s.daily("CHOP_LOG", 24, "Timber trail");
      s.daily("QUARRY_STONE", 64, "Solid foundations");
      s.daily("HARVEST_CROP", 16, "Fresh harvest");
      s.daily("DEFEAT_HOSTILE", 8, "A safer camp");
      s.daily("PULL", 5, "Morning wishes");
      s.weekly("CAPTURE", 20, "Growing collection", "cobblemon:poke_ball", 8);
      s.weekly("LEVEL_UP", 35, "Training week", "cobblemon:exp_candy_s", 3);
      s.weekly("BATTLE_WIN", 15, "Battle practice", "cobblemon:potion", 4);
      s.weekly("EVOLVE", 2, "A new chapter", "cobblemon:exp_candy_s", 3);
      s.weekly("MINE_ORE", 96, "Veins of opportunity", "minecraft:iron_ingot", 8);
      s.weekly("CHOP_LOG", 128, "Woodland supplies", "minecraft:bread", 8);
      s.weekly("QUARRY_STONE", 384, "Build your base", "minecraft:torch", 16);
      s.weekly("DIG_SOIL", 192, "Groundwork crew", "minecraft:bread", 8);
      s.weekly("HARVEST_CROP", 96, "Farm to table", "cobblemon:poke_ball", 8);
      s.weekly("DEFEAT_HOSTILE", 40, "Night patrol", "cobblemon:potion", 4);
      s.weekly("BREAK_BLOCK", 640, "Busy hands", "minecraft:torch", 16);
      s.typed(s.weekly("CAPTURE", 5, "Waterside survey", "cobblemon:poke_ball", 8), "water");
      s.weekly("TRAVEL", 10000, "Routes to walk", "cobblemon:great_ball", 4);
      s.weekly("PULL", 30, "Wishing week", "cobblemon:exp_candy_s", 3);
      s.monthly("CAPTURE", 80, "Field researcher", "cobblemon:great_ball", 8);
      s.monthly("LEVEL_UP", 150, "Dedicated trainer", "cobblemon:exp_candy_m", 4);
      s.monthly("BATTLE_WIN", 60, "Battle circuit", "cobblemon:super_potion", 6);
      s.monthly("EVOLVE", 8, "Paths of evolution", "cobblemon:rare_candy", 1);
      s.monthly("MINE_ORE", 384, "Deep expedition", "minecraft:diamond", 3);
      s.monthly("CHOP_LOG", 512, "Forest expedition", "cobblemon:great_ball", 8);
      s.monthly("QUARRY_STONE", 1536, "Master builder", "minecraft:iron_ingot", 16);
      s.monthly("DIG_SOIL", 768, "Landscape artist", "minecraft:gold_ingot", 8);
      s.monthly("HARVEST_CROP", 384, "Bountiful season", "cobblemon:exp_candy_m", 4);
      s.monthly("DEFEAT_HOSTILE", 160, "Guardian of the camp", "cobblemon:super_potion", 6);
      s.monthly("BREAK_BLOCK", 2560, "A month of adventure", "cobblemon:great_ball", 8);
      s.typed(s.monthly("CAPTURE", 20, "Meadow researcher", "cobblemon:rare_candy", 1), "grass");
      s.monthly("PULL", 120, "Stargazer", "cobblemon:rare_candy", 1);
   }

   /** Building, crafting and exploring. */
   private static void item(Board s) {
      s.daily("CRAFT_ITEM", 32, "Busy workbench");
      s.daily("PLACE_BLOCK", 64, "One wall at a time");
      s.daily("MINE_ORE", 16, "Morning prospecting");
      s.daily("CHOP_LOG", 24, "Fresh timber");
      s.daily("HARVEST_CROP", 16, "Garden round");
      s.daily("CATCH_FISH", 4, "Quiet waters");
      s.daily("TRAVEL", 1500, "Stretch your legs");
      s.daily("DEFEAT_HOSTILE", 8, "Clear the path");
      s.daily("PULL", 5, "Try your luck");
      s.weekly("CRAFT_ITEM", 256, "Full workshop", "minecraft:iron_ingot", 8);
      s.weekly("PLACE_BLOCK", 640, "Raise the roof", "minecraft:lantern", 8);
      s.weekly("MINE_ORE", 96, "Rich veins", "minecraft:gold_ingot", 6);
      s.weekly("QUARRY_STONE", 384, "Stone order", "minecraft:torch", 16);
      s.weekly("ENCHANT_ITEM", 5, "Runes and letters", "minecraft:lapis_lazuli", 16);
      s.weekly("TRADE_VILLAGER", 16, "Market day", "minecraft:emerald", 6);
      s.weekly("CATCH_FISH", 24, "Gone fishing", "minecraft:cooked_salmon", 12);
      s.weekly("TRAVEL", 12000, "Over the hills", "minecraft:golden_carrot", 8);
      s.weekly("DEFEAT_HOSTILE", 40, "Night shift", "minecraft:arrow", 32);
      s.weekly("BREED_ANIMAL", 10, "Full stables", "minecraft:hay_block", 8);
      s.weekly("PULL", 30, "Week of wishes", "minecraft:experience_bottle", 8);
      s.weekly("BUY_OFFER", 2, "Good bargains", "minecraft:emerald", 4);
      s.monthly("CRAFT_ITEM", 1200, "Master crafter", "minecraft:diamond", 3);
      s.monthly("PLACE_BLOCK", 3000, "Architect", "minecraft:quartz_block", 32);
      s.monthly("MINE_ORE", 384, "Heart of the mountain", "minecraft:diamond", 4);
      s.monthly("TRAVEL", 50000, "To the horizon", "minecraft:ender_pearl", 8);
      s.monthly("DEFEAT_MOB", 250, "Seasoned fighter", "minecraft:golden_apple", 3);
      s.monthly("DEFEAT_BOSS", 1, "A worthy opponent", "minecraft:golden_apple", 4);
      s.monthly("ENCHANT_ITEM", 20, "Grand enchanter", "minecraft:experience_bottle", 24);
      s.monthly("TRADE_VILLAGER", 64, "Trade routes", "minecraft:emerald", 24);
      s.monthly("CATCH_FISH", 96, "Old angler", "minecraft:nautilus_shell", 2);
      s.monthly("PULL", 120, "Treasure hunter", "minecraft:netherite_scrap", 1);
      s.monthly("CLAIM_QUEST", 40, "Never idle", "minecraft:diamond", 4);
   }

   /** Wishes, stars and a home to share. */
   private static void waifu(Board s) {
      s.daily("PULL", 5, "Make a wish");
      s.daily("DAILY_REWARD", 1, "Good morning");
      s.daily("EAT_FOOD", 5, "Lunch together");
      s.daily("PLACE_BLOCK", 48, "A room of their own");
      s.daily("TRAVEL", 1200, "Walk together");
      s.daily("DEFEAT_HOSTILE", 8, "Keep them safe");
      s.daily("HARVEST_CROP", 16, "Kitchen garden");
      s.daily("CATCH_FISH", 3, "By the lake");
      s.daily("PLAY_TIME", 45, "Time together");
      s.weekly("PULL", 30, "Wishing on stars", "minecraft:amethyst_shard", 8);
      s.weekly("PULL_COMPANION", 3, "New faces", "minecraft:cake", 1);
      s.weekly("LIGHT_STAR", 1, "A brighter star", "minecraft:glowstone_dust", 16);
      s.weekly("EAT_FOOD", 35, "Shared meals", "minecraft:golden_carrot", 8);
      s.weekly("PLACE_BLOCK", 400, "Home sweet home", "minecraft:lantern", 8);
      s.weekly("CRAFT_ITEM", 160, "Handmade gifts", "minecraft:cookie", 16);
      s.weekly("CATCH_FISH", 16, "Picnic by the river", "minecraft:cooked_salmon", 12);
      s.weekly("TRAVEL", 10000, "Scenic route", "minecraft:golden_carrot", 8);
      s.weekly("DEFEAT_MOB", 60, "Their guardian", "minecraft:golden_apple", 1);
      s.weekly("HARVEST_CROP", 96, "Fresh ingredients", "minecraft:honey_bottle", 6);
      s.weekly("BREED_ANIMAL", 8, "Small and fluffy", "minecraft:pink_wool", 16);
      s.weekly("DAILY_REWARD", 5, "Every morning", "minecraft:experience_bottle", 8);
      s.monthly("PULL", 120, "A sky full of wishes", "minecraft:diamond", 4);
      s.monthly("PULL_COMPANION", 12, "A lively household", "minecraft:golden_apple", 4);
      s.monthly("LIGHT_STAR", 4, "Constellation", "minecraft:diamond", 3);
      s.rare(s.monthly("PULL", 2, "Fated meeting", "minecraft:amethyst_block", 8));
      s.monthly("PLAY_TIME", 900, "Many evenings", "minecraft:golden_carrot", 24);
      s.monthly("PLACE_BLOCK", 2000, "Dream house", "minecraft:pink_petals", 32);
      s.monthly("TRAVEL", 40000, "Journey for two", "minecraft:ender_pearl", 8);
      s.monthly("DEFEAT_HOSTILE", 160, "Sworn protector", "minecraft:golden_apple", 3);
      s.monthly("DEFEAT_BOSS", 1, "For their sake", "minecraft:diamond", 4);
      s.monthly("EAT_FOOD", 140, "Gourmet", "minecraft:cake", 2);
      s.monthly("CLAIM_QUEST", 40, "Promises kept", "minecraft:experience_bottle", 24);
   }

   /** A little of everything. */
   private static void mixed(Board s) {
      s.daily("CAPTURE", 3, "First catch of the day");
      s.daily("BATTLE_WIN", 2, "Warm-up battle");
      s.daily("PULL", 5, "Daily wish");
      s.daily("DAILY_REWARD", 1, "Rise and shine");
      s.daily("MINE_ORE", 16, "Quick dig");
      s.daily("CRAFT_ITEM", 24, "Useful things");
      s.daily("TRAVEL", 1500, "Out and about");
      s.daily("DEFEAT_HOSTILE", 8, "Safe roads");
      s.daily("EAT_FOOD", 5, "Trail snacks");
      s.weekly("CAPTURE", 15, "Team scouting", "cobblemon:poke_ball", 8);
      s.weekly("BATTLE_WIN", 12, "Battle rhythm", "cobblemon:potion", 4);
      s.weekly("LEVEL_UP", 30, "Steady training", "cobblemon:exp_candy_s", 3);
      s.weekly("PULL", 30, "Many wishes", "minecraft:experience_bottle", 8);
      s.weekly("PULL_COMPANION", 3, "Friends of all kinds", "minecraft:cake", 1);
      s.weekly("LIGHT_STAR", 1, "Guiding star", "minecraft:glowstone_dust", 16);
      s.weekly("CATCH_FISH", 16, "Lazy afternoon", "minecraft:cooked_salmon", 12);
      s.weekly("PLACE_BLOCK", 400, "Base upgrade", "minecraft:lantern", 8);
      s.weekly("MINE_ORE", 96, "Cave crew", "minecraft:gold_ingot", 6);
      s.weekly("DEFEAT_MOB", 60, "On the hunt", "minecraft:golden_apple", 1);
      s.weekly("TRAVEL", 10000, "Open roads", "cobblemon:great_ball", 4);
      s.weekly("CLAIM_QUEST", 12, "On a roll", "minecraft:emerald", 8);
      s.monthly("CAPTURE", 60, "World collector", "cobblemon:great_ball", 8);
      s.monthly("EVOLVE", 6, "Growing together", "cobblemon:rare_candy", 1);
      s.monthly("BATTLE_WIN", 45, "Champion's road", "cobblemon:super_potion", 6);
      s.monthly("PULL", 120, "Wish marathon", "minecraft:diamond", 4);
      s.monthly("PULL_COMPANION", 10, "Full house", "minecraft:golden_apple", 4);
      s.rare(s.monthly("PULL", 2, "Golden moment", "minecraft:amethyst_block", 8));
      s.monthly("MINE_ORE", 384, "Deep below", "minecraft:diamond", 3);
      s.monthly("DEFEAT_BOSS", 1, "Boss night", "minecraft:golden_apple", 4);
      s.monthly("TRAVEL", 40000, "Around the world", "minecraft:ender_pearl", 8);
      s.monthly("PLAY_TIME", 900, "Regular visitor", "minecraft:golden_carrot", 24);
      s.monthly("CLAIM_QUEST", 40, "Jack of all trades", "minecraft:experience_bottle", 24);
   }

   private record Board(List<QuestDefinition67> all, String mode, String prefix) {
      QuestDefinition67 daily(String type, int target, String title) { return add("DAILY", type, target, title, null, 0); }
      QuestDefinition67 weekly(String type, int target, String title, String item, int count) { return add("WEEKLY", type, target, title, item, count); }
      QuestDefinition67 monthly(String type, int target, String title, String item, int count) { return add("MONTHLY", type, target, title, item, count); }

      private QuestDefinition67 add(String cycle, String type, int target, String title, String item, int count) {
         var quest = new QuestDefinition67();
         quest.id = prefix + cycle.toLowerCase(Locale.ROOT) + "_" + title.toLowerCase(Locale.ROOT).replaceAll("[^a-z0-9]+", "_");
         quest.mode = mode;
         quest.cycle = cycle;
         quest.type = type;
         quest.target = target;
         quest.title = title;
         quest.description = QuestCatalog12.describe(type, target);
         quest.rewardWishstone = stones(cycle);
         if (item != null) {
            var reward = new ShopModel67.Offer();
            reward.id = "quest_reward";
            reward.value = item;
            reward.price = 1;
            reward.quantity = count;
            reward.name = item.substring(item.indexOf(':') + 1).replace('_', ' ');
            quest.extraReward = reward;
         }
         all.add(quest);
         return quest;
      }

      void typed(QuestDefinition67 quest, String element) {
         condition(quest, "TYPE", "EQUALS", element);
         quest.description = "Catch " + quest.target + " " + element + "-type Pokemon.";
      }
      void rare(QuestDefinition67 quest) {
         condition(quest, "RARITY", "AT_LEAST", "LEGENDARY");
         quest.description = "Wish " + quest.target + " Legendary rewards from banners.";
      }
      private static void condition(QuestDefinition67 quest, String key, String operator, String value) {
         var condition = new QuestDefinition67.Condition();
         condition.key = key;
         condition.operator = operator;
         condition.value = value;
         quest.conditions.add(condition);
      }
   }

   private static int stones(String cycle) { return cycle.equals("DAILY") ? 20 : cycle.equals("WEEKLY") ? 40 : 80; }

   /** What this server's quests of one length usually pay, so that new ones fit a budget chosen earlier. */
   private static int usual(List<QuestDefinition67> quests, String cycle) {
      var amounts = new HashMap<Integer, Integer>();
      for (var quest : quests) if (quest.enabled && cycle.equals(quest.cycle) && quest.rewardWishstone > 0) amounts.merge(quest.rewardWishstone, 1, Integer::sum);
      return amounts.entrySet().stream().max(java.util.Map.Entry.comparingByValue()).map(java.util.Map.Entry::getKey).orElse(stones(cycle));
   }

   private static boolean untouched(QuestDefinition67 quest, QuestDefinition67 preset) {
      return preset.type.equals(quest.type) && preset.cycle.equals(quest.cycle) && preset.title.equals(quest.title) && preset.target == quest.target;
   }

   /** Adds what came with the mod since this file was written. Returns whether anything changed. */
   public static boolean install(QuestFrameworkConfig config) {
      int had = config.journeyPackVersion;
      if (had >= VERSION) return false;
      if (config.quests == null) config.quests = new ArrayList<>();
      if (had < 1) {
         config.daily.questsPerCycle = 4;
         config.weekly.questsPerCycle = 10;
         config.monthly.questsPerCycle = 10;
      }
      merge(config.quests, had);
      config.journeyPackVersion = VERSION;
      return true;
   }

   static void merge(List<QuestDefinition67> quests, int had) {
      if (had < 1) {
         var json = new com.google.gson.Gson();
         for (var old : QuestDefinition67.defaults()) for (var quest : quests) if (json.toJson(quest).equals(json.toJson(old))) quest.enabled = false;
      }
      var known = new HashMap<String, QuestDefinition67>();
      for (var quest : quests) known.put(quest.id, quest);
      // An administrator who replaced every quest keeps their own board; the presets wait, paused.
      boolean own = had >= 1 && quests.stream().noneMatch(quest -> quest.id.startsWith(FIRST));
      int daily = usual(quests, "DAILY"), weekly = usual(quests, "WEEKLY"), monthly = usual(quests, "MONTHLY");
      for (var preset : quests()) {
         var quest = known.get(preset.id);
         if (quest != null) {
            // Quests changed here stay in every mode, as they were.
            if (untouched(quest, preset)) quest.mode = preset.mode;
         } else if (quests.size() < QuestCatalog12.MOST && !(had >= 1 && EARLIER.contains(preset.id))) {
            if (had >= 1) preset.rewardWishstone = preset.cycle.equals("DAILY") ? daily : preset.cycle.equals("WEEKLY") ? weekly : monthly;
            preset.enabled = !own;
            quests.add(preset);
         }
      }
   }

   /** Quests of the first pack; one that is missing from an older file was deleted on purpose. */
   private static final java.util.Set<String> EARLIER = earlier();
   private static java.util.Set<String> earlier() {
      var ids = new java.util.HashSet<String>();
      for (var quest : quests("COBBLEMON")) ids.add(quest.id);
      for (String later : List.of("daily_morning_wishes", "weekly_routes_to_walk", "weekly_wishing_week", "monthly_stargazer")) ids.remove(FIRST + later);
      return ids;
   }
}
