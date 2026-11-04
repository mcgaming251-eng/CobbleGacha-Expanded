package com.cobbleserverutils.animation;

public final class Phase3AnimationHooks {
   private static final net.minecraft.resources.ResourceLocation PORTAL = net.minecraft.resources.ResourceLocation.fromNamespaceAndPath("cobbleserverutils", "textures/gui/gacha_portal_ring.png");
   private static final int FRAME = 192;
   private static final int FRAMES = 16;
   private static final int TEX_H = 3072;

   private Phase3AnimationHooks() {
   }

   public static long flashDuration(int var0) {
      return switch (var0) {
         case 1 -> 1000L;
         case 2 -> 1250L;
         case 3 -> 1900L;
         case 4 -> 3400L;
         default -> 850L;
      };
   }

   public static void render(
      net.minecraft.client.gui.GuiGraphics var0,
      int var1,
      int var2,
      int var3,
      long var4,
      long var6,
      long var8,
      long var10,
      int var12,
      int var13,
      int var14,
      int var15,
      int var16,
      int var17
   ) {
      if (var1 == 1) {
         renderCharge(var0, var4 - var6, var2, var3, var12, var13, var14, var15);
      } else if (var1 == 2) {
         renderFlash(var0, var4 - var8, var2, var3, var12, var13, var14, var15);
      } else if (var1 == 3) {
         renderReveal(var0, var4 - var10, var2, var3, var12, var13, var14, var15, var16);
      }
   }

   private static int cinematicSquareRadius() {
      return 162;
   }

   private static void rgbCinematicSquare(net.minecraft.client.gui.GuiGraphics var0, int var1, int var2, int var3, long var4, int var6) {
      int var7 = cinematicSquareRadius();
      rgbBorderPulse(var0, var1 - var7, var2 - var7, var1 + var7, var2 + var7, var3, var4, var6);
   }

   private static void renderCharge(net.minecraft.client.gui.GuiGraphics var0, long var1, int var3, int var4, int var5, int var6, int var7, int var8) {
      float var9 = clamp((float)var1 / 1350.0F);
      int var10 = (int)(var1 / 55L % 16L);
      fill(var0, var5 + 4, var6 + 32, var5 + 516, var6 + 292, argb((int)(22.0F + 48.0F * var9), 527128));
      if (var3 >= 4 && var9 > 0.48F) {
         float var11 = easeOut((var9 - 0.48F) / 0.52F);
         radialRays(var0, var7, var8, 20, 104, 150, 1, (int)(105.0F * var11), 16774338, 9431807, var1 / 900.0, false);
      }

      portal(var0, var7, var8, var10);
      int var21 = var3 >= 4 ? 34 : 18;

      for (int var12 = 0; var12 < var21; var12++) {
         long var13 = var1 / 18L + var12 * 73L;
         double var15 = var12 * Math.PI * 2.0 / var21 + var1 / (var3 >= 4 ? 650.0 : 900.0);
         int var17 = 148 - (int)(var13 * 3L % 116L);
         int var18 = var7 + (int)(Math.cos(var15) * var17);
         int var19 = var8 + (int)(Math.sin(var15) * var17);
         int var20 = var12 % 3 == 0 ? 16769133 : ((var12 & 1) == 0 ? 7661567 : 15887080);
         if (var3 >= 4 && var12 % 7 == 0) {
            var20 = 16773808;
         }

         diamond(var0, var18, var19, 1 + (var12 % 4 == 0 ? 1 : 0), argb(95 + (int)(110.0F * var9), var20));
      }

      if (var9 > 0.62F) {
         float var22 = (var9 - 0.62F) / 0.38F;
         int var24 = (int)(165.0F * var22);
         int var14 = 55 - (int)(42.0F * var22);
         fill(var0, var7 - var14 - 90, var8 - 1, var7 - var14, var8 + 1, argb(var24, 10350335));
         fill(var0, var7 + var14, var8 - 1, var7 + var14 + 90, var8 + 1, argb(var24, 16747755));
      }

      if (var3 >= 4 && var9 > 0.48F) {
         float var23 = easeOut((var9 - 0.48F) / 0.52F);
         centeredCoreSquare(var0, var7, var8, var1, var23);
         rgbCinematicSquare(var0, var7, var8, 2, var1, (int)(90.0F + 95.0F * var23));
      }
   }

