package com.cobbleserverutils.client;

import com.cobbleserverutils.economy.ShopClient67;
import com.cobbleserverutils.quest.QuestClient67;
import java.lang.reflect.Method;

public final class ResponsiveUi66 {
   public static ResponsiveUi66.Viewport fit(int var0, int var1, int var2, int var3) {
      double var4 = Math.min(1.0, Math.min((double)Math.max(1, var0) / var2, (double)Math.max(1, var1) / var3));
      return new ResponsiveUi66.Viewport(var4, (int)Math.floor(var0 / var4 + 1.0E-7), (int)Math.floor(var1 / var4 + 1.0E-7));
   }

   public static ResponsiveUi66.Viewport editor(int var0, int var1) {
      try {
         if (QuestClient67.editorModalOpen()) {
            return fit(var0, var1, 960, 660);
         } else {
            boolean var2 = (Boolean)invoke(Class.forName("com.cobbleserverutils.banner.PokemonSettingsUi375"), "isOpen");
            // The banner builder needs a 920px panel: its two columns cannot
            // shrink independently. Share this viewport for drawing, hover and
            // input so Edit, rarity and delete remain separate at every GUI scale.
            return var2 ? fit(var0, var1, 1280, 720) : fit(var0, var1, 960, 576);
         }
      } catch (ReflectiveOperationException var3) {
         throw new IllegalStateException("Cannot resolve wish editor layout", var3);
      }
   }

   public static float mainScale(int var0, int var1) {
      return (float)Math.min(2.0, Math.min(Math.max(1.0, var0 * 0.9 - 16.0) / 524.0, Math.max(1.0, var1 * 0.88 - 16.0) / 394.0));
   }

   public static void background(Object var0, int var1, int var2, int var3, int var4, int var5, int var6) {
      float var7 = mainScale(var3, var4);
      int var8 = (int)Math.floor(var3 / 2.0 - var3 / (2.0 * var7));
      int var9 = (int)Math.floor(var4 / 2.0 - var4 / (2.0 * var7));

      try {
         invokeAny(var0, new String[]{"fillGradient", "method_25296"}, var8, var9, var3 - var8, var4 - var9, var5, var6);
      } catch (ReflectiveOperationException var11) {
         throw new IllegalStateException(var11);
      }
   }

   public static void renderEditor(Object var0, int var1, int var2) {
      ResponsiveUi66.Viewport var3 = editor(var1, var2);
      Object var4 = null;
      boolean var5 = false;

      try {
         var4 = invokeAny(var0, new String[]{"getMatrices", "pose", "method_51448"});
         invokeAny(var0, new String[]{"draw", "flush", "method_51452"});
         invokeAny(var4, new String[]{"push", "pushPose", "method_22903"});
         var5 = true;
         invokeAny(var4, new String[]{"scale", "method_22905"}, (float)var3.scale, (float)var3.scale, 1.0F);
         if (!QuestClient67.renderExclusiveEditor(var0, var3.width, var3.height)) {
            invoke(Class.forName("com.cobbleserverutils.banner.BannerEditorHooks"), "render", var0, var3.width, var3.height);
            ShopClient67.editorButton(var0, var3.width);
            QuestClient67.editorButton(var0, var3.width, var3.height);
            return;
         }
      } catch (ReflectiveOperationException var44) {
         throw new IllegalStateException("Cannot render responsive wish editor", var44);
      } finally {
         if (var5) {
            try {
               try {
                  invokeAny(var0, new String[]{"draw", "flush", "method_51452"});
               } finally {
                  invokeAny(var4, new String[]{"pop", "popPose", "method_22909"});
               }
            } catch (ReflectiveOperationException var43) {
               throw new IllegalStateException(var43);
            }
         }
      }
   }

   /** Routes a click to the banner, quest and shop editors, which find their own buttons, and gives it its sound. */
   public static boolean clickEditor(double x, double y, int button, int width, int height) {
      boolean used = routeEditor(x, y, button, width, height);
      if (used && button == 0) NeonSkin.clicked();
      return used;
   }

   private static boolean routeEditor(double var0, double var2, int var4, int var5, int var6) {
      ResponsiveUi66.Viewport var7 = editor(var5, var6);
      if (QuestClient67.editorModalOpen()) {
         return QuestClient67.editorClick(var7.mouse(var0), var7.mouse(var2), var4, var7.width, var7.height);
      } else if (ShopClient67.editorClick(var7.mouse(var0), var7.mouse(var2), var4, var7.width)) {
         return true;
      } else if (QuestClient67.editorClick(var7.mouse(var0), var7.mouse(var2), var4, var7.width, var7.height)) {
         return true;
      } else {
         try {
            return (Boolean)invoke(
               Class.forName("com.cobbleserverutils.banner.BannerEditorHooks"),
               "handleGlobalClick",
               var7.mouse(var0),
               var7.mouse(var2),
               var4,
               var7.width,
               var7.height
            );
         } catch (ReflectiveOperationException var9) {
            throw new IllegalStateException("Cannot route responsive wish editor input", var9);
         }
      }
   }

   private static Object invoke(Object var0, String var1, Object... var2) throws ReflectiveOperationException {
      return invokeAny(var0, new String[]{var1}, var2);
   }

   private static Object invokeAny(Object var0, String[] var1, Object... var2) throws ReflectiveOperationException {
      Class var3 = var0 instanceof Class var4 ? var4 : var0.getClass();

      for (String var7 : var1) {
         for (Method var11 : var3.getMethods()) {
            if (var11.getName().equals(var7) && var11.getParameterCount() == var2.length) {
               try {
                  return var11.invoke(var0 instanceof Class ? null : var0, var2);
               } catch (IllegalArgumentException var13) {
               }
            }
         }
      }

      throw new NoSuchMethodException(var3.getName() + "." + String.join("/", var1));
   }

   public record Viewport(double scale, int width, int height) {
      public double mouse(double var1) {
         return var1 / this.scale;
      }
   }
}
