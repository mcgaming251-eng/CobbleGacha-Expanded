package com.cobbleserverutils.quest;

import com.cobbleserverutils.economy.ShopModel67;
import com.google.gson.Gson;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;

public final class QuestStarterPack17 {
   public static List<QuestDefinition67> quests() {
      ArrayList var0 = new ArrayList();
      add(var0, "DAILY", "CAPTURE", 3, "New companions", null, 0);
      add(var0, "DAILY", "LEVEL_UP", 5, "A little stronger", null, 0);
      add(var0, "DAILY", "BATTLE_WIN", 3, "Friendly competition", null, 0);
      add(var0, "DAILY", "MINE_ORE", 16, "Pocket prospector", null, 0);
      add(var0, "DAILY", "CHOP_LOG", 24, "Timber trail", null, 0);
      add(var0, "DAILY", "QUARRY_STONE", 64, "Solid foundations", null, 0);
      add(var0, "DAILY", "HARVEST_CROP", 16, "Fresh harvest", null, 0);
      add(var0, "DAILY", "DEFEAT_HOSTILE", 8, "A safer camp", null, 0);
      add(var0, "WEEKLY", "CAPTURE", 20, "Growing collection", "cobblemon:poke_ball", 8);
      add(var0, "WEEKLY", "LEVEL_UP", 35, "Training week", "cobblemon:exp_candy_s", 3);
      add(var0, "WEEKLY", "BATTLE_WIN", 15, "Battle practice", "cobblemon:potion", 4);
      add(var0, "WEEKLY", "EVOLVE", 2, "A new chapter", "cobblemon:exp_candy_s", 3);
      add(var0, "WEEKLY", "MINE_ORE", 96, "Veins of opportunity", "minecraft:iron_ingot", 8);
      add(var0, "WEEKLY", "CHOP_LOG", 128, "Woodland supplies", "minecraft:bread", 8);
      add(var0, "WEEKLY", "QUARRY_STONE", 384, "Build your base", "minecraft:torch", 16);
      add(var0, "WEEKLY", "DIG_SOIL", 192, "Groundwork crew", "minecraft:bread", 8);
      add(var0, "WEEKLY", "HARVEST_CROP", 96, "Farm to table", "cobblemon:poke_ball", 8);
      add(var0, "WEEKLY", "DEFEAT_HOSTILE", 40, "Night patrol", "cobblemon:potion", 4);
      add(var0, "WEEKLY", "BREAK_BLOCK", 640, "Busy hands", "minecraft:torch", 16);
      QuestDefinition67 var1 = add(var0, "WEEKLY", "CAPTURE", 5, "Waterside survey", "cobblemon:poke_ball", 8);
      filter(var1, "TYPE", "water");
      add(var0, "MONTHLY", "CAPTURE", 80, "Field researcher", "cobblemon:great_ball", 8);
      add(var0, "MONTHLY", "LEVEL_UP", 150, "Dedicated trainer", "cobblemon:exp_candy_m", 4);
      add(var0, "MONTHLY", "BATTLE_WIN", 60, "Battle circuit", "cobblemon:super_potion", 6);
      add(var0, "MONTHLY", "EVOLVE", 8, "Paths of evolution", "cobblemon:rare_candy", 1);
      add(var0, "MONTHLY", "MINE_ORE", 384, "Deep expedition", "minecraft:diamond", 3);
      add(var0, "MONTHLY", "CHOP_LOG", 512, "Forest expedition", "cobblemon:great_ball", 8);
      add(var0, "MONTHLY", "QUARRY_STONE", 1536, "Master builder", "minecraft:iron_ingot", 16);
      add(var0, "MONTHLY", "DIG_SOIL", 768, "Landscape artist", "minecraft:gold_ingot", 8);
      add(var0, "MONTHLY", "HARVEST_CROP", 384, "Bountiful season", "cobblemon:exp_candy_m", 4);
      add(var0, "MONTHLY", "DEFEAT_HOSTILE", 160, "Guardian of the camp", "cobblemon:super_potion", 6);
      add(var0, "MONTHLY", "BREAK_BLOCK", 2560, "A month of adventure", "cobblemon:great_ball", 8);
      QuestDefinition67 var2 = add(var0, "MONTHLY", "CAPTURE", 20, "Meadow researcher", "cobblemon:rare_candy", 1);
      filter(var2, "TYPE", "grass");
      if (!com.cobbleserverutils.mode.GachaProfiles.usesPokemon()) {
         List<QuestDefinition67> supported = new ArrayList<>();
         for (Object entry : var0) {
            QuestDefinition67 quest = (QuestDefinition67) entry;
            if (!QuestCatalog12.vanillaObjective(quest.type)) continue;
            if (quest.extraReward != null && quest.extraReward.value.startsWith("cobblemon:")) {
               quest.extraReward.value = "minecraft:experience_bottle";
               quest.extraReward.name = "Bottle o' Enchanting";
            }
            supported.add(quest);
         }
         return supported;
      }
      return var0;
   }

