package com.cobbleserverutils.animation;

import com.cobbleserverutils.client.RewardItems48;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.text.Normalizer;
import java.text.Normalizer.Form;
import java.util.ArrayList;
import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public final class PokemonCardSupport {
   private static final Pattern LV = Pattern.compile("(?i)\\s*\\(\\s*lv\\.?\\s*\\d+\\s*\\)");
   private static final Pattern IVS = Pattern.compile("(?i)\\|?\\s*IVs?\\s*:\\s*([0-9]{1,2})/([0-9]{1,2})/([0-9]{1,2})/([0-9]{1,2})/([0-9]{1,2})/([0-9]{1,2})");
   private static final Pattern ITEM_COUNT = Pattern.compile("(?i)^\\s*(\\d+)x\\s+(.+?)\\s*$");
   private static Method bannerDrawItem;
   private static Method previewCreate;
   private static Method resolveItemStack;
   private static boolean reflectionResolved;
   private static boolean loggedDirectRenderer;
   private static boolean loggedDirectRendererFailure;

   private PokemonCardSupport() {
   }

   public static PokemonCardSupport.Parsed parse(String var0) {
      String var1 = var0 == null ? "" : var0.trim();
      int[] var2 = null;
      Matcher var3 = IVS.matcher(var1);
      if (var3.find()) {
         var2 = new int[6];

         for (int var4 = 0; var4 < 6; var4++) {
            var2[var4] = safeInt(var3.group(var4 + 1), -1);
         }

         var1 = var1.substring(0, var3.start()).trim();
      }

      String var11 = var1;
      if (var1.toLowerCase(Locale.ROOT).startsWith("you got ")) {
         var11 = var1.substring(8).trim();
      }

      Matcher var5 = ITEM_COUNT.matcher(var11);
      if (var5.matches()) {
         int var12 = Math.max(1, safeInt(var5.group(1), 1));
         String var13 = var5.group(2).trim();
         Object var14 = resolveItem(var13);
         return new PokemonCardSupport.Parsed(var11, var13, var2, false, null, var14, var12);
      } else {
         String var6 = var11.replace(" SHINY", "").replace(" shiny", "").trim();
         String var7 = LV.matcher(var6).replaceAll("").trim();
         Object var8 = createPokemonStack(var7);
         boolean var9 = var8 != null;
         if (!var9) {
            String var10 = normalizeSpeciesId(var7);
            var8 = createPokemonStack(var10);
            var9 = var8 != null;
         }

         if (var9) {
            return new PokemonCardSupport.Parsed(var11, var7, var2, true, var8, null, 1);
         } else {
            Object var15 = resolveItem(var11);
            return new PokemonCardSupport.Parsed(var11, var11, var2, false, null, var15, 1);
         }
      }
   }

   public static boolean drawPokemonModelOrPreview(Object var0, PokemonCardSupport.Parsed var1, int var2, int var3, int var4, long var5, int var7) {
      if (var1 != null && var1.pokemon() && var1.stack() != null) {
         int var8 = Math.max(2, Math.min(4, var4 / 16));
         return drawPokemonPreview(var0, var1.stack(), var2, var3, var8, var5, var7);
      } else {
         return false;
      }
   }

   private static boolean drawPokemonHeadModel(Object var0, Object var1, int var2, int var3, int var4, long var5, int var7) {
      if (var0 != null && var1 != null) {
         Object var8 = null;
         boolean var9 = false;

         boolean var21;
         try {
            var8 = firstNoArg(var0, "pose", "pose");
            if (var8 == null) {
               return false;
            }

            invoke0(var8, "pushPose", "push", "pushPose");
            var9 = true;
            invokeNumeric3(var8, new String[]{"translate", "translate"}, var2, var3 + var4 * 0.08, 260.0);
            double var10 = Math.max(18.0, var4 * 0.72);
            invokeNumeric3(var8, new String[]{"scale", "scale"}, var10, -var10, var10);

            try {
               Class var12 = Class.forName("org.joml.Quaternionf");
               Object var13 = var12.getConstructor().newInstance();
               float var14 = (float)((var5 / 5200.0 + var7 * 0.09) * Math.PI * 2.0);
               float var15 = (float)Math.toRadians(11.0);
               Method var16 = var12.getMethod("rotationXYZ", float.class, float.class, float.class);
               var16.invoke(var13, var15, var14, 0.0F);
               invokeOneCompatible(var8, var13, "mulPose", "multiply", "mulPose");
            } catch (Throwable var38) {
            }

            Class var42 = Class.forName("net.minecraft.client.Minecraft");
            Object var43 = var42.getMethod("getInstance").invoke(null);
            Object var44 = firstNoArg(var43, "getItemRenderer", "getItemRenderer");
            if (var44 == null) {
               return false;
            }

            Object var45 = enumConstant("net.minecraft.world.item.ItemDisplayContext", "HEAD");
            if (var45 == null) {
               var45 = enumConstant("net.minecraft.world.item.ItemDisplayContext", "HEAD");
            }

            if (var45 == null) {
               return false;
            }

            Object var47 = firstNoArg(var43, "renderBuffers", "renderBuffers");
            Object var17 = var47 == null ? null : firstNoArg(var47, "bufferSource", "immediate");
            if (var17 == null) {
               return false;
            }

            Object var18 = readField(var43, "level", "level");
            Method var19 = findRenderStatic(var44.getClass(), var1, var45, var8, var17, var18);
            if (var19 == null) {
               return false;
            }

            Object[] var20 = buildRenderArgs(var19.getParameterTypes(), var1, var45, var8, var17, var18);
            if (var20 != null) {
               var19.setAccessible(true);
               var19.invoke(var44, var20);
               tryInvoke0(var17, "endBatch", "draw", "endBatch");
               return true;
            }

            var21 = false;
         } catch (Throwable var39) {
            return false;
         } finally {
            if (var9 && var8 != null) {
               try {
                  invoke0(var8, "popPose", "pop", "popPose");
               } catch (Throwable var37) {
               }
            }
         }

         return var21;
      } else {
         return false;
      }
   }

   private static Method findRenderStatic(Class<?> var0, Object var1, Object var2, Object var3, Object var4, Object var5) {
      for (Method var9 : var0.getMethods()) {
         String var10 = var9.getName();
         if (var10.equals("renderStatic") || var10.equals("renderStatic") || var10.equals("render")) {
            int var11 = var9.getParameterCount();
            if (var11 >= 7 && var11 <= 10) {
               Class[] var12 = var9.getParameterTypes();
               boolean var13 = false;
               boolean var14 = false;
               boolean var15 = false;
               boolean var16 = false;

               for (Class var20 : var12) {
                  if (var20.isInstance(var1)) {
                     var13 = true;
                  }

                  if (var20.isInstance(var2)) {
                     var14 = true;
                  }

                  if (var20.isInstance(var3)) {
                     var15 = true;
                  }

                  if (var20.isInstance(var4)) {
                     var16 = true;
                  }
               }

               if (var13 && var14 && var15 && var16) {
                  return var9;
               }
            }
         }
      }

      return null;
   }

   private static Object[] buildRenderArgs(Class<?>[] var0, Object var1, Object var2, Object var3, Object var4, Object var5) {
      Object[] var6 = new Object[var0.length];
      int var7 = 0;

      for (int var8 = 0; var8 < var0.length; var8++) {
         Class var9 = var0[var8];
         if (var9.isInstance(var1)) {
            var6[var8] = var1;
         } else if (var9.isInstance(var2)) {
            var6[var8] = var2;
         } else if (var9.isInstance(var3)) {
            var6[var8] = var3;
         } else if (var9.isInstance(var4)) {
            var6[var8] = var4;
         } else if (var5 != null && var9.isInstance(var5)) {
            var6[var8] = var5;
         } else if (var9 == int.class || var9 == Integer.class) {
            var6[var8] = var7++ == 0 ? 15728880 : (var7 == 2 ? 655360 : 0);
         } else if (var9 != boolean.class && var9 != Boolean.class) {
            if (var9.isPrimitive()) {
               return null;
            }

            var6[var8] = null;
         } else {
            var6[var8] = Boolean.FALSE;
         }
      }

      return var6;
   }

   public static boolean drawPokemonPreview(Object var0, Object var1, int var2, int var3, int var4, long var5, int var7) {
      if (var0 != null && var1 != null) {
         resolveReflection();
         if (bannerDrawItem == null) {
            return false;
         } else {
            Object var8 = null;
            boolean var9 = false;

            boolean var10;
            try {
               var8 = firstNoArg(var0, "pose", "pose");
               if (var8 != null) {
                  invoke0(var8, "pushPose", "push", "pushPose");
                  var9 = true;
                  invokeNumeric3(var8, new String[]{"translate", "translate"}, var2, var3, 0.0);
                  invokeNumeric3(var8, new String[]{"scale", "scale"}, var4, var4, 1.0);
                  bannerDrawItem.setAccessible(true);
                  bannerDrawItem.invoke(null, var0, var1, -8, -8);
                  if (!loggedDirectRenderer) {
                     loggedDirectRenderer = true;
                     System.out.println("[CobbleGacha] Prize cards using BannerEditor native item/Pokemon renderer.");
                  }

                  return true;
               }

               var10 = false;
            } catch (Throwable var22) {
               if (!loggedDirectRendererFailure) {
                  loggedDirectRendererFailure = true;
                  System.err.println("[CobbleGacha] Prize card native renderer unavailable: " + var22);
               }

               return false;
            } finally {
               if (var9 && var8 != null) {
                  try {
                     invoke0(var8, "popPose", "pop", "popPose");
                  } catch (Throwable var21) {
                  }
               }
            }

            return var10;
         }
      } else {
         return false;
      }
   }

   public static boolean drawItemPreview(Object var0, Object var1, int var2, int var3, int var4) {
      if (var0 != null && var1 != null) {
         resolveReflection();
         if (bannerDrawItem == null) {
            return false;
         } else {
            Object var5 = null;
            boolean var6 = false;

            boolean var7;
            try {
               var5 = firstNoArg(var0, "pose", "pose");
               if (var5 != null) {
                  invoke0(var5, "pushPose", "push", "pushPose");
                  var6 = true;
                  invokeNumeric3(var5, new String[]{"translate", "translate"}, var2, var3, 0.0);
                  invokeNumeric3(var5, new String[]{"scale", "scale"}, var4, var4, 1.0);
                  bannerDrawItem.setAccessible(true);
                  bannerDrawItem.invoke(null, var0, var1, -8, -8);
                  return true;
               }

               var7 = false;
            } catch (Throwable var19) {
               return false;
            } finally {
               if (var6 && var5 != null) {
                  try {
                     invoke0(var5, "popPose", "pop", "popPose");
                  } catch (Throwable var18) {
                  }
               }
            }

            return var7;
         }
      } else {
         return false;
      }
   }

   public static String appendActualIvs(String var0, Object var1) {
      if (var0 != null && var1 != null && !var0.contains("| IVs:")) {
         try {
            Method var2 = findPublicMethod(var1.getClass(), "getIvs", 0);
            if (var2 == null) {
               return var0;
            } else {
               Object var3 = var2.invoke(var1);
               if (var3 == null) {
                  return var0;
               } else {
                  int[] var4 = readSixIvs(var3);
                  return var4 == null ? var0 : var0 + " | IVs: " + var4[0] + "/" + var4[1] + "/" + var4[2] + "/" + var4[3] + "/" + var4[4] + "/" + var4[5];
               }
            }
         } catch (Throwable var5) {
            return var0;
         }
      } else {
         return var0;
      }
   }

   private static int[] readSixIvs(Object var0) throws Exception {
      Class var1 = Class.forName("com.cobblemon.mod.common.api.pokemon.stats.Stats");
      String[] var2 = new String[]{"HP", "ATTACK", "DEFENCE", "SPECIAL_ATTACK", "SPECIAL_DEFENCE", "SPEED"};
      Object[] var3 = new Object[6];

      for (int var4 = 0; var4 < var2.length; var4++) {
         try {
            Field var5 = var1.getField(var2[var4]);
            var3[var4] = var5.get(null);
         } catch (Throwable var9) {
            Field var6 = var1.getField("INSTANCE");
            Object var7 = var6.get(null);
            Method var8 = findPublicMethod(var1, "get" + camel(var2[var4]), 0);
            if (var8 == null) {
               return null;
            }

            var3[var4] = var8.invoke(var7);
         }
      }

      Method var10 = null;

      for (Method var17 : var0.getClass().getMethods()) {
         if ((var17.getName().equals("get") || var17.getName().equals("getValue") || var17.getName().equals("getStat"))
            && var17.getParameterCount() == 1
            && (var17.getParameterTypes()[0].isAssignableFrom(var3[0].getClass()) || var17.getParameterTypes()[0].isInstance(var3[0]))) {
            var10 = var17;
            break;
         }
      }

      if (var10 == null) {
         return null;
      } else {
         int[] var12 = new int[6];

         for (int var14 = 0; var14 < 6; var14++) {
            Object var16 = var10.invoke(var0, var3[var14]);
            if (!(var16 instanceof Number)) {
               return null;
            }

            var12[var14] = ((Number)var16).intValue();
         }

         return var12;
      }
   }

   private static String camel(String var0) {
      StringBuilder var1 = new StringBuilder();
      boolean var2 = true;

      for (char var6 : var0.toCharArray()) {
         if (var6 == '_') {
            var2 = true;
         } else {
            var1.append(var2 ? Character.toUpperCase(var6) : Character.toLowerCase(var6));
            var2 = false;
         }
      }

      return var1.toString();
   }

   private static Object createPokemonStack(String var0) {
      if (var0 != null && !var0.isBlank()) {
         resolveReflection();
         if (previewCreate == null) {
            return null;
         } else {
            ArrayList var1 = new ArrayList();
            var1.add(var0.trim());
            String var2 = normalizeSpeciesId(var0);
            if (!var2.equals(var0)) {
               var1.add(var2);
            }

            if (var2.contains("_")) {
               var1.add(var2.replace('_', ' '));
            }

            for (String var4 : (Iterable<String>)(Iterable<?>)(Iterable<String>)(Iterable<?>)(Iterable<String>)(Iterable<?>)(var1)) {
               try {
                  Object var5 = previewCreate.invoke(null, var4);
                  if (var5 != null) {
                     return var5;
                  }
               } catch (Throwable var6) {
               }
            }

            return null;
         }
      } else {
         return null;
      }
   }

   private static Object resolveItem(String var0) {
      if (var0 != null && !var0.isBlank()) {
         resolveReflection();
         if (resolveItemStack == null) {
            return RewardItems48.fallback(null, var0);
         } else {
            String var1 = normalizeItemId(var0);
            ArrayList var2 = new ArrayList();
            String var3 = itemAlias(var1);
            if (var3 != null) {
               var2.add(var3);
            }

            var2.add(var0.trim());
            var2.add(var1);
            var2.add("minecraft:" + var1);
            var2.add("cobblemon:" + var1);
            var2.add("obc:" + var1);
            var2.add("cobbleserverutils:" + var1);

            for (String var5 : (Iterable<String>)(Iterable<?>)(Iterable<String>)(Iterable<?>)var2) {
               Object var10000;
               try {
                  Object var6 = resolveItemStack.invoke(null, var5);
                  if (var6 == null || isEmptyStack(var6)) {
                     continue;
                  }

                  var10000 = var6;
               } catch (Throwable var7) {
                  continue;
               }

               return RewardItems48.fallback(var10000, var0);
            }

            return RewardItems48.fallback(null, var0);
         }
      } else {
         return RewardItems48.fallback(null, var0);
      }
   }

   private static String itemAlias(String var0) {
      if (var0 == null) {
         return null;
      } else {
         return switch (var0) {
            case "redstone_dust" -> "minecraft:redstone";
            case "nether_quartz" -> "minecraft:quartz";
            case "bottle_o_enchanting", "bottle_of_enchanting", "experience_bottle" -> "minecraft:experience_bottle";
            case "arceus_wish", "arceuss_wish", "wish_of_arceus" -> "cobbleserverutils:desejo_de_arceus";
            case "bottle_cap" -> "obc:bottle_cap";
            default -> null;
         };
      }
   }

   private static boolean isEmptyStack(Object var0) {
      if (var0 == null) {
         return true;
      } else {
         try {
            Method var1 = findPublicMethod(var0.getClass(), "isEmpty", 0);
            if (var1 == null) {
               var1 = findPublicMethod(var0.getClass(), "isEmpty", 0);
            }

            if (var1 != null) {
               Object var2 = var1.invoke(var0);
               if (var2 instanceof Boolean) {
                  return (Boolean)var2;
               }
            }
         } catch (Throwable var3) {
         }

         return false;
      }
   }

   private static void resolveReflection() {
      if (!reflectionResolved) {
         reflectionResolved = true;

         try {
            Class var0 = Class.forName("com.cobbleserverutils.banner.PreviewCompatHooks");
            previewCreate = var0.getMethod("createPokemonStackFromId", String.class);
            previewCreate.setAccessible(true);
         } catch (Throwable var5) {
         }

         try {
            Class var7 = Class.forName("com.cobbleserverutils.banner.BannerDirectHooks");

            for (Method var4 : var7.getDeclaredMethods()) {
               if (var4.getName().equals("drawItem") && var4.getParameterCount() == 4) {
                  var4.setAccessible(true);
                  bannerDrawItem = var4;
               } else if (var4.getName().equals("resolveItemStack") && var4.getParameterCount() == 1) {
                  var4.setAccessible(true);
                  resolveItemStack = var4;
               } else if (previewCreate == null && var4.getName().equals("createPokemonStackFromId") && var4.getParameterCount() == 1) {
                  var4.setAccessible(true);
                  previewCreate = var4;
               }
            }
         } catch (Throwable var6) {
         }
      }
   }

   private static String normalizeSpeciesId(String var0) {
      String var1 = Normalizer.normalize(var0 == null ? "" : var0, Form.NFD).replaceAll("\\p{M}+", "");
      var1 = var1.toLowerCase(Locale.ROOT).replace("♀", "_f").replace("♂", "_m");
      var1 = var1.replace("'", "").replace(".", "");
      return var1.replaceAll("[^a-z0-9]+", "_").replaceAll("^_+|_+$", "");
   }

   private static String normalizeItemId(String var0) {
      String var1 = Normalizer.normalize(var0 == null ? "" : var0, Form.NFD).replaceAll("\\p{M}+", "");
      var1 = var1.toLowerCase(Locale.ROOT).replace("'", "").replace(".", "");
      return var1.replaceAll("[^a-z0-9]+", "_").replaceAll("^_+|_+$", "");
   }

   private static Method findPublicMethod(Class<?> var0, String var1, int var2) {
      try {
         for (Method var6 : var0.getMethods()) {
            if (var6.getName().equals(var1) && var6.getParameterCount() == var2) {
               return var6;
            }
         }
      } catch (Throwable var7) {
      }

      return null;
   }

   private static Object firstNoArg(Object var0, String... var1) {
      if (var0 == null) {
         return null;
      } else {
         for (String var5 : var1) {
            try {
               Method var6 = var0.getClass().getMethod(var5);
               var6.setAccessible(true);
               return var6.invoke(var0);
            } catch (Throwable var7) {
            }
         }

         return null;
      }
   }

   private static void invoke0(Object var0, String... var1) throws Exception {
      for (String var5 : var1) {
         try {
            Method var6 = var0.getClass().getMethod(var5);
            var6.setAccessible(true);
            var6.invoke(var0);
            return;
         } catch (NoSuchMethodException var7) {
         }
      }

      throw new NoSuchMethodException();
   }

   private static void tryInvoke0(Object var0, String... var1) {
      try {
         invoke0(var0, var1);
      } catch (Throwable var3) {
      }
   }

   private static void invokeNumeric3(Object var0, String[] var1, double var2, double var4, double var6) throws Exception {
      for (String var11 : var1) {
         for (Method var15 : var0.getClass().getMethods()) {
            if (var15.getName().equals(var11) && var15.getParameterCount() == 3) {
               Class[] var16 = var15.getParameterTypes();
               if (isNumeric(var16[0]) && isNumeric(var16[1]) && isNumeric(var16[2])) {
                  var15.setAccessible(true);
                  var15.invoke(var0, number(var2, var16[0]), number(var4, var16[1]), number(var6, var16[2]));
                  return;
               }
            }
         }
      }

      throw new NoSuchMethodException();
   }

   private static void invokeOneCompatible(Object var0, Object var1, String... var2) throws Exception {
      for (String var6 : var2) {
         for (Method var10 : var0.getClass().getMethods()) {
            if (var10.getName().equals(var6)
               && var10.getParameterCount() == 1
               && (var1 == null || var10.getParameterTypes()[0].isInstance(var1) || var10.getParameterTypes()[0].isAssignableFrom(var1.getClass()))) {
               var10.setAccessible(true);
               var10.invoke(var0, var1);
               return;
            }
         }
      }

      throw new NoSuchMethodException();
   }

   private static boolean isNumeric(Class<?> var0) {
      return var0 == double.class || var0 == float.class || var0 == int.class || var0 == long.class || Number.class.isAssignableFrom(var0);
   }

   private static Object number(double var0, Class<?> var2) {
      if (var2 == double.class || var2 == Double.class) {
         return var0;
      } else if (var2 == float.class || var2 == Float.class) {
         return (float)var0;
      } else if (var2 == int.class || var2 == Integer.class) {
         return (int)Math.round(var0);
      } else {
         return var2 != long.class && var2 != Long.class ? var0 : Math.round(var0);
      }
   }

   private static Object enumConstant(String var0, String var1) {
      try {
         Class var2 = Class.forName(var0);
         if (!var2.isEnum()) {
            return null;
         }

         for (Object var6 : var2.getEnumConstants()) {
            if (((Enum)var6).name().equals(var1)) {
               return var6;
            }
         }
      } catch (Throwable var7) {
      }

      return null;
   }

   private static Object readField(Object var0, String... var1) {
      if (var0 == null) {
         return null;
      } else {
         for (String var5 : var1) {
            for (Class var6 = var0.getClass(); var6 != null; var6 = var6.getSuperclass()) {
               try {
                  Field var7 = var6.getDeclaredField(var5);
                  var7.setAccessible(true);
                  return var7.get(var0);
               } catch (Throwable var8) {
               }
            }
         }

         return null;
      }
   }

   private static int safeInt(String var0, int var1) {
      try {
         return Integer.parseInt(var0);
      } catch (Throwable var3) {
         return var1;
      }
   }

   public record Parsed(String displayName, String speciesName, int[] ivs, boolean pokemon, Object stack, Object itemStack, int itemCount) {
   }
}
