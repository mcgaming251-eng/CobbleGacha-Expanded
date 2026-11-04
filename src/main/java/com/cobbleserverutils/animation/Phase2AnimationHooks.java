package com.cobbleserverutils.animation;

public final class Phase2AnimationHooks {
   private Phase2AnimationHooks() {
   }

   public static long flashDuration(int var0) {
      return switch (var0) {
         case 2 -> 600L;
         case 3 -> 850L;
         case 4 -> 1200L;
         default -> 500L;
      };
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
      if (var1 == 4) {
         renderLegendaryIntro(var0, var2, var3, var5, var6, var7, var8);
      } else if (var1 == 3) {
         renderUltraIntro(var0, var2, var3, var5, var6, var7, var8);
      } else {
         long var9 = flashDuration(var1);
         float var11 = clamp((float)var3 / (float)var9);
         float var12 = 1.0F - var11;
         int var13 = var1 + 1;
         int var14 = 0xFF000000 | var2 & 16777215;
         int var15 = (int)((85 + var13 * 25) * var12);
         fill(var0, var5 + 4, var6 + 32, var5 + 516, var6 + 388, argb(var15, var14));
         int var16 = (int)(235.0F * var12 + 20.0F);
         frame(var0, var5 + 5, var6 + 33, var5 + 515, var6 + 387, 4, argb(var16, var14));
         drawRarityPips(var0, var7, var6 + 50, var13, var14, (int)(235.0F * var12 + 20.0F));
         int var17 = 62 + (int)(150.0F * easeOut(var11));
         int var18 = 35 + (int)(105.0F * easeOut(var11));
         squareRing(var0, var7, var8, var17, Math.max(1, 5 - (int)(var11 * 4.0F)), argb((int)(210.0F * var12), -1));
         squareRing(var0, var7, var8, var18, Math.max(1, 4 - (int)(var11 * 3.0F)), argb((int)(220.0F * var12), var14));
         int var19 = (int)(140.0F * var12);
         fill(var0, var5 + 18, var8 - 2, var5 + 502, var8 + 2, argb(var19, var14));
         fill(var0, var7 - 2, var6 + 48, var7 + 2, var6 + 360, argb(var19, var14));
         if (var1 >= 2) {
            cornerBurst(var0, var5 + 28, var6 + 62, var14, var12, var1);
            cornerBurst(var0, var5 + 492, var6 + 62, var14, var12, var1);
            cornerBurst(var0, var5 + 28, var6 + 340, var14, var12, var1);
            cornerBurst(var0, var5 + 492, var6 + 340, var14, var12, var1);
         }
      }
   }

   private static void renderUltraIntro(net.minecraft.client.gui.GuiGraphics var0, int var1, long var2, int var4, int var5, int var6, int var7) {
      float var8 = clamp((float)var2 / 850.0F);
      int var9 = 0xFF000000 | var1 & 16777215;
      short var10 = -10390;
      byte var11 = -1;
      if (var2 < 170L) {
         float var16 = clamp((float)var2 / 170.0F);
         fill(var0, var4 + 4, var5 + 32, var4 + 516, var5 + 388, argb((int)(160.0F * var16), 0));
         int var17 = 2 + (int)(18.0F * var16);
         fill(var0, var4 + 45, var7 - var17, var4 + 475, var7 + var17, argb((int)(80.0F + 100.0F * var16), var11));
         frame(var0, var4 + 8, var5 + 36, var4 + 512, var5 + 364, 2, argb((int)(120.0F * var16), var9));
      } else {
         float var12 = clamp((float)(var2 - 170L) / 390.0F);
         float var13 = 1.0F - var12;
         fill(var0, var4 + 4, var5 + 32, var4 + 516, var5 + 388, argb((int)(115.0F * var13), var9));
         squareRing(var0, var6, var7, 48 + (int)(205.0F * easeOut(var12)), 4, argb((int)(225.0F * var13), var11));
         squareRing(var0, var6, var7, 30 + (int)(150.0F * easeOut(var12)), 3, argb((int)(230.0F * var13), var10));
         radialBurst(var0, var6, var7, var2, 18, 55, 185, var9, 175);
         radialBurst(var0, var6, var7, var2 + 91L, 12, 35, 130, var11, 125);
         if (var2 > 320L) {
            float var14 = clamp((float)(var2 - 320L) / 190.0F);
            int var15 = (int)(235.0F * var14);
            fill(var0, var6 - 86, var5 + 72, var6 + 86, var5 + 102, argb((int)(150.0F * var14), 724501));
            frame(var0, var6 - 86, var5 + 72, var6 + 86, var5 + 102, 2, argb(var15, var10));
            drawPixelTextCentered(var0, "ULTRA", var6, var5 + 80, 2, argb(var15, var11));
            drawRarityPips(var0, var6, var5 + 115, 4, var9, var15);
         }

         if (var2 > 690L) {
            float var18 = 1.0F - clamp((float)(var2 - 690L) / 160.0F);
            fill(var0, var4 + 4, var5 + 32, var4 + 516, var5 + 388, argb((int)(155.0F * var18), var11));
            frame(var0, var4 + 5, var5 + 33, var4 + 515, var5 + 387, 5, argb((int)(245.0F * var18), var10));
         }
      }
   }

