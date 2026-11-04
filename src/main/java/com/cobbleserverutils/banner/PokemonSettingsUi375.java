package com.cobbleserverutils.banner;

import com.cobbleserverutils.client.EditorSkin43;
import java.lang.reflect.Array;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.lang.reflect.Modifier;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collection;
import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

public final class PokemonSettingsUi375 {
   private static final String HOOKS = "com.cobbleserverutils.banner.PokemonEntrySettingsHooks";
   private static final String EDITOR = "com.cobbleserverutils.banner.BannerEditorHooks";
   private static final String[] NATURES = new String[]{
      "adamant",
      "bashful",
      "bold",
      "brave",
      "calm",
      "careful",
      "docile",
      "gentle",
      "hardy",
      "hasty",
      "impish",
      "jolly",
      "lax",
      "lonely",
      "mild",
      "modest",
      "naive",
      "naughty",
      "quiet",
      "quirky",
      "rash",
      "relaxed",
      "sassy",
      "serious",
      "timid"
   };
   private static final String[] IV_NAMES = new String[]{"HP", "ATK", "DEF", "SPA", "SPD", "SPE"};
   private static final String[] STAT_FIELDS = new String[]{"HP", "ATTACK", "DEFENCE", "SPECIAL_ATTACK", "SPECIAL_DEFENCE", "SPEED"};
   private static String picker = "";
   private static String query = "";
   private static int pickerPage = 0;
   private static List<String> cachedItems;
   private static String abilityKey = "";
   private static List<String> cachedAbilities = List.of();

   private PokemonSettingsUi375() {
   }

   public static boolean isOpen() {
      return !openSpecies().isBlank();
   }

   public static void render(Object var0, int var1, int var2) {
      try {
         if (!isOpen()) {
            return;
         }

         if (!picker.isEmpty()) {
            renderPicker(var0, var1, var2);
            return;
         }

         Object var3 = current();
         if (var3 == null) {
            close();
            return;
         }

         panel(var0, 0, 0, var1, var2, -16051941, -16051941);
         int[] var21 = layout(var1, var2);
         int var5 = var21[0];
         int var6 = var21[1];
         int var7 = var21[2];
         int var8 = var21[3];
         panel(var0, var5, var6, var7, var8, -15722458, -12496787);
         panel(var0, var5 + 1, var6 + 1, var7 - 2, 42, -14405303, -14405303);
         text(var0, "POKEMON SETTINGS", var5 + 18, var6 + 16, -10133);
         text(var0, pretty(openSpecies()), var5 + 210, var6 + 16, -1);
         button(var0, var5 + var7 - 42, var6 + 8, 28, 24, "X", -10868429, -1);
         byte var9 = 24;
         byte var10 = 24;
         int var11 = clampInt((int)(var7 * 0.19), 235, 315);
         int var12 = clampInt((int)(var7 * 0.29), 430, 540);
         int var13 = var7 - var9 * 2 - var10 * 2 - var11 - var12;
         if (var13 < 510) {
            int var14 = 510 - var13;
            int var15 = Math.min(var14 / 2 + var14 % 2, Math.max(0, var11 - 220));
            var11 -= var15;
            var14 -= var15;
            var15 = Math.min(var14, Math.max(0, var12 - 400));
            var12 -= var15;
            var13 = var7 - var9 * 2 - var10 * 2 - var11 - var12;
         }

         int var23 = var5 + var9;
         int var25 = var23 + var11 + var10;
         int var16 = var25 + var13 + var10;
         int var17 = var6 + 64;
         int var18 = var8 - 128;
         renderPreviewFrame(var0, var3, var23, var17, var11, var18);
         renderMainControls(var0, var3, var25, var17, var13);
         renderIvControls(var0, var3, var16, var17, var12);
         text(var0, "FORM, SHINY, HELD ITEM, LEVEL, NATURE, ABILITY AND IV OVERRIDES APPLY ONLY TO THIS POKEMON.", var5 + 28, var6 + var8 - 66, -8088663);
         button(var0, var5 + 24, var6 + var8 - 40, 112, 24, "RESET", -10868429, -1);
         button(var0, var5 + var7 - 136, var6 + var8 - 40, 112, 24, "DONE", -14396867, -1);
         renderPokemonPreviewLast(var0, var3, var23, var17, var11, var18);
      } catch (Throwable var20) {
         Throwable var4 = var20;
         System.err.println("[CobbleGacha] 3.7.7 settings render failed: " + var20);
         var20.printStackTrace();

         try {
            panel(var0, 0, 0, var1, var2, -16051941, -16051941);
            text(var0, "POKEMON SETTINGS RENDER ERROR", 32, 32, -38022);
            text(var0, truncate(String.valueOf(var4), 110), 32, 54, -1);
            text(var0, "Press ESC to return to the banner editor.", 32, 76, -6509377);
         } catch (Throwable var19) {
         }
      }
   }

   private static void renderPreviewFrame(Object var0, Object var1, int var2, int var3, int var4, int var5) throws Exception {
      panel(var0, var2, var3, var4, var5, -16051424, -13417634);
      String var6 = formKey(var1);
      text(var0, truncate(pretty(openSpecies()), 28), var2 + 16, var3 + 18, -1);
      text(var0, var6.isBlank() ? "DEFAULT FORM" : pretty(var6) + " FORM", var2 + 16, var3 + 40, -6509377);
      int var7 = var3 + 66;
      int var8 = Math.max(210, var5 - 130);
      panel(var0, var2 + 16, var7, var4 - 32, var8, -15853788, -14470323);
      text(var0, "LIVE FORM PREVIEW", var2 + 16, var3 + var5 - 34, -10902);
   }

   private static void renderPokemonPreviewLast(Object var0, Object var1, int var2, int var3, int var4, int var5) {
      try {
         String var6 = formKey(var1);
         Object var7 = createPokemonStack(openSpecies(), var6);
         if (var7 == null) {
            text(var0, "PREVIEW UNAVAILABLE", var2 + 38, var3 + 174, -7497041);
            text(var0, "FORM MAY NOT EXIST", var2 + 38, var3 + 194, -9338472);
            return;
         }

         int var8 = var3 + 78;
         int var9 = var3 + var5 - 72;
         int var10 = Math.max(80, Math.min(var4 - 64, var9 - var8 - 28));
         int var11 = clampInt(var10 / 16, 5, 12);
         int var12 = 16 * var11;
         int var13 = var2 + (var4 - var12) / 2;
         int var14 = var8 + Math.max(0, (var9 - var8 - var12) / 2);
         if (!drawItemScaledSafe(var0, var7, var13, var14, var11)) {
            int var15 = var2 + var4 / 2 - 8;
            int var16 = var8 + Math.max(0, (var9 - var8 - 16) / 2);
            drawItem(var0, var7, var15, var16);
            text(var0, "SMALL PREVIEW", var2 + 38, var9 - 18, -8219733);
         }
      } catch (Throwable var18) {
         System.err.println("[CobbleGacha] Pokemon viewer failed: " + var18);

         try {
            text(var0, "PREVIEW ERROR", var2 + 38, var3 + 174, -38022);
         } catch (Throwable var17) {
         }
      }
   }

