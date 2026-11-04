package com.cobbleserverutils.client;

import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;

public final class AstralPull65 {
   private static final Map<Object, AstralPull65.Scene> SCENES = new WeakHashMap<>();
   private static Object wish;
   private static Method fillMethod;
   private static boolean warned;
   private static boolean underlay;
   private static final int[] LEGENDARY_PALETTE = new int[]{6674687, 10189055, 16738772, 16766047, 8060875, 16777215};

   public static void start(Object var0) {
      AstralPull65.Scene var1 = new AstralPull65.Scene();
      var1.start = System.nanoTime();
      SCENES.put(var0, var1);
   }

   static double duration(int var0) {
      return switch (var0) {
         case 1 -> 6.35;
         case 2 -> 6.7;
         case 3 -> 7.05;
         case 4 -> 7.8;
         default -> 6.1;
      };
   }

   static double smooth(double var0) {
      var0 = Math.max(0.0, Math.min(1.0, var0));
      return var0 * var0 * (3.0 - 2.0 * var0);
   }

   private static double easeOut(double var0) {
      var0 = Math.max(0.0, Math.min(1.0, var0));
      return 1.0 - Math.pow(1.0 - var0, 3.0);
   }

   private static double easeBack(double var0) {
      var0 = Math.max(0.0, Math.min(1.0, var0));
      double var2 = 1.70158;
      double var4 = var2 + 1.0;
      return 1.0 + var4 * Math.pow(var0 - 1.0, 3.0) + var2 * Math.pow(var0 - 1.0, 2.0);
   }

   static double timeline(double var0, boolean var2, double var3) {
      return var2 ? Math.max(0.0, var0 - var3) : Math.min(2.4, var0);
   }

   public static double arrival(Object var0) {
      AstralPull65.Scene var1 = SCENES.get(var0);
      return var1 != null && var1.arrival != 0L ? Math.min(1.0, (System.nanoTime() - var1.arrival) / 8.5E8) : 1.0;
   }

   public static boolean cardsReady(Object var0) {
      return arrival(var0) >= 1.0;
   }

   public static boolean click(Object var0, double var1, double var3, int var5) {
      AstralPull65.Scene var6 = SCENES.get(var0);
      if (var6 != null && var6.arrival == 0L) {
         if (var5 == 0 && var1 >= var6.skipX && var1 < var6.skipR && var3 >= var6.skipY && var3 < var6.skipB) {
            var6.skip = true;
         }

         return true;
      } else {
         return false;
      }
   }

   public static boolean render(Object var0, Object var1, int var2, int var3) {
      AstralPull65.Scene var4 = SCENES.get(var0);
      if (!underlay && var4 != null && var4.arrival == 0L) {
         Object var5 = null;
         boolean var6 = false;

         try {
            call(var0, "advance");
            String var7 = String.valueOf(field(var0, "phase"));
            if (var7.equals("IDLE")) {
               SCENES.remove(var0);
               return false;
            } else {
               PackOpening45.phase(var0, var7);
               long var155 = System.nanoTime();
               double var10 = (var155 - var4.start) / 1.0E9;
               if (!var4.ready && (var7.equals("FLASH") || var7.equals("REVEAL"))) {
                  var4.ready = true;
                  var4.stall = Math.max(0.0, var10 - 2.4);
                  var4.tier = ((Enum)field(var0, "revealTier")).ordinal();
                  var4.count = Math.max(1, ((List)field(var0, "revealResults")).size());
               }

               if (!var4.ready) {
                  try {
                     var4.count = Math.max(1, ((Number)call(var0, "mult")).intValue());
                  } catch (Exception var152) {
                  }
               }

               double var12 = timeline(var10, var4.ready, var4.stall);
               if (var4.ready && var4.skip && var4.skipAt == 0L) {
                  var4.skipAt = var155;
               }

               if (!var4.ready || (var4.skipAt == 0L || var155 - var4.skipAt < 250000000L) && !(var12 >= duration(var4.tier))) {
                  int var157 = ((Number)field(var0, "width", "width")).intValue();
                  int var15 = ((Number)field(var0, "height", "height")).intValue();
                  if (var10 < 0.34) {
                     underlay = true;

                     try {
                        Cosmic33.menuUnderlay(var0, new String[]{"render", "render"}, new Object[]{var1, var2, var3, 0.0F});
                     } finally {
                        underlay = false;
                     }

                     AstralVeil65.draw(var1, var157, var15, alpha(132107, smooth(var10 / 0.34)));
                     return true;
                  } else {
                     fill(var1, 0, 0, var157, var15, -16645109);
                     double var16 = Math.min(var157 / 640.0, var15 / 360.0);
                     double var18 = (var157 - 640.0 * var16) / 2.0;
                     double var20 = (var15 - 360.0 * var16) / 2.0;
                     var4.skipX = var18 + 510.0 * var16;
                     var4.skipY = var20 + 326.0 * var16;
                     var4.skipR = var18 + 628.0 * var16;
                     var4.skipB = var20 + 351.0 * var16;
                     var5 = call(var1, new String[]{"pose", "getMatrices", "pose"});
                     call(var5, new String[]{"pushPose", "push", "pushPose"});
                     var6 = true;
                     move(var5, var18, var20, 0.0);
                     scale(var5, var16, var16, 1.0);
                     draw(var0, var1, var4, var12);
                     Object var22 = field(var0, "font", "font");
                     boolean var23 = var2 >= var4.skipX && var2 < var4.skipR && var3 >= var4.skipY && var3 < var4.skipB;
                     fill(var1, 510, 326, 628, 351, var23 ? -1204074907 : 2016426577);
                     border(var1, 510, 326, 628, 351, var23 ? -723916801 : -1719232844);
                     text(var1, var22, var4.skip && !var4.ready ? "WAITING FOR RESULT" : "SKIP TO CARDS", 569, 335, -1577737, 0.72F);
                     double var24 = var10 < 0.78 ? 1.0 - smooth((var10 - 0.34) / 0.44) : smooth((var12 - (duration(var4.tier) - 0.28)) / 0.28);
                     if (var4.skipAt != 0L) {
                        var24 = Math.max(var24, smooth((var155 - var4.skipAt) / 2.5E8));
                     }

                     AstralVeil65.draw(var1, 640, 360, alpha(132107, var24));
                     return true;
                  }
               } else {
                  setPhase(var0, "REVEAL");
                  set(var0, "revealStart", call(var0, "now"));
                  var4.arrival = var155;
                  return false;
               }
            }
         } catch (Throwable var153) {
            if (!warned) {
               warned = true;
               System.err.println("[CobbleGacha] Starbound Capture fallback: " + var153);
               var153.printStackTrace();
            }

            SCENES.remove(var0);
            return false;
         } finally {
            if (var6) {
               try {
                  try {
                     call(var1, new String[]{"flush", "draw", "flush"});
                  } finally {
                     call(var5, new String[]{"popPose", "pop", "popPose"});
                  }
               } catch (Exception var150) {
               }
            }
         }
      } else {
         return false;
      }
   }

   public static void overlay(Object var0, Object var1) {
      if (!underlay) {
         AstralPull65.Scene var2 = SCENES.get(var0);
         if (var2 != null && var2.arrival != 0L) {
            double var3 = (System.nanoTime() - var2.arrival) / 4.0E8;
            if (!(var3 >= 1.0)) {
               try {
                  int var5 = ((Number)field(var0, "width", "width")).intValue();
                  int var6 = ((Number)field(var0, "height", "height")).intValue();
                  AstralVeil65.draw(var1, var5, var6, alpha(132107, 1.0 - smooth(var3)));
               } catch (Exception var7) {
               }
            }
         }
      }
   }

