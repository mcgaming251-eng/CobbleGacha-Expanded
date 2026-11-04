package com.cobbleserverutils;

import kotlin.Metadata;
import kotlin.jvm.internal.DefaultConstructorMarker;
import kotlin.jvm.internal.Intrinsics;
import org.jetbrains.annotations.NotNull;

public final class ItemReward {
   @NotNull
   private final String item;
   private final int min;
   private final int max;

   public ItemReward(@NotNull String item, int min, int max) {
      Intrinsics.checkNotNullParameter(item, "item");
      this.item = item;
      this.min = min;
      this.max = max;
   }

   // $VF: synthetic method
   public ItemReward(String var1, int var2, int var3, int var4, DefaultConstructorMarker var5) {
      this(((var4 & 1) != 0 ? "minecraft:stone" : var1), ((var4 & 2) != 0 ? 1 : var2), ((var4 & 4) != 0 ? 1 : var3));
   }

   @NotNull
   public final String getItem() {
      return this.item;
   }

   public final int getMin() {
      return this.min;
   }

   public final int getMax() {
      return this.max;
   }

   public ItemReward() {
      this(null, 0, 0, 7, null);
   }
}