   private static void renderMainControls(Object var0, Object var1, int var2, int var3, int var4) throws Exception {
      int var5 = Math.min(155, Math.max(120, var4 / 4));
      int var6 = var2 + var5;
      int var7 = Math.max(340, var4 - var5);
      byte var8 = 48;
      text(var0, "FORM / REGION", var2, var3 + 8, -6509377);
      button(var0, var6, var3, 42, 26, "<", -13944749, -1);
      button(var0, var6 + 48, var3, Math.max(170, var7 - 96), 26, formLabel(var1), -14009253, -1);
      button(var0, var6 + var7 - 42, var3, 42, 26, ">", -13944749, -1);
      var3 += var8;
      text(var0, "SHINY MODE", var2, var3 + 8, -6509377);
      button(var0, var6, var3, var7, 26, shinyLabel(var1), -14009253, -1);
      var3 += var8;
      text(var0, "SHINY CHANCE", var2, var3 + 8, -6509377);
      numericRow(var0, var6, var3, var7, String.format(Locale.ROOT, "%.1f%%", getDouble(var1, "shinyChance")));
      var3 += var8;
      text(var0, "LEVEL OVERRIDE", var2, var3 + 8, -6509377);
      int var9 = getInt(var1, "level");
      numericRow(var0, var6, var3, var7, var9 <= 0 ? "RANDOM" : Integer.toString(var9));
      var3 += var8;
      text(var0, "GENDER", var2, var3 + 8, -6509377);
      button(var0, var6, var3, var7, 26, genderLabel(var1), -14009253, -1);
      var3 += var8 + 8;
      text(var0, "HELD ITEM", var2, var3 + 8, -6509377);
      selectorRow(
         var0, "ITEM", var6, var3, var7, getString(var1, "heldItem").isBlank() ? "NONE" : pretty(getString(var1, "heldItem")), getString(var1, "heldItem")
      );
      var3 += var8;
      text(var0, "NATURE", var2, var3 + 8, -6509377);
      selectorRow(var0, "NATURE", var6, var3, var7, getString(var1, "nature").isBlank() ? "RANDOM" : pretty(getString(var1, "nature")), "");
      var3 += var8;
      text(var0, "ABILITY", var2, var3 + 8, -6509377);
      selectorRow(var0, "ABILITY", var6, var3, var7, getString(var1, "ability").isBlank() ? "DEFAULT" : pretty(getString(var1, "ability")), "");
   }

   private static void numericRow(Object var0, int var1, int var2, int var3, String var4) throws Exception {
      byte var5 = 52;
      byte var6 = 38;
      byte var7 = 6;
      int var8 = Math.max(100, var3 - (var5 * 2 + var6 * 2 + var7 * 4));
      button(var0, var1, var2, var5, 26, "-10", -13944749, -1);
      int var9 = var1 + var5 + var7;
      button(var0, var9, var2, var6, 26, "-", -13944749, -1);
      var9 += var6 + var7;
      button(var0, var9, var2, var8, 26, var4, -15261131, -10902);
      var9 += var8 + var7;
      button(var0, var9, var2, var6, 26, "+", -13944749, -1);
      var9 += var6 + var7;
      button(var0, var9, var2, var5, 26, "+10", -13944749, -1);
   }

   private static void selectorRow(Object var0, String var1, int var2, int var3, int var4, String var5, String var6) throws Exception {
      byte var7 = 86;
      byte var8 = 66;
      byte var9 = 6;
      int var10 = Math.max(130, var4 - var7 - var8 - var9 * 2);
      panel(var0, var2, var3, var10, 26, -15261131, -12956824);
      int var11 = var2 + 10;
      if (var1.equals("ITEM") && !var6.isBlank()) {
         Object var12 = resolveItemStack(var6);
         if (var12 != null) {
            drawItem(var0, var12, var2 + 5, var3 + 5);
            var11 = var2 + 28;
         }
      }

      text(var0, truncate(var5, Math.max(18, var10 / 8)), var11, var3 + 9, -1);
      button(var0, var2 + var10 + var9, var3, var7, 26, "SELECT", -13546637, -1);
      button(var0, var2 + var10 + var9 + var7 + var9, var3, var8, 26, "CLEAR", -10868429, -1);
   }

   private static void renderIvControls(Object var0, Object var1, int var2, int var3, int var4) throws Exception {
      text(var0, "CUSTOM IVS", var2, var3 + 4, -10133);
      boolean var5 = getBool(var1, "ivOverride");
      button(var0, var2, var3 + 28, var4, 28, var5 ? "OVERRIDE: ON" : "OVERRIDE: RANDOM", var5 ? -14396867 : -14009253, -1);
      int var6 = var3 + 78;
      int[] var7 = getIv(var1);
      byte var8 = 48;
      byte var9 = 5;
      byte var10 = 48;
      byte var11 = 36;
      byte var12 = 66;
      byte var13 = 46;
      int var14 = var10 + var11 + var12 + var13 + var11 + var10 + var9 * 5;
      if (var14 > var4 - var8) {
         var10 = 42;
         var11 = 32;
         var12 = 58;
         var13 = 42;
         var14 = var10 + var11 + var12 + var13 + var11 + var10 + var9 * 5;
      }

      int var15 = var2 + var4 - var14;
      var15 = Math.max(var2 + var8, var15);

      for (int var16 = 0; var16 < 6; var16++) {
         int var17 = var6 + var16 * 50;
         text(var0, IV_NAMES[var16], var2, var17 + 10, -6509377);
         int var18 = var5 ? -1 : -9010022;
         button(var0, var15, var17, var10, 28, "-10", -13944749, var18);
         int var19 = var15 + var10 + var9;
         button(var0, var19, var17, var11, 28, "-", -13944749, var18);
         var19 += var11 + var9;
         boolean var20 = var7[var16] < 0;
         button(var0, var19, var17, var12, 28, var20 ? "RND ON" : "RND", var20 ? -14199745 : -14077369, var20 ? -7343934 : var18);
         var19 += var12 + var9;
         button(var0, var19, var17, var13, 28, var20 ? "--" : Integer.toString(var7[var16]), -15261131, var5 ? -10902 : -9010022);
         var19 += var13 + var9;
         button(var0, var19, var17, var11, 28, "+", -13944749, var18);
         var19 += var11 + var9;
         button(var0, var19, var17, var10, 28, "+10", -13944749, var18);
      }

      text(var0, "RND = this IV is generated normally by Cobblemon.", var2, var6 + 300 + 10, -8219733);
      text(var0, "Per-Pokemon IVs override the banner rarity IV rules.", var2, var6 + 300 + 28, -8219733);
   }