   private static void draw(Object var0, Object var1, AstralPull65.Scene var2, double var3) throws Exception {
      if (!PackOpening45.draw(var0, var1, var2, var3)) {
         int var5 = var2.ready && var3 >= 2.45 ? themeColor(var2.tier) : 8697855;
         Cosmic33.sky(var1, var3, var5, var2.ready ? var2.tier : 0);
         Cosmic33.particles(var1, var3, var2.ready ? var2.tier : 0);
         Cosmic33.quiet(var1, var3);
         drawCenterWishBody(var1, var3);
         Cosmic33.descent(var1, var3, var2.ready ? var2.tier : 0, var2.ready);
         Cosmic33.portal(var1, var3, var5, var2.ready ? var2.tier : 0);
         if (var2.ready && var3 >= 2.82) {
            drawCollision(var1, var2, var3);
            drawRaritySignature(var1, var2.tier, var3);
            drawCapture(var1, var2, var3);
            if (!var2.cue && var3 >= 2.9) {
               var2.cue = true;
               WishAudio63.reveal(var2.tier);
            }
         }

         drawImpactHandoff(var1, var3, var2.ready ? var2.tier : 0, var2.ready);
         drawCardConvergence(var1, var2, var3);
         fill(var1, 0, 0, 640, 12, -16645109);
         fill(var1, 0, 312, 640, 360, -805174261);
         Object var6 = field(var0, "font", "font");
         String var7;
         if (var3 < 0.95) {
            var7 = "THE QUIET SKY";
         } else if (var3 < 2.1) {
            var7 = "THE WISH DESCENDS";
         } else if (!var2.ready) {
            var7 = "LISTENING BEYOND THE STARS";
         } else if (var3 < 3.38) {
            var7 = "WORLDS COLLIDE";
         } else if (var3 < 4.18) {
            var7 = rarityName(var2.tier) + " SIGNAL";
         } else if (var3 < duration(var2.tier) - 0.58) {
            var7 = "CAPTURED IN LIGHT";
         } else {
            var7 = "YOUR WISH TAKES FORM";
         }

         text(var1, var6, var7, 320, 296, -2365448, 0.72F);
         if (var2.ready && var3 > 3.25 && var3 < duration(var2.tier) - 0.6) {
            int var8 = var2.tier == 4 ? legendaryColor(var3, 0) : themeColor(var2.tier);
            text(var1, var6, rarityName(var2.tier), 320, 36, 0xFF000000 | var8, var2.tier >= 3 ? 0.88F : 0.8F);
         }
      }
   }

   private static void drawSky(Object var0, double var1, int var3, int var4) throws Exception {
      call(var0, new String[]{"fillGradient", "fillGradient"}, 0, 0, 640, 360, -16579312, -15656404);
      AstralSprites65.draw(var0, "galaxy", 320.0, 170.0, 760.0, 430.0, 0.0, alpha(16777215, 0.98));
      AstralSprites65.draw(
         var0, "nebula", 164.0 + Math.sin(var1 * 0.035) * 14.0, 118.0 + Math.cos(var1 * 0.028) * 8.0, 360.0, 210.0, -0.05, alpha(16777215, 0.62)
      );
      AstralSprites65.draw(var0, "nebula", 512.0 + Math.cos(var1 * 0.03) * 12.0, 246.0 + Math.sin(var1 * 0.024) * 7.0, 330.0, 200.0, 0.06, alpha(16777215, 0.5));
      AstralSprites65.draw(var0, "spiral", 320.0, 172.0, 332.0, 188.0, var1 * 0.012, alpha(10335231, 0.2));
      AstralSprites65.draw(var0, "disc", 320.0, 176.0, 360.0, 210.0, 0.0, alpha(462875, 0.48));
      if (var1 > 2.15) {
         int var5 = var4 == 4 ? legendaryColor(var1, 0) : mix(var3, 12505087, 0.35);
         AstralSprites65.draw(var0, "disc", 320.0, 176.0, 344.0, 202.0, 0.0, alpha(var5, 0.1 + 0.04 * Math.sin(var1 * 1.4)));
         AstralSprites65.draw(var0, "spiral", 320.0, 172.0, 250.0, 140.0, -var1 * 0.018, alpha(var5, 0.12));
      }

      AstralSprites65.draw(var0, "dust", 320.0 + Math.sin(var1 * 0.012) * 12.0, 172.0 + Math.cos(var1 * 0.014) * 9.0, 700.0, 380.0, 0.0, alpha(16777215, 0.32));

      for (int var18 = 0; var18 < 92; var18++) {
         double var6 = frac(var18 * 0.61803398875 + 0.137);
         double var8 = frac(var18 * 0.38196601125 + 0.419);
         double var10 = var6 * 640.0 + Math.sin(var1 * (0.06 + var18 % 4 * 0.01) + var18 * 0.7) * (1.8 + var18 % 3);
         double var12 = 18.0 + var8 * 272.0 + Math.cos(var1 * 0.05 + var18 * 0.61) * 1.4;
         int var14 = var18 % 31 == 0 ? 2 : 1;
         double var15 = 0.2 + 0.45 * (0.5 + 0.5 * Math.sin(var1 * (1.0 + var18 % 5 * 0.1) + var18 * 1.87));
         int var17 = var4 == 4 && var18 % 15 == 0 ? legendaryColor(var1, var18) : 15857407;
         star(var0, (int)var10, (int)var12, var14, alpha(var17, var15));
      }
   }

   private static void drawConstellationField(Object var0, double var1, int var3) throws Exception {
      double var4 = 1.0 - smooth((var1 - 2.1) / 0.72);
      if (!(var4 <= 0.0)) {
         int var6 = (int)(76.0 * var4);
         constellation(var0, 78, 84, 0.68, var6);
         constellationMirror(var0, 510, 94, 0.58, (int)(var6 * 0.72));
         AstralSprites65.draw(var0, "sigil", 320.0, 176.0, 236.0, 126.0, 0.0, alpha(10993381, 0.08 * var4));
         ring(var0, 320.0, 176.0, 94.0, 44.0, 0.0, alpha(11913451, 0.12 * var4));
         ring(var0, 320.0, 176.0, 146.0, 72.0, 0.04, alpha(11913451, 0.07 * var4));
      }
   }

   private static void drawQuietAlignment(Object var0, double var1) throws Exception {
      double var3 = smooth(var1 / 1.15);
      if (!(var3 <= 0.0)) {
         double var5 = 0.5 + 0.5 * Math.sin(var1 * 1.8);
         AstralSprites65.draw(
            var0, "sigil", 320.0, 172.0, 152.0 + 48.0 * var3, 86.0 + 26.0 * var3, 0.03 * Math.sin(var1 * 0.9), alpha(14149631, 0.24 + 0.11 * var3)
         );
         glow(var0, 320, 172, (int)(28.0 + 28.0 * var3 + 6.0 * var5), alpha(11063807, 0.24 + 0.13 * var3));
         ring(var0, 320.0, 172.0, 32.0 + 54.0 * var3, 16.0 + 28.0 * var3, 0.04 * Math.sin(var1), alpha(14280447, 0.38 * (1.0 - 0.24 * var3)));
         ring(var0, 320.0, 172.0, 48.0 + 83.0 * var3, 24.0 + 40.0 * var3, -0.06 * Math.sin(var1 * 0.8), alpha(7515903, 0.24 * var3));
      }
   }

