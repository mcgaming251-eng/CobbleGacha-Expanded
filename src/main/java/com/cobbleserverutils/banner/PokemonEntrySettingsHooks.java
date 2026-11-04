package com.cobbleserverutils.banner;

import com.cobbleserverutils.ConfigFiles56;
import com.cobbleserverutils.client.BannerBuilderSkin41;
import com.cobbleserverutils.client.EditorSkin43;
import java.io.BufferedReader;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.Base64;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Properties;
import java.util.concurrent.ThreadLocalRandom;

public final class PokemonEntrySettingsHooks {
   private static final String[] FORMS = new String[]{"", "alola", "galar", "hisui", "paldea"};
   private static final String[] FORM_LABELS = new String[]{"DEFAULT", "ALOLA", "GALAR", "HISUI", "PALDEA"};
   private static final String[] SHINY = new String[]{"INHERIT", "NEVER", "ALWAYS", "CHANCE"};
   private static final String[] GENDERS = new String[]{"INHERIT", "MALE", "FEMALE", "GENDERLESS"};
   private static final String[] IV_NAMES = new String[]{"HP", "ATK", "DEF", "SPA", "SPD", "SPE"};
   private static final String[] STAT_FIELDS = new String[]{"HP", "ATTACK", "DEFENCE", "SPECIAL_ATTACK", "SPECIAL_DEFENCE", "SPEED"};
   private static final Map<String, PokemonEntrySettingsHooks.Settings> CLIENT = new LinkedHashMap<>();
   private static volatile String openSpecies;
   private static volatile String focus = "";
   private static volatile int lastWidth;
   private static volatile int lastHeight;
   private static final ThreadLocal<PokemonEntrySettingsHooks.Settings> PENDING = new ThreadLocal<>();
   private static volatile long serverStamp = Long.MIN_VALUE;
   private static volatile Properties serverProps = new Properties();

   private PokemonEntrySettingsHooks() {
   }

   public static void onOpenCreate() {
      CLIENT.clear();
      openSpecies = null;
      focus = "";
   }

   public static String decorateSaveAction(String var0) {
      if (var0 == null) {
         return null;
      } else if (!var0.startsWith("SAVEFULL|") && !var0.startsWith("CREATEFULL|")) {
         return var0;
      } else {
         String var1 = pack(CLIENT);
         return var0 + "|" + b64(var1);
      }
   }

   public static boolean acceptControl(String var0) {
      if (var0 != null && var0.startsWith("@CBEDITOR|POKESET|")) {
         String var1 = var0.substring("@CBEDITOR|POKESET|".length());

         try {
            CLIENT.clear();
            CLIENT.putAll(unpack(unb64(var1)));
         } catch (Throwable var3) {
            System.err.println("[CobbleGacha] Could not decode Pokemon override settings: " + var3);
         }

         return true;
      } else {
         return false;
      }
   }

   public static boolean handleBuilderClick(double var0, double var2, int var4, int var5) {
      lastWidth = var4;
      lastHeight = var5;

      try {
         if (openSpecies != null) {
            return handleOverlayClick(var0, var2, var4, var5);
         }

         if (!"BUILDER".equals(strField("mode")) || !"POKEMON".equals(strField("builderTab"))) {
            return false;
         }

         List var6 = listField("draftPokemon");
         int var7 = intField("builderPage");
         int[] var8 = builderBox(var4, var5);
         int var9 = var8[0] + 455;
         int var10 = var8[1] + 56;
         int var11 = var8[2] - 480;
         int var12 = Math.max(5, Math.min(9, (var8[3] - 170) / 38));
         int var13 = var7 * var12;

         for (int var14 = 0; var14 < var12 && var13 + var14 < var6.size(); var14++) {
            int var15 = var10 + 36 + var14 * 38;
            int var16 = var9 + var11 - 252;
            if (inside(var0, var2, var16, var15 + 4, 36, 24)) {
               Object var17 = var6.get(var13 + var14);
               String var18 = (String)getField(var17, "id");
               openSpecies = canon(var18);
               CLIENT.computeIfAbsent(openSpecies, var0x -> {
                  PokemonEntrySettingsHooks.Settings var1 = new PokemonEntrySettingsHooks.Settings();
                  var1.species = var0x;
                  return var1;
               });
               focus = "";
               return true;
            }
         }
      } catch (Throwable var19) {
         System.err.println("[CobbleGacha] Pokemon settings click failed: " + var19);
      }

      return false;
   }

