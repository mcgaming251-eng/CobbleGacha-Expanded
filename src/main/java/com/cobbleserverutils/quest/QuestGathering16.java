package com.cobbleserverutils.quest;

import java.util.Set;

public final class QuestGathering16 {
   private static final Set<String> ORES = Set.of(
      "coal_ore",
      "iron_ore",
      "copper_ore",
      "gold_ore",
      "redstone_ore",
      "emerald_ore",
      "lapis_ore",
      "diamond_ore",
      "nether_gold_ore",
      "nether_quartz_ore",
      "ancient_debris"
   );
   private static final Set<String> WOODS = Set.of("oak", "spruce", "birch", "jungle", "acacia", "dark_oak", "mangrove", "cherry");
   private static final Set<String> STONE = Set.of(
      "stone", "deepslate", "granite", "diorite", "andesite", "tuff", "calcite", "netherrack", "end_stone", "basalt", "blackstone"
   );
   private static final Set<String> SOIL = Set.of(
      "dirt", "grass_block", "coarse_dirt", "rooted_dirt", "podzol", "mycelium", "mud", "sand", "red_sand", "gravel", "clay", "soul_sand", "soul_soil"
   );

   public static String group(String var0) {
      if (var0 != null && var0.startsWith("minecraft:")) {
         String var1 = var0.substring(10);
         if (!ORES.contains(var1) && (!var1.startsWith("deepslate_") || !ORES.contains(var1.substring(10)))) {
            if ((!var1.endsWith("_log") || !WOODS.contains(var1.substring(0, var1.length() - 4)))
               && !var1.equals("crimson_stem")
               && !var1.equals("warped_stem")) {
               if (STONE.contains(var1)) {
                  return "QUARRY_STONE";
               } else {
                  return SOIL.contains(var1) ? "DIG_SOIL" : "";
               }
            } else {
               return "CHOP_LOG";
            }
         } else {
            return "MINE_ORE";
         }
      } else {
         return "";
      }
   }
}
