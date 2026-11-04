package com.cobbleserverutils.animation;

import com.cobbleserverutils.client.PokemonCardArt;
import com.cobbleserverutils.client.ResultSkin36;
import com.cobbleserverutils.compat.FittedPokemonPreview;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.Collections;
import java.util.List;
import java.util.Locale;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;

public final class MultiPrizeCardHooks {
   private MultiPrizeCardHooks() {
   }

   public static void render(Object var0, GuiGraphics var1) {
      if (var0 != null && var1 != null) {
         Font var2 = (Font)getField(var0, "font");
         if (var2 != null) {
            List var3 = asList(getField(var0, "revealResults"));
            if (!var3.isEmpty()) {
               int var4 = invokeInt(var0, "pl", 0);
               int var5 = invokeInt(var0, "pt", 0);
               int var6 = invokeInt(var0, "capsuleX", var4 + 260);
               long var7 = System.currentTimeMillis();
               fill(var1, var4 + 4, var5 + 42, var4 + 516, var5 + 366, -234222314);
               ResultSkin36.backdrop(var1, var4, var5);
               border(var1, var4 + 4, var5 + 42, var4 + 516, var5 + 366, 1, 1716280184);
               drawCentered(var1, var2, "YOU PULLED " + var3.size() + "!", var6, var5 + 48, -997025);
               int var9 = Math.min(5, Math.max(1, var3.size()));
               int var10 = (var3.size() + var9 - 1) / var9;
               int var11 = var9 >= 5 ? 98 : Math.min(124, (504 - (var9 - 1) * 5) / var9);
               int var12 = var10 <= 1 ? 184 : 140;
               int var13 = var9 >= 5 ? 3 : 5;
               byte var14 = 6;
               int var15 = var9 * var11 + (var9 - 1) * var13;
               int var16 = var6 - var15 / 2;
               int var17 = var5 + 64;

               for (int var18 = 0; var18 < var3.size(); var18++) {
                  Object var19 = var3.get(var18);
                  Object var20 = invoke(var19, "getFirst");
                  String var21 = String.valueOf(invoke(var19, "getSecond"));
                  int var22 = tierRgb(var20, 12107992);
                  String var23 = tierName(var20);
                  PokemonCardSupport.Parsed var24 = PokemonCardSupport.parse(var21);
                  int var25 = var18 % var9;
                  int var26 = var18 / var9;
                  int var27 = var16 + var25 * (var11 + var13);
                  int var28 = var17 + var26 * (var12 + var14);
                  drawCard(var1, var2, var27, var28, var11, var12, var22, var23, var24, var7, var18);
               }
            }
         }
      }
   }

