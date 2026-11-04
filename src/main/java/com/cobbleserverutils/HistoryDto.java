package com.cobbleserverutils;

import kotlin.Metadata;
import kotlin.jvm.internal.Intrinsics;
import org.jetbrains.annotations.NotNull;

public final class HistoryDto {
   private final long time;
   private final int tierOrdinal;
   @NotNull
   private final String desc;

   public HistoryDto(long time, int tierOrdinal, @NotNull String desc) {
      Intrinsics.checkNotNullParameter(desc, "desc");
      this.time = time;
      this.tierOrdinal = tierOrdinal;
      this.desc = desc;
   }

   public final long getTime() {
      return this.time;
   }

   public final int getTierOrdinal() {
      return this.tierOrdinal;
   }

   @NotNull
   public final String getDesc() {
      return this.desc;
   }
}