   private static QuestDefinition67 add(List<QuestDefinition67> var0, String var1, String var2, int var3, String var4, String var5, int var6) {
      QuestDefinition67 var7 = new QuestDefinition67();
      var7.id = "cobblegacha:journey_" + var1.toLowerCase(Locale.ROOT) + "_" + var4.toLowerCase(Locale.ROOT).replace(' ', '_');
      var7.cycle = var1;
      var7.type = var2;
      var7.target = var3;
      var7.title = var4;

      var7.description = switch (var2) {
         case "CAPTURE" -> "Catch " + var3 + " Pokemon.";
         case "LEVEL_UP" -> "Gain " + var3 + " Pokemon levels in total.";
         case "BATTLE_WIN" -> "Win " + var3 + " Pokemon battles.";
         case "EVOLVE" -> "Evolve " + var3 + " Pokemon.";
         case "MINE_ORE" -> "Break " + var3 + " vanilla ore blocks.";
         case "CHOP_LOG" -> "Gather " + var3 + " unstripped logs or stems.";
         case "QUARRY_STONE" -> "Quarry " + var3 + " stone-family blocks.";
         case "DIG_SOIL" -> "Dig " + var3 + " soil, sand or gravel blocks.";
         case "HARVEST_CROP" -> "Break " + var3 + " fully grown crops.";
         case "DEFEAT_HOSTILE" -> "Defeat " + var3 + " hostile Minecraft mobs.";
         default -> "Break " + var3 + " blocks in survival.";
      };
      var7.rewardWishstone = var1.equals("DAILY") ? 20 : (var1.equals("WEEKLY") ? 40 : 80);
      if (var5 != null) {
         ShopModel67.Offer var8 = new ShopModel67.Offer();
         var8.id = "quest_reward";
         var8.value = var5;
         var8.price = 1;
         var8.quantity = var6;
         var8.name = var5.substring(var5.indexOf(58) + 1).replace('_', ' ');
         var7.extraReward = var8;
      }

      var0.add(var7);
      return var7;
   }

   private static void filter(QuestDefinition67 var0, String var1, String var2) {
      QuestDefinition67.Condition var3 = new QuestDefinition67.Condition();
      var3.key = var1;
      var3.operator = "EQUALS";
      var3.value = var2;
      var0.conditions.add(var3);
      var0.description = "Catch " + var0.target + " " + var2 + "-type Pokemon.";
   }

   public static boolean install(QuestFrameworkConfig var0) {
      if (var0.journeyPackVersion >= 1) {
         return false;
      } else {
         if (var0.quests == null) {
            var0.quests = new ArrayList<>();
         }

         Gson var1 = new Gson();

         for (QuestDefinition67 var3 : QuestDefinition67.defaults()) {
            for (QuestDefinition67 var5 : var0.quests) {
               if (var1.toJson(var5).equals(var1.toJson(var3))) {
                  var5.enabled = false;
               }
            }
         }

         HashSet var6 = new HashSet();

         for (QuestDefinition67 var9 : var0.quests) {
            var6.add(var9.id);
         }

         for (QuestDefinition67 var10 : quests()) {
            if (var6.add(var10.id)) {
               var0.quests.add(var10);
            }
         }

         var0.daily.questsPerCycle = 4;
         var0.weekly.questsPerCycle = 10;
         var0.monthly.questsPerCycle = 10;
         var0.journeyPackVersion = 1;
         return true;
      }
   }
}
