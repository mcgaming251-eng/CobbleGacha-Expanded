package com.cobbleserverutils.client;

import java.lang.reflect.Method;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;
import java.util.WeakHashMap;

public final class PokemonCardArt {
   public static final String[] TYPES = new String[]{
      "normal",
      "fire",
      "water",
      "electric",
      "grass",
      "ice",
      "fighting",
      "poison",
      "ground",
      "flying",
      "psychic",
      "bug",
      "rock",
      "ghost",
      "dragon",
      "dark",
      "steel",
      "fairy"
   };
   private static final int[] COLORS = new int[]{
      12168599,
      16734510,
      2526458,
      16766525,
      4834411,
      9102836,
      14180924,
      11623914,
      13476707,
      9550586,
      16145065,
      11062584,
      11182970,
      8676313,
      6777850,
      5724536,
      11193297,
      16032212
   };
   private static final Map<Object, int[]> typeCache = Collections.synchronizedMap(new WeakHashMap<>());
   private static final Map<Class<?>, PokemonCardArt.Api> APIS = new HashMap<>();
   private static boolean logged;

   public static int rarity(String var0) {
      String var1 = var0.toUpperCase(Locale.ROOT);
      return !var1.contains("LEG") && !var1.contains("ULTRA") ? (var1.contains("EPIC") ? 1 : 0) : 2;
   }

   public static int[] types(Object var0) throws Exception {
      Object var1 = call(var0, "stack");
      if (var1 == null) {
         return new int[]{0, 0};
      } else {
         int[] var2 = typeCache.get(var1);
         if (var2 != null) {
            return var2;
         } else {
            Object var3 = callAny(var1, new String[]{"getItem", "getItem"});
            Object var4 = call(var3, "getSpeciesAndAspects", var1);
            Object var5 = call(var4, "getFirst");
            Object var6 = call(var4, "getSecond");
            Object var7 = call(var5, "getForm", var6);
            Object var8 = call(var7, "getPrimaryType");
            Object var9 = call(var7, "getSecondaryType");
            int var10 = index(String.valueOf(call(var8, "getName")));
            int var11 = var9 == null ? var10 : index(String.valueOf(call(var9, "getName")));
            int[] var12 = new int[]{Math.min(var10, var11), Math.max(var10, var11)};
            typeCache.put(var1, var12);
            return var12;
         }
      }
   }

   private static int index(String var0) {
      for (int var1 = 0; var1 < TYPES.length; var1++) {
         if (TYPES[var1].equalsIgnoreCase(var0)) {
            return var1;
         }
      }

      return 0;
   }

   private static boolean pokemon(Object var0) {
      try {
         return var0 != null && Boolean.TRUE.equals(call(var0, "pokemon"));
      } catch (Exception var2) {
         return false;
      }
   }

   public static void backdrop(Object var0, Object var1, String var2, int var3, int var4, int var5, int var6, float var7, long var8) {
      if (pokemon(var1)) {
         try {
            int[] var10 = types(var1);
            paint(var0, var10[0], var10[1], rarity(var2), var3, var4, var5, var6, var7, var8);
         } catch (Throwable var11) {
            warn(var11);
         }
      }
   }

