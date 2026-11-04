package com.cobbleserverutils.banner;

import java.lang.reflect.Method;
import java.util.concurrent.ThreadLocalRandom;

public final class LegendaryIvHooks {
   private static final ThreadLocal<Integer> PENDING = new ThreadLocal<>();

   private LegendaryIvHooks() {
   }

   public static void prepare() {
      int var0 = ThreadLocalRandom.current().nextInt(100);
      int var1 = var0 < 50 ? 3 : (var0 < 80 ? 4 : (var0 < 95 ? 5 : 6));
      PENDING.set(var1);
   }

   public static void prepareRange(int var0, int var1) {
      var0 = Math.max(0, Math.min(6, var0));
      var1 = Math.max(0, Math.min(6, var1));
      if (var1 < var0) {
         var1 = var0;
      }

      int var2 = var0 == var1 ? var0 : ThreadLocalRandom.current().nextInt(var0, var1 + 1);
      PENDING.set(var2);
   }

   public static void applyPending(Object var0) {
      Integer var1 = PENDING.get();
      if (var1 != null) {
         PENDING.remove();
         if (var0 != null) {
            try {
               Method var2 = null;

               for (Method var6 : var0.getClass().getMethods()) {
                  if (var6.getName().equals("setMinPerfectIVs") && var6.getParameterCount() == 1) {
                     var2 = var6;
                     break;
                  }
               }

               if (var2 == null) {
                  throw new NoSuchMethodException("PokemonProperties.setMinPerfectIVs");
               }

               var2.invoke(var0, var1);
               System.out.println("[CobbleGacha] Applied " + var1 + " guaranteed perfect IVs.");
            } catch (Throwable var7) {
               System.err.println("[CobbleGacha] Could not apply perfect IV setting: " + var7);
            }
         }
      }
   }
}
