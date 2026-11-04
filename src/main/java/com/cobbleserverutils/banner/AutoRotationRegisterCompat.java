package com.cobbleserverutils.banner;

import java.lang.reflect.InvocationHandler;
import java.lang.reflect.Method;
import java.lang.reflect.Proxy;

public final class AutoRotationRegisterCompat {
   private static volatile boolean registered;
   private static volatile Object listenerProxy;

   private AutoRotationRegisterCompat() {
   }

   public static void register() {
      if (!registered) {
         synchronized (AutoRotationRegisterCompat.class) {
            if (!registered) {
               try {
                  Class var1 = Class.forName("com.cobbleserverutils.platform.event.lifecycle.v1.ServerTickEvents$EndTick");
                  Class var2 = Class.forName("com.cobbleserverutils.platform.event.lifecycle.v1.ServerTickEvents");
                  Object var3 = var2.getField("END_SERVER_TICK").get(null);
                  InvocationHandler var4 = (proxy, method, args) -> {
                     if (method.getDeclaringClass() == Object.class) return switch (method.getName()) {
                        case "toString" -> "CobbleGachaDailyBatchTickListener";
                        case "hashCode" -> System.identityHashCode(proxy);
                        case "equals" -> proxy == (args == null || args.length == 0 ? null : args[0]);
                        default -> null;
                     };
                     if ("onEndTick".equals(method.getName()) || method.getParameterCount() == 1) AutoRotationHooks.tick();
                     return null;
                  };
                  Object var5 = Proxy.newProxyInstance(var1.getClassLoader(), new Class[]{var1}, var4);
                  Class var6 = Class.forName("com.cobbleserverutils.platform.event.Event");

                  Method var7;
                  try {
                     var7 = var6.getMethod("register", Object.class);
                  } catch (NoSuchMethodException var14) {
                     var7 = null;

                     for (Method var12 : var6.getMethods()) {
                        if ("register".equals(var12.getName()) && var12.getParameterCount() == 1) {
                           var7 = var12;
                           break;
                        }
                     }

                     if (var7 == null) {
                        throw var14;
                     }
                  }

                  var7.invoke(var3, var5);
                  listenerProxy = var5;
                  registered = true;
                  System.out
                     .println(
                        "[CobbleGacha] Daily batch rotation registered through native server ticks: 3 synchronized slots, 24h per batch, next 9 projected in Upcoming."
                     );
               } catch (Throwable var15) {
                  System.err.println("[CobbleGacha] Could not register daily batch rotation compatibility hook: " + var15);
                  var15.printStackTrace();
               }
            }
         }
      }
   }
}
