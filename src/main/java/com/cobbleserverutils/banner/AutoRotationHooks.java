package com.cobbleserverutils.banner;

import com.cobbleserverutils.ConfigFiles56;
import com.cobbleserverutils.machine.SchedulePolicy;
import com.cobbleserverutils.machine.SchedulePlan;
import java.io.InputStream;
import java.io.OutputStream;
import java.lang.reflect.Constructor;
import java.lang.reflect.Field;
import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Properties;
import java.util.Set;

public final class AutoRotationHooks {
   private static final String RUNTIME = "com.cobbleserverutils.banner.BannerTestRuntime";
   private static final int MAX_SLOTS = 3;
   private static final int UPCOMING_AUTO_COUNT = 9;
   private static final long DAY_MS = 86400000L;
   private static final long TICK_INTERVAL_MS = 1000L;
   private static final Path STATE_FILE = ConfigFiles56.relocate(
      ConfigPathHooks.relocate(ConfigFiles56.relocate(Path.of("config", "cobbleserverutils-auto-rotation.properties")))
   );
   private static volatile boolean registered = false;
   private static volatile long lastTickMs = 0L;
   private static volatile Object tickListenerProxy;
   private static final Object STATE_LOCK = new Object();
   private static boolean stateLoaded = false;
   private static int loadedStateVersion = 0;
   private static String nextId = "";
   private static long batchEndEpochMs = 0L;
   private static final ArrayList<String> currentBatch = new ArrayList<>();
   private static final LinkedHashSet<String> autoActive = new LinkedHashSet<>();

   private AutoRotationHooks() {
   }

   public static void register() {
      AutoRotationRegisterCompat.register();
   }

