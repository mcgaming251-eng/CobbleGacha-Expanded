package com.cobbleserverutils;

import kotlin.Metadata;
import kotlin.jvm.internal.DefaultConstructorMarker;
import kotlin.jvm.internal.Intrinsics;
import org.jetbrains.annotations.NotNull;

public final class DailyResult {
   @NotNull
   public static final DailyResult.Companion Companion = new DailyResult.Companion(null);
   private final boolean success;
   @NotNull
   private final String rewardText;
   private final int streak;
   private final boolean milestone;
   @NotNull
   private final String bonusText;

   private DailyResult(boolean success, String rewardText, int streak, boolean milestone, String bonusText) {
      this.success = success;
      this.rewardText = rewardText;
      this.streak = streak;
      this.milestone = milestone;
      this.bonusText = bonusText;
   }

   public final boolean getSuccess() {
      return this.success;
   }

   @NotNull
   public final String getRewardText() {
      return this.rewardText;
   }

   public final int getStreak() {
      return this.streak;
   }

   public final boolean getMilestone() {
      return this.milestone;
   }

   @NotNull
   public final String getBonusText() {
      return this.bonusText;
   }

   // $VF: synthetic method
   public DailyResult(boolean success, String rewardText, int streak, boolean milestone, String bonusText, DefaultConstructorMarker $constructor_marker) {
      this(success, rewardText, streak, milestone, bonusText);
   }

   @Metadata(
      mv = {2, 2, 0},
      k = 1,
      xi = 48,
      d1 = "\u0000(\n\u0002\u0018\u0002\n\u0002\u0010\u0000\n\u0002\b\u0002\n\u0002\u0010\u000e\n\u0000\n\u0002\u0010\b\n\u0000\n\u0002\u0010\u000b\n\u0002\b\u0002\n\u0002\u0018\u0002\n\u0002\b\u0005\b\u0086\u0003\u0018\u00002\u00020\u0001B\t\b\u0002Â¢\u0006\u0004\b\u0002\u0010\u0003J-\u0010\f\u001a\u00020\u000b2\u0006\u0010\u0005\u001a\u00020\u00042\u0006\u0010\u0007\u001a\u00020\u00062\u0006\u0010\t\u001a\u00020\b2\u0006\u0010\n\u001a\u00020\u0004Â¢\u0006\u0004\b\f\u0010\rJ\u0015\u0010\u000e\u001a\u00020\u000b2\u0006\u0010\u0007\u001a\u00020\u0006Â¢\u0006\u0004\b\u000e\u0010\u000fÂ¨\u0006\u0010",
      d2 = {
            "Lcom/cobbleserverutils/DailyResult$Companion;",
            "",
            "<init>",
            "()V",
            "",
            "rewardText",
            "",
            "streak",
            "",
            "milestone",
            "bonusText",
            "Lcom/cobbleserverutils/DailyResult;",
            "ok",
            "(Ljava/lang/String;IZLjava/lang/String;)Lcom/cobbleserverutils/DailyResult;",
            "alreadyClaimed",
            "(I)Lcom/cobbleserverutils/DailyResult;",
            "GachaAndServerUtils"
      }
   )
   public static final class Companion {
      private Companion() {
      }

      @NotNull
      public final DailyResult ok(@NotNull String rewardText, int streak, boolean milestone, @NotNull String bonusText) {
         Intrinsics.checkNotNullParameter(rewardText, "rewardText");
         Intrinsics.checkNotNullParameter(bonusText, "bonusText");
         return new DailyResult(true, rewardText, streak, milestone, bonusText, null);
      }

      @NotNull
      public final DailyResult alreadyClaimed(int streak) {
         return new DailyResult(false, "", streak, false, "", null);
      }

      // $VF: synthetic method
      public Companion(DefaultConstructorMarker $constructor_marker) {
         this();
      }
   }
}
