package com.cobbleserverutils;

import kotlin.Metadata;
import kotlin.jvm.internal.Intrinsics;
import org.jetbrains.annotations.NotNull;

public final class ResultEntry {
   @NotNull
   private final GachaTier tier;
   @NotNull
   private final String description;

   public ResultEntry(@NotNull GachaTier tier, @NotNull String description) {
      Intrinsics.checkNotNullParameter(tier, "tier");
      Intrinsics.checkNotNullParameter(description, "description");
      this.tier = tier;
      this.description = description;
   }

   @NotNull
   public final GachaTier getTier() {
      return this.tier;
   }

   @NotNull
   public final String getDescription() {
      return this.description;
   }
}
