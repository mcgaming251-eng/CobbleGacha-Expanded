package com.cobbleserverutils.banner;

import com.cobbleserverutils.ConfigFiles56;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.util.Properties;

public final class AutoSchedulerSettings {
   private static final Path STATE_FILE = ConfigFiles56.relocate(
      ConfigPathHooks.relocate(ConfigFiles56.relocate(Path.of("config", "cobbleserverutils-auto-rotation.properties")))
   );
   private static final Object LOCK = new Object();
   private static volatile boolean loaded;
   private static volatile int activeSlots = 3;
   private static volatile boolean enabled = true;
   private static volatile boolean catchUp = true;
   private static volatile int upcomingCount = 9;
   private static volatile long durationMs = 86400000L;

   private AutoSchedulerSettings() {
   }

   public static boolean isEnabled() {ensureLoaded();return enabled;}
   public static boolean catchUp() {ensureLoaded();return catchUp;}

   public static int getActiveSlots() {
      ensureLoaded();
      return activeSlots;
   }

   public static int getUpcomingCount() {
      ensureLoaded();
      return upcomingCount;
   }

   public static long getDurationMs() {
      ensureLoaded();
      return durationMs;
   }

   public static boolean apply(int var0, int var1, long var2) {
      synchronized (LOCK) {
         ensureLoadedLocked();
         activeSlots = clamp(var0, 1, 12);
         upcomingCount = clamp(var1, 0, 30);
         durationMs = Math.max(3600000L, Math.min(2592000000L, var2));

         boolean var10000;
         try {
            Properties var5 = new Properties();
            if (Files.exists(STATE_FILE)) {
               try (InputStream var6 = Files.newInputStream(STATE_FILE)) {
                  var5.load(var6);
               }
            }

            var5.setProperty("slots", Integer.toString(activeSlots));
            var5.setProperty("upcomingAutoCount", Integer.toString(upcomingCount));
            var5.setProperty("durationMs", Long.toString(durationMs));
            var5.setProperty("enabled", var5.getProperty("enabled", "true"));
            Path var17 = STATE_FILE.getParent();
            if (var17 != null) {
               Files.createDirectories(var17);
            }

            try (OutputStream var7 = Files.newOutputStream(
                  STATE_FILE, StandardOpenOption.CREATE, StandardOpenOption.TRUNCATE_EXISTING, StandardOpenOption.WRITE
               )) {
               var5.store(var7, "CobbleGacha automatic banner scheduler state/settings - managed by the mod");
            }

            System.out
               .println("[CobbleGacha] Auto scheduler settings saved: slots=" + activeSlots + ", upcoming=" + upcomingCount + ", durationMs=" + durationMs);
            var10000 = true;
         } catch (Throwable var15) {
            System.err.println("[CobbleGacha] Auto scheduler settings save failed: " + var15);
            return false;
         }

         return var10000;
      }
   }

   public static void reload() {
      synchronized (LOCK) {
         loaded = false;
         ensureLoadedLocked();
      }
   }

   private static void ensureLoaded() {
      if (!loaded) {
         synchronized (LOCK) {
            ensureLoadedLocked();
         }
      }
   }

   private static void ensureLoadedLocked() {
      if (!loaded) {
         Properties var0 = new Properties();

         try {
            if (Files.exists(STATE_FILE)) {
               try (InputStream var1 = Files.newInputStream(STATE_FILE)) {
                  var0.load(var1);
               }
            }

            enabled = Boolean.parseBoolean(var0.getProperty("enabled", "true"));
            catchUp = Boolean.parseBoolean(var0.getProperty("catchUpMissed", "true"));
            activeSlots = clamp(parseInt(var0.getProperty("slots"), 3), 1, 12);
            upcomingCount = clamp(parseInt(var0.getProperty("upcomingAutoCount"), 9), 0, 30);
            durationMs = Math.max(3600000L, Math.min(2592000000L, parseLong(var0.getProperty("durationMs"), 86400000L)));
         } catch (Throwable var6) {
            System.err.println("[CobbleGacha] Auto scheduler settings load failed; using defaults: " + var6);
            activeSlots = 3;
            upcomingCount = 9;
            durationMs = 86400000L;
         }

         loaded = true;
      }
   }

   private static int clamp(int var0, int var1, int var2) {
      return Math.max(var1, Math.min(var2, var0));
   }

   private static int parseInt(String var0, int var1) {
      try {
         return Integer.parseInt(var0);
      } catch (Throwable var3) {
         return var1;
      }
   }

   private static long parseLong(String var0, long var1) {
      try {
         return Long.parseLong(var0);
      } catch (Throwable var4) {
         return var1;
      }
   }
}
