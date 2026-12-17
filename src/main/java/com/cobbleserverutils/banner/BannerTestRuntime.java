package com.cobbleserverutils.banner;

import com.cobbleserverutils.ConfigFiles56;
import com.cobbleserverutils.economy.LuckStats53;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.lang.reflect.Method;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.OffsetDateTime;
import java.time.ZoneId;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashSet;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.Properties;
import java.util.Set;
import java.util.UUID;
import java.util.Map.Entry;
import java.util.concurrent.ThreadLocalRandom;
import net.minecraft.server.level.ServerPlayer;

public final class BannerTestRuntime {
   public static final int ENCODE_BASE = 1000;
   public static final long DEFAULT_LIMITED_DURATION_MS = 86400000L;
   public static final int MAX_ACTIVE_LIMITED = 3;
   private static final long STATE_PACK_BASE = 1000000000L;
   private static final Path CONFIG_FILE = ConfigFiles56.relocate(
      ConfigPathHooks.relocate(ConfigFiles56.relocate(Path.of("config", "cobbleserverutils-banners.properties")))
   );
   private static final Path GUARANTEE_FILE = ConfigFiles56.relocate(
      ConfigPathHooks.relocate(ConfigFiles56.relocate(Path.of("config", "cobbleserverutils-50-50-state.properties")))
   );
   private static final ThreadLocal<Integer> SERVER_BANNER = ThreadLocal.withInitial(() -> 0);
   private static final ThreadLocal<String> SERVER_TIER = ThreadLocal.withInitial(() -> "");
   private static final ThreadLocal<Object> SERVER_PLAYER = new ThreadLocal<>();
   private static final Object LOCK = new Object();
   private static final Object GUARANTEE_LOCK = new Object();
   private static volatile boolean loaded = false;
   private static volatile boolean guaranteesLoaded = false;
   private static volatile List<BannerTestRuntime.BannerDef> banners = List.of();
   private static volatile LinkedHashMap<String, Long> activeEnds = new LinkedHashMap<>();
   private static volatile LinkedHashMap<String, Long> scheduleStarts = new LinkedHashMap<>();
   private static volatile LinkedHashMap<String, Long> scheduleDurations = new LinkedHashMap<>();
   private static volatile LinkedHashMap<String, Long> scheduleConsumed = new LinkedHashMap<>();
   private static volatile Properties guaranteeState = new Properties();

   private BannerTestRuntime() {
   }

   private static void ensureLoaded() {
      if (!loaded) {
         synchronized (LOCK) {
            if (!loaded) {
               try {
                  Files.createDirectories(CONFIG_FILE.getParent());
                  if (!Files.exists(CONFIG_FILE)) {
                     writeStarterConfig();
                  }

                  Properties var1 = new Properties();

                  try (InputStream var2 = Files.newInputStream(CONFIG_FILE)) {
                     var1.load(var2);
                  }

                  loadFromProperties(var1);
               } catch (Throwable var8) {
                  System.err.println("[CobbleBanner] Failed to load dynamic banners: " + var8);
                  banners = List.of(defaultStandard());
                  activeEnds = new LinkedHashMap<>();
                  scheduleStarts = new LinkedHashMap<>();
                  scheduleDurations = new LinkedHashMap<>();
                  scheduleConsumed = new LinkedHashMap<>();
               }

               loaded = true;
            }
         }
      }
   }

