package com.cobbleserverutils.quest;

import com.cobblemon.mod.common.api.pokemon.PokemonSpecies;
import com.cobblemon.mod.common.pokemon.FormData;
import com.cobblemon.mod.common.pokemon.Species;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.TreeSet;
import java.util.stream.IntStream;

public final class QuestFilterOptions13 {
   public static final String CUSTOM = "CUSTOM VALUE...";

   public static List<String> keys() {
      return List.of("SPECIES", "TYPE", "LABEL", "SHINY", "MIN_LEVEL", "MAX_LEVEL", "FORM", "ASPECT");
   }

   public static List<String> values(QuestDefinition67 var0, QuestDefinition67.Condition var1) {
      if (var1.key.equals("SHINY")) {
         return List.of("true", "false");
      } else if (var1.key.equals("MIN_LEVEL") || var1.key.equals("MAX_LEVEL")) {
         return IntStream.rangeClosed(1, 100).mapToObj(Integer::toString).toList();
      } else if (var1.key.equals("TYPE")) {
         return List.of(
            "normal",
            "fire",
            "water",
            "electric",
            "grass",
            "ice",
            "fighting",
            "poison",
            "ground",
            "flying",
            "psychic",
            "bug",
            "rock",
            "ghost",
            "dragon",
            "dark",
            "steel",
            "fairy"
         );
      } else {
         TreeSet<String> var2 = new TreeSet<>(String.CASE_INSENSITIVE_ORDER);
         if (var1.key.equals("SPECIES")) {
            for (Species var4 : PokemonSpecies.getSpecies()) {
               var2.add(var4.getResourceIdentifier().toString());
            }
         }

         if (var1.key.equals("LABEL")) {
            var2.addAll(List.of("legendary", "mythical", "ultra_beast"));

            for (Species var13 : PokemonSpecies.getSpecies()) {
               var2.addAll(var13.getLabels());
            }
         }

         if (var1.key.equals("FORM") || var1.key.equals("ASPECT")) {
            Optional var11 = var0.conditions.stream().filter(var0x -> var0x.key.equals("SPECIES") && !var0x.value.isBlank()).findFirst();
            Species var14 = var11.isPresent()
               ? PokemonSpecies.getByName(
                  ((QuestDefinition67.Condition)var11.get()).value.substring(((QuestDefinition67.Condition)var11.get()).value.indexOf(58) + 1)
               )
               : null;

            for (Species var7 : var14 == null ? PokemonSpecies.getSpecies() : List.of(var14)) {
               for (FormData var9 : var7.getForms()) {
                  if (var1.key.equals("FORM")) {
                     var2.add(var9.getName());
                  } else {
                     var2.addAll(var9.getAspects());
                  }
               }
            }
         }

         var2.removeIf(String::isBlank);
         ArrayList var12 = new ArrayList();
         var12.add("CUSTOM VALUE...");
         var12.addAll(var2);
         return var12;
      }
   }

   public static String[] help(String var0) {
      return switch (var0) {
         case "SPECIES" -> new String[]{"Match the Pokemon species.", "Search names or IDs, e.g. cobblemon:eevee.", "Use EQUALS for an exact species."};
         case "TYPE" -> new String[]{"Match either elemental type of the species.", "Choose a type such as fire or water."};
         case "LABEL" -> new String[]{
            "Species tags such as legendary or mythical.", "Known labels come from loaded species data.", "Custom labels must exist in your datapack."
         };
         case "SHINY" -> new String[]{"true: only shiny Pokemon count.", "false: only non-shiny Pokemon count."};
         case "MIN_LEVEL" -> new String[]{"The Pokemon must be at least this level.", "Inclusive minimum, between 1 and 100."};
         case "MAX_LEVEL" -> new String[]{"The Pokemon must be at most this level.", "Inclusive maximum, between 1 and 100."};
         case "FORM" -> new String[]{
            "Match a form name, such as Alolan.", "Add a species filter to narrow suggestions.", "Custom forms must exist in your datapack."
         };
         case "ASPECT" -> new String[]{
            "Match an internal Pokemon aspect tag.", "Example: alolan. Available tags depend on", "the Pokemon and installed datapacks."
         };
         default -> new String[]{"EQUALS matches the entire value.", "CONTAINS matches part of the value.", "Matching ignores upper/lower case."};
      };
   }

   public static List<String> search(List<String> var0, String var1) {
      String var2 = var1.toLowerCase(Locale.ROOT);
      return var0.stream().filter(var1x -> var1x.equals("CUSTOM VALUE...") || var1x.toLowerCase(Locale.ROOT).contains(var2)).toList();
   }
}
