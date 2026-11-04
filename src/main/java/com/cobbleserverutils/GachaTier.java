package com.cobbleserverutils;

import java.util.List;
import kotlin.Metadata;
import kotlin.enums.EnumEntries;
import kotlin.enums.EnumEntriesKt;
import kotlin.jvm.internal.DefaultConstructorMarker;
import kotlin.jvm.internal.SourceDebugExtension;
import org.jetbrains.annotations.NotNull;

public enum GachaTier {
   COMUM("tier.cobbleserverutils.common", net.minecraft.ChatFormatting.GRAY, 11579568),
   RARO("tier.cobbleserverutils.rare", net.minecraft.ChatFormatting.AQUA, 5230816),
   EPICO("tier.cobbleserverutils.epic", net.minecraft.ChatFormatting.LIGHT_PURPLE, 13660400),
   ULTRA("tier.cobbleserverutils.ultra", net.minecraft.ChatFormatting.GOLD, 16763196),
   LENDARIO("tier.cobbleserverutils.legendary", net.minecraft.ChatFormatting.RED, 16733542);

   @NotNull
   public static final GachaTier.Companion Companion = new GachaTier.Companion(null);
   @NotNull
   private final String displayKey;
   @NotNull
   private final net.minecraft.ChatFormatting color;
   private final int rgb;
   // $VF: synthetic field
   private static final EnumEntries $ENTRIES = EnumEntriesKt.enumEntries(values());

   private GachaTier(String displayKey, net.minecraft.ChatFormatting color, int rgb) {
      this.displayKey = displayKey;
      this.color = color;
      this.rgb = rgb;
   }

   @NotNull
   public final String getDisplayKey() {
      return this.displayKey;
   }

   @NotNull
   public final net.minecraft.ChatFormatting getColor() {
      return this.color;
   }

   public final int getRgb() {
      return this.rgb;
   }

   @NotNull
   public static EnumEntries<GachaTier> getEntries() {
      return $ENTRIES;
   }

   // $VF: synthetic method
   private static final GachaTier[] $values() {
      return new GachaTier[]{COMUM, RARO, EPICO, ULTRA, LENDARIO};
   }

   @Metadata(
      mv = {2, 2, 0},
      k = 1,
      xi = 48,
      d1 = "\u0000\u001a\n\u0002\u0018\u0002\n\u0002\u0010\u0000\n\u0002\b\u0002\n\u0002\u0010\b\n\u0000\n\u0002\u0018\u0002\n\u0002\b\u0003\b\u0086\u0003\u0018\u00002\u00020\u0001B\t\b\u0002Â¢\u0006\u0004\b\u0002\u0010\u0003J\u0015\u0010\u0007\u001a\u00020\u00062\u0006\u0010\u0005\u001a\u00020\u0004Â¢\u0006\u0004\b\u0007\u0010\bÂ¨\u0006\t",
      d2 = {
            "Lcom/cobbleserverutils/GachaTier$Companion;",
            "",
            "<init>",
            "()V",
            "",
            "o",
            "Lcom/cobbleserverutils/GachaTier;",
            "byOrdinal",
            "(I)Lcom/cobbleserverutils/GachaTier;",
            "GachaAndServerUtils"
      }
   )
   @SourceDebugExtension(
      "SMAP\nGachaLogic.kt\nKotlin\n*S Kotlin\n*F\n+ 1 GachaLogic.kt\ncom/cobbleserverutils/GachaTier$Companion\n+ 2 fake.kt\nkotlin/jvm/internal/FakeKt\n*L\n1#1,283:1\n1#2:284\n*E\n"
   )
   public static final class Companion {
      private Companion() {
      }

      @NotNull
      public final GachaTier byOrdinal(int o) {
         List var2 = (List)GachaTier.getEntries();
         Object var10000;
         if (0 <= o ? o < var2.size() : false) {
            var10000 = var2.get(o);
         } else {
            int $i$a$_getOrElse_GachaTier$Companion$byOrdinal$1 = 0;
            var10000 = GachaTier.COMUM;
         }

         return (GachaTier)var10000;
      }

      // $VF: synthetic method
      public Companion(DefaultConstructorMarker $constructor_marker) {
         this();
      }
   }
}