   private static void renderFlash(net.minecraft.client.gui.GuiGraphics var0, long var1, int var3, int var4, int var5, int var6, int var7, int var8) {
      long var9 = flashDuration(var3);
      float var11 = clamp((float)var1 / (float)var9);
      int var12 = (int)(var1 / (var3 >= 4 ? 25L : 34L) % 16L);
      int var13 = var4 & 16777215;
      float var14 = easeOut(Math.min(1.0F, var11 * 2.2F));
      int var15 = 7 + (int)(26.0F * var14);
      int var16 = 58 + (int)(18.0F * var14);
      fill(var0, var7 - var15, var8 - var16, var7 + var15, var8 + var16, argb((int)(72.0F * (1.0F - var11) + 20.0F), var13));
      fill(var0, var7 - 2, var8 - var16 - 8, var7 + 2, var8 + var16 + 8, argb((int)(150.0F * (1.0F - var11) + 20.0F), 16775130));
      int var17 = var3 >= 4 ? 48 : (var3 >= 3 ? 24 : 16);
      int var18 = var3 >= 4 ? 100 : 88;
      int var19 = var3 >= 4 ? 178 : (var3 >= 3 ? 142 : 118);
      int var20 = (int)((var3 >= 4 ? 205 : 150) * (1.0F - var11 * 0.82F));
      radialRays(var0, var7, var8, var17, var18, var19, 1, var20, var13, 16777215, var1 / (var3 >= 4 ? 2200.0 : 3200.0), true);
      radialRays(
         var0,
         var7,
         var8,
         8,
         var3 >= 4 ? 92 : 82,
         var3 >= 4 ? 190 : 150,
         var3 >= 4 ? 3 : 2,
         (int)((var3 >= 4 ? 220 : 180) * (1.0F - var11 * 0.72F)),
         16774338,
         var13,
         Math.PI / 8,
         false
      );
      portal(var0, var7, var8, var12);
      int var21 = var3 >= 4 ? 5 : 3;

      for (int var22 = 0; var22 < var21; var22++) {
         float var23 = var3 >= 4 ? var22 * 0.08F : var22 * 0.12F;
         float var24 = clamp(var11 * (var3 >= 4 ? 1.55F : 1.35F) - var23);
         int var25 = 28 + (int)(var24 * (58 + var22 * (var3 >= 4 ? 12 : 20)));
         int var26 = (int)((var3 >= 4 ? 210 : 200) * (1.0F - var24));
         int var27;
         if (var3 >= 4) {
            var27 = switch (var22 % 4) {
               case 0 -> 16774338;
               case 1 -> var13;
               case 2 -> 9431807;
               default -> 16749032;
            };
         } else {
            var27 = var22 == 1 ? var13 : 16774338;
         }

         squareRing(var0, var7, var8, var25, 1 + (var3 >= 3 ? 1 : 0), argb(var26, var27));
      }

      if (var3 >= 4) {
         centeredCoreSquare(var0, var7, var8, var1, 1.0F - var11 * 0.35F);
         renderUltraFlash(var0, var1, var11, var13, var5, var6, var7, var8);
      }

      float var28 = 1.0F - clamp((float)var1 / (var3 >= 3 ? 520.0F : 330.0F));
      var28 *= var28;
      int var30 = (int)(205.0F * var28);
      if (var30 > 0) {
         fill(var0, var5 + 4, var6 + 32, var5 + 516, var6 + 292, argb(var30, 16777215));
      }
   }

