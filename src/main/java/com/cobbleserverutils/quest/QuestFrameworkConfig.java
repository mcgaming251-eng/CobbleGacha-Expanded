package com.cobbleserverutils.quest;

import com.cobbleserverutils.ConfigFiles56;
import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Objects;
import com.cobbleserverutils.platform.loader.PlatformLoader;

public final class QuestFrameworkConfig {
   private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
   private static final Path PATH = ConfigFiles56.relocate(ConfigFiles56.prepare(PlatformLoader.getInstance().getConfigDir()).resolve("cobblegacha-quests.json"));
   private static volatile QuestFrameworkConfig current;
   public boolean enabled = true;
   public int journeyPackVersion;
   public int monthlyWishBudget = 30;
   public long progressEpoch;
   public long claimEpoch;
   public boolean requireFtbQuests = true;
   public boolean requireCobblemonQuestsReloaded = true;
   public QuestFrameworkConfig.Cycle daily = QuestFrameworkConfig.Cycle.dailyDefaults();
   public QuestFrameworkConfig.Cycle weekly = QuestFrameworkConfig.Cycle.weeklyDefaults();
   public QuestFrameworkConfig.Cycle monthly = QuestFrameworkConfig.Cycle.weeklyDefaults();
   public QuestFrameworkConfig.Cycle event = QuestFrameworkConfig.Cycle.weeklyDefaults();
   public List<QuestDefinition67> quests = QuestDefinition67.defaults();

   public static QuestFrameworkConfig get() {
      QuestFrameworkConfig var0 = current;
      return var0 != null ? var0 : loadOrCreate();
   }

   public static synchronized QuestFrameworkConfig loadOrCreate() {
      if (com.cobbleserverutils.economy.SettingsSync.shared("quests")) return current;
      try {
         if (Files.exists(PATH)) {
            QuestFrameworkConfig var0 = (QuestFrameworkConfig)GSON.fromJson(Files.readString(PATH, StandardCharsets.UTF_8), QuestFrameworkConfig.class);
            if (var0 == null) {
               throw new IllegalArgumentException("Empty quest config");
            }

            current = sanitize(var0);
            QuestFrameworkConfig var1 = (QuestFrameworkConfig)GSON.fromJson(GSON.toJson(current), QuestFrameworkConfig.class);
            if (QuestStarterPack17.install(var1)) {
               try {
                  Path var2 = ConfigFiles56.relocate(PATH.resolveSibling(current.journeyPackVersion < 1 ? "cobblegacha-quests.pre-wishstone.json" : "cobblegacha-quests.before-mode-presets.json"));
                  if (!Files.exists(var2)) {
                     Files.copy(PATH, var2);
                  }

                  if (!Files.isRegularFile(var2)) {
                     throw new IOException("Quest backup path is not a file");
                  }

                  save(var1);
               } catch (IOException var3) {
                  System.err.println("[CobbleGacha] Quest pack migration could not be saved; original quests retained: " + var3);
               }
            }
         } else {
            current = new QuestFrameworkConfig();
            QuestStarterPack17.install(current);
            save(current);
         }
      } catch (Exception var4) {
         System.err.println("[CobbleGacha] Could not load quest config; using safe defaults: " + var4);
         current = new QuestFrameworkConfig();
      }

      return current;
   }