   private static boolean handleOverlayClick(double var0, double var2, int var4, int var5) throws Exception {
      int[] var6 = overlayBox(var4, var5);
      int var7 = var6[0];
      int var8 = var6[1];
      int var9 = var6[2];
      int var10 = var6[3];
      PokemonEntrySettingsHooks.Settings var11 = current();
      if (var11 == null) {
         openSpecies = null;
         return true;
      } else if (inside(var0, var2, var7 + var9 - 36, var8 + 8, 26, 22)) {
         openSpecies = null;
         focus = "";
         return true;
      } else {
         int var12 = var7 + 28;
         int var13 = var7 + 225;
         int var14 = var8 + 72;
         byte var15 = 38;
         String var16 = PokemonVariantCatalog24.form(openSpecies);
         if (inside(var0, var2, var13, var14, 34, 24)) {
            if (var16.isBlank()) {
               var11.formIndex = (var11.formIndex + FORMS.length - 1) % FORMS.length;
            }

            return true;
         } else if (inside(var0, var2, var13 + 190, var14, 34, 24)) {
            if (var16.isBlank()) {
               var11.formIndex = (var11.formIndex + 1) % FORMS.length;
            }

            return true;
         } else {
            var14 += var15;
            if (inside(var0, var2, var13, var14, 224, 24)) {
               var11.shinyMode = (var11.shinyMode + 1) % SHINY.length;
               return true;
            } else {
               var14 += var15;
               if (inside(var0, var2, var13, var14, 34, 24)) {
                  var11.shinyChance = Math.max(0.0, var11.shinyChance - 1.0);
                  return true;
               } else if (inside(var0, var2, var13 + 190, var14, 34, 24)) {
                  var11.shinyChance = Math.min(100.0, var11.shinyChance + 1.0);
                  return true;
               } else {
                  var14 += var15;
                  if (inside(var0, var2, var13, var14, 34, 24)) {
                     var11.level = Math.max(0, var11.level - 1);
                     return true;
                  } else if (inside(var0, var2, var13 + 190, var14, 34, 24)) {
                     var11.level = Math.min(100, var11.level + 1);
                     return true;
                  } else {
                     var14 += var15;
                     if (inside(var0, var2, var13, var14, 224, 24)) {
                        var11.gender = (var11.gender + 1) % GENDERS.length;
                        return true;
                     } else {
                        var14 += var15;
                        if (inside(var0, var2, var13, var14, 224, 24)) {
                           focus = "held";
                           return true;
                        } else if (inside(var0, var2, var13 + 232, var14, 54, 24)) {
                           var11.heldItem = "";
                           focus = "";
                           return true;
                        } else {
                           var14 += var15;
                           if (inside(var0, var2, var13, var14, 224, 24)) {
                              focus = "nature";
                              return true;
                           } else if (inside(var0, var2, var13 + 232, var14, 54, 24)) {
                              var11.nature = "";
                              focus = "";
                              return true;
                           } else {
                              var14 += var15;
                              if (inside(var0, var2, var13, var14, 224, 24)) {
                                 focus = "ability";
                                 return true;
                              } else if (inside(var0, var2, var13 + 232, var14, 54, 24)) {
                                 var11.ability = "";
                                 focus = "";
                                 return true;
                              } else {
                                 int var17 = var7 + var9 - 300;
                                 int var18 = var8 + 72;
                                 if (inside(var0, var2, var17, var18, 180, 24)) {
                                    var11.ivOverride = !var11.ivOverride;
                                    return true;
                                 } else {
                                    var18 += 42;

                                    for (int var19 = 0; var19 < 6; var19++) {
                                       int var20 = var18 + var19 * 38;
                                       if (inside(var0, var2, var17 + 86, var20, 28, 24)) {
                                          var11.iv[var19] = Math.max(0, var11.iv[var19] - 1);
                                          return true;
                                       }

                                       if (inside(var0, var2, var17 + 166, var20, 28, 24)) {
                                          var11.iv[var19] = Math.min(31, var11.iv[var19] + 1);
                                          return true;
                                       }
                                    }

                                    if (inside(var0, var2, var7 + 24, var8 + var10 - 42, 92, 24)) {
                                       CLIENT.remove(openSpecies);
                                       openSpecies = null;
                                       focus = "";
                                       return true;
                                    } else if (inside(var0, var2, var7 + var9 - 116, var8 + var10 - 42, 92, 24)) {
                                       openSpecies = null;
                                       focus = "";
                                       return true;
                                    } else {
                                       focus = "";
                                       return true;
                                    }
                                 }
                              }
                           }
                        }
                     }
                  }
               }
            }
         }
      }
   }

   public static boolean handleCharTyped(char var0, int var1) {
      if (openSpecies == null) {
         return false;
      } else if (focus.isEmpty()) {
         return true;
      } else {
         if (var0 >= ' ' && var0 < 127 && (Character.isLetterOrDigit(var0) || "_:-./".indexOf(var0) >= 0)) {
            PokemonEntrySettingsHooks.Settings var2 = current();
            if (var2 == null) {
               return true;
            }

            String var3 = getFocused(var2);
            if (var3.length() < 80) {
               setFocused(var2, var3 + var0);
            }
         }

         return true;
      }
   }

