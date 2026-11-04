package com.cobbleserverutils.animation;

public final class Phase1AnimationHooks {
   private Phase1AnimationHooks() {
   }

   public static void render(
      net.minecraft.client.gui.GuiGraphics var0, int var1, int var2, int var3, long var4, long var6, long var8, long var10, int var12, int var13, int var14, int var15, int var16
   ) {
      if (var1 == 1) {
         renderCharge(var0, var4 - var6, var12, var13, var14, var15);
      } else if (var1 == 2) {
         renderFlash(var0, var2, var3, var4 - var8, var12, var13, var14, var15);
      } else if (var1 == 3) {
         renderReveal(var0, var2, var3, var4 - var10, var12, var13, var14, var15, var16);
      }
   }

   private static void renderCharge(net.minecraft.client.gui.GuiGraphics var0, long var1, int var3, int var4, int var5, int var6) {
      float var7 = clamp((float)var1 / 1350.0F);
      float var8 = (float)((Math.sin(var1 / 75.0) + 1.0) * 0.5);
      int var9 = -865972;
      byte var10 = -1;
      int var11 = (int)(42.0F + var7 * 42.0F);
      fill(var0, var3 + 4, var4 + 32, var3 + 516, var4 + 52, argb(var11, 0));
      fill(var0, var3 + 4, var4 + 366, var3 + 516, var4 + 388, argb(var11, 0));
      int var12 = (int)(90.0F + var7 * 130.0F + var8 * 25.0F);
      frame(var0, var3 + 7, var4 + 35, var3 + 513, var4 + 365, 2, argb(var12, var9));
      int var13 = (int)(210.0F * var7);
      int var14 = (int)(90.0F + 130.0F * var7);
      fill(var0, var3 + 22, var4 + 55, var3 + 22 + var13, var4 + 58, argb(var14, var9));
      fill(var0, var3 + 498 - var13, var4 + 55, var3 + 498, var4 + 58, argb(var14, var9));
      int var15 = 70 + (int)(18.0F * var7);

      for (int var16 = 0; var16 < 12; var16++) {
         double var17 = var1 / (300.0 - 80.0 * var7) + var16 * (Math.PI / 6);
         int var19 = var5 + (int)(Math.cos(var17) * var15);
         int var20 = var6 + (int)(Math.sin(var17) * var15 * 0.55);
         int var21 = var16 % 3 == 0 ? 3 : 2;
         int var22 = var16 % 2 == 0 ? var9 : var10;
         fill(var0, var19 - var21, var20 - var21, var19 + var21 + 1, var20 + var21 + 1, argb((int)(80.0F + var7 * 150.0F), var22));
      }

      squareRing(var0, var5, var6, 58 + (int)(10.0F * var8), 2, argb((int)(65.0F + var7 * 120.0F), var9));
      if (var7 > 0.45F) {
         squareRing(var0, var5, var6, 78 + (int)(12.0F * var8), 2, argb((int)(50.0F + var7 * 100.0F), var10));
      }

      if (var7 > 0.72F) {
         squareRing(var0, var5, var6, 98 + (int)(16.0F * var8), 2, argb((int)(45.0F + var7 * 90.0F), var9));
      }

      if (var7 > 0.76F) {
         float var23 = (var7 - 0.76F) / 0.24F;
         int var24 = (int)(35.0F + 75.0F * var23 * var8);
         fill(var0, var3 + 8, var4 + 36, var3 + 512, var4 + 39, argb(var24, var10));
         fill(var0, var3 + 8, var4 + 361, var3 + 512, var4 + 364, argb(var24, var10));
      }
   }