   private static void loadFromProperties(Properties var0) {
      String var1 = var0.getProperty("banner.order", "standard,arcane_clash");
      ArrayList var2 = new ArrayList();
      int var3 = 0;

      for (String var7 : var1.split(",")) {
         String var8 = cleanId(var7);
         if (!var8.isBlank()) {
            String var9 = "banner." + var8 + ".";
            boolean var10 = bool(var0.getProperty(var9 + "permanent"), var8.equals("standard"));
            String var11 = safe(var0.getProperty(var9 + "name", pretty(var8)), 48);
            String var12 = safe(
               var0.getProperty(
                  var9 + "texture",
                  var8.equals("standard") ? "cobbleserverutils:textures/gui/banner_standard.png" : "cobbleserverutils:textures/gui/banners/" + var8 + ".png"
               ),
               160
            );
            // Collections made by the mod have art of their own now, also when they were saved with the shared one.
            if (var12.endsWith("gui/banner_standard.png") && (var8.equals("companion_collection") || var8.equals("supply_collection"))) var12 = "cobbleserverutils:textures/gui/banners/" + var8 + ".png";
            long var13 = parseDuration(var0.getProperty(var9 + "defaultDuration", var10 ? "0" : "1d"), var10 ? 0L : 86400000L);
            Set var15 = parseAllow(var0.getProperty(var9 + "pokemon", ""));
            int var16 = parseColor(var0.getProperty(var9 + "accent", var10 ? "#FFC928" : "#D28BFF"), var10 ? -14040 : -2978817);
            Set var17 = parseAllow(var0.getProperty(var9 + "rateUpPokemon", ""));
            double var18 = doubleVal(var0.getProperty(var9 + "rateUpMultiplier"), 1.5);
            boolean var20 = bool(var0.getProperty(var9 + "fiftyFifty"), !var10 && !var17.isEmpty());
            String var21 = var0.getProperty(var9 + "fiftyFiftyTier", "legendary");
            String var22 = cleanId(var0.getProperty(var9 + "guaranteeGroup", var10 ? var8 : "limited"));
            var2.add(new BannerTestRuntime.BannerDef(var3++, var8, var11, var12, var10, var13, var15, var16, var17, var18, var20, var21, var22));
         }
      }

      banners = Collections.unmodifiableList(var2);
      long var23 = System.currentTimeMillis();
      LinkedHashMap var24 = new LinkedHashMap();
      LinkedHashMap var25 = new LinkedHashMap();
      LinkedHashMap var26 = new LinkedHashMap();
      LinkedHashMap var27 = new LinkedHashMap();

      for (BannerTestRuntime.BannerDef var30 : banners) {
         if (!var30.permanent) {
            long var32 = longVal(var0.getProperty("active." + var30.id + ".endEpochMs"), 0L);
            if (var32 > var23 && var24.size() < 3) {
               var24.put(var30.id, var32);
            }

            long var14 = longVal(var0.getProperty("schedule." + var30.id + ".startEpochMs"), 0L);
            if (var14 <= 0L) {
               var14 = parseStartAt(var0.getProperty("banner." + var30.id + ".startAt"), 0L);
            }

            long var34 = longVal(var0.getProperty("schedule." + var30.id + ".durationMs"), 0L);
            if (var34 <= 0L) {
               var34 = parseDuration(var0.getProperty("banner." + var30.id + ".scheduledDuration"), var30.defaultDurationMs);
            }

            long var35 = longVal(var0.getProperty("schedule." + var30.id + ".consumedStartEpochMs"), 0L);
            if (var14 > 0L) {
               var25.put(var30.id, var14);
               var26.put(var30.id, Math.max(60000L, var34));
               var27.put(var30.id, var35);
            }
         }
      }

      if (var24.isEmpty()) {
         String var29 = cleanId(var0.getProperty("activeLimited", ""));
         long var31 = longVal(var0.getProperty("activeEndEpochMs"), 0L);
         BannerTestRuntime.BannerDef var33 = byIdFrom(var2, var29);
         if (var33 != null && !var33.permanent) {
            if (var31 <= var23) {
               var31 = var23 + Math.max(60000L, var33.defaultDurationMs);
            }

            var24.put(var33.id, var31);
         }
      }

      activeEnds = var24;
      scheduleStarts = var25;
      scheduleDurations = var26;
      scheduleConsumed = var27;
      maintenance();
      saveStateOnly();
      System.out
         .println("[CobbleBanner] Loaded banners=" + banners.size() + " active=" + activeEnds.keySet() + " scheduled=" + scheduleStarts.keySet() + " max=3");
   }

   private static BannerTestRuntime.BannerDef byIdFrom(List<BannerTestRuntime.BannerDef> var0, String var1) {
      for (BannerTestRuntime.BannerDef var3 : var0) {
         if (var3.id.equals(var1)) {
            return var3;
         }
      }

      return null;
   }

   private static BannerTestRuntime.BannerDef defaultStandard() {
      return new BannerTestRuntime.BannerDef(
         0,
         "standard",
         "STANDARD BANNER",
         "cobbleserverutils:textures/gui/banner_standard.png",
         true,
         0L,
         Set.of(),
         -14040,
         Set.of(),
         1.0,
         false,
         "legendary",
         "standard"
      );
   }

