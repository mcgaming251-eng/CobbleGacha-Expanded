package com.cobbleserverutils.quest;

import com.cobbleserverutils.client.NeonSkin.Tone;
import java.time.Instant;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;

/** Where everything in the quest workshop sits; drawing and clicking both read it. */
public final class QuestEditorLayout11 {
   /** Quests on one page of the list, and filters shown at once. */
   public static final int ROWS = 8, FILTERS = 6;
   private static final List<String> DURATIONS = List.of("ALL", "DAILY", "WEEKLY", "MONTHLY", "EVENT");
   private static final List<String> MODES = List.of("", "ITEM", "COBBLEMON", "WAIFU", "MIXED");
   private static final List<String> TABS = List.of("OBJECTIVE", "GLOBAL", "TOOLS");
   private static final int LIST = 264;
   public static String durationFilter = "ALL";

   public final int x, y, w, h;
   /** The right-hand page: its left edge and width inside the frame, and its top. */
   public final int left, inner, top;
   public final List<Control> controls = new ArrayList<>();

   private QuestEditorLayout11(int width, int height, boolean wide) {
      w = Math.min(940, width - 24);
      h = Math.min(640, height - 20);
      x = (width - w) / 2;
      y = (height - h) / 2;
      top = y + 56;
      left = x + (wide ? 40 : LIST + 40);
      inner = x + w - 32 - left;
   }

   int bottom() { return y + h - 54; }
   int listX() { return x + 16; }
   int listW() { return LIST; }

   private void add(String id, String label, int x, int y, int w, boolean enabled, Tone tone) { add(id, label, x, y, w, 26, enabled, tone, false); }
   private void add(String id, String label, int x, int y, int w, int h, boolean enabled, Tone tone, boolean chosen) {
      controls.add(new Control(id, label, x, y, w, h, enabled, tone, chosen));
   }

   static boolean wide(String tab) { return tab.equals("GLOBAL") || tab.equals("TOOLS"); }

   public static QuestEditorLayout11 build(QuestView67.Editor draft, int selected, int page, int firstFilter, int width, int height, String tab, String category, boolean picking) {
      var l = new QuestEditorLayout11(width, height, wide(tab) && !picking);
      int foot = l.y + l.h - 42;
      l.add("CLOSE", "Close", l.x + l.w - 116, foot, 100, true, Tone.RED);
      if (draft == null) return l;
      l.add("SAVE", "Save all", l.x + l.w - 244, foot, 120, true, Tone.MINT);
      String[] names = {"Quests", "Timetable", "Budget and resets"};
      int[] widths = {100, 110, 150};
      int at = l.x + l.w - 16 - 100 - 110 - 150 - 12;
      for (int i = 0; i < 3; i++) {
         boolean here = i == 0 ? picking || !wide(tab) : !picking && tab.equals(TABS.get(i));
         l.add("TAB:" + TABS.get(i), names[i], at, l.y + 14, widths[i], 26, true, here ? Tone.MINT : Tone.ICE, here);
         at += widths[i] + 6;
      }
      if (!picking && tab.equals("GLOBAL")) l.timetable(draft);
      else if (!picking && tab.equals("TOOLS")) l.tools(draft);
      else {
         l.list(draft, selected, page);
         QuestDefinition67 quest = visible(draft).contains(selected) ? draft.quests.get(selected) : null;
         if (picking) l.picker(category);
         else if (quest != null && tab.equals("FILTERS")) l.filters(quest, firstFilter);
         else if (quest != null) l.quest(quest, draft.quests.size());
      }
      return l;
   }

