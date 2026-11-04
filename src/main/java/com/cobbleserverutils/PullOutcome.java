package com.cobbleserverutils;

import java.util.List;
import kotlin.Metadata;
import kotlin.collections.CollectionsKt;
import kotlin.jvm.internal.DefaultConstructorMarker;
import kotlin.jvm.internal.Intrinsics;
import org.jetbrains.annotations.NotNull;

public final class PullOutcome {
   @NotNull
   public static final PullOutcome.Companion Companion = new PullOutcome.Companion(null);
   private final boolean success;
   @NotNull
   private final String failureKey;
   @NotNull
   private final List<ResultEntry> results;

   private PullOutcome(boolean success, String failureKey, List<ResultEntry> results) {
      this.success = success;
      this.failureKey = failureKey;
      this.results = results;
   }

   public final boolean getSuccess() {
      return this.success;
   }

   @NotNull
   public final String getFailureKey() {
      return this.failureKey;
   }

   @NotNull
   public final List<ResultEntry> getResults() {
      return this.results;
   }

   // $VF: synthetic method
   public PullOutcome(boolean success, String failureKey, List results, DefaultConstructorMarker $constructor_marker) {
      this(success, failureKey, results);
   }

   @Metadata(
      mv = {2, 2, 0},
      k = 1,
      xi = 48,
      d1 = "\u0000&\n\u0002\u0018\u0002\n\u0002\u0010\u0000\n\u0002\b\u0002\n\u0002\u0010 \n\u0002\u0018\u0002\n\u0000\n\u0002\u0018\u0002\n\u0002\b\u0002\n\u0002\u0010\u000e\n\u0002\b\u0004\b\u0086\u0003\u0018\u00002\u00020\u0001B\t\b\u0002Â¢\u0006\u0004\b\u0002\u0010\u0003J\u001b\u0010\b\u001a\u00020\u00072\f\u0010\u0006\u001a\b\u0012\u0004\u0012\u00020\u00050\u0004Â¢\u0006\u0004\b\b\u0010\tJ\u0015\u0010\f\u001a\u00020\u00072\u0006\u0010\u000b\u001a\u00020\nÂ¢\u0006\u0004\b\f\u0010\rÂ¨\u0006\u000e",
      d2 = {
            "Lcom/cobbleserverutils/PullOutcome$Companion;",
            "",
            "<init>",
            "()V",
            "",
            "Lcom/cobbleserverutils/ResultEntry;",
            "results",
            "Lcom/cobbleserverutils/PullOutcome;",
            "ok",
            "(Ljava/util/List;)Lcom/cobbleserverutils/PullOutcome;",
            "",
            "key",
            "fail",
            "(Ljava/lang/String;)Lcom/cobbleserverutils/PullOutcome;",
            "GachaAndServerUtils"
      }
   )
   public static final class Companion {
      private Companion() {
      }

      @NotNull
      public final PullOutcome ok(@NotNull List<ResultEntry> results) {
         Intrinsics.checkNotNullParameter(results, "results");
         return new PullOutcome(true, "", results, null);
      }

      @NotNull
      public final PullOutcome fail(@NotNull String key) {
         Intrinsics.checkNotNullParameter(key, "key");
         return new PullOutcome(false, key, CollectionsKt.emptyList(), null);
      }

      // $VF: synthetic method
      public Companion(DefaultConstructorMarker $constructor_marker) {
         this();
      }
   }
}