   public static boolean click(double var0, double var2, int var4, int var5) {
      try {
         if (!isOpen()) {
            return false;
         } else if (!picker.isEmpty()) {
            return pickerClick(var0, var2, var4, var5);
         } else {
            Object var6 = current();
            if (var6 == null) {
               close();
               return true;
            } else {
               int[] var7 = layout(var4, var5);
               int var8 = var7[0];
               int var9 = var7[1];
               int var10 = var7[2];
               int var11 = var7[3];
               if (inside(var0, var2, var8 + var10 - 42, var9 + 8, 28, 24)) {
                  close();
                  return true;
               } else {
                  byte var12 = 24;
                  byte var13 = 24;
                  int var14 = clampInt((int)(var10 * 0.19), 235, 315);
                  int var15 = clampInt((int)(var10 * 0.29), 430, 540);
                  int var16 = var10 - var12 * 2 - var13 * 2 - var14 - var15;
                  if (var16 < 510) {
                     int var17 = 510 - var16;
                     int var18 = Math.min(var17 / 2 + var17 % 2, Math.max(0, var14 - 220));
                     var14 -= var18;
                     var17 -= var18;
                     var18 = Math.min(var17, Math.max(0, var15 - 400));
                     var15 -= var18;
                     var16 = var10 - var12 * 2 - var13 * 2 - var14 - var15;
                  }

                  int var43 = var8 + var12;
                  int var45 = var43 + var14 + var13;
                  int var19 = var45 + var16 + var13;
                  int var20 = var9 + 64;
                  int var21 = Math.min(155, Math.max(120, var16 / 4));
                  int var22 = var45 + var21;
                  int var23 = Math.max(340, var16 - var21);
                  byte var24 = 48;
                  if (inside(var0, var2, var22, var20, 42, 26)) {
                     cycleForm(var6, -1);
                     return true;
                  } else if (inside(var0, var2, var22 + var23 - 42, var20, 42, 26)) {
                     cycleForm(var6, 1);
                     return true;
                  } else {
                     var20 += var24;
                     if (inside(var0, var2, var22, var20, var23, 26)) {
                        setInt(var6, "shinyMode", wrap(getInt(var6, "shinyMode") + 1, shinies().length));
                        return true;
                     } else {
                        var20 += var24;
                        int var25 = numericDelta(var0, var2, var22, var20, var23);
                        if (var25 != 0) {
                           setDouble(var6, "shinyChance", clamp(getDouble(var6, "shinyChance") + var25, 0.0, 100.0));
                           return true;
                        } else {
                           var20 += var24;
                           var25 = numericDelta(var0, var2, var22, var20, var23);
                           if (var25 == 0) {
                              var20 += var24;
                              if (inside(var0, var2, var22, var20, var23, 26)) {
                                 setInt(var6, "gender", wrap(getInt(var6, "gender") + 1, genders().length));
                                 return true;
                              } else {
                                 var20 += var24 + 8;
                                 if (selectorClick(var0, var2, var22, var20, var23, "ITEM", var6, "heldItem")) {
                                    return true;
                                 } else {
                                    var20 += var24;
                                    if (selectorClick(var0, var2, var22, var20, var23, "NATURE", var6, "nature")) {
                                       return true;
                                    } else {
                                       var20 += var24;
                                       if (selectorClick(var0, var2, var22, var20, var23, "ABILITY", var6, "ability")) {
                                          return true;
                                       } else {
                                          int var54 = var9 + 64;
                                          if (inside(var0, var2, var19, var54 + 28, var15, 28)) {
                                             setBool(var6, "ivOverride", !getBool(var6, "ivOverride"));
                                             return true;
                                          } else {
                                             int var55 = var54 + 78;
                                             int[] var28 = getIv(var6);
                                             boolean var29 = getBool(var6, "ivOverride");
                                             byte var30 = 48;
                                             byte var31 = 5;
                                             byte var32 = 48;
                                             byte var33 = 36;
                                             byte var34 = 66;
                                             byte var35 = 46;
                                             int var36 = var32 + var33 + var34 + var35 + var33 + var32 + var31 * 5;
                                             if (var36 > var15 - var30) {
                                                var32 = 42;
                                                var33 = 32;
                                                var34 = 58;
                                                var35 = 42;
                                                var36 = var32 + var33 + var34 + var35 + var33 + var32 + var31 * 5;
                                             }

                                             int var37 = Math.max(var19 + var30, var19 + var15 - var36);

                                             for (int var38 = 0; var38 < 6; var38++) {
                                                int var39 = var55 + var38 * 50;
                                                if (inside(var0, var2, var37, var39, var32, 28)) {
                                                   if (var29) {
                                                      adjustIv(var28, var38, -10);
                                                   }

                                                   return true;
                                                }

                                                int var40 = var37 + var32 + var31;
                                                if (inside(var0, var2, var40, var39, var33, 28)) {
                                                   if (var29) {
                                                      adjustIv(var28, var38, -1);
                                                   }

                                                   return true;
                                                }

                                                var40 += var33 + var31;
                                                if (inside(var0, var2, var40, var39, var34, 28)) {
                                                   if (var29) {
                                                      var28[var38] = var28[var38] < 0 ? 31 : -1;
                                                   }

                                                   return true;
                                                }

                                                var40 += var34 + var31;
                                                if (inside(var0, var2, var40, var39, var35, 28)) {
                                                   if (var29) {
                                                      var28[var38] = var28[var38] < 0 ? 31 : -1;
                                                   }

                                                   return true;
                                                }

                                                var40 += var35 + var31;
                                                if (inside(var0, var2, var40, var39, var33, 28)) {
                                                   if (var29) {
                                                      adjustIv(var28, var38, 1);
                                                   }

                                                   return true;
                                                }

                                                var40 += var33 + var31;
                                                if (inside(var0, var2, var40, var39, var32, 28)) {
                                                   if (var29) {
                                                      adjustIv(var28, var38, 10);
                                                   }

                                                   return true;
                                                }
                                             }

                                             if (inside(var0, var2, var8 + 24, var9 + var11 - 40, 112, 24)) {
                                                reset(var6);
                                                return true;
                                             } else if (inside(var0, var2, var8 + var10 - 136, var9 + var11 - 40, 112, 24)) {
                                                close();
                                                return true;
                                             } else {
                                                return true;
                                             }
                                          }
                                       }
                                    }
                                 }
                              }
                           } else {
                              int var26 = getInt(var6, "level");
                              int var27 = var26 <= 0 && var25 < 0 ? 1 : var26;
                              setInt(var6, "level", clampInt(var27 + var25, 0, 100));
                              return true;
                           }
                        }
                     }
                  }
               }
            }
         }
      } catch (Throwable var41) {
         System.err.println("[CobbleGacha] 3.7.7 settings click failed: " + var41);
         return true;
      }
   }

   public static boolean charTyped(char var0, int var1) {
      if (!isOpen()) {
         return false;
      } else {
         if (!picker.isEmpty() && var0 >= ' ' && var0 != 127 && query.length() < 64) {
            query = query + var0;
            pickerPage = 0;
         }

         return true;
      }
   }

   public static boolean keyPressed(int var0, int var1, int var2) {
      if (!isOpen()) {
         return false;
      } else if (var0 == 256) {
         if (!picker.isEmpty()) {
            picker = "";
            query = "";
            pickerPage = 0;
         } else {
            close();
         }

         return true;
      } else {
         if (!picker.isEmpty()) {
            if (var0 == 259 && !query.isEmpty()) {
               query = query.substring(0, query.length() - 1);
               pickerPage = 0;
               return true;
            }

            if (var0 == 257 || var0 == 335) {
               try {
                  List var3 = filtered();
                  if (!var3.isEmpty()) {
                     choose((String)var3.get(0));
                  }
               } catch (Throwable var4) {
               }

               return true;
            }
         }

         return true;
      }
   }