   private void list(QuestView67.Editor draft, int selected, int page) {
      var shown = visible(draft);
      int lx = listX() + 12, lw = LIST - 24, pages = pages(draft);
      page = Math.max(0, Math.min(page, pages - 1));
      add("ADD", "+ New quest", lx, top + 12, lw - 100, draft.quests.size() < QuestCatalog12.MOST, Tone.MINT);
      add("SCOPE", QuestCatalog12.allModes ? "All modes" : "This mode", lx + lw - 94, top + 12, 94, true, QuestCatalog12.allModes ? Tone.GOLD : Tone.ICE);
      String[] names = {"All", "Day", "Week", "Month", "Event"};
      for (int i = 0; i < 5; i++) {
         boolean here = durationFilter.equals(DURATIONS.get(i));
         add("DURATION:" + DURATIONS.get(i), names[i], lx + i * 49, top + 44, 44, 22, true, here ? Tone.MINT : Tone.ICE, here);
      }
      for (int i = 0; i < ROWS && page * ROWS + i < shown.size(); i++) {
         int index = shown.get(page * ROWS + i);
         add("ROW:" + index, "", lx, top + 74 + i * 48, lw, 44, true, QuestThemes14.neon(draft.quests.get(index).cycle), index == selected);
      }
      if (pages > 1) {
         add("PREV", "<", lx, bottom() - 34, 40, page > 0, Tone.ICE);
         add("NEXT", ">", lx + lw - 40, bottom() - 34, 40, page + 1 < pages, Tone.ICE);
      }
   }

   /** One page with everything about a quest, from what players do to where it shows. */
   private void quest(QuestDefinition67 quest, int count) {
      int end = left + inner;
      add("ENABLED", quest.enabled ? "Switched on" : "Paused", end - 112, top + 18, 112, true, quest.enabled ? Tone.MINT : Tone.RED);

      int y = top + 88;
      add("TYPE", "", left, y, 230, 28, true, Tone.ICE, false);
      add("TARGET-", "-", left + 242, y, 28, 28, quest.target > 1, Tone.ICE, false);
      add("EDIT:TARGET", String.valueOf(quest.target), left + 274, y, 92, 28, true, Tone.ICE, false);
      add("TARGET+", "+", left + 370, y, 28, 28, quest.target < 1000000, Tone.ICE, false);
      int filters = quest.conditions.size();
      boolean can = !QuestFilters.keys(quest.type).isEmpty();
      add("TAB:FILTERS", !can ? "Everything counts" : filters == 0 ? "Everything counts >" : filters == 1 ? "1 filter >" : filters + " filters >",
         left + 410, y, inner - 410, 28, can, filters > 0 ? Tone.GOLD : Tone.ICE, false);

      y = top + 144;
      add("EDIT:TITLE", "", left, y, 200, true, Tone.ICE);
      add("EDIT:DESCRIPTION", "", left + 208, y, inner - 208, true, Tone.ICE);

      y = top + 198;
      int box = (inner - 24) / 4;
      String[] rewards = {"RSTONE", "RWISH", "RLIGHT", "RPRISM"};
      for (int i = 0; i < 4; i++) add("EDIT:" + rewards[i], "", left + i * (box + 8), y, box, 36, true, Tone.ICE, false);
      add("EXTRA_REWARD", quest.extraReward == null ? (QuestCatalog12.pokemonObjectives ? "+ Add an item or Pokemon" : "+ Add an item") : quest.extraReward.quantity + "x " + quest.extraReward.name,
         left, y + 42, 260, true, quest.extraReward == null ? Tone.ICE : Tone.VIOLET);
      if (quest.extraReward != null) add("REMOVE_REWARD", "Remove", left + 268, y + 42, 80, true, Tone.RED);
      if (quest.rewardWishes > 0 && !com.cobbleserverutils.client.WishClient27.regularOnly()) add("REWARD_WISH_TYPE", "", end - 190, y + 42, 190, true, Tone.ICE);

      y = top + 294;
      String[] cycles = {"Daily", "Weekly", "Monthly", "Event"};
      for (int i = 0; i < 4; i++) {
         String cycle = DURATIONS.get(i + 1);
         boolean here = cycle.equals(quest.cycle);
         add("CYCLE:" + cycle, cycles[i], left + i * 88, y, 82, 26, true, here ? QuestThemes14.neon(cycle) : Tone.ICE, here);
      }
      if (!quest.cycle.equals("EVENT")) add("EDIT:WEIGHT", "Chance to be picked: " + quest.weight, end - 200, y, 200, true, Tone.ICE);

      y = top + 348;
      int step = (inner + 6) / 5;
      String mode = quest.mode == null ? "" : quest.mode;
      for (int i = 0; i < 5; i++) {
         boolean here = MODES.get(i).equals(mode);
         add("MODE:" + MODES.get(i), modeName(MODES.get(i)), left + i * step, y, step - 6, 26, true, here ? Tone.MINT : Tone.ICE, here);
      }

      y = bottom() - 38;
      add("COPY", "Duplicate", left, y, 110, count < QuestCatalog12.MOST, Tone.VIOLET);
      add("DELETE", "Delete", left + 118, y, 110, true, Tone.RED);
      add("EDIT:ID", quest.id, end - 340, y, 340, true, Tone.ICE);
   }

