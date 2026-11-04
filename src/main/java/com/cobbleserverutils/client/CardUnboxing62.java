package com.cobbleserverutils.client;

import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;

public final class CardUnboxing62 {
   private static final Map<Object, CardUnboxing62.Session> SESSIONS = new WeakHashMap<>();
   private static final Map<String, Method> METHODS = new HashMap<>();
   private static boolean failed;

   public static void begin(Object var0, int var1, int var2) {
      try {
         WishAudio.phase(var0, String.valueOf(field(var0, "phase")));
         if (!"REVEAL".equals(String.valueOf(field(var0, "phase")))) {
            SESSIONS.remove(var0);
            return;
         }

         CardUnboxing62.Session var3 = SESSIONS.get(var0);
         if (var3 != null) {
            var3.mx = var1;
            var3.my = var2;
         }
      } catch (Throwable var4) {
         error(var4);
      }
   }

   public static void deferSound(Object var0, Object var1) {
   }

   private static CardUnboxing62.Session session(Object var0) throws Exception {
      List var2 = field(var0, "revealResults") instanceof List var3 ? var3 : List.of();
      String var7 = field(var0, "revealStart") + "|" + var2;
      CardUnboxing62.Session var4 = SESSIONS.get(var0);
      if (var4 != null && var7.equals(var4.key)) {
         return var4;
      } else {
         var4 = new CardUnboxing62.Session();
         var4.key = var7;
         if (var2.isEmpty()) {
            var4.cards.add(card(field(var0, "revealTier"), String.valueOf(field(var0, "revealDesc"))));
         } else {
            for (Object var6 : var2) {
               var4.cards.add(card(call(var6, "getFirst"), String.valueOf(call(var6, "getSecond"))));
            }
         }

         SESSIONS.put(var0, var4);
         return var4;
      }
   }

   private static CardUnboxing62.Card card(Object var0, String var1) throws Exception {
      CardUnboxing62.Card var2 = new CardUnboxing62.Card();
      var2.tier = var0;
      var2.label = String.valueOf(var0);
      String var3 = var2.label;

      var2.label = switch (var3) {
         case "COMUM" -> "COMMON";
         case "RARO" -> "RARE";
         case "EPICO" -> "EPIC";
         case "LENDARIO" -> "LEGENDARY";
         default -> var2.label;
      };
      var2.rgb = ((Number)call(var0, "getRgb")).intValue();
      var2.parsed = mod("com.cobbleserverutils.animation.PokemonCardSupport", "parse", var1);
      var2.pokemon = Boolean.TRUE.equals(call(var2.parsed, "pokemon"));
      var2.power = !var2.pokemon ? 0 : (var2.label.contains("LEGEND") ? 4 : (var2.label.contains("ULTRA") ? 3 : (var2.label.contains("EPIC") ? 2 : 1)));
      return var2;
   }

   public static boolean click(Object var0, double var1, double var3, int var5) {
      try {
         if (!failed && "REVEAL".equals(String.valueOf(field(var0, "phase")))) {
            CardUnboxing62.Session var6 = session(var0);
            if (var5 != 0) {
               return true;
            } else {
               long var7 = System.nanoTime();
               if (complete(var6, var7) && var6.done != null && var6.done.hit(var1, var3)) {
                  call(var0, "click");
                  return false;
               } else if (var6.all != null && var6.all.hit(var1, var3) && !complete(var6, var7)) {
                  int var13 = 0;

                  for (CardUnboxing62.Card var11 : var6.cards) {
                     if (var11.start == 0L) {
                        var11.start = var7 + var13++ * 65000000L;
                     }
                  }

                  if (var13 > 0) {
                     WishAudio.flip();
                  }

                  return true;
               } else {
                  for (CardUnboxing62.Card var10 : var6.cards) {
                     if (var10.rect != null && var10.rect.hit(var1, var3)) {
                        if (var10.start == 0L) {
                           var10.start = var7;
                           WishAudio.flip();
                        }

                        return true;
                     }
                  }

                  return true;
               }
            }
         } else {
            return false;
         }
      } catch (Throwable var12) {
         error(var12);
         return false;
      }
   }

   static double progress(long var0, long var2, int var4) {
      return var0 == 0L ? 0.0 : Math.max(0.0, Math.min(1.0, (double)(var2 - var0) / (420000000L + var4 * 75000000L)));
   }