   private static int numericDelta(double var0, double var2, int var4, int var5, int var6) {
      byte var7 = 52;
      byte var8 = 38;
      byte var9 = 6;
      int var10 = Math.max(100, var6 - (var7 * 2 + var8 * 2 + var9 * 4));
      if (inside(var0, var2, var4, var5, var7, 26)) {
         return -10;
      } else {
         int var11 = var4 + var7 + var9;
         if (inside(var0, var2, var11, var5, var8, 26)) {
            return -1;
         } else {
            var11 += var8 + var9 + var10 + var9;
            if (inside(var0, var2, var11, var5, var8, 26)) {
               return 1;
            } else {
               var11 += var8 + var9;
               return inside(var0, var2, var11, var5, var7, 26) ? 10 : 0;
            }
         }
      }
   }

   private static boolean selectorClick(double var0, double var2, int var4, int var5, int var6, String var7, Object var8, String var9) throws Exception {
      byte var10 = 86;
      byte var11 = 66;
      byte var12 = 6;
      int var13 = Math.max(130, var6 - var10 - var11 - var12 * 2);
      if (inside(var0, var2, var4, var5, var13 + var12 + var10, 26)) {
         openPicker(var7);
         return true;
      } else if (inside(var0, var2, var4 + var13 + var12 + var10 + var12, var5, var11, 26)) {
         setString(var8, var9, "");
         return true;
      } else {
         return false;
      }
   }

   private static void renderPicker(Object var0, int var1, int var2) throws Exception {
      panel(var0, 0, 0, var1, var2, -16051941, -16051941);
      int var3 = Math.min(1100, var1 - 70);
      int var4 = Math.min(760, var2 - 70);
      int var5 = (var1 - var3) / 2;
      int var6 = (var2 - var4) / 2;
      panel(var0, var5, var6, var3, var4, -15722458, -11509377);
      panel(var0, var5 + 1, var6 + 1, var3 - 2, 42, -14405303, -14405303);
      text(var0, "SELECT " + picker, var5 + 20, var6 + 16, -10133);
      button(var0, var5 + var3 - 42, var6 + 8, 28, 24, "X", -10868429, -1);
      panel(var0, var5 + 28, var6 + 60, var3 - 56, 30, -16051941, -10902);
      text(var0, query.isBlank() ? "SEARCH..." : query + "_", var5 + 40, var6 + 71, query.isBlank() ? -8484194 : -1);
      List var7 = filtered();
      int var8 = Math.max(8, Math.min(15, (var4 - 170) / 36));
      int var9 = Math.max(1, (var7.size() + var8 - 1) / var8);
      pickerPage = Math.max(0, Math.min(pickerPage, var9 - 1));
      int var10 = pickerPage * var8;

      for (int var11 = 0; var11 < var8 && var10 + var11 < var7.size(); var11++) {
         String var12 = (String)var7.get(var10 + var11);
         int var13 = var6 + 108 + var11 * 36;
         panel(var0, var5 + 28, var13, var3 - 56, 32, -15261391, -13944751);
         int var14 = var5 + 42;
         if (picker.equals("ITEM") && !var12.isBlank()) {
            Object var15 = resolveItemStack(var12);
            if (var15 != null) {
               drawItem(var0, var15, var5 + 36, var13 + 8);
               var14 = var5 + 62;
            }
         }

         String var16 = var12.isBlank() ? (picker.equals("NATURE") ? "RANDOM" : "DEFAULT") : pretty(var12);
         text(var0, truncate(var16, 38), var14, var13 + 11, -1);
         if (!var12.isBlank()) {
            text(var0, truncate(var12, 46), var5 + var3 / 2, var13 + 11, -7759699);
         }

         text(var0, "SELECT", var5 + var3 - 100, var13 + 11, -7343934);
      }

      if (var7.isEmpty()) {
         text(var0, "NO MATCHES", var5 + 42, var6 + 122, -7497041);
      }

      button(var0, var5 + 18, var6 + var4 - 38, 92, 22, "BACK", -14077369, -1);
      button(var0, var5 + var3 / 2 - 62, var6 + var4 - 38, 36, 22, "<", pickerPage > 0 ? -14077369 : -15065045, -1);
      text(var0, pickerPage + 1 + "/" + var9, var5 + var3 / 2 - 8, var6 + var4 - 30, -5589560);
      button(var0, var5 + var3 / 2 + 26, var6 + var4 - 38, 36, 22, ">", pickerPage + 1 < var9 ? -14077369 : -15065045, -1);
   }

   private static boolean pickerClick(double var0, double var2, int var4, int var5) throws Exception {
      int var6 = Math.min(1100, var4 - 70);
      int var7 = Math.min(760, var5 - 70);
      int var8 = (var4 - var6) / 2;
      int var9 = (var5 - var7) / 2;
      if (!inside(var0, var2, var8 + var6 - 42, var9 + 8, 28, 24) && !inside(var0, var2, var8 + 18, var9 + var7 - 38, 92, 22)) {
         List var10 = filtered();
         int var11 = Math.max(8, Math.min(15, (var7 - 170) / 36));
         int var12 = Math.max(1, (var10.size() + var11 - 1) / var11);
         pickerPage = Math.max(0, Math.min(pickerPage, var12 - 1));
         int var13 = pickerPage * var11;

         for (int var14 = 0; var14 < var11 && var13 + var14 < var10.size(); var14++) {
            int var15 = var9 + 108 + var14 * 36;
            if (inside(var0, var2, var8 + 28, var15, var6 - 56, 32)) {
               choose((String)var10.get(var13 + var14));
               return true;
            }
         }

         if (inside(var0, var2, var8 + var6 / 2 - 62, var9 + var7 - 38, 36, 22) && pickerPage > 0) {
            pickerPage--;
            return true;
         } else if (inside(var0, var2, var8 + var6 / 2 + 26, var9 + var7 - 38, 36, 22) && pickerPage + 1 < var12) {
            pickerPage++;
            return true;
         } else {
            return true;
         }
      } else {
         picker = "";
         query = "";
         pickerPage = 0;
         return true;
      }
   }

   private static void openPicker(String var0) {
      picker = var0;
      query = "";
      pickerPage = 0;
      if (var0.equals("ABILITY")) {
         abilityKey = "";
         cachedAbilities = List.of();
      }
   }

   private static void choose(String var0) throws Exception {
      Object var1 = current();
      if (var1 != null) {
         if (picker.equals("ITEM")) {
            setString(var1, "heldItem", var0);
         } else if (picker.equals("NATURE")) {
            setString(var1, "nature", var0);
         } else if (picker.equals("ABILITY")) {
            setString(var1, "ability", var0);
         }
      }

      picker = "";
      query = "";
      pickerPage = 0;
   }

