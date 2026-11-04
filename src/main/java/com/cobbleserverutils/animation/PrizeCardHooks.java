package com.cobbleserverutils.animation;

import com.cobbleserverutils.client.PokemonCardArt;
import com.cobbleserverutils.compat.FittedPokemonPreview;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.Locale;
public final class PrizeCardHooks {
   private PrizeCardHooks() {
   }

   public static void render(Object var0, net.minecraft.client.gui.GuiGraphics var1, int var2, int var3, float var4) {
      var4 = clamp(var4);
      short var5 = 304;
      short var6 = 200;
      int var7 = var2 - var5 / 2;
      int var9 = var7 + var5;
      int var10 = var3 + var6;
      String var11 = stringField(var0, "revealDesc", "Unknown Pokémon");
      int var12 = tierRgb(var0, 16766827);
      String var13 = tierName(var0);
      net.minecraft.client.gui.Font var14 = (net.minecraft.client.gui.Font)objectField(var0, "font");
      if (var14 != null) {
         PokemonCardSupport.Parsed var15 = PokemonCardSupport.parse(var11);
         long var16 = System.currentTimeMillis();
         float var18 = 0.86F + 0.14F * (float)Math.sin(var16 / 240.0);
         int var19 = withAlpha(var12, 0.15F * var4 * var18);
         int var20 = withAlpha(790817, 0.96F * var4);
         int var21 = withAlpha(blend(1055283, var12, 0.14F), 0.96F * var4);
         int var22 = withAlpha(blend(13018458, var12, 0.34F), 0.96F * var4);
         int var23 = withAlpha(blend(16777215, var12, 0.42F), 0.42F * var4);
         int var24 = withAlpha(16777215, var4);
         int var25 = withAlpha(15914890, var4);
         softGlow(var1, var7 - 4, var3 - 4, var5 + 8, var6 + 8, var19);
         gradient(var1, var7, var3, var9, var10, var20, var21);
         border(var1, var7, var3, var9, var10, 2, var22);
         border(var1, var7 + 4, var3 + 4, var9 - 4, var10 - 4, 1, var23);
         int var26 = var3 + 26;
         gradient(
            var1,
            var7 + 2,
            var3 + 2,
            var9 - 2,
            var26,
            withAlpha(blend(2826555, var12, 0.2F), 0.92F * var4),
            withAlpha(blend(1448488, var12, 0.08F), 0.92F * var4)
         );
         String var10002 = var13 + "  •  PULL RESULT";
         int var10004 = var3 + 8;
         PokemonCardArt.backdrop(var1, var15, var13, var2 - 152, var3, 304, 200, var4, System.currentTimeMillis());
         drawCentered(var1, var14, var10002, var2, var10004, var25);
         int var27 = var7 + 54;
         int var28 = var3 + 34;
         int var29 = var9 - 54;
         int var30 = var3 + 124;
         FittedPokemonPreview.windowBackground(
            var1, var27, var28, var29, var30, withAlpha(659490, 0.98F * var4), withAlpha(blend(1318453, var12, 0.1F), 0.98F * var4), var15
         );
         FittedPokemonPreview.windowBorder(var1, var27, var28, var29, var30, 1, withAlpha(blend(16777215, var12, 0.44F), 0.62F * var4), var15);
         int var31 = (var27 + var29) / 2;
         int var32 = (var28 + var30) / 2;
         renderPreviewStand(var1, var31, var32, var12, var4, var16, var15);
         drawCentered(var1, var14, elide(var15.displayName(), 30), var2, var3 + 132, var24);
         int var33 = var3 + 148;
         int var34 = var10 - 10;
         gradient(var1, var7 + 28, var33, var9 - 28, var34, withAlpha(988455, 0.95F * var4), withAlpha(blend(1317421, var12, 0.1F), 0.95F * var4));
         border(var1, var7 + 28, var33, var9 - 28, var34, 1, withAlpha(blend(16777215, var12, 0.25F), 0.55F * var4));
         if (var15.pokemon()) {
            drawIvGrid(var1, var14, var7 + 40, var33 + 4, var9 - 40, var15.ivs(), var4);
         } else {
            drawCentered(
               var1, var14, var15.itemCount() > 1 ? "ITEM REWARD  •  x" + var15.itemCount() : "ITEM REWARD", var2, var33 + 9, withAlpha(11122904, var4)
            );
         }
      }
   }

