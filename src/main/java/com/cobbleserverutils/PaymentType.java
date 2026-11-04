package com.cobbleserverutils;

import kotlin.Metadata;
import kotlin.enums.EnumEntries;
import kotlin.enums.EnumEntriesKt;
import org.jetbrains.annotations.NotNull;

public enum PaymentType {
   MONEY,
   WISH;

   // $VF: synthetic field
   private static final EnumEntries $ENTRIES = EnumEntriesKt.enumEntries(values());

   @NotNull
   public static EnumEntries<PaymentType> getEntries() {
      return $ENTRIES;
   }

   // $VF: synthetic method
   private static final PaymentType[] $values() {
      return new PaymentType[]{MONEY, WISH};
   }
}