   private static void saveStateOnly() {
      try {
         if (!Files.exists(CONFIG_FILE)) {
            return;
         }

         List var0 = Files.readAllLines(CONFIG_FILE, StandardCharsets.UTF_8);
         ArrayList var1 = new ArrayList();
         HashSet var2 = new HashSet();
         HashSet var3 = new HashSet();
         HashSet var4 = new HashSet();
         HashSet var5 = new HashSet();

         for (String var7 : (Iterable<String>)(Iterable<?>)(Iterable<String>)(Iterable<?>)var0) {
            boolean var8 = false;
            Iterator var9 = banners.iterator();

            while (true) {
               if (var9.hasNext()) {
                  BannerTestRuntime.BannerDef var10 = (BannerTestRuntime.BannerDef)var9.next();
                  if (var10.permanent) {
                     continue;
                  }

                  String var11 = "active." + var10.id + ".endEpochMs=";
                  if (var7.startsWith((String)var11)) {
                     var1.add(var11 + activeEnds.getOrDefault(var10.id, 0L));
                     var2.add(var10.id);
                     var8 = true;
                  } else {
                     String var12 = "schedule." + var10.id + ".startEpochMs=";
                     if (var7.startsWith((String)var12)) {
                        var1.add(var12 + scheduleStarts.getOrDefault(var10.id, 0L));
                        var3.add(var10.id);
                        var8 = true;
                     } else {
                        String var13 = "schedule." + var10.id + ".durationMs=";
                        if (var7.startsWith((String)var13)) {
                           var1.add(var13 + scheduleDurations.getOrDefault(var10.id, 0L));
                           var4.add(var10.id);
                           var8 = true;
                        } else {
                           String var14 = "schedule." + var10.id + ".consumedStartEpochMs=";
                           if (!var7.startsWith((String)var14)) {
                              continue;
                           }

                           var1.add(var14 + scheduleConsumed.getOrDefault(var10.id, 0L));
                           var5.add(var10.id);
                           var8 = true;
                        }
                     }
                  }
               }

               if (!var8) {
                  if (var7.startsWith("activeLimited=")) {
                     var1.add("activeLimited=");
                  } else if (var7.startsWith("activeEndEpochMs=")) {
                     var1.add("activeEndEpochMs=0");
                  } else {
                     var1.add(var7);
                  }
               }
               break;
            }
         }

         for (BannerTestRuntime.BannerDef var17 : banners) {
            if (!var17.permanent) {
               if (!var2.contains(var17.id)) {
                  var1.add("active." + var17.id + ".endEpochMs=" + activeEnds.getOrDefault(var17.id, 0L));
               }

               if (!var3.contains(var17.id)) {
                  var1.add("schedule." + var17.id + ".startEpochMs=" + scheduleStarts.getOrDefault(var17.id, 0L));
               }

               if (!var4.contains(var17.id)) {
                  var1.add("schedule." + var17.id + ".durationMs=" + scheduleDurations.getOrDefault(var17.id, 0L));
               }

               if (!var5.contains(var17.id)) {
                  var1.add("schedule." + var17.id + ".consumedStartEpochMs=" + scheduleConsumed.getOrDefault(var17.id, 0L));
               }
            }
         }

         if (var1.stream().noneMatch(var0x -> ((String)var0x).startsWith("activeLimited="))) {
            var1.add("activeLimited=");
         }

         if (var1.stream().noneMatch(var0x -> ((String)var0x).startsWith("activeEndEpochMs="))) {
            var1.add("activeEndEpochMs=0");
         }

         Files.write(CONFIG_FILE, var1, StandardCharsets.UTF_8);
      } catch (Throwable var15) {
         System.err.println("[CobbleBanner] Failed to save banner state: " + var15);
      }
   }

   private static void maintenance() {
      long var0 = System.currentTimeMillis();
      boolean var2 = false;
      synchronized (LOCK) {
         Iterator var4 = activeEnds.entrySet().iterator();

         while (var4.hasNext()) {
            Entry var5 = (Entry)var4.next();
            BannerTestRuntime.BannerDef var6 = byId0((String)var5.getKey());
            if (var6 == null || var6.permanent || (Long)var5.getValue() <= var0) {
               var4.remove();
               var2 = true;
            }
         }

         for (BannerTestRuntime.BannerDef var17 : banners) {
            if (!var17.permanent) {
               Long var7 = scheduleStarts.get(var17.id);
               if (var7 != null && var7 > 0L) {
                  long var8 = scheduleConsumed.getOrDefault(var17.id, 0L);
                  if (var8 != var7) {
                     long var10 = Math.max(60000L, scheduleDurations.getOrDefault(var17.id, var17.defaultDurationMs));
                     long var12 = var7 + var10;
                     if (var0 >= var12) {
                        scheduleConsumed.put(var17.id, var7);
                        var2 = true;
                     } else if (var0 >= var7) {
                        if (isActiveRaw(var17)) {
                           scheduleConsumed.put(var17.id, var7);
                           var2 = true;
                        } else if (activeEnds.size() < 3) {
                           activeEnds.put(var17.id, var12);
                           reorderActiveByBannerOrder();
                           scheduleConsumed.put(var17.id, var7);
                           var2 = true;
                           System.out
                              .println("[CobbleBanner] Auto-started scheduled banner " + var17.id + " for " + formatDuration(Math.max(0L, var12 - var0)));
                        }
                     }
                  }
               }
            }
         }

         if (var2) {
            saveStateOnly();
         }
      }
   }

   public static void reload() {
      synchronized (LOCK) {
         loaded = false;
      }

      ensureLoaded();
   }

   public static List<BannerTestRuntime.BannerDef> allBanners() {
      ensureLoaded();
      return banners;
   }

   public static List<BannerTestRuntime.BannerDef> visibleBanners() {
      ensureLoaded();
      maintenance();
      ArrayList var0 = new ArrayList();

      for (BannerTestRuntime.BannerDef var2 : banners) {
         if (isActiveRaw(var2)) {
            var0.add(var2);
         }
      }

      return var0;
   }

   public static List<BannerTestRuntime.UpcomingDef> upcomingBanners() {
      ensureLoaded();
      maintenance();
      long var0 = System.currentTimeMillis();
      ArrayList var2 = new ArrayList();

      for (BannerTestRuntime.BannerDef var4 : banners) {
         if (!var4.permanent && !isActiveRaw(var4)) {
            Long var5 = scheduleStarts.get(var4.id);
            if (var5 != null && var5 > 0L && scheduleConsumed.getOrDefault(var4.id, 0L) != var5) {
               long var6 = Math.max(60000L, scheduleDurations.getOrDefault(var4.id, var4.defaultDurationMs));
               if (var0 < var5 + var6) {
                  var2.add(new BannerTestRuntime.UpcomingDef(var4, Math.max(0L, var5 - var0), var6, var5 <= var0 && activeEnds.size() >= 3));
               }
            }
         }
      }

      var2.sort(Comparator.comparingLong(var0x -> ((BannerTestRuntime.UpcomingDef)var0x).startsInMs));
      return (List)com.cobbleserverutils.machine.SchedulePolicy.upcoming(AutoRotationHooks.mergeUpcoming(var2));
   }