   private static boolean complete(CardUnboxing62.Session var0, long var1) {
      for (CardUnboxing62.Card var4 : var0.cards) {
         if (var4.start == 0L || progress(var4.start, var1, var4.power) < 1.0) {
            return false;
         }
      }

      return true;
   }

   public static void multi(Object var0, Object var1) {
      try {
         CardUnboxing62.Session var2 = session(var0);
         Object var3 = font(var0);
         int var4 = ((Number)call(var0, "pl")).intValue();
         int var5 = ((Number)call(var0, "pt")).intValue();
         int var6 = ((Number)call(var0, "capsuleX")).intValue();
         fill(var1, var4 + 4, var5 + 42, var4 + 516, var5 + 366, -234353385);
         border(var1, var4 + 4, var5 + 42, var4 + 516, var5 + 366, 1, 1716279404);
         text(var1, var3, "YOUR " + var2.cards.size() + " REWARDS", var6, var5 + 48, -1455243, 0.9F);
         int var7 = Math.min(5, var2.cards.size());
         int var8 = (var2.cards.size() + var7 - 1) / var7;
         int var9 = var7 >= 5 ? 98 : Math.min(124, (504 - (var7 - 1) * 5) / var7);
         int var10 = var8 <= 1 ? 184 : 140;
         int var11 = var7 >= 5 ? 3 : 5;
         int var12 = var6 - (var7 * var9 + (var7 - 1) * var11) / 2;
         Object var13 = pushShake(var1, var2);

         try {
            for (int var14 = 0; var14 < var2.cards.size(); var14++) {
               renderCard(
                  var0,
                  var1,
                  var3,
                  var2,
                  var2.cards.get(var14),
                  var12 + var14 % var7 * (var9 + var11),
                  var5 + 64 + var14 / var7 * (var10 + 6),
                  var9,
                  var10,
                  var14,
                  false
               );
            }

            panelFlash(var1, var2, var4, var5);
         } finally {
            pop(var1, var13);
         }

         footer(var0, var1, var3, var2, var4, var5);
      } catch (Throwable var21) {
         error(var21);

         try {
            mod("com.cobbleserverutils.animation.MultiPrizeCardHooks", "render", var0, var1);
         } catch (Throwable var19) {
         }
      }
   }

   public static void single(Object var0, Object var1, int var2, int var3, float var4) {
      try {
         CardUnboxing62.Session var5 = session(var0);
         Object var6 = font(var0);
         int var7 = ((Number)call(var0, "pl")).intValue();
         int var8 = ((Number)call(var0, "pt")).intValue();
         fill(var1, var7 + 4, var8 + 42, var7 + 516, var8 + 366, -16249577);
         border(var1, var7 + 4, var8 + 42, var7 + 516, var8 + 366, 1, 1716279404);
         text(var1, var6, "YOUR REWARD", var2, var8 + 48, -1455243, 0.9F);
         Object var9 = pushShake(var1, var5);

         try {
            renderCard(var0, var1, var6, var5, var5.cards.get(0), var2 - 152, var8 + 96, 304, 200, 0, true);
            panelFlash(var1, var5, var7, var8);
         } finally {
            pop(var1, var9);
         }

         footer(var0, var1, var6, var5, var7, var8);
      } catch (Throwable var16) {
         error(var16);

         try {
            mod("com.cobbleserverutils.animation.PrizeCardHooks", "render", var0, var1, var2, var3, var4);
         } catch (Throwable var14) {
         }
      }
   }