   private static void drawCenterWishBody(Object var0, double var1) throws Exception {
      if (!(var1 >= 2.88)) {
         double var3 = smooth(var1 / 1.15);
         double var5 = 0.5 + 0.5 * Math.sin(var1 * 1.8);
         double var7 = smooth((var1 - 2.36) / 0.08);
         double var9 = smooth((var1 - 2.4) / 0.12);
         double var11 = smooth((var1 - 2.56) / 0.24);
         double var13 = 1.0 - var11;
         double var15 = smooth((var1 - 2.04) / 0.26) * (1.0 - 0.35 * var7);
         double var17 = Math.sin(var1 * 50.0) * 1.8 * var15 * (1.0 - var11);
         if (var13 > 0.01) {
            double var19 = 4.85 + 1.25 * var3 + 0.24 * var5;
            double var21 = var19 * (1.0 - 0.08 * var15 - 0.18 * var9);
            double var23 = 4.0 * var15 + 12.0 * var9 + 30.0 * var11;
            drawWish(var0, 320 + (int)var17, 172, var21, var23);
         }

         if (var15 > 0.0) {
            glow(var0, 320, 172, (int)(18.0 + 22.0 * var15 + 26.0 * var7), alpha(12312063, (0.14 + 0.24 * var15 + 0.18 * var7) * Math.max(0.2, var13)));
            ring(
               var0,
               320.0,
               172.0,
               24.0 + 16.0 * var15 + 20.0 * var7,
               10.0 + 8.0 * var15 + 8.0 * var7,
               0.0,
               alpha(14083839, (0.16 + 0.16 * var15 + 0.12 * var7) * Math.max(0.2, var13))
            );
         }

         if (var7 > 0.0) {
            for (int var29 = 0; var29 < 14; var29++) {
               double var20 = var29 * 2.39996323 + var1 * 0.45;
               double var22 = 10.0 + var9 * 18.0 + var11 * (70 + var29 % 4 * 12);
               double var24 = 320.0 + Math.cos(var20) * var22;
               double var26 = 172.0 + Math.sin(var20) * var22 * 0.58;
               int var28 = var29 % 3 == 0 ? 16777215 : (var29 % 2 == 0 ? 11459839 : 14206719);
               star(var0, (int)var24, (int)var26, var29 % 5 == 0 ? 2 : 1, alpha(var28, (0.2 + 0.38 * var11) * (1.0 - 0.45 * var11)));
               if (var29 % 2 == 0) {
                  shard(var0, var24, var26, var20, 6.0 + 4.0 * var11, var28, 0.16 + 0.26 * var11);
               }
            }
         }
      }
   }

   private static void drawImpactHandoff(Object var0, double var1, int var3, boolean var4) throws Exception {
      if (!(var1 < 2.34) && !(var1 > 2.92)) {
         int var5 = var4 && var3 > 0 ? themeColor(var3) : 11063807;
         int var6 = var4 && var3 == 4 ? legendaryColor(var1, 1) : mix(var5, 16777215, 0.3);
         double var7 = smooth((var1 - 2.36) / 0.06);
         double var9 = smooth((var1 - 2.38) / 0.04) * (1.0 - smooth((var1 - 2.48) / 0.05));
         double var11 = smooth((var1 - 2.45) / 0.06) * (1.0 - smooth((var1 - 2.64) / 0.09));
         double var13 = smooth((var1 - 2.52) / 0.16);
         double var15 = 1.0 - smooth((var1 - 2.82) / 0.1);
         if (!(var15 <= 0.0)) {
            if (var9 > 0.0) {
               AstralSprites65.draw(var0, "impact_lines", 320.0, 172.0, 620.0, 350.0, 0.0, alpha(16777215, 0.48 * var9));
               AstralSprites65.draw(var0, "impact_core", 320.0, 172.0, 130.0, 130.0, 0.0, alpha(var6, 0.92 * var9));
               flare(var0, 320.0, 172.0, 210.0, alpha(16777215, 0.68 * var9));
               fill(var0, 0, 12, 640, 312, alpha(16777215, 0.2 * var9));
            }

            if (var11 > 0.0) {
               AstralSprites65.draw(var0, "impact_core", 320.0, 172.0, 176.0, 176.0, var1 * 0.15, alpha(16777215, 0.82 * var11));
               AstralSprites65.draw(var0, "burst", 320.0, 172.0, 156.0, 156.0, 0.0, alpha(var6, 0.48 * var11));
               glow(var0, 320, 172, 92, alpha(16777215, 0.58 * var11));
            }

            if (var7 > 0.0) {
               flare(var0, 320.0, 172.0, 110.0 + 170.0 * var13, alpha(16777215, (0.18 + 0.34 * var13) * var15));
               AstralSprites65.draw(var0, "burst", 320.0, 172.0, 74.0 + 168.0 * var13, 74.0 + 168.0 * var13, 0.0, alpha(var6, (0.16 + 0.34 * var13) * var15));

               for (int var17 = 0; var17 < 5; var17++) {
                  double var18 = Math.max(0.0, var13 - var17 * 0.1) / Math.max(0.001, 1.0 - var17 * 0.1);
                  if (!(var18 <= 0.0)) {
                     double var20 = 18.0 + var18 * (68 + var17 * 20);
                     ring(var0, 320.0, 172.0, var20, var20 * 0.4, 0.0, alpha(var6, (0.34 - var17 * 0.05) * (1.0 - var18) * var15));
                  }
               }

               for (int var27 = 0; var27 < 20; var27++) {
                  double var28 = var27 * 2.39996323 + var1 * 0.3;
                  double var29 = 12.0 + var13 * (100 + var27 % 4 * 17);
                  double var22 = 320.0 + Math.cos(var28) * var29;
                  double var24 = 172.0 + Math.sin(var28) * var29 * 0.58;
                  int var26 = var27 % 4 == 0 ? 16777215 : var6;
                  star(var0, (int)var22, (int)var24, var27 % 5 == 0 ? 2 : 1, alpha(var26, (0.2 + 0.44 * var13) * var15));
                  if (var27 % 2 == 0) {
                     shard(var0, var22, var24, var28, 6.0 + 5.0 * var13, var26, (0.12 + 0.3 * var13) * var15);
                  }
               }
            }
         }
      }
   }