   private static String upcomingIds() {
      try {
         return String.join(",", upcomingBanners().stream().map(var0 -> var0.banner.id).toList());
      } catch (Throwable var1) {
         return "";
      }
   }

   public static BannerTestRuntime.BannerDef byIndex(int var0) {
      ensureLoaded();
      maintenance();

      for (BannerTestRuntime.BannerDef var2 : banners) {
         if (var2.index == var0 && isActiveRaw(var2)) {
            return var2;
         }
      }

      for (BannerTestRuntime.BannerDef var4 : banners) {
         if (isActiveRaw(var4)) {
            return var4;
         }
      }

      return null;
   }

   public static BannerTestRuntime.BannerDef byId(String var0) {
      ensureLoaded();
      return byId0(cleanId(var0));
   }

   private static BannerTestRuntime.BannerDef byId0(String var0) {
      for (BannerTestRuntime.BannerDef var2 : banners) {
         if (var2.id.equals(var0)) {
            return var2;
         }
      }

      return null;
   }

   private static boolean isActiveRaw(BannerTestRuntime.BannerDef var0) {
      return com.cobbleserverutils.machine.SchedulePolicy.active(isRunning(var0), var0);
   }

   private static boolean isRunning(BannerTestRuntime.BannerDef var0) {
      if (var0 == null) {
         return false;
      } else if (var0.permanent) {
         return PermanentBannerStateHooks.isEnabled(var0.id);
      } else if (var0.permanent) {
         return true;
      } else {
         Long var1 = activeEnds.get(var0.id);
         return var1 != null && var1 > System.currentTimeMillis();
      }
   }

   public static boolean isActive(BannerTestRuntime.BannerDef var0) {
      ensureLoaded();
      maintenance();
      return isActiveRaw(var0);
   }

   public static long remainingMs(BannerTestRuntime.BannerDef var0) {
      if (var0 == null) {
         return 0L;
      } else if (var0.permanent) {
         return isActiveRaw(var0) ? Long.MAX_VALUE : 0L;
      } else {
         Long var1 = activeEnds.get(var0.id);
         return var1 == null ? 0L : Math.max(0L, var1 - System.currentTimeMillis());
      }
   }

   public static int activeLimitedCount() {
      ensureLoaded();
      maintenance();
      return activeEnds.size();
   }

   public static List<String> activeLimitedIds() {
      ensureLoaded();
      maintenance();
      return List.copyOf(activeEnds.keySet());
   }

   public static boolean startBanner(String var0, long var1) {
      int var3 = PermanentBannerStateHooks.startIfPermanent(var0);
      if (var3 != -1) {
         return var3 != 0;
      } else {
         ensureLoaded();
         BannerTestRuntime.BannerDef var4 = byId0(cleanId(var0));
         if (var4 != null && !var4.permanent) {
            synchronized (LOCK) {
               AutoRotationHooks.beforeManualStart(var0);
               maintenance();
               if (!activeEnds.containsKey(var4.id) && activeEnds.size() >= 3) {
                  return false;
               } else {
                  long var6 = Math.max(60000L, var1 > 0L ? var1 : var4.defaultDurationMs);
                  activeEnds.put(var4.id, System.currentTimeMillis() + var6);
                  reorderActiveByBannerOrder();
                  saveStateOnly();
                  return true;
               }
            }
         } else {
            return false;
         }
      }
   }

   public static boolean startBannerDefault(String var0) {
      BannerTestRuntime.BannerDef var1 = byId(var0);
      return var1 != null && startBanner(var0, var1.defaultDurationMs);
   }

   public static boolean stopBanner(String var0) {
      int var1 = PermanentBannerStateHooks.stopIfPermanent(var0);
      if (var1 != -1) {
         return var1 != 0;
      } else {
         ensureLoaded();
         String var2 = cleanId(var0);
         synchronized (LOCK) {
            boolean var4 = activeEnds.remove(var2) != null;
            if (var4) {
               saveStateOnly();
            }

            return var4;
         }
      }
   }

   public static void stopAllLimited() {
      ensureLoaded();
      synchronized (LOCK) {
         activeEnds.clear();
         saveStateOnly();
      }
   }

   public static boolean extendBanner(String var0, long var1) {
      ensureLoaded();
      String var3 = cleanId(var0);
      BannerTestRuntime.BannerDef var4 = byId0(var3);
      if (var4 != null && !var4.permanent) {
         synchronized (LOCK) {
            AutoRotationHooks.beforeManualModify(var3);
            maintenance();
            Long var6 = activeEnds.get(var3);
            if (var6 == null) {
               return false;
            } else {
               activeEnds.put(var3, Math.max(System.currentTimeMillis(), var6) + Math.max(60000L, var1));
               saveStateOnly();
               return true;
            }
         }
      } else {
         return false;
      }
   }

   public static boolean extendSoleActive(long var0) {
      List var2 = activeLimitedIds();
      return var2.size() == 1 && extendBanner((String)var2.get(0), var0);
   }

   public static boolean activateNext() {
      return com.cobbleserverutils.machine.SchedulePolicy.activateNext();
   }

