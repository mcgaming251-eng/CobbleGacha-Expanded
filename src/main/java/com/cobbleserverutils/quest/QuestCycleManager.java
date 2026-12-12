package com.cobbleserverutils.quest;

import java.nio.charset.StandardCharsets;
import java.time.DayOfWeek;
import java.time.Instant;
import java.time.ZoneOffset;
import java.time.ZonedDateTime;
import java.time.temporal.TemporalAdjusters;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Random;

public final class QuestCycleManager {
   private QuestCycleManager() {
   }

   public static QuestCycleManager.CycleSnapshot daily() {
      return daily(System.currentTimeMillis(), QuestFrameworkConfig.get());
   }

   public static QuestCycleManager.CycleSnapshot weekly() {
      return weekly(System.currentTimeMillis(), QuestFrameworkConfig.get());
   }

   static QuestCycleManager.CycleSnapshot daily(long var0, QuestFrameworkConfig var2) {
      QuestFrameworkConfig.Cycle var3 = var2.daily;
      ZoneOffset var4 = ZoneOffset.UTC;
      ZonedDateTime var5 = Instant.ofEpochMilli(var0).atZone(var4);
      ZonedDateTime var6 = var5.withHour(var3.resetHourUtc).withMinute(0).withSecond(0).withNano(0);
      if (var5.isBefore(var6)) {
         var6 = var6.minusDays(1L);
      }

      ZonedDateTime var7 = var6.plusDays(1L);
      String var8 = var6.toLocalDate().toString();
      List var9 = normalizedPool(var3, var2, "DAILY");
      List var10 = select(var9, var3, var2, var3.questsPerCycle, "daily|" + var8);
      return new QuestCycleManager.CycleSnapshot(
         "DAILY", var8, var6.toInstant().toEpochMilli(), var7.toInstant().toEpochMilli(), var10, var9.size(), var3.questsPerCycle, var2.enabled && var3.enabled
      );
   }

   static QuestCycleManager.CycleSnapshot weekly(long var0, QuestFrameworkConfig var2) {
      QuestFrameworkConfig.Cycle var3 = var2.weekly;
      ZoneOffset var4 = ZoneOffset.UTC;
      ZonedDateTime var5 = Instant.ofEpochMilli(var0).atZone(var4);
      DayOfWeek var6 = DayOfWeek.of(Math.max(1, Math.min(7, var3.resetDay)));
      ZonedDateTime var7 = var5.with(TemporalAdjusters.previousOrSame(var6)).withHour(var3.resetHourUtc).withMinute(0).withSecond(0).withNano(0);
      if (var5.isBefore(var7)) {
         var7 = var7.minusWeeks(1L);
      }

      ZonedDateTime var8 = var7.plusWeeks(1L);
      String var9 = var7.toLocalDate().toString();
      List var10 = normalizedPool(var3, var2, "WEEKLY");
      List var11 = select(var10, var3, var2, var3.questsPerCycle, "weekly|" + var9);
      return new QuestCycleManager.CycleSnapshot(
         "WEEKLY",
         var9,
         var7.toInstant().toEpochMilli(),
         var8.toInstant().toEpochMilli(),
         var11,
         var10.size(),
         var3.questsPerCycle,
         var2.enabled && var3.enabled
      );
   }

   public static QuestCycleManager.CycleSnapshot monthly() {
      return monthly(System.currentTimeMillis(), QuestFrameworkConfig.get());
   }

   public static QuestCycleManager.CycleSnapshot event() {
      return event(System.currentTimeMillis(), QuestFrameworkConfig.get());
   }

   static QuestCycleManager.CycleSnapshot monthly(long var0, QuestFrameworkConfig var2) {
      QuestFrameworkConfig.Cycle var3 = var2.monthly;
      ZonedDateTime var4 = Instant.ofEpochMilli(var0).atZone(ZoneOffset.UTC);
      ZonedDateTime var5 = var4.withDayOfMonth(1).withHour(var3.resetHourUtc).withMinute(0).withSecond(0).withNano(0);
      if (var4.isBefore(var5)) {
         var5 = var5.minusMonths(1L);
      }

      List var6 = normalizedPool(var3, var2, "MONTHLY");
      String var7 = var5.toLocalDate().toString();
      return new QuestCycleManager.CycleSnapshot(
         "MONTHLY",
         var7,
         var5.toInstant().toEpochMilli(),
         var5.plusMonths(1L).toInstant().toEpochMilli(),
         select(var6, var3, var2, var3.questsPerCycle, "monthly|" + var7),
         var6.size(),
         var3.questsPerCycle,
         var2.enabled && var3.enabled
      );
   }