   private static void renderLegendaryIntro(net.minecraft.client.gui.GuiGraphics var0, int var1, long var2, int var4, int var5, int var6, int var7) {
      int var8 = 0xFF000000 | var1 & 16777215;
      short var9 = -11191;
      byte var10 = -1;
      if (var2 < 280L) {
         float var19 = clamp((float)var2 / 280.0F);
         fill(var0, var4 + 4, var5 + 32, var4 + 516, var5 + 388, argb((int)(225.0F * var19), 0));

         for (int var20 = 0; var20 < 18; var20++) {
            long var23 = var2 / 35L + var20 * 97L;
            int var24 = var4 + 32 + (int)(var23 * 67L % 456L);
            int var25 = var5 + 55 + (int)(var23 * 43L % 285L);
            int var17 = (int)(80.0 + 120.0 * ((Math.sin(var23 * 0.6) + 1.0) * 0.5));
            int var18 = var20 % 5 == 0 ? 2 : 1;
            fill(var0, var24 - var18, var25 - var18, var24 + var18 + 1, var25 + var18 + 1, argb(var17, var20 % 3 == 0 ? var9 : var10));
         }

         if (var2 > 170L) {
            float var21 = clamp((float)(var2 - 170L) / 110.0F);
            squareRing(var0, var6, var7, 18 + (int)(35.0F * var21), 2, argb((int)(190.0F * var21), var9));
         }
      } else {
         float var11 = clamp((float)(var2 - 280L) / 420.0F);
         float var12 = 1.0F - var11;
         fill(var0, var4 + 4, var5 + 32, var4 + 516, var5 + 388, argb((int)(120.0F + 50.0F * var12), 328969));
         radialBurst(var0, var6, var7, var2, 26, 42, 245, var8, 220);
         radialBurst(var0, var6, var7, var2 + 77L, 18, 28, 195, var9, 190);
         squareRing(var0, var6, var7, 35 + (int)(225.0F * easeOut(var11)), 5, argb((int)(240.0F * var12), var10));
         squareRing(var0, var6, var7, 20 + (int)(180.0F * easeOut(var11)), 4, argb((int)(245.0F * var12), var9));
         frame(var0, var4 + 5, var5 + 33, var4 + 515, var5 + 387, 5, argb(230, var8));
         frame(var0, var4 + 12, var5 + 40, var4 + 508, var5 + 380, 2, argb(190, var9));
         if (var2 > 560L) {
            float var13 = clamp((float)(var2 - 560L) / 180.0F);
            float var14 = (float)((Math.sin(var2 / 55.0) + 1.0) * 0.5);
            int var15 = (int)(210.0F + 45.0F * var14);
            int var16 = 150 + (int)(20.0F * var13);
            fill(var0, var6 - var16, var5 + 68, var6 + var16, var5 + 112, argb((int)(185.0F * var13), 461071));
            frame(var0, var6 - var16, var5 + 68, var6 + var16, var5 + 112, 3, argb((int)(245.0F * var13), var9));
            drawPixelTextCentered(var0, "LEGENDARY", var6, var5 + 78, 2, argb((int)(255.0F * var13), var10));
            drawRarityPips(var0, var6, var5 + 125, 5, var8, var15);
            crown(var0, var6, var5 + 61, argb((int)(225.0F * var13), var9));
         }

         if (var2 > 930L) {
            float var22 = 1.0F - clamp((float)(var2 - 930L) / 270.0F);
            fill(var0, var4 + 4, var5 + 32, var4 + 516, var5 + 388, argb((int)(220.0F * var22), var10));
            squareRing(var0, var6, var7, 80 + (int)(130.0F * (1.0F - var22)), 6, argb((int)(245.0F * var22), var9));
            frame(var0, var4 + 4, var5 + 32, var4 + 516, var5 + 388, 6, argb((int)(255.0F * var22), var9));
         }
      }
   }

