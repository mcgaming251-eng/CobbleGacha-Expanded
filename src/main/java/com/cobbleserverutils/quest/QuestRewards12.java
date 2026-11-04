package com.cobbleserverutils.quest;

import com.cobbleserverutils.economy.ShopModel67;
import java.util.HashSet;
import java.util.function.Consumer;

public final class QuestRewards12 {
   public static boolean claim(ShopModel67.Wallet var0, String var1, int var2, int var3, int var4, Consumer<ShopModel67.Wallet> var5) {
      return claim(var0, var1, var2, var3, var4, 0, var5);
   }

   public static boolean claim(ShopModel67.Wallet var0, String var1, int var2, int var3, int var4, int var5, Consumer<ShopModel67.Wallet> var6) {
      if (var0.questReceipts == null) {
         var0.questReceipts = new HashSet<>();
      }

      if (var0.questReceipts.contains(var1)) {
         return false;
      } else if (var5 >= 0 && var5 <= 10000 && var2 >= 0 && var3 >= 0 && var4 >= 0 && var2 <= 10000 && var3 <= 10000 && var4 <= 10000) {
         long var7 = var0.wishes;
         long var9 = var0.wishlight;
         long var11 = var0.wishprism;
         long var13 = var0.wishstone;
         long var15 = var7 + var2;
         long var17 = var9 + var3;
         long var19 = var11 + var4;
         if (var13 + var5 <= 1000000000L && var15 <= 1000000000L && var17 <= 1000000000L && var19 <= 1000000000L) {
            try {
               var0.wishstone = var13 + var5;
               var0.wishes = var15;
               var0.wishlight = var17;
               var0.wishprism = var19;
               var0.questReceipts.add(var1);
               var6.accept(var0);
               return true;
            } catch (RuntimeException var22) {
               var0.wishstone = var13;
               var0.wishes = var7;
               var0.wishlight = var9;
               var0.wishprism = var11;
               var0.questReceipts.remove(var1);
               throw var22;
            }
         } else {
            throw new IllegalArgumentException("Bank balance limit");
         }
      } else {
         throw new IllegalArgumentException("Invalid reward");
      }
   }
}