   private static void drawDescent(Object var0, double var1, int var3, boolean var4) throws Exception {
      double var5 = (var1 - 1.28) / 1.1;
      if (!(var5 <= 0.0)) {
         double var7 = smooth(Math.min(1.0, var5));
         double var9 = smooth((var1 - 2.36) / 0.08);
         double var11 = 1.0 - smooth((var1 - 2.67) / 0.14);
         if (!(var11 <= 0.0)) {
            double var13 = 512.0;
            double var15 = 42.0;
            double var17 = 320.0;
            double var19 = 172.0;
            double var21 = lerp(var13, var17, var7) + Math.sin(var7 * Math.PI) * 46.0 * (1.0 - var7);
            double var23 = lerp(var15, var19, var7) - Math.sin(var7 * Math.PI) * 24.0 * (1.0 - var7);
            if (var5 >= 1.0) {
               var21 = var17;
               var23 = var19;
            }

            double var25 = var17 - var13 + 144.51326206513048 * Math.cos(var7 * Math.PI);
            double var27 = var19 - var15 - 75.39822368615503 * Math.cos(var7 * Math.PI);
            double var29 = Math.atan2(var27, var25);
            double var31 = Math.cos(var29);
            double var33 = Math.sin(var29);
            double var35 = -var33;
            double var37 = var31;
            int var39 = var4 && var3 > 0 ? themeColor(var3) : 15003135;
            int var40 = var4 && var3 == 4 ? legendaryColor(var1, 1) : mix(var39, 16777215, 0.35);
            double var41 = 1.0 - var9;
            if (var41 > 0.01) {
               double var43 = var21 - var31 * 12.0;
               double var45 = var23 - var33 * 12.0;
               double var47 = var21 - var31 * 154.0;
               double var49 = var23 - var33 * 154.0;
               line(var0, var47, var49, var43, var45, alpha(var40, 0.34 * var41));
               line(var0, var21 - var31 * 126.0, var23 - var33 * 126.0, var43, var45, alpha(var40, 0.52 * var41));
               line(var0, var21 - var31 * 94.0, var23 - var33 * 94.0, var21 - var31 * 14.0, var23 - var33 * 14.0, alpha(16777215, 0.66 * var41));

               for (int var51 = 0; var51 < 3; var51++) {
                  double var52 = (var51 - 1) * 5.5;
                  double var54 = 76 + var51 * 21;
                  int var56 = var4 && var3 == 4 ? legendaryColor(var1, var51 + 2) : mix(var39, 16777215, 0.28 + var51 * 0.12);
                  double var57 = var21 - var31 * var54 + var35 * var52;
                  double var59 = var23 - var33 * var54 + var37 * var52;
                  double var61 = var21 - var31 * (19.0 + var51 * 2) + var35 * var52 * 0.15;
                  double var63 = var23 - var33 * (19.0 + var51 * 2) + var37 * var52 * 0.15;
                  line(var0, var57, var59, var61, var63, alpha(var56, (0.16 + var51 * 0.04) * var41));
               }
            }

            for (int var65 = 0; var65 < 7; var65++) {
               double var44 = 18 + var65 * 10;
               double var46 = Math.sin(var65 * 1.7 + var1 * 2.1) * (4.0 + var65 * 0.8);
               double var48 = var21 - var31 * var44 + var35 * var46;
               double var50 = var23 - var33 * var44 + var37 * var46;
               int var67 = var4 && var3 == 4 ? legendaryColor(var1, var65 + 1) : mix(var39, 16777215, 0.55);
               star(var0, (int)var48, (int)var50, var65 < 2 ? 2 : 1, alpha(var67, (0.26 - var65 * 0.024) * var41));
            }

            double var66 = 1.0 + 0.75 * var9;
            glow(var0, (int)var21, (int)var23, (int)((24.0 + 23.0 * var7) * var66), alpha(var39, (0.72 + 0.16 * var9) * var11));
            flare(var0, var21, var23, 74.0 + 52.0 * var9, alpha(16777215, (0.34 + 0.28 * var9) * var11));
            ring(var0, var21, var23, 16.0 + 7.0 * var7 + 8.0 * var9, 8.0 + 4.0 * var7 + 4.0 * var9, -var29, alpha(var40, (0.24 + 0.18 * var9) * var11));
            star(var0, (int)var21, (int)var23, var9 > 0.2 ? 6 : 4, alpha(16777215, 0.99 * var11));
         }
      }
   }

   private static void drawPortal(Object var0, double var1, int var3, int var4) throws Exception {
      double var5 = smooth((var1 - 1.95) / 0.92);
      if (!(var5 <= 0.0)) {
         int var7 = var4 == 4 ? legendaryColor(var1, 1) : var3;
         glow(var0, 320, 175, (int)(54.0 + 78.0 * var5), alpha(var7, 0.18 + 0.1 * (0.5 + 0.5 * Math.sin(var1 * 2.6))));
         AstralSprites65.draw(
            var0, "spiral", 320.0, 175.0, 192.0 + 82.0 * var5, 108.0 + 40.0 * var5, -var1 * 0.06, alpha(mix(var7, 16777215, 0.3), 0.24 * var5)
         );
         AstralSprites65.draw(var0, "sigil", 320.0, 175.0, 172.0 + 70.0 * var5, 90.0 + 36.0 * var5, var1 * 0.03, alpha(15787989, 0.16 * var5));
         ring(var0, 320.0, 175.0, 48.0 + var5 * 62.0, 22.0 + var5 * 26.0, var1 * 0.1, alpha(var7, 0.24));
         ring(var0, 320.0, 175.0, 78.0 + var5 * 92.0, 36.0 + var5 * 42.0, -var1 * 0.08, alpha(mix(var7, 16777215, 0.2), 0.18));
      }
   }

   private static void drawCollision(Object var0, AstralPull65.Scene var1, double var2) throws Exception {
      double var4 = var2 - 2.72;
      double var6 = Math.exp(-var4 * 4.6);
      int var8 = themeColor(var1.tier);
      int var9 = var1.tier == 4 ? legendaryColor(var2, 0) : var8;
      AstralSprites65.draw(var0, "burst", 320.0, 172.0, 198 + var1.tier * 24, 198 + var1.tier * 24, 0.0, alpha(var9, 0.34 + 0.18 * var6));
      glow(var0, 320, 172, 84 + var1.tier * 22, alpha(var8, 0.38 + 0.24 * var6));
      flare(var0, 320.0, 172.0, 186 + var1.tier * 22, alpha(16777215, 0.2 + 0.12 * var6));
      fill(var0, 0, 12, 640, 312, alpha(var8, var6 * (0.032 + var1.tier * 0.014)));

      for (int var10 = 0; var10 < 2 + var1.tier; var10++) {
         double var11 = (var4 - var10 * 0.1) / (1.2 + var1.tier * 0.05);
         if (!(var11 <= 0.0) && !(var11 >= 1.0)) {
            double var13 = 22.0 + easeOut(var11) * (180 + var1.tier * 12);
            int var15 = var1.tier == 4 ? legendaryColor(var2, var10 + 1) : var8;
            ring(var0, 320.0, 172.0, var13, var13 * 0.54, var10 * 0.04, alpha(var15, (1.0 - var11) * (0.28 + 0.05 * var1.tier)));
         }
      }

      int var25 = 14 + var1.tier * 8;

      for (int var26 = 0; var26 < var25; var26++) {
         double var12 = var26 * 2.399963229728653 + var26 % 4 * 0.15;
         double var14 = 68 + var26 % 7 * 11 + var1.tier * 7;
         double var16 = 8.0 + var4 * var14;
         double var18 = 320.0 + Math.cos(var12) * var16;
         double var20 = 172.0 + Math.sin(var12) * var16 * 0.56;
         if (!(var18 < -40.0) && !(var18 > 680.0) && !(var20 < -20.0) && !(var20 > 340.0)) {
            int var22 = var1.tier == 4 ? legendaryColor(var2, var26) : (var26 % 3 == 0 ? 16777215 : var8);
            double var23 = Math.max(0.0, 1.0 - var4 / (1.3 + var1.tier * 0.1));
            line(
               var0,
               var18,
               var20,
               var18 - Math.cos(var12) * (9 + var1.tier * 2),
               var20 - Math.sin(var12) * (9 + var1.tier * 2) * 0.56,
               alpha(var22, var23 * 0.66)
            );
            if (var26 % 3 == 0) {
               shard(var0, var18, var20, var12 + (Math.PI / 2), 7 + var26 % 2 * 3 + var1.tier * 0.3, var22, var23 * 0.52);
            }

            if (var26 % 5 == 0) {
               star(var0, (int)var18, (int)var20, 1, alpha(16777215, var23 * 0.65));
            }
         }
      }

      AstralSprites65.draw(var0, "dust", 320.0, 172.0, 240.0, 140.0, var2 * 0.05, alpha(16777215, 0.18));
      if (var6 > 0.04) {
         AstralSprites65.draw(var0, "beam", 320.0, 172.0, 32 + var1.tier * 4, 214 + var1.tier * 16, 0.0, alpha(var8, var6 * 0.38));
      }
   }

