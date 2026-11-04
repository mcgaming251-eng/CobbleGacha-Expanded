package com.cobbleserverutils.quest;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

public final class QuestEditorLayout11 {
   public final int x;
   public final int y;
   public final int w;
   public final int h;
   public final int detailX;
   public final int detailW;
   public int bodyY;
   public final List<QuestEditorLayout11.Control> controls = new ArrayList<>();
   private static final int BLUE = -14139815;
   private static final int GREEN = -14395572;
   private static final int PURPLE = -12241064;
   private static final int RED = -10341053;
   public static String durationFilter = "ALL";

   public QuestEditorLayout11(int var1, int var2) {
      this.w = Math.min(940, var1 - 24);
      this.h = Math.min(640, var2 - 20);
      this.x = (var1 - this.w) / 2;
      this.y = (var2 - this.h) / 2;
      this.bodyY = this.y + 154;
      this.detailX = this.x + 284;
      this.detailW = this.w - 300;
   }

   private void add(String var1, String var2, int var3, int var4, int var5, boolean var6, int var7) {
      this.controls.add(new QuestEditorLayout11.Control(var1, var2, var3, var4, var5, 26, var6, var7));
   }

   public static QuestEditorLayout11 build(QuestView67.Editor var0, int var1, int var2, int var3, int var4, int var5, String var6, String var7, boolean var8) {
      QuestEditorLayout11 var9 = new QuestEditorLayout11(var4, var5);
      var9.bodyY = var9.y + 76;
      var9.add("CLOSE", "CLOSE", var9.x + var9.w - 116, var9.y + var9.h - 40, 100, true, -14139815);
      if (var0 == null) {
         return QuestWish52.layout(var9, var0, var1, var6);
      } else {
         List var10 = visible(var0);
         int var11 = var0.quests.size();
         int var12 = Math.max(1, (var10.size() + 4) / 5);
         var2 = Math.max(0, Math.min(var2, var12 - 1));
         var9.add("ADD", "+ NEW QUEST", var9.x + 24, var9.bodyY + 34, 236, var11 < 128, -14395572);

         for (int var13 = 0; var13 < 5; var13++) {
            var9.add(
               "DURATION:" + List.of("ALL", "DAILY", "WEEKLY", "MONTHLY", "EVENT").get(var13),
               List.of("ALL", "DAY", "WEEK", "MONTH", "EVENT").get(var13),
               var9.x + 24 + var13 * 48,
               var9.bodyY + 68,
               44,
               true,
               durationFilter.equals(List.of("ALL", "DAILY", "WEEKLY", "MONTHLY", "EVENT").get(var13)) ? -14395572 : -14139815
            );
         }

         for (int var25 = 0; var25 < 5 && var2 * 5 + var25 < var10.size(); var25++) {
            int var14 = (Integer)var10.get(var2 * 5 + var25);
            QuestDefinition67 var15 = var0.quests.get(var14);
            var9.controls
               .add(
                  new QuestEditorLayout11.Control(
                     "ROW:" + var14, var15.title, var9.x + 24, var9.bodyY + 104 + var25 * 56, 236, 48, true, QuestThemes14.base(var15.cycle)
                  )
               );
         }

         int var26 = var9.y + var9.h - 112;
         var9.add("TAB:GLOBAL", "SCHEDULE", var9.x + 24, var26 - 36, 112, true, var6.equals("GLOBAL") ? -12241064 : -14139815);
         var9.add("TAB:TOOLS", "REWARDS / RESET", var9.x + 144, var26 - 36, 116, true, var6.equals("TOOLS") ? -12241064 : -14139815);
         var9.add("PREV", "<", var9.x + 24, var26, 40, var2 > 0, -14139815);
         var9.add("NEXT", ">", var9.x + 220, var26, 40, var2 + 1 < var12, -14139815);
         var9.add("COPY", "DUPLICATE", var9.x + 24, var26 + 34, 112, !var10.isEmpty() && var11 < 128, -14139815);
         var9.add("DELETE", "DELETE", var9.x + 148, var26 + 34, 112, !var10.isEmpty(), -10341053);
         var9.add("SAVE", "SAVE ALL", var9.x + var9.w - 254, var9.y + var9.h - 40, 130, true, -14395572);
         int var27 = var9.detailX + 14;
         int var28 = var9.bodyY;
         if (var8) {
            int var29 = 0;

            for (String var33 : QuestCatalog12.CATEGORIES) {
               var9.add("CAT:" + var33, var33, var27 + var29 * 148, var28 + 38, 140, true, var33.equals(var7) ? -14395572 : -14139815);
               var29++;
            }

            int var31 = 0;

            for (int var34 = 0; var34 < QuestCatalog12.TEMPLATES.size(); var34++) {
               if (QuestCatalog12.TEMPLATES.get(var34).category().equals(var7)) {
                  QuestCatalog12.Template var36 = QuestCatalog12.TEMPLATES.get(var34);
                  var9.controls
                     .add(
                        new QuestEditorLayout11.Control(
                           "PICK:" + var34, var36.title(), var27 + var31 % 2 * 300, var28 + 94 + var31 / 2 * 82, 288, 70, true, -14139815
                        )
                     );
                  var31++;
               }
            }

            var9.add("PICK_CANCEL", "BACK", var27, var28 + 434, 112, true, -14139815);
            return QuestWish52.layout(var9, var0, var1, var6);
         } else {
            QuestDefinition67 var16 = var10.isEmpty() ? null : var0.quests.get(Math.max(0, Math.min(var1, var11 - 1)));
            if (var6.equals("TOOLS")) {
               var9.add("BUDGET", "MONTHLY REWARD BUDGET", var27, var28 + 94, 400, true, -14395572);
               var9.add("RESET_CLAIMS", "RESET REWARD CLAIMS", var27, var28 + 234, 400, true, -12241064);
               var9.add("RESET_ALL", "RESET ALL QUESTS + CLAIMS", var27, var28 + 360, 400, true, -10341053);
               return QuestWish52.layout(var9, var0, var1, var6);
            } else if (var6.equals("GLOBAL")) {
               var9.add("TAB:SCHEDULE", "BACK TO QUEST", var27 + 420, var28 + 8, 172, var16 != null, -14139815);
               var9.add("SYSTEM", "QUEST SYSTEM: " + (var0.enabled ? "ON" : "OFF"), var27, var28 + 68, 260, true, var0.enabled ? -14395572 : -10341053);
               var9.cycle(var0.daily, "DAILY", var27, var28 + 132, false);
               var9.cycle(var0.weekly, "WEEKLY", var27, var28 + 194, true);
               var9.cycle(var0.monthly, "MONTHLY", var27, var28 + 256, false);
               var9.add(
                  "EVENT:ON", "EVENT QUESTS: " + (var0.event.enabled ? "ON" : "OFF"), var27, var28 + 320, 190, true, var0.event.enabled ? -14395572 : -10341053
               );
               var9.add("EVENT:START", "START: " + date(var0.event.startsAtEpochMs), var27, var28 + 368, 286, true, -14139815);
               var9.add("EVENT:END", "END: " + date(var0.event.endsAtEpochMs), var27 + 300, var28 + 368, 286, true, -14139815);
               return QuestWish52.layout(var9, var0, var1, var6);
            } else {
               int var17 = 0;

               for (String var19 : List.of("OBJECTIVE", "FILTERS", "REWARDS", "SCHEDULE")) {
                  var9.add(
                     "TAB:" + var19,
                     var19.equals("SCHEDULE") ? "QUEST SCHEDULE" : var19,
                     var27 + var17 * 148,
                     var28 + 8,
                     140,
                     true,
                     var6.equals(var19) ? -14395572 : -14139815
                  );
                  var17++;
               }

               if (var6.equals("SCHEDULE") && var16 != null) {
                  var9.add("CYCLE", "DURATION: " + var16.cycle + " >", var27, var28 + 166, 286, true, QuestThemes14.base(var16.cycle));
                  var9.add("EDIT:WEIGHT", "SELECTION WEIGHT: " + var16.weight, var27, var28 + 254, 286, !var16.cycle.equals("EVENT"), -14139815);
                  var9.add("EDIT:ID", "INTERNAL ID: " + var16.id, var27, var28 + 352, var9.detailW - 28, true, -14139815);
                  var9.add("TAB:GLOBAL", "OPEN GLOBAL SCHEDULE", var27, var28 + 428, 286, true, -12241064);
                  return QuestWish52.layout(var9, var0, var1, var6);
               } else if (var16 == null) {
                  return QuestWish52.layout(var9, var0, var1, var6);
               } else {
                  if (var6.equals("OBJECTIVE")) {
                     var9.add("TYPE", "CHANGE OBJECTIVE", var27 + 346, var28 + 74, 246, true, -12241064);
                     var9.add("EDIT:TITLE", var16.title, var27, var28 + 148, var9.detailW - 28, true, -14139815);
                     var9.add("EDIT:DESCRIPTION", var16.description, var27, var28 + 218, var9.detailW - 28, true, -14139815);
                     var9.add("TARGET-", "-", var27, var28 + 296, 32, var16.target > 1, -14139815);
                     var9.add("EDIT:TARGET", "GOAL: " + var16.target, var27 + 42, var28 + 296, 190, true, -14139815);
                     var9.add("TARGET+", "+", var27 + 242, var28 + 296, 32, var16.target < 1000000, -14139815);
                     var9.add(
                        "ENABLED", var16.enabled ? "QUEST ENABLED" : "QUEST PAUSED", var27 + 346, var28 + 296, 246, true, var16.enabled ? -14395572 : -10341053
                     );
                     var9.add("TAB:REWARDS", "NEXT: SET REWARDS", var27, var28 + 406, 260, true, -14395572);
                  } else if (var6.equals("REWARDS")) {
                     var9.add("EDIT:RSTONE", "WISHSTONE: " + var16.rewardWishstone, var27 + 64, var28 + 94, 400, true, -14395572);
                     var9.add("EDIT:RWISH", "WISHES: " + var16.rewardWishes, var27 + 64, var28 + 158, 400, true, -14139815);
                     var9.add("EDIT:RLIGHT", "WISHLIGHT: " + var16.rewardWishlight, var27 + 64, var28 + 222, 400, true, -14139815);
                     var9.add("EDIT:RPRISM", "WISHPRISM: " + var16.rewardWishprism, var27 + 64, var28 + 286, 400, true, -12241064);
                     var9.add(
                        "EXTRA_REWARD",
                        var16.extraReward == null ? "+ ADD POKEMON / ITEM REWARD" : "EDIT: " + var16.extraReward.name,
                        var27,
                        var28 + 364,
                        430,
                        true,
                        -14395572
                     );
                     if (var16.extraReward != null) {
                        var9.add("REMOVE_REWARD", "REMOVE", var27 + 444, var28 + 364, 148, true, -10341053);
                     }
                  } else if (var6.equals("FILTERS") && QuestCatalog12.pokemonFilters(var16.type)) {
                     var3 = Math.max(0, Math.min(var3, Math.max(0, var16.conditions.size() - 4)));

                     for (int var32 = 0; var32 < 4 && var3 + var32 < var16.conditions.size(); var32++) {
                        int var35 = var3 + var32;
                        int var20 = var28 + 118 + var32 * 58;
                        QuestDefinition67.Condition var21 = var16.conditions.get(var35);
                        var9.add("KEY:" + var35, var21.key + " v", var27, var20, 112, true, -12241064);
                        boolean var22 = var21.key.equals("MIN_LEVEL") || var21.key.equals("MAX_LEVEL") || var21.key.equals("SHINY");
                        var9.add("OP:" + var35, var21.operator + (var22 ? "" : " v"), var27 + 120, var20, 104, !var22, -14139815);
                        var9.add(
                           "VALUE:" + var35,
                           var21.value.isBlank() ? "SELECT VALUE..." : var21.value + " v",
                           var27 + 232,
                           var20,
                           var9.detailW - 300,
                           true,
                           -14139815
                        );
                        var9.add("REMOVE:" + var35, "X", var9.detailX + var9.detailW - 42, var20, 28, true, -10341053);
                     }

                     var9.add("CONDITION", "+ ADD FILTER", var27, var28 + 390, 180, var16.conditions.size() < 16, -14395572);
                     var9.add("UP", "^", var27 + 202, var28 + 390, 40, var3 > 0, -14139815);
                     var9.add("DOWN", "V", var27 + 252, var28 + 390, 40, var3 + 4 < var16.conditions.size(), -14139815);
                  }

                  return QuestWish52.layout(var9, var0, var1, var6);
               }
            }
         }
      }
   }

