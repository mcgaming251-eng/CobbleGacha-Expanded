package com.cobbleserverutils.mixin;

import com.cobblemon.mod.common.api.battles.model.PokemonBattle;
import com.cobblemon.mod.common.battles.ActiveBattlePokemon;
import com.cobblemon.mod.common.battles.BattleSide;
import com.cobblemon.mod.common.battles.MoveActionResponse;
import com.cobblemon.mod.common.battles.ShowdownActionResponse;
import com.cobblemon.mod.common.battles.ShowdownMoveset;
import com.cobbleserverutils.ConfigFiles56;
import com.gitlab.srcmc.rctapi.api.ai.RCTBattleAI;
import com.google.gson.Gson;
import com.google.gson.reflect.TypeToken;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.WeakHashMap;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@org.spongepowered.asm.mixin.Pseudo
@Mixin(targets="com.gitlab.srcmc.rctapi.api.ai.RCTBattleAI",remap=false)
public class RctNpcGimmickMixin {
   private static final Logger ROGA_LOG = LoggerFactory.getLogger("ROGA-Gimmick");
   private static Map<String, Map<String, List<String>>> ROGA_MAP;
   private static final Map<Object, Set<String>> ROGA_DONE = Collections.synchronizedMap(new WeakHashMap<>());

   private static Map<String, Map<String, List<String>>> roga$map() {
      if (ROGA_MAP == null) {
         Map<String, Map<String, List<String>>> m = new HashMap<>();

         try {
            Path p = ConfigFiles56.relocate(Paths.get("config", "roga_npc_gimmicks.json"));
            if (Files.exists(p)) {
               String json = Files.readString(p);
               Map<String, Map<String, List<String>>> parsed = (Map<String, Map<String, List<String>>>)new Gson()
                  .fromJson(json, (new TypeToken<Map<String, Map<String, List<String>>>>() {}).getType());
               if (parsed != null) {
                  m = parsed;
               }
            }
         } catch (Exception var4) {
            ROGA_LOG.warn("[ROGA] falha lendo config/roga_npc_gimmicks.json: {}", var4.toString());
         }

         ROGA_MAP = m;
         ROGA_LOG.info("[ROGA] gimmicks de NPC (tera/dynamax) carregados p/ {} treinadores", ROGA_MAP.size());
      }

      return ROGA_MAP;
   }

   private static String roga$pick(Map<String, List<String>> entry, String species) {
      for (String g : new String[]{"mega", "terastal", "max"}) {
         List<String> list = entry.get(g);
         if (list != null && list.contains(species)) {
            return g;
         }
      }

      return null;
   }

   @Inject(
      method = "choose(Lcom/cobblemon/mod/common/battles/ActiveBattlePokemon;Lcom/cobblemon/mod/common/api/battles/model/PokemonBattle;Lcom/cobblemon/mod/common/battles/BattleSide;Lcom/cobblemon/mod/common/battles/ShowdownMoveset;Z)Lcom/cobblemon/mod/common/battles/ShowdownActionResponse;",
      at = @At("RETURN")
   )
   private void roga$forceNpcGimmick(
      ActiveBattlePokemon activePokemon,
      PokemonBattle battle,
      BattleSide side,
      ShowdownMoveset moveset,
      boolean forceSwitch,
      CallbackInfoReturnable<ShowdownActionResponse> cir
   ) {
      try {
         ShowdownActionResponse resp = (ShowdownActionResponse)cir.getReturnValue();
         if (!(resp instanceof MoveActionResponse mar)) {
            return;
         }

         String nome = activePokemon.getActor().getName().getString();
         String species = activePokemon.getBattlePokemon().getEffectedPokemon().getSpecies().showdownId().toLowerCase();
         Map<String, List<String>> entry = roga$map().get(nome);
         String g = null;
         if (entry != null) {
            Set<String> feitas = ROGA_DONE.computeIfAbsent(battle, k -> new HashSet<>());
            String chave = nome + "|" + species;
            if (!feitas.contains(chave)) {
               g = roga$pick(entry, species);
               if (g != null) {
                  feitas.add(chave);
                  ROGA_LOG.info("[ROGA] {} -> {} em {}", new Object[]{nome, g, species});
               }
            }
         }

         String cur = mar.getGimmickID();
         if (g != null) {
            mar.setGimmickID(g);
         } else if (cur != null && !cur.isEmpty()) {
            mar.setGimmickID(null);
         }
      } catch (Throwable var15) {
         ROGA_LOG.warn("[ROGA] erro ao aplicar gimmick de NPC: {}", var15.toString());
      }
   }
}