   private static void renderFlash(net.minecraft.client.gui.GuiGraphics var0, int var1, int var2, long var3, int var5, int var6, int var7, int var8) {
      float var9 = clamp((float)var3 / 500.0F);
      float var10 = 1.0F - var9;
      int var11 = var1 + 1;
      int var12 = 0xFF000000 | var2 & 16777215;
      int var13 = (int)((85 + var11 * 25) * var10);
      fill(var0, var5 + 4, var6 + 32, var5 + 516, var6 + 388, argb(var13, var12));
      if (var1 >= 3 && var3 < 180L) {
         float var14 = 1.0F - clamp((float)var3 / 180.0F);
         int var15 = (int)((var1 == 4 ? 185 : 120) * var14);
         fill(var0, var5 + 4, var6 + 32, var5 + 516, var6 + 388, argb(var15, -1));
      }

      int var18 = (int)(235.0F * var10 + 20.0F);
      frame(var0, var5 + 5, var6 + 33, var5 + 515, var6 + 387, 4, argb(var18, var12));
      if (var1 >= 3) {
         frame(var0, var5 + 11, var6 + 39, var5 + 509, var6 + 381, 2, argb((int)(190.0F * var10), -1));
      }

      drawRarityPips(var0, var7, var6 + 50, var11, var12, (int)(235.0F * var10 + 20.0F));
      int var19 = 62 + (int)(150.0F * easeOut(var9));
      int var16 = 35 + (int)(105.0F * easeOut(var9));
      squareRing(var0, var7, var8, var19, Math.max(1, 5 - (int)(var9 * 4.0F)), argb((int)(210.0F * var10), -1));
      squareRing(var0, var7, var8, var16, Math.max(1, 4 - (int)(var9 * 3.0F)), argb((int)(220.0F * var10), var12));
      int var17 = (int)(140.0F * var10);
      fill(var0, var5 + 18, var8 - 2, var5 + 502, var8 + 2, argb(var17, var12));
      fill(var0, var7 - 2, var6 + 48, var7 + 2, var6 + 360, argb(var17, var12));
      if (var1 >= 2) {
         cornerBurst(var0, var5 + 28, var6 + 62, var12, var10, var1);
         cornerBurst(var0, var5 + 492, var6 + 62, var12, var10, var1);
         cornerBurst(var0, var5 + 28, var6 + 340, var12, var10, var1);
         cornerBurst(var0, var5 + 492, var6 + 340, var12, var10, var1);
      }
   }

   private static void renderReveal(net.minecraft.client.gui.GuiGraphics var0, int var1, int var2, long var3, int var5, int var6, int var7, int var8, int var9) {
      float var10 = clamp((float)var3 / 1250.0F);
      float var11 = 1.0F - var10;
      int var12 = var1 + 1;
      int var13 = 0xFF000000 | var2 & 16777215;
      int var14 = (int)(170.0F * var11);
      if (var14 > 4) {
         frame(var0, var5 + 8, var6 + 36, var5 + 512, var6 + 364, var1 >= 3 ? 3 : 2, argb(var14, var13));
         drawRarityPips(var0, var7, var6 + 49, var12, var13, var14 + 40);
      }

      if (var9 > 1 && var1 >= 2 && var3 < 1000L) {
         float var15 = (float)((Math.sin(var3 / 80.0) + 1.0) * 0.5);
         int var16 = (int)((55.0F + 65.0F * var15) * (1.0F - (float)var3 / 1000.0F));
         frame(var0, var5 + 14, var6 + 42, var5 + 506, var6 + 358, 2, argb(var16, var1 >= 4 ? -1 : var13));
      }

      if (var1 >= 3 && var3 < 1000L) {
         for (int var22 = 0; var22 < (var1 == 4 ? 14 : 8); var22++) {
            long var24 = var3 / 55L + var22 * 31L;
            int var18 = var5 + 30 + (int)(var24 * 73L % 460L);
            int var19 = var6 + 58 + (int)(var24 * 47L % 275L);
            int var20 = (int)(100.0F * (1.0F - (float)var3 / 1000.0F));
            int var21 = var22 % 4 == 0 ? 3 : 2;
            fill(var0, var18 - var21, var19, var18 + var21 + 1, var19 + 1, argb(var20, -1));
            fill(var0, var18, var19 - var21, var18 + 1, var19 + var21 + 1, argb(var20, var13));
         }
      }

      if (var1 == 4 && var3 < 850L) {
         float var23 = (float)((Math.sin(var3 / 60.0) + 1.0) * 0.5);
         int var25 = (int)(95.0F * var23 * (1.0F - (float)var3 / 850.0F));
         squareRing(var0, var7, var8, 118 + (int)(12.0F * var23), 3, argb(var25, -1));
         squareRing(var0, var7, var8, 132 + (int)(15.0F * (1.0F - var23)), 2, argb(var25, var13));
      }
   }