   private static void reorderActiveByBannerOrder() {
      LinkedHashMap var0 = new LinkedHashMap();

      for (BannerTestRuntime.BannerDef var2 : banners) {
         Long var3 = activeEnds.get(var2.id);
         if (var3 != null) {
            var0.put(var2.id, var3);
         }
      }

      activeEnds = var0;
   }

   public static boolean scheduleBanner(String var0, long var1, long var3) {
      ensureLoaded();
      BannerTestRuntime.BannerDef var5 = byId(var0);
      if (var5 != null && !var5.permanent) {
         synchronized (LOCK) {
            long var7 = System.currentTimeMillis() + Math.max(60000L, var1);
            scheduleStarts.put(var5.id, var7);
            scheduleDurations.put(var5.id, Math.max(60000L, var3 > 0L ? var3 : var5.defaultDurationMs));
            scheduleConsumed.put(var5.id, 0L);
            saveStateOnly();
            return true;
         }
      } else {
         return false;
      }
   }

   public static boolean unscheduleBanner(String var0) {
      ensureLoaded();
      String var1 = cleanId(var0);
      synchronized (LOCK) {
         boolean var3 = scheduleStarts.remove(var1) != null;
         scheduleDurations.remove(var1);
         scheduleConsumed.remove(var1);
         if (var3) {
            saveStateOnly();
         }

         return var3;
      }
   }

   public static String scheduleText(String var0) {
      BannerTestRuntime.BannerDef var1 = byId(var0);
      if (var1 == null) {
         return "Unknown banner.";
      } else {
         Long var2 = scheduleStarts.get(var1.id);
         if (var2 != null && var2 > 0L && scheduleConsumed.getOrDefault(var1.id, 0L) != var2) {
            long var3 = Math.max(0L, var2 - System.currentTimeMillis());
            return var1.name
               + " starts in "
               + formatDuration(var3)
               + " for "
               + formatDuration(scheduleDurations.getOrDefault(var1.id, var1.defaultDurationMs))
               + ".";
         } else {
            return var1.name + " has no upcoming schedule.";
         }
      }
   }

   public static String statusText() {
      ensureLoaded();
      maintenance();
      String var0;
      if (activeEnds.isEmpty()) {
         var0 = "Standard active; no limited banners. Slots 0/3.";
      } else {
         ArrayList var1 = new ArrayList();

         for (BannerTestRuntime.BannerDef var3 : banners) {
            if (!var3.permanent && isActiveRaw(var3)) {
               var1.add(var3.name + " (" + formatDuration(remainingMs(var3)) + ")");
            }
         }

         var0 = "Standard + " + String.join(", ", var1) + ". Slots " + activeEnds.size() + "/3.";
      }

      int var4 = upcomingBanners().size();
      return var0 + (var4 > 0 ? " Upcoming: " + var4 + "." : "");
   }

   public static String statusText(String var0) {
      BannerTestRuntime.BannerDef var1 = byId(var0);
      if (var1 == null) {
         return "Unknown banner '" + cleanId(var0) + "'.";
      } else if (var1.permanent) {
         return var1.name + " is permanent.";
      } else {
         long var2 = remainingMs(var1);
         String var4 = var2 > 0L ? var1.name + " active; " + formatDuration(var2) + " remaining." : var1.name + " inactive.";
         if (!var1.rateUpIds.isEmpty()) {
            var4 = var4 + " Rate-up: " + rateUpDisplay(var1) + "; 50/50=" + (var1.fiftyFifty ? "ON" : "OFF") + ".";
         }

         return var4;
      }
   }

   public static String configuredIds() {
      ensureLoaded();
      return String.join(
         ", ",
         banners.stream()
            .map(
               var0 -> var0.id
                  + (var0.permanent ? " [permanent]" : "")
                  + (isActiveRaw(var0) ? " [active]" : "")
                  + (
                     scheduleStarts.containsKey(var0.id) && scheduleConsumed.getOrDefault(var0.id, 0L) != scheduleStarts.getOrDefault(var0.id, 0L)
                        ? " [scheduled]"
                        : ""
                  )
            )
            .toList()
      );
   }

   public static int encodeCount(int var0, int var1) {
      return var1 <= 0 ? var0 : var0 + var1 * 1000;
   }

   public static int decodeAndSelect(int var0) {
      int var1 = Math.max(0, var0 / 1000);
      int var2 = var0 % 1000;
      if (var2 <= 0) {
         var2 = var0;
      }

      BannerTestRuntime.BannerDef var3 = byIndex(var1);
      SERVER_BANNER.set(isActive(var3) ? var3.index : 0);
      return var2;
   }

   public static void setCurrentPlayer(Object var0) {
      SERVER_PLAYER.set(var0);
   }

   public static List<?> selectPool(List<?> var0) {
      return selectPoolForTier(var0, "");
   }