   static QuestCycleManager.CycleSnapshot event(long var0, QuestFrameworkConfig var2) {
      QuestFrameworkConfig.Cycle var3 = var2.event;
      List var4 = normalizedPool(var3, var2, "EVENT");
      String var5 = Long.toString(var3.startsAtEpochMs);
      boolean var6 = var2.enabled && var3.enabled && var3.startsAtEpochMs > 0L && var0 >= var3.startsAtEpochMs && var0 < var3.endsAtEpochMs;
      return new QuestCycleManager.CycleSnapshot("EVENT", var5, var3.startsAtEpochMs, var3.endsAtEpochMs, List.copyOf(var4), var4.size(), var4.size(), var6);
   }

   private static List<String> normalizedPool(QuestFrameworkConfig.Cycle var0, QuestFrameworkConfig var1, String var2) {
      LinkedHashSet var3 = new LinkedHashSet();
      if (var0.pool != null) {
         for (String var5 : var0.pool) {
            if (var5 != null && !var5.isBlank()) {
               var3.add(var5.trim());
            }
         }
      }

      if (var0.weightedPool != null) {
         for (QuestFrameworkConfig.PoolEntry var8 : var0.weightedPool) {
            if (var8 != null && var8.enabled && var8.id != null && !var8.id.isBlank()) {
               var3.add(var8.id.trim());
            }
         }
      }

      if (var1.quests != null) {
         for (QuestDefinition67 var9 : var1.quests) {
            if (var9 != null && var9.enabled && var2.equalsIgnoreCase(var9.cycle) && var9.id != null && !var9.id.isBlank()) {
               var3.add(var9.id.trim());
            }
         }
      }

      // Existing configuration may still list objectives from an unavailable provider.
      if (!com.cobbleserverutils.mode.GachaProfiles.usesPokemon() && var1.quests != null) {
         for (QuestDefinition67 quest : var1.quests) {
            if (quest != null && !QuestCatalog12.available(quest)) var3.remove(quest.id);
         }
      }
      return List.copyOf(var3);
   }

   private static List<String> select(List<String> var0, QuestFrameworkConfig.Cycle var1, QuestFrameworkConfig var2, int var3, String var4) {
      if (!var0.isEmpty() && var3 > 0) {
         int var5 = Math.min(var3, var0.size());
         ArrayList var6 = new ArrayList(var0);
         ArrayList var7 = new ArrayList(var5);
         Random var8 = new Random(seed(var4 + "|" + var1.seedSalt));

         while (var7.size() < var5 && !var6.isEmpty()) {
            long var9 = 0L;

            for (String var12 : (Iterable<String>)(Iterable<?>)(Iterable<String>)(Iterable<?>)var6) {
               var9 += weight(var1, var2, var12);
            }

            if (var9 <= 0L) {
               break;
            }

            long var17 = nextLong(var8, var9);
            long var13 = 0L;
            int var15 = var6.size() - 1;
            int var16 = 0;

            while (true) {
               if (var16 < var6.size()) {
                  var13 += weight(var1, var2, (String)var6.get(var16));
                  if (var17 >= var13) {
                     var16++;
                     continue;
                  }

                  var15 = var16;
               }

               var7.add((String)var6.remove(var15));
               break;
            }
         }

         return List.copyOf(var7);
      } else {
         return List.of();
      }
   }

   private static int weight(QuestFrameworkConfig.Cycle var0, QuestFrameworkConfig var1, String var2) {
      if (var0.weightedPool != null) {
         for (QuestFrameworkConfig.PoolEntry var4 : var0.weightedPool) {
            if (var4 != null && var4.enabled && var2.equals(var4.id)) {
               return Math.max(1, Math.min(1000000, var4.weight));
            }
         }
      }

      if (var1.quests != null) {
         for (QuestDefinition67 var6 : var1.quests) {
            if (var6 != null && var2.equals(var6.id)) {
               return Math.max(1, Math.min(1000000, var6.weight));
            }
         }
      }

      return 100;
   }

   private static long nextLong(Random var0, long var1) {
      if (var1 <= 2147483647L) {
         return var0.nextInt((int)var1);
      } else {
         long var3 = var0.nextLong() & Long.MAX_VALUE;
         return var3 % var1;
      }
   }

   private static long seed(String var0) {
      byte[] var1 = var0.getBytes(StandardCharsets.UTF_8);
      long var2 = -3750763034362895579L;

      for (byte var7 : var1) {
         var2 ^= var7 & 255L;
         var2 *= 1099511628211L;
      }

      return var2;
   }

   public record CycleSnapshot(
      String kind,
      String cycleKey,
      long startedAtEpochMs,
      long resetsAtEpochMs,
      List<String> selectedQuestIds,
      int configuredPoolSize,
      int requestedCount,
      boolean enabled
   ) {
      public long remainingMs(long var1) {
         return Math.max(0L, this.resetsAtEpochMs - var1);
      }
   }
}