   public static void tick() {
      long var0 = System.currentTimeMillis();
      if (var0 - lastTickMs >= 1000L) {
         lastTickMs = var0;

         try {
            AutoRotationHooks.RuntimeAccess var2 = AutoRotationHooks.RuntimeAccess.get();
            var2.ensureLoaded();
            loadState();
            synchronized (var2.lock()) {
               List var4 = var2.limitedBanners();
               if (!AutoSchedulerSettings.isEnabled()) {
                  boolean stopped=false;
                  for(String id:new ArrayList<>(autoActive))stopped|=var2.activeEnds().remove(id)!=null;
                  autoActive.clear();currentBatch.clear();batchEndEpochMs=0;
                  var2.maintenance();if(stopped){var2.saveRuntimeState();saveState();}return;
               }
               if (var4.isEmpty()) {
                  var2.maintenance();
                  boolean stale=!currentBatch.isEmpty()||!autoActive.isEmpty()||batchEndEpochMs!=0;
                  currentBatch.clear();autoActive.clear();batchEndEpochMs=0;if(stale)saveState();
                  return;
               }

               boolean var5 = false;
               boolean var6 = migrateIfNeeded(var2, var4, var0);

               for (String var8 : new ArrayList<>(autoActive)) {
                  if(!SchedulePolicy.automatic(var8)){var2.activeEnds().remove(var8);autoActive.remove(var8);var5=true;var6=true;continue;}
                  if (!var2.activeEnds().containsKey(var8) || var2.bannerById(var4, var8) == null) {
                     autoActive.remove(var8);
                     var6 = true;
                  }
               }

               AutoRotationHooks.Change var18 = prepareScheduledTakeovers(var2, var4, var0);
               var5 |= var18.runtime;
               var6 |= var18.state;
               var2.maintenance();

               for (String var9 : new ArrayList<>(autoActive)) {
                  if (!var2.activeEnds().containsKey(var9) || var2.bannerById(var4, var9) == null) {
                     autoActive.remove(var9);
                     var6 = true;
                  }
               }

               boolean eligible=false;for(Object banner:var4)if(SchedulePolicy.automatic(var2.bannerId(banner))){eligible=true;break;}
               if(!eligible){boolean stale=!currentBatch.isEmpty()||batchEndEpochMs!=0;currentBatch.clear();batchEndEpochMs=0;if(var5){var2.reorderActive();var2.saveRuntimeState();}if(var6||stale)saveState();return;}
               if (batchEndEpochMs <= 0L || currentBatch.isEmpty()) {
                  buildNextBatch(var2, var4, var0);
                  batchEndEpochMs = var0 + AutoSchedulerSettings.getDurationMs();
                  var6 = true;
               }

               if (var0 >= batchEndEpochMs) {
                  long var20 = (var0 - batchEndEpochMs) / AutoSchedulerSettings.getDurationMs() + 1L;

                  for (String var11 : new ArrayList<>(autoActive)) {
                     if (var2.activeEnds().remove(var11) != null) {
                        var5 = true;
                     }
                  }

                  autoActive.clear();

                  for (long var25 = 0L; var25 < var20; var25++) {
                     buildNextBatch(var2, var4, var0);
                  }

                  batchEndEpochMs = batchEndEpochMs + var20 * AutoSchedulerSettings.getDurationMs();
                  var5 = true;
                  var6 = true;
                  System.out.println("[CobbleGacha] Daily banner batch advanced; next synchronized change in " + formatRemaining(batchEndEpochMs - var0) + ".");
               }

               for (String var23 : new ArrayList<>(autoActive)) {
                  Long var26 = var2.activeEnds().get(var23);
                  if (var26 != null && var26 != batchEndEpochMs) {
                     var2.activeEnds().put(var23, batchEndEpochMs);
                     var5 = true;
                  }
               }

               int var22 = Math.min(AutoSchedulerSettings.getActiveSlots(), var4.size());

               for (String var27 : currentBatch) {
                  if (var2.activeEnds().size() >= var22) {
                     break;
                  }

                  Object var28 = var2.bannerById(var4, var27);
                  if (var28 != null && SchedulePolicy.automatic(var27) && !var2.activeEnds().containsKey(var27) && !hasPendingFutureSchedule(var2, var27, var0)) {
                     var2.activeEnds().put(var27, batchEndEpochMs);
                     autoActive.add(var27);
                     var5 = true;
                     var6 = true;
                     System.out
                        .println(
                           "[CobbleGacha] Daily AUTO slot started " + var27 + " until shared batch boundary (" + formatRemaining(batchEndEpochMs - var0) + ")."
                        );
                  }
               }

               if (var5) {
                  var2.reorderActive();
                  var2.saveRuntimeState();
               }

               if (var6 || !Files.exists(STATE_FILE)) {
                  saveState();
               }
            }
         } catch (Throwable var14) {
            System.err.println("[CobbleGacha] Daily batch rotation tick failed: " + var14);
            var14.printStackTrace();
         }
      }
   }

   public static List mergeUpcoming(List var0) {
      ArrayList var1 = new ArrayList();
      if (var0 != null) {
         var1.addAll(var0);
      }

      try {
         tick();
         AutoRotationHooks.RuntimeAccess var2 = AutoRotationHooks.RuntimeAccess.get();
         var2.ensureLoaded();
         loadState();
         long var3 = System.currentTimeMillis();
         synchronized (var2.lock()) {
            List var6 = var2.limitedBanners();
            if (var6.isEmpty() || !AutoSchedulerSettings.isEnabled()) {
               return var1;
            }

            HashSet var7 = new HashSet();

            for (Object var9 : var1) {
               String var10 = var2.upcomingBannerId(var9);
               if (var10 != null && !var10.isBlank()) {
                  var7.add(var10);
               }
            }

            var7.addAll(var2.activeEnds().keySet());
            String var26 = nextId;
            long var27 = batchEndEpochMs > var3 ? batchEndEpochMs : var3 + AutoSchedulerSettings.getDurationMs();
            int var11 = 0;
            int var12 = 0;
            int var13 = 0;

            while (var11 < AutoSchedulerSettings.getUpcomingCount() && var12 < var6.size() * 8) {
               ArrayList var14 = new ArrayList();
               AutoRotationHooks.CursorResult var15 = previewBatch(var2, var6, var26, var3, var7);
               var26 = var15.nextId;
               var14.addAll(var15.banners);
               if (var14.isEmpty()) {break;}

               long var16 = var27 + var13 * AutoSchedulerSettings.getDurationMs();
               long var18 = Math.max(0L, var16 - var3);

               var reserved=SchedulePolicy.reservations(var3);
               int capacity=Math.max(0,AutoSchedulerSettings.getActiveSlots()-SchedulePlan.occupied(reserved,var16));
               int rank=0;
               for (Object var21 : var14) {
                  if(rank>=capacity)break;
                  String var22 = var2.bannerId(var21);
                  long until=SchedulePlan.automaticEnd(var16,var16+AutoSchedulerSettings.getDurationMs(),rank+1,AutoSchedulerSettings.getActiveSlots(),reserved);
                  if (until>var16 && var7.add(var22)) {
                     rank++;
                     var1.add(var2.newUpcoming(var21, var18, until-var16, false));
                     if (++var11 >= AutoSchedulerSettings.getUpcomingCount()) {
                        break;
                     }
                  }
               }

               var13++;
               var12 += Math.max(1, var14.size());
            }

            var1.sort((var1x, var2x) -> Long.compare(var2.upcomingStartsIn(var1x), var2.upcomingStartsIn(var2x)));
         }
      } catch (Throwable var25) {
         System.err.println("[CobbleGacha] Could not append automatic Upcoming projection: " + var25);
      }

      return var1;
   }

