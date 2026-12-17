package com.cobbleserverutils.quest;

import com.cobblemon.mod.common.api.battles.model.actor.BattleActor;
import com.cobblemon.mod.common.api.events.CobblemonEvents;
import com.cobblemon.mod.common.battles.actor.PlayerBattleActor;
import com.cobblemon.mod.common.pokemon.Pokemon;
import java.util.HashSet;
import java.util.Locale;
import java.util.UUID;
import net.minecraft.server.level.ServerPlayer;

/** Translates Cobblemon events and filters into the shared quest progress API. */
final class CobblemonQuestEvents {
   private CobblemonQuestEvents() {}

   static void register() {
      CobblemonEvents.POKEMON_CAPTURED.subscribe(event -> record(event.getPlayer(), "CAPTURE", event.getPokemon(), 1));
      CobblemonEvents.HATCH_EGG_POST.subscribe(event -> record(event.getPlayer(), "HATCH", event.getPokemon(), 1));
      CobblemonEvents.FOSSIL_REVIVED.subscribe(event -> record(event.getPlayer(), "FOSSIL", event.getPokemon(), 1));
      CobblemonEvents.EVOLUTION_COMPLETE.subscribe(event -> record(event.getPokemon().getOwnerPlayer(), "EVOLVE", event.getPokemon(), 1));
      CobblemonEvents.LEVEL_UP_EVENT.subscribe(event -> record(
         event.getPokemon().getOwnerPlayer(), "LEVEL_UP", event.getPokemon(), Math.max(0, event.getNewLevel() - event.getOldLevel())
      ));
      CobblemonEvents.BATTLE_VICTORY.subscribe(event -> {
         if (event.getWasWildCapture()) return;
         var winners = new HashSet<UUID>();
         for (BattleActor actor : event.getWinners()) {
            if (actor instanceof PlayerBattleActor winner && winner.getEntity() != null && winners.add(winner.getEntity().getUUID())) {
               record(winner.getEntity(), "BATTLE_WIN", null, 1);
            }
         }
      });
   }

   private static void record(ServerPlayer player, String objective, Pokemon pokemon, int amount) {
      if (!objective.equals("LEVEL_UP")) com.cobbleserverutils.mode.CardCollection.raised(player, pokemon);
      QuestTestService67.record(player, objective, definition -> pokemon != null && matchesCapture(definition, pokemon), amount);
   }

   private static boolean matchesCapture(QuestDefinition67 var0, Pokemon var1) {
      if (var0.conditions != null && !var0.conditions.isEmpty()) {
         for (QuestDefinition67.Condition var3 : var0.conditions) {
            if (var3 == null || !matchCaptureCondition(var3, var1)) {
               return false;
            }
         }

         return true;
      } else {
         return true;
      }
   }

   private static boolean matchCaptureCondition(QuestDefinition67.Condition var0, Pokemon var1) {
      String var2 = upper(var0.key);
      String var3 = upper(var0.operator);
      String var4 = safe(var0.value).trim();

      try {
         return switch (var2) {
            case "SPECIES" -> textMatch(var1.getSpecies() == null ? "" : var1.getSpecies().getName(), var4, var3)
               || var1.getSpecies() != null && textMatch(String.valueOf(var1.getSpecies().getResourceIdentifier()), var4, var3);
            case "TYPE" -> var1.getSpecies() != null
               && (
                  textMatch(var1.getSpecies().getPrimaryType() == null ? "" : var1.getSpecies().getPrimaryType().getName(), var4, var3)
                     || textMatch(var1.getSpecies().getSecondaryType() == null ? "" : var1.getSpecies().getSecondaryType().getName(), var4, var3)
               );
            case "LABEL" -> var1.getSpecies() != null
               && var1.getSpecies().getLabels() != null
               && var1.getSpecies().getLabels().stream().anyMatch(var2x -> textMatch(var2x, var4, var3));
            case "SHINY" -> var1.getShiny() == truthy(var4);
            case "MIN_LEVEL" -> var1.getLevel() >= parseInt(var4, 1);
            case "MAX_LEVEL" -> var1.getLevel() <= parseInt(var4, 100);
            case "FORM" -> var1.getForm() != null && textMatch(var1.getForm().getName(), var4, var3);
            case "ASPECT" -> var1.getAspects() != null && var1.getAspects().stream().anyMatch(var2x -> textMatch(var2x, var4, var3));
            default -> false;
         };
      } catch (Throwable var7) {
         return false;
      }
   }

   private static boolean textMatch(String var0, String var1, String var2) {
      String var3 = safe(var0).trim().toLowerCase(Locale.ROOT);
      String var4 = safe(var1).trim().toLowerCase(Locale.ROOT);
      if (var4.isEmpty()) {
         return false;
      } else {
         return "EQUALS".equals(var2) ? var3.equals(var4) : var3.contains(var4);
      }
   }

   private static int parseInt(String var0, int var1) {
      try {
         return Integer.parseInt(safe(var0).trim());
      } catch (Exception var3) {
         return var1;
      }
   }

   private static boolean truthy(String var0) {
      String var1 = safe(var0).trim().toLowerCase(Locale.ROOT);
      return var1.equals("true") || var1.equals("yes") || var1.equals("1") || var1.equals("on");
   }

   private static String safe(String var0) {
      return var0 == null ? "" : var0;
   }

   private static String upper(String var0) {
      return safe(var0).trim().toUpperCase(Locale.ROOT);
   }

}