   private static void renderPreviewStand(net.minecraft.client.gui.GuiGraphics var0, int var1, int var2, int var3, float var4, long var5, PokemonCardSupport.Parsed var7) {
      for (int var8 = 0; var8 < 12; var8++) {
         double var9 = var5 / 1100.0 + var8 * Math.PI * 2.0 / 12.0;
         int var11 = var1 + (int)Math.round(Math.cos(var9) * 50.0);
         int var12 = var2 + (int)Math.round(Math.sin(var9) * 25.0);
         int var13 = var1 + (int)Math.round(Math.cos(var9) * 76.0);
         int var14 = var2 + (int)Math.round(Math.sin(var9) * 36.0);
         line(var0, var11, var12, var13, var14, 1, withAlpha(var8 % 2 == 0 ? 9431807 : 16767370, 0.22F * var4));
      }

      fill(var0, var1 - 54, var2 + 33, var1 + 54, var2 + 37, withAlpha(329743, 0.88F * var4));
      fill(var0, var1 - 45, var2 + 28, var1 + 45, var2 + 33, withAlpha(blend(1123130, var3, 0.14F), 0.92F * var4));
      border(var0, var1 - 45, var2 + 28, var1 + 45, var2 + 33, 1, withAlpha(blend(16777215, var3, 0.2F), 0.5F * var4));
      byte var15 = 42;

      for (int var16 = 0; var16 < 18; var16++) {
         double var10 = var5 / 900.0 + var16 * Math.PI * 2.0 / 18.0;
         int var18 = var1 + (int)Math.round(Math.cos(var10) * var15);
         int var19 = var2 + (int)Math.round(Math.sin(var10) * 15.0);
         int var20 = var16 % 3 == 0 ? 9431807 : (var16 % 3 == 1 ? 16767370 : 16288238);
         fill(var0, var18 - 1, var19 - 1, var18 + 1, var19 + 1, withAlpha(var20, 0.68F * var4));
      }

      boolean var17;
      if (var7 != null && var7.pokemon()) {
         var17 = FittedPokemonPreview.draw(var0, var7, var1, var2 - 3, 74, var5, 0);
      } else {
         var17 = var7 != null && PokemonCardSupport.drawItemPreview(var0, var7.itemStack(), var1, var2 - 2, 4);
      }

      if (!var17) {
         drawToken(var0, var1, var2 + 2, var3, var4, var5, var7 != null && var7.pokemon());
      }

      fill(var0, var1 - 38, var2 + 40, var1 + 38, var2 + 41, withAlpha(var3, 0.46F * var4));
   }

   private static void drawIvGrid(net.minecraft.client.gui.GuiGraphics var0, net.minecraft.client.gui.Font var1, int var2, int var3, int var4, int[] var5, float var6) {
      if (var5 != null && var5.length >= 6) {
         int var7 = (var2 + var4) / 2;
         int var8 = withAlpha(12570862, var6);
         drawLeft(var0, var1, "HP  " + var5[0], var2, var3, var8);
         drawLeft(var0, var1, "ATK " + var5[1], var7 + 6, var3, var8);
         drawLeft(var0, var1, "DEF " + var5[2], var2, var3 + 9, var8);
         drawLeft(var0, var1, "SpA " + var5[3], var7 + 6, var3 + 9, var8);
         drawLeft(var0, var1, "SpD " + var5[4], var2, var3 + 18, var8);
         drawLeft(var0, var1, "Spe " + var5[5], var7 + 6, var3 + 18, var8);
      } else {
         drawCentered(var0, var1, "IVs unavailable", (var2 + var4) / 2, var3 + 8, withAlpha(8884904, var6));
      }
   }

   private static void drawToken(net.minecraft.client.gui.GuiGraphics var0, int var1, int var2, int var3, float var4, long var5, boolean var7) {
      float var8 = (float)Math.sin(var5 / 380.0) * 3.0F;
      int var9 = Math.round(var8);
      softGlow(var0, var1 - 21 + var9, var2 - 19, 42, 42, withAlpha(var3, 0.14F * var4));
      if (var7) {
         fill(var0, var1 - 18 + var9, var2 - 12, var1 + 18 + var9, var2 + 14, withAlpha(15790842, var4));
         fill(var0, var1 - 18 + var9, var2 - 12, var1 + 18 + var9, var2 + 1, withAlpha(14173527, var4));
         fill(var0, var1 - 18 + var9, var2 - 1, var1 + 18 + var9, var2 + 2, withAlpha(1447709, var4));
         fill(var0, var1 - 5 + var9, var2 - 5, var1 + 5 + var9, var2 + 5, withAlpha(1974312, var4));
         fill(var0, var1 - 3 + var9, var2 - 3, var1 + 3 + var9, var2 + 3, withAlpha(14080999, var4));
      } else {
         fill(var0, var1 - 16, var2 - 16, var1 + 16, var2 + 16, withAlpha(1317415, var4));
         border(var0, var1 - 16, var2 - 16, var1 + 16, var2 + 16, 2, withAlpha(var3, var4));
      }
   }

   private static String tierName(Object var0) {
      try {
         Object var1 = objectField(var0, "revealTier");
         if (var1 == null) {
            return "REWARD";
         } else {
            String var2 = String.valueOf(var1.getClass().getMethod("name").invoke(var1)).toUpperCase(Locale.ROOT);

            return switch (var2) {
               case "COMUM", "COMMON" -> "COMMON";
               case "RARO", "RARE" -> "RARE";
               case "EPICO", "EPIC" -> "EPIC";
               case "ULTRA" -> "ULTRA";
               case "LENDARIO", "LEGENDARY" -> "LEGENDARY";
               default -> var2.replace('_', ' ');
            };
         }
      } catch (Throwable var5) {
         return "REWARD";
      }
   }