   private void filters(QuestDefinition67 quest, int first) {
      first = Math.max(0, Math.min(first, Math.max(0, quest.conditions.size() - FILTERS)));
      for (int i = 0; i < FILTERS && first + i < quest.conditions.size(); i++) {
         int index = first + i, y = top + 148 + i * 36;
         var condition = quest.conditions.get(index);
         boolean free = QuestFilters.operator(condition.key).isEmpty(), blank = condition.value.isBlank();
         add("KEY:" + index, QuestFilterLists.name(condition.key), left, y, 130, true, Tone.VIOLET);
         add("OP:" + index, QuestFilterLists.operator(condition.operator), left + 138, y, 90, free, Tone.ICE);
         add("VALUE:" + index, blank ? "Choose..." : condition.value, left + 236, y, inner - 236 - 38, true, blank ? Tone.GOLD : Tone.ICE);
         add("REMOVE:" + index, "X", left + inner - 30, y, 30, true, Tone.RED);
      }
      int y = top + 148 + FILTERS * 36 + 8;
      add("CONDITION", "+ Add a filter", left, y, 160, quest.conditions.size() < 16, Tone.MINT);
      if (quest.conditions.size() > FILTERS) {
         add("UP", "^", left + 172, y, 40, first > 0, Tone.ICE);
         add("DOWN", "v", left + 218, y, 40, first + FILTERS < quest.conditions.size(), Tone.ICE);
      }
      add("TAB:OBJECTIVE", "< Back to the quest", left, bottom() - 38, 180, true, Tone.ICE);
   }

   private void picker(String category) {
      String chosen = QuestCatalog12.offered(category) ? category : "ADVENTURE";
      var offered = QuestCatalog12.CATEGORIES.stream().filter(QuestCatalog12::offered).toList();
      int step = (inner + 6) / offered.size(), at = 0;
      for (String name : offered) {
         boolean here = name.equals(chosen);
         add("CAT:" + name, name.charAt(0) + name.substring(1).toLowerCase(Locale.ROOT), left + at++ * step, top + 44, step - 6, 28, true, here ? Tone.MINT : Tone.ICE, here);
      }
      int card = (inner - 10) / 2, i = 0;
      for (int t = 0; t < QuestCatalog12.TEMPLATES.size(); t++) {
         var template = QuestCatalog12.TEMPLATES.get(t);
         if (!template.category().equals(chosen) || !QuestCatalog12.offered(template)) continue;
         add("PICK:" + t, "", left + i % 2 * (card + 10), top + 86 + i / 2 * 72, card, 64, true, Tone.ICE, false);
         i++;
      }
      add("PICK_CANCEL", "< Back", left, bottom() - 38, 112, true, Tone.ICE);
   }

   static int timeRow(int index) { return 102 + index * 70; }

