package com.cobbleserverutils.quest;

import java.util.Locale;
import java.util.Set;

public final class QuestBudget18 {
   private static int slots(QuestView67.Editor var0, String var1, QuestView67.Cycle var2) {
      return var0.enabled && var2.enabled
         ? (int)Math.min((long)var2.questsPerCycle, var0.quests.stream().filter(var1x -> var1x.enabled && var1.equals(var1x.cycle) && QuestCatalog12.inUse(var1x)).count())
         : 0;
   }

   public static QuestBudget18.Plan plan(QuestView67.Editor var0, int var1) {
      if (var1 >= 30 && var1 <= 240) {
         int var2 = slots(var0, "DAILY", var0.daily);
         int var3 = slots(var0, "WEEKLY", var0.weekly);
         int var4 = slots(var0, "MONTHLY", var0.monthly);
         double var5 = (var2 > 0 ? 0.5 : 0.0) + (var3 > 0 ? 0.3333333333333333 : 0.0) + (var4 > 0 ? 0.16666666666666666 : 0.0);
         if (var5 == 0.0) {
            throw new IllegalArgumentException("Enable at least one recurring quest and its schedule first.");
         } else {
            int var7 = var2 == 0 ? 0 : (int)Math.round(var1 * 160 * 0.5 / var5 / (30 * var2));
            int var8 = var3 == 0 ? 0 : (int)Math.round(var1 * 160 / 3.0 / var5 / (4 * var3));
            int var9 = var4 == 0 ? 0 : (int)Math.round(var1 * 160 / 6.0 / var5 / var4);
            if (var7 <= 10000 && var8 <= 10000 && var9 <= 10000) {
               return new QuestBudget18.Plan(var7, var8, var9, 30L * var2 * var7 + 4L * var3 * var8 + (long)var4 * var9, var1);
            } else {
               throw new IllegalArgumentException("Add more active quests for this budget (10,000 per-quest cap).");
            }
         }
      } else {
         throw new IllegalArgumentException("Choose 30 to 240 Wishes.");
      }
   }

   public static QuestBudget18.Plan apply(QuestView67.Editor var0, int var1) {
      QuestBudget18.Plan var2 = plan(var0, var1);

      for (QuestDefinition67 var4 : var0.quests) {
         if (var4.enabled
            && Set.of("DAILY", "WEEKLY", "MONTHLY").contains(var4.cycle)
            && (var4.cycle.equals("DAILY") ? var0.daily.enabled : (var4.cycle.equals("WEEKLY") ? var0.weekly.enabled : var0.monthly.enabled))) {
            String var5 = var4.cycle;

            var4.rewardWishstone = switch (var5) {
               case "DAILY" -> var2.daily;
               case "WEEKLY" -> var2.weekly;
               default -> var2.monthly;
            };
            var4.rewardWishes = 0;
         }
      }

      var0.monthlyWishBudget = var1;
      return var2;
   }

   public record Plan(int daily, int weekly, int monthly, long stones, int target) {
      public String estimate() {
         return String.format(Locale.ROOT, "%.2f", this.stones / 160.0);
      }
   }
}