   private static void renderCard(
      Object var0,
      Object var1,
      Object var2,
      CardUnboxing62.Session var3,
      CardUnboxing62.Card var4,
      int var5,
      int var6,
      int var7,
      int var8,
      int var9,
      boolean var10
   ) throws Exception {
      long var11 = System.nanoTime();
      double var13 = progress(var4.start, var11, var4.power);
      var4.rect = rect(var1, var5, var6, var5 + var7, var6 + var8);
      boolean var15 = var4.rect.hit(var3.mx, var3.my);
      boolean var16 = var4.start != 0L && var13 >= 0.5;
      Object var17 = call(var1, new String[]{"pose", "getMatrices", "pose"});
      call(var17, new String[]{"pushPose", "push", "pushPose"});

      try {
         double var18 = var13 != 0.0 && var13 != 1.0 ? Math.max(0.035, Math.abs(Math.cos(Math.PI * var13))) : 1.0;
         double var20 = var13 > 0.0 && var13 < 1.0 ? -4.0 * Math.sin(Math.PI * var13) : (var4.start == 0L && var15 ? -2.0 : 0.0);
         numeric(var17, new String[]{"translate", "translate"}, var5 + var7 / 2.0, var6 + var8 / 2.0 + var20, 0.0);
         numeric(var17, new String[]{"scale", "scale"}, var18, 1.0, 1.0);
         numeric(var17, new String[]{"translate", "translate"}, -var5 - var7 / 2.0, -var6 - var8 / 2.0, 0.0);
         if (!var16) {
            back(var1, var2, var5, var6, var7, var8, var9, var15, var11);
         } else {
            if (var10) {
               mod("com.cobbleserverutils.animation.PrizeCardHooks", "render", var0, var1, var5 + var7 / 2, var6, 1.0F);
            } else {
               mod(
                  "com.cobbleserverutils.animation.MultiPrizeCardHooks",
                  "drawCard",
                  var1,
                  var2,
                  var5,
                  var6,
                  var7,
                  var8,
                  var4.rgb,
                  var4.label,
                  var4.parsed,
                  System.currentTimeMillis(),
                  var9
               );
            }

            if (!var4.sounded) {
               var4.sounded = true;
               WishAudio.reveal(var4.power);
            }

            if (var4.pokemon) {
               effects(var1, var4, var5, var6, var7, var8, var13, var11);
               celebrate(var1, var4, var5, var6, var7, var8, var11);
            }
         }
      } finally {
         try {
            call(var1, new String[]{"flush", "draw", "flush"});
         } finally {
            call(var17, new String[]{"popPose", "pop", "popPose"});
         }
      }
   }

   private static void back(Object var0, Object var1, int var2, int var3, int var4, int var5, int var6, boolean var7, long var8) throws Exception {
      gradient(var0, var2, var3, var2 + var4, var3 + var5, var7 ? -14469031 : -15193530, -16051933);
      border(var0, var2, var3, var2 + var4, var3 + var5, 2, var7 ? -1847930 : -5853504);
      border(var0, var2 + 4, var3 + 4, var2 + var4 - 4, var3 + var5 - 4, 1, -11309935);
      int var10 = var2 + var4 / 2;
      int var11 = var3 + var5 / 2;
      int var12 = Math.min(17, var4 / 5);

      for (int var13 = -var12; var13 <= var12; var13++) {
         int var14 = (int)Math.sqrt(var12 * var12 - var13 * var13);
         fill(var0, var10 - var14, var11 + var13, var10 + var14 + 1, var11 + var13 + 1, var13 < 0 ? -8672032 : -1974064);
      }

      fill(var0, var10 - var12, var11 - 1, var10 + var12 + 1, var11 + 2, -15195335);
      fill(var0, var10 - 5, var11 - 5, var10 + 6, var11 + 6, -15195335);
      fill(var0, var10 - 2, var11 - 2, var10 + 3, var11 + 3, -1321585);

      for (int var17 = 0; var17 < 4; var17++) {
         int var18 = var2 + 12 + var17 * 23 % (var4 - 24);
         int var15 = var3 + 33 + var17 * 37 % (var5 - 57);
         int var16 = (int)(40.0 + 35.0 * (1.0 + Math.sin(var8 / 9.0E8 + var17)));
         star(var0, var18, var15, 1, var16 << 24 | 12247039);
      }

      text(var0, var1, "WISH", var10, var3 + 15, -1517677, 0.85F);
      text(var0, var1, "CLICK TO REVEAL", var10, var3 + var5 - 21, var7 ? -331581 : -5588014, var4 > 200 ? 0.8F : 0.59F);
      text(var0, var1, String.format("%02d", var6 + 1), var10, var3 + var5 - 11, -9337181, 0.6F);
   }