   private static void renderUltraFlash(net.minecraft.client.gui.GuiGraphics var0, long var1, float var3, int var4, int var5, int var6, int var7, int var8) {
      float var9 = pulseAt(var1, 620L, 260L);
      float var10 = pulseAt(var1, 1450L, 360L);
      if (var9 > 0.0F) {
         fill(var0, var5 + 4, var6 + 32, var5 + 516, var6 + 292, argb((int)(82.0F * var9), 16765803));
      }

      if (var10 > 0.0F) {
         fill(var0, var5 + 4, var6 + 32, var5 + 516, var6 + 292, argb((int)(72.0F * var10), 12185599));
      }

      rgbCinematicSquare(var0, var7, var8, 2, var1, (int)(205.0F * (1.0F - var3 * 0.42F)));

      for (int var11 = 0; var11 < 28; var11++) {
         double var12 = var11 * Math.PI * 2.0 / 28.0 + var1 / 310.0 * (var11 % 2 == 0 ? 1 : -1);
         int var14 = 76 + var11 % 3 * 18 + (int)(10.0 * Math.sin(var1 / 140.0 + var11));
         int var15 = var7 + (int)(Math.cos(var12) * var14);
         int var16 = var8 + (int)(Math.sin(var12) * var14);
         int var17 = var11 % 4 == 0 ? 16766827 : (var11 % 4 == 1 ? 9300991 : (var11 % 4 == 2 ? 16749032 : 16777215));
         diamond(var0, var15, var16, 1 + (var11 % 7 == 0 ? 2 : 0), argb((int)(190.0F * (1.0F - var3 * 0.65F)), var17));
      }

      if (var1 > 1900L) {
         float var18 = clamp(((float)var1 - 1900.0F) / 1150.0F);

         for (int var19 = 0; var19 < 3; var19++) {
            float var13 = clamp(var18 - var19 * 0.17F);
            int var21 = 88 + (int)(var13 * (60 + var19 * 18));
            squareRing(var0, var7, var8, var21, 2, argb((int)(150.0F * (1.0F - var13)), var19 == 1 ? 16777215 : 16766827));
         }

         int var20 = (int)(125.0F * (1.0F - var18));
         radialRays(var0, var7, var8, 24, 104, 174, 1, var20, 16766827, 16777215, 0.0, false);
      }
   }

   private static void renderReveal(net.minecraft.client.gui.GuiGraphics var0, long var1, int var3, int var4, int var5, int var6, int var7, int var8, int var9) {
      float var10 = clamp((float)var1 / (var3 >= 4 ? 1150.0F : 720.0F));
      int var11 = var4 & 16777215;
      int var12 = var3 >= 4 ? 52 : (var3 >= 3 ? 28 : 20);

      for (int var13 = 0; var13 < var12; var13++) {
         double var14 = var13 * Math.PI * 2.0 / var12 + var13 * 0.17 + (var3 >= 4 ? var1 / 1500.0 : 0.0);
         int var16 = 70 + (int)(var10 * (78 + var13 % 4 * 12 + (var3 >= 4 ? 28 : 0)));
         int var17 = var7 + (int)(Math.cos(var14) * var16);
         int var18 = var8 + (int)(Math.sin(var14) * var16);
         int var19 = (int)((var3 >= 4 ? 225 : 195) * (1.0F - var10));
         int var20 = var13 % 3 == 0 ? 16766827 : ((var13 & 1) == 0 ? 8644863 : 16288238);
         if (var13 % 5 == 0) {
            var20 = var11;
         }

         if (var3 >= 4 && var13 % 11 == 0) {
            var20 = 16777215;
         }

         diamond(var0, var17, var18, 1 + (var13 % 6 == 0 ? 1 : 0) + (var3 >= 4 && var13 % 13 == 0 ? 1 : 0), argb(var19, var20));
      }

      if (var3 >= 3 && var1 < 850L) {
         float var21 = 1.0F - clamp((float)var1 / 850.0F);
         radialRays(
            var0,
            var7,
            var8,
            var3 >= 4 ? 32 : 20,
            var3 >= 4 ? 102 : 88,
            var3 >= 4 ? 176 : 142,
            1 + (var3 >= 4 ? 1 : 0),
            (int)(115.0F * var21),
            var11,
            16777215,
            0.0,
            false
         );
      }

      if (var3 >= 4) {
         renderUltraReveal(var0, var1, var10, var11, var5, var6, var7, var8);
      }
   }

