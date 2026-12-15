package com.cobbleserverutils.quest;

import java.util.List;
import net.minecraft.client.gui.GuiGraphics;

public final class QuestThemes14 {
   public static final List<String> KINDS = List.of("DAILY", "WEEKLY", "MONTHLY", "EVENT");

   public static int accent(String var0) {
      return switch (var0) {
         case "WEEKLY" -> -3694081;
         case "MONTHLY" -> -8990721;
         case "EVENT" -> -12686;
         default -> -8855636;
      };
   }

   /** The editor kit's colour for a quest group, matching the players' tabs. */
   public static com.cobbleserverutils.client.NeonSkin.Tone neon(String kind) {
      return switch (kind) {
         case "WEEKLY" -> com.cobbleserverutils.client.NeonSkin.Tone.VIOLET;
         case "MONTHLY" -> com.cobbleserverutils.client.NeonSkin.Tone.ICE;
         case "EVENT" -> com.cobbleserverutils.client.NeonSkin.Tone.GOLD;
         default -> com.cobbleserverutils.client.NeonSkin.Tone.MINT;
      };
   }

   public static int base(String var0) {
      return switch (var0) {
         case "WEEKLY" -> -13360312;
         case "MONTHLY" -> -15254698;
         case "EVENT" -> -11979997;
         default -> -14793669;
      };
   }

   public static String subtitle(String var0) {
      return switch (var0) {
         case "WEEKLY" -> "A WEEK OF DISCOVERY";
         case "MONTHLY" -> "A MONTH OF ADVENTURE";
         case "EVENT" -> "LIMITED-TIME ADVENTURES";
         default -> "A FRESH START EACH DAY";
      };
   }

   public static void banner(GuiGraphics var0, String var1, int var2, int var3, int var4, int var5) {
      int var6 = accent(var1);
      int var7 = base(var1);
      var0.fillGradient(var2, var3, var2 + var4, var3 + var5, var7, -15720912);
      var0.fill(var2, var3, var2 + var4, var3 + 2, var6);
      int var8 = var5 >= 34 ? 2 : 1;
      icon(var0, var1, var2 + var4 - 36, var3 + (var5 - 15 * var8) / 2, var8);

      for (int var9 = 0; var9 < 9; var9++) {
         int var10 = var2 + var4 / 2 + var9 * 37 % Math.max(1, var4 / 2 - 12);
         int var11 = var3 + 5 + var9 * 13 % Math.max(1, var5 - 10);
         int var12 = 100 + (int)(50.0 * (1.0 + Math.sin(System.nanoTime() / 1.0E9 * 1.5 + var9)));
         int var13 = var12 << 24 | var6 & 16777215;
         var0.fill(var10, var11, var10 + 2, var11 + 2, var13);
      }
   }

   public static void icon(GuiGraphics var0, String var1, int var2, int var3, int var4) {
      int var5 = -15655632;
      short var6 = -3383;
      int var7 = -1725370;

      String[] var8 = switch (var1) {
         case "EVENT" -> new String[]{
            " oo           ",
            " ohoggggggggo ",
            " ohogwwwwwwgo ",
            " ohogwrrrwgo  ",
            " ohogwrrwgo   ",
            " ohogwwwwgo   ",
            " ohogggggggo  ",
            " ohoooooooo   ",
            " oho          ",
            " oho          ",
            " oho          ",
            " oho          ",
            " ohhho        ",
            " oggggo       ",
            " oooooo       "
         };
         case "MONTHLY" -> new String[]{
            "     oooo     ",
            "   oobboo     ",
            "  obbboo      ",
            " obbbbo       ",
            " obbbbo   h   ",
            "obbbbbo  hhh  ",
            "obbbbbo   h   ",
            "obbbbbo       ",
            " obbbbbo      ",
            " obbbbbboo    ",
            "  obbbbbbbbo  ",
            "   oobbbbbo   ",
            "     oooo     "
         };
         case "WEEKLY" -> new String[]{
            "  h           ",
            " hhh          ",
            "  h.o         ",
            "     .        ",
            "      .   h   ",
            "       . hhh  ",
            "    o...o h   ",
            "   .     .    ",
            "  .       o   ",
            " h       .    ",
            "hhh     h     ",
            " h     hhh    ",
            "        h     "
         };
         default -> new String[]{
            "      h       ",
            "  h   h   h   ",
            "   h ooo h    ",
            "    obbbo     ",
            "   obhhhbo    ",
            "hh obhhhbo hh ",
            "   obbbbbo    ",
            "    ooooo     ",
            " ooooooooooo  ",
            "   bbbbbbb    ",
            "    bbbbb     ",
            "     bbb      ",
            "      b       "
         };
      };

      for (int var9 = 0; var9 < var8.length; var9++) {
         for (int var13 = 0; var13 < var8[var9].length(); var13++) {
            char var11 = var8[var9].charAt(var13);
            if (var11 != ' ') {
               int var12 = switch (var11) {
                  case '.' -> -8033871;
                  case 'g' -> var7;
                  case 'h' -> var6;
                  case 'o' -> var5;
                  case 'r' -> -1608330;
                  case 'w' -> -790821;
                  default -> accent(var1);
               };
               var0.fill(var2 + var13 * var4, var3 + var9 * var4, var2 + (var13 + 1) * var4, var3 + (var9 + 1) * var4, var12);
            }
         }
      }
   }
}
