package com.cobbleserverutils.banner;

import com.cobbleserverutils.ConfigFiles56;
import java.io.InputStream;
import java.lang.reflect.Field;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Properties;

public final class CustomPoolFallbackHooks {
   private static final Path CONFIG = ConfigFiles56.relocate(Path.of("config", "cobblegacha", "cobbleserverutils-banners.properties"));
   private static volatile long stamp = Long.MIN_VALUE;
   private static volatile Properties props = new Properties();
   private static volatile Field serverBannerField;

   private CustomPoolFallbackHooks() {
   }

   public static String finish(String var0, Object var1) {
      if (var0 != null) {
         return var0;
      } else {
         try {
            int var2 = currentBannerIndex();
            BannerTestRuntime.BannerDef var3 = BannerTestRuntime.byIndex(var2);
            if (var3 == null) {
               return null;
            } else {
               String var4 = bannerId(var3);
               if (var4 == null || var4.isBlank()) {
                  return null;
               } else if (!customPools(var4)) {
                  return null;
               } else {
                  String var5 = var1 == null ? "reward" : String.valueOf(var1).toLowerCase();
                  return "No configured " + var5 + " reward";
               }
            }
         } catch (Throwable var6) {
            return null;
         }
      }
   }

   private static int currentBannerIndex() throws Exception {
      Field var0 = serverBannerField;
      if (var0 == null) {
         var0 = BannerTestRuntime.class.getDeclaredField("SERVER_BANNER");
         var0.setAccessible(true);
         serverBannerField = var0;
      }

      return var0.get(null) instanceof ThreadLocal var2 && var2.get() instanceof Number var4 ? var4.intValue() : 0;
   }

   private static String bannerId(Object var0) throws Exception {
      Field var1 = var0.getClass().getDeclaredField("id");
      var1.setAccessible(true);
      Object var2 = var1.get(var0);
      return var2 == null ? null : String.valueOf(var2);
   }

   private static boolean customPools(String var0) {
      reload();
      return Boolean.parseBoolean(props.getProperty("banner." + var0 + ".customPools", "false"));
   }

   private static synchronized void reload() {
      try {
         if (!Files.exists(CONFIG)) {
            return;
         }

         long var0 = Files.getLastModifiedTime(CONFIG).toMillis();
         if (var0 == stamp) {
            return;
         }

         Properties var2 = new Properties();

         try (InputStream var3 = Files.newInputStream(CONFIG)) {
            var2.load(var3);
         }

         props = var2;
         stamp = var0;
      } catch (Throwable var8) {
      }
   }
}
