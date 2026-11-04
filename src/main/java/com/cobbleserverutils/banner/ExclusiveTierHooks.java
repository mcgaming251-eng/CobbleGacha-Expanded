package com.cobbleserverutils.banner;

import java.util.ArrayList;
import java.util.List;

public final class ExclusiveTierHooks {
   private ExclusiveTierHooks() {
   }

   public static List exclude(List var0, List var1) {
      if (var0 != null && !var0.isEmpty() && var1 != null && !var1.isEmpty()) {
         ArrayList var2 = new ArrayList(var0.size());

         for (Object var4 : var0) {
            if (!var1.contains(var4)) {
               var2.add(var4);
            }
         }

         return var2;
      } else {
         return var0;
      }
   }
}