   public static List<?> selectPoolForTier(List<?> var0, String var1) {
      SERVER_TIER.set(var1 == null ? "" : var1);
      int var2 = SERVER_BANNER.get();
      List var3 = BannerHighTiers52.select(var0, var2, var1);
      if (var3 != null && !var3.isEmpty()) {
         BannerTestRuntime.BannerDef var4 = byIndex(var2);
         if (var4 != null && !var4.rateUpIds.isEmpty()) {
            ArrayList var5 = new ArrayList();
            ArrayList var6 = new ArrayList();

            for (Object var8 : var3) {
               if (isRateUp(var4, fullSpeciesId(var8))) {
                  var5.add(var8);
               } else {
                  var6.add(var8);
               }
            }

            if (var5.isEmpty()) {
               return var3;
            } else if (var4.fiftyFiftyTier.equalsIgnoreCase(var1) && var4.fiftyFifty) {
               boolean var14 = isGuaranteed(SERVER_PLAYER.get(), var4);
               ArrayList var15;
               if (!var14 && !var6.isEmpty()) {
                  var15 = ThreadLocalRandom.current().nextBoolean() ? var5 : var6;
               } else {
                  var15 = var5;
               }

               List var16 = List.of(var15.get(ThreadLocalRandom.current().nextInt(var15.size())));
               setGuaranteed(SERVER_PLAYER.get(), var4, Boolean.logicalXor(Objects.equals(var15, var5), true));
               return var16;
            } else {
               double var13 = Math.max(1.0, var4.rateUpMultiplier);
               double var9 = var6.size() + var5.size() * var13;
               double var11 = ThreadLocalRandom.current().nextDouble(var9);
               if (var11 < var5.size() * var13) {
                  return List.of(var5.get(ThreadLocalRandom.current().nextInt(var5.size())));
               } else {
                  return var6.isEmpty()
                     ? List.of(var5.get(ThreadLocalRandom.current().nextInt(var5.size())))
                     : List.of(var6.get(ThreadLocalRandom.current().nextInt(var6.size())));
               }
            }
         } else {
            return var3;
         }
      } else {
         return var3;
      }
   }

   public static void recordPokemonAward(Object var0, Object var1) {
      if (var0 instanceof net.minecraft.server.level.ServerPlayer player) com.cobbleserverutils.mode.CardCollection.pokemon(player, fullSpeciesId(var1), true);
   }

   public static List<?> filterPoolForBanner(List<?> var0, int var1) {
      if (var0 != null && !var0.isEmpty()) {
         BannerTestRuntime.BannerDef var2 = byIndex(var1);
         if (var2 != null && !var2.allowIds.isEmpty()) {
            ArrayList var3 = new ArrayList();

            for (Object var5 : var0) {
               String var6 = fullSpeciesId(var5);
               if (var6 != null && (var2.allowIds.contains(var6) || var2.allowIds.contains(pathOnly(var6)))) {
                  var3.add(var5);
               }
            }

            return (List<?>)(var3.isEmpty() ? var0 : var3);
         } else {
            return var0;
         }
      } else {
         return var0;
      }
   }

   public static boolean isRateUp(BannerTestRuntime.BannerDef var0, String var1) {
      if (var0 != null && var1 != null) {
         String var2 = var1.toLowerCase(Locale.ROOT);
         return var0.rateUpIds.contains(var2) || var0.rateUpIds.contains(pathOnly(var2));
      } else {
         return false;
      }
   }

   public static boolean isGuaranteedForPlayer(Object var0, BannerTestRuntime.BannerDef var1) {
      return isGuaranteed(var0, var1);
   }

   public static String rateUpDisplay(BannerTestRuntime.BannerDef var0) {
      ArrayList var1 = new ArrayList();

      for (String var3 : var0.rateUpIds) {
         if (var3.contains(":")) {
            var1.add(pretty(pathOnly(var3)));
         }
      }

      return String.join(", ", var1);
   }

   private static void ensureGuarantees() {
      if (!guaranteesLoaded) {
         synchronized (GUARANTEE_LOCK) {
            if (!guaranteesLoaded) {
               try {
                  Files.createDirectories(GUARANTEE_FILE.getParent());
                  Properties var1 = new Properties();
                  if (Files.exists(GUARANTEE_FILE)) {
                     try (InputStream var2 = Files.newInputStream(GUARANTEE_FILE)) {
                        var1.load(var2);
                     }
                  }

                  guaranteeState = var1;
               } catch (Throwable var8) {
                  guaranteeState = new Properties();
               }

               guaranteesLoaded = true;
            }
         }
      }
   }

   private static boolean isGuaranteed(Object var0, BannerTestRuntime.BannerDef var1) {
      if (var0 != null && var1 != null && var1.fiftyFifty) {
         ensureGuarantees();
         String var2 = playerKey(var0);
         return var2 == null ? false : Boolean.parseBoolean(guaranteeState.getProperty("guarantee." + var2 + "." + var1.guaranteeGroup, "false"));
      } else {
         return false;
      }
   }