   public static boolean handleKeyPressed(int var0, int var1, int var2) {
      if (openSpecies == null) {
         return false;
      } else {
         PokemonEntrySettingsHooks.Settings var3 = current();
         if (var0 == 256) {
            openSpecies = null;
            focus = "";
            return true;
         } else {
            if (var3 != null && !focus.isEmpty()) {
               if (var0 == 259) {
                  String var4 = getFocused(var3);
                  if (!var4.isEmpty()) {
                     setFocused(var3, var4.substring(0, var4.length() - 1));
                  }

                  return true;
               }

               if (var0 == 257 || var0 == 335) {
                  focus = "";
                  return true;
               }
            }

            return true;
         }
      }
   }

   private static String getFocused(PokemonEntrySettingsHooks.Settings var0) {
      String var1 = focus;

      return switch (var1) {
         case "held" -> var0.heldItem;
         case "nature" -> var0.nature;
         case "ability" -> var0.ability;
         default -> "";
      };
   }

   private static void setFocused(PokemonEntrySettingsHooks.Settings var0, String var1) {
      if ("held".equals(focus)) {
         var0.heldItem = var1;
      }

      if ("nature".equals(focus)) {
         var0.nature = var1;
      }

      if ("ability".equals(focus)) {
         var0.ability = var1;
      }
   }

   public static void renderEditor(Object var0, int var1, int var2) {
      lastWidth = var1;
      lastHeight = var2;

      try {
         if ("BUILDER".equals(strField("mode")) && "POKEMON".equals(strField("builderTab"))) {
            renderRowExtras(var0, var1, var2);
         }

         if (openSpecies != null) {
            renderOverlay(var0, var1, var2);
         }
      } catch (Throwable var4) {
         System.err.println("[CobbleGacha] Pokemon settings render failed: " + var4);
      }
   }

   private static void renderRowExtras(Object var0, int var1, int var2) throws Exception {
      List var3 = listField("draftPokemon");
      int var4 = intField("builderPage");
      int[] var5 = builderBox(var1, var2);
      int var6 = var5[0] + 455;
      int var7 = var5[1] + 56;
      int var8 = var5[2] - 480;
      int var9 = Math.max(5, Math.min(9, (var5[3] - 170) / 38));
      int var10 = var4 * var9;

      for (int var11 = 0; var11 < var9 && var10 + var11 < var3.size(); var11++) {
         Object var12 = var3.get(var10 + var11);
         String var13 = (String)getField(var12, "id");
         String var14 = canon(var13);
         int var15 = var7 + 36 + var11 * 38;
         PokemonEntrySettingsHooks.Settings var16 = CLIENT.get(var14);
         boolean var17 = var16 != null
            && (
               var16.formIndex != 0
                  || var16.shinyMode != 0
                  || var16.ivOverride
                  || !var16.heldItem.isBlank()
                  || var16.level > 0
                  || !var16.nature.isBlank()
                  || !var16.ability.isBlank()
                  || var16.gender != 0
            );
         BannerBuilderSkin41.button(var0, var6 + var8 - 252, var15 + 4, 36, 24, "SET", var17 ? -14394554 : -13546637, -1);
         if (var16 != null && var16.formIndex > 0) {
            Object var18 = createPokemonStack(var13, effectiveForm(var13, var16));
            panel(var0, var6 + 6, var15 + 6, 18, 18, -15261391, -15261391);
            if (var18 != null) {
               drawItem(var0, var18, var6 + 7, var15 + 7);
            }
         }
      }
   }