   public static void paint(Object var0, int var1, int var2, int var3, int var4, int var5, int var6, int var7, float var8, long var9) throws Exception {
      PokemonCardArt.Api var11 = api(var0);
      var8 = Math.max(0.0F, Math.min(1.0F, var8));
      if (var8 != 0.0F) {
         int var12 = COLORS[var1];
         int var13 = COLORS[var2];
         var11.fill(var0, var4, var5, var4 + var6, var5 + var7, rgba(725024, var8));

         try {
            var11.color.invoke(var0, 1.0F, 1.0F, 1.0F, var8);
            var11.enableBlend.invoke(null);
            var11.defaultBlend.invoke(null);
            int var14 = var3 * var11.textureWidth / 3;
            int var15 = (var3 + 1) * var11.textureWidth / 3;
            var11.blit
               .invoke(
                  var0,
                  var11.texture,
                  var4,
                  var5,
                  var6,
                  var7,
                  (float)(var14 + 2),
                  2.0F,
                  var15 - var14 - 4,
                  var11.textureHeight - 4,
                  var11.textureWidth,
                  var11.textureHeight
               );
         } finally {
            var11.color.invoke(var0, 1.0F, 1.0F, 1.0F, 1.0F);
            var11.disableBlend.invoke(null);
         }

         for (int var26 = 0; var26 < 16; var26++) {
            double var28 = var26 / 15.0;
            var28 = var28 * var28 * (3.0 - 2.0 * var28);
            int var17 = mix(var12, var13, var28);
            var11.fill(var0, var4 + var26 * var6 / 16, var5, var4 + (var26 + 1) * var6 / 16, var5 + var7, rgba(var17, var8 * 0.36F));
         }

         int var27 = var5 + (var6 > 200 ? 126 : (var7 >= 170 ? 112 : 88));
         var11.gradient(var0, var4 + 3, var27 - 8, var4 + var6 - 3, var5 + var7 - 3, rgba(528416, var8 * 0.12F), rgba(528416, var8 * 0.88F));
         var11.gradient(var0, var4 + 3, var5 + 3, var4 + var6 - 3, var5 + (var6 > 200 ? 26 : 22), rgba(528416, var8 * 0.74F), rgba(528416, var8 * 0.22F));
         int var30 = var3 == 2 ? 16768922 : (var3 == 1 ? mix(mix(var12, var13, 0.5), 16182271, 0.6) : mix(mix(var12, var13, 0.5), 14872310, 0.64));
         var11.border(var0, var4, var5, var4 + var6, var5 + var7, 2, rgba(var30, var8));
         var11.border(var0, var4 + 3, var5 + 3, var4 + var6 - 3, var5 + var7 - 3, 1, rgba(mix(var12, var13, 0.5), var8 * 0.85F));
         double var16 = var9 % 6400L / 6400.0 * (var6 + var7 * 0.65 + 28.0) - var7 * 0.65 - 14.0;

         for (byte var18 = 6; var18 < var27 - var5 - 3; var18 += 2) {
            int var19 = (int)(var16 + var18 * 0.65);
            int var20 = Math.max(5, var19);
            int var21 = Math.min(var6 - 5, var19 + 3 + var3);
            if (var21 > var20) {
               var11.fill(var0, var4 + var20, var5 + var18, var4 + var21, var5 + var18 + 1, rgba(14940927, var8 * (0.1F + var3 * 0.04F)));
            }
         }

         for (int var31 = 0; var31 < 4 + var3 * 4; var31++) {
            int var32 = var4 + 7 + Math.floorMod(var31 * 37 + var1 * 11 + var2 * 7, Math.max(1, var6 - 14));
            int var33 = var5 + 25 + Math.floorMod(var31 * 19 + var2 * 13, Math.max(1, var27 - var5 - 34));
            if (!(var32 > var4 + var6 * 0.3) || !(var32 < var4 + var6 * 0.7)) {
               float var34 = (float)(0.18 + 0.3 * Math.pow(0.5 + 0.5 * Math.sin(var9 / 760.0 + var31 * 2.1), 3.0));
               int var22 = rgba(15333631, var8 * var34);
               var11.fill(var0, var32 - 1, var33, var32 + 2, var33 + 1, var22);
               var11.fill(var0, var32, var33 - 1, var32 + 1, var33 + 2, var22);
            }
         }

         var11.fill(var0, var4 + 5, var5 + var7 - 5, var4 + var6 / 2, var5 + var7 - 4, rgba(var12, var8));
         var11.fill(var0, var4 + var6 / 2, var5 + var7 - 5, var4 + var6 - 5, var5 + var7 - 4, rgba(var13, var8));
      }
   }

   public static void previewGradient(Object var0, int var1, int var2, int var3, int var4, int var5, int var6, Object var7) {
      if (!pokemon(var7)) {
         try {
            api(var0).gradient(var0, var1, var2, var3, var4, var5, var6);
         } catch (Exception var9) {
            warn(var9);
         }
      }
   }

   public static void previewBorder(Object var0, int var1, int var2, int var3, int var4, int var5, int var6, Object var7) {
      if (!pokemon(var7)) {
         try {
            api(var0).border(var0, var1, var2, var3, var4, var5, var6);
         } catch (Exception var9) {
            warn(var9);
         }
      }
   }

   private static void diamond(PokemonCardArt.Api var0, Object var1, int var2, int var3, int var4, int var5) throws Exception {
      for (int var6 = -var4; var6 <= var4; var6++) {
         int var7 = var4 - Math.abs(var6);
         var0.fill(var1, var2 - var7, var3 + var6, var2 + var7 + 1, var3 + var6 + 1, var5);
      }
   }

   private static int mix(int var0, int var1, double var2) {
      int var4 = 0;

      for (byte var5 = 0; var5 <= 16; var5 += 8) {
         var4 |= (int)((var0 >> var5 & 0xFF) * (1.0 - var2) + (var1 >> var5 & 0xFF) * var2) << var5;
      }

      return var4;
   }

   private static int rgba(int var0, float var1) {
      return Math.round(var1 * 255.0F) << 24 | var0 & 16777215;
   }