   private static List<String> filtered() {
      ArrayList var0;
      if (picker.equals("NATURE")) {
         ArrayList var1 = new ArrayList();
         var1.add("");
         var1.addAll(Arrays.asList(NATURES));
         var0 = var1;
      } else if (picker.equals("ABILITY")) {
         ArrayList var6 = new ArrayList();
         var6.add("");
         var6.addAll(abilityOptions());
         var0 = var6;
      } else {
         ArrayList var7 = new ArrayList();
         var7.add("");
         var7.addAll(itemOptions());
         var0 = var7;
      }

      String var8 = query.trim().toLowerCase(Locale.ROOT);
      if (var8.isEmpty()) {
         return var0;
      } else {
         ArrayList var2 = new ArrayList();

         for (String var4 : (Iterable<String>)(Iterable<?>)(Iterable<String>)(Iterable<?>)var0) {
            String var5 = pretty(var4).toLowerCase(Locale.ROOT);
            if (var4.toLowerCase(Locale.ROOT).contains(var8) || var5.contains(var8)) {
               var2.add(var4);
            }
         }

         return var2;
      }
   }

   private static List<String> itemOptions() {
      if (cachedItems != null && !cachedItems.isEmpty()) {
         return cachedItems;
      } else {
         LinkedHashSet var0 = new LinkedHashSet();

         try {
            Class var1 = Class.forName("com.cobbleserverutils.banner.BannerEditorServerNet");
            Method var2 = var1.getDeclaredMethod("allItemIds");
            var2.setAccessible(true);
            Object var3 = var2.invoke(null);
            collectIds(var3, var0, 0);
         } catch (Throwable var4) {
         }

         cachedItems = new ArrayList<>(var0);
         Collections.sort(cachedItems);
         return cachedItems;
      }
   }

   private static List<String> abilityOptions() {
      String var0 = openSpecies() + "|" + safeFormKey();
      if (var0.equals(abilityKey) && !cachedAbilities.isEmpty()) {
         return cachedAbilities;
      } else {
         LinkedHashSet var1 = new LinkedHashSet();

         try {
            Object var2 = speciesObject(openSpecies());
            Object var3 = selectedForm(var2, safeFormKey());
            collectAbilities(var3 == null ? null : invokeNoArg(var3, "getAbilities"), var1, 0);
            collectAbilities(invokeNoArg(var2, "getAbilities"), var1, 0);
         } catch (Throwable var12) {
         }

         try {
            Class var16 = Class.forName("com.cobblemon.mod.common.api.abilities.Abilities");
            Object var18 = null;

            try {
               Field var4 = var16.getField("INSTANCE");
               var18 = var4.get(null);
            } catch (Throwable var11) {
            }

            for (Method var7 : var16.getMethods()) {
               if (var7.getParameterCount() == 0) {
                  String var8 = var7.getName().toLowerCase(Locale.ROOT);
                  if (var8.equals("all") || var8.equals("getall") || var8.contains("values") || var8.contains("entries") || var8.contains("abilities")) {
                     try {
                        Object var9 = Modifier.isStatic(var7.getModifiers()) ? null : var18;
                        if (var9 != null || Modifier.isStatic(var7.getModifiers())) {
                           collectAbilities(var7.invoke(var9), var1, 0);
                        }
                     } catch (Throwable var14) {
                     }
                  }
               }
            }

            for (Field var30 : var16.getDeclaredFields()) {
               String var31 = var30.getName().toLowerCase(Locale.ROOT);
               if (var31.contains("abil") || var31.contains("registry") || var31.contains("map") || var31.contains("all")) {
                  try {
                     var30.setAccessible(true);
                     Object var32 = Modifier.isStatic(var30.getModifiers()) ? null : var18;
                     if (var32 != null || Modifier.isStatic(var30.getModifiers())) {
                        collectAbilities(var30.get(var32), var1, 0);
                     }
                  } catch (Throwable var13) {
                  }
               }
            }
         } catch (Throwable var15) {
         }

         ArrayList var17 = new ArrayList(var1);
         var17.removeIf(
            var0x -> ((String)var0x).isBlank()
               || ((String)var0x).length() > 64
               || ((String)var0x).contains("@")
               || ((String)var0x).contains(" ")
               || ((String)var0x).contains("$")
         );
         LinkedHashSet var19 = new LinkedHashSet();

         try {
            Object var22 = speciesObject(openSpecies());
            Object var25 = selectedForm(var22, safeFormKey());
            collectAbilities(var25 == null ? null : invokeNoArg(var25, "getAbilities"), var19, 0);
         } catch (Throwable var10) {
         }

         ArrayList var23 = new ArrayList();

         for (String var29 : (Iterable<String>)(Iterable<?>)(Iterable<String>)(Iterable<?>)var17) {
            if (!var19.contains(var29)) {
               var23.add(var29);
            }
         }

         Collections.sort(var23);
         ArrayList var27 = new ArrayList(var19);
         var27.addAll(var23);
         abilityKey = var0;
         cachedAbilities = var27;
         return var27;
      }
   }

   private static void collectAbilities(Object var0, Set<String> var1, int var2) {
      if (var0 != null && var2 <= 6) {
         if (var0 instanceof CharSequence var3) {
            String var5 = canonAbility(var3.toString());
            if (!var5.isBlank()) {
               var1.add(var5);
            }
         } else if (var0 instanceof Map var4) {
            for (Object var6 : var4.keySet()) {
               collectAbilities(var6, var1, var2 + 1);
            }

            for (Object var15 : var4.values()) {
               collectAbilities(var15, var1, var2 + 1);
            }
         } else if (var0 instanceof Iterable) {
            for (Object var16 : (Iterable)var0) {
               collectAbilities(var16, var1, var2 + 1);
            }
         } else if (!var0.getClass().isArray()) {
            for (String var8 : new String[]{
               "getName",
               "getIdentifier",
               "getResourceIdentifier",
               "getTemplate",
               "getAbility",
               "getAbilities",
               "getNormalAbilities",
               "getHiddenAbilities",
               "all",
               "getAll"
            }) {
               Object var9 = invokeNoArg(var0, var8);
               if (var9 != null && var9 != var0) {
                  collectAbilities(var9, var1, var2 + 1);
               }
            }
         } else {
            for (int var14 = 0; var14 < Array.getLength(var0); var14++) {
               collectAbilities(Array.get(var0, var14), var1, var2 + 1);
            }
         }
      }
   }

   private static String canonAbility(String var0) {
      if (var0 == null) {
         return "";
      } else {
         var0 = stripNamespace(var0).trim().toLowerCase(Locale.ROOT);
         return var0.replace(" ", "").replace("-", "").replace("_", "");
      }
   }

   private static void collectIds(Object var0, Set<String> var1, int var2) {
      if (var0 != null && var2 <= 4) {
         if (var0 instanceof CharSequence var3) {
            String var5 = var3.toString().trim().toLowerCase(Locale.ROOT);
            if (var5.contains(":")) {
               var1.add(var5);
            }
         } else if (var0 instanceof Iterable) {
            for (Object var6 : (Iterable)var0) {
               collectIds(var6, var1, var2 + 1);
            }
         } else if (var0 instanceof Map var4) {
            for (Object var11 : var4.keySet()) {
               collectIds(var11, var1, var2 + 1);
            }

            for (Object var12 : var4.values()) {
               collectIds(var12, var1, var2 + 1);
            }
         } else if (var0.getClass().isArray()) {
            for (int var10 = 0; var10 < Array.getLength(var0); var10++) {
               collectIds(Array.get(var0, var10), var1, var2 + 1);
            }
         }
      }
   }

