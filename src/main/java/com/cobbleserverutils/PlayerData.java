package com.cobbleserverutils;

import java.util.ArrayList;
import java.util.List;
import kotlin.Metadata;
import kotlin.jvm.internal.Intrinsics;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

public final class PlayerData {
   public java.util.Map<String,int[]> wishPity28 = new java.util.HashMap<>();
   public java.util.Map<String,java.util.List<GachaEntry>> wishHistory28 = new java.util.HashMap<>();
   public java.util.Map<String,Long> wishPulls28 = new java.util.HashMap<>();
   /** Lifetime counts per wish: legendary, ultra, shiny, and the pull number of the last legendary (0 for none yet). */
   public java.util.Map<String,long[]> wishTally28;
   @Nullable
   private HomePos home;
   private long rtpLastUseMillis;
   private long gachaLastUseMillis;
   @NotNull
   private String dailyLastClaim = "";
   private int dailyStreak;
   private int pitySinceEpic;
   private int pitySinceUltra;
   private int pitySinceLegendary;
   private long totalPulls;
   private long totalCommon;
   private long totalRare;
   private long totalEpic;
   private long totalUltra;
   private long totalLegendary;
   @NotNull
   private List<GachaEntry> history = new ArrayList<>();

   @Nullable
   public final HomePos getHome() {
      return this.home;
   }

   public final void setHome(@Nullable HomePos value) {
      this.home = value;
   }

   public final long getRtpLastUseMillis() {
      return this.rtpLastUseMillis;
   }

   public final void setRtpLastUseMillis(long value) {
      this.rtpLastUseMillis = value;
   }

   public final long getGachaLastUseMillis() {
      return this.gachaLastUseMillis;
   }

   public final void setGachaLastUseMillis(long value) {
      this.gachaLastUseMillis = value;
   }

   @NotNull
   public final String getDailyLastClaim() {
      return this.dailyLastClaim;
   }

   public final void setDailyLastClaim(@NotNull String value) {
      Intrinsics.checkNotNullParameter(value, "value");
      this.dailyLastClaim = value;
   }

   public final int getDailyStreak() {
      return this.dailyStreak;
   }

   public final void setDailyStreak(int value) {
      this.dailyStreak = value;
   }

   public final int getPitySinceEpic() {
      return this.pitySinceEpic;
   }

   public final void setPitySinceEpic(int value) {
      this.pitySinceEpic = value;
   }

   public final int getPitySinceUltra() {
      return this.pitySinceUltra;
   }

   public final void setPitySinceUltra(int value) {
      this.pitySinceUltra = value;
   }

   public final int getPitySinceLegendary() {
      return this.pitySinceLegendary;
   }

   public final void setPitySinceLegendary(int value) {
      this.pitySinceLegendary = value;
   }

   public final long getTotalPulls() {
      return this.totalPulls;
   }

   public final void setTotalPulls(long value) {
      this.totalPulls = value;
   }

   public final long getTotalCommon() {
      return this.totalCommon;
   }

   public final void setTotalCommon(long value) {
      this.totalCommon = value;
   }

   public final long getTotalRare() {
      return this.totalRare;
   }

   public final void setTotalRare(long value) {
      this.totalRare = value;
   }

   public final long getTotalEpic() {
      return this.totalEpic;
   }

   public final void setTotalEpic(long value) {
      this.totalEpic = value;
   }

   public final long getTotalUltra() {
      return this.totalUltra;
   }

   public final void setTotalUltra(long value) {
      this.totalUltra = value;
   }

   public final long getTotalLegendary() {
      return this.totalLegendary;
   }

   public final void setTotalLegendary(long value) {
      this.totalLegendary = value;
   }

   @NotNull
   public final List<GachaEntry> getHistory() {
      return this.history;
   }

   public final void setHistory(@NotNull List<GachaEntry> value) {
      Intrinsics.checkNotNullParameter(value, "value");
      this.history = value;
   }
}
