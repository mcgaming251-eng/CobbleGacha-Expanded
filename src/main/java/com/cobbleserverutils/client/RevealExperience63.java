package com.cobbleserverutils.client;

import java.lang.ref.WeakReference;
import java.lang.reflect.Field;
import java.lang.reflect.InvocationHandler;
import java.lang.reflect.Method;
import java.lang.reflect.Proxy;
import java.util.ArrayDeque;
import java.util.Arrays;
import java.util.Deque;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public final class RevealExperience63 {
   private static boolean installed;
   private static boolean warned;
   private static WeakReference<Object> owner = new WeakReference<>(null);
   private static String player = "";
   private static final Map<String, Deque<Object>> pending = new LinkedHashMap<>();
   private static final Map<String, Integer> opened = new HashMap<>();

   public static void install() {
      if (!installed) {
         installed = true;

         try {
            register(
               "com.cobbleserverutils.platform.client.message.v1.ClientReceiveMessageEvents",
               "ALLOW_GAME",
               "AllowGame",
               (var0, var1x, var2) -> var1x.getDeclaringClass() == Object.class ? identity(var0, var1x, var2) : allow(var2[0], (Boolean)var2[1])
            );
            register("com.cobbleserverutils.platform.client.event.lifecycle.v1.ClientTickEvents", "END_CLIENT_TICK", "EndTick", (var0, var1x, var2) -> {
               if (var1x.getDeclaringClass() == Object.class) {
                  return identity(var0, var1x, var2);
               } else {
                  tick(var2[0]);
                  return null;
               }
            });
         } catch (Throwable var1) {
            warn(var1);
         }
      }
   }

   private static Object identity(Object p,Method m,Object[] a){return switch(m.getName()){case "hashCode"->System.identityHashCode(p);case "equals"->p==a[0];default->"CobbleGacha reveal lifecycle";};}
   private static void register(String var0, String var1, String var2, InvocationHandler var3) throws Exception {
      Class var4 = Class.forName(var0);
      Class var5 = Class.forName(var0 + "$" + var2);
      Object var6 = var4.getField(var1).get(null);
      Class.forName("com.cobbleserverutils.platform.event.Event")
         .getMethod("register", Object.class)
         .invoke(var6, Proxy.newProxyInstance(var5.getClassLoader(), new Class[]{var5}, var3));
   }

   public static void start(Object var0) {
      try {
         finish(true);
         Object var1 = client();
         Object var2 = field(var1, "player", "player");
         String var3 = String.valueOf(call(call(var2, new String[]{"getGameProfile", "getGameProfile"}), new String[]{"getName"}));
         begin(var0, var3);
      } catch (Throwable var4) {
         warn(var4);
      }
   }

   static void begin(Object var0, String var1) {
      owner = new WeakReference<>(var0);
      player = var1;
      pending.clear();
      opened.clear();
   }

   public static boolean allow(Object var0, boolean var1) {
      try {
         if (!var1 && owner.get() != null) {
            Object[] var2 = find(var0, "message.cobbleserverutils.gacha_broadcast", 0);
            if (var2 != null && var2.length >= 3 && player.equals(string(var2[0]))) {
               String var3 = key(string(var2[1]), translationKey(var2[2]));
               int var4 = opened.getOrDefault(var3, 0);
               if (var4 > 0) {
                  opened.put(var3, var4 - 1);
                  return true;
               } else if (pending.values().stream().mapToInt(Deque::size).sum() >= 256) {
                  return true;
               } else {
                  pending.computeIfAbsent(var3, var0x -> new ArrayDeque<>()).addLast(var0);
                  return false;
               }
            } else {
               return true;
            }
         } else {
            return true;
         }
      } catch (Throwable var5) {
         warn(var5);
         return true;
      }
   }

   public static void revealed(Object var0, String var1, String var2) {
      if (owner.get() == var0) {
         String var3 = key(var1, var2);
         Deque var4 = pending.get(var3);
         if (var4 != null && !var4.isEmpty()) {
            Object var5 = var4.peekFirst();

            try {
               deliver(var5);
               var4.removeFirst();
               if (var4.isEmpty()) {
                  pending.remove(var3);
               }
            } catch (Throwable var7) {
               warn(var7);
            }
         } else {
            opened.merge(var3, 1, Integer::sum);
         }
      }
   }

   public static void tick(Object var0) {
      try {
         Object var1 = field(var0, "player", "player");
         Object var2 = field(var0, "screen", "screen");
         boolean var3 = var2 != null && var2.getClass().getName().equals("com.cobbleserverutils.GachaScreen");
         String var4 = var3 ? String.valueOf(field(var2, "phase")) : "IDLE";
         PackOpening45.phase(var2, var4);
         if ((owner.get() != null || !pending.isEmpty()) && (var1 == null || var2 != owner.get() || var4.equals("IDLE"))) {
            finish(var1 != null);
         }
      } catch (Throwable var5) {
         warn(var5);
      }
   }

   static void finish(boolean var0) throws Exception {
      if (var0) {
         for (Deque var2 : pending.values()) {
            for (Object var4 : var2) {
               deliver(var4);
            }
         }
      }

      pending.clear();
      opened.clear();
      owner.clear();
      player = "";
   }

   private static String key(String var0, String var1) {
      return var0 + "\u0000" + var1;
   }

   private static Object[] find(Object var0, String var1, int var2) throws Exception {
      if (var2 > 16) {
         return null;
      } else {
         Object var3 = call(var0, new String[]{"getContents", "getContent", "getContents"});

         try {
            if (var1.equals(call(var3, new String[]{"getKey", "getKey"}))) {
               return (Object[])call(var3, new String[]{"getArgs", "getArgs"});
            }
         } catch (NoSuchMethodException var7) {
         }

         for (Object var5 : (List)call(var0, new String[]{"getSiblings", "getSiblings"})) {
            Object[] var6 = find(var5, var1, var2 + 1);
            if (var6 != null) {
               return var6;
            }
         }

         return null;
      }
   }

   private static String translationKey(Object var0) throws Exception {
      return var0 instanceof String var1
         ? var1
         : String.valueOf(call(call(var0, new String[]{"getContents", "getContent", "getContents"}), new String[]{"getKey", "getKey"}));
   }

   private static String string(Object var0) throws Exception {
      return var0 instanceof String var1 ? var1 : String.valueOf(call(var0, new String[]{"getString"}));
   }

   private static void deliver(Object var0) throws Exception {
      Object var1 = client();
      Object var2 = field(var1, "gui", "inGameHud", "gui");
      Object var3 = call(var2, new String[]{"getChat", "getChatHud", "getChat"});
      call(var3, new String[]{"addMessage", "addMessage"}, var0);
   }

   private static Object client() throws Exception {
      Class var0;
      try {
         var0 = Class.forName("net.minecraft.client.Minecraft");
      } catch (ClassNotFoundException var2) {
         var0 = Class.forName("net.minecraft.client.Minecraft");
      }

      return call(var0, new String[]{"getInstance", "getInstance"});
   }

   static Object field(Object var0, String... var1) throws Exception {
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

   static Object call(Object var0, String[] var1, Object... var2) throws Exception {
      Class var3 = var0 instanceof Class var4 ? var4 : var0.getClass();

      for (Method var7 : var3.getMethods()) {
         if (Arrays.asList(var1).contains(var7.getName()) && var7.getParameterCount() == var2.length) {
            boolean var8 = true;
            Class[] var9 = var7.getParameterTypes();

            for (int var10 = 0; var10 < var2.length; var10++) {
               if (var2[var10] != null && !var9[var10].isInstance(var2[var10])) {
                  var8 = false;
               }
            }

            if (var8) {
               var7.setAccessible(true);
               return var7.invoke(var0 instanceof Class ? null : var0, var2);
            }
         }
      }

      throw new NoSuchMethodException(var3 + Arrays.toString((Object[])var1));
   }

   private static void warn(Throwable var0) {
      if (!warned) {
         warned = true;
         System.err.println("[CobbleGacha] Reveal chat/lifecycle unavailable: " + var0);
      }
   }
}