   private static void effects(Object var0, CardUnboxing62.Card var1, int var2, int var3, int var4, int var5, double var6, long var8) throws Exception {
      int var10 = var1.power >= 3 ? 16767371 : (var1.power == 2 ? 12887290 : 10476269);
      double var11 = (var8 - var1.start) / 1.0E9 - (0.42 + var1.power * 0.075) / 2.0;
      float var13 = (float)Math.max(0.0, 1.0 - var11 / 1.0);
      int var14 = (int)(25.0 + 12.0 * Math.sin(var8 / 9.0E8));
      border(var0, var2 - 1, var3 - 1, var2 + var4 + 1, var3 + var5 + 1, 1, var14 << 24 | var10);

      for (int var15 = 0; var15 < 2 + var1.power * 2; var15++) {
         double var16 = ((double)var15 / (2 + var1.power * 2) + var8 / 1.8E10) % 1.0;
         double var18 = 2.0 * (var4 + var5);
         double var20 = var16 * var18;
         int var22;
         int var23;
         if (var20 < var4) {
            var22 = var2 + (int)var20;
            var23 = var3 + 3;
         } else if ((var20 = var20 - var4) < var5) {
            var22 = var2 + var4 - 3;
            var23 = var3 + (int)var20;
         } else if ((var20 = var20 - var5) < var4) {
            var22 = var2 + var4 - (int)var20;
            var23 = var3 + var5 - 3;
         } else {
            var22 = var2 + 3;
            var23 = var3 + var5 - (int)(var20 - var4);
         }

         star(var0, var22, var23, 1, (int)(35.0F + var13 * 90.0F) << 24 | var10);
      }

      if (var13 > 0.0F && var11 >= 0.0) {
         int var24 = 2 + (int)((1.0F - var13) * (3 + var1.power));
         border(var0, var2 - var24, var3 - var24, var2 + var4 + var24, var3 + var5 + var24, 1, (int)(var13 * (45 + var1.power * 14)) << 24 | var10);
      }
   }

   static double impact(long var0, long var2, int var4) {
      if (var0 != 0L && var4 >= 2) {
         double var5 = (var2 - var0) / 1.0E9 - (0.42 + var4 * 0.075) / 2.0;
         return !(var5 < 0.0) && !(var5 > 0.32) ? Math.pow(1.0 - var5 / 0.32, 2.0) * (var4 == 2 ? 0.55 : (var4 == 3 ? 1.15 : 1.8)) : 0.0;
      } else {
         return 0.0;
      }
   }

   private static double strength(CardUnboxing62.Session var0, long var1) {
      double var3 = 0.0;

      for (CardUnboxing62.Card var6 : var0.cards) {
         var3 = Math.max(var3, impact(var6.start, var1, var6.power));
      }

      return var3;
   }

   private static Object pushShake(Object var0, CardUnboxing62.Session var1) throws Exception {
      Object var2 = call(var0, new String[]{"pose", "getMatrices", "pose"});
      call(var2, new String[]{"pushPose", "push", "pushPose"});
      long var3 = System.nanoTime();
      double var5 = strength(var1, var3);
      numeric(var2, new String[]{"translate", "translate"}, Math.sin(var3 / 1.9E7) * var5, Math.cos(var3 / 2.3E7) * var5 * 0.65, 0.0);
      return var2;
   }

   private static void pop(Object var0, Object var1) throws Exception {
      try {
         call(var0, new String[]{"flush", "draw", "flush"});
      } finally {
         call(var1, new String[]{"popPose", "pop", "popPose"});
      }
   }

   private static void panelFlash(Object var0, CardUnboxing62.Session var1, int var2, int var3) throws Exception {
      double var4 = strength(var1, System.nanoTime());
      if (var4 > 0.0) {
         int var6 = (int)(var4 * 9.0);
         border(var0, var2 + 6, var3 + 44, var2 + 514, var3 + 353, 3, var6 << 24 | 16770491);
      }
   }

   private static void celebrate(Object var0, CardUnboxing62.Card var1, int var2, int var3, int var4, int var5, long var6) throws Exception {
      if (var1.power >= 2 && var1.start != 0L) {
         double var8 = (var6 - var1.start) / 1.0E9 - (0.42 + var1.power * 0.075) / 2.0;
         if (!(var8 < 0.0) && !(var8 > 1.15)) {
            double var10 = Math.pow(1.0 - var8 / 1.15, 2.0);
            int var12 = var1.power == 2 ? 13809919 : (var1.power == 3 ? 16767093 : 16772535);
            if (var8 < 0.5) {
               int var13 = var2 + (int)((var4 + 30) * var8 / 0.5) - 15;

               for (int var14 = -5; var14 <= 5; var14++) {
                  int var15 = var13 + var14;
                  if (var15 > var2 + 3 && var15 < var2 + var4 - 3) {
                     fill(var0, var15, var3 + 3, var15 + 1, var3 + var5 - 3, (int)((1.0 - Math.abs(var14) / 6.0) * (1.0 - var8 / 0.5) * 35.0) << 24 | var12);
                  }
               }
            }

            int var33 = 6 + var1.power * 3;
            double var34 = var2 + var4 * 0.5;
            double var16 = var3 + var5 * 0.42;

            for (int var18 = 0; var18 < var33; var18++) {
               double var19 = var18 * Math.PI * 2.0 / var33 + 0.18 * Math.sin(var18 * 7.0);
               double var21 = Math.cos(var19);
               double var23 = Math.sin(var19);
               double var25 = Math.min(var4 * 0.48 / Math.max(0.001, Math.abs(var21)), var5 * 0.4 / Math.max(0.001, Math.abs(var23)));
               double var27 = var25 + 3.0 + var8 * (9 + var1.power * 3);
               int var29 = (int)(var34 + var21 * var27);
               int var30 = (int)(var16 + var23 * var27);
               int var31 = (int)(var10 * (85 + var1.power * 20));
               star(var0, var29, var30, var18 % 4 == 0 ? 2 : 1, var31 << 24 | var12);
               if (var1.power >= 3) {
                  for (int var32 = 2; var32 < 6; var32++) {
                     fill(
                        var0,
                        var29 - (int)(var21 * var32),
                        var30 - (int)(var23 * var32),
                        var29 - (int)(var21 * var32) + 1,
                        var30 - (int)(var23 * var32) + 1,
                        var31 / 2 << 24 | var12
                     );
                  }
               }
            }
         }
      }
   }

