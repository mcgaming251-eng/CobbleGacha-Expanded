package com.cobbleserverutils.banner;

import com.cobbleserverutils.ConfigFiles56;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.nio.file.StandardOpenOption;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public final class BannerAdminMutationHooks {
   private BannerAdminMutationHooks() {
   }

   public static boolean stop(String var0) {
      String var1 = clean(var0);
      if (var1.isEmpty()) {
         return false;
      } else {
         try {
            BannerTestRuntime.BannerDef var2 = BannerTestRuntime.byId(var1);
            if (var2 == null) {
               return false;
            } else {
               try {
                  BannerEditorAutoCompat.beforeStop(var1);
               } catch (Throwable var6) {
               }

               if (!var2.permanent) {
                  boolean var8 = BannerTestRuntime.stopBanner(var1);
                  System.out.println("[CobbleGacha] Editor STOP banner " + var1 + ": " + var8);
                  return var8;
               } else {
                  boolean var3 = PermanentBannerStateHooks.forceSetEnabled(var1, false);
                  BannerTestRuntime.reload();
                  BannerTestRuntime.BannerDef var4 = BannerTestRuntime.byId(var1);
                  boolean var5 = var4 != null && !BannerTestRuntime.isActive(var4);
                  System.out.println("[CobbleGacha] Editor STOP permanent banner " + var1 + ": write=" + var3 + " inactive=" + var5);
                  return var3 && var5;
               }
            }
         } catch (Throwable var7) {
            System.err.println("[CobbleGacha] Editor STOP failed for " + var1 + ": " + var7);
            var7.printStackTrace();
            return false;
         }
      }
   }

   public static boolean delete(String var0) {
      String var1 = clean(var0);
      if (var1.isEmpty()) {
         return false;
      } else {
         try {
            if (BannerTestRuntime.byId(var1) == null) {
               return false;
            } else {
               try {
                  BannerEditorAutoCompat.beforeStop(var1);
               } catch (Throwable var12) {
               }

               try {
                  BannerTestRuntime.unscheduleBanner(var1);
               } catch (Throwable var11) {
               }

               try {
                  PermanentBannerStateHooks.forceSetEnabled(var1, false);
               } catch (Throwable var10) {
               }

               Path var2 = ConfigFiles56.relocate(ConfigPathHooks.relocate(ConfigFiles56.relocate(Path.of("config", "cobbleserverutils-banners.properties"))));
               if (var2 != null && Files.exists(var2)) {
                  ArrayList<String> var3 = new ArrayList<>(Files.readAllLines(var2, StandardCharsets.UTF_8));
                  String var4 = ("banner." + var1 + ".").toLowerCase(Locale.ROOT);
                  String var5 = ("active." + var1 + ".").toLowerCase(Locale.ROOT);
                  String var6 = ("schedule." + var1 + ".").toLowerCase(Locale.ROOT);
                  boolean var7 = var3.removeIf(var3x -> {
                     String var4x = var3x.trim().toLowerCase(Locale.ROOT);
                     return var4x.startsWith(var4) || var4x.startsWith(var5) || var4x.startsWith(var6);
                  });
                  boolean var8 = removeFromOrder(var3, var1);
                  if (!var7 && !var8) {
                     return false;
                  } else {
                     writeAtomic(var2, var3);
                     BannerTestRuntime.reload();
                     boolean var9 = BannerTestRuntime.byId(var1) == null;
                     System.out.println("[CobbleGacha] Editor DELETE banner " + var1 + ": definition=" + var7 + " order=" + var8 + " gone=" + var9);
                     return var9;
                  }
               } else {
                  return false;
               }
            }
         } catch (Throwable var13) {
            System.err.println("[CobbleGacha] Editor DELETE failed for " + var1 + ": " + var13);
            var13.printStackTrace();
            return false;
         }
      }
   }

   private static boolean removeFromOrder(List<String> var0, String var1) {
      for (int var2 = 0; var2 < var0.size(); var2++) {
         String var3 = (String)var0.get(var2);
         String var4 = var3.trim();
         if (var4.toLowerCase(Locale.ROOT).startsWith("banner.order=")) {
            int var5 = var3.indexOf(61);
            if (var5 >= 0) {
               String var6 = var3.substring(var5 + 1);
               ArrayList var7 = new ArrayList();
               boolean var8 = false;

               for (String var12 : var6.split(",")) {
                  String var13 = var12.trim();
                  if (var13.equalsIgnoreCase(var1)) {
                     var8 = true;
                  } else if (!var13.isEmpty()) {
                     var7.add(var13);
                  }
               }

               var0.set(var2, var3.substring(0, var5 + 1) + String.join(",", var7));
               return var8;
            }
         }
      }

      return false;
   }

   private static void writeAtomic(Path var0, List<String> var1) throws IOException {
      Path var2 = var0.getParent();
      if (var2 != null) {
         Files.createDirectories(var2);
      }

      Path var3 = ConfigFiles56.relocate(var0.resolveSibling(var0.getFileName().toString() + ".tmp3739"));
      Files.write(var3, var1, StandardCharsets.UTF_8, StandardOpenOption.CREATE, StandardOpenOption.TRUNCATE_EXISTING, StandardOpenOption.WRITE);

      try {
         Files.move(var3, var0, StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING);
      } catch (AtomicMoveNotSupportedException var5) {
         Files.move(var3, var0, StandardCopyOption.REPLACE_EXISTING);
      }
   }

   private static String clean(String var0) {
      return var0 == null ? "" : var0.trim().toLowerCase(Locale.ROOT).replace('-', '_').replace(' ', '_');
   }
}