   private static void drawCard(
      net.minecraft.client.gui.GuiGraphics var0, net.minecraft.client.gui.Font var1, int var2, int var3, int var4, int var5, int var6, String var7, PokemonCardSupport.Parsed var8, long var9, int var11
   ) {
      float var12 = 0.5F + 0.5F * (float)Math.sin(var9 / 300.0 + var11 * 0.7);
      int var13 = blend(725021, var6, 0.07F);
      int var14 = blend(10792905, var6, 0.42F);
      softGlow(var0, var2, var3, var4, var5, withAlpha(var6, 0.08F + 0.05F * var12));
      gradient(var0, var2, var3, var2 + var4, var3 + var5, -200667624, withAlpha(var13, 0.97F));
      border(var0, var2, var3, var2 + var4, var3 + var5, 2, 0xFF000000 | var14);
      fill(var0, var2 + 2, var3 + 2, var2 + var4 - 2, var3 + 6, 0xFF000000 | var6);
      String var10002 = shortText(var7.toUpperCase(), 14);
      int var10003 = var2 + var4 / 2;
      int var10004 = var3 + 10;
      PokemonCardArt.backdrop(var0, var8, var7, var2, var3, var4, var5, 1.0F, var9);
      drawCenteredScaled(var0, var1, var10002, var10003, var10004, -1583468, 0.88F);
      int var15 = var2 + 7;
      int var16 = var3 + 24;
      int var17 = var2 + var4 - 7;
      int var18 = var3 + (var5 >= 170 ? 110 : 86);
      FittedPokemonPreview.windowBackground(var0, var15, var16, var17, var18, -184021736, -183691995, var8);
      FittedPokemonPreview.windowBorder(var0, var15, var16, var17, var18, 1, withAlpha(var6, 0.48F), var8);
      int var19 = (var15 + var17) / 2;
      int var20 = (var16 + var18) / 2;
      boolean var21 = false;
      if (var8.pokemon()) {
         var21 = FittedPokemonPreview.draw(var0, var8, var19, var20, var18 - var16 - 4, var9, var11);
         if (!var21) {
            drawPokemonFallback(var0, var19, var20, var6);
         }
      } else {
         int var22 = Math.max(2, Math.min(3, (var18 - var16 - 8) / 16));
         var21 = PokemonCardSupport.drawItemPreview(var0, var8.itemStack(), var19, var20, var22);
         if (!var21) {
            drawItemFallback(var0, var19, var20, var6);
         }
      }

      String var28 = shortText(var8.displayName(), 19);
      drawCenteredScaled(var0, var1, var28, var2 + var4 / 2, var18 + 6, var8.pokemon() ? -1 : -3091491, 0.82F);
      int var23 = var18 + 20;
      int var24 = var3 + var5 - 7;
      if (var24 > var23 + 8) {
         fill(var0, var2 + 6, var23, var2 + var4 - 6, var24, -653520352);
         border(var0, var2 + 6, var23, var2 + var4 - 6, var24, 1, withAlpha(var6, 0.28F));
         if (var8.pokemon()) {
            drawIvGrid(var0, var1, var2 + 6, var23, var4 - 12, var24 - var23, var8.ivs());
         } else {
            String var25 = var8.itemCount() > 1 ? "ITEM  •  x" + var8.itemCount() : "ITEM REWARD";
            drawCenteredScaled(var0, var1, var25, var2 + var4 / 2, var23 + Math.max(5, (var24 - var23 - 8) / 2), -7366486, 0.82F);
         }
      }
   }

   private static void drawIvGrid(net.minecraft.client.gui.GuiGraphics var0, net.minecraft.client.gui.Font var1, int var2, int var3, int var4, int var5, int[] var6) {
      if (var6 != null && var6.length >= 6) {
         int var7 = var2 + 5;
         int var8 = var2 + var4 / 2 + 1;
         int var9 = var3 + 4;
         int var10 = Math.max(8, Math.min(10, (var5 - 5) / 3));
         int var11 = -4206354;
         drawLeftScaled(var0, var1, "HP " + var6[0], var7, var9, var11, 0.78F);
         drawLeftScaled(var0, var1, "ATK " + var6[1], var8, var9, var11, 0.78F);
         drawLeftScaled(var0, var1, "DEF " + var6[2], var7, var9 + var10, var11, 0.78F);
         drawLeftScaled(var0, var1, "SpA " + var6[3], var8, var9 + var10, var11, 0.78F);
         drawLeftScaled(var0, var1, "SpD " + var6[4], var7, var9 + var10 * 2, var11, 0.78F);
         drawLeftScaled(var0, var1, "Spe " + var6[5], var8, var9 + var10 * 2, var11, 0.78F);
      } else {
         drawCenteredScaled(var0, var1, "IVs unavailable", var2 + var4 / 2, var3 + Math.max(4, (var5 - 8) / 2), -7892312, 0.78F);
      }
   }

   private static void drawPokemonFallback(net.minecraft.client.gui.GuiGraphics var0, int var1, int var2, int var3) {
      fill(var0, var1 - 18, var2 - 12, var1 + 18, var2 + 14, -986374);
      fill(var0, var1 - 18, var2 - 12, var1 + 18, var2 + 1, -2603689);
      fill(var0, var1 - 18, var2 - 1, var1 + 18, var2 + 2, -15329507);
      fill(var0, var1 - 5, var2 - 5, var1 + 5, var2 + 5, -14802904);
      fill(var0, var1 - 3, var2 - 3, var1 + 3, var2 + 3, -2696217);
      border(var0, var1 - 20, var2 - 14, var1 + 20, var2 + 16, 1, withAlpha(var3, 0.65F));
   }

   private static void drawItemFallback(net.minecraft.client.gui.GuiGraphics var0, int var1, int var2, int var3) {
      fill(var0, var1 - 15, var2 - 15, var1 + 15, var2 + 15, -15459801);
      border(var0, var1 - 15, var2 - 15, var1 + 15, var2 + 15, 2, 0xFF000000 | var3);
      fill(var0, var1 - 4, var2 - 4, var1 + 4, var2 + 4, -6774348);
   }