   private static void drawRarityPips(net.minecraft.client.gui.GuiGraphics var0, int var1, int var2, int var3, int var4, int var5) {
      byte var6 = 16;
      int var7 = var1 - (5 * var6 - 8) / 2;

      for (int var8 = 0; var8 < 5; var8++) {
         int var9 = var7 + var8 * var6;
         int var10 = var8 < var3 ? argb(Math.min(255, var5), var8 == 4 && var3 == 5 ? -1 : var4) : argb(Math.min(90, var5 / 3), -10919827);
         diamond(var0, var9, var2, var8 < var3 ? 4 : 3, var10);
      }
   }

   private static void cornerBurst(net.minecraft.client.gui.GuiGraphics var0, int var1, int var2, int var3, float var4, int var5) {
      int var6 = (int)((80 + var5 * 22) * var4);
      int var7 = 8 + var5 * 3;
      fill(var0, var1 - var7, var2, var1 + var7, var2 + 2, argb(var6, var3));
      fill(var0, var1, var2 - var7, var1 + 2, var2 + var7, argb(var6, -1));
   }

   private static void diamond(net.minecraft.client.gui.GuiGraphics var0, int var1, int var2, int var3, int var4) {
      for (int var5 = -var3; var5 <= var3; var5++) {
         int var6 = var3 - Math.abs(var5);
         fill(var0, var1 - var6, var2 + var5, var1 + var6 + 1, var2 + var5 + 1, var4);
      }
   }

   private static void squareRing(net.minecraft.client.gui.GuiGraphics var0, int var1, int var2, int var3, int var4, int var5) {
      if (var5 >>> 24 != 0 && var3 > 0 && var4 > 0) {
         fill(var0, var1 - var3, var2 - var3, var1 + var3, var2 - var3 + var4, var5);
         fill(var0, var1 - var3, var2 + var3 - var4, var1 + var3, var2 + var3, var5);
         fill(var0, var1 - var3, var2 - var3, var1 - var3 + var4, var2 + var3, var5);
         fill(var0, var1 + var3 - var4, var2 - var3, var1 + var3, var2 + var3, var5);
      }
   }

   private static void frame(net.minecraft.client.gui.GuiGraphics var0, int var1, int var2, int var3, int var4, int var5, int var6) {
      if (var6 >>> 24 != 0 && var5 > 0) {
         fill(var0, var1, var2, var3, var2 + var5, var6);
         fill(var0, var1, var4 - var5, var3, var4, var6);
         fill(var0, var1, var2, var1 + var5, var4, var6);
         fill(var0, var3 - var5, var2, var3, var4, var6);
      }
   }

   private static int argb(int var0, int var1) {
      int var2 = var0 < 0 ? 0 : Math.min(255, var0);
      return var2 << 24 | var1 & 16777215;
   }

   private static void fill(net.minecraft.client.gui.GuiGraphics var0, int var1, int var2, int var3, int var4, int var5) {
      var0.fill(var1, var2, var3, var4, var5);
   }

   private static float clamp(float var0) {
      return var0 < 0.0F ? 0.0F : (var0 > 1.0F ? 1.0F : var0);
   }

   private static float easeOut(float var0) {
      float var1 = 1.0F - clamp(var0);
      return 1.0F - var1 * var1 * var1;
   }
}
