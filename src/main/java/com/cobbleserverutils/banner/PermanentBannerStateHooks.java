package com.cobbleserverutils.banner;

import com.cobbleserverutils.ConfigFiles56;
import java.io.BufferedReader;
import java.io.IOException;
import java.lang.reflect.Field;
import java.nio.charset.StandardCharsets;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.nio.file.StandardOpenOption;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.Locale;
import java.util.Properties;
import java.util.Set;

public final class PermanentBannerStateHooks {
   private static final Object LOCK = new Object();
   private static final Set<String> DISABLED = new HashSet<>();
   private static Path cachedPath;
   private static long cachedMtime = Long.MIN_VALUE;

   private PermanentBannerStateHooks() {
   }

   public static int startIfPermanent(String var0) {
      String var1 = clean(var0);
      if (!isPermanent(var1)) {
         return -1;
      } else {
         return setEnabled(var1, true) ? 1 : 0;
      }
   }

   public static int stopIfPermanent(String var0) {
      String var1 = clean(var0);
      if (!isPermanent(var1)) {
         return -1;
      } else {
         return setEnabled(var1, false) ? 1 : 0;
      }
   }

   public static boolean isEnabled(String var0) {
      String var1 = clean(var0);
      synchronized (LOCK) {
         refresh();
         return !DISABLED.contains(var1);
      }
   }

   public static boolean forceSetEnabled(String var0, boolean var1) {
      String var2 = clean(var0);
      return var2.isEmpty() ? false : setEnabled(var2, var1);
   }

   private static boolean isPermanent(String var0) {
      if (var0.isEmpty()) {
         return false;
      } else {
         try {
            BannerTestRuntime.BannerDef var1 = BannerTestRuntime.byId(var0);
            if (var1 == null) {
               return false;
            } else {
               Field var2 = var1.getClass().getDeclaredField("permanent");
               var2.setAccessible(true);
               return var2.getBoolean(var1);
            }
         } catch (Throwable var3) {
            return false;
         }
      }
   }

   private static boolean setEnabled(String var0, boolean var1) {
      if (var0.isEmpty()) {
         return false;
      } else {
         synchronized (LOCK) {
            boolean var10000;
            try {
               Path var3 = locateConfig();
               Files.createDirectories(var3.getParent());
               ArrayList var4 = Files.exists(var3) ? new ArrayList<>(Files.readAllLines(var3, StandardCharsets.UTF_8)) : new ArrayList();
               String var5 = "banner." + var0 + ".enabled";
               String var6 = var5 + "=";
               String var7 = var6 + (var1 ? "true" : "false");
               boolean var8 = false;

               for (int var9 = 0; var9 < var4.size(); var9++) {
                  String var10 = ((String)var4.get(var9)).trim();
                  if (var10.startsWith(var6)) {
                     var4.set(var9, var7);
                     var8 = true;
                     break;
                  }
               }

               if (!var8) {
                  int var18 = -1;
                  String var20 = "banner." + var0 + ".permanent=";
                  String var11 = "banner." + var0 + ".name=";

                  for (int var12 = 0; var12 < var4.size(); var12++) {
                     String var13 = ((String)var4.get(var12)).trim();
                     if (var13.startsWith(var20)) {
                        var18 = var12 + 1;
                        break;
                     }

                     if (var18 < 0 && var13.startsWith(var11)) {
                        var18 = var12 + 1;
                     }
                  }

                  if (var18 >= 0 && var18 <= var4.size()) {
                     var4.add(var18, var7);
                  } else {
                     var4.add(var7);
                  }
               }

               Path var19 = ConfigFiles56.relocate(var3.resolveSibling(var3.getFileName().toString() + ".tmp"));
               Files.write(var19, var4, StandardCharsets.UTF_8, StandardOpenOption.CREATE, StandardOpenOption.TRUNCATE_EXISTING, StandardOpenOption.WRITE);

               try {
                  Files.move(var19, var3, StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING);
               } catch (AtomicMoveNotSupportedException var15) {
                  Files.move(var19, var3, StandardCopyOption.REPLACE_EXISTING);
               }

               if (var1) {
                  DISABLED.remove(var0);
               } else {
                  DISABLED.add(var0);
               }

               cachedPath = var3;
               cachedMtime = mtime(var3);
               var10000 = true;
            } catch (Throwable var16) {
               System.err.println("[CobbleGacha] Could not update permanent banner state for " + var0 + ": " + var16);
               return false;
            }

            return var10000;
         }
      }
   }

   private static void refresh() {
      try {
         Path var0 = locateConfig();
         long var1 = mtime(var0);
         if (var0.equals(cachedPath) && var1 == cachedMtime) {
            return;
         }

         DISABLED.clear();
         if (Files.exists(var0)) {
            Properties var3 = new Properties();

            try (BufferedReader var4 = Files.newBufferedReader(var0, StandardCharsets.UTF_8)) {
               var3.load(var4);
            }

            for (String var5 : var3.stringPropertyNames()) {
               if (var5.startsWith("banner.") && var5.endsWith(".enabled") && !Boolean.parseBoolean(var3.getProperty(var5, "true"))) {
                  String var6 = var5.substring("banner.".length(), var5.length() - ".enabled".length());
                  if (!var6.isBlank()) {
                     DISABLED.add(clean(var6));
                  }
               }
            }
         }

         cachedPath = var0;
         cachedMtime = var1;
      } catch (Throwable var9) {
      }
   }

   private static Path locateConfig() {
      Path var0 = ConfigFiles56.relocate(Path.of("config", "cobblegacha", "cobbleserverutils-banners.properties"));
      if (Files.exists(var0)) {
         return var0;
      } else {
         Path var1 = ConfigFiles56.relocate(Path.of("config", "cobbleserverutils-banners.properties"));
         return Files.exists(var1) ? var1 : var0;
      }
   }

   private static long mtime(Path var0) {
      try {
         return Files.exists(var0) ? Files.getLastModifiedTime(var0).toMillis() : -1L;
      } catch (IOException var2) {
         return -2L;
      }
   }

   private static String clean(String var0) {
      return var0 == null ? "" : var0.trim().toLowerCase(Locale.ROOT);
   }
}