   public static synchronized void save(QuestFrameworkConfig var0) throws IOException {
      QuestFrameworkConfig var1 = sanitize(var0 == null ? new QuestFrameworkConfig() : var0);
      if (com.cobbleserverutils.economy.SettingsSync.shared("quests")) {
         com.cobbleserverutils.economy.SettingsSync.save("quests", GSON.toJson(var1));
         return;
      }
      Files.createDirectories(PATH.getParent());
      Path var2 = ConfigFiles56.relocate(PATH.resolveSibling(PATH.getFileName() + ".tmp"));
      Files.writeString(var2, GSON.toJson(var1) + "\n", StandardCharsets.UTF_8);

      try {
         Files.move(var2, PATH, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
      } catch (AtomicMoveNotSupportedException var4) {
         Files.move(var2, PATH, StandardCopyOption.REPLACE_EXISTING);
      }

      current = var1;
   }

   public static String settingsJson() {
      return GSON.toJson(get());
   }

   public static synchronized void applyShared(String json) {
      QuestFrameworkConfig value = GSON.fromJson(json, QuestFrameworkConfig.class);
      if (value == null) throw new IllegalArgumentException("Empty shared quest config");
      current = sanitize(value);
   }

   public static Path path() {
      return PATH;
   }

   private static QuestFrameworkConfig sanitize(QuestFrameworkConfig var0) {
      if (var0.daily == null) {
         var0.daily = QuestFrameworkConfig.Cycle.dailyDefaults();
      }

      if (var0.weekly == null) {
         var0.weekly = QuestFrameworkConfig.Cycle.weeklyDefaults();
      }

      if (var0.monthly == null) {
         var0.monthly = QuestFrameworkConfig.Cycle.weeklyDefaults();
      }

      if (var0.event == null) {
         var0.event = QuestFrameworkConfig.Cycle.weeklyDefaults();
      }

      var0.monthly.sanitize(false);
      var0.event.sanitize(false);
      var0.daily.sanitize(false);
      var0.weekly.sanitize(true);
      if (var0.quests == null) {
         var0.quests = QuestDefinition67.defaults();
      }

      LinkedHashSet var1 = new LinkedHashSet();
      int var2 = 1;

      for (QuestDefinition67 var4 : var0.quests) {
         if (var4 != null) {
            var4.sanitize(var2++);
            String var5 = var4.id;
            int var6 = 2;

            while (!var1.add(var4.id)) {
               var4.id = var5 + "_" + var6++;
            }
         }
      }

      var0.quests.removeIf(Objects::isNull);
      return var0;
   }

   public static final class Cycle {
      public long startsAtEpochMs;
      public long endsAtEpochMs;
      public boolean enabled = true;
      public int questsPerCycle = 3;
      public int resetHourUtc = 0;
      public int resetDay = 1;
      public List<String> pool = new ArrayList<>();
      public List<QuestFrameworkConfig.PoolEntry> weightedPool = new ArrayList<>();
      public String seedSalt = "cobblegacha";
      public String completionBonusQuest = "";

      static QuestFrameworkConfig.Cycle dailyDefaults() {
         QuestFrameworkConfig.Cycle var0 = new QuestFrameworkConfig.Cycle();
         var0.questsPerCycle = 3;
         return var0;
      }

      static QuestFrameworkConfig.Cycle weeklyDefaults() {
         QuestFrameworkConfig.Cycle var0 = new QuestFrameworkConfig.Cycle();
         var0.questsPerCycle = 5;
         var0.resetDay = 1;
         return var0;
      }

      void sanitize(boolean var1) {
         this.questsPerCycle = Math.max(1, Math.min(64, this.questsPerCycle));
         this.resetHourUtc = Math.max(0, Math.min(23, this.resetHourUtc));
         this.resetDay = var1 ? Math.max(1, Math.min(7, this.resetDay)) : 1;
         if (this.pool == null) {
            this.pool = new ArrayList<>();
         }

         this.pool.removeIf(var0 -> var0 == null || var0.isBlank());
         if (this.weightedPool == null) {
            this.weightedPool = new ArrayList<>();
         }

         this.weightedPool.removeIf(var0 -> var0 == null || var0.id == null || var0.id.isBlank());

         for (QuestFrameworkConfig.PoolEntry var3 : this.weightedPool) {
            var3.sanitize();
         }

         if (this.seedSalt == null || this.seedSalt.isBlank()) {
            this.seedSalt = "cobblegacha";
         }

         if (this.completionBonusQuest == null) {
            this.completionBonusQuest = "";
         }
      }
   }

   public static final class PoolEntry {
      public String id = "";
      public int weight = 100;
      public boolean enabled = true;

      void sanitize() {
         if (this.id == null) {
            this.id = "";
         }

         this.id = this.id.trim();
         this.weight = Math.max(1, Math.min(1000000, this.weight));
      }
   }
}