   private static void footer(Object var0, Object var1, Object var2, CardUnboxing62.Session var3, int var4, int var5) throws Exception {
      boolean var6 = complete(var3, System.nanoTime());
      fill(var1, var4 + 5, var5 + 357, var4 + 515, var5 + 387, -15656665);
      String var7 = var6 ? "CONTINUE" : "REVEAL ALL";
      int var8 = var4 + 337;
      int var9 = var5 + 361;
      short var10 = 164;
      byte var11 = 21;
      CardUnboxing62.Rect var12 = rect(var1, var8, var9, var8 + var10, var9 + var11);
      if (var6) {
         var3.done = var12;
         var3.all = null;
      } else {
         var3.all = var12;
         var3.done = null;
      }

      fill(var1, var8, var9, var8 + var10, var9 + var11, var12.hit(var3.mx, var3.my) ? -12955020 : -14205607);
      border(var1, var8, var9, var8 + var10, var9 + var11, 1, -8547924);
      text(var1, var2, var7, var8 + var10 / 2, var9 + 7, -1252678, 0.75F);
      long var13 = var3.cards.stream().filter(var0x -> var0x.start != 0L && progress(var0x.start, System.nanoTime(), var0x.power) == 1.0).count();
      text(var1, var2, var13 + " / " + var3.cards.size() + " REVEALED", var4 + 160, var5 + 368, -5588790, 0.75F);
   }

   private static CardUnboxing62.Rect rect(Object var0, int var1, int var2, int var3, int var4) throws Exception {
      Object var5 = call(var0, new String[]{"pose", "getMatrices", "pose"});
      Object var6 = call(var5, new String[]{"last", "peek", "last"});
      Object var7 = call(var6, new String[]{"pose", "getPositionMatrix", "pose"});
      Class var8 = Class.forName("org.joml.Vector3f");
      Object var9 = var8.getConstructor().newInstance();
      Object var10 = var8.getConstructor().newInstance();
      Method var11 = var7.getClass().getMethod("transformPosition", float.class, float.class, float.class, var8);
      var11.invoke(var7, (float)var1, (float)var2, 0.0F, var9);
      var11.invoke(var7, (float)var3, (float)var4, 0.0F, var10);
      return new CardUnboxing62.Rect(
         (double)var8.getField("x").getFloat(var9),
         (double)var8.getField("y").getFloat(var9),
         (double)var8.getField("x").getFloat(var10),
         (double)var8.getField("y").getFloat(var10)
      );
   }

   private static void star(Object var0, int var1, int var2, int var3, int var4) throws Exception {
      fill(var0, var1 - var3, var2, var1 + var3 + 1, var2 + 1, var4);
      fill(var0, var1, var2 - var3, var1 + 1, var2 + var3 + 1, var4);
   }

   private static Object font(Object var0) throws Exception {
      return field(var0, "font", "font");
   }

   private static void text(Object var0, Object var1, String var2, int var3, int var4, int var5, float var6) throws Exception {
      mod("com.cobbleserverutils.animation.MultiPrizeCardHooks", "drawCenteredScaled", var0, var1, var2, var3, var4, var5, var6);
   }