   private static void renderUltraReveal(net.minecraft.client.gui.GuiGraphics var0, long var1, float var3, int var4, int var5, int var6, int var7, int var8) {
      float var9 = 1.0F - clamp((float)var1 / 1550.0F);
      rgbCinematicSquare(var0, var7, var8, 2, var1, (int)(175.0F * var9));
      int[][] var10 = new int[][]{{var5 + 32, var6 + 58}, {var5 + 488, var6 + 58}, {var5 + 32, var6 + 268}, {var5 + 488, var6 + 268}};

      for (int var11 = 0; var11 < var10.length; var11++) {
         int var12 = var10[var11][0];
         int var13 = var10[var11][1];
         int var14 = 10 + (int)(18.0F * var9) + var11 % 2 * 5;
         line(var0, var12 - var14, var13, var12 + var14, var13, 1, argb((int)(115.0F * var9), var11 % 2 == 0 ? 16774338 : 9366271));
         line(var0, var12, var13 - var14, var12, var13 + var14, 1, argb((int)(115.0F * var9), var11 % 2 == 0 ? 16777215 : 16749032));
         diamond(var0, var12, var13, 2, argb((int)(180.0F * var9), 16777215));
      }

      for (int var15 = 0; var15 < 3; var15++) {
         float var17 = clamp(var3 * 1.15F - var15 * 0.13F);
         int var19 = 84 + (int)(var17 * (58 + var15 * 18));
         int var21 = (int)(135.0F * (1.0F - var17));
         squareRing(var0, var7, var8, var19, 1 + (var15 == 0 ? 1 : 0), argb(var21, var15 % 2 == 0 ? 16766827 : 12447743));
      }

      radialRays(var0, var7, var8, 16, 104, 170, 1, (int)(80.0F * var9), 16766827, 12447743, Math.PI / 16, false);

      for (int var16 = 0; var16 < 16; var16++) {
         int var18 = var6 + 42 + (int)((var16 * 31 + var1 / 12L) % 236L);
         int var20 = 5 + var16 % 4 * 3;
         int var22 = var16 % 3 == 0 ? 16777215 : (var16 % 2 == 0 ? 16766827 : 10218239);
         fill(var0, var5 + 18 + var16 % 3 * 7, var18, var5 + 20 + var16 % 3 * 7, var18 + var20, argb((int)(120.0F * var9), var22));
         fill(var0, var5 + 500 - var16 % 3 * 7, var18, var5 + 502 - var16 % 3 * 7, var18 + var20, argb((int)(120.0F * var9), var22));
      }
   }

   private static void centeredCoreSquare(net.minecraft.client.gui.GuiGraphics var0, int var1, int var2, long var3, float var5) {
      var5 = clamp(var5);
      float var6 = 0.5F + 0.5F * (float)Math.sin(var3 / 105.0);
      int var7 = 48 + (int)(3.0F * var6);
      int var8 = (int)((115.0F + 55.0F * var6) * var5);
      squareRing(var0, var1, var2, var7, 2, argb(var8, 16769147));
      squareRing(var0, var1, var2, var7 - 6, 1, argb((int)(var8 * 0.5F), 16775124));
      diamond(var0, var1, var2, 2, argb((int)(130.0F * var5), 16777215));
   }