   private static PokemonCardArt.Api api(Object var0) throws Exception {
      PokemonCardArt.Api var1 = APIS.get(var0.getClass());
      if (var1 == null) {
         var1 = new PokemonCardArt.Api(var0.getClass());
         APIS.put(var0.getClass(), var1);
      }

      return var1;
   }

   private static Class<?> type(ClassLoader var0, String... var1) throws Exception {
      for (String var5 : var1) {
         try {
            return Class.forName(var5, false, var0);
         } catch (ClassNotFoundException var7) {
         }
      }

      throw new ClassNotFoundException(Arrays.toString((Object[])var1));
   }

   private static Method method(Class<?> var0, String[] var1, Class<?>... var2) throws Exception {
      for (String var6 : var1) {
         try {
            return var0.getMethod(var6, var2);
         } catch (NoSuchMethodException var8) {
         }
      }

      throw new NoSuchMethodException(var0 + Arrays.toString((Object[])var1));
   }

   private static Object call(Object var0, String var1, Object... var2) throws Exception {
      return callAny(var0, new String[]{var1}, var2);
   }

   private static Object callAny(Object var0, String[] var1, Object... var2) throws Exception {
      for (Method var6 : var0.getClass().getMethods()) {
         if (Arrays.asList(var1).contains(var6.getName()) && var6.getParameterCount() == var2.length) {
            boolean var7 = true;
            Class[] var8 = var6.getParameterTypes();

            for (int var9 = 0; var9 < var8.length; var9++) {
               if (var2[var9] != null && !var8[var9].isInstance(var2[var9])) {
                  var7 = false;
               }
            }

            if (var7) {
               return var6.invoke(var0, var2);
            }
         }
      }

      throw new NoSuchMethodException(var0.getClass() + Arrays.toString((Object[])var1));
   }

   private static void warn(Throwable var0) {
      if (!logged) {
         logged = true;
         System.err.println("[CobbleGacha] Pokemon card artwork failed: " + var0);
         var0.printStackTrace();
      }
   }

   private static final class Api {
      final Method fill;
      final Method gradient;
      final Method color;
      final Method blit;
      final Method enableBlend;
      final Method disableBlend;
      final Method defaultBlend;
      final Object texture;
      final int textureWidth;
      final int textureHeight;

      Api(Class<?> var1) throws Exception {
         ClassLoader var2 = var1.getClassLoader();
         Class var3 = PokemonCardArt.type(var2, "net.minecraft.resources.ResourceLocation", "net.minecraft.resources.ResourceLocation", "net.minecraft.util.Identifier");
         this.texture = PokemonCardArt.method(var3, new String[]{"fromNamespaceAndPath", "of", "fromNamespaceAndPath"}, String.class, String.class)
            .invoke(null, "cobbleserverutils", "textures/gui/cards/holo_foil.png");
         this.fill = PokemonCardArt.method(var1, new String[]{"fill", "fill"}, int.class, int.class, int.class, int.class, int.class);
         this.gradient = PokemonCardArt.method(
            var1, new String[]{"fillGradient", "fillGradient"}, int.class, int.class, int.class, int.class, int.class, int.class
         );
         this.color = PokemonCardArt.method(
            var1, new String[]{"setColor", "setShaderColor", "setColor"}, float.class, float.class, float.class, float.class
         );
         this.blit = PokemonCardArt.method(
            var1,
            new String[]{"blit", "drawTexture", "blit"},
            var3,
            int.class,
            int.class,
            int.class,
            int.class,
            float.class,
            float.class,
            int.class,
            int.class,
            int.class,
            int.class
         );
         Class var4 = Class.forName("com.mojang.blaze3d.systems.RenderSystem", false, var2);
         this.enableBlend = var4.getMethod("enableBlend");
         this.disableBlend = var4.getMethod("disableBlend");
         this.defaultBlend = var4.getMethod("defaultBlendFunc");
         this.textureWidth = 1774;
         this.textureHeight = 887;
      }

      void fill(Object var1, int var2, int var3, int var4, int var5, int var6) throws Exception {
         this.fill.invoke(var1, var2, var3, var4, var5, var6);
      }

      void gradient(Object var1, int var2, int var3, int var4, int var5, int var6, int var7) throws Exception {
         this.gradient.invoke(var1, var2, var3, var4, var5, var6, var7);
      }

      void border(Object var1, int var2, int var3, int var4, int var5, int var6, int var7) throws Exception {
         this.fill(var1, var2, var3, var4, var3 + var6, var7);
         this.fill(var1, var2, var5 - var6, var4, var5, var7);
         this.fill(var1, var2, var3, var2 + var6, var5, var7);
         this.fill(var1, var4 - var6, var3, var4, var5, var7);
      }
   }
}