   private static void drawRaritySignature(Object var0, int var1, double var2) throws Exception {
      double var4 = smooth((var2 - 3.02) / 0.6);
      double var6 = 1.0 - smooth((var2 - 5.25) / 1.12);
      if (!(var4 <= 0.0) && !(var6 <= 0.0)) {
         int var8 = themeColor(var1);
         switch (var1) {
            case 0:
               ring(var0, 320.0, 172.0, 90.0, 44.0, 0.0, alpha(13490408, 0.15 * var4 * var6));
               AstralSprites65.draw(var0, "sigil", 320.0, 172.0, 160.0, 90.0, 0.0, alpha(14081512, 0.08 * var4 * var6));
               break;
            case 1:
               for (int var28 = 0; var28 < 12; var28++) {
                  double var33 = frac(var28 * 0.371 + var2 * 0.12);
                  double var37 = 104.0 + frac(var28 * 0.613) * 430.0;
                  double var39 = 44.0 + var33 * 210.0;
                  line(var0, var37, var39 - 16.0, var37 - 4.0, var39 + 8.0, alpha(var28 % 3 == 0 ? 14678015 : var8, (0.18 + 0.3 * var33) * var4 * var6));
               }

               ring(var0, 320.0, 173.0, 120.0, 54.0, var2 * 0.08, alpha(9363455, 0.26 * var4 * var6));
               break;
            case 2:
               for (int var27 = 0; var27 < 2; var27++) {
                  int var32 = var27 == 0 ? 13789183 : 8288511;

                  for (int var34 = 0; var34 < 26; var34++) {
                     double var36 = var34 / 26.0;
                     double var38 = (var34 + 1) / 26.0;
                     double var16 = var2 * 1.75 + var27 * Math.PI + var36 * Math.PI * 2.9;
                     double var18 = var2 * 1.75 + var27 * Math.PI + var38 * Math.PI * 2.9;
                     double var20 = 40.0 + var36 * 118.0;
                     double var22 = 40.0 + var38 * 118.0;
                     line(
                        var0,
                        320.0 + Math.cos(var16) * var20,
                        172.0 + Math.sin(var16) * var20 * 0.46,
                        320.0 + Math.cos(var18) * var22,
                        172.0 + Math.sin(var18) * var22 * 0.46,
                        alpha(var32, 0.26 * (1.0 - var36) * var4 * var6)
                     );
                  }
               }

               glow(var0, 320, 172, 110, alpha(11688191, 0.13 * var4 * var6));
               break;
            case 3:
               for (int var25 = 0; var25 < 18; var25++) {
                  double var30 = var25 * Math.PI * 2.0 / 18.0 + var2 * 0.08;
                  double var12 = 78.0;
                  double var14 = var12 + (var25 % 2 == 0 ? 38 : 18) * var4;
                  line(
                     var0,
                     320.0 + Math.cos(var30) * var12,
                     172.0 + Math.sin(var30) * var12 * 0.5,
                     320.0 + Math.cos(var30) * var14,
                     172.0 + Math.sin(var30) * var14 * 0.5,
                     alpha(var25 % 3 == 0 ? 16773282 : 16758062, 0.4 * var4 * var6)
                  );
               }

               for (int var26 = 0; var26 < 8; var26++) {
                  double var31 = -var2 * 0.48 + var26 * Math.PI * 2.0 / 8.0;
                  double var35 = 118.0;
                  shard(
                     var0,
                     320.0 + Math.cos(var31) * var35,
                     172.0 + Math.sin(var31) * var35 * 0.47,
                     var31 + (Math.PI / 2),
                     11 + var26 % 2 * 3,
                     16765545,
                     0.58 * var4 * var6
                  );
               }
               break;
            default:
               for (int var9 = 0; var9 < 3; var9++) {
                  double var10 = 88 + var9 * 28 + 4.0 * Math.sin(var2 * 1.2 + var9);
                  ring(
                     var0,
                     320.0,
                     172.0,
                     var10,
                     var10 * 0.48,
                     (var9 % 2 == 0 ? 1 : -1) * var2 * (0.06 + var9 * 0.01),
                     alpha(legendaryColor(var2, var9), 0.32 * var4 * var6)
                  );
               }

               for (int var24 = 0; var24 < 2; var24++) {
                  for (int var29 = 0; var29 < 22; var29++) {
                     double var11 = var29 / 22.0;
                     double var13 = (var29 + 1) / 22.0;
                     double var15 = var2 * (1.0 + var24 * 0.1) + var24 * 2.0 + var11 * Math.PI * 2.2;
                     double var17 = var2 * (1.0 + var24 * 0.1) + var24 * 2.0 + var13 * Math.PI * 2.2;
                     double var19 = 58.0 + var11 * 150.0;
                     double var21 = 58.0 + var13 * 150.0;
                     int var23 = legendaryColor(var2, var29 + var24 * 3);
                     line(
                        var0,
                        320.0 + Math.cos(var15) * var19,
                        172.0 + Math.sin(var15) * var19 * 0.45,
                        320.0 + Math.cos(var17) * var21,
                        172.0 + Math.sin(var17) * var21 * 0.45,
                        alpha(var23, 0.22 * (1.0 - var11) * var4 * var6)
                     );
                  }
               }

               glow(var0, 320, 172, 148, alpha(16777215, 0.14 * var4 * var6));
         }
      }
   }