   public static List<Integer> visible(QuestView67.Editor var0) {
      ArrayList var1 = new ArrayList();

      for (int var2 = 0; var2 < var0.quests.size(); var2++) {
         if (durationFilter.equals("ALL") || durationFilter.equals(var0.quests.get(var2).cycle)) {
            var1.add(var2);
         }
      }

      return var1;
   }

   public static String date(long var0) {
      return var0 <= 0L ? "SET UTC DATE" : Instant.ofEpochMilli(var0).toString().substring(0, 16);
   }

   private void cycle(QuestView67.Cycle var1, String var2, int var3, int var4, boolean var5) {
      this.add(var2 + ":ON", var2 + ": " + (var1.enabled ? "ON" : "OFF"), var3, var4, 100, true, var1.enabled ? QuestThemes14.base(var2) : -10341053);
      this.add(var2 + ":-", "-", var3 + 108, var4, 24, var1.questsPerCycle > 1, -14139815);
      this.add(var2 + ":COUNT", "SLOTS: " + var1.questsPerCycle, var3 + 140, var4, 76, true, -14139815);
      this.add(var2 + ":+", "+", var3 + 224, var4, 24, var1.questsPerCycle < 64, -14139815);
      this.add(var2 + ":HOUR", "UTC: " + var1.resetHourUtc + ":00", var3 + 256, var4, 96, true, -14139815);
      if (var5) {
         this.add(
            var2 + ":DAY",
            List.of("MON", "TUE", "WED", "THU", "FRI", "SAT", "SUN").get(Math.max(0, Math.min(6, var1.resetDay - 1))),
            var3 + 360,
            var4,
            60,
            true,
            -12241064
         );
      }
   }

   public static List<QuestEditorLayout11.Control> textControls(int var0, int var1) {
      int var2 = (var0 - 560) / 2;
      int var3 = (var1 - 156) / 2;
      return List.of(
         new QuestEditorLayout11.Control("APPLY", "APPLY", var2 + 306, var3 + 112, 110, 26, true, -14395572),
         new QuestEditorLayout11.Control("CANCEL", "CANCEL", var2 + 428, var3 + 112, 110, 26, true, -14139815)
      );
   }

   public record Control(String id, String label, int x, int y, int w, int h, boolean enabled, int color) {
      public boolean contains(double var1, double var3) {
         return var1 >= this.x && var1 < this.x + this.w && var3 >= this.y && var3 < this.y + this.h;
      }
   }
}
