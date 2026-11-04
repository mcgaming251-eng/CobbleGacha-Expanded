package com.cobbleserverutils.client;

import java.lang.reflect.Method;
import java.lang.reflect.Modifier;
import java.util.Arrays;
import java.util.HashMap;
import java.util.Map;
import java.util.Objects;
import java.util.WeakHashMap;

public final class WishAudio {
   private static final Map<Object, String> PHASES = new WeakHashMap<>();
   private static Object manager;
   private static Object pull;
   private static Object reward;
   private static Class<?> eventType;
   private static Class<?> instanceType;
   private static final Map<String, Object> EVENTS = new HashMap<>();
   private static boolean warned;
   private static int priority;
   private static long lastReveal;
   private static long lastFlip;

   public static void phase(Object var0, String var1) {
      String var2 = PHASES.put(var0, var1);
      if (!Objects.equals(var2, var1)) {
         try {
            if ("SHAKING".equals(var1)) {
               stop(pull);
               stop(reward);
               pull = play("pull", true, 0.32F);
            } else if ("REVEAL".equals(var1)) {
               stop(pull);
               pull = null;
            } else if ("IDLE".equals(var1)) {
               stop(pull);
               stop(reward);
               reward = null;
               pull = null;
               priority = 0;
            }
         } catch (Throwable var4) {
            warn(var4);
         }
      }
   }

   public static void flip() {
      long var0 = System.nanoTime();
      if (var0 - lastFlip >= 90000000L) {
         lastFlip = var0;

         try {
            play("flip", false, 0.5F);
         } catch (Throwable var3) {
            warn(var3);
         }
      }
   }

   public static void reveal(int var0) {
      long var1 = System.nanoTime();
      if (var1 - lastReveal >= 1200000000L || var0 >= priority && (var0 != priority || var1 - lastReveal >= 350000000L)) {
         try {
            stop(reward);

            reward = play(switch (var0) {
               case 0 -> "item";
               case 1 -> "rare";
               case 2 -> "epic";
               case 3 -> "ultra";
               default -> "legendary";
            }, false, var0 == 0 ? 0.38F : 0.58F);
            priority = var0;
            lastReveal = var1;
         } catch (Throwable var4) {
            warn(var4);
         }
      }
   }

   private static void init() throws Exception {
      if (manager == null) {
         Class var0 = type("net.minecraft.client.Minecraft", "net.minecraft.client.Minecraft");
         Object var1 = staticCall(var0, new String[]{"getInstance", "getInstance"});
         Object var2 = CardUnboxing62.call(var1, new String[]{"getSoundManager", "getSoundManager"});
         eventType = type("net.minecraft.sounds.SoundEvent", "net.minecraft.sounds.SoundEvent");
         instanceType = type("net.minecraft.client.resources.sounds.SimpleSoundInstance", "net.minecraft.client.resources.sounds.SimpleSoundInstance");
         manager = var2;
      }
   }

   private static Object event(String var0) throws Exception {
      Object var1 = EVENTS.get(var0);
      if (var1 != null) {
         return var1;
      } else {
         Class var2 = type("net.minecraft.resources.ResourceLocation", "net.minecraft.resources.ResourceLocation");
         Object var3 = staticCall(var2, new String[]{"fromNamespaceAndPath", "of", "fromNamespaceAndPath"}, "cobbleserverutils", "wish." + var0);

         for (Method var7 : eventType.getMethods()) {
            if (Modifier.isStatic(var7.getModifiers())
               && var7.getReturnType() == eventType
               && Arrays.equals((Object[])var7.getParameterTypes(), (Object[])(new Class[]{var2}))) {
               var1 = var7.invoke(null, var3);
               EVENTS.put(var0, var1);
               return var1;
            }
         }

         throw new NoSuchMethodException("SoundEvent factory");
      }
   }

   private static Object play(String var0, boolean var1, float var2) throws Exception {
      init();
      Object var3 = event(var0);
      Object var4 = null;
      if (var1) {
         var4 = staticCall(instanceType, new String[]{"forMusic", "music", "forMusic"}, var3);
      } else {
         for (Method var8 : instanceType.getMethods()) {
            if (Modifier.isStatic(var8.getModifiers())
               && Arrays.asList("forUI", "master", "forUI").contains(var8.getName())
               && var8.getReturnType() == instanceType
               && Arrays.equals((Object[])var8.getParameterTypes(), (Object[])(new Class[]{eventType, float.class, float.class}))) {
               var4 = var8.invoke(null, var3, 1.0F, var2);
               break;
            }
         }
      }

      if (var4 == null) {
         throw new NoSuchMethodException("UI sound factory");
      } else {
         CardUnboxing62.call(manager, new String[]{"play", "play"}, var4);
         return var4;
      }
   }

   private static void stop(Object var0) throws Exception {
      if (var0 != null && manager != null) {
         CardUnboxing62.call(manager, new String[]{"stop", "stop"}, var0);
      }
   }

   private static Object staticCall(Class<?> var0, String[] var1, Object... var2) throws Exception {
      for (Method var6 : var0.getMethods()) {
         if (Modifier.isStatic(var6.getModifiers()) && Arrays.asList(var1).contains(var6.getName()) && var6.getParameterCount() == var2.length) {
            boolean var7 = true;
            Class[] var8 = var6.getParameterTypes();

            for (int var9 = 0; var9 < var2.length; var9++) {
               if (!var8[var9].isInstance(var2[var9])) {
                  var7 = false;
               }
            }

            if (var7) {
               return var6.invoke(null, var2);
            }
         }
      }

      throw new NoSuchMethodException(var0 + Arrays.toString((Object[])var1));
   }

   private static Class<?> type(String... var0) throws ClassNotFoundException {
      for (String var4 : var0) {
         try {
            return Class.forName(var4);
         } catch (ClassNotFoundException var6) {
         }
      }

      throw new ClassNotFoundException(Arrays.toString((Object[])var0));
   }

   private static void warn(Throwable var0) {
      if (!warned) {
         warned = true;
         System.err.println("[CobbleGacha] Wish audio unavailable: " + var0);
      }
   }
}