   private static void drawCapture(Object var0, AstralPull65.Scene var1, double var2) throws Exception {
      double var4 = smooth((var2 - 4.15) / 0.88);
      if (!(var4 <= 0.0)) {
         int var6 = var1.tier;
         int var7 = themeColor(var6);
         double var8 = captureY(var6, var2);
         double var10 = impactLocal(var6, var2);
         double var12 = smooth(var10 / 0.24);
         double var14 = smooth((var10 - 0.24) / 0.18);
         double var16 = smooth((var10 - 0.38) / 0.18);
         double var18 = smooth((var10 - 0.54) / 0.26);
         double var20 = 1.0 - var18;
         double var22 = 1.0 - smooth((var2 - (duration(var6) - 0.04)) / 0.1);
         if (!(var22 <= 0.0)) {
            double var24 = 0.16 + 0.84 * Math.min(1.03, easeBack(var4));
            double var26 = var12 > 0.0 ? Math.sin(var2 * 52.0) * 1.7 * var12 * (1.0 - var16 * 0.35) : 0.0;
            double var28 = 1.0 + 0.24 * var12 - 0.1 * var14;
            double var30 = 1.0 - 0.18 * var12 - 0.03 * var14;
            double var32 = 1.0 + 0.18 * var14 + 0.32 * var16;
            double var34 = (var6 >= 4 ? 76 : (var6 >= 3 ? 72 : 68)) * var24 * var22;
            double var36 = var34 * var28 * (1.0 + 0.04 * var14 + 0.08 * var16);
            double var38 = var34 * var30 * (1.0 + 0.02 * var14 + 0.02 * var16);
            double var40 = 320.0 + var26;
            double var42 = smooth((var2 - 3.98) / 0.55) * (1.0 - smooth((var2 - 6.1) / 0.95));
            if (var42 > 0.0) {
               AstralSprites65.draw(
                  var0,
                  "beam",
                  var40,
                  150.0,
                  30 + var6 * 4 + 18.0 * var12 + 16.0 * var16,
                  222 + var6 * 20,
                  0.0,
                  alpha(var6 == 4 ? legendaryColor(var2, 4) : var7, (0.28 + 0.2 * var12 + 0.18 * var14 + 0.16 * var16) * var42)
               );
            }

            AstralSprites65.draw(
               var0,
               "sigil",
               320.0,
               220.0,
               164.0 + 22.0 * var12 + 40.0 * var14 + 60.0 * var16,
               62.0 + 8.0 * var12 + 18.0 * var14 + 24.0 * var16,
               var2 * 0.03,
               alpha(15195592, 0.16 * var4 * var22)
            );
            ring(
               var0,
               320.0,
               219.0,
               42.0 + 4.0 * Math.sin(var2 * 1.6) + 16.0 * var14 + 18.0 * var16,
               10.0 + 4.0 * var14 + 4.0 * var16,
               var2 * 0.12,
               alpha(var7, 0.24 * var4 * var22)
            );
            ring(
               var0,
               320.0,
               219.0,
               70.0 + 6.0 * Math.sin(var2 * 1.2 + 1.0) + 22.0 * var14 + 28.0 * var16,
               18.0 + 6.0 * var14 + 8.0 * var16,
               -var2 * 0.08,
               alpha(mix(var7, 16777215, 0.2), 0.17 * var4 * var22)
            );
            flare(
               var0,
               var40,
               var8,
               136.0 + 54.0 * var12 + 94.0 * var14 + 144.0 * var16,
               alpha(16777215, (0.16 + 0.14 * var12 + 0.3 * var14 + 0.3 * var16) * var22)
            );
            glow(
               var0,
               (int)var40,
               (int)var8,
               (int)(58.0 + 28.0 * var12 + 60.0 * var14 + 96.0 * var16),
               alpha(var7, (0.16 + 0.14 * var12 + 0.2 * var14 + 0.24 * var16) * var22)
            );
            double var44 = 1.0 - smooth((var2 - 4.42) / 0.58);
            if (var44 > 0.0 && var14 < 0.98) {
               for (int var46 = 0; var46 < 12 + var6 * 5; var46++) {
                  double var47 = var46 * 2.39996323 + var2 * 0.56;
                  double var49 = 34.0 + var44 * (82 + var46 % 4 * 9) * (1.0 - 0.4 * var14);
                  double var51 = var40 + Math.cos(var47) * var49;
                  double var53 = var8 + Math.sin(var47) * var49 * 0.54;
                  int var55 = var6 == 4 ? legendaryColor(var2, var46) : var7;
                  line(var0, var51, var53, var40 + Math.cos(var47) * 18.0, var8 + Math.sin(var47) * 10.0, alpha(var55, 0.28 * var44 * (1.0 - var14 * 0.7)));
                  if (var46 % 4 == 0) {
                     shard(var0, var51, var53, var47, 8 + var46 % 2 * 2, var55, 0.3 * var44 * (1.0 - var14 * 0.5));
                  }
               }
            }

            int var59 = var6 == 4 ? legendaryColor(var2, 2) : mix(var7, 16777215, 0.34);
            if (var10 > 0.14) {
               double var60 = smooth((var10 - 0.18) / 0.07) * (1.0 - smooth((var10 - 0.42) / 0.16));
               if (var60 > 0.0) {
                  fill(var0, 0, 0, 640, 360, alpha(16777215, 0.18 * var60));
               }

               AstralSprites65.draw(
                  var0,
                  "burst",
                  var40,
                  var8,
                  90.0 + 118.0 * var14 + 54.0 * var16,
                  90.0 + 118.0 * var14 + 54.0 * var16,
                  0.0,
                  alpha(var59, (0.18 + 0.26 * var14 + 0.16 * var16) * var22)
               );
               flare(var0, var40, var8, 110.0 + 170.0 * var14 + 120.0 * var16, alpha(16777215, (0.22 + 0.36 * var14 + 0.18 * var16) * var22));

               for (int var62 = 0; var62 < 5; var62++) {
                  double var50 = Math.max(0.0, var16 - var62 * 0.09) / Math.max(0.001, 1.0 - var62 * 0.09);
                  if (!(var50 <= 0.0)) {
                     double var52 = 20.0 + var50 * (68 + var62 * 18);
                     ring(var0, var40, var8, var52, var52 * 0.38, 0.0, alpha(var59, (0.3 - var62 * 0.05) * (1.0 - var50) * var22));
                  }
               }

               for (int var63 = 0; var63 < 18 + var6 * 6; var63++) {
                  double var65 = var63 * 2.39996323 + var2 * 0.28;
                  double var67 = 14.0 + var16 * (104 + var63 % 4 * 18);
                  double var54 = var40 + Math.cos(var65) * var67;
                  double var56 = var8 + Math.sin(var65) * var67 * 0.58;
                  int var58 = var6 == 4 ? legendaryColor(var2, var63 + 3) : mix(var7, 16777215, 0.28);
                  star(var0, (int)var54, (int)var56, var63 % 4 == 0 ? 2 : 1, alpha(var58, 0.78 * (1.0 - var18 * 0.66) * var22));
                  if (var63 % 2 == 0) {
                     shard(var0, var54, var56, var65, 7.0 + var63 % 3 * 2.5, var58, 0.46 * (1.0 - var18 * 0.5) * var22);
                  }
               }
            }

            AstralSprites65.draw(
               var0,
               "dust",
               var40,
               var8,
               180.0 + 60.0 * var12 + 88.0 * var14 + 120.0 * var16,
               114.0 + 28.0 * var14 + 40.0 * var16,
               -var2 * 0.04,
               alpha(16777215, (0.12 + 0.16 * var12 + 0.18 * var14 + 0.18 * var16) * var22)
            );
            double var61 = 0.99 * var22 * (1.0 - smooth((var10 - 0.4) / 0.28));
            if (var36 > 1.0 && var38 > 1.0 && var61 > 0.01) {
               AstralSprites65.draw(
                  var0,
                  "disc",
                  var40,
                  var8,
                  var36 * 1.55 * var32,
                  var38 * 0.68 * var32,
                  0.0,
                  alpha(var7, (0.16 + 0.06 * var12 + 0.08 * var14 + 0.08 * var16) * var22)
               );
               glow(
                  var0,
                  (int)var40,
                  (int)var8,
                  (int)(Math.max(var36, var38) * (1.45 + 0.1 * var14 + 0.18 * var16)),
                  alpha(var7, (0.22 + 0.08 * var12 + 0.1 * var14 + 0.12 * var16) * var22)
               );
               AstralSprites65.draw(var0, "capture_ball", var40, var8, var36, var38, Math.sin((var2 - 4.15) * 1.1) * 0.034, alpha(16777215, var61));
               glow(
                  var0,
                  (int)var40,
                  (int)var8,
                  (int)(8 + var6 * 2 + 12.0 * var12 + 16.0 * var14 + 20.0 * var16),
                  alpha(var6 == 4 ? legendaryColor(var2, 2) : var7, (0.54 + 0.08 * var12 + 0.1 * var14 + 0.12 * var16) * var22)
               );
               star(var0, (int)var40, (int)var8, var6 >= 3 ? 2 : 1, alpha(16777215, (0.82 + 0.08 * var12 + 0.08 * var14) * var22));
            }

            if (var6 == 4) {
               double var64 = smooth((var2 - 4.56) / 0.36) * (1.0 - smooth((var2 - 6.3) / 0.7));

               for (int var66 = 0; var66 < 6; var66++) {
                  double var68 = var66 * Math.PI * 2.0 / 6.0 + var2 * 0.25;
                  double var69 = 66.0 + 12.0 * var14 + 20.0 * var16;
                  star(
                     var0,
                     (int)(var40 + Math.cos(var68) * var69),
                     (int)(var8 + Math.sin(var68) * var69 * 0.58),
                     2,
                     alpha(legendaryColor(var2, var66), 0.64 * var64 * var22)
                  );
               }
            }
         }
      }
   }

