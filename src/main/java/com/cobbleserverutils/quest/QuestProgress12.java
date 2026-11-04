package com.cobbleserverutils.quest;

import java.util.List;
import java.util.Map;
import java.util.function.Predicate;

public final class QuestProgress12 {
   public static boolean apply(
      Map<String, Integer> var0,
      List<String> var1,
      Map<String, QuestDefinition67> var2,
      String var3,
      boolean var4,
      String var5,
      int var6,
      Predicate<QuestDefinition67> var7
   ) {
      if (var4 && var6 > 0) {
         boolean var8 = false;

         for (String var10 : var1) {
            QuestDefinition67 var11 = (QuestDefinition67)var2.get(var10);
            if (var11 != null && var11.enabled && var3.equals(var11.cycle) && var5.equals(var11.type)) {
               int var12 = Math.max(0, var0.getOrDefault(var10, 0));
               if (var12 < var11.target && var7.test(var11)) {
                  var0.put(var10, (int)Math.min((long)var11.target, (long)var12 + var6));
                  var8 = true;
               }
            }
         }

         return var8;
      } else {
         return false;
      }
   }
}
