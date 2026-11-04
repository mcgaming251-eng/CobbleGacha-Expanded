package com.cobbleserverutils;

import com.cobbleserverutils.banner.DailyRewardSettings21;
import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import kotlin.jvm.internal.Intrinsics;
import kotlin.ranges.RangesKt;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.NotNull;

public final class DailyLogic {
   @NotNull
   public static final DailyLogic INSTANCE = new DailyLogic();

   private DailyLogic() {
   }

   private final LocalDate today() {
      LocalDate var1 = LocalDateTime.now().minusHours(ServerUtils.INSTANCE.getConfig().getDailyResetHour()).toLocalDate();
      Intrinsics.checkNotNullExpressionValue(var1, "toLocalDate(...)");
      return var1;
   }

   public final boolean isReady(@NotNull PlayerData var1) {
      Intrinsics.checkNotNullParameter(var1, "data");
      return !Intrinsics.areEqual(var1.getDailyLastClaim(), this.today().toString());
   }

   public final long millisUntilReset() {
      LocalDateTime var1 = LocalDateTime.now();
      LocalDateTime var2 = this.today().plusDays(1L).atStartOfDay().plusHours(ServerUtils.INSTANCE.getConfig().getDailyResetHour());
      return RangesKt.coerceAtLeast(Duration.between(var1, var2).toMillis(), 0L);
   }

   @NotNull
   public final DailyResult claim(@NotNull ServerPlayer var1) {
      Intrinsics.checkNotNullParameter(var1, "player");
      UtilsConfig var2 = ServerUtils.INSTANCE.getConfig();
      PlayerData var3 = PlayerDataStore.INSTANCE.get(var1);
      if (!this.isReady(var3)) {
         return DailyResult.Companion.alreadyClaimed(var3.getDailyStreak());
      } else {
         String var4 = this.today().toString();
         Intrinsics.checkNotNullExpressionValue(var4, "toString(...)");
         String var17 = this.today().minusDays(1L).toString();
         Intrinsics.checkNotNullExpressionValue(var17, "toString(...)");
         var3.setDailyStreak(Intrinsics.areEqual(var3.getDailyLastClaim(), var17) ? var3.getDailyStreak() + 1 : 1);
         var3.setDailyLastClaim(var4);
         ItemStack var7 = DailyRewardSettings21.rollReward(var2.getDailyRewards());
         if (var7 == null) {
            return DailyResult.Companion.alreadyClaimed(var3.getDailyStreak());
         } else {
            String var9 = var7.getCount() + "x " + var7.getHoverName().getString();
            Util.INSTANCE.giveStack(var1, var7);
            boolean var10 = false;
            ArrayList var11 = new ArrayList();
            if (var2.getStreakMilestoneDays() > 0 && var3.getDailyStreak() % var2.getStreakMilestoneDays() == 0) {
               var10 = true;

               for (ItemReward var13 : var2.getStreakMilestoneRewards()) {
                  Item var14 = Util.INSTANCE.resolveItem(var13.getItem());
                  if (var14 != null) {
                     ItemStack var16 = new ItemStack(var14, RangesKt.coerceAtLeast(var13.getMin(), 1));
                     var11.add(var16.getCount() + "x " + var16.getHoverName().getString());
                     Util.INSTANCE.giveStack(var1, var16);
                  }
               }
            }

            PlayerDataStore.INSTANCE.save(var1);
            return DailyResult.Companion.ok(var9, var3.getDailyStreak(), var10, String.join(", ", var11));
         }
      }
   }
}