   private static void renderOverlay(Object var0, int var1, int var2) throws Exception {
      PokemonEntrySettingsHooks.Settings var3 = current();
      if (var3 == null) {
         openSpecies = null;
      } else {
         int[] var4 = overlayBox(var1, var2);
         int var5 = var4[0];
         int var6 = var4[1];
         int var7 = var4[2];
         int var8 = var4[3];
         panel(var0, var5, var6, var7, var8, -15722458, -12430997);
         panel(var0, var5, var6, var7, 38, -14338991, -12430997);
         text(var0, "POKEMON SETTINGS", var5 + 18, var6 + 14, -11442);
         text(var0, pretty(openSpecies), var5 + 180, var6 + 14, -1);
         button(var0, var5 + var7 - 36, var6 + 8, 26, 22, "X", -10016204, -1);
         Object var9 = createPokemonStack(openSpecies, effectiveForm(openSpecies, var3));
         if (var9 != null) {
            drawItem(var0, var9, var5 + 26, var6 + 50);
         }

         int var10 = var5 + 28;
         int var11 = var5 + 225;
         int var12 = var6 + 72;
         byte var13 = 38;
         text(var0, "FORM / REGION", var10, var12 + 8, -6442802);
         button(var0, var11, var12, 34, 24, "<", -14009509, -1);
         button(var0, var11 + 40, var12, 144, 24, formLabel(openSpecies, var3), -14404529, -1);
         button(var0, var11 + 190, var12, 34, 24, ">", -14009509, -1);
         var12 += var13;
         text(var0, "SHINY MODE", var10, var12 + 8, -6442802);
         button(var0, var11, var12, 224, 24, SHINY[var3.shinyMode], var3.shinyMode == 2 ? -10794478 : -14009509, -1);
         var12 += var13;
         text(var0, "SHINY CHANCE", var10, var12 + 8, -6442802);
         button(var0, var11, var12, 34, 24, "-", -14009509, -1);
         button(var0, var11 + 40, var12, 144, 24, String.format(Locale.ROOT, "%.1f%%", var3.shinyChance), -14997957, -11442);
         button(var0, var11 + 190, var12, 34, 24, "+", -14009509, -1);
         var12 += var13;
         text(var0, "LEVEL OVERRIDE", var10, var12 + 8, -6442802);
         button(var0, var11, var12, 34, 24, "-", -14009509, -1);
         button(var0, var11 + 40, var12, 144, 24, var3.level == 0 ? "INHERIT" : Integer.toString(var3.level), -14997957, -1);
         button(var0, var11 + 190, var12, 34, 24, "+", -14009509, -1);
         var12 += var13;
         text(var0, "GENDER", var10, var12 + 8, -6442802);
         button(var0, var11, var12, 224, 24, GENDERS[var3.gender], -14009509, -1);
         var12 += var13;
         text(var0, "HELD ITEM", var10, var12 + 8, -6442802);
         field(var0, var11, var12, 224, var3.heldItem, "held", "cobblemon:leftovers");
         button(var0, var11 + 232, var12, 54, 24, "CLEAR", -11851212, -1);
         var12 += var13;
         text(var0, "NATURE", var10, var12 + 8, -6442802);
         field(var0, var11, var12, 224, var3.nature, "nature", "adamant");
         button(var0, var11 + 232, var12, 54, 24, "CLEAR", -11851212, -1);
         var12 += var13;
         text(var0, "ABILITY", var10, var12 + 8, -6442802);
         field(var0, var11, var12, 224, var3.ability, "ability", "inherit / ability id");
         button(var0, var11 + 232, var12, 54, 24, "CLEAR", -11851212, -1);
         int var14 = var5 + var7 - 300;
         int var15 = var6 + 72;
         text(var0, "CUSTOM IVS", var14, var15 - 20, -11442);
         button(var0, var14, var15, 180, 24, var3.ivOverride ? "OVERRIDE: ON" : "OVERRIDE: INHERIT", var3.ivOverride ? -14394554 : -14009509, -1);
         var15 += 42;

         for (int var16 = 0; var16 < 6; var16++) {
            int var17 = var15 + var16 * 38;
            text(var0, IV_NAMES[var16], var14, var17 + 8, -6442802);
            button(var0, var14 + 86, var17, 28, 24, "-", -14009509, -1);
            button(var0, var14 + 120, var17, 40, 24, Integer.toString(var3.iv[var16]), -14997957, var3.ivOverride ? -11442 : -9536107);
            button(var0, var14 + 166, var17, 28, 24, "+", -14009509, -1);
         }

         text(var0, "Per-Pokemon IVs override the banner rarity IV rules.", var14, var15 + 228 + 4, -8416852);
         text(var0, "Form, shiny, held item, level, nature and ability apply only to this Pokemon.", var5 + 28, var6 + var8 - 62, -8416852);
         button(var0, var5 + 24, var6 + var8 - 42, 92, 24, "RESET", -10016204, -1);
         button(var0, var5 + var7 - 116, var6 + var8 - 42, 92, 24, "DONE", -14394554, -1);
      }
   }

   private static void field(Object var0, int var1, int var2, int var3, String var4, String var5, String var6) throws Exception {
      boolean var7 = var5.equals(focus);
      panel(var0, var1, var2, var3, 24, var7 ? -15326664 : -15656149, var7 ? -11442 : -12430997);
      String var8 = var4 != null && !var4.isBlank() ? var4 + (var7 ? "_" : "") : "<" + var6 + ">";
      text(var0, truncate(var8, 30), var1 + 7, var2 + 8, var4 != null && !var4.isBlank() ? -1 : -9469798);
   }

