package com.cobbleserverutils.banner;

import java.lang.reflect.Method;
import java.util.ArrayList;

public final class UpcomingPortraitHooks {
   private static volatile boolean init;
   private static Method createPokemonStack;
   private static Method drawItem;
   private static boolean loggedFailure;

   private UpcomingPortraitHooks() {
   }

   private static synchronized void ensure() throws Exception {
      if (!init) {
         init = true;
         Class var0 = Class.forName("com.cobbleserverutils.banner.BannerDirectHooks");
         createPokemonStack = var0.getDeclaredMethod("createPokemonStackFromId", String.class);
         createPokemonStack.setAccessible(true);

         for (Method var4 : var0.getDeclaredMethods()) {
            if (var4.getName().equals("drawItem") && var4.getParameterCount() == 4) {
               drawItem = var4;
               drawItem.setAccessible(true);
               break;
            }
         }

         if (drawItem == null) {
            throw new NoSuchMethodException("BannerDirectHooks.drawItem");
         }
      }
   }

   public static void draw(Object var0, String var1, int var2, int var3, int var4, int var5, int var6) {
      if (var0 != null && var1 != null && !var1.isBlank()) {
         try {
            ensure();
            ArrayList var7 = new ArrayList(3);

            for (String var11 : var1.split(",")) {
               String var12 = var11.trim();
               if (!var12.isEmpty()) {
                  var7.add(var12);
                  if (var7.size() >= 3) {
                     break;
                  }
               }
            }

            if (var7.isEmpty()) {
               return;
            }

            int var14 = var7.size() * 16 + (var7.size() - 1) * 5;
            int var15 = var2 + 6 + Math.max(0, (142 - var14) / 2);
            int var16 = var3 + Math.max(8, var5 - 24);

            for (int var17 = 0; var17 < var7.size(); var17++) {
               Object var18 = createPokemonStack.invoke(null, var7.get(var17));
               if (var18 != null) {
                  drawItem.invoke(null, var0, var18, var15 + var17 * 21, var16);
               }
            }
         } catch (Throwable var13) {
            if (!loggedFailure) {
               loggedFailure = true;
               System.err.println("[CobbleBanner] Upcoming rate-up portrait render failed: " + var13);
            }
         }
      }
   }
}