   public static void beforeManualStart(String var0) {
      try {
         loadState();
         AutoRotationHooks.RuntimeAccess var1 = AutoRotationHooks.RuntimeAccess.get();
         String var2 = clean(var0);
         if (var2.isEmpty()) {
            return;
         }

         boolean var3 = false;
         if (autoActive.remove(var2)) {
            var3 = true;
         }

         if (!var1.activeEnds().containsKey(var2) && var1.activeEnds().size() >= AutoSchedulerSettings.getActiveSlots()) {
            String var4 = findAutoVictim(var1, var2);
            if (var4 != null) {
               var1.activeEnds().remove(var4);
               autoActive.remove(var4);
               var3 = true;
               System.out.println("[CobbleGacha] Manual start reserved a slot by pausing AUTO banner " + var4 + ".");
            }
         }

         if (var3) {
            saveState();
         }
      } catch (Throwable var5) {
         System.err.println("[CobbleGacha] Manual-start rotation handoff failed: " + var5);
      }
   }

   public static void beforeManualModify(String var0) {
      try {
         loadState();
         String var1 = clean(var0);
         if (autoActive.remove(var1)) {
            saveState();
            System.out.println("[CobbleGacha] " + var1 + " converted from AUTO to manual ownership.");
         }
      } catch (Throwable var2) {
         System.err.println("[CobbleGacha] Manual-modify rotation handoff failed: " + var2);
      }
   }

   private static boolean migrateIfNeeded(AutoRotationHooks.RuntimeAccess var0, List<Object> var1, long var2) throws Exception {
      if (loadedStateVersion >= 2) {
         return false;
      } else {
         currentBatch.clear();
         if (autoActive.isEmpty() && !var0.activeEnds().isEmpty()) {
            for (String var11 : new ArrayList<>(var0.activeEnds().keySet())) {
               if (SchedulePolicy.automatic(var11) && var0.bannerById(var1, var11) != null && currentBatch.size() < AutoSchedulerSettings.getActiveSlots()) {
                  currentBatch.add(var11);
                  autoActive.add(var11);
               }
            }

            if (!currentBatch.isEmpty()) {
               System.out.println("[CobbleGacha] v1.6.2 adopted the existing active limited banners as the first synchronized daily batch.");
            }
         } else {
            for (String var5 : autoActive) {
               if (SchedulePolicy.automatic(var5) && var0.bannerById(var1, var5) != null && !currentBatch.contains(var5) && currentBatch.size() < AutoSchedulerSettings.getActiveSlots()) {
                  currentBatch.add(var5);
               }
            }
         }

         String var10 = nextId;
         if ((var10 == null || var10.isBlank()) && !currentBatch.isEmpty()) {
            int var12 = indexForId(var0, var1, currentBatch.get(currentBatch.size() - 1));
            if (var12 >= 0) {
               var10 = var0.bannerId(var1.get((var12 + 1) % var1.size()));
            }
         }

         int var13 = 0;

         while (currentBatch.size() < Math.min(AutoSchedulerSettings.getActiveSlots(), var1.size()) && var13++ < var1.size() * 2) {
            Object var6 = bannerAtCursor(var0, var1, var10);
            if (var6 == null) {
               var6 = var1.get(0);
            }

            int var7 = var1.indexOf(var6);
            String var8 = var0.bannerId(var6);
            var10 = var0.bannerId(var1.get((var7 + 1) % var1.size()));
            if (SchedulePolicy.automatic(var8) && !currentBatch.contains(var8)) {
               currentBatch.add(var8);
            }
         }

         nextId = var10;
         batchEndEpochMs = var2 + AutoSchedulerSettings.getDurationMs();

         for (String var15 : new ArrayList<>(autoActive)) {
            if (var0.activeEnds().containsKey(var15)) {
               var0.activeEnds().put(var15, batchEndEpochMs);
            } else {
               autoActive.remove(var15);
            }
         }

         loadedStateVersion = 2;
         System.out.println("[CobbleGacha] Migrated auto rotation state to synchronized daily batches.");
         return true;
      }
   }