   public static void applyIVs(Object var0, int[] var1) {
      if (var0 != null && var1 != null) {
         try {
            Class var2 = Class.forName("com.cobblemon.mod.common.api.pokemon.stats.Stats");
            Method var3 = null;

            for (Method var7 : var0.getClass().getMethods()) {
               if (var7.getName().equals("setIV") && var7.getParameterCount() == 2) {
                  var3 = var7;
                  break;
               }
            }

            if (var3 == null) {
               return;
            }

            for (int var9 = 0; var9 < Math.min(6, var1.length); var9++) {
               if (var1[var9] >= 0) {
                  Object var10 = var2.getField(STAT_FIELDS[var9]).get(null);
                  var3.invoke(var0, var10, clampInt(var1[var9], 0, 31));
               }
            }
         } catch (Throwable var8) {
            System.err.println("[CobbleGacha] per-stat IV override failed: " + var8);
         }
      }
   }

   public static int clampLoadedIv(int var0, int var1, int var2) {
      return var0 < 0 ? -1 : Math.max(var1, Math.min(var2, var0));
   }

   public static String normalizePreviewId(String var0) {
      if (var0 == null) {
         return null;
      } else {
         String var1 = var0.trim().toLowerCase(Locale.ROOT);
         int var2 = var1.indexOf(58);
         String var3 = var2 >= 0 ? var1.substring(0, var2 + 1) : "";
         String var4 = var2 >= 0 ? var1.substring(var2 + 1) : var1;
         return var3 + var4.replace("-", "").replace("_", "").replace(".", "").replace("'", "").replace("’", "").replace(" ", "");
      }
   }

   public static void applyFormToPokemon(Object var0, String var1) {
      if (var0 != null) {
         try {
            String var2 = regionAspect(var1);
            LinkedHashSet var3 = new LinkedHashSet();
            Object var4 = invokeNoArg(var0, "getForcedAspects");
            if (var4 instanceof Collection) {
               for (Object var6 : (Collection)var4) {
                  if (var6 != null) {
                     var3.add(String.valueOf(var6));
                  }
               }
            }

            var3.removeIf(var0x -> isRegionalAspect((String)var0x));
            Object var17 = invokeNoArg(var0, "getSpecies");
            Set var18 = Set.of();

            try {
               Object var7 = var17 == null ? null : invokeNoArg(var17, "getResourceIdentifier");
               var18 = PokemonVariantCatalog24.aspectsFor(var7 == null ? "" : String.valueOf(var7), var1);
            } catch (Throwable var15) {
            }

            if (!var18.isEmpty()) {
               var3.addAll(var18);
            } else if (!var2.isBlank()) {
               var3.add(var2);
            }

            boolean var19 = false;

            for (Method var11 : var0.getClass().getMethods()) {
               if (var11.getName().equals("setForcedAspects") && var11.getParameterCount() == 1) {
                  Class var12 = var11.getParameterTypes()[0];
                  if (var12.isInstance(var3) || var12.isAssignableFrom(var3.getClass())) {
                     var11.invoke(var0, var3);
                     var19 = true;
                     break;
                  }
               }
            }

            if (!var19) {
               try {
                  Field var20 = var0.getClass().getDeclaredField("forcedAspects");
                  var20.setAccessible(true);
                  var20.set(var0, var3);
                  var19 = true;
               } catch (Throwable var14) {
               }
            }

            if (var19) {
               invokeNoArg(var0, "updateAspects");
               invokeNoArg(var0, "updateForm");
               return;
            }

            Object var21 = invokeNoArg(var0, "getSpecies");
            Object var22 = selectedForm(var21, var1);
            if (var22 != null) {
               for (Method var13 : var0.getClass().getMethods()) {
                  if (var13.getName().equals("setForm") && var13.getParameterCount() == 1 && var13.getParameterTypes()[0].isInstance(var22)) {
                     var13.invoke(var0, var22);
                     break;
                  }
               }
            }
         } catch (Throwable var16) {
            System.err.println("[CobbleGacha] form preview/apply failed: " + var16);
         }
      }
   }

   private static String regionAspect(String var0) {
      String var1 = canonForm(var0);
      if (var1.equals("alola") || var1.equals("alolan")) {
         return "alolan";
      } else if (var1.equals("galar") || var1.equals("galarian")) {
         return "galarian";
      } else if (!var1.equals("hisui") && !var1.equals("hisuian")) {
         return !var1.equals("paldea") && !var1.equals("paldean") ? var1 : "paldean";
      } else {
         return "hisuian";
      }
   }

   private static boolean isRegionalAspect(String var0) {
      String var1 = canonForm(var0);
      return var1.equals("alola")
         || var1.equals("alolan")
         || var1.equals("galar")
         || var1.equals("galarian")
         || var1.equals("hisui")
         || var1.equals("hisuian")
         || var1.equals("paldea")
         || var1.equals("paldean");
   }

   private static Object createPokemonStack(String var0, String var1) {
      try {
         Class var2 = Class.forName("com.cobbleserverutils.banner.PokemonEntrySettingsHooks");
         Method var3 = var2.getDeclaredMethod("createPokemonStack", String.class, String.class);
         var3.setAccessible(true);
         Object var4 = var3.invoke(null, var0, var1 == null ? "" : var1);
         if (var4 != null) {
            return var4;
         }
      } catch (Throwable var8) {
      }

      try {
         Class var9 = Class.forName("com.cobbleserverutils.banner.PokemonEntrySettingsHooks");
         Method var12 = var9.getDeclaredMethod("createPokemonStack", String.class, String.class);
         var12.setAccessible(true);
         Object var15 = var12.invoke(null, normalizePreviewId(var0), var1 == null ? "" : var1);
         if (var15 != null) {
            return var15;
         }
      } catch (Throwable var7) {
      }

      try {
         Class var10 = Class.forName("com.cobbleserverutils.banner.BannerEditorHooks");
         Method var13 = var10.getDeclaredMethod("createPokemonStackFromId", String.class);
         var13.setAccessible(true);
         Object var16 = var13.invoke(null, var0);
         if (var16 != null) {
            return var16;
         }
      } catch (Throwable var6) {
      }

      try {
         Class var11 = Class.forName("com.cobbleserverutils.banner.BannerEditorHooks");
         Method var14 = var11.getDeclaredMethod("createPokemonStackFromId", String.class);
         var14.setAccessible(true);
         return var14.invoke(null, normalizePreviewId(var0));
      } catch (Throwable var5) {
         return null;
      }
   }

