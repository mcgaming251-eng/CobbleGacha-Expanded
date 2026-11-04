package com.cobbleserverutils.quest;

import java.util.Collection;
import java.util.Locale;
import java.util.Set;
import com.cobbleserverutils.platform.loader.PlatformLoader;
import com.cobbleserverutils.platform.loader.ModContainer;

public final class QuestAvailability {
   public static final String FTB_QUESTS_ID = "ftbquests";
   private static final Set<String> CQR_IDS = Set.of(
      "cobblemon_quests", "cobblemon_quests_reloaded", "cobblemon_quests-reloaded", "cobblemonquestreloaded", "cobblemon_quest_reloaded"
   );
   public static final String FTB_QUESTS_URL = "https://www.curseforge.com/minecraft/mc-mods/ftb-quests-fabric";
   public static final String CQR_URL = "https://modrinth.com/mod/cobblemon-quest-reloaded";
   private static volatile QuestAvailability.Snapshot snapshot = new QuestAvailability.Snapshot(false, false, null);
   private static volatile boolean initialized;

   private QuestAvailability() {
   }

   public static QuestAvailability.Snapshot refresh() {
      PlatformLoader var0 = PlatformLoader.getInstance();
      boolean var1 = var0.isModLoaded("ftbquests");
      String var2 = detectCobblemonQuestReloaded(var0.getAllMods());
      snapshot = new QuestAvailability.Snapshot(var1, var2 != null, var2);
      initialized = true;
      return snapshot;
   }

   public static QuestAvailability.Snapshot get() {
      return initialized ? snapshot : refresh();
   }

   private static String detectCobblemonQuestReloaded(Collection<ModContainer> var0) {
      for (ModContainer var2 : var0) {
         String var3 = var2.getMetadata().getId();
         if (CQR_IDS.contains(var3)) {
            return var3;
         }
      }

      for (ModContainer var6 : var0) {
         String var7 = normalize(var6.getMetadata().getId());
         String var4 = normalize(var6.getMetadata().getName());
         if (var4.contains("cobblemonquestsreloaded")
            || var4.equals("cobblemonquestreloaded")
            || var7.contains("cobblemon") && var7.contains("quest") && var7.contains("reload")) {
            return var6.getMetadata().getId();
         }
      }

      return null;
   }

   private static String normalize(String var0) {
      return var0 == null ? "" : var0.toLowerCase(Locale.ROOT).replaceAll("[^a-z0-9]", "");
   }

   public record Snapshot(boolean ftbQuests, boolean cobblemonQuestsReloaded, String cobblemonQuestsModId) {
      public boolean ready() {
         return this.ftbQuests && this.cobblemonQuestsReloaded;
      }

      public String shortStatus() {
         if (this.ready()) {
            return "READY";
         } else {
            return !this.ftbQuests && !this.cobblemonQuestsReloaded ? "2 MODS MISSING" : "1 MOD MISSING";
         }
      }
   }
}