   private static void setGuaranteed(Object var0, BannerTestRuntime.BannerDef var1, boolean var2) {
      LuckStats53.fifty(var0, var1, var2);
      if (var0 != null && var1 != null) {
         ensureGuarantees();
         String var3 = playerKey(var0);
         if (var3 == null) {
            if (var0 instanceof ServerPlayer) {
               BannerPoolServerNet.send((ServerPlayer)var0);
            }
         } else {
            synchronized (GUARANTEE_LOCK) {
               String var5 = "guarantee." + var3 + "." + var1.guaranteeGroup;
               guaranteeState.setProperty(var5, Boolean.toString(var2));

               try (OutputStream var6 = Files.newOutputStream(GUARANTEE_FILE)) {
                  guaranteeState.store(var6, "Cobblemon Gacha 50/50 guarantee state - do not edit while server is running");
               } catch (Throwable var12) {
                  System.err.println("[CobbleBanner] Failed to save 50/50 state: " + var12);
               }
            }

            System.out.println("[CobbleBanner] 50/50 group=" + var1.guaranteeGroup + " player=" + var3 + " nextGuaranteed=" + var2);
            if (var0 instanceof ServerPlayer) {
               BannerPoolServerNet.send((ServerPlayer)var0);
            }
         }
      } else if (var0 instanceof ServerPlayer) {
         BannerPoolServerNet.send((ServerPlayer)var0);
      }
   }

   private static String playerKey(Object var0) {
      try {
         for (Method var4 : var0.getClass().getMethods()) {
            if (var4.getParameterCount() == 0 && var4.getReturnType() == UUID.class && var4.invoke(var0) instanceof UUID var5) {
               return var5.toString();
            }
         }

         for (Method var13 : var0.getClass().getMethods()) {
            if (var13.getParameterCount() == 0 && var13.getReturnType().getName().equals("com.mojang.authlib.GameProfile")) {
               Object var14 = var13.invoke(var0);
               if (var14 != null) {
                  Method var15 = var14.getClass().getMethod("getId");
                  if (var15.invoke(var14) instanceof UUID var7) {
                     return var7.toString();
                  }
               }
            }
         }
      } catch (Throwable var9) {
      }

      return null;
   }

   public static long encodeState(long var0) {
      ensureLoaded();
      maintenance();
      long var2 = 0L;

      for (BannerTestRuntime.BannerDef var5 : banners) {
         if (!var5.permanent) {
            var2 = Math.max(var2, remainingMs(var5));
         }
      }

      long var9 = Math.max(0L, Math.min(999999999L, var0));
      long var6 = (9223372036854775806L - var9) / 1000000000L;
      var2 = Math.min(var2, var6);
      return -1L - (var2 * 1000000000L + var9);
   }

   public static long decodeCooldown(long var0) {
      if (var0 >= 0L) {
         return var0;
      } else {
         long var2 = -1L - var0;
         return var2 % 1000000000L;
      }
   }

   public static long decodeLimitedRemaining(long var0) {
      if (var0 >= 0L) {
         return 0L;
      } else {
         long var2 = -1L - var0;
         return var2 / 1000000000L;
      }
   }

   public static String fullSpeciesId(Object var0) {
      if (var0 == null) {
         return null;
      } else {
         try {
            Method var1 = var0.getClass().getMethod("getResourceIdentifier");
            Object var6 = var1.invoke(var0);
            return var6 == null ? null : var6.toString().toLowerCase(Locale.ROOT);
         } catch (Throwable var4) {
            String var2 = var0.toString().toLowerCase(Locale.ROOT);
            int var3 = var2.lastIndexOf(58);
            if (var3 >= 0) {
               var2 = var2.substring(var3 + 1);
            }

            var2 = var2.replaceAll("[^a-z0-9_-]", "");
            return var2.isBlank() ? null : "cobblemon:" + var2;
         }
      }
   }

   public static String speciesId(Object var0) {
      String var1 = fullSpeciesId(var0);
      return var1 == null ? null : pathOnly(var1);
   }

   private static String pathOnly(String var0) {
      int var1 = var0.indexOf(58);
      return var1 >= 0 ? var0.substring(var1 + 1) : var0;
   }

   private static Set<String> parseAllow(String var0) {
      LinkedHashSet var1 = new LinkedHashSet();
      if (var0 == null) {
         return var1;
      } else {
         for (String var5 : var0.split(",")) {
            String var6 = var5.trim().toLowerCase(Locale.ROOT);
            if (!var6.isBlank()) {
               if (!var6.contains(":")) {
                  var6 = "cobblemon:" + var6;
               }

               var1.add(var6);
               var1.add(pathOnly(var6));
            }
         }

         return var1;
      }
   }

   private static String cleanId(String var0) {
      return var0 == null ? "" : var0.trim().toLowerCase(Locale.ROOT).replaceAll("[^a-z0-9_-]", "");
   }

   private static String safe(String var0, int var1) {
      if (var0 == null) {
         return "";
      } else {
         var0 = var0.replace('|', ' ').replace('\n', ' ').replace('\r', ' ').trim();
         return var0.length() > var1 ? var0.substring(0, var1) : var0;
      }
   }

   private static boolean bool(String var0, boolean var1) {
      return var0 == null ? var1 : Boolean.parseBoolean(var0.trim());
   }

   private static long longVal(String var0, long var1) {
      try {
         return Long.parseLong(var0.trim());
      } catch (Throwable var4) {
         return var1;
      }
   }

   private static double doubleVal(String var0, double var1) {
      try {
         return Double.parseDouble(var0.trim());
      } catch (Throwable var4) {
         return var1;
      }
   }

