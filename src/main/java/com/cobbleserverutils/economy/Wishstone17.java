package com.cobbleserverutils.economy;

import java.util.function.Consumer;

public final class Wishstone17 {
   public static final int RATE = 160;
   public static final long LIMIT = 1000000000L;

   public static long available(ShopModel67.Wallet var0) {
      return Math.max(0L, Math.min(var0.wishstone / 160L, 1000000000L - var0.wishes));
   }

   public static void convert(ShopModel67.Wallet var0, int var1, Consumer<ShopModel67.Wallet> var2) {
      if (var1 >= 1 && var1 <= 10000) {
         long var3 = var1 * 160L;
         if (var0.wishstone < var3) {
            throw new IllegalArgumentException("Not enough Wishstone. Each Wish costs 160.");
         } else if (var0.wishes > 1000000000L - var1) {
            throw new IllegalArgumentException("Wish bank balance limit reached.");
         } else {
            long var5 = var0.wishstone;
            long var7 = var0.wishes;

            try {
               var0.wishstone -= var3;
               var0.wishes += var1;
               var2.accept(var0);
            } catch (RuntimeException var10) {
               var0.wishstone = var5;
               var0.wishes = var7;
               throw var10;
            }
         }
      } else {
         throw new IllegalArgumentException("Convert between 1 and 10,000 Wishes at once.");
      }
   }
}
