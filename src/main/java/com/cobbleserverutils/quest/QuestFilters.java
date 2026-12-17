package com.cobbleserverutils.quest;

import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

/** Which details each objective can ask for, and whether something a player did has them. */
public final class QuestFilters {
   public static final List<String> POKEMON = List.of("SPECIES", "TYPE", "LABEL", "SHINY", "MIN_LEVEL", "MAX_LEVEL", "FORM", "ASPECT");
   public static final List<String> WAYS = List.of("WALK", "RUN", "SWIM", "CLIMB", "RIDE", "BOAT", "MINECART", "GLIDE");
   public static final List<String> RARITIES = List.of("COMMON", "RARE", "EPIC", "ULTRA", "LEGENDARY");
   public static final Set<String> KEYS = Set.of("SPECIES", "TYPE", "LABEL", "SHINY", "MIN_LEVEL", "MAX_LEVEL", "FORM", "ASPECT",
      "BLOCK", "ITEM", "MOB", "WAY", "RARITY", "BANNER", "COMPANION");

   private QuestFilters() {}

   /** The properties an objective can be narrowed by; none for objectives that count every time. */
   public static List<String> keys(String objective) {
      return switch (objective == null ? "" : objective) {
         case "CAPTURE", "HATCH", "FOSSIL", "EVOLVE", "LEVEL_UP" -> POKEMON;
         case "BREAK_BLOCK", "HARVEST_CROP" -> List.of("BLOCK");
         case "CRAFT_ITEM", "PLACE_BLOCK", "EAT_FOOD" -> List.of("ITEM");
         case "DEFEAT_MOB", "DEFEAT_HOSTILE" -> List.of("MOB");
         case "TRAVEL" -> List.of("WAY");
         case "PULL" -> List.of("RARITY", "BANNER");
         case "PULL_COMPANION", "LIGHT_STAR" -> List.of("COMPANION");
         default -> List.of();
      };
   }

   /** The only comparison a property allows, or an empty text when the editor may choose. */
   public static String operator(String key) {
      return switch (key) {
         case "MIN_LEVEL", "RARITY" -> "AT_LEAST";
         case "MAX_LEVEL" -> "AT_MOST";
         case "SHINY", "WAY" -> "EQUALS";
         default -> "";
      };
   }

   /** Every property named has to match; several filters on one property mean any of them will do. */
   public static boolean matches(QuestDefinition67 quest, Map<String, String> facts) {
      if (quest.conditions == null || quest.conditions.isEmpty()) return true;
      var asked = new HashSet<String>();
      var found = new HashSet<String>();
      for (QuestDefinition67.Condition condition : quest.conditions) {
         if (condition == null || condition.key == null) return false;
         asked.add(condition.key);
         if (matches(condition, facts.get(condition.key))) found.add(condition.key);
      }
      return found.containsAll(asked);
   }

   private static boolean matches(QuestDefinition67.Condition condition, String fact) {
      String wanted = condition.value == null ? "" : condition.value.trim().toLowerCase(Locale.ROOT);
      if (fact == null || wanted.isEmpty()) return false;
      String have = fact.trim().toLowerCase(Locale.ROOT);
      if (condition.key.equals("RARITY")) {
         int least = RARITIES.indexOf(wanted.toUpperCase(Locale.ROOT));
         return least >= 0 && RARITIES.indexOf(have.toUpperCase(Locale.ROOT)) >= least;
      }
      return "CONTAINS".equals(condition.operator) ? have.contains(wanted) : have.equals(wanted) || have.equals("minecraft:" + wanted);
   }
}