   private static void drawCardConvergence(Object var0, AstralPull65.Scene var1, double var2) throws Exception {
      if (var1.ready) {
         double var4 = impactStart(var1.tier) + 0.58;
         if (!(var2 <= var4)) {
            double var6 = smooth((var2 - var4) / 0.62);
            int var8 = Math.min(10, var1.count);
            int var9 = themeColor(var1.tier);
            double var10 = captureY(var1.tier, var2);
            glow(var0, 320, (int)var10, (int)(98.0 + 220.0 * var6), alpha(var9, 0.28 * (1.0 - var6)));
            flare(var0, 320.0, var10, 170.0 + 130.0 * (1.0 - var6), alpha(16777215, 0.24 * (1.0 - var6)));

            for (int var12 = 0; var12 < var8; var12++) {
               double var13 = var12 * Math.PI * 2.0 / var8 - (Math.PI / 2);
               double var15 = 4.0 + 104.0 * var6;
               int var17 = (int)(320.0 + Math.cos(var13) * var15);
               int var18 = (int)(var10 + Math.sin(var13) * var15 * 0.5);
               int var19 = (int)(2.0 + 34.0 * var6);
               int var20 = (int)(4.0 + 47.0 * var6);
               double var21 = Math.min(1.0, smooth((var6 - 0.1) / 0.16)) * (1.0 - 0.04 * var12 / Math.max(1, var8));
               fill(var0, var17 - var19 / 2, var18 - var20 / 2, var17 + var19 / 2, var18 + var20 / 2, alpha(1253951, 0.92 * var21));
               border(
                  var0,
                  var17 - var19 / 2,
                  var18 - var20 / 2,
                  var17 + var19 / 2,
                  var18 + var20 / 2,
                  alpha(var1.tier == 4 ? legendaryColor(var2, var12) : mix(var9, 16777215, 0.32), 0.92 * var21)
               );
               star(var0, var17, var18, 2, alpha(15661055, 0.92 * var21));
            }

            if (var6 < 0.18) {
               double var23 = (1.0 - smooth(var6 / 0.18)) * 0.08;
               fill(var0, 0, 0, 640, 360, alpha(16777215, var23));
            }
         }
      }
   }

   private static void drawWish(Object var0, int var1, int var2, double var3, double var5) throws Exception {
      if (wish == null) {
         Class var7 = Class.forName("com.cobbleserverutils.ModItems");
         Object var8 = var7.getMethod("getARCEUS_WISH").invoke(var7.getField("INSTANCE").get(null));
         wish = call(var8, new String[]{"getDefaultInstance", "getDefaultStack", "getDefaultInstance"});
      }

      Object var10 = call(var0, new String[]{"pose", "getMatrices", "pose"});
      wishHalf(var0, var10, var1, var2, var3 * (1.0 - 0.7 * smooth(var5 / 21.0)));
      if (var5 > 1.0) {
         double var11 = smooth(var5 / 21.0);
         glow(var0, var1, var2, (int)(12.0 + var11 * 42.0), alpha(12312063, 0.53));
         ring(var0, var1, var2, 6.0 + var11 * 55.0, 3.0 + var11 * 29.0, 0.0, alpha(13426175, 0.66));
      }
   }

   private static void wishHalf(Object var0, Object var1, double var2, double var4, double var6) throws Exception {
      call(var1, new String[]{"pushPose", "push", "pushPose"});

      try {
         move(var1, var2 - 8.0 * var6, var4 - 8.0 * var6, 0.0);
         scale(var1, var6, var6, 1.0);
         call(var0, new String[]{"renderItem", "drawItem", "renderItem"}, wish, 0, 0);
         call(var0, new String[]{"flush", "draw", "flush"});
      } finally {
         call(var1, new String[]{"popPose", "pop", "popPose"});
      }
   }

   private static void shard(Object var0, double var1, double var3, double var5, double var7, int var9, double var10) throws Exception {
      AstralSprites65.draw(var0, "shard", var1, var3, var7 * 2.8, var7 * 2.8, var5, alpha(var9, var10));
      glow(var0, (int)var1, (int)var3, Math.max(2, (int)(var7 * 0.38)), alpha(var9, var10 * 0.18));
   }

   private static void flare(Object var0, double var1, double var3, double var5, int var7) throws Exception {
      AstralSprites65.draw(var0, "flare", var1, var3, var5, var5, 0.0, var7);
   }

   private static void trailToPoint(Object var0, double var1, double var3, double var5, double var7, double var9, int var11) throws Exception {
      if (var11 >>> 24 != 0 && !(var5 <= 0.0)) {
         double var12 = var1 - Math.cos(var9) * (var5 * 0.5);
         double var14 = var3 - Math.sin(var9) * (var5 * 0.5);
         AstralSprites65.draw(var0, "comet_tail", var12, var14, var5, var7, var9, var11);
      }
   }

   private static void trailCoreToPoint(Object var0, double var1, double var3, double var5, double var7, double var9, int var11) throws Exception {
      if (var11 >>> 24 != 0 && !(var5 <= 0.0)) {
         double var12 = var1 - Math.cos(var9) * (var5 * 0.5);
         double var14 = var3 - Math.sin(var9) * (var5 * 0.5);
         AstralSprites65.draw(var0, "comet_tail_core", var12, var14, var5, var7, var9, var11);
      }
   }

   private static double captureY(int var0, double var1) {
      double var3 = smooth((var1 - 4.15) / 0.88);
      double var5 = easeOut(var3);
      double var7 = 1.0 - smooth((var1 - (duration(var0) - 0.62)) / 0.54);
      double var9 = Math.sin((var1 - 4.15) * 1.9) * 2.4 * Math.max(0.0, var7);
      return 214.0 - 40.0 * var5 + var9;
   }

   private static double impactProgress(int var0, double var1) {
      double var3 = duration(var0) - 1.08;
      return smooth((var1 - var3) / 0.26);
   }

   private static double impactStart(int var0) {
      return duration(var0) - 1.02;
   }

   private static double impactLocal(int var0, double var1) {
      return var1 - impactStart(var0);
   }

   private static int themeColor(int var0) {
      return switch (var0) {
         case 1 -> 5226495;
         case 2 -> 12934399;
         case 3 -> 16758062;
         case 4 -> 16773828;
         default -> 13161960;
      };
   }

   private static String rarityName(int var0) {
      return switch (var0) {
         case 1 -> "RARE";
         case 2 -> "EPIC";
         case 3 -> "ULTRA";
         case 4 -> "LEGENDARY";
         default -> "COMMON";
      };
   }

   private static int legendaryColor(double var0, int var2) {
      int var3 = LEGENDARY_PALETTE[Math.floorMod(var2 + (int)Math.floor(var0 * 1.55), LEGENDARY_PALETTE.length)];
      int var4 = LEGENDARY_PALETTE[Math.floorMod(var2 + (int)Math.floor(var0 * 1.55) + 1, LEGENDARY_PALETTE.length)];
      return mix(var3, var4, frac(var0 * 1.55));
   }

   private static int alpha(int var0, double var1) {
      int var3 = (int)Math.round(Math.max(0.0, Math.min(1.0, var1)) * 255.0);
      return var3 << 24 | var0 & 16777215;
   }

