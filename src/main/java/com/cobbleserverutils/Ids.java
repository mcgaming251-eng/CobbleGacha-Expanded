package com.cobbleserverutils;

import kotlin.Metadata;
import kotlin.jvm.internal.Intrinsics;
import org.jetbrains.annotations.NotNull;

public final class Ids {
   @NotNull
   public static final Ids INSTANCE = new Ids();
   @NotNull
   private static final net.minecraft.resources.ResourceLocation OPEN = INSTANCE.of("open_gacha");
   @NotNull
   private static final net.minecraft.resources.ResourceLocation PULL = INSTANCE.of("pull");
   @NotNull
   private static final net.minecraft.resources.ResourceLocation CLAIM_DAILY = INSTANCE.of("claim_daily");
   @NotNull
   private static final net.minecraft.resources.ResourceLocation STATE = INSTANCE.of("gacha_state");
   @NotNull
   private static final net.minecraft.resources.ResourceLocation PULL_RESULT = INSTANCE.of("pull_result");
   @NotNull
   private static final net.minecraft.resources.ResourceLocation DAILY_RESULT = INSTANCE.of("daily_result");

   private Ids() {
   }

   @NotNull
   public final net.minecraft.resources.ResourceLocation of(@NotNull String path) {
      Intrinsics.checkNotNullParameter(path, "path");
      net.minecraft.resources.ResourceLocation var10000 = net.minecraft.resources.ResourceLocation.fromNamespaceAndPath("cobbleserverutils", path);
      Intrinsics.checkNotNullExpressionValue(var10000, "fromNamespaceAndPath(...)");
      return var10000;
   }

   @NotNull
   public final net.minecraft.resources.ResourceLocation getOPEN() {
      return OPEN;
   }

   @NotNull
   public final net.minecraft.resources.ResourceLocation getPULL() {
      return PULL;
   }

   @NotNull
   public final net.minecraft.resources.ResourceLocation getCLAIM_DAILY() {
      return CLAIM_DAILY;
   }

   @NotNull
   public final net.minecraft.resources.ResourceLocation getSTATE() {
      return STATE;
   }

   @NotNull
   public final net.minecraft.resources.ResourceLocation getPULL_RESULT() {
      return PULL_RESULT;
   }

   @NotNull
   public final net.minecraft.resources.ResourceLocation getDAILY_RESULT() {
      return DAILY_RESULT;
   }
}