   private static void rgbBorderPulse(net.minecraft.client.gui.GuiGraphics var0, int var1, int var2, int var3, int var4, int var5, long var6, int var8) {
      if (var8 > 0) {
         panelBorder(var0, var1, var2, var3, var4, 1, argb(Math.min(96, var8 / 2), 5004152));
         int var9 = var3 - var1;
         int var10 = var4 - var2;
         int var11 = 2 * var9 + 2 * var10;
         if (var11 > 0) {
            int var12 = Math.floorMod((int)(var6 / 5L), var11);
            byte var13 = 84;
            byte var14 = 4;

            for (int var15 = 0; var15 < var13; var15++) {
               int var16 = Math.floorMod(var12 - var15 * var14, var11);
               float var17 = 1.0F - (float)var15 / var13;
               int var18 = (int)(var8 * var17 * var17);
               int var19 = rainbow((int)(var6 / 7L + var15 * 5L & 255L));
               borderDot(var0, var1, var2, var3, var4, var5, var16, var19, var18);
            }

            int var21 = Math.floorMod(var12 + var11 / 2, var11);

            for (int var22 = 0; var22 < 42; var22++) {
               int var23 = Math.floorMod(var21 - var22 * 5, var11);
               float var24 = 1.0F - var22 / 42.0F;
               int var25 = (int)(var8 * 0.62F * var24 * var24);
               int var20 = rainbow((int)(var6 / 7L + 128L + var22 * 6L & 255L));
               borderDot(var0, var1, var2, var3, var4, var5, var23, var20, var25);
            }
         }
      }
   }

   private static void borderDot(net.minecraft.client.gui.GuiGraphics var0, int var1, int var2, int var3, int var4, int var5, int var6, int var7, int var8) {
      if (var8 > 0) {
         int var9 = var3 - var1;
         int var10 = var4 - var2;
         int var11;
         int var12;
         if (var6 < var9) {
            var11 = var1 + var6;
            var12 = var2;
         } else if ((var6 = var6 - var9) < var10) {
            var11 = var3 - var5;
            var12 = var2 + var6;
         } else if ((var6 = var6 - var10) < var9) {
            var11 = var3 - var6 - var5;
            var12 = var4 - var5;
         } else {
            var6 -= var9;
            var11 = var1;
            var12 = var4 - var6 - var5;
         }

         fill(var0, var11, var12, var11 + var5 + 2, var12 + var5 + 2, argb(var8, var7));
      }
   }

   private static int rainbow(int var0) {
      var0 = Math.floorMod(var0, 256);
      if (var0 < 43) {
         int var7 = var0 * 6;
         return 0xFF0000 | var7 << 8;
      } else if (var0 < 85) {
         int var6 = (var0 - 43) * 6;
         return 255 - var6 << 16 | 0xFF00;
      } else if (var0 < 128) {
         int var5 = (var0 - 85) * 6;
         return 0xFF00 | var5;
      } else if (var0 < 170) {
         int var4 = (var0 - 128) * 6;
         return 255 - var4 << 8 | 0xFF;
      } else if (var0 < 213) {
         int var3 = (var0 - 170) * 6;
         return var3 << 16 | 0xFF;
      } else {
         int var1 = (var0 - 213) * 6;
         return 0xFF0000 | 255 - Math.min(255, var1);
      }
   }

   private static void radialRays(
      net.minecraft.client.gui.GuiGraphics var0, int var1, int var2, int var3, int var4, int var5, int var6, int var7, int var8, int var9, double var10, boolean var12
   ) {
      if (var7 > 0 && var3 > 0) {
         for (int var13 = 0; var13 < var3; var13++) {
            double var14 = var10 + var13 * Math.PI * 2.0 / var3;
            int var16 = var5;
            if (var12) {
               var16 = var5 - var13 % 4 * 7;
            }

            int var17 = var1 + (int)Math.round(Math.cos(var14) * var4);
            int var18 = var2 + (int)Math.round(Math.sin(var14) * var4);
            int var19 = var1 + (int)Math.round(Math.cos(var14) * var16);
            int var20 = var2 + (int)Math.round(Math.sin(var14) * var16);
            int var21 = (var13 & 1) == 0 ? var8 : var9;
            line(var0, var17, var18, var19, var20, var6, argb(var7, var21));
         }
      }
   }