   private void timetable(QuestView67.Editor draft) {
      add("SYSTEM", draft.enabled ? "Quests are on" : "Quests are off", left + inner - 150, top + 18, 150, true, draft.enabled ? Tone.MINT : Tone.RED);
      var cycles = List.of(draft.daily, draft.weekly, draft.monthly);
      for (int i = 0; i < 3; i++) {
         var cycle = cycles.get(i);
         String id = DURATIONS.get(i + 1);
         int y = top + timeRow(i) + 8;
         add(id + ":ON", cycle.enabled ? "On" : "Off", left + 270, y, 70, true, cycle.enabled ? Tone.MINT : Tone.RED);
         add(id + ":-", "-", left + 362, y, 28, cycle.questsPerCycle > 1, Tone.ICE);
         add(id + ":COUNT", cycle.questsPerCycle + (cycle.questsPerCycle == 1 ? " quest" : " quests"), left + 394, y, 92, true, Tone.ICE);
         add(id + ":+", "+", left + 490, y, 28, cycle.questsPerCycle < 64, Tone.ICE);
         if (i == 1) add(id + ":DAY", List.of("Monday", "Tuesday", "Wednesday", "Thursday", "Friday", "Saturday", "Sunday").get(Math.max(0, Math.min(6, cycle.resetDay - 1))),
            left + inner - 236, y, 108, true, Tone.VIOLET);
         add(id + ":HOUR", String.format(Locale.ROOT, "%02d:00 UTC", cycle.resetHourUtc), left + inner - 120, y, 120, true, Tone.ICE);
      }
      int y = top + timeRow(3) + 8;
      add("EVENT:ON", draft.event.enabled ? "On" : "Off", left + 270, y, 70, true, draft.event.enabled ? Tone.MINT : Tone.RED);
      add("EVENT:START", draft.event.startsAtEpochMs <= 0 ? "Set the start" : "From " + date(draft.event.startsAtEpochMs).replace('T', ' '), left + 362, y, 236, true, Tone.ICE);
      add("EVENT:END", draft.event.endsAtEpochMs <= 0 ? "Set the end" : "To " + date(draft.event.endsAtEpochMs).replace('T', ' '), left + inner - 236, y, 236, true, Tone.ICE);
   }

   static int toolRow(int index) { return 66 + index * 92; }

   private void tools(QuestView67.Editor draft) {
      int at = left + inner - 220, missing = missing(draft).size();
      add("BUDGET", "Set the budget", at, top + toolRow(0) + 28, 220, true, Tone.MINT);
      add("RESTORE", missing == 0 ? "Nothing is missing" : "Add " + missing + (missing == 1 ? " quest" : " quests"), at, top + toolRow(1) + 28, 220, missing > 0, Tone.MINT);
      add("RESET_CLAIMS", "Reset reward claims", at, top + toolRow(2) + 28, 220, true, Tone.RED);
      add("RESET_ALL", "Start all quests over", at, top + toolRow(3) + 28, 220, true, Tone.RED);
   }

   /** Quests of this mode's preset that were deleted here. */
   static List<QuestDefinition67> missing(QuestView67.Editor draft) {
      if (QuestCatalog12.editorMode.isEmpty()) return List.of();
      var known = new HashSet<String>();
      for (var quest : draft.quests) known.add(quest.id);
      return QuestStarterPack17.quests(QuestCatalog12.editorMode).stream().filter(quest -> !known.contains(quest.id))
         .limit(Math.max(0, QuestCatalog12.MOST - draft.quests.size())).toList();
   }

   static String modeName(String mode) {
      return mode == null || mode.isEmpty() ? "Every mode" : mode.charAt(0) + mode.substring(1).toLowerCase(Locale.ROOT);
   }

   public static int pages(QuestView67.Editor draft) { return Math.max(1, (visible(draft).size() + ROWS - 1) / ROWS); }

   public static List<Integer> visible(QuestView67.Editor draft) {
      var found = new ArrayList<Integer>();
      for (int i = 0; i < draft.quests.size(); i++) {
         var quest = draft.quests.get(i);
         if ((durationFilter.equals("ALL") || durationFilter.equals(quest.cycle)) && QuestCatalog12.shown(quest)) found.add(i);
      }
      return found;
   }

   public static String date(long time) { return time <= 0 ? "SET UTC DATE" : Instant.ofEpochMilli(time).toString().substring(0, 16); }

   public static List<Control> textControls(int width, int height) {
      int x = (width - 560) / 2, y = (height - 156) / 2;
      return List.of(new Control("APPLY", "Apply", x + 306, y + 112, 110, 26, true, Tone.MINT, false),
         new Control("CANCEL", "Cancel", x + 428, y + 112, 110, 26, true, Tone.RED, false));
   }

   public record Control(String id, String label, int x, int y, int w, int h, boolean enabled, Tone tone, boolean chosen) {
      public boolean contains(double px, double py) { return px >= x && px < x + w && py >= y && py < y + h; }
   }
}
