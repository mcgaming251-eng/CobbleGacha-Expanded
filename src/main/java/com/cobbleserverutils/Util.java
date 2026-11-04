package com.cobbleserverutils;

import java.text.NumberFormat;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.ThreadLocalRandom;
import kotlin.Metadata;
import kotlin.jvm.internal.Intrinsics;
import kotlin.ranges.RangesKt;
import net.minecraft.world.item.Item;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

public final class Util {
   @NotNull
   public static final Util INSTANCE = new Util();
   @NotNull
   private static final NumberFormat MONEY_FORMAT;

   private Util() {
   }

   @NotNull
   public final String formatMoney(@NotNull Object value) {
      Intrinsics.checkNotNullParameter(value, "value");
      String var10000 = MONEY_FORMAT.format(value);
      Intrinsics.checkNotNullExpressionValue(var10000, "format(...)");
      return var10000;
   }

   @NotNull
   public final String formatDuration(long totalSeconds) {
      long h = totalSeconds / 3600;
      long m = totalSeconds % 3600 / 60;
      long s = totalSeconds % 60;
      return h > 0L ? h + "h " + m + "m " + s + "s" : (m > 0L ? m + "m " + s + "s" : s + "s");
   }

   @Nullable
   public final net.minecraft.world.item.Item resolveItem(@NotNull String id) {
      Intrinsics.checkNotNullParameter(id, "id");
      Object var10000 = net.minecraft.resources.ResourceLocation.tryParse(id);
      if (var10000 == null) {
         return null;
      } else {
         net.minecraft.resources.ResourceLocation rl = (net.minecraft.resources.ResourceLocation)var10000;
         var10000 = net.minecraft.core.registries.BuiltInRegistries.ITEM.get(rl);
         Intrinsics.checkNotNullExpressionValue(var10000, "get(...)");
         net.minecraft.world.item.Item item = (net.minecraft.world.item.Item)var10000;
         return item == net.minecraft.world.item.Items.AIR ? null : item;
      }
   }

   @Nullable
   public final net.minecraft.world.item.ItemStack rollReward(@NotNull List<ItemReward> rewards) {
      Intrinsics.checkNotNullParameter(rewards, "rewards");
      if (rewards.isEmpty()) {
         return null;
      } else {
         ThreadLocalRandom random = ThreadLocalRandom.current();
         byte var3 = 5;

         for (int var4 = 0; var4 < var3; var4++) {
            int $i$a$_repeat_Util$rollReward$1 = 0;
            ItemReward reward = (ItemReward)rewards.get(random.nextInt(rewards.size()));
            net.minecraft.world.item.Item item = INSTANCE.resolveItem(reward.getItem());
            if (item != null) {
               int count = reward.getMax() > reward.getMin() ? random.nextInt(reward.getMin(), reward.getMax() + 1) : reward.getMin();
               return new net.minecraft.world.item.ItemStack((net.minecraft.world.level.ItemLike)item, RangesKt.coerceAtLeast(count, 1));
            }

            ServerUtils.INSTANCE.getLOGGER().warn("Item desconhecido na config: {}", reward.getItem());
         }

         return null;
      }
   }

   public final void giveStack(@NotNull net.minecraft.server.level.ServerPlayer player, @NotNull net.minecraft.world.item.ItemStack stack) {
      Intrinsics.checkNotNullParameter(player, "player");
      Intrinsics.checkNotNullParameter(stack, "stack");
      if (!player.getInventory().add(stack)) {
         player.drop(stack, false);
      }
   }

   static {
      NumberFormat var10000 = NumberFormat.getIntegerInstance(Locale.of("pt", "BR"));
      Intrinsics.checkNotNullExpressionValue(var10000, "getIntegerInstance(...)");
      MONEY_FORMAT = var10000;
   }
}
