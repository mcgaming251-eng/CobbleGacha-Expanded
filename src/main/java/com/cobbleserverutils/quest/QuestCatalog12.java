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
      "DEFEAT_HOSTILE"
   );
   public static final List<String> CATEGORIES = List.of("COLLECTION", "TRAINING", "BATTLES", "ADVENTURE");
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
      new QuestCatalog12.Template("BATTLES", "Monster hunter", "Defeat hostile mobs in survival", "DEFEAT_HOSTILE", "", "", 10)
   );

   public static boolean available(QuestDefinition67 quest) {
      if (com.cobbleserverutils.mode.GachaProfiles.usesPokemon()) return true;
      if (!vanillaObjective(quest.type)) return false;
      if (quest.extraReward == null) return true;
      return "ITEM".equals(quest.extraReward.kind) && quest.extraReward.value != null && !quest.extraReward.value.startsWith("cobblemon:");
   }

   public static boolean vanillaObjective(String type) {
      return !pokemonFilters(type) && !"BATTLE_WIN".equals(type);
   }

   public static boolean pokemonFilters(String var0) {
      return Set.of("CAPTURE", "HATCH", "FOSSIL", "EVOLVE", "LEVEL_UP").contains(var0);
   }

   public static String category(String var0) {
      return switch (var0) {
         case "EVOLVE", "LEVEL_UP" -> "TRAINING";
         case "BATTLE_WIN", "DEFEAT_HOSTILE" -> "BATTLES";
         case "BREAK_BLOCK", "MINE_ORE", "CHOP_LOG", "QUARRY_STONE", "DIG_SOIL", "HARVEST_CROP" -> "ADVENTURE";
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
         default -> var0;
      };
   }

   public static void apply(QuestDefinition67 var0, int var1) {
      QuestCatalog12.Template var2 = TEMPLATES.get(var1);
      var0.type = var2.type();
      var0.title = var2.title();
      var0.description = var2.hint();
      var0.target = var2.target();
      var0.conditions.clear();
      if (!var2.key().isEmpty()) {
         QuestDefinition67.Condition var3 = new QuestDefinition67.Condition();
         var3.key = var2.key();
         var3.value = var2.value();
         var3.operator = "EQUALS";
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
