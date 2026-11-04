package com.cobbleserverutils.quest;

import net.minecraft.client.gui.GuiGraphics;

public final class QuestJournal16 {
   public static void draw(GuiGraphics var0, int var1, int var2) {
      var0.fill(var1, var2 + 2, var1 + 22, var2 + 29, -16116701);
      var0.fill(var1 + 1, var2 + 1, var1 + 20, var2 + 27, -4813747);
      var0.fill(var1 + 3, var2 + 3, var1 + 19, var2 + 25, -860241);
      var0.fill(var1 + 1, var2 + 2, var1 + 5, var2 + 26, -11170927);
      var0.fill(var1 + 5, var2 + 3, var1 + 6, var2 + 25, -13279374);

      for (int var3 = 0; var3 < 3; var3++) {
         var0.fill(var1 + 8, var2 + 6 + var3 * 4, var1 + 16, var2 + 7 + var3 * 4, -5135492);
      }

      var0.fill(var1 + 8, var2 + 18, var1 + 10, var2 + 20, -13076388);
      var0.fill(var1 + 10, var2 + 20, var1 + 12, var2 + 22, -13076388);
      var0.fill(var1 + 12, var2 + 18, var1 + 14, var2 + 20, -13076388);
      var0.fill(var1 + 14, var2 + 16, var1 + 16, var2 + 18, -13076388);
      var0.fill(var1 + 15, var2 + 1, var1 + 18, var2 + 10, -2394508);
   }
}
