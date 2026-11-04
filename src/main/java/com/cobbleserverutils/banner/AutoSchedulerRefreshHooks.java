package com.cobbleserverutils.banner;

import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.Locale;

public final class AutoSchedulerRefreshHooks {
   private AutoSchedulerRefreshHooks() {
   }

   public static void renderAutoSettings(Object var0, int var1, int var2) {
      try {
         int[] var3 = refreshButtonBox(var1, var2);
         Method var4 = findDeclared(BannerEditorHooks.class, "button", 8);
         var4.setAccessible(true);
         var4.invoke(null, var0, var3[0], var3[1], var3[2], var3[3], "REFRESH / REALIGN", -13282185, -1);
      } catch (Throwable var5) {
         System.err.println("[CobbleGacha] Could not render auto refresh button: " + var5);
      }
   }

   public static boolean handleAutoClick(double var0, double var2, int var4, int var5) {
      try {
         int[] var6 = refreshButtonBox(var4, var5);
         if (!inside(var0, var2, var6[0], var6[1], var6[2], var6[3])) {
            return false;
         } else {
            Field var7 = field(BannerEditorHooks.class, "autoSlots");
            Field var8 = field(BannerEditorHooks.class, "autoUpcoming");
            Field var9 = field(BannerEditorHooks.class, "autoDurationMs");
            int var10 = var7.getInt(null);
            int var11 = var8.getInt(null);
            long var12 = var9.getLong(null);
            Method var14 = findDeclared(BannerEditorHooks.class, "sendAction", 1);
            var14.setAccessible(true);
            var14.invoke(null, "AUTOSAVE|" + var10 + "|" + var11 + "|" + var12);
            return true;
         }
      } catch (Throwable var15) {
         System.err.println("[CobbleGacha] Auto refresh click failed: " + var15);
         return false;
      }
   }

   public static synchronized void realign() {
      try {
         Class<AutoRotationHooks> var0 = AutoRotationHooks.class;
         Method var1 = findDeclared(var0, "loadState", 0);
         var1.setAccessible(true);
         var1.invoke(null);
         Field var2 = field(var0, "currentBatch");
         Field var3 = field(var0, "autoActive");
         Field var4 = field(var0, "nextId");
         Field var5 = field(var0, "batchEndEpochMs");
         Field var6 = field(var0, "lastTickMs");
         Field var7 = field(var0, "STATE_LOCK");
         ArrayList var8 = (ArrayList)var2.get(null);
         LinkedHashSet var9 = (LinkedHashSet)var3.get(null);
         Object var10 = var7.get(null);
         synchronized (var10) {
            String var12 = null;
            if (!var8.isEmpty()) {
               var12 = clean((String)var8.get(0));
            }

            if ((var12 == null || var12.isEmpty()) && !var9.isEmpty()) {
               var12 = clean((String)var9.iterator().next());
            }

            if (var12 == null || var12.isEmpty()) {
               var12 = clean((String)var4.get(null));
            }

            for (String var15 : (Iterable<String>)(Iterable<?>)(new ArrayList(var9))) {
               try {
                  BannerTestRuntime.stopBanner(var15);
               } catch (Throwable var18) {
                  System.err.println("[CobbleGacha] Could not stop stale AUTO banner " + var15 + ": " + var18);
               }
            }

            var9.clear();
            var8.clear();
            if (var12 != null && !var12.isEmpty()) {
               var4.set(null, var12);
            }

            var5.setLong(null, 0L);
            var6.setLong(null, 0L);
         }

         AutoRotationHooks.tick();
         System.out
            .println(
               "[CobbleGacha] Auto scheduler realigned immediately: slots="
                  + AutoSchedulerSettings.getActiveSlots()
                  + ", upcoming="
                  + AutoSchedulerSettings.getUpcomingCount()
                  + ", durationMs="
                  + AutoSchedulerSettings.getDurationMs()
            );
      } catch (Throwable var20) {
         System.err.println("[CobbleGacha] Auto scheduler realign failed: " + var20);
         var20.printStackTrace();
      }
   }

   private static int[] refreshButtonBox(int var0, int var1) {
      int var2 = Math.min(680, var0 - 70);
      int var3 = Math.min(440, var1 - 70);
      int var4 = (var0 - var2) / 2;
      int var5 = (var1 - var3) / 2;
      int var6 = Math.min(180, Math.max(120, var2 - 410));
      int var7 = var4 + (var2 - var6) / 2;
      int var8 = var5 + var3 - 40;
      if (var2 < 520) {
         var8 = var5 + var3 - 70;
      }

      return new int[]{var7, var8, var6, 22};
   }

   private static boolean inside(double var0, double var2, int var4, int var5, int var6, int var7) {
      return var0 >= var4 && var0 < var4 + var6 && var2 >= var5 && var2 < var5 + var7;
   }

   private static Field field(Class<?> var0, String var1) throws Exception {
      Field var2 = var0.getDeclaredField(var1);
      var2.setAccessible(true);
      return var2;
   }

   private static Method findDeclared(Class<?> var0, String var1, int var2) throws Exception {
      for (Method var6 : var0.getDeclaredMethods()) {
         if (var6.getName().equals(var1) && var6.getParameterCount() == var2) {
            return var6;
         }
      }

      throw new NoSuchMethodException(var0.getName() + "." + var1 + "/" + var2);
   }

   private static String clean(String var0) {
      return var0 == null ? "" : var0.trim().toLowerCase(Locale.ROOT);
   }
}