   private static AutoRotationHooks.Change prepareScheduledTakeovers(AutoRotationHooks.RuntimeAccess var0, List<Object> var1, long var2) throws Exception {
      boolean var4 = false;
      boolean var5 = false;

      for (Object var7 : var1) {
         String var8 = var0.bannerId(var7);
         Long var9 = var0.scheduleStarts().get(var8);
         if (var9 != null && var9 > 0L) {
            long var10 = var9;
            long var12 = var0.scheduleConsumed().getOrDefault(var8, 0L);
            if (var12 != var10) {
               long var14 = Math.max(60000L, var0.scheduleDurations().getOrDefault(var8, var0.bannerDefaultDuration(var7)));
               long var16 = var10 + var14;
               if (var2 >= var10 && var2 < var16) {
                  if (var0.activeEnds().containsKey(var8) && autoActive.contains(var8)) {
                     autoActive.remove(var8);
                     var0.activeEnds().put(var8, var16);
                     var0.scheduleConsumed().put(var8, var10);
                     var4 = true;
                     var5 = true;
                     System.out.println("[CobbleGacha] Scheduled banner " + var8 + " took ownership of its AUTO slot.");
                  } else if (!var0.activeEnds().containsKey(var8) && var0.activeEnds().size() >= AutoSchedulerSettings.getActiveSlots()) {
                     String var18 = findAutoVictim(var0, var8);
                     if (var18 != null) {
                        var0.activeEnds().remove(var18);
                        autoActive.remove(var18);
                        var4 = true;
                        var5 = true;
                        System.out.println("[CobbleGacha] Due schedule " + var8 + " reserved a slot by pausing AUTO banner " + var18 + ".");
                     }
                  }
               }
            }
         }
      }

      return new AutoRotationHooks.Change(var4, var5);
   }

   private static void buildNextBatch(AutoRotationHooks.RuntimeAccess var0, List<Object> var1, long var2) throws Exception {
      currentBatch.clear();
      if (var1.isEmpty()) {
         nextId = "";
      } else {
         int var4 = indexForId(var0, var1, nextId);
         if (var4 < 0) {
            var4 = 0;
         }

         int var5 = 0;

         while (currentBatch.size() < Math.min(AutoSchedulerSettings.getActiveSlots(), var1.size()) && var5 < var1.size() * 2) {
            Object var6 = var1.get(var4);
            String var7 = var0.bannerId(var6);
            var4 = (var4 + 1) % var1.size();
            var5++;
            if (SchedulePolicy.automatic(var7) && !hasPendingFutureSchedule(var0, var7, var2) && !currentBatch.contains(var7)) {
               currentBatch.add(var7);
            }
         }

         nextId = var0.bannerId(var1.get(var4 % var1.size()));
      }
   }