   private static Object getField(Object var0, String var1) {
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

   private static Object invoke(Object var0, String var1) {
      if (var0 == null) {
         return null;
      } else {
         try {
            Method var2 = var0.getClass().getMethod(var1);
            return var2.invoke(var0);
         } catch (Throwable var3) {
            return null;
         }
      }
   }

   private static int invokeInt(Object var0, String var1, int var2) {
      for (Class var3 = var0.getClass(); var3 != null; var3 = var3.getSuperclass()) {
         try {
            Method var4 = var3.getDeclaredMethod(var1);
            var4.setAccessible(true);
            return ((Number)var4.invoke(var0)).intValue();
         } catch (Throwable var5) {
         }
      }

      return var2;
   }

   private static List<?> asList(Object var0) {
      return var0 instanceof List var1 ? var1 : Collections.emptyList();
   }

   private static int tierRgb(Object var0, int var1) {
      if (var0 == null) {
         return var1;
      } else {
         try {
            return ((Number)var0.getClass().getMethod("getRgb").invoke(var0)).intValue() & 16777215;
         } catch (Throwable var3) {
            return var1;
         }
      }
   }

   private static String tierName(Object var0) {
      if (var0 == null) {
         return "REWARD";
      } else {
         try {
            String var1 = String.valueOf(var0.getClass().getMethod("name").invoke(var0)).toUpperCase(Locale.ROOT);

            return switch (var1) {
               case "COMUM", "COMMON" -> "COMMON";
               case "RARO", "RARE" -> "RARE";
               case "EPICO", "EPIC" -> "EPIC";
               case "ULTRA" -> "ULTRA";
               case "LENDARIO", "LEGENDARY" -> "LEGENDARY";
               default -> var1.replace('_', ' ');
            };
         } catch (Throwable var4) {
            return "REWARD";
         }
      }
   }

   private static void drawCentered(net.minecraft.client.gui.GuiGraphics var0, net.minecraft.client.gui.Font var1, String var2, int var3, int var4, int var5) {
      var0.drawCenteredString(var1, net.minecraft.network.chat.Component.literal(var2), var3, var4, var5);
   }

   private static void drawLeft(net.minecraft.client.gui.GuiGraphics var0, net.minecraft.client.gui.Font var1, String var2, int var3, int var4, int var5) {
      var0.drawString(var1, net.minecraft.network.chat.Component.literal(var2), var3, var4, var5, false);
   }

   private static void drawCenteredScaled(net.minecraft.client.gui.GuiGraphics var0, net.minecraft.client.gui.Font var1, String var2, int var3, int var4, int var5, float var6) {
      Object var7 = null;
      boolean var8 = false;

      try {
         var7 = call0(var0, "pose", "pose");
         if (var7 != null && !(var6 >= 0.995F)) {
            call0(var7, "pushPose", "push", "pushPose");
            var8 = true;
            call3(var7, var3, var4, 0.0, "translate", "translate");
            call3(var7, var6, var6, 1.0, "scale", "scale");
            var0.drawCenteredString(var1, net.minecraft.network.chat.Component.literal(var2), 0, 0, var5);
            return;
         }

         drawCentered(var0, var1, var2, var3, var4, var5);
      } catch (Throwable var19) {
         drawCentered(var0, var1, var2, var3, var4, var5);
         return;
      } finally {
         if (var8 && var7 != null) {
            try {
               call0(var7, "popPose", "pop", "popPose");
            } catch (Throwable var18) {
            }
         }
      }
   }

   private static void drawLeftScaled(net.minecraft.client.gui.GuiGraphics var0, net.minecraft.client.gui.Font var1, String var2, int var3, int var4, int var5, float var6) {
      Object var7 = null;
      boolean var8 = false;

      try {
         var7 = call0(var0, "pose", "pose");
         if (var7 != null && !(var6 >= 0.995F)) {
            call0(var7, "pushPose", "push", "pushPose");
            var8 = true;
            call3(var7, var3, var4, 0.0, "translate", "translate");
            call3(var7, var6, var6, 1.0, "scale", "scale");
            var0.drawString(var1, net.minecraft.network.chat.Component.literal(var2), 0, 0, var5, false);
            return;
         }

         drawLeft(var0, var1, var2, var3, var4, var5);
      } catch (Throwable var19) {
         drawLeft(var0, var1, var2, var3, var4, var5);
         return;
      } finally {
         if (var8 && var7 != null) {
            try {
               call0(var7, "popPose", "pop", "popPose");
            } catch (Throwable var18) {
            }
         }
      }
   }

   private static Object call0(Object var0, String... var1) throws Exception {
      if (var0 == null) {
         return null;
      } else {
         for (String var5 : var1) {
            try {
               Method var6 = var0.getClass().getMethod(var5);
               var6.setAccessible(true);
               return var6.invoke(var0);
            } catch (Throwable var8) {
            }
         }

         for (String var12 : var1) {
            try {
               Method var13 = var0.getClass().getDeclaredMethod(var12);
               var13.setAccessible(true);
               return var13.invoke(var0);
            } catch (Throwable var7) {
            }
         }

         return null;
      }
   }

   private static void call3(Object var0, double var1, double var3, double var5, String... var7) throws Exception {
      if (var0 != null) {
         for (Method var11 : var0.getClass().getMethods()) {
            boolean var12 = false;

            for (String var16 : var7) {
               if (var11.getName().equals(var16)) {
                  var12 = true;
                  break;
               }
            }

            if (var12 && var11.getParameterCount() == 3) {
               Class[] var18 = var11.getParameterTypes();
               Object[] var19 = new Object[3];
               double[] var20 = new double[]{var1, var3, var5};
               boolean var21 = true;

               for (int var17 = 0; var17 < 3; var17++) {
                  if (var18[var17] != float.class && var18[var17] != Float.class) {
                     if (var18[var17] != double.class && var18[var17] != Double.class) {
                        var21 = false;
                        break;
                     }

                     var19[var17] = var20[var17];
                  } else {
                     var19[var17] = (float)var20[var17];
                  }
               }

               if (var21) {
                  var11.setAccessible(true);
                  var11.invoke(var0, var19);
                  return;
               }
            }
         }
      }
   }

   private static void fill(net.minecraft.client.gui.GuiGraphics var0, int var1, int var2, int var3, int var4, int var5) {
      if (var3 > var1 && var4 > var2) {
         var0.fill(var1, var2, var3, var4, var5);
      }
   }

   private static void gradient(net.minecraft.client.gui.GuiGraphics var0, int var1, int var2, int var3, int var4, int var5, int var6) {
      var0.fillGradient(var1, var2, var3, var4, var5, var6);
   }

   private static void border(net.minecraft.client.gui.GuiGraphics var0, int var1, int var2, int var3, int var4, int var5, int var6) {
      fill(var0, var1, var2, var3, var2 + var5, var6);
      fill(var0, var1, var4 - var5, var3, var4, var6);
      fill(var0, var1, var2, var1 + var5, var4, var6);
      fill(var0, var3 - var5, var2, var3, var4, var6);
   }

   private static void softGlow(net.minecraft.client.gui.GuiGraphics var0, int var1, int var2, int var3, int var4, int var5) {
      for (int var6 = 1; var6 <= 3; var6++) {
         fill(var0, var1 - var6, var2 - var6, var1 + var3 + var6, var2 + var4 + var6, var5);
      }
   }

   private static int withAlpha(int var0, float var1) {
      int var2 = (int)(255.0F * Math.max(0.0F, Math.min(1.0F, var1)));
      return var2 << 24 | var0 & 16777215;
   }

   private static int blend(int var0, int var1, float var2) {
      var2 = Math.max(0.0F, Math.min(1.0F, var2));
      int var3 = var0 >> 16 & 0xFF;
      int var4 = var0 >> 8 & 0xFF;
      int var5 = var0 & 0xFF;
      int var6 = var1 >> 16 & 0xFF;
      int var7 = var1 >> 8 & 0xFF;
      int var8 = var1 & 0xFF;
      return (int)(var3 + (var6 - var3) * var2) << 16 | (int)(var4 + (var7 - var4) * var2) << 8 | (int)(var5 + (var8 - var5) * var2);
   }

   private static String shortText(String var0, int var1) {
      if (var0 == null) {
         return "";
      } else {
         var0 = var0.trim();
         return var0.length() <= var1 ? var0 : var0.substring(0, Math.max(0, var1 - 1)) + "…";
      }
   }
}
