package com.cobbleserverutils.client;

import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public final class MenuEffects {
   private static Object screen;
   private static ClassLoader game;
   private static double mouseX;
   private static double mouseY;
   private static double frameTime;
   private static long frame;
   private static int width;
   private static int height;
   private static boolean editor;
   private static boolean soundPlayed;
   private static boolean clickActive;
   private static boolean failed;
   private static String context = "";
   private static MenuEffects.Control clicked;
   private static final LinkedHashMap<String, MenuEffects.Control> controls = new LinkedHashMap<>();
   private static final List<MenuEffects.Control> visible = new ArrayList<>();
   private static final Map<String, Method> methods = new HashMap<>();
   private static final Map<String, Field> fields = new HashMap<>();

   public static int editorMouseX() {
      return (int)mouseX;
   }

   public static int editorMouseY() {
      return (int)mouseY;
   }

   private static double now() {
      return System.nanoTime() * 1.0E-9;
   }

   public static void begin(Object var0, int var1, int var2) {
      try {
         if (screen != var0) {
            screen = var0;
            game = var0.getClass().getClassLoader();
            controls.clear();
            visible.clear();
            methods.clear();
            fields.clear();
         }

         width = ((Number)get(var0, "width", "width")).intValue();
         height = ((Number)get(var0, "height", "height")).intValue();
         editor = (Boolean)callStatic("banner.BannerEditorHooks", "isOpen");
         context = editor
            ? "editor:" + getStatic("banner.BannerEditorHooks", "mode") + ":" + getStatic("banner.PokemonEntrySettingsHooks", "openSpecies")
            : "main:" + get(var0, "tab") + ":" + get(var0, "phase");
         frame++;
         frameTime = now();
         visible.clear();
         double var3 = editor ? 1.0 : ((Number)call(var0, "cobbleGacha$uiScale")).doubleValue();
         mouseX = (var1 - width / 2.0) / var3 + width / 2.0;
         mouseY = (var2 - height / 2.0) / var3 + height / 2.0;
         if (editor) {
            ResponsiveUi66.Viewport var5 = ResponsiveUi66.editor(width, height);
            mouseX = var5.mouse(var1);
            mouseY = var5.mouse(var2);
            width = var5.width();
            height = var5.height();
         }

         if (frame % 120L == 0L) {
            controls.values().removeIf(var0x -> frame - var0x.seen > 120L);
         }
      } catch (Throwable var6) {
         error(var6);
      }
   }

   public static void beginClick(Object var0, double var1, double var3, int var5) {
      clicked = null;
      soundPlayed = false;
      clickActive = var5 == 0;
      if (clickActive && var0 == screen) {
         try {
            if (editor) {
               int var6 = ((Number)get(var0, "width", "width")).intValue();
               int var7 = ((Number)get(var0, "height", "height")).intValue();
               ResponsiveUi66.Viewport var8 = ResponsiveUi66.editor(var6, var7);
               var1 = var8.mouse(var1);
               var3 = var8.mouse(var3);
            } else {
               double var12 = ((Number)call(var0, "cobbleGacha$uiScale")).doubleValue();
               var1 = (var1 - width / 2.0) / var12 + width / 2.0;
               var3 = (var3 - height / 2.0) / var12 + height / 2.0;
            }

            if (now() - frameTime > 0.5) {
               return;
            }

            for (int var13 = visible.size() - 1; var13 >= 0; var13--) {
               MenuEffects.Control var14 = visible.get(var13);
               if (var14.enabled && var14.contains(var1, var3)) {
                  clicked = var14;
                  var14.pressed = now();
                  break;
               }
            }
         } catch (Throwable var9) {
            error(var9);
         }
      }
   }

   public static void soundHandled() {
      if (clickActive) {
         soundPlayed = true;
      }
   }

   public static void finishClick(boolean var0) {
      try {
         if (clickActive && var0 && clicked != null && !soundPlayed) {
            call(screen, "click");
         }
      } catch (Throwable var5) {
         error(var5);
      } finally {
         clickActive = false;
         clicked = null;
      }
   }

   public static void mainBox(Object var0, Object var1, Object var2, boolean var3, boolean var4, boolean var5) {
      try {
         int var6 = ((Number)call(var2, "getX")).intValue();
         int var7 = ((Number)call(var2, "getY")).intValue();
         int var8 = ((Number)call(var2, "getW")).intValue();
         int var9 = ((Number)call(var2, "getH")).intValue();
         box(var1, var6, var7, var8, var9, var5 ? (var3 ? -12300178 : -13420213) : -14277066, var5 ? -2049198 : -12234662, var5, true);
      } catch (Throwable var10) {
         error(var10);
      }
   }

   public static void editorButton(Object var0, int var1, int var2, int var3, int var4, String var5, int var6, int var7) {
      try {
         if (var5.equals("CLOSE") && var2 == 12 && var3 == 72 && var4 == 22) {
            var2 = 10;
         }

         if (editor && var2 == height - 76 && var4 == 20) {
            int var8 = List.of("EDIT", "START", "SCHEDULE", "DUPLICATE", "STOP", "PREVIEW", "DELETE").indexOf(var5);
            if (var8 >= 0) {
               int var9 = 28 + Math.min(220, Math.max(180, width / 4));
               var3 = Math.max(24, (width - var9 - 16 - 24 - 30) / 7);
               var1 = var9 + 12 + var8 * (var3 + 5);
            }
         }

         MenuEffects.Control var11 = box(var0, var1, var2, var3, var4, var6, -13088930, var6 != -15065045, true);
         pixel(var0, var5, var1 + var3 / 2, var2 + (var4 - 5) / 2 + pressOffset(var11), var7);
      } catch (Throwable var10) {
         error(var10);
      }
   }

   public static void chip(Object var0, int var1, int var2, int var3, String var4, int var5, int var6) {
      try {
         boolean var7 = var4.startsWith("ALL ")
            || var4.startsWith("ACTIVE ")
            || var4.startsWith("POKEMON ")
            || var4.startsWith("ITEMS ")
            || var4.equals("AUTO SCHEDULER SETTINGS")
            || var4.equals("PITY SETTINGS")
            || var4.equals("DAILY REWARDS");
         MenuEffects.Control var8 = box(var0, var1, var2, var3, 18, var5, -13285796, true, var7);
         pixel(var0, var4, var1 + var3 / 2, var2 + 6 + pressOffset(var8), var6);
      } catch (Throwable var9) {
         error(var9);
      }
   }

   public static boolean inside(double var0, double var2, int var4, int var5, int var6, int var7) {
      if (var5 == 12 && var6 == 72 && var7 == 22) {
         var5 = 10;
      }

      if (editor && var5 == height - 68 && var7 == 20) {
         int var8 = 28 + Math.min(220, Math.max(180, width / 4));
         int var9 = Math.max(50, (width - var8 - 16 - 30) / 7);
         if (var4 >= var8 && var6 == var9) {
            int var10 = (var4 - var8) / (var9 + 5);
            var6 = Math.max(24, (width - var8 - 16 - 24 - 30) / 7);
            var4 = var8 + 12 + var10 * (var6 + 5);
            var5 = height - 76;
         }
      }

      return var0 >= var4 && var0 <= var4 + var6 && var2 >= var5 && var2 <= var5 + var7;
   }

   public static void nav(Object var0, int var1, int var2, int var3, int var4, boolean var5, String var6) {
      try {
         MenuEffects.Control var7 = box(var0, var1, var2, var3 - var1, var4 - var2, -14341576, var5 ? -14040 : -11183002, var5, true);
         pixel(var0, var6, (var1 + var3) / 2, var2 + (var4 - var2 - 5) / 2 + pressOffset(var7), var5 ? -1 : -8947849);
      } catch (Throwable var8) {
         error(var8);
      }
   }

   public static void arrow(Object var0, int var1, int var2, boolean var3, int var4, int var5) {
      try {
         MenuEffects.Control var6 = box(var0, var1, var2, 16, 16, -14472648, var4, true, true);
         pixel(var0, var3 ? "<" : ">", var1 + 8, var2 + 5 + pressOffset(var6), var5);
      } catch (Throwable var7) {
         error(var7);
      }
   }

   public static void upcoming(Object var0, int var1, int var2) {
      try {
         boolean var3 = (Boolean)getStatic("banner.BannerDirectHooks", "upcomingOpen");
         MenuEffects.Control var4 = box(var0, var1 + 385, var2 + 8, 110, 26, var3 ? -12300178 : -13420213, -2049198, true, true);
         Object var5 = get(screen, "font", "font", "textRenderer");
         drawStringCentered(var0, var5, "Upcoming", var1 + 440, var2 + 17 + pressOffset(var4), var3 ? -10133 : -3815984);
         if (var3) {
            for (int var6 = visible.size() - 1; var6 >= 0; var6--) {
               if (visible.get(var6).y >= var2 + 42) {
                  visible.remove(var6);
               }
            }

            callStatic("banner.BannerDirectHooks", "renderUpcoming", var0, var1, var2);
         }
      } catch (Throwable var7) {
         error(var7);
      }
   }

   public static void centered(Object var0, Object var1, Object var2, int var3, int var4, int var5) {
      try {
         for (int var6 = visible.size() - 1; var6 >= 0; var6--) {
            MenuEffects.Control var7 = visible.get(var6);
            if (var3 == var7.x + var7.w / 2 && var4 >= var7.y && var4 < var7.y + var7.h) {
               var4 = var7.y + (var7.h - 9) / 2 + pressOffset(var7);
               break;
            }
         }

         Method var9 = find(var0.getClass(), new String[]{"drawCenteredString", "drawCenteredString", "drawCenteredTextWithShadow"}, var1, var2, var3, var4, var5);
         var9.invoke(var0, var1, var2, var3, var4, var5);
      } catch (Throwable var8) {
         error(var8);
      }
   }

   public static void directText(Object var0, String var1, int var2, int var3, int var4) {
      try {
         MenuEffects.Control var5 = null;
         if (var1.equals("VIEW POKEMON + RATES")) {
            var5 = box(var0, var2 - 70, var3 - 4, 140, 13, -14341576, -3691932, true, true);
         } else if (var1.equals("X")) {
            var5 = box(var0, var2 - 10, var3 - 8, 20, 20, -11851468, -4427390, true, true);
         }

         pixel(var0, var1, var2, var5 == null ? var3 : var5.y + (var5.h - 5) / 2 + pressOffset(var5), var4);
      } catch (Throwable var6) {
         error(var6);
      }
   }

   public static void editorRect(Object var0, int var1, int var2, int var3, int var4, int var5) {
      try {
         if ((var5 == -14273199 || var5 == -15261906) && var4 - var2 == 20) {
            box(var0, var1 + 3, var2, var3 - var1 - 6, 20, var5, blend(var5, -7685665, 0.2), true, true);
         } else {
            fill(var0, var1, var2, var3, var4, var5);
         }
      } catch (Throwable var7) {
         error(var7);
      }
   }

   private static MenuEffects.Control box(Object var0, int var1, int var2, int var3, int var4, int var5, int var6, boolean var7, boolean var8) throws Exception {
      MenuEffects.Control var9 = null;
      double var10 = 0.0;
      double var12 = 0.0;
      if (var8) {
         String var14 = context + ":" + var1 + ":" + var2 + ":" + var3 + ":" + var4;
         var9 = controls.get(var14);
         if (var9 == null) {
            var9 = new MenuEffects.Control(var1, var2, var3, var4);
            var9.updated = frameTime;
            controls.put(var14, var9);
         }

         double var15 = Math.max(0.0, Math.min(0.08, frameTime - var9.updated));
         var9.enabled = var7;
         var9.seen = frame;
         var9.updated = frameTime;
         double var17 = var7 && var9.contains(mouseX, mouseY) ? 1.0 : 0.0;
         var9.hover = var9.hover + (var17 - var9.hover) * (1.0 - Math.exp(-var15 * 18.0));
         var10 = var9.hover;
         var12 = Math.max(0.0, 1.0 - (now() - var9.pressed) / 0.19);
         visible.add(var9);
      }

      int var19 = var12 > 0.38 ? 1 : 0;
      fill(var0, var1, var2, var1 + var3, var2 + var4, blend(var6, -2757889, var10 * 0.48));
      fill(var0, var1 + 1 + var19, var2 + 1 + var19, var1 + var3 - 1 - var19, var2 + var4 - 1 - var19, blend(var5, -2560513, var10 * 0.16 + var12 * 0.1));
      if (var7) {
         fill(var0, var1 + 2, var2 + 1 + var19, var1 + var3 - 2, var2 + 2 + var19, blend(var5, -985345, 0.13 + var10 * 0.27));
         fill(var0, var1 + 1, var2 + var4 - 3, var1 + var3 - 1, var2 + var4 - 1, blend(var5, -16249578, var12 > 0.38 ? 0.12 : 0.42));
         if (var10 > 0.02) {
            int var20 = (int)((var3 - 4) * var10);
            fill(var0, var1 + 2, var2 + var4 - 2, var1 + 2 + var20, var2 + var4 - 1, blend(var6, -1313025, 0.55));
         }
      }

      return var9;
   }

   private static int pressOffset(MenuEffects.Control var0) {
      return var0 != null && now() - var0.pressed < 0.12 ? 1 : 0;
   }

   private static int blend(int var0, int var1, double var2) {
      var2 = Math.max(0.0, Math.min(1.0, var2));
      int var4 = -16777216;

      for (int var8 : new int[]{0, 8, 16}) {
         var4 |= (int)((var0 >>> var8 & 0xFF) * (1.0 - var2) + (var1 >>> var8 & 0xFF) * var2) << var8;
      }

      return var4;
   }

   private static void fill(Object var0, int var1, int var2, int var3, int var4, int var5) throws Exception {
      find(var0.getClass(), new String[]{"fill", "fill"}, var1, var2, var3, var4, var5).invoke(var0, var1, var2, var3, var4, var5);
   }

   private static void pixel(Object var0, String var1, int var2, int var3, int var4) throws Exception {
      callStatic("banner.BannerDirectHooks", "drawPixelText", var0, var1, var2 - Math.max(0, var1.length() * 4 - 1) / 2, var3, var4);
   }

   private static void drawStringCentered(Object var0, Object var1, String var2, int var3, int var4, int var5) throws Exception {
      find(var0.getClass(), new String[]{"drawCenteredString", "drawCenteredString", "drawCenteredTextWithShadow"}, var1, var2, var3, var4, var5)
         .invoke(var0, var1, var2, var3, var4, var5);
   }

   private static Object get(Object var0, String... var1) throws Exception {
      Class var2 = var0 instanceof Class var3 ? var3 : var0.getClass();
      String var12 = var2.getName() + Arrays.toString((Object[])var1);
      Field var4 = fields.get(var12);
      if (var4 == null) {
         for (Class var5 = var2; var5 != null && var4 == null; var5 = var5.getSuperclass()) {
            for (String var9 : var1) {
               try {
                  var4 = var5.getDeclaredField(var9);
                  break;
               } catch (NoSuchFieldException var11) {
               }
            }
         }

         if (var4 == null) {
            throw new NoSuchFieldException(var12);
         }

         var4.setAccessible(true);
         fields.put(var12, var4);
      }

      return var4.get(var0 instanceof Class ? null : var0);
   }

   private static Object getStatic(String var0, String var1) throws Exception {
      return get(Class.forName("com.cobbleserverutils." + var0, false, game), var1);
   }

   private static Object callStatic(String var0, String var1, Object... var2) throws Exception {
      Class var3 = Class.forName("com.cobbleserverutils." + var0, false, game);
      return find(var3, new String[]{var1}, var2).invoke(null, var2);
   }

   private static Object call(Object var0, String var1, Object... var2) throws Exception {
      return find(var0.getClass(), new String[]{var1}, var2).invoke(var0, var2);
   }

   private static Class<?> boxed(Class<?> var0) {
      if (var0 == int.class) {
         return Integer.class;
      } else if (var0 == boolean.class) {
         return Boolean.class;
      } else if (var0 == double.class) {
         return Double.class;
      } else {
         return var0 == float.class ? Float.class : var0;
      }
   }

   private static Method find(Class<?> var0, String[] var1, Object... var2) throws Exception {
      String var3 = var0.getName()
         + Arrays.toString((Object[])var1)
         + Arrays.toString(Arrays.stream(var2).map(var0x -> var0x == null ? Void.class : var0x.getClass()).toArray());
      Method var4 = methods.get(var3);
      if (var4 != null) {
         return var4;
      } else {
         for (Class var5 = var0; var5 != null; var5 = var5.getSuperclass()) {
            for (Method var9 : var5.getDeclaredMethods()) {
               if (Arrays.asList(var1).contains(var9.getName()) && var9.getParameterCount() == var2.length) {
                  Class[] var10 = var9.getParameterTypes();
                  boolean var11 = true;

                  for (int var12 = 0; var12 < var10.length; var12++) {
                     if (var2[var12] != null && !boxed(var10[var12]).isInstance(var2[var12])) {
                        var11 = false;
                        break;
                     }
                  }

                  if (var11) {
                     var9.setAccessible(true);
                     methods.put(var3, var9);
                     return var9;
                  }
               }
            }
         }

         throw new NoSuchMethodException(var3);
      }
   }

   private static void error(Throwable var0) {
      if (!failed) {
         failed = true;
         System.err.println("[CobbleGacha] Menu feedback failed: " + var0);
         var0.printStackTrace();
      }
   }

   private static class Control {
      int x;
      int y;
      int w;
      int h;
      boolean enabled;
      double hover;
      double updated;
      double pressed = -100.0;
      long seen;

      Control(int var1, int var2, int var3, int var4) {
         this.x = var1;
         this.y = var2;
         this.w = var3;
         this.h = var4;
      }

      boolean contains(double var1, double var3) {
         return var1 >= this.x && var1 < this.x + this.w && var3 >= this.y && var3 < this.y + this.h;
      }
   }
}