   private static int tierRgb(Object var0, int var1) {
      try {
         Object var2 = objectField(var0, "revealTier");
         if (var2 == null) {
            return var1;
         } else {
            Method var3 = var2.getClass().getMethod("getRgb");
            return ((Number)var3.invoke(var2)).intValue() & 16777215;
         }
      } catch (Throwable var4) {
         return var1;
      }
   }

   private static String stringField(Object var0, String var1, String var2) {
      Object var3 = objectField(var0, var1);
      return var3 == null ? var2 : String.valueOf(var3);
   }

   private static Object objectField(Object var0, String var1) {
      if (var0 == null) {
         return null;
      } else {
         for (Class var2 = var0.getClass(); var2 != null; var2 = var2.getSuperclass()) {
            try {
               Field var3 = var2.getDeclaredField(var1);
               var3.setAccessible(true);
               return var3.get(var0);
            } catch (Throwable var4) {
            }
         }

         return null;
      }
   }

   private static void drawCentered(net.minecraft.client.gui.GuiGraphics var0, net.minecraft.client.gui.Font var1, String var2, int var3, int var4, int var5) {
      var0.drawCenteredString(var1, net.minecraft.network.chat.Component.literal(var2), var3, var4, var5);
   }

   private static void drawLeft(net.minecraft.client.gui.GuiGraphics var0, net.minecraft.client.gui.Font var1, String var2, int var3, int var4, int var5) {
      var0.drawString(var1, net.minecraft.network.chat.Component.literal(var2), var3, var4, var5, false);
   }

   private static void gradient(net.minecraft.client.gui.GuiGraphics var0, int var1, int var2, int var3, int var4, int var5, int var6) {
      var0.fillGradient(var1, var2, var3, var4, var5, var6);
   }

   private static void softGlow(net.minecraft.client.gui.GuiGraphics var0, int var1, int var2, int var3, int var4, int var5) {
      for (int var6 = 1; var6 <= 4; var6++) {
         var0.fill(var1 - var6, var2 - var6, var1 + var3 + var6, var2 + var4 + var6, var5);
      }
   }

   private static void border(net.minecraft.client.gui.GuiGraphics var0, int var1, int var2, int var3, int var4, int var5, int var6) {
      fill(var0, var1, var2, var3, var2 + var5, var6);
      fill(var0, var1, var4 - var5, var3, var4, var6);
      fill(var0, var1, var2, var1 + var5, var4, var6);
      fill(var0, var3 - var5, var2, var3, var4, var6);
   }

   private static void fill(net.minecraft.client.gui.GuiGraphics var0, int var1, int var2, int var3, int var4, int var5) {
      if (var3 > var1 && var4 > var2) {
         var0.fill(var1, var2, var3, var4, var5);
      }
   }

   private static void line(net.minecraft.client.gui.GuiGraphics var0, int var1, int var2, int var3, int var4, int var5, int var6) {
      int var7 = Math.abs(var3 - var1);
      int var8 = var1 < var3 ? 1 : -1;
      int var9 = -Math.abs(var4 - var2);
      int var10 = var2 < var4 ? 1 : -1;
      int var11 = var7 + var9;

      while (true) {
         fill(var0, var1 - var5 / 2, var2 - var5 / 2, var1 - var5 / 2 + Math.max(1, var5), var2 - var5 / 2 + Math.max(1, var5), var6);
         if (var1 == var3 && var2 == var4) {
            return;
         }

         int var12 = 2 * var11;
         if (var12 >= var9) {
            var11 += var9;
            var1 += var8;
         }

         if (var12 <= var7) {
            var11 += var7;
            var2 += var10;
         }
      }
   }

   private static int withAlpha(int var0, float var1) {
      int var2 = (int)(255.0F * clamp(var1));
      return var2 << 24 | var0 & 16777215;
   }

   private static int blend(int var0, int var1, float var2) {
      var2 = clamp(var2);
      int var3 = var0 >> 16 & 0xFF;
      int var4 = var0 >> 8 & 0xFF;
      int var5 = var0 & 0xFF;
      int var6 = var1 >> 16 & 0xFF;
      int var7 = var1 >> 8 & 0xFF;
      int var8 = var1 & 0xFF;
      int var9 = (int)(var3 + (var6 - var3) * var2);
      int var10 = (int)(var4 + (var7 - var4) * var2);
      int var11 = (int)(var5 + (var8 - var5) * var2);
      return var9 << 16 | var10 << 8 | var11;
   }

   private static String elide(String var0, int var1) {
      if (var0 == null) {
         return "";
      } else {
         var0 = var0.trim();
         return var0.length() <= var1 ? var0 : var0.substring(0, Math.max(0, var1 - 1)) + "…";
      }
   }

   private static float clamp(float var0) {
      return Math.max(0.0F, Math.min(1.0F, var0));
   }
}