   private static void renderReveal(net.minecraft.client.gui.GuiGraphics var0, int var1, int var2, long var3, int var5, int var6, int var7, int var8, int var9) {
      float var10 = clamp((float)var3 / 1600.0F);
      float var11 = 1.0F - var10;
      int var12 = var1 + 1;
      int var13 = 0xFF000000 | var2 & 16777215;
      short var14 = -11191;
      int var15 = (int)(180.0F * var11);
      if (var15 > 4) {
         frame(var0, var5 + 8, var6 + 36, var5 + 512, var6 + 364, var1 >= 3 ? 3 : 2, argb(var15, var13));
         drawRarityPips(var0, var7, var6 + 49, var12, var13, var15 + 40);
      }

      if (var9 > 1 && var1 >= 2 && var3 < 1200L) {
         float var16 = (float)((Math.sin(var3 / 80.0) + 1.0) * 0.5);
         int var17 = (int)((55.0F + 70.0F * var16) * (1.0F - (float)var3 / 1200.0F));
         frame(var0, var5 + 14, var6 + 42, var5 + 506, var6 + 358, 2, argb(var17, var1 >= 4 ? -1 : var13));
      }

      if (var1 >= 3 && var3 < 1300L) {
         int var24 = var1 == 4 ? 22 : 12;

         for (int var28 = 0; var28 < var24; var28++) {
            long var18 = var3 / 45L + var28 * 31L;
            int var20 = var5 + 30 + (int)(var18 * 73L % 460L);
            int var21 = var6 + 58 + (int)(var18 * 47L % 275L);
            int var22 = (int)(125.0F * (1.0F - (float)var3 / 1300.0F));
            int var23 = var28 % 4 == 0 ? 3 : 2;
            fill(var0, var20 - var23, var21, var20 + var23 + 1, var21 + 1, argb(var22, -1));
            fill(var0, var20, var21 - var23, var20 + 1, var21 + var23 + 1, argb(var22, var1 == 4 && var28 % 3 == 0 ? var14 : var13));
         }
      }

      if (var1 >= 3 && var3 < 1500L) {
         float var25 = clamp((float)var3 / 180.0F);
         float var29 = 1.0F - clamp((float)(var3 - 1050L) / 450.0F);
         int var32 = (int)(235.0F * var25 * var29);
         int var19 = var1 == 4 ? var14 : var13;
         int var33 = var1 == 4 ? 118 : 76;
         fill(var0, var7 - var33, var6 + 53, var7 + var33, var6 + 77, argb((int)(135.0F * var25 * var29), 461328));
         frame(var0, var7 - var33, var6 + 53, var7 + var33, var6 + 77, 2, argb(var32, var19));
         drawPixelTextCentered(var0, var1 == 4 ? "LEGENDARY" : "ULTRA", var7, var6 + 60, 1, argb(var32, -1));
      }

      if (var1 == 3 && var3 < 900L) {
         float var26 = (float)((Math.sin(var3 / 70.0) + 1.0) * 0.5);
         int var30 = (int)(85.0F * var26 * (1.0F - (float)var3 / 900.0F));
         squareRing(var0, var7, var8, 112 + (int)(10.0F * var26), 2, argb(var30, var13));
      }

      if (var1 == 4 && var3 < 1100L) {
         float var27 = (float)((Math.sin(var3 / 58.0) + 1.0) * 0.5);
         int var31 = (int)(115.0F * var27 * (1.0F - (float)var3 / 1100.0F));
         squareRing(var0, var7, var8, 118 + (int)(14.0F * var27), 3, argb(var31, -1));
         squareRing(var0, var7, var8, 136 + (int)(18.0F * (1.0F - var27)), 2, argb(var31, var14));
         crown(var0, var7, var6 + 43, argb(var31 + 70, var14));
      }
   }