   public static long parseDuration(String var0, long var1) {
      if (var0 != null && !var0.isBlank()) {
         try {
            String var3 = var0.trim().toLowerCase(Locale.ROOT);
            long var4 = 1L;
            if (var3.endsWith("d")) {
               var4 = 86400000L;
               var3 = var3.substring(0, var3.length() - 1);
            } else if (var3.endsWith("h")) {
               var4 = 3600000L;
               var3 = var3.substring(0, var3.length() - 1);
            } else if (var3.endsWith("m")) {
               var4 = 60000L;
               var3 = var3.substring(0, var3.length() - 1);
            } else if (var3.endsWith("s")) {
               var4 = 1000L;
               var3 = var3.substring(0, var3.length() - 1);
            }

            return Math.max(0L, Long.parseLong(var3) * var4);
         } catch (Throwable var6) {
            return var1;
         }
      } else {
         return var1;
      }
   }

   private static long parseStartAt(String var0, long var1) {
      if (var0 != null && !var0.isBlank()) {
         String var3 = var0.trim();

         try {
            return OffsetDateTime.parse(var3).toInstant().toEpochMilli();
         } catch (DateTimeParseException var9) {
            try {
               return Instant.parse(var3).toEpochMilli();
            } catch (DateTimeParseException var8) {
               try {
                  return LocalDateTime.parse(var3).atZone(ZoneId.systemDefault()).toInstant().toEpochMilli();
               } catch (DateTimeParseException var7) {
                  return var1;
               }
            }
         }
      } else {
         return var1;
      }
   }

   private static String tierCode(String var0) {
      String var1 = var0 == null ? "legendary" : var0.trim().toLowerCase(Locale.ROOT);

      return switch (var1) {
         case "rare", "r" -> "R";
         case "epic", "e" -> "E";
         case "ultra", "u" -> "U";
         default -> "L";
      };
   }

   private static int parseColor(String var0, int var1) {
      try {
         String var2 = var0.trim();
         if (var2.startsWith("#")) {
            var2 = var2.substring(1);
         }

         long var3 = Long.parseLong(var2, 16);
         if (var2.length() <= 6) {
            var3 |= 4278190080L;
         }

         return (int)var3;
      } catch (Throwable var5) {
         return var1;
      }
   }

   private static String pretty(String var0) {
      if (PokemonVariantCatalog24.isVariant(var0)) {
         return PokemonVariantCatalog24.display(var0);
      } else {
         String[] var1 = var0.replace('_', ' ').replace('-', ' ').split(" ");
         StringBuilder var2 = new StringBuilder();

         for (String var6 : var1) {
            if (!var6.isBlank()) {
               var2.append(Character.toUpperCase(var6.charAt(0))).append(var6.substring(1)).append(' ');
            }
         }

         return var2.toString().trim();
      }
   }

   public static String formatDuration(long var0) {
      long var2 = Math.max(0L, var0 / 1000L);
      long var4 = var2 / 86400L;
      var2 %= 86400L;
      long var6 = var2 / 3600L;
      var2 %= 3600L;
      long var8 = var2 / 60L;
      long var10 = var2 % 60L;
      return var4 > 0L
         ? var4 + "d " + String.format(Locale.ROOT, "%02d:%02d:%02d", var6, var8, var10)
         : String.format(Locale.ROOT, "%02d:%02d:%02d", var6, var8, var10);
   }

   public static void setGuaranteedForPlayer(Object var0, BannerTestRuntime.BannerDef var1, boolean var2) {
      setGuaranteed(var0, var1, var2);
   }

   private static void writeStarterConfig() throws IOException {
      ConfigPathHooks.installDefaultBanners(CONFIG_FILE);
   }

   public static final class BannerDef {
      public final int index;
      public final String id;
      public final String name;
      public final String texture;
      public final boolean permanent;
      public final long defaultDurationMs;
      public final Set<String> allowIds;
      public final int accent;
      public final Set<String> rateUpIds;
      public final double rateUpMultiplier;
      public final boolean fiftyFifty;
      public final String fiftyFiftyTier;
      public final String guaranteeGroup;

      BannerDef(
         int var1,
         String var2,
         String var3,
         String var4,
         boolean var5,
         long var6,
         Set<String> var8,
         int var9,
         Set<String> var10,
         double var11,
         boolean var13,
         String var14,
         String var15
      ) {
         this.index = var1;
         this.id = var2;
         this.name = var3;
         this.texture = var4;
         this.permanent = var5;
         this.defaultDurationMs = var6;
         this.allowIds = Collections.unmodifiableSet(var8);
         this.accent = var9;
         this.rateUpIds = Collections.unmodifiableSet(var10);
         this.rateUpMultiplier = Math.max(1.0, var11);
         this.fiftyFifty = var13;
         this.fiftyFiftyTier = BannerTestRuntime.tierCode(var14);
         this.guaranteeGroup = BannerTestRuntime.cleanId(var15.isBlank() ? var2 : var15);
      }
   }

   public static final class UpcomingDef {
      public final BannerTestRuntime.BannerDef banner;
      public final long startsInMs;
      public final long durationMs;
      public final boolean waitingForSlot;

      UpcomingDef(BannerTestRuntime.BannerDef var1, long var2, long var4, boolean var6) {
         this.banner = var1;
         this.startsInMs = var2;
         this.durationMs = var4;
         this.waitingForSlot = var6;
      }
   }
}
