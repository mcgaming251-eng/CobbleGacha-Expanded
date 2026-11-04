package com.cobbleserverutils.client;

import java.lang.reflect.Constructor;
import java.lang.reflect.Method;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public final class AstralSprites65 {
   private static Method color;
   private static Method blit;
   private static Method blend;
   private static Method normal;
   private static Method disable;
   private static Method flush;
   private static Method push;
   private static Method pop;
   private static Method translate;
   private static Method scale;
   private static Method rotate;
   private static Method rotateZ;
   private static Constructor<?> quaternion;
   private static final Map<String, Object> ids = new HashMap<>();

   private static Method method(Class<?> var0, String[] var1, Class<?>... var2) throws Exception {
      for (String var6 : var1) {
         try {
            return var0.getMethod(var6, var2);
         } catch (NoSuchMethodException var8) {
         }
      }

      throw new NoSuchMethodException(var0 + Arrays.toString((Object[])var1));
   }

   private static Class<?> type(String... var0) throws Exception {
      for (String var4 : var0) {
         try {
            return Class.forName(var4);
         } catch (ClassNotFoundException var6) {
         }
      }

      throw new ClassNotFoundException();
   }

   private static void init(Object var0, Object var1) throws Exception {
      if (blit == null) {
         Class var2 = type("net.minecraft.resources.ResourceLocation", "net.minecraft.resources.ResourceLocation");
         Method var3 = method(var2, new String[]{"fromNamespaceAndPath", "of", "fromNamespaceAndPath"}, String.class, String.class);

         for (String var5 : List.of(
            "glow",
            "ring",
            "line",
            "disc",
            "capture_ball",
            "sparkle",
            "beam",
            "burst",
            "sigil",
            "shard",
            "galaxy",
            "nebula",
            "spiral",
            "flare",
            "dust",
            "comet_tail",
            "comet_tail_core",
            "impact_lines",
            "impact_core"
         )) {
            ids.put(var5, var3.invoke(null, "cobbleserverutils", "textures/gui/astral/" + var5 + ".png"));
         }

         color = method(var0.getClass(), new String[]{"setColor", "setShaderColor", "setColor"}, float.class, float.class, float.class, float.class);
         Class var6 = Class.forName("com.mojang.blaze3d.systems.RenderSystem");
         blend = var6.getMethod("enableBlend");
         normal = var6.getMethod("defaultBlendFunc");
         disable = var6.getMethod("disableBlend");
         flush = method(var0.getClass(), new String[]{"flush", "draw", "flush"});
         push = method(var1.getClass(), new String[]{"pushPose", "push", "pushPose"});
         pop = method(var1.getClass(), new String[]{"popPose", "pop", "popPose"});
         translate = method(var1.getClass(), new String[]{"translate", "translate"}, double.class, double.class, double.class);
         scale = method(var1.getClass(), new String[]{"scale", "scale"}, float.class, float.class, float.class);
         Class var7 = Class.forName("org.joml.Quaternionf");
         quaternion = var7.getConstructor();
         rotateZ = var7.getMethod("rotateZ", float.class);
         rotate = method(var1.getClass(), new String[]{"mulPose", "multiply", "mulPose"}, var7);
         blit = method(
            var0.getClass(),
            new String[]{"blit", "drawTexture", "blit"},
            var2,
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
      }
   }

   public static void draw(Object var0, String var1, double var2, double var4, double var6, double var8, double var10, int var12) throws Exception {
      if (var12 >>> 24 != 0 && !(var6 <= 0.0) && !(var8 <= 0.0)) {
         Object var13 = CardUnboxing63.call(var0, new String[]{"pose", "getMatrices", "pose"});
         init(var0, var13);
         flush.invoke(var0);
         push.invoke(var13);

         try {
            translate.invoke(var13, var2, var4, 0.0);
            if (var10 != 0.0) {
               rotate.invoke(var13, rotateZ.invoke(quaternion.newInstance(), (float)var10));
            }

            scale.invoke(var13, (float)(var6 / 512.0), (float)(var8 / 512.0), 1.0F);
            blend.invoke(null);
            normal.invoke(null);
            color.invoke(var0, (var12 >> 16 & 0xFF) / 255.0F, (var12 >> 8 & 0xFF) / 255.0F, (var12 & 0xFF) / 255.0F, (var12 >>> 24) / 255.0F);
            blit.invoke(var0, ids.get(var1), -256, -256, 512, 512, 0.0F, 0.0F, 512, 512, 512, 512);
            flush.invoke(var0);
         } finally {
            color.invoke(var0, 1.0F, 1.0F, 1.0F, 1.0F);
            disable.invoke(null);
            pop.invoke(var13);
         }
      }
   }
}
