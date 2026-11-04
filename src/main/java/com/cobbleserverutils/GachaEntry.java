package com.cobbleserverutils;

import kotlin.Metadata;
import kotlin.jvm.internal.DefaultConstructorMarker;
import kotlin.jvm.internal.Intrinsics;
import org.jetbrains.annotations.NotNull;

public final class GachaEntry {
   public String wishType28;
   private long time;
   @NotNull
   private String tier;
   @NotNull
   private String desc;

   public GachaEntry(long time, @NotNull String tier, @NotNull String desc) {
      Intrinsics.checkNotNullParameter(tier, "tier");
      Intrinsics.checkNotNullParameter(desc, "desc");
      this.time = time;
      this.tier = tier;
      this.desc = desc;
   }

   // $VF: synthetic method
   public GachaEntry(long var1, String var3, String var4, int var5, DefaultConstructorMarker var6) {
      this(((var5 & 1) != 0 ? 0L : var1), ((var5 & 2) != 0 ? "COMUM" : var3), ((var5 & 4) != 0 ? "" : var4));
   }

   public final long getTime() {
      return this.time;
   }

   public final void setTime(long value) {
      this.time = value;
   }

   @NotNull
   public final String getTier() {
      return this.tier;
   }

   public final void setTier(@NotNull String value) {
      Intrinsics.checkNotNullParameter(value, "value");
      this.tier = value;
   }

   @NotNull
   public final String getDesc() {
      return this.desc;
   }

   public final void setDesc(@NotNull String value) {
      Intrinsics.checkNotNullParameter(value, "value");
      this.desc = value;
   }

   public GachaEntry() {
      this(0L, null, null, 7, null);
   }
}