   private static AutoRotationHooks.CursorResult previewBatch(AutoRotationHooks.RuntimeAccess var0, List<Object> var1, String var2, long var3, Set<String> var5) throws Exception {
      ArrayList var6 = new ArrayList();
      if (var1.isEmpty()) {
         return new AutoRotationHooks.CursorResult(var6, "");
      } else {
         int var7 = indexForId(var0, var1, var2);
         if (var7 < 0) {
            var7 = 0;
         }

         int var8 = 0;

         while (var6.size() < Math.min(AutoSchedulerSettings.getActiveSlots(), var1.size()) && var8 < var1.size() * 2) {
            Object var9 = var1.get(var7);
            String var10 = var0.bannerId(var9);
            var7 = (var7 + 1) % var1.size();
            var8++;
            if (SchedulePolicy.automatic(var10) && !hasPendingFutureSchedule(var0, var10, var3) && !var5.contains(var10)) {
               boolean var11 = false;
               Iterator var12 = var6.iterator();

               while (true) {
                  if (var12.hasNext()) {
                     Object var13 = var12.next();
                     if (!var10.equals(var0.bannerId(var13))) {
                        continue;
                     }

                     var11 = true;
                  }

                  if (!var11) {
                     var6.add(var9);
                  }
                  break;
               }
            }
         }

         return new AutoRotationHooks.CursorResult(var6, var0.bannerId(var1.get(var7 % var1.size())));
      }
   }

   private static Object bannerAtCursor(AutoRotationHooks.RuntimeAccess var0, List<Object> var1, String var2) throws Exception {
      int var3 = indexForId(var0, var1, var2);
      return var3 < 0 ? null : var1.get(var3);
   }

   private static int indexForId(AutoRotationHooks.RuntimeAccess var0, List<Object> var1, String var2) throws Exception {
      if (var2 != null && !var2.isBlank()) {
         for (int var3 = 0; var3 < var1.size(); var3++) {
            if (var2.equals(var0.bannerId(var1.get(var3)))) {
               return var3;
            }
         }
      }

      return -1;
   }

   private static boolean hasPendingFutureSchedule(AutoRotationHooks.RuntimeAccess var0, String var1, long var2) {
      Long var4 = var0.scheduleStarts().get(var1);
      if (var4 != null && var4 > var2) {
         long var5 = var0.scheduleConsumed().getOrDefault(var1, 0L);
         return var5 != var4;
      } else {
         return false;
      }
   }

   private static String findAutoVictim(AutoRotationHooks.RuntimeAccess var0, String var1) {
      ArrayList var2 = new ArrayList<>(autoActive);
      Collections.reverse(var2);

      for (String var4 : (Iterable<String>)(Iterable<?>)(Iterable<String>)(Iterable<?>)(Iterable<String>)(Iterable<?>)(var2)) {
         if (!var4.equals(var1) && var0.activeEnds().containsKey(var4)) {
            return var4;
         }
      }

      return null;
   }

   private static String clean(String var0) {
      return var0 == null ? "" : var0.trim().toLowerCase(Locale.ROOT).replace(' ', '_');
   }

   private static String formatRemaining(long var0) {
      long var2 = Math.max(0L, var0 / 1000L);
      long var4 = var2 / 3600L;
      long var6 = var2 % 3600L / 60L;
      long var8 = var2 % 60L;
      return var4 + "h " + var6 + "m " + var8 + "s";
   }

   private static void loadState() {
      synchronized (STATE_LOCK) {
         if (!stateLoaded) {
            Properties var1 = new Properties();
            if (Files.exists(STATE_FILE)) {
               try (InputStream var2 = Files.newInputStream(STATE_FILE)) {
                  var1.load(var2);
               } catch (Throwable var10) {
                  System.err.println("[CobbleGacha] Could not read auto-rotation state; rebuilding it: " + var10);
               }
            }

            loadedStateVersion = (int)parseLong(var1.getProperty("version"), 0L);
            nextId = clean(var1.getProperty("nextId", ""));
            batchEndEpochMs = parseLong(var1.getProperty("batchEndEpochMs"), 0L);
            currentBatch.clear();

            for (String var5 : var1.getProperty("currentBatch", "").split(",")) {
               String var6 = clean(var5);
               if (!var6.isEmpty() && !currentBatch.contains(var6)) {
                  currentBatch.add(var6);
               }
            }

            autoActive.clear();

            for (String var16 : var1.getProperty("autoActive", "").split(",")) {
               String var17 = clean(var16);
               if (!var17.isEmpty()) {
                  autoActive.add(var17);
               }
            }

            stateLoaded = true;
         }
      }
   }

