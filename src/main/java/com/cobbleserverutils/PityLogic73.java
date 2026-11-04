package com.cobbleserverutils;

public final class PityLogic73 {
   private PityLogic73() {
   }

   public static int[] roll(int var0, int var1, int var2, int var3, int var4, int var5, double var6, double var8, double var10, double var12, double var14) {
      var3 = Math.max(1, var3);
      var4 = Math.max(1, var4);
      var5 = Math.max(1, var5);
      var0 = safeIncrement(var0);
      var1 = safeIncrement(var1);
      var2 = safeIncrement(var2);
      int var16;
      if (var2 >= var5) {
         var16 = 4;
      } else if (var1 >= var4) {
         var16 = 3;
      } else if (var0 >= var3) {
         var16 = 2;
      } else {
         double var17 = Math.max(0.0, var8);
         double var19 = var17 + Math.max(0.0, var10);
         double var21 = var19 + Math.max(0.0, var12);
         double var23 = var21 + Math.max(0.0, var14);
         var16 = var6 < var17 ? 4 : (var6 < var19 ? 3 : (var6 < var21 ? 2 : (var6 < var23 ? 1 : 0)));
      }

      if (var16 == 2) {
         var0 = 0;
      } else if (var16 == 3) {
         var1 = 0;
      } else if (var16 == 4) {
         var2 = 0;
      }

      return new int[]{var16, var0, var1, var2};
   }

   private static int safeIncrement(int var0) {
      return var0 >= Integer.MAX_VALUE ? Integer.MAX_VALUE : Math.max(0, var0) + 1;
   }
}
