package com.cobbleserverutils.compat;

import java.lang.reflect.Method;

public final class CobblemonVersionCompat {
   private CobblemonVersionCompat() {
   }

   public static String bucketName(Object var0) {
      if (var0 == null) {
         return "";
      } else {
         try {
            Method var1 = var0.getClass().getMethod("getBucket");
            Object var2 = var1.invoke(var0);
            if (var2 == null) {
               return "";
            } else if (var2 instanceof String var8) {
               return var8;
            } else if (var2 instanceof CharSequence var7) {
               return var7.toString();
            } else {
               try {
                  Method var3 = var2.getClass().getMethod("getName");
                  Object var4 = var3.invoke(var2);
                  return var4 == null ? "" : String.valueOf(var4);
               } catch (ReflectiveOperationException var5) {
                  return String.valueOf(var2);
               }
            }
         } catch (ReflectiveOperationException var6) {
            System.err.println("[CobbleGacha] Could not read Cobblemon spawn bucket: " + var6);
            return "";
         }
      }
   }
}