   private static void saveState() {
      synchronized (STATE_LOCK) {
         try {
            Files.createDirectories(STATE_FILE.getParent());
            Properties var1 = new Properties();
            var1.setProperty("version", "2");
            if(Files.exists(STATE_FILE))try(InputStream input=Files.newInputStream(STATE_FILE)){var1.load(input);}
            var1.setProperty("enabled", Boolean.toString(AutoSchedulerSettings.isEnabled()));
            var1.setProperty("slots", Integer.toString(AutoSchedulerSettings.getActiveSlots()));
            var1.setProperty("durationMs", Long.toString(AutoSchedulerSettings.getDurationMs()));
            var1.setProperty("upcomingAutoCount", Integer.toString(AutoSchedulerSettings.getUpcomingCount()));
            var1.setProperty("nextId", nextId == null ? "" : nextId);
            var1.setProperty("batchEndEpochMs", Long.toString(batchEndEpochMs));
            var1.setProperty("currentBatch", String.join(",", currentBatch));
            var1.setProperty("autoActive", String.join(",", autoActive));

            try (OutputStream var2 = Files.newOutputStream(
                  STATE_FILE, StandardOpenOption.CREATE, StandardOpenOption.TRUNCATE_EXISTING, StandardOpenOption.WRITE
               )) {
               var1.store(var2, "CobbleGacha synchronized daily banner rotation state - managed by the mod");
            }
         } catch (Throwable var8) {
            System.err.println("[CobbleGacha] Could not save auto-rotation state: " + var8);
         }
      }
   }

   private static long parseLong(String var0, long var1) {
      try {
         return Long.parseLong(var0 == null ? "" : var0.trim());
      } catch (Throwable var4) {
         return var1;
      }
   }

   private record Change(boolean runtime, boolean state) {
   }

   private record CursorResult(List<Object> banners, String nextId) {
   }

   private static final class RuntimeAccess {
      private static volatile AutoRotationHooks.RuntimeAccess INSTANCE;
      private final Class<?> cls = Class.forName("com.cobbleserverutils.banner.BannerTestRuntime");
      private final Field lockField = field(this.cls, "LOCK");
      private final Field bannersField = field(this.cls, "banners");
      private final Field activeEndsField = field(this.cls, "activeEnds");
      private final Field scheduleStartsField = field(this.cls, "scheduleStarts");
      private final Field scheduleDurationsField = field(this.cls, "scheduleDurations");
      private final Field scheduleConsumedField = field(this.cls, "scheduleConsumed");
      private final Method ensureLoaded = method(this.cls, "ensureLoaded");
      private final Method maintenance = method(this.cls, "maintenance");
      private final Method saveStateOnly = method(this.cls, "saveStateOnly");
      private final Method reorderActive = method(this.cls, "reorderActiveByBannerOrder");
      private final Field defId;
      private final Field defPermanent;
      private final Field defDefaultDuration;
      private final Constructor<?> upcomingCtor;
      private final Field upcomingBannerField;
      private final Field upcomingStartsInField;

      static AutoRotationHooks.RuntimeAccess get() throws Exception {
         AutoRotationHooks.RuntimeAccess var0 = INSTANCE;
         if (var0 != null) {
            return var0;
         } else {
            synchronized (AutoRotationHooks.RuntimeAccess.class) {
               if (INSTANCE == null) {
                  INSTANCE = new AutoRotationHooks.RuntimeAccess();
               }

               return INSTANCE;
            }
         }
      }

      private RuntimeAccess() throws Exception {
         Class var1 = Class.forName("com.cobbleserverutils.banner.BannerTestRuntime$BannerDef");
         this.defId = field(var1, "id");
         this.defPermanent = field(var1, "permanent");
         this.defDefaultDuration = field(var1, "defaultDurationMs");
         Class var2 = Class.forName("com.cobbleserverutils.banner.BannerTestRuntime$UpcomingDef");
         this.upcomingCtor = var2.getDeclaredConstructor(var1, long.class, long.class, boolean.class);
         this.upcomingCtor.setAccessible(true);
         this.upcomingBannerField = field(var2, "banner");
         this.upcomingStartsInField = field(var2, "startsInMs");
      }

