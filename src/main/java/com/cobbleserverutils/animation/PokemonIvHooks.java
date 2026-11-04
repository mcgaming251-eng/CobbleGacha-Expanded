package com.cobbleserverutils.animation;

import java.lang.reflect.Field;
import java.lang.reflect.Method;

public final class PokemonIvHooks {
   private PokemonIvHooks() {
   }

   public static String appendActualIvs(String var0, Object var1) {
      if (var0 != null && var1 != null && !var0.contains("| IVs:")) {
         try {
            Method var2 = findPublicMethod(var1.getClass(), "getIvs", 0);
            if (var2 == null) {
               return var0;
            } else {
               Object var3 = var2.invoke(var1);
               if (var3 == null) {
                  return var0;
               } else {
                  int[] var4 = readSixIvs(var3);
                  return var4 == null ? var0 : var0 + " | IVs: " + var4[0] + "/" + var4[1] + "/" + var4[2] + "/" + var4[3] + "/" + var4[4] + "/" + var4[5];
               }
            }
         } catch (Throwable var5) {
            return var0;
         }
      } else {
         return var0;
      }
   }

   private static int[] readSixIvs(Object var0) throws Exception {
      Class var1 = Class.forName("com.cobblemon.mod.common.api.pokemon.stats.Stats");
      String[] var2 = new String[]{"HP", "ATTACK", "DEFENCE", "SPECIAL_ATTACK", "SPECIAL_DEFENCE", "SPEED"};
      Object[] var3 = new Object[6];

      for (int var4 = 0; var4 < var2.length; var4++) {
         try {
            Field var5 = var1.getField(var2[var4]);
            var3[var4] = var5.get(null);
         } catch (Throwable var10) {
            Field var6 = var1.getField("INSTANCE");
            Object var7 = var6.get(null);
            Method var8 = findPublicMethod(var1, "get" + camel(var2[var4]), 0);
            if (var8 == null) {
               return null;
            }

            var3[var4] = var8.invoke(var7);
         }
      }

      Method var11 = null;

      for (Method var18 : var0.getClass().getMethods()) {
         if ((var18.getName().equals("get") || var18.getName().equals("getValue") || var18.getName().equals("getStat")) && var18.getParameterCount() == 1) {
            Class var9 = var18.getParameterTypes()[0];
            if (var9.isAssignableFrom(var3[0].getClass()) || var9.isInstance(var3[0])) {
               var11 = var18;
               break;
            }
         }
      }

      if (var11 == null) {
         return null;
      } else {
         int[] var13 = new int[6];

         for (int var15 = 0; var15 < 6; var15++) {
            Object var17 = var11.invoke(var0, var3[var15]);
            if (!(var17 instanceof Number)) {
               return null;
            }

            var13[var15] = ((Number)var17).intValue();
         }

         return var13;
      }
   }

   private static Method findPublicMethod(Class<?> var0, String var1, int var2) {
      try {
         for (Method var6 : var0.getMethods()) {
            if (var6.getName().equals(var1) && var6.getParameterCount() == var2) {
               return var6;
            }
         }
      } catch (Throwable var7) {
      }

      return null;
   }

   private static String camel(String var0) {
      StringBuilder var1 = new StringBuilder();
      boolean var2 = true;

      for (char var6 : var0.toCharArray()) {
         if (var6 == '_') {
            var2 = true;
         } else {
            var1.append(var2 ? Character.toUpperCase(var6) : Character.toLowerCase(var6));
            var2 = false;
         }
      }

      return var1.toString();
   }
}