   private static void fill(Object var0, int var1, int var2, int var3, int var4, int var5) throws Exception {
      call(var0, new String[]{"fill", "fill"}, var1, var2, var3, var4, var5);
   }

   private static void gradient(Object var0, int var1, int var2, int var3, int var4, int var5, int var6) throws Exception {
      call(var0, new String[]{"fillGradient", "fillGradient"}, var1, var2, var3, var4, var5, var6);
   }

   private static void border(Object var0, int var1, int var2, int var3, int var4, int var5, int var6) throws Exception {
      fill(var0, var1, var2, var3, var2 + var5, var6);
      fill(var0, var1, var4 - var5, var3, var4, var6);
      fill(var0, var1, var2, var1 + var5, var4, var6);
      fill(var0, var3 - var5, var2, var3, var4, var6);
   }

   private static void numeric(Object var0, String[] var1, double var2, double var4, double var6) throws Exception {
      for (String var11 : var1) {
         for (Method var15 : var0.getClass().getMethods()) {
            if (var15.getName().equals(var11) && var15.getParameterCount() == 3) {
               if (var15.getParameterTypes()[0] == float.class) {
                  var15.invoke(var0, (float)var2, (float)var4, (float)var6);
                  return;
               }

               if (var15.getParameterTypes()[0] == double.class) {
                  var15.invoke(var0, var2, var4, var6);
                  return;
               }
            }
         }
      }

      throw new NoSuchMethodException();
   }

   private static Object field(Object var0, String... var1) throws Exception {
      for (String var5 : var1) {
         for (Class var6 = var0.getClass(); var6 != null; var6 = var6.getSuperclass()) {
            try {
               Field var7 = var6.getDeclaredField(var5);
               var7.setAccessible(true);
               return var7.get(var0);
            } catch (NoSuchFieldException var8) {
            }
         }
      }

      throw new NoSuchFieldException(Arrays.toString((Object[])var1));
   }

   private static Object mod(String var0, String var1, Object... var2) throws Exception {
      return invoke(Class.forName(var0), null, new String[]{var1}, var2);
   }

   private static Object call(Object var0, String var1, Object... var2) throws Exception {
      return call(var0, new String[]{var1}, var2);
   }

   static Object call(Object var0, String[] var1, Object... var2) throws Exception {
      return invoke(var0.getClass(), var0, var1, var2);
   }

   private static Object invoke(Class<?> var0, Object var1, String[] var2, Object... var3) throws Exception {
      String var4 = var0.getName()
         + Arrays.toString((Object[])var2)
         + Arrays.toString(Arrays.stream(var3).map(var0x -> var0x == null ? null : var0x.getClass()).toArray());
      Method var5 = METHODS.get(var4);
      if (var5 != null) {
         return var5.invoke(var1, var3);
      } else {
         for (Class var6 = var0; var6 != null; var6 = var6.getSuperclass()) {
            for (Method var10 : var6.getDeclaredMethods()) {
               if (Arrays.asList(var2).contains(var10.getName()) && var10.getParameterCount() == var3.length) {
                  Class[] var11 = var10.getParameterTypes();
                  boolean var12 = true;

                  for (int var13 = 0; var13 < var11.length; var13++) {
                     if (var3[var13] != null && !var11[var13].isInstance(var3[var13]) && (!var11[var13].isPrimitive() || !(var3[var13] instanceof Number))) {
                        var12 = false;
                     }
                  }

                  if (var12) {
                     var10.setAccessible(true);
                     METHODS.put(var4, var10);
                     return var10.invoke(var1, var3);
                  }
               }
            }
         }

         throw new NoSuchMethodException(var0 + Arrays.toString((Object[])var2));
      }
   }

   private static void error(Throwable var0) {
      if (!failed) {
         failed = true;
         System.err.println("[CobbleGacha] Card unboxing failed: " + var0);
         var0.printStackTrace();
      }
   }

   private static final class Card {
      Object parsed;
      Object tier;
      String label;
      int rgb;
      int power;
      boolean pokemon;
      boolean sounded;
      long start;
      CardUnboxing62.Rect rect;
   }

   private record Rect(double x, double y, double r, double b) {
      boolean hit(double var1, double var3) {
         return var1 >= this.x && var1 < this.r && var3 >= this.y && var3 < this.b;
      }
   }

   private static final class Session {
      String key;
      List<CardUnboxing62.Card> cards = new ArrayList<>();
      double mx;
      double my;
      CardUnboxing62.Rect all;
      CardUnboxing62.Rect done;
      long lastSound;
   }
}