      void ensureLoaded() throws Exception {
         invoke(this.ensureLoaded);
      }

      void maintenance() throws Exception {
         invoke(this.maintenance);
      }

      void saveRuntimeState() throws Exception {
         invoke(this.saveStateOnly);
      }

      void reorderActive() throws Exception {
         invoke(this.reorderActive);
      }

      Object lock() throws Exception {
         return this.lockField.get(null);
      }

      LinkedHashMap<String, Long> activeEnds() {
         try {
            return (LinkedHashMap<String, Long>)this.activeEndsField.get(null);
         } catch (Exception var2) {
            throw new RuntimeException(var2);
         }
      }

      LinkedHashMap<String, Long> scheduleStarts() {
         try {
            return (LinkedHashMap<String, Long>)this.scheduleStartsField.get(null);
         } catch (Exception var2) {
            throw new RuntimeException(var2);
         }
      }

      LinkedHashMap<String, Long> scheduleDurations() {
         try {
            return (LinkedHashMap<String, Long>)this.scheduleDurationsField.get(null);
         } catch (Exception var2) {
            throw new RuntimeException(var2);
         }
      }

      LinkedHashMap<String, Long> scheduleConsumed() {
         try {
            return (LinkedHashMap<String, Long>)this.scheduleConsumedField.get(null);
         } catch (Exception var2) {
            throw new RuntimeException(var2);
         }
      }

      List<Object> banners() throws Exception {
         return (List<Object>)this.bannersField.get(null);
      }

      List<Object> limitedBanners() throws Exception {
         ArrayList var1 = new ArrayList();

         for (Object var3 : this.banners()) {
            if (!this.bannerPermanent(var3) && SchedulePolicy.ready(this.bannerId(var3))) {
               var1.add(var3);
            }
         }

         return var1;
      }

      String bannerId(Object var1) throws Exception {
         return (String)this.defId.get(var1);
      }

      boolean bannerPermanent(Object var1) throws Exception {
         return (Boolean)this.defPermanent.get(var1);
      }

      long bannerDefaultDuration(Object var1) throws Exception {
         return (Long)this.defDefaultDuration.get(var1);
      }

      Object bannerById(List<Object> var1, String var2) throws Exception {
         for (Object var4 : var1) {
            if (var2.equals(this.bannerId(var4))) {
               return var4;
            }
         }

         return null;
      }

      Object newUpcoming(Object var1, long var2, long var4, boolean var6) throws Exception {
         return this.upcomingCtor.newInstance(var1, var2, var4, var6);
      }

      String upcomingBannerId(Object var1) throws Exception {
         if (var1 == null) {
            return "";
         } else {
            Object var2 = this.upcomingBannerField.get(var1);
            return var2 == null ? "" : this.bannerId(var2);
         }
      }

      long upcomingStartsIn(Object var1) {
         try {
            return this.upcomingStartsInField.getLong(var1);
         } catch (Exception var3) {
            return Long.MAX_VALUE;
         }
      }

      private static Field field(Class<?> var0, String var1) throws Exception {
         Field var2 = var0.getDeclaredField(var1);
         var2.setAccessible(true);
         return var2;
      }

      private static Method method(Class<?> var0, String var1, Class<?>... var2) throws Exception {
         Method var3 = var0.getDeclaredMethod(var1, var2);
         var3.setAccessible(true);
         return var3;
      }

      private static Object invoke(Method var0, Object... var1) throws Exception {
         try {
            return var0.invoke(null, var1);
         } catch (InvocationTargetException var5) {
            Throwable var3 = var5.getCause();
            if (var3 instanceof Exception var6) {
               throw var6;
            } else if (var3 instanceof Error var4) {
               throw var4;
            } else {
               throw new RuntimeException(var3);
            }
         }
      }
   }
}
