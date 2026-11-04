package com.cobbleserverutils.quest;

import com.google.gson.Gson;
import java.util.Map;
import java.util.UUID;

public final class QuestReset18 {
   public static QuestFrameworkConfig next(QuestFrameworkConfig var0, boolean var1) {
      Gson var2 = new Gson();
      QuestFrameworkConfig var3 = (QuestFrameworkConfig)var2.fromJson(var2.toJson(var0), QuestFrameworkConfig.class);
      var3.claimEpoch = Math.addExact(var3.claimEpoch, 1L);
      if (var1) {
         var3.progressEpoch = Math.addExact(var3.progressEpoch, 1L);
      }

      return var3;
   }

   public static String receipt(long var0, String var2, String var3, String var4) {
      return (var0 == 0L ? "" : "r" + var0 + ":") + var2 + ":" + var3 + ":" + var4;
   }

   public static boolean consume(Map<UUID, String> var0, UUID var1, String var2) {
      return var2 != null && !var2.isEmpty() && var2.equals(var0.remove(var1));
   }

   @SafeVarargs
   public static boolean clearIfOld(long var0, long var2, Map<String, Integer>... var4) {
      if (var0 == var2) {
         return false;
      } else {
         for (Map var8 : var4) {
            if (var8 != null) {
               var8.clear();
            }
         }

         return true;
      }
   }
}