   private static boolean drawItemScaledSafe(Object var0, Object var1, int var2, int var3, int var4) {
      Object var5 = null;
      boolean var6 = false;

      boolean var8;
      try {
         var5 = firstNoArg(var0, "pose", "pose");
         if (var5 == null) {
            return false;
         }

         invokeNamed0(var5, "pushPose", "push", "pushPose");
         var6 = true;
         invokeNumeric3(var5, new String[]{"translate", "translate"}, var2, var3, 0.0);
         invokeNumeric3(var5, new String[]{"scale", "scale"}, var4, var4, 1.0);
         drawItem(var0, var1, 0, 0);
         var8 = true;
      } catch (Throwable var20) {
         return false;
      } finally {
         if (var6 && var5 != null) {
            try {
               invokeNamed0(var5, "popPose", "pop", "popPose");
            } catch (Throwable var19) {
            }
         }
      }

      return var8;
   }

   private static Object firstNoArg(Object var0, String... var1) {
      if (var0 == null) {
         return null;
      } else {
         for (String var5 : var1) {
            try {
               for (Method var9 : var0.getClass().getMethods()) {
                  if (var9.getName().equals(var5) && var9.getParameterCount() == 0) {
                     return var9.invoke(var0);
                  }
               }
            } catch (Throwable var10) {
            }
         }

         return null;
      }
   }

   private static void invokeNamed0(Object var0, String... var1) throws Exception {
      for (String var5 : var1) {
         for (Method var9 : var0.getClass().getMethods()) {
            if (var9.getName().equals(var5) && var9.getParameterCount() == 0) {
               var9.invoke(var0);
               return;
            }
         }
      }

      throw new NoSuchMethodException(Arrays.toString(var1));
   }

   private static void invokeNumeric3(Object var0, String[] var1, double var2, double var4, double var6) throws Exception {
      for (String var11 : var1) {
         for (Method var15 : var0.getClass().getMethods()) {
            if (var15.getName().equals(var11) && var15.getParameterCount() == 3) {
               Class[] var16 = var15.getParameterTypes();

               try {
                  var15.invoke(var0, number(var2, var16[0]), number(var4, var16[1]), number(var6, var16[2]));
                  return;
               } catch (Throwable var18) {
               }
            }
         }
      }

      throw new NoSuchMethodException(Arrays.toString(var1));
   }

   private static Object number(double var0, Class<?> var2) {
      if (var2 == float.class || var2 == Float.class) {
         return (float)var0;
      } else {
         return var2 != int.class && var2 != Integer.class ? var2 != long.class && var2 != Long.class ? var0 : (long)var0 : (int)var0;
      }
   }

   private static void cycleForm(Object var0, int var1) throws Exception {
      String[] var2 = forms();
      setInt(var0, "formIndex", wrap(getInt(var0, "formIndex") + var1, var2.length));
      abilityKey = "";
      cachedAbilities = List.of();
   }

   private static String formKey(Object var0) throws Exception {
      String[] var1 = forms();
      return var1[wrap(getInt(var0, "formIndex"), var1.length)];
   }

   private static String safeFormKey() {
      try {
         return formKey(current());
      } catch (Throwable var1) {
         return "";
      }
   }

   private static String formLabel(Object var0) throws Exception {
      String[] var1 = formLabels();
      return var1[wrap(getInt(var0, "formIndex"), var1.length)];
   }

   private static String shinyLabel(Object var0) throws Exception {
      String var1 = shinies()[wrap(getInt(var0, "shinyMode"), shinies().length)];
      return var1.equalsIgnoreCase("INHERIT") ? "DEFAULT" : var1;
   }

   private static String genderLabel(Object var0) throws Exception {
      String var1 = genders()[wrap(getInt(var0, "gender"), genders().length)];
      return var1.equalsIgnoreCase("INHERIT") ? "DEFAULT" : var1;
   }

   private static String[] forms() {
      return stringArray("FORMS", new String[]{"", "alola", "galar", "hisui", "paldea"});
   }

   private static String[] formLabels() {
      return stringArray("FORM_LABELS", new String[]{"DEFAULT", "ALOLA", "GALAR", "HISUI", "PALDEA"});
   }

   private static String[] shinies() {
      return stringArray("SHINY", new String[]{"INHERIT", "NEVER", "ALWAYS", "CHANCE"});
   }

   private static String[] genders() {
      return stringArray("GENDERS", new String[]{"INHERIT", "MALE", "FEMALE", "GENDERLESS"});
   }

   private static String[] stringArray(String var0, String[] var1) {
      try {
         Class var2 = Class.forName("com.cobbleserverutils.banner.PokemonEntrySettingsHooks");
         Field var3 = var2.getDeclaredField(var0);
         var3.setAccessible(true);
         if (var3.get(null) instanceof String[] var4) {
            return var4;
         }
      } catch (Throwable var6) {
      }

      return var1;
   }

   private static Object speciesObject(String var0) throws Exception {
      String var1 = stripNamespace(normalizePreviewId(var0));
      Class var2 = Class.forName("com.cobblemon.mod.common.api.pokemon.PokemonSpecies");
      Method var3 = var2.getMethod("getByName", String.class);
      return var3.invoke(null, var1);
   }

   private static Object selectedForm(Object var0, String var1) {
      if (var0 == null) {
         return null;
      } else {
         if (var1 == null || var1.isBlank()) {
            Object var2 = invokeNoArg(var0, "getStandardForm");
            if (var2 != null) {
               return var2;
            }
         }

         Object var5 = invokeNoArg(var0, "getForms");
         if (var5 instanceof Iterable) {
            for (Object var4 : (Iterable)var5) {
               if (formMatches(formName(var4), var1)) {
                  return var4;
               }
            }
         }

         return null;
      }
   }

   private static String formName(Object var0) {
      if (var0 == null) {
         return "";
      } else {
         for (String var4 : new String[]{"getName", "getFormOnlyShowdownId", "getShowdownId"}) {
            Object var5 = invokeNoArg(var0, var4);
            if (var5 != null && !String.valueOf(var5).isBlank()) {
               return String.valueOf(var5);
            }
         }

         return String.valueOf(var0);
      }
   }

   private static boolean formMatches(String var0, String var1) {
      String var2 = canonForm(var0);
      String var3 = canonForm(var1);
      String var4 = canonForm(regionAspect(var1));
      return var3.isBlank()
         ? var2.isBlank() || var2.equals("normal") || var2.equals("standard")
         : var2.equals(var3) || var2.equals(var4) || var2.contains(var3) || !var4.isBlank() && var2.contains(var4);
   }

   private static String canonForm(String var0) {
      return var0 == null ? "" : stripNamespace(var0).toLowerCase(Locale.ROOT).replace("-", "").replace("_", "").replace(" ", "");
   }

   private static Object invokeNoArg(Object var0, String var1) {
      if (var0 == null) {
         return null;
      } else {
         try {
            for (Method var5 : var0.getClass().getMethods()) {
               if (var5.getName().equals(var1) && var5.getParameterCount() == 0) {
                  return var5.invoke(var0);
               }
            }
         } catch (Throwable var6) {
         }

         return null;
      }
   }

