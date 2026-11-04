package com.cobbleserverutils;

import kotlin.Metadata;
import kotlin.jvm.internal.DefaultConstructorMarker;
import kotlin.jvm.internal.Intrinsics;
import org.jetbrains.annotations.NotNull;

public final class HomePos {
   @NotNull
   private String dimension;
   private double x;
   private double y;
   private double z;
   private float yaw;
   private float pitch;

   public HomePos(@NotNull String dimension, double x, double y, double z, float yaw, float pitch) {
      Intrinsics.checkNotNullParameter(dimension, "dimension");
      this.dimension = dimension;
      this.x = x;
      this.y = y;
      this.z = z;
      this.yaw = yaw;
      this.pitch = pitch;
   }

   // $VF: synthetic method
   public HomePos(String var1, double var2, double var4, double var6, float var8, float var9, int var10, DefaultConstructorMarker var11) {
      this(((var10 & 1) != 0 ? "minecraft:overworld" : var1), ((var10 & 2) != 0 ? 0.0 : var2), ((var10 & 4) != 0 ? 0.0 : var4), ((var10 & 8) != 0 ? 0.0 : var6), ((var10 & 16) != 0 ? 0.0F : var8), ((var10 & 32) != 0 ? 0.0F : var9));
   }

   @NotNull
   public final String getDimension() {
      return this.dimension;
   }

   public final void setDimension(@NotNull String value) {
      Intrinsics.checkNotNullParameter(value, "value");
      this.dimension = value;
   }

   public final double getX() {
      return this.x;
   }

   public final void setX(double value) {
      this.x = value;
   }

   public final double getY() {
      return this.y;
   }

   public final void setY(double value) {
      this.y = value;
   }

   public final double getZ() {
      return this.z;
   }

   public final void setZ(double value) {
      this.z = value;
   }

   public final float getYaw() {
      return this.yaw;
   }

   public final void setYaw(float value) {
      this.yaw = value;
   }

   public final float getPitch() {
      return this.pitch;
   }

   public final void setPitch(float value) {
      this.pitch = value;
   }

   public HomePos() {
      this(null, 0.0, 0.0, 0.0, 0.0F, 0.0F, 63, null);
   }
}
