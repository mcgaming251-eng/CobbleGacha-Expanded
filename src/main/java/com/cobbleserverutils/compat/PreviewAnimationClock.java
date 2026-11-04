package com.cobbleserverutils.compat;

import java.util.Map;
import java.util.WeakHashMap;

public final class PreviewAnimationClock {
   private static final Map<Object, Long> LAST = new WeakHashMap<>();

   private PreviewAnimationClock() {
   }

   public static float step(Object var0) {
      return advance(var0, System.nanoTime());
   }

   static synchronized float advance(Object var0, long var1) {
      Long var3 = LAST.put(var0, var1);
      return var3 == null ? 0.0F : Math.max(0.0F, Math.min(2.0F, (float)(var1 - var3) / 5.0E7F));
   }
}