   private static float pulseAt(long var0, long var2, long var4) {
      long var6 = Math.abs(var0 - var2);
      if (var6 >= var4) {
         return 0.0F;
      } else {
         float var8 = 1.0F - (float)var6 / (float)var4;
         return var8 * var8;
      }
   }

   private static void portal(net.minecraft.client.gui.GuiGraphics var0, int var1, int var2, int var3) {
      int var4 = Math.floorMod(var3, 16);
      var0.blit(PORTAL, var1 - 96, var2 - 96, 0.0F, var4 * 192, 192, 192, 192, 3072);
   }

   private static void panelBorder(net.minecraft.client.gui.GuiGraphics var0, int var1, int var2, int var3, int var4, int var5, int var6) {
      fill(var0, var1, var2, var3, var2 + var5, var6);
      fill(var0, var1, var4 - var5, var3, var4, var6);
      fill(var0, var1, var2, var1 + var5, var4, var6);
      fill(var0, var3 - var5, var2, var3, var4, var6);
   }

   private static void squareRing(net.minecraft.client.gui.GuiGraphics var0, int var1, int var2, int var3, int var4, int var5) {
      fill(var0, var1 - var3, var2 - var3, var1 + var3, var2 - var3 + var4, var5);
      fill(var0, var1 - var3, var2 + var3 - var4, var1 + var3, var2 + var3, var5);
      fill(var0, var1 - var3, var2 - var3, var1 - var3 + var4, var2 + var3, var5);
      fill(var0, var1 + var3 - var4, var2 - var3, var1 + var3, var2 + var3, var5);
   }

   private static void diamond(net.minecraft.client.gui.GuiGraphics var0, int var1, int var2, int var3, int var4) {
      for (int var5 = -var3; var5 <= var3; var5++) {
         int var6 = var3 - Math.abs(var5);
         fill(var0, var1 - var6, var2 + var5, var1 + var6 + 1, var2 + var5 + 1, var4);
      }
   }

   private static void line(net.minecraft.client.gui.GuiGraphics var0, int var1, int var2, int var3, int var4, int var5, int var6) {
      int var7 = Math.abs(var3 - var1);
      int var8 = var1 < var3 ? 1 : -1;
      int var9 = -Math.abs(var4 - var2);
      int var10 = var2 < var4 ? 1 : -1;
      int var11 = var7 + var9;

      while (true) {
         int var12 = Math.max(1, var5);
         fill(var0, var1 - var12 / 2, var2 - var12 / 2, var1 - var12 / 2 + var12, var2 - var12 / 2 + var12, var6);
         if (var1 == var3 && var2 == var4) {
            return;
         }

         int var13 = 2 * var11;
         if (var13 >= var9) {
            var11 += var9;
            var1 += var8;
         }

         if (var13 <= var7) {
            var11 += var7;
            var2 += var10;
         }
      }
   }

   private static void fill(net.minecraft.client.gui.GuiGraphics var0, int var1, int var2, int var3, int var4, int var5) {
      if (var3 > var1 && var4 > var2) {
         var0.fill(var1, var2, var3, var4, var5);
      }
   }

   private static int argb(int var0, int var1) {
      return Math.max(0, Math.min(255, var0)) << 24 | var1 & 16777215;
   }

   private static float clamp(float var0) {
      return Math.max(0.0F, Math.min(1.0F, var0));
   }

   private static float easeOut(float var0) {
      var0 = clamp(var0);
      float var1 = 1.0F - var0;
      return 1.0F - var1 * var1 * var1;
   }
}