   private static void reset(Object var0) throws Exception {
      setInt(var0, "shinyMode", 0);
      setDouble(var0, "shinyChance", 5.0);
      setInt(var0, "formIndex", 0);
      setBool(var0, "ivOverride", false);
      Arrays.fill(getIv(var0), -1);
      setString(var0, "heldItem", "");
      setInt(var0, "level", 0);
      setString(var0, "nature", "");
      setString(var0, "ability", "");
      setInt(var0, "gender", 0);
      abilityKey = "";
      cachedAbilities = List.of();
   }

   private static void adjustIv(int[] var0, int var1, int var2) {
      int var3 = var0[var1];
      if (var3 < 0) {
         var3 = var2 < 0 ? 31 : 0;
      }

      var0[var1] = clampInt(var3 + var2, 0, 31);
   }

   private static int[] layout(int var0, int var1) {
      int var2 = Math.max(1100, var0 - 24);
      int var3 = Math.max(680, var1 - 24);
      var2 = Math.min(var2, var0 - 12);
      var3 = Math.min(var3, var1 - 12);
      return new int[]{(var0 - var2) / 2, (var1 - var3) / 2, var2, var3};
   }

   private static Object current() {
      try {
         Class var0 = Class.forName("com.cobbleserverutils.banner.PokemonEntrySettingsHooks");
         Method var1 = var0.getDeclaredMethod("current");
         var1.setAccessible(true);
         return var1.invoke(null);
      } catch (Throwable var2) {
         return null;
      }
   }

   private static String openSpecies() {
      try {
         Class var0 = Class.forName("com.cobbleserverutils.banner.PokemonEntrySettingsHooks");
         Field var1 = var0.getDeclaredField("openSpecies");
         var1.setAccessible(true);
         Object var2 = var1.get(null);
         return var2 == null ? "" : String.valueOf(var2);
      } catch (Throwable var3) {
         return "";
      }
   }

   private static void close() {
      try {
         Class var0 = Class.forName("com.cobbleserverutils.banner.PokemonEntrySettingsHooks");
         Field var1 = var0.getDeclaredField("openSpecies");
         var1.setAccessible(true);
         var1.set(null, null);
         Field var2 = var0.getDeclaredField("focus");
         var2.setAccessible(true);
         var2.set(null, "");
      } catch (Throwable var3) {
      }

      picker = "";
      query = "";
      pickerPage = 0;
   }

   private static Field sf(Object var0, String var1) throws Exception {
      Field var2 = var0.getClass().getDeclaredField(var1);
      var2.setAccessible(true);
      return var2;
   }

   private static int getInt(Object var0, String var1) throws Exception {
      return sf(var0, var1).getInt(var0);
   }

   private static void setInt(Object var0, String var1, int var2) throws Exception {
      sf(var0, var1).setInt(var0, var2);
   }

   private static double getDouble(Object var0, String var1) throws Exception {
      return sf(var0, var1).getDouble(var0);
   }

   private static void setDouble(Object var0, String var1, double var2) throws Exception {
      sf(var0, var1).setDouble(var0, var2);
   }

   private static boolean getBool(Object var0, String var1) throws Exception {
      return sf(var0, var1).getBoolean(var0);
   }

   private static void setBool(Object var0, String var1, boolean var2) throws Exception {
      sf(var0, var1).setBoolean(var0, var2);
   }

   private static String getString(Object var0, String var1) throws Exception {
      Object var2 = sf(var0, var1).get(var0);
      return var2 == null ? "" : String.valueOf(var2);
   }

   private static void setString(Object var0, String var1, String var2) throws Exception {
      sf(var0, var1).set(var0, var2 == null ? "" : var2);
   }

   private static int[] getIv(Object var0) throws Exception {
      return (int[])sf(var0, "iv").get(var0);
   }

   private static Method ui(String var0, int var1) throws Exception {
      Class var2 = Class.forName("com.cobbleserverutils.banner.BannerEditorHooks");

      for (Method var6 : var2.getDeclaredMethods()) {
         if (var6.getName().equals(var0) && var6.getParameterCount() == var1) {
            var6.setAccessible(true);
            return var6;
         }
      }

      throw new NoSuchMethodException(var0);
   }

   private static void panel(Object var0, int var1, int var2, int var3, int var4, int var5, int var6) throws Exception {
      EditorSkin43.panel(var0, var1, var2, var3, var4, var5, var6);
   }

   private static void button(Object var0, int var1, int var2, int var3, int var4, String var5, int var6, int var7) throws Exception {
      EditorSkin43.button(var0, var1, var2, var3, var4, var5, var6, var7);
   }

   private static void text(Object var0, String var1, int var2, int var3, int var4) throws Exception {
      EditorSkin43.text(var0, var1, var2, var3, var4);
   }

   private static void drawItem(Object var0, Object var1, int var2, int var3) throws Exception {
      Class var4 = Class.forName("com.cobbleserverutils.banner.BannerEditorHooks");
      Field var5 = var4.getDeclaredField("drawItem");
      var5.setAccessible(true);
      if (var5.get(null) instanceof Method var6) {
         var6.setAccessible(true);
         var6.invoke(null, var0, var1, var2, var3);
      } else {
         throw new NoSuchMethodException("BannerEditorHooks.drawItem renderer field unavailable");
      }
   }

   private static Object resolveItemStack(String var0) {
      try {
         Class var1 = Class.forName("com.cobbleserverutils.banner.BannerEditorHooks");
         Method var2 = var1.getDeclaredMethod("resolveItemStack", String.class);
         var2.setAccessible(true);
         return var2.invoke(null, var0);
      } catch (Throwable var3) {
         return null;
      }
   }

   private static boolean inside(double var0, double var2, int var4, int var5, int var6, int var7) {
      return var0 >= var4 && var0 < var4 + var6 && var2 >= var5 && var2 < var5 + var7;
   }

   private static int wrap(int var0, int var1) {
      if (var1 <= 0) {
         return 0;
      } else {
         var0 %= var1;
         if (var0 < 0) {
            var0 += var1;
         }

         return var0;
      }
   }

   private static int clampInt(int var0, int var1, int var2) {
      return Math.max(var1, Math.min(var2, var0));
   }

   private static double clamp(double var0, double var2, double var4) {
      return Math.max(var2, Math.min(var4, var0));
   }

   private static String stripNamespace(String var0) {
      int var1 = var0 == null ? -1 : var0.indexOf(58);
      return var1 >= 0 ? var0.substring(var1 + 1) : (var0 == null ? "" : var0);
   }

   private static String pretty(String var0) {
      String var1 = stripNamespace(var0).replace('_', ' ').replace('-', ' ');
      StringBuilder var2 = new StringBuilder();
      boolean var3 = true;

      for (char var7 : var1.toCharArray()) {
         if (var7 == ' ') {
            var2.append(var7);
            var3 = true;
         } else {
            var2.append(var3 ? Character.toUpperCase(var7) : var7);
            var3 = false;
         }
      }

      return var2.toString();
   }

   private static String truncate(String var0, int var1) {
      if (var0 == null) {
         return "";
      } else {
         return var0.length() <= var1 ? var0 : var0.substring(0, Math.max(0, var1 - 3)) + "...";
      }
   }
}
