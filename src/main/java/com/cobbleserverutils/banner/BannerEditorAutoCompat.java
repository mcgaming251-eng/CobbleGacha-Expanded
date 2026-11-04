package com.cobbleserverutils.banner;

import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.Collection;
import java.util.Iterator;
import java.util.Locale;

public final class BannerEditorAutoCompat {
   private BannerEditorAutoCompat() {
   }

   public static void beforeStop(String var0) {
      if (var0 != null && !var0.isBlank()) {
         String var1 = var0.trim().toLowerCase(Locale.ROOT).replace('-', '_').replace(' ', '_');

         try {
            AutoRotationHooks.beforeManualModify(var1);
            Class<AutoRotationHooks> var2 = AutoRotationHooks.class;
            boolean var3 = false;
            Field var4 = var2.getDeclaredField("currentBatch");
            var4.setAccessible(true);
            if (var4.get(null) instanceof Collection var6) {
               var3 |= removeIgnoreCase(var6, var1);
            }

            Field var10 = var2.getDeclaredField("autoActive");
            var10.setAccessible(true);
            if (var10.get(null) instanceof Collection var8) {
               var3 |= removeIgnoreCase(var8, var1);
            }

            if (var3) {
               Method var11 = var2.getDeclaredMethod("saveState");
               var11.setAccessible(true);
               var11.invoke(null);
            }
         } catch (Throwable var9) {
            System.err.println("[CobbleGacha] Editor auto-rotation detach failed for " + var1 + ": " + var9);
         }
      }
   }

   private static boolean removeIgnoreCase(Collection<?> var0, String var1) {
      boolean var2 = false;
      Iterator var3 = var0.iterator();

      while (var3.hasNext()) {
         Object var4 = var3.next();
         if (var4 != null && var1.equalsIgnoreCase(String.valueOf(var4))) {
            var3.remove();
            var2 = true;
         }
      }

      return var2;
   }
}