   public static void persistAfterSave(String var0, String[] var1) {
      if (var0 != null && !var0.isBlank() && var1 != null && var1.length > 10) {
         try {
            String var2 = unb64(var1[10]);
            Path var3 = configPath();
            if (var3 == null || !Files.exists(var3)) {
               return;
            }

            String var4 = "banner." + var0 + ".pokemonOverrides=";
            ArrayList var5 = new ArrayList<>(Files.readAllLines(var3, StandardCharsets.UTF_8));
            boolean var6 = false;

            for (int var7 = 0; var7 < var5.size(); var7++) {
               if (((String)var5.get(var7)).startsWith(var4)) {
                  var5.set(var7, var4 + var2);
                  var6 = true;
                  break;
               }
            }

            if (!var6) {
               var5.add("");
               var5.add("# Per-Pokemon overrides from Banner Editor");
               var5.add(var4 + var2);
            }

            Path var11 = ConfigFiles56.relocate(var3.resolveSibling(var3.getFileName() + ".tmp-pokemon-settings"));
            Files.write(var11, var5, StandardCharsets.UTF_8);

            try {
               Files.move(var11, var3, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
            } catch (Throwable var9) {
               Files.move(var11, var3, StandardCopyOption.REPLACE_EXISTING);
            }

            serverStamp = Long.MIN_VALUE;
         } catch (Throwable var10) {
            System.err.println("[CobbleGacha] Could not persist Pokemon overrides: " + var10);
         }
      }
   }

   public static void sendSettingsAfterDetail(Object var0, String var1) {
      try {
         Map var2 = loadForBanner(var1);
         String var3 = "@CBEDITOR|POKESET|" + b64(pack(var2));
         Method var4 = BannerEditorServerNet.class.getDeclaredMethod("sendRaw", Object.class, String.class);
         var4.setAccessible(true);
         var4.invoke(null, var0, var3);
      } catch (Throwable var5) {
         System.err.println("[CobbleGacha] Could not send Pokemon overrides: " + var5);
      }
   }

   public static void prepareGrant(String var0) {
      try {
         Method var1 = BannerCustomRewardHooks.class.getDeclaredMethod("currentBannerIndex");
         var1.setAccessible(true);
         int var2 = ((Number)var1.invoke(null)).intValue();
         BannerTestRuntime.BannerDef var3 = BannerTestRuntime.byIndex(var2);
         if (var3 == null) {
            PENDING.remove();
            return;
         }

         Field var4 = var3.getClass().getDeclaredField("id");
         var4.setAccessible(true);
         String var5 = String.valueOf(var4.get(var3));
         PokemonEntrySettingsHooks.Settings var6 = loadForBanner(var5).get(canon(var0));
         if (var6 == null && PokemonVariantCatalog24.isVariant(var0)) {
            var6 = new PokemonEntrySettingsHooks.Settings();
            var6.species = canon(var0);
         }

         if (var6 == null) {
            PENDING.remove();
         } else {
            PENDING.set(var6.copy());
         }
      } catch (Throwable var7) {
         PENDING.remove();
      }
   }

   public static boolean overrideShiny(boolean var0) {
      PokemonEntrySettingsHooks.Settings var1 = PENDING.get();
      if (var1 != null && var1.shinyMode != 0) {
         boolean var2 = var1.shinyMode == 2 || var1.shinyMode == 3 && ThreadLocalRandom.current().nextDouble(100.0) < var1.shinyChance;
         if (var1.shinyMode == 1) {
            var2 = false;
         }

         var1.resolvedShiny = var2;
         return var2;
      } else {
         return var0;
      }
   }

   public static int overrideLevel(int var0) {
      PokemonEntrySettingsHooks.Settings var1 = PENDING.get();
      return var1 != null && var1.level > 0 ? var1.level : var0;
   }

   public static void applyPendingProperties(Object var0) {
      PokemonEntrySettingsHooks.Settings var1 = PENDING.get();
      if (var1 != null && var0 != null) {
         try {
            if (var1.level > 0) {
               invokeSetter(var0, "setLevel", var1.level);
            }

            if (var1.shinyMode != 0) {
               Boolean var2 = var1.resolvedShiny;
               if (var2 == null) {
                  var2 = overrideShiny(false);
               }

               invokeSetter(var0, "setShiny", var2);
            }

            String var4 = PokemonVariantCatalog24.form(var1.species);
            if (!var4.isBlank()) {
               invokeSetter(var0, "setForm", var4);
            } else if (var1.formIndex > 0) {
               invokeSetter(var0, "setForm", FORMS[var1.formIndex]);
            }

            if (!var1.heldItem.isBlank()) {
               invokeSetter(var0, "setHeldItem", var1.heldItem.trim());
            }

            if (!var1.nature.isBlank()) {
               invokeSetter(var0, "setNature", var1.nature.trim().toLowerCase(Locale.ROOT));
            }

            if (!var1.ability.isBlank()) {
               invokeSetter(var0, "setAbility", var1.ability.trim().toLowerCase(Locale.ROOT));
            }

            if (var1.gender > 0) {
               invokeEnumSetter(var0, "setGender", GENDERS[var1.gender]);
            }
         } catch (Throwable var3) {
            System.err.println("[CobbleGacha] Pokemon property override partly failed: " + var3);
         }
      }
   }

   public static void applyPendingPokemon(Object var0) {
      PokemonEntrySettingsHooks.Settings var1 = PENDING.get();

      try {
         if (var1 == null || var0 == null) {
            return;
         }

         String var2 = PokemonVariantCatalog24.form(var1.species);
         if (!var2.isBlank()) {
            applyFormToPokemon(var0, var2);
         } else if (var1.formIndex > 0) {
            applyFormToPokemon(var0, FORMS[var1.formIndex]);
         }

         if (var1.ivOverride) {
            applyIVs(var0, var1.iv);
         }
      } catch (Throwable var6) {
         System.err.println("[CobbleGacha] Pokemon post-create override partly failed: " + var6);
         return;
      } finally {
         PENDING.remove();
      }
   }

   private static Object createPokemonStack(String var0, String var1) {
      String var2 = PokemonVariantCatalog24.form(var0);
      return PreviewCompatHooks.createPokemonStack(PokemonVariantCatalog24.baseId(var0), var2.isBlank() ? var1 : var2);
   }

   private static String effectiveForm(String var0, PokemonEntrySettingsHooks.Settings var1) {
      String var2 = PokemonVariantCatalog24.form(var0);
      return var2.isBlank() ? FORMS[var1.formIndex] : var2;
   }

   private static String formLabel(String var0, PokemonEntrySettingsHooks.Settings var1) {
      String var2 = PokemonVariantCatalog24.form(var0);
      return var2.isBlank() ? FORM_LABELS[var1.formIndex] : "VARIANT: " + var2.replace('_', ' ').toUpperCase(Locale.ROOT);
   }

   private static String regionAspect(String var0) {
      return switch (var0) {
         case "alola" -> "alolan";
         case "galar" -> "galarian";
         case "hisui" -> "hisuian";
         case "paldea" -> "paldean";
         default -> var0;
      };
   }

   private static String formName(Object var0) {
      for (String var4 : new String[]{"getName", "getFormOnlyShowdownId", "getShowdownId"}) {
         try {
            Object var5 = var0.getClass().getMethod(var4).invoke(var0);
            if (var5 != null) {
               return String.valueOf(var5).toLowerCase(Locale.ROOT);
            }
         } catch (Throwable var6) {
         }
      }

      return String.valueOf(var0).toLowerCase(Locale.ROOT);
   }

   private static boolean formMatches(String var0, String var1) {
      String var2 = regionAspect(var1);
      return var0.equals(var1) || var0.equals(var2) || var0.contains(var1) || var0.contains(var2);
   }

   private static void applyIVs(Object var0, int[] var1) throws Exception {
      PokemonSettingsUi375.applyIVs(var0, var1);
   }

   private static Map<String, PokemonEntrySettingsHooks.Settings> loadForBanner(String var0) {
      LinkedHashMap var1 = new LinkedHashMap();

      try {
         Properties var2 = serverProperties();
         String var3 = var2.getProperty("banner." + var0 + ".pokemonOverrides", "");
         var1.putAll(unpack(var3));
      } catch (Throwable var4) {
      }

      return var1;
   }

   private static Properties serverProperties() throws Exception {
      Path var0 = configPath();
      if (var0 == null) {
         return new Properties();
      } else {
         long var1 = Files.exists(var0) ? Files.getLastModifiedTime(var0).toMillis() : 0L;
         if (var1 != serverStamp) {
            synchronized (PokemonEntrySettingsHooks.class) {
               if (var1 != serverStamp) {
                  Properties var4 = new Properties();
                  if (Files.exists(var0)) {
                     try (BufferedReader var5 = Files.newBufferedReader(var0, StandardCharsets.UTF_8)) {
                        var4.load(var5);
                     }
                  }

                  serverProps = var4;
                  serverStamp = var1;
               }
            }
         }

         return serverProps;
      }
   }

   private static Path configPath() {
      try {
         Field var0 = BannerEditorServerNet.class.getDeclaredField("CONFIG");
         var0.setAccessible(true);
         return (Path)var0.get(null);
      } catch (Throwable var1) {
         return ConfigFiles56.relocate(ConfigPathHooks.relocate(ConfigFiles56.relocate(Paths.get("config", "cobbleserverutils-banners.properties"))));
      }
   }

   private static String pack(Map<String, PokemonEntrySettingsHooks.Settings> var0) {
      StringBuilder var1 = new StringBuilder();

      for (PokemonEntrySettingsHooks.Settings var3 : var0.values()) {
         if (var3 != null && var3.species != null && !var3.species.isBlank()) {
            if (var1.length() > 0) {
               var1.append(';');
            }

            var1.append(e(var3.species))
               .append(',')
               .append(var3.shinyMode)
               .append(',')
               .append(String.format(Locale.ROOT, "%.3f", var3.shinyChance))
               .append(',')
               .append(var3.formIndex)
               .append(',')
               .append(var3.ivOverride ? 1 : 0);

            for (int var7 : var3.iv) {
               var1.append(',').append(var7);
            }

            var1.append(',')
               .append(e(var3.heldItem))
               .append(',')
               .append(var3.level)
               .append(',')
               .append(e(var3.nature))
               .append(',')
               .append(e(var3.ability))
               .append(',')
               .append(var3.gender);
         }
      }

      return var1.toString();
   }

   private static Map<String, PokemonEntrySettingsHooks.Settings> unpack(String var0) {
      LinkedHashMap var1 = new LinkedHashMap();
      if (var0 != null && !var0.isBlank()) {
         for (String var5 : var0.split(";")) {
            try {
               String[] var6 = var5.split(",", -1);
               if (var6.length >= 16) {
                  PokemonEntrySettingsHooks.Settings var7 = new PokemonEntrySettingsHooks.Settings();
                  int var8 = 0;
                  var7.species = canon(d(var6[var8++]));
                  var7.shinyMode = clamp(pi(var6[var8++], 0), 0, 3);
                  var7.shinyChance = Math.max(0.0, Math.min(100.0, pd(var6[var8++], 5.0)));
                  var7.formIndex = clamp(pi(var6[var8++], 0), 0, FORMS.length - 1);
                  var7.ivOverride = "1".equals(var6[var8++]);

                  for (int var9 = 0; var9 < 6; var9++) {
                     var7.iv[var9] = PokemonSettingsUi375.clampLoadedIv(pi(var6[var8++], 31), 0, 31);
                  }

                  var7.heldItem = d(var6[var8++]);
                  var7.level = clamp(pi(var6[var8++], 0), 0, 100);
                  var7.nature = d(var6[var8++]);
                  var7.ability = d(var6[var8++]);
                  var7.gender = clamp(pi(var6[var8++], 0), 0, GENDERS.length - 1);
                  var1.put(var7.species, var7);
               }
            } catch (Throwable var10) {
            }
         }

         return var1;
      } else {
         return var1;
      }
   }

   private static String e(String var0) {
      return Base64.getUrlEncoder().withoutPadding().encodeToString((var0 == null ? "" : var0).getBytes(StandardCharsets.UTF_8));
   }

   private static String d(String var0) {
      try {
         return new String(Base64.getUrlDecoder().decode(var0), StandardCharsets.UTF_8);
      } catch (Throwable var2) {
         return "";
      }
   }

   private static String b64(String var0) {
      return Base64.getEncoder().encodeToString((var0 == null ? "" : var0).getBytes(StandardCharsets.UTF_8));
   }

   private static String unb64(String var0) {
      try {
         return new String(Base64.getDecoder().decode(var0), StandardCharsets.UTF_8);
      } catch (Throwable var2) {
         return "";
      }
   }

   private static PokemonEntrySettingsHooks.Settings current() {
      return openSpecies == null ? null : CLIENT.computeIfAbsent(openSpecies, var0 -> {
         PokemonEntrySettingsHooks.Settings var1 = new PokemonEntrySettingsHooks.Settings();
         var1.species = var0;
         return var1;
      });
   }

   private static int[] overlayBox(int var0, int var1) {
      int var2 = Math.min(920, Math.max(820, var0 - 50));
      int var3 = Math.min(500, Math.max(440, var1 - 50));
      return new int[]{(var0 - var2) / 2, (var1 - var3) / 2, var2, var3};
   }

   private static int[] builderBox(int var0, int var1) throws Exception {
      Method var2 = BannerEditorHooks.class.getDeclaredMethod("builderBox", int.class, int.class);
      var2.setAccessible(true);
      return (int[])var2.invoke(null, var0, var1);
   }

   private static boolean inside(double var0, double var2, int var4, int var5, int var6, int var7) {
      return var0 >= var4 && var0 < var4 + var6 && var2 >= var5 && var2 < var5 + var7;
   }

   private static Field field(String var0) throws Exception {
      Field var1 = BannerEditorHooks.class.getDeclaredField(var0);
      var1.setAccessible(true);
      return var1;
   }

   private static String strField(String var0) throws Exception {
      return String.valueOf(field(var0).get(null));
   }

   private static int intField(String var0) throws Exception {
      return ((Number)field(var0).get(null)).intValue();
   }

   private static List<?> listField(String var0) throws Exception {
      return (List<?>)field(var0).get(null);
   }

   private static Object getField(Object var0, String var1) throws Exception {
      Field var2 = var0.getClass().getDeclaredField(var1);
      var2.setAccessible(true);
      return var2.get(var0);
   }

   private static Method ui(String var0, Class<?>... var1) throws Exception {
      Method var2 = BannerEditorHooks.class.getDeclaredMethod(var0, var1);
      var2.setAccessible(true);
      return var2;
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
      Field var4 = field("drawItem");
      Method var5 = (Method)var4.get(null);
      if (var5 != null) {
         var5.invoke(null, var0, var1, var2, var3);
      }
   }

   private static String pretty(String var0) {
      String var1 = canon(var0);
      int var2 = var1.indexOf(58);
      if (var2 >= 0) {
         var1 = var1.substring(var2 + 1);
      }

      StringBuilder var3 = new StringBuilder();

      for (String var7 : var1.split("_")) {
         if (var3.length() > 0) {
            var3.append(' ');
         }

         if (!var7.isEmpty()) {
            var3.append(Character.toUpperCase(var7.charAt(0))).append(var7.substring(1));
         }
      }

      return var3.toString();
   }

   private static String truncate(String var0, int var1) {
      return var0 == null ? "" : (var0.length() <= var1 ? var0 : var0.substring(0, Math.max(0, var1 - 3)) + "...");
   }

   private static String canon(String var0) {
      return var0 == null ? "" : var0.trim().toLowerCase(Locale.ROOT);
   }

   private static int pi(String var0, int var1) {
      try {
         return Integer.parseInt(var0);
      } catch (Throwable var3) {
         return var1;
      }
   }

   private static double pd(String var0, double var1) {
      try {
         return Double.parseDouble(var0);
      } catch (Throwable var4) {
         return var1;
      }
   }

   private static int clamp(int var0, int var1, int var2) {
      return Math.max(var1, Math.min(var2, var0));
   }

   private static Object invokeNoArg(Object var0, String var1) {
      try {
         return var0.getClass().getMethod(var1).invoke(var0);
      } catch (Throwable var3) {
         return null;
      }
   }

   private static void invokeSetter(Object var0, String var1, Object var2) {
      for (Method var6 : var0.getClass().getMethods()) {
         if (var6.getName().equals(var1) && var6.getParameterCount() == 1) {
            Class var7 = var6.getParameterTypes()[0];

            try {
               if (var2 == null || var7.isInstance(var2) || var7 == int.class && var2 instanceof Integer || var7 == boolean.class && var2 instanceof Boolean) {
                  var6.invoke(var0, var2);
                  return;
               }
            } catch (Throwable var9) {
            }
         }
      }
   }

   private static void invokeEnumSetter(Object var0, String var1, String var2) {
      for (Method var6 : var0.getClass().getMethods()) {
         if (var6.getName().equals(var1) && var6.getParameterCount() == 1 && var6.getParameterTypes()[0].isEnum()) {
            try {
               Enum var7 = Enum.valueOf((Class<Enum>)var6.getParameterTypes()[0], var2);
               var6.invoke(var0, var7);
               return;
            } catch (Throwable var8) {
            }
         }
      }
   }

   private static boolean lambda$applyFormToPokemon$1(Object var0) {
      String var1 = String.valueOf(var0).toLowerCase(Locale.ROOT);
      return var1.contains("alola") || var1.contains("galar") || var1.contains("hisui") || var1.contains("paldea");
   }

   private static void applyFormToPokemon(Object var0, String var1) throws Exception {
      PokemonSettingsUi375.applyFormToPokemon(var0, var1);
   }

   public static final class Settings {
      String species = "";
      int shinyMode = 0;
      double shinyChance = 5.0;
      int formIndex = 0;
      boolean ivOverride = false;
      int[] iv = new int[]{-1, -1, -1, -1, -1, -1};
      String heldItem = "";
      int level = 0;
      String nature = "";
      String ability = "";
      int gender = 0;
      transient Boolean resolvedShiny = null;

      PokemonEntrySettingsHooks.Settings copy() {
         PokemonEntrySettingsHooks.Settings var1 = new PokemonEntrySettingsHooks.Settings();
         var1.species = this.species;
         var1.shinyMode = this.shinyMode;
         var1.shinyChance = this.shinyChance;
         var1.formIndex = this.formIndex;
         var1.ivOverride = this.ivOverride;
         var1.iv = (int[])this.iv.clone();
         var1.heldItem = this.heldItem;
         var1.level = this.level;
         var1.nature = this.nature;
         var1.ability = this.ability;
         var1.gender = this.gender;
         var1.resolvedShiny = this.resolvedShiny;
         return var1;
      }
   }
}