   private static int mix(int var0, int var1, double var2) {
      var2 = Math.max(0.0, Math.min(1.0, var2));
      int var4 = var0 >> 16 & 0xFF;
      int var5 = var0 >> 8 & 0xFF;
      int var6 = var0 & 0xFF;
      int var7 = var1 >> 16 & 0xFF;
      int var8 = var1 >> 8 & 0xFF;
      int var9 = var1 & 0xFF;
      int var10 = (int)Math.round(var4 + (var7 - var4) * var2);
      int var11 = (int)Math.round(var5 + (var8 - var5) * var2);
      int var12 = (int)Math.round(var6 + (var9 - var6) * var2);
      return var10 << 16 | var11 << 8 | var12;
   }

   private static double lerp(double var0, double var2, double var4) {
      return var0 + (var2 - var0) * var4;
   }

   private static double frac(double var0) {
      return var0 - Math.floor(var0);
   }

   private static void constellation(Object var0, int var1, int var2, double var3, int var5) throws Exception {
      int[][] var6 = new int[][]{
         {0, 45},
         {4, 20},
         {0, 0},
         {15, 15},
         {29, 13},
         {42, 0},
         {37, 28},
         {42, 44},
         {30, 51},
         {34, 65},
         {47, 58},
         {41, 46},
         {58, 36},
         {49, 66},
         {36, 72},
         {17, 70},
         {9, 57},
         {0, 45}
      };

      for (int var7 = 1; var7 < var6.length; var7++) {
         line(
            var0,
            var1 + var6[var7 - 1][0] * var3,
            var2 + var6[var7 - 1][1] * var3,
            var1 + var6[var7][0] * var3,
            var2 + var6[var7][1] * var3,
            var5 / 2 << 24 | 12046847
         );
         star(var0, (int)(var1 + var6[var7][0] * var3), (int)(var2 + var6[var7][1] * var3), 1, var5 << 24 | 16772556);
      }
   }

   private static void constellationMirror(Object var0, int var1, int var2, double var3, int var5) throws Exception {
      int[][] var6 = new int[][]{
         {58, 36}, {49, 66}, {36, 72}, {17, 70}, {9, 57}, {0, 45}, {4, 20}, {0, 0}, {15, 15}, {29, 13}, {42, 0}, {37, 28}, {42, 44}, {30, 51}, {34, 65}
      };

      for (int var7 = 1; var7 < var6.length; var7++) {
         line(
            var0,
            var1 + var6[var7 - 1][0] * var3,
            var2 + var6[var7 - 1][1] * var3,
            var1 + var6[var7][0] * var3,
            var2 + var6[var7][1] * var3,
            var5 / 2 << 24 | 12300008
         );
         star(var0, (int)(var1 + var6[var7][0] * var3), (int)(var2 + var6[var7][1] * var3), 1, var5 << 24 | 16773852);
      }
   }

   private static void ring(Object var0, double var1, double var3, double var5, double var7, double var9, int var11) throws Exception {
      AstralSprites65.draw(var0, "ring", var1, var3, var5 * 2.0 / 0.94, var7 * 2.0 / 0.94, var9, var11);
   }

   private static void glow(Object var0, int var1, int var2, int var3, int var4) throws Exception {
      AstralSprites65.draw(var0, "glow", var1, var2, var3 * 2.0, var3 * 2.0, 0.0, var4);
   }

   private static void line(Object var0, double var1, double var3, double var5, double var7, int var9) throws Exception {
      double var10 = var5 - var1;
      double var12 = var7 - var3;
      double var14 = Math.hypot(var10, var12);
      if (!(var14 < 0.1)) {
         AstralSprites65.draw(var0, "line", (var1 + var5) / 2.0, (var3 + var7) / 2.0, var14 + 1.0, 3.0, Math.atan2(var12, var10), var9);
      }
   }

   private static void star(Object var0, int var1, int var2, int var3, int var4) throws Exception {
      AstralSprites65.draw(var0, "glow", var1, var2, var3 * 7.5, var3 * 7.5, 0.0, var4 & 16777215 | (var4 >>> 24) / 2 << 24);
      AstralSprites65.draw(var0, "sparkle", var1, var2, var3 * 6.2, var3 * 6.2, 0.0, var4);
   }

   private static void border(Object var0, int var1, int var2, int var3, int var4, int var5) throws Exception {
      fill(var0, var1, var2, var3, var2 + 1, var5);
      fill(var0, var1, var4 - 1, var3, var4, var5);
      fill(var0, var1, var2, var1 + 1, var4, var5);
      fill(var0, var3 - 1, var2, var3, var4, var5);
   }

   private static void fill(Object var0, int var1, int var2, int var3, int var4, int var5) throws Exception {
      if (var5 >>> 24 != 0 && var3 > var1 && var4 > var2) {
         if (fillMethod == null) {
            for (Method var9 : var0.getClass().getMethods()) {
               if (Arrays.asList("fill", "fill").contains(var9.getName())
                  && Arrays.equals((Object[])var9.getParameterTypes(), (Object[])(new Class[]{int.class, int.class, int.class, int.class, int.class}))) {
                  fillMethod = var9;
                  break;
               }
            }
         }

         fillMethod.invoke(var0, var1, var2, var3, var4, var5);
      }
   }

   private static void text(Object var0, Object var1, String var2, int var3, int var4, int var5, float var6) throws Exception {
      Class var7 = Class.forName("com.cobbleserverutils.animation.MultiPrizeCardHooks");
      Method var8 = Arrays.stream(var7.getDeclaredMethods()).filter(var0x -> var0x.getName().equals("drawCenteredScaled")).findFirst().orElseThrow();
      var8.setAccessible(true);
      var8.invoke(null, var0, var1, var2, var3, var4, var5, var6);
   }

   private static void move(Object var0, double var1, double var3, double var5) throws Exception {
      numeric(var0, new String[]{"translate", "translate"}, var1, var3, var5);
   }

   private static void scale(Object var0, double var1, double var3, double var5) throws Exception {
      numeric(var0, new String[]{"scale", "scale"}, var1, var3, var5);
   }

   private static void numeric(Object var0, String[] var1, double var2, double var4, double var6) throws Exception {
      Method[] var8 = var0.getClass().getMethods();
      int var9 = var8.length;
      int var10 = 0;

      while (true) {
         if (var10 >= var9) {
            throw new NoSuchMethodException();
         }

         Method var11 = var8[var10];
         if (Arrays.asList(var1).contains(var11.getName()) && var11.getParameterCount() == 3) {
            if (var11.getParameterTypes()[0] == float.class) {
               var11.invoke(var0, (float)var2, (float)var4, (float)var6);
               break;
            }

            if (var11.getParameterTypes()[0] == double.class) {
               var11.invoke(var0, var2, var4, var6);
               break;
            }
         }

         var10++;
      }
   }

   private static Object field(Object var0, String... var1) throws Exception {
      return RevealExperience63.field(var0, var1);
   }

   private static void set(Object var0, String var1, Object var2) throws Exception {
      Field var3 = var0.getClass().getDeclaredField(var1);
      var3.setAccessible(true);
      var3.set(var0, var2);
   }

   private static void setPhase(Object var0, String var1) throws Exception {
      Field var2 = var0.getClass().getDeclaredField("phase");
      var2.setAccessible(true);
      var2.set(var0, Enum.valueOf((Class)var2.getType(), var1));
   }

   private static Object call(Object var0, String var1, Object... var2) throws Exception {
      return call(var0, new String[]{var1}, var2);
   }

   private static Object call(Object var0, String[] var1, Object... var2) throws Exception {
      return CardUnboxing63.call(var0, var1, var2);
   }

   private static final class Scene {
      long start;
      long arrival;
      long skipAt;
      double stall;
      boolean ready;
      boolean skip;
      boolean cue;
      int tier;
      int count = 1;
      double skipX;
      double skipY;
      double skipR;
      double skipB;
   }
}