   private static void radialBurst(net.minecraft.client.gui.GuiGraphics var0, int var1, int var2, long var3, int var5, int var6, int var7, int var8, int var9) {
      double var10 = var3 / 1500.0;

      for (int var12 = 0; var12 < var5; var12++) {
         double var13 = var10 + var12 * ((Math.PI * 2) / var5);
         int var15 = var1 + (int)(Math.cos(var13) * var6);
         int var16 = var2 + (int)(Math.sin(var13) * var6 * 0.65);
         int var17 = var1 + (int)(Math.cos(var13) * var7);
         int var18 = var2 + (int)(Math.sin(var13) * var7 * 0.65);
         byte var19 = 9;

         for (int var20 = 0; var20 < var19; var20++) {
            float var21 = (float)var20 / var19;
            int var22 = (int)(var15 + (var17 - var15) * var21);
            int var23 = (int)(var16 + (var18 - var16) * var21);
            int var24 = var20 % 3 == 0 ? 2 : 1;
            fill(var0, var22 - var24, var23 - var24, var22 + var24 + 1, var23 + var24 + 1, argb((int)(var9 * (1.0F - var21)), var8));
         }
      }
   }

   private static void crown(net.minecraft.client.gui.GuiGraphics var0, int var1, int var2, int var3) {
      fill(var0, var1 - 18, var2 + 8, var1 + 19, var2 + 11, var3);
      diamond(var0, var1 - 14, var2 + 4, 3, var3);
      diamond(var0, var1, var2, 4, var3);
      diamond(var0, var1 + 14, var2 + 4, 3, var3);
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

   private static void drawPixelTextCentered(net.minecraft.client.gui.GuiGraphics var0, String var1, int var2, int var3, int var4, int var5) {
      int var6 = 4 * var4;
      int var7 = Math.max(0, var1.length() * var6 - var4);
      int var8 = var2 - var7 / 2;

      for (int var9 = 0; var9 < var1.length(); var9++) {
         drawPixelChar(var0, var1.charAt(var9), var8 + var9 * var6, var3, var4, var5);
      }
   }

   private static void drawPixelChar(net.minecraft.client.gui.GuiGraphics var0, char var1, int var2, int var3, int var4, int var5) {
      String[] var6 = pattern(var1);

      for (int var7 = 0; var7 < 5; var7++) {
         String var8 = var6[var7];

         for (int var9 = 0; var9 < 3; var9++) {
            if (var8.charAt(var9) == '1') {
               fill(var0, var2 + var9 * var4, var3 + var7 * var4, var2 + (var9 + 1) * var4, var3 + (var7 + 1) * var4, var5);
            }
         }
      }
   }

   private static String[] pattern(char var0) {
      return switch (var0) {
         case ' ' -> new String[]{"000", "000", "000", "000", "000"};
         case 'A' -> new String[]{"010", "101", "111", "101", "101"};
         case 'D' -> new String[]{"110", "101", "101", "101", "110"};
         case 'E' -> new String[]{"111", "100", "110", "100", "111"};
         case 'G' -> new String[]{"011", "100", "101", "101", "011"};
         case 'L' -> new String[]{"100", "100", "100", "100", "111"};
         case 'N' -> new String[]{"101", "111", "111", "111", "101"};
         case 'R' -> new String[]{"110", "101", "110", "101", "101"};
         case 'T' -> new String[]{"111", "010", "010", "010", "010"};
         case 'U' -> new String[]{"101", "101", "101", "101", "111"};
         case 'Y' -> new String[]{"101", "101", "010", "010", "010"};
         default -> new String[]{"000", "000", "000", "000", "000"};
      };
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
