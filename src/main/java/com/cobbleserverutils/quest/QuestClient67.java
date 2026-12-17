package com.cobbleserverutils.quest;

import com.cobbleserverutils.banner.BannerEditorHooks;
import com.cobbleserverutils.banner.PreviewCompatHooks;
import com.cobbleserverutils.client.BannerToolbarBridge26;
import com.cobbleserverutils.client.CelestialKit;
import com.cobbleserverutils.client.EditorSkin43;
import com.cobbleserverutils.client.NeonSkin;
import com.cobbleserverutils.client.MenuEffects;
import com.cobbleserverutils.client.QuestWishClient52;
import com.cobbleserverutils.economy.ShopModel67;
import com.cobbleserverutils.economy.ShopScreen67;
import com.google.gson.Gson;
import com.mojang.blaze3d.vertex.PoseStack;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Base64;
import java.util.Deque;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import com.cobbleserverutils.platform.loader.ClientModInitializer;
import com.cobbleserverutils.platform.client.networking.v1.ClientPlayNetworking;
import com.cobbleserverutils.platform.client.rendering.v1.HudRenderCallback;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

public final class QuestClient67 implements ClientModInitializer {
   private static boolean modalOpen;
   private static boolean modalEditor;
   private static QuestView67.State state = placeholder();
   private static boolean stateReceived;
   private static QuestView67.Editor editorDraft;
   private static int selectedQuest;
   private static int questPage;
   private static int conditionOffset;
   private static String editorTab = "OBJECTIVE";
   private static String pickerCategory = "COLLECTION";
   private static boolean typePicker;
   private static boolean pickerNew;
   private static int playerPage;
   private static String filterMenu = "";
   private static String filterQuery = "";
   private static int filterIndex;
   private static int filterPage;
   private static int filterX;
   private static int filterY;
   private static List<String> filterOptions = List.of();
   private static String playerTab = "DAILY";
   private static String editField = "";
   private static String editBuffer = "";
   private static String editorNotice = "";
   private static String savedDraft = "";
   private static String resetArmed = "";
   private static boolean closeArmed;
   private static boolean deleteArmed;
   private static boolean selectAll;
   private static boolean saving;
   private static int cursor;
   private static long saveStarted;
   private static long openedAt;
   private static final Deque<QuestClient67.ProgressToast> PROGRESS_TOASTS = new ArrayDeque<>();
   private static QuestClient67.ProgressToast activeToast;
   private static long activeToastStarted;
   private static QuestClient67.RewardHover rewardHover;

   private static String draftJson() {
      return editorDraft == null ? "" : QuestTestService67.JSON.toJson(editorDraft);
   }

   private static boolean dirty() {
      return !draftJson().equals(savedDraft);
   }

   public void onInitializeClient() {
      QuestAvailability.refresh();
      ClientPlayNetworking.registerGlobalReceiver(QuestState67.TYPE, (var0, var1) -> var1.client().execute(() -> {
         try {
            QuestView67.State var1x = (QuestView67.State)QuestTestService67.JSON.fromJson(var0.json(), QuestView67.State.class);
            if (var1x != null) {
               normalizeState(var1x);
               if (stateReceived) {
                  enqueueProgressChanges(state, var1x);
               }

               if (var1x.editor != null && editorDraft != null && !"SAVED TO SERVER".equals(var1x.editorMessage)) {
                  editorDraft.resetToken = var1x.editor.resetToken;

                  try {
                     QuestView67.Editor var2 = (QuestView67.Editor)QuestTestService67.JSON.fromJson(savedDraft, QuestView67.Editor.class);
                     if (var2 != null) {
                        var2.resetToken = var1x.editor.resetToken;
                        savedDraft = QuestTestService67.JSON.toJson(var2);
                     }
                  } catch (Exception var3) {
                  }
               }

               state = var1x;
               stateReceived = true;
               if (modalEditor && var1x.editorMessage != null && !var1x.editorMessage.isBlank()) {
                  saving = false;
                  editorNotice = var1x.editorMessage;
               }

               if (var1x.editor != null && modalEditor && (editorDraft == null || "SAVED TO SERVER".equals(var1x.editorMessage))) {
                  editorDraft = copyEditor(var1x.editor);
                  savedDraft = draftJson();
                  closeArmed = false;
                  selectedQuest = Math.max(0, Math.min(selectedQuest, editorDraft.quests.size() - 1));
                  showSelected();
               }
            }
         } catch (Throwable var4) {
            System.err.println("[CobbleGacha] Could not decode quest state: " + var4);
         }
      }));
      HudRenderCallback.EVENT.register((HudRenderCallback)(var0, var1) -> renderProgressToast(var0));
   }

   private static void normalizeState(QuestView67.State var0) {
      if (var0.daily == null) {
         var0.daily = new ArrayList<>();
      }

      if (var0.weekly == null) {
         var0.weekly = new ArrayList<>();
      }

      if (var0.monthly == null) {
         var0.monthly = new ArrayList<>();
      }

      if (var0.event == null) {
         var0.event = new ArrayList<>();
      }
   }

   private static void enqueueProgressChanges(QuestView67.State var0, QuestView67.State var1) {
      HashMap var2 = new HashMap();
      if (var0 != null) {
         if (var0.daily != null) {
            for (QuestView67.Quest var4 : var0.daily) {
               if (var4 != null) {
                  var2.put(var4.id, var4);
               }
            }
         }

         if (var0.weekly != null) {
            for (QuestView67.Quest var12 : var0.weekly) {
               if (var12 != null) {
                  var2.put(var12.id, var12);
               }
            }
         }

         if (var0.monthly != null) {
            for (QuestView67.Quest var13 : var0.monthly) {
               if (var13 != null) {
                  var2.put(var13.id, var13);
               }
            }
         }

         if (var0.event != null) {
            for (QuestView67.Quest var14 : var0.event) {
               if (var14 != null) {
                  var2.put(var14.id, var14);
               }
            }
         }
      }

      if (var1 != null) {
         if (var1.daily != null) {
            for (QuestView67.Quest var15 : var1.daily) {
               enqueueIfAdvanced((QuestView67.Quest)var2.get(var15 == null ? "" : var15.id), var15);
            }
         }

         if (var1.weekly != null) {
            for (QuestView67.Quest var16 : var1.weekly) {
               enqueueIfAdvanced((QuestView67.Quest)var2.get(var16 == null ? "" : var16.id), var16);
            }
         }

         if (var1.monthly != null) {
            for (QuestView67.Quest var17 : var1.monthly) {
               enqueueIfAdvanced((QuestView67.Quest)var2.get(var17 == null ? "" : var17.id), var17);
            }
         }

         if (var1.event != null) {
            for (QuestView67.Quest var18 : var1.event) {
               enqueueIfAdvanced((QuestView67.Quest)var2.get(var18 == null ? "" : var18.id), var18);
            }
         }
      }
   }

   private static void enqueueIfAdvanced(QuestView67.Quest var0, QuestView67.Quest var1) {
      // A quest that was not on the board before has not moved; the gacha mode or the day changed.
      if (var0 != null && var1 != null && var1.target > 0) {
         int var2 = var0.progress;
         int var3 = Math.max(0, var1.progress);
         if (var3 > var2) {
            if (shouldShowProgressToast(var2, var3, var1.target)) {
               PROGRESS_TOASTS.addLast(new QuestClient67.ProgressToast(safe(var1.cycle), safe(var1.title), var3, Math.max(1, var1.target), var1.complete));
            }
         }
      }
   }

   static boolean shouldShowProgressToast(int var0, int var1, int var2) {
      if (var2 > 0 && var1 > var0) {
         if (var2 <= 10) {
            return true;
         } else {
            int var3 = -1;

            for (int var4 = 1; var4 <= 4; var4++) {
               int var5 = (int)Math.round(var2 * (var4 / 4.0));
               var5 = Math.max(1, Math.min(var2, var5));
               if (var5 != var3) {
                  var3 = var5;
                  if (var0 < var5 && var1 >= var5) {
                     return true;
                  }
               }
            }

            return false;
         }
      } else {
         return false;
      }
   }

   private static void renderProgressToast(GuiGraphics var0) {
      long var1 = System.currentTimeMillis();
      if (activeToast == null) {
         activeToast = PROGRESS_TOASTS.pollFirst();
         activeToastStarted = var1;
      }

      if (activeToast != null) {
         if (var1 - activeToastStarted >= 3200L) {
            activeToast = PROGRESS_TOASTS.pollFirst();
            activeToastStarted = var1;
            if (activeToast == null) {
               return;
            }
         }

         Minecraft var3 = Minecraft.getInstance();
         if (var3 != null && var3.getWindow() != null) {
            int var4 = var3.getWindow().getGuiScaledWidth();
            if (var4 > 0) {
               long var5 = var1 - activeToastStarted;
               double var7 = Math.min(1.0, var5 / 180.0);
               double var9 = var5 > 2880L ? Math.max(0.0, (3200L - var5) / 320.0) : 1.0;
               double var11 = Math.min(var7, var9);
               int var13 = Math.min(300, Math.max(190, var4 - 32));
               byte var14 = 46;
               int var15 = (var4 - var13) / 2;
               int var16 = (int)Math.round(-var14 + (var14 + 8) * var11);
               int var17 = QuestThemes14.accent(activeToast.cycle);
               var0.fill(var15, var16, var15 + var13, var16 + var14, -10455666);
               var0.fillGradient(var15 + 2, var16 + 2, var15 + var13 - 2, var16 + var14 - 2, -300472259, -301065943);
               var0.fill(var15 + 2, var16 + 2, var15 + var13 - 2, var16 + 5, var17);
               pixelCenter(
                  var0,
                  activeToast.complete ? "QUEST COMPLETE" : activeToast.cycle + " QUEST PROGRESS",
                  var15 + var13 / 2,
                  var16 + 10,
                  activeToast.complete ? -8395598 : var17
               );
               pixelCenter(var0, activeToast.title, var15 + var13 / 2, var16 + 22, -1182465);
               int var18 = var15 + 16;
               int var19 = var16 + 35;
               int var20 = var13 - 58;
               int var21 = Math.max(0, Math.min(activeToast.target, activeToast.progress));
               int var22 = (int)Math.round(var20 * ((double)var21 / Math.max(1, activeToast.target)));
               var0.fill(var18, var19, var18 + var20, var19 + 7, -14272693);
               if (var22 > 0) {
                  var0.fill(var18, var19, var18 + var22, var19 + 7, activeToast.complete ? -9905756 : var17);
               }

               var0.fill(var18, var19 + 7, var18 + var20, var19 + 8, -10455666);
               pixelLeft(var0, var21 + "/" + activeToast.target, var18 + var20 + 8, var19 + 1, activeToast.complete ? -8395598 : -10374);
            }
         }
      }
   }

   public static boolean gachaModalOpen() {
      return modalOpen && !modalEditor;
   }

   public static boolean editorModalOpen() {
      return modalOpen && modalEditor;
   }

   public static boolean renderExclusiveGacha(Object var0, Object var1, int var2, int var3) {
      if (gachaModalOpen() && var0 instanceof Screen var4 && var1 instanceof GuiGraphics var5) {
         var5.fillGradient(0, 0, var4.width, var4.height, -16051424, -16315630);
         drawModal(var5, var4.width, var4.height, var2, var3, false);
         return true;
      } else {
         return false;
      }
   }

   public static boolean renderExclusiveEditor(Object var0, int var1, int var2) {
      if (editorModalOpen() && var0 instanceof GuiGraphics var3) {
         drawModal(var3, var1, var2, MenuEffects.editorMouseX(), MenuEffects.editorMouseY(), true);
         return true;
      } else {
         return false;
      }
   }

   public static boolean click(Object var0, double var1, double var3, int var5) {
      if (!(var0 instanceof Screen var6 && !BannerEditorHooks.isOpen() && var5 == 0 && "IDLE".equals(phase(var0)))) {
         return false;
      } else {
         return gachaModalOpen() && QuestViewport38.click(var1, var3, var6.width, var6.height);
      }
   }

   public static void editorButton(Object var0, int var1, int var2) {
      BannerToolbarBridge26.questButton(var0, var1, var2);
   }

   public static boolean editorClickAlpha25(double var0, double var2, int var4, int var5, int var6) {
      if (editorModalOpen()) {
         if (var4 == 0) {
            handleEditorClick(var0, var2, var5, var6);
         }

         return true;
      } else if (editorMain() && var4 == 0) {
         int var7 = editorButtonX(var5);
         int var8 = editorButtonY(var5);
         if (inside(var0, var2, var7, var8, 80, 18)) {
            open(true);
            return true;
         } else {
            return false;
         }
      } else {
         return false;
      }
   }

   public static boolean handleKeyPressed(int var0, int var1, int var2) {
      if (!editorModalOpen()) {
         return false;
      } else if (!filterMenu.isEmpty()) {
         if (var0 == 256) {
            filterMenu = "";
         } else if (var0 == 259 && !filterQuery.isEmpty()) {
            filterQuery = filterQuery.substring(0, filterQuery.length() - 1);
            filterPage = 0;
         } else if (var0 == 65 && (var2 & 2) != 0) {
            filterQuery = "";
            filterPage = 0;
         }

         return true;
      } else if (editField.isEmpty()) {
         if (var0 == 256) {
            if (typePicker) {
               typePicker = false;
            } else {
               requestClose();
            }
         }

         if (var0 == 83 && (var2 & 2) != 0 && !saving) {
            saveEditor();
         }

         return true;
      } else if (var0 == 256) {
         editField = "";
         editBuffer = "";
         return true;
      } else if (var0 == 257 || var0 == 335) {
         commitTextEdit();
         return true;
      } else if (var0 == 65 && (var2 & 2) != 0) {
         selectAll = true;
         return true;
      } else {
         if (var0 == 263) {
            cursor = Math.max(0, cursor - 1);
            selectAll = false;
         }

         if (var0 == 262) {
            cursor = Math.min(editBuffer.length(), cursor + 1);
            selectAll = false;
         }

         if (var0 == 268) {
            cursor = 0;
            selectAll = false;
         }

         if (var0 == 269) {
            cursor = editBuffer.length();
            selectAll = false;
         }

         if (var0 == 259 || var0 == 261) {
            if (selectAll) {
               editBuffer = "";
               cursor = 0;
               selectAll = false;
            } else if (var0 == 259 && cursor > 0) {
               editBuffer = editBuffer.substring(0, cursor - 1) + editBuffer.substring(cursor);
               cursor--;
            } else if (var0 == 261 && cursor < editBuffer.length()) {
               editBuffer = editBuffer.substring(0, cursor) + editBuffer.substring(cursor + 1);
            }
         }

         return true;
      }
   }

   public static boolean handleCharTyped(char var0, int var1) {
      if (!editorModalOpen()) {
         return false;
      } else if (!filterMenu.isEmpty()) {
         if (!Character.isISOControl(var0) && filterQuery.length() < 80) {
            filterQuery = filterQuery + var0;
            filterPage = 0;
         }

         return true;
      } else if (editField.isEmpty()) {
         return false;
      } else {
         if (!Character.isISOControl(var0)) {
            if (selectAll) {
               editBuffer = "";
               cursor = 0;
               selectAll = false;
            }

            if (editBuffer.length() < editLimit(editField)) {
               editBuffer = editBuffer.substring(0, cursor) + var0 + editBuffer.substring(cursor);
               cursor++;
            }
         }

         return true;
      }
   }

   private static int editorButtonX(int var0) {
      return Math.max(16, var0 - 182);
   }

   private static int editorButtonY(int var0) {
      return 42;
   }

   private static void open(boolean var0) {
      resetArmed = "";
      modalOpen = true;
      openedAt = System.nanoTime();
      saving = false;
      deleteArmed = false;
      closeArmed = false;
      filterMenu = "";
      modalEditor = var0;
      editorTab = "OBJECTIVE";
      typePicker = false;
      playerPage = 0;
      editorNotice = "";
      editField = "";
      if (var0) {
         editorDraft = null;
      }

      requestState(var0);
   }

   private static void requestState(boolean var0) {
      try {
         ClientPlayNetworking.send(new QuestRequest67(var0 ? "EDITOR_SYNC" : "SYNC"));
      } catch (Throwable var2) {
         System.err.println("[CobbleGacha] Quest state request failed: " + var2);
      }
   }

   public static void closeModal() {
      resetArmed = "";
      modalOpen = false;
      editField = "";
      editBuffer = "";
   }

   private static void drawModal(GuiGraphics var0, int var1, int var2, int var3, int var4, boolean var5) {
      var0.flush();
      if (var5) {
         NeonSkin.backdrop(var0, var1, var2);
         drawEditor(var0, var1, var2, var3, var4);
      } else {
         var0.fill(0, 0, var1, var2, -16249578);
         QuestViewport38.render(var0, var1, var2, var3, var4);
      }

      var0.flush();
   }

   private static void drawPlayerBoard(GuiGraphics var0, int var1, int var2, int var3, int var4) {
      rewardHover = null;
      drawCelestialBoard(var0, Board.of(var1, var2), var3, var4, var1, var2);
   }

   /** Where everything on the player's board sits; drawing and clicking both read it. */
   private record Board(int x, int y, int w, int h) {
      static final int ROWS = 5, STEP = 64, ROW = 58;

      static Board of(int width, int height) { return new Board(18, 12, width - 36, height - 24); }
      int left() { return x + 28; }
      int inner() { return w - 56; }
      int[] tab(int index) { int tab = (inner() - 27) / 4; return new int[]{left() + index * (tab + 9), y + 57, tab, 26}; }
      int[] row(int index) { return new int[]{left(), y + 90 + index * STEP, inner(), ROW}; }
      int[] claim(int index) { int[] row = row(index); return new int[]{row[0] + row[2] - 106, row[1] + 16, 92, 26}; }
      int[] close() { return new int[]{left() + inner() - 62, y + 17, 62, 25}; }
      int[] claimAll() { return new int[]{left() + inner() - 62 - 128, y + 17, 120, 25}; }
      int[] previous() { return new int[]{left(), y + h - 42, 78, 25}; }
      int[] next() { return new int[]{left() + inner() - 78, y + h - 42, 78, 25}; }
   }

   private static boolean hit(double x, double y, int[] box) { return inside(x, y, box[0], box[1], box[2], box[3]); }

   private static CelestialKit.Tone kitTone(String kind) {
      return switch (kind) {
         case "WEEKLY" -> CelestialKit.Tone.VIOLET;
         case "MONTHLY" -> CelestialKit.Tone.ICE;
         case "EVENT" -> CelestialKit.Tone.GOLD;
         default -> CelestialKit.Tone.MINT;
      };
   }

   private static void drawCelestialBoard(GuiGraphics g, Board board, int mx, int my, int width, int height) {
      var font = Minecraft.getInstance().font;
      List<QuestView67.Quest> quests = playerQuests();
      int count = quests.size(), pages = Math.max(1, (count + Board.ROWS - 1) / Board.ROWS);
      playerPage = Math.max(0, Math.min(playerPage, pages - 1));
      CelestialKit.Tone tone = kitTone(playerTab);

      CelestialKit.backdrop(g, width, height);
      CelestialKit.window(g, board.x(), board.y(), board.w(), board.h());
      CelestialKit.title(g, "Quest board", board.left(), board.y() + 23);
      if (count > 0) {
         String reset = (playerTab.equals("EVENT") ? "Ends in " : "New quests in ") + resetText(quests.get(0).resetsAtEpochMs).toLowerCase(Locale.ROOT);
         g.drawString(font, reset, board.x() + (board.w() - font.width(reset)) / 2, board.y() + 26, CelestialKit.MUTED, false);
      }
      int ready = 0;
      for (String kind : QuestThemes14.KINDS) ready += ready(quests(kind));
      if (ready > 1) kitButton(g, board.claimAll(), "Claim all (" + ready + ")", CelestialKit.Tone.GOLD, true, mx, my);
      kitButton(g, board.close(), "Close", CelestialKit.Tone.ICE, true, mx, my);
      CelestialKit.rule(g, board.left(), board.y() + 49, board.inner());
      String[] names = {"Daily", "Weekly", "Monthly", "Event"};
      for (int i = 0; i < 4; i++) {
         String kind = QuestThemes14.KINDS.get(i);
         List<QuestView67.Quest> group = quests(kind);
         long done = group.stream().filter(quest -> quest.complete).count();
         int[] tab = board.tab(i);
         CelestialKit.tab(g, tab[0], tab[1], tab[2], tab[3], group.isEmpty() ? names[i] : names[i] + "  " + done + "/" + group.size(), kitTone(kind), true, kind.equals(playerTab), hit(mx, my, tab));
         // A golden light says a reward is waiting behind this tab.
         if (ready(group) > 0) {
            int dot = tab[0] + tab[2] - 15, high = tab[1] + 10;
            g.fill(dot - 1, high, dot + 7, high + 6, 0x66ffce76);
            g.fill(dot, high - 1, dot + 6, high + 7, 0x66ffce76);
            g.fill(dot + 1, high + 1, dot + 5, high + 5, 0xffffe2a6);
         }
      }

      if (count == 0) {
         String empty = !stateReceived ? "Loading quest progress from the server..." : "There are no " + playerTab.toLowerCase(Locale.ROOT) + " quests right now.";
         g.drawCenteredString(font, empty, width / 2, board.y() + 220, CelestialKit.MUTED);
      } else {
         int first = playerPage * Board.ROWS, shown = Math.min(Board.ROWS, count - first), most = 1;
         // Every row reserves the widest reward list on the page, so the progress bars end on one line.
         for (int i = 0; i < shown; i++) most = Math.max(most, Math.min(5, rewardSlots(quests.get(first + i)).size()));
         for (int i = 0; i < shown; i++) drawCelestialRow(g, quests.get(first + i), board.row(i), board.claim(i), tone, most, mx, my);
      }

      if (stateReceived && !state.editorMessage.isBlank()) {
         String note = font.plainSubstrByWidth(com.cobbleserverutils.client.ScheduleSkin.display(state.editorMessage), board.inner() - 190);
         g.drawCenteredString(font, note, width / 2, board.y() + board.h() - (pages > 1 ? 43 : 33), CelestialKit.MUTED);
      }
      if (pages > 1) {
         kitButton(g, board.previous(), "< Previous", CelestialKit.Tone.ICE, playerPage > 0, mx, my);
         kitButton(g, board.next(), "Next >", CelestialKit.Tone.ICE, playerPage + 1 < pages, mx, my);
         g.drawCenteredString(font, "Page " + (playerPage + 1) + " / " + pages, width / 2, board.y() + board.h() - 29, CelestialKit.MUTED);
      }
      drawRewardTooltip(g, rewardHover, mx, my, width, height);
   }

   private static void kitButton(GuiGraphics g, int[] box, String label, CelestialKit.Tone tone, boolean enabled, int mx, int my) {
      CelestialKit.button(g, box[0], box[1], box[2], box[3], label, tone, enabled, hit(mx, my, box));
   }

   private static void drawCelestialRow(GuiGraphics g, QuestView67.Quest quest, int[] row, int[] claim, CelestialKit.Tone tone, int slots, int mx, int my) {
      var font = Minecraft.getInstance().font;
      int x = row[0], y = row[1], size = 40, gap = 4;
      boolean ready = quest.complete && !quest.claimed;
      CelestialKit.quest(g, x, y, row[2], row[3], tone, ready);
      int slotsLeft = claim[0] - 12 - slots * size - (slots - 1) * gap;
      List<QuestClient67.RewardSlot> rewards = rewardSlots(quest);
      int right = slotsLeft - 14, left = x + 62;
      QuestIcons12.at(g, QuestCatalog12.icon(quest.type), x + 15, y + 11, 36);
      // Finished and paid: quieter, so that what is left to do stands out.
      int strong = quest.claimed ? CelestialKit.OFF : CelestialKit.BODY, soft = quest.claimed ? CelestialKit.OFF : CelestialKit.MUTED;
      String progress = Math.min(quest.progress, quest.target) + " / " + quest.target;
      g.drawString(font, NeonSkin.fit(font, quest.title, right - left - CelestialKit.width(progress) - 10), left, y + 10, strong, !quest.claimed);
      CelestialKit.label(g, progress, right - CelestialKit.width(progress), y + 10, 1, quest.claimed ? CelestialKit.OFF : tone.color);
      g.drawString(font, NeonSkin.fit(font, quest.description, right - left), left, y + 23, soft, false);
      double part = quest.progress / (double)Math.max(1, quest.target);
      CelestialKit.progress(g, left, y + 39, right - left, 9, part, tone);

      int drawn = Math.min(slots, rewards.size());
      for (int i = 0; i < drawn; i++) {
         int slotX = claim[0] - 12 - (drawn - i) * size - (drawn - 1 - i) * gap, slotY = y + 9;
         // With more than five rewards the last slot counts the rest.
         if (i == 4 && rewards.size() > 5) {
            CelestialKit.slot(g, slotX, slotY, size, size, CelestialKit.Tone.ICE);
            CelestialKit.labelCentred(g, "+" + (rewards.size() - 4), slotX + size / 2f, slotY + 16, 1, CelestialKit.BODY);
            continue;
         }
         QuestRows44.celestialSlot(g, rewards.get(i), slotX, slotY, size);
         if (inside(mx, my, slotX, slotY, size, size)) rewardHover = new QuestClient67.RewardHover(rewards.get(i));
      }
      if (drawn == 0) g.drawString(font, "No reward", slotsLeft, y + 25, CelestialKit.OFF, false);
      if (ready) {
         kitButton(g, claim, "Claim", CelestialKit.Tone.GOLD, true, mx, my);
      } else {
         // Nothing to press yet, so no button either.
         String state = quest.claimed ? "Done" : (int)(Math.min(1, part) * 100) + "%";
         CelestialKit.labelCentred(g, state, claim[0] + claim[2] / 2f, claim[1] + 8, 1.2f, quest.claimed ? CelestialKit.Tone.MINT.color : CelestialKit.MUTED);
      }
   }

   private static int ready(List<QuestView67.Quest> quests) {
      return (int)quests.stream().filter(quest -> quest.complete && !quest.claimed).count();
   }

   private static boolean clickCelestialBoard(Board board, double x, double y) {
      for (int i = 0; i < 4; i++) {
         if (hit(x, y, board.tab(i))) {
            playerTab = QuestThemes14.KINDS.get(i);
            playerPage = 0;
            return true;
         }
      }
      List<QuestView67.Quest> quests = playerQuests();
      int count = quests.size(), ready = 0;
      for (String kind : QuestThemes14.KINDS) ready += ready(quests(kind));
      if (ready > 1 && hit(x, y, board.claimAll())) {
         ClientPlayNetworking.send(new QuestRequest67("CLAIM_ALL"));
         return true;
      }
      if (hit(x, y, board.close())) {
         closeModal();
      } else if (hit(x, y, board.previous())) {
         playerPage = Math.max(0, playerPage - 1);
      } else if (hit(x, y, board.next())) {
         playerPage = Math.min(Math.max(0, (count - 1) / Board.ROWS), playerPage + 1);
      } else {
         for (int i = 0; i < Board.ROWS && playerPage * Board.ROWS + i < count; i++) {
            QuestView67.Quest quest = quests.get(playerPage * Board.ROWS + i);
            if (quest.complete && !quest.claimed && hit(x, y, board.claim(i))) {
               ClientPlayNetworking.send(new QuestRequest67("CLAIM:" + quest.cycle + ":" + quest.id));
               return true;
            }
         }
      }
      return true;
   }

   /** The open tab's quests: rewards to claim first, finished ones last. */
   private static List<QuestView67.Quest> playerQuests() {
      List<QuestView67.Quest> sorted = new ArrayList<>(quests(playerTab));
      sorted.sort(java.util.Comparator.comparingInt(quest -> quest.claimed ? 2 : quest.complete ? 0 : 1));
      return sorted;
   }

   private static List<QuestView67.Quest> quests(String kind) {
      List<QuestView67.Quest> found = switch (kind) {
         case "WEEKLY" -> state.weekly;
         case "MONTHLY" -> state.monthly;
         case "EVENT" -> state.event;
         default -> state.daily;
      };
      return found == null ? List.of() : found;
   }

   private static QuestView67.Cycle editorCycle(String var0) {
      String var1 = var0.substring(0, var0.indexOf(58));

      return switch (var1) {
         case "WEEKLY" -> editorDraft.weekly;
         case "MONTHLY" -> editorDraft.monthly;
         case "EVENT" -> editorDraft.event;
         default -> editorDraft.daily;
      };
   }

   private static List<QuestClient67.RewardSlot> rewardSlots(QuestView67.Quest var0) {
      ArrayList var1 = new ArrayList();
      if (var0 == null) {
         return (List<QuestClient67.RewardSlot>)QuestWishClient52.slots(var1, var0);
      } else {
         if (var0.rewardWishstone > 0) {
            var1.add(new QuestClient67.RewardSlot(0, var0.rewardWishstone, null, "WISHSTONE", var0.rewardWishstone + " Wishstone"));
         }

         if (var0.rewardWishes > 0) {
            var1.add(
               new QuestClient67.RewardSlot(1, var0.rewardWishes, null, "GACHA WISH", var0.rewardWishes + " banked Wish" + (var0.rewardWishes == 1 ? "" : "es"))
            );
         }

         if (var0.rewardWishlight > 0) {
            var1.add(new QuestClient67.RewardSlot(2, var0.rewardWishlight, null, "WISHLIGHT", var0.rewardWishlight + " Wishlight"));
         }

         if (var0.rewardWishprism > 0) {
            var1.add(new QuestClient67.RewardSlot(3, var0.rewardWishprism, null, "WISHPRISM", var0.rewardWishprism + " Wishprism"));
         }

         if (var0.extraReward != null) {
            boolean var2 = "POKEMON".equalsIgnoreCase(var0.extraReward.kind);
            ItemStack var3 = rewardPreviewStack(var0.extraReward);
            String var4 = safe(var0.extraReward.name).isBlank() ? prettyRewardName(var0.extraReward.value) : var0.extraReward.name;
            String var5;
            if (var2) {
               StringBuilder var6 = new StringBuilder("POKEMON / LV ").append(Math.max(1, var0.extraReward.level));
               if (var0.extraReward.shiny) {
                  var6.append(" / SHINY");
               }

               if (var0.extraReward.form != null && !var0.extraReward.form.isBlank()) {
                  var6.append(" / ").append(var0.extraReward.form.toUpperCase(Locale.ROOT));
               }

               var5 = var6.toString();
            } else {
               var5 = Math.max(1, var0.extraReward.quantity) + "x " + var4;
            }

            var1.add(new QuestClient67.RewardSlot(var2 ? 5 : 4, Math.max(1, var0.extraReward.quantity), var3, var4.toUpperCase(Locale.ROOT), var5));
         }

         return (List<QuestClient67.RewardSlot>)QuestWishClient52.slots(var1, var0);
      }
   }

   private static String prettyRewardName(String var0) {
      String var1 = safe(var0);
      int var2 = var1.indexOf(58);
      if (var2 >= 0 && var2 + 1 < var1.length()) {
         var1 = var1.substring(var2 + 1);
      }

      return var1.replace('_', ' ').replace('-', ' ');
   }

   private static ItemStack rewardPreviewStack(ShopModel67.Offer var0) {
      try {
         if (var0 == null) {
            return null;
         }

         if ("ITEM".equalsIgnoreCase(var0.kind)) {
            ResourceLocation var1 = ResourceLocation.parse(var0.value);
            if (var1 != null && BuiltInRegistries.ITEM.containsKey(var1)) {
               Item var2 = (Item)BuiltInRegistries.ITEM.get(var1);
               if (var2 != null && var2 != Items.AIR) {
                  return new ItemStack(var2, Math.max(1, var0.quantity));
               }
            }
         } else if ("POKEMON".equalsIgnoreCase(var0.kind) && PreviewCompatHooks.createPokemonStack(var0.value, var0.form) instanceof ItemStack var5) {
            return var5;
         }
      } catch (Exception var3) {
      }

      return null;
   }

   private static void drawRewardTooltip(GuiGraphics var0, QuestClient67.RewardHover var1, int var2, int var3, int var4, int var5) {
      QuestRows44.tooltip(var0, var1, var2, var3, var4, var5);
   }

   private static String compactAmount(int var0) {
      if (var0 >= 1000000) {
         return var0 / 1000000 + "M";
      } else {
         return var0 >= 1000 ? var0 / 1000 + "K" : String.valueOf(Math.max(0, var0));
      }
   }

   private static QuestEditorLayout11 workshop(int width, int height) {
      return QuestEditorLayout11.build(editorDraft, selectedQuest, questPage, conditionOffset, width, height, editorTab, pickerCategory, typePicker);
   }

   /** The editor follows the server's gacha mode, also when it changes while the editor is open. */
   private static void followMode() {
      QuestCatalog12.pokemonObjectives = com.cobbleserverutils.client.WishClient27.pokemonMode();
      QuestCatalog12.companionObjectives = com.cobbleserverutils.client.WishClient27.companionMode();
      QuestCatalog12.editorMode = com.cobbleserverutils.client.WishClient27.mode();
      if (editorDraft == null) return;
      List<Integer> shown = QuestEditorLayout11.visible(editorDraft);
      if (!shown.isEmpty() && !shown.contains(selectedQuest)) {
         selectedQuest = shown.get(0);
         questPage = 0;
      }
      questPage = Math.max(0, Math.min(questPage, QuestEditorLayout11.pages(editorDraft) - 1));
      if (editorTab.equals("FILTERS") && (selectedDef() == null || QuestFilters.keys(selectedDef().type).isEmpty())) editorTab = "OBJECTIVE";
   }

   private static void showSelected() {
      questPage = Math.max(0, QuestEditorLayout11.visible(editorDraft).indexOf(selectedQuest)) / QuestEditorLayout11.ROWS;
   }

   private static void write(GuiGraphics g, String text, int x, int y, int width, int color) {
      var font = Minecraft.getInstance().font;
      g.drawString(font, NeonSkin.fit(font, text, width), x, y, color, false);
   }

   private static void drawEditor(GuiGraphics g, int width, int height, int mx, int my) {
      rewardHover = null;
      if (saving && System.currentTimeMillis() - saveStarted > 10000L) {
         saving = false;
         editorNotice = "The server did not answer. Try saving again.";
      }
      followMode();
      var l = workshop(width, height);
      NeonSkin.panel(g, l.x, l.y, l.w, l.h);
      NeonSkin.title(g, "Quest workshop", l.x + 22, l.y + 18, 1.5f);
      boolean free = editField.isEmpty() && filterMenu.isEmpty() && !saving;
      int hx = free ? mx : -1, hy = free ? my : -1;
      if (editorDraft == null) {
         g.drawCenteredString(Minecraft.getInstance().font, editorNotice.isEmpty() ? "Loading the quests from the server..." : editorNotice, width / 2, height / 2, NeonSkin.LABEL);
      } else {
         write(g, QuestEditorLayout11.modeName(QuestCatalog12.editorMode) + " mode", l.x + 206, l.y + 23, 120, NeonSkin.Tone.MINT.color);
         int bodyH = l.bottom() - l.top;
         if (QuestEditorLayout11.wide(editorTab) && !typePicker) {
            NeonSkin.card(g, l.x + 16, l.top, l.w - 32, bodyH, NeonSkin.Tone.ICE);
            if (editorTab.equals("GLOBAL")) drawTimetable(g, l);
            else drawTools(g, l);
         } else {
            NeonSkin.card(g, l.listX(), l.top, l.listW(), bodyH, NeonSkin.Tone.ICE);
            NeonSkin.card(g, l.left - 16, l.top, l.inner + 32, bodyH, NeonSkin.Tone.ICE);
            int pages = QuestEditorLayout11.pages(editorDraft);
            if (pages > 1) {
               String page = (questPage + 1) + " / " + pages;
               write(g, page, l.listX() + (l.listW() - Minecraft.getInstance().font.width(page)) / 2, l.bottom() - 25, 100, NeonSkin.LABEL);
            }
            QuestDefinition67 quest = selectedDef();
            if (typePicker) NeonSkin.bigHeading(g, "What should players do?", l.left, l.top + 18, 1.25f);
            else if (quest == null) write(g, "No quests here yet. Press + New quest to make one.", l.left, l.top + 40, l.inner, NeonSkin.LABEL);
            else if (editorTab.equals("FILTERS")) drawFilters(g, l, quest);
            else drawQuest(g, l, quest, hx, hy);
         }
         boolean changed = dirty();
         String note = editorNotice.isEmpty() ? (changed ? "You have unsaved changes." : "All changes saved.") : com.cobbleserverutils.client.ScheduleSkin.display(editorNotice);
         write(g, note, l.x + 24, l.y + l.h - 33, l.w - 290, editorNotice.isEmpty() && !changed ? NeonSkin.OFF : NeonSkin.Tone.GOLD.color);
      }

      for (var control : l.controls) drawWorkshopControl(g, control, hx, hy);

      if (!editField.isEmpty()) {
         drawTextEditOverlay(g, width, height, mx, my);
      } else if (!filterMenu.isEmpty()) {
         // The page's own words are written first, so that none of them show through the list.
         g.flush();
         g.pose().pushPose();
         g.pose().translate(0, 0, 400);
         drawFilterMenu(g, width, height, mx, my);
         g.flush();
         g.pose().popPose();
      } else if (editorDraft != null && editorTab.equals("FILTERS") && !typePicker) {
         for (var control : l.controls) {
            if (!control.contains(mx, my) || !control.id().matches("(KEY|VALUE|OP):.*")) continue;
            int index = Integer.parseInt(control.id().substring(control.id().indexOf(':') + 1));
            drawFilterHelp(g, control.id().startsWith("OP:") && control.enabled() ? "OPERATOR" : selectedDef().conditions.get(index).key, mx, my, width, height);
            break;
         }
      }
      if (free) drawRewardTooltip(g, rewardHover, mx, my, width, height);
   }

   private static void drawQuest(GuiGraphics g, QuestEditorLayout11 l, QuestDefinition67 quest, int mx, int my) {
      QuestIcons12.at(g, QuestCatalog12.icon(quest.type), l.left, l.top + 12, 40);
      NeonSkin.bigHeading(g, NeonSkin.fit(Minecraft.getInstance().font, quest.title, (int) ((l.inner - 180) / 1.25f)), l.left + 52, l.top + 16, 1.25f);
      write(g, summary(quest), l.left + 52, l.top + 36, l.inner - 180, NeonSkin.LABEL);
      String[] names = {"What players do", "Name", "Reward", "How often", "Gacha mode", "What players see"};
      int[] at = {74, 130, 184, 280, 334, 388};
      for (int i = 0; i < names.length; i++) NeonSkin.heading(g, names[i], l.left, l.top + at[i]);
      NeonSkin.heading(g, "How many", l.left + 242, l.top + 74);
      NeonSkin.heading(g, "Text under the name", l.left + 208, l.top + 130);

      QuestView67.Quest shown = previewQuest(quest);
      shown.progress = quest.target / 2;
      int y = l.top + 402, room = l.bottom() - 46 - y;
      if (room >= 50) {
         int[] row = {l.left, y, l.inner, Math.min(58, room)};
         drawCelestialRow(g, shown, row, new int[]{row[0] + row[2] - 96, y + 16, 82, 26}, kitTone(quest.cycle), Math.max(1, Math.min(5, rewardSlots(shown).size())), mx, my);
      }
   }

   private static String summary(QuestDefinition67 quest) {
      String when = switch (quest.cycle) {
         case "WEEKLY" -> "every week";
         case "MONTHLY" -> "every month";
         case "EVENT" -> "during the event";
         default -> "every day";
      };
      return QuestCatalog12.name(quest.type) + ": " + quest.target + ", " + when + ", in "
         + (quest.mode == null || quest.mode.isEmpty() ? "every mode" : QuestEditorLayout11.modeName(quest.mode) + " mode") + ".";
   }

   private static void drawFilters(GuiGraphics g, QuestEditorLayout11 l, QuestDefinition67 quest) {
      QuestIcons12.at(g, QuestCatalog12.icon(quest.type), l.left, l.top + 12, 40);
      NeonSkin.bigHeading(g, "What counts", l.left + 52, l.top + 16, 1.25f);
      write(g, QuestCatalog12.name(quest.type) + ", for \"" + quest.title + "\"", l.left + 52, l.top + 36, l.inner - 60, NeonSkin.LABEL);
      write(g, "Without filters, every time counts. With filters, only what matches them does.", l.left, l.top + 78, l.inner, NeonSkin.LABEL);
      write(g, QuestCatalog12.pokemonFilters(quest.type) ? "All filters have to match."
         : QuestFilters.keys(quest.type).size() > 1 ? "Different details all have to match. Of two filters on the same detail, one is enough."
         : "With several filters, matching one of them is enough.", l.left, l.top + 94, l.inner, NeonSkin.LABEL);
      if (quest.conditions.isEmpty()) {
         write(g, "No filters yet.", l.left, l.top + 156, l.inner, NeonSkin.OFF);
      } else {
         NeonSkin.heading(g, "Detail", l.left, l.top + 130);
         NeonSkin.heading(g, "Match", l.left + 138, l.top + 130);
         NeonSkin.heading(g, "Value", l.left + 236, l.top + 130);
      }
   }

   private static void drawTimetable(GuiGraphics g, QuestEditorLayout11 l) {
      NeonSkin.bigHeading(g, "When quests change", l.left, l.top + 16, 1.25f);
      write(g, "At each reset, new quests are picked from the ones switched on for this gacha mode.", l.left, l.top + 36, l.inner - 170, NeonSkin.LABEL);
      NeonSkin.heading(g, "Shown at once", l.left + 362, l.top + 82);
      NeonSkin.heading(g, "Resets at", l.left + l.inner - 120, l.top + 82);
      String[] names = {"Daily", "Weekly", "Monthly", "Event"};
      String[] texts = {"New quests every day", "New quests every week", "New quests on the 1st", "All of them, between two dates"};
      for (int i = 0; i < 4; i++) {
         int y = l.top + QuestEditorLayout11.timeRow(i);
         if (i > 0) NeonSkin.rule(g, l.left, y - 14, l.inner);
         String kind = QuestThemes14.KINDS.get(i);
         NeonSkin.bigHeading(g, names[i], l.left, y + 6, 1.1f);
         long count = editorDraft.quests.stream().filter(quest -> quest.enabled && kind.equals(quest.cycle) && QuestCatalog12.inUse(quest)).count();
         write(g, texts[i] + " (" + count + " ready)", l.left, y + 22, 262, i == 3 || count > 0 ? NeonSkin.LABEL : NeonSkin.Tone.GOLD.color);
      }
      var event = editorDraft.event;
      long now = System.currentTimeMillis();
      boolean dated = event.startsAtEpochMs > 0 && event.endsAtEpochMs > event.startsAtEpochMs;
      String state = !event.enabled ? "The event is switched off." : !dated ? "The event needs a start and an end." : now < event.startsAtEpochMs ? "The event is planned."
         : now >= event.endsAtEpochMs ? "The event is over." : "The event is running.";
      int y = l.top + QuestEditorLayout11.timeRow(3) + 56;
      write(g, state, l.left, y, l.inner, event.enabled && !dated ? NeonSkin.Tone.GOLD.color : NeonSkin.LABEL);
      write(g, "Dates are in UTC. A new start gives everyone fresh progress; moving only the end keeps it.", l.left, y + 14, l.inner, NeonSkin.OFF);
   }

   private static void drawTools(GuiGraphics g, QuestEditorLayout11 l) {
      NeonSkin.bigHeading(g, "Budget and resets", l.left, l.top + 16, 1.25f);
      write(g, "These work on many quests at once.", l.left, l.top + 36, l.inner, NeonSkin.LABEL);
      String[][] texts = {
         {"Monthly reward budget", "Choose how many wishes an active player can earn from quests in a month.", "It fills in the Wishstone of daily, weekly and monthly quests for you."},
         {"Ready-made quests", "Brings back deleted quests of the " + QuestEditorLayout11.modeName(QuestCatalog12.editorMode) + " preset.", "Quests you made or changed stay as they are."},
         {"Reset reward claims", "Players can claim finished quests again. Their progress stays.", "Works at once for everyone, also for players who are away."},
         {"Start all quests over", "Clears the progress and claims of every quest.", "Works at once for everyone. Rewards already paid are never taken back."}};
      for (int i = 0; i < texts.length; i++) {
         int y = l.top + QuestEditorLayout11.toolRow(i);
         NeonSkin.rule(g, l.left, y, l.inner);
         NeonSkin.heading(g, texts[i][0], l.left, y + 18);
         write(g, texts[i][1], l.left, y + 38, l.inner - 240, NeonSkin.LABEL);
         write(g, texts[i][2], l.left, y + 53, l.inner - 240, NeonSkin.OFF);
      }
   }

   private static void drawWorkshopControl(GuiGraphics g, QuestEditorLayout11.Control c, int mx, int my) {
      var font = Minecraft.getInstance().font;
      boolean hover = c.contains(mx, my), enabled = c.enabled();
      QuestDefinition67 quest = selectedDef();
      String id = c.id();
      if (id.startsWith("ROW:")) {
         QuestDefinition67 row = editorDraft.quests.get(Integer.parseInt(id.substring(4)));
         NeonSkin.entry(g, c.x(), c.y(), c.w(), c.h(), "", "", c.tone(), c.chosen(), hover);
         QuestIcons12.at(g, QuestCatalog12.icon(row.type), c.x() + 12, c.y() + 10, 24);
         write(g, row.title, c.x() + 44, c.y() + 10, c.w() - 52, row.enabled ? NeonSkin.BODY : NeonSkin.OFF);
         String under = row.cycle.charAt(0) + row.cycle.substring(1).toLowerCase(Locale.ROOT)
            + (QuestCatalog12.allModes && row.mode != null && !row.mode.isEmpty() ? ", " + QuestEditorLayout11.modeName(row.mode) : "")
            + (row.enabled ? ", goal " + row.target : ", paused");
         write(g, under, c.x() + 44, c.y() + 25, c.w() - 52, row.enabled ? c.tone().color : NeonSkin.OFF);
      } else if (id.startsWith("PICK:")) {
         var template = QuestCatalog12.TEMPLATES.get(Integer.parseInt(id.substring(5)));
         NeonSkin.entry(g, c.x(), c.y(), c.w(), c.h(), "", "", NeonSkin.Tone.ICE, false, hover);
         QuestIcons12.at(g, template.key().equals("SHINY") ? "STAR" : QuestCatalog12.icon(template.type()), c.x() + 14, c.y() + 14, 36);
         write(g, template.title(), c.x() + 62, c.y() + 18, c.w() - 72, NeonSkin.BODY);
         write(g, template.hint(), c.x() + 62, c.y() + 36, c.w() - 72, NeonSkin.LABEL);
      } else if (id.equals("TYPE")) {
         NeonSkin.frame(g, c.x(), c.y(), c.w(), c.h(), c.tone(), enabled, hover, false);
         QuestIcons12.at(g, QuestCatalog12.icon(quest.type), c.x() + 9, c.y() + 6, 16);
         write(g, QuestCatalog12.name(quest.type), c.x() + 31, c.y() + 10, c.w() - 86, NeonSkin.BODY);
         write(g, "Change", c.x() + c.w() - 12 - font.width("Change"), c.y() + 10, 60, NeonSkin.Tone.ICE.color);
      } else if (id.equals("EDIT:TITLE") || id.equals("EDIT:DESCRIPTION")) {
         NeonSkin.well(g, c.x(), c.y(), c.w(), c.h(), hover ? "focus" : "idle");
         String text = id.equals("EDIT:TITLE") ? quest.title : quest.description;
         write(g, text.isBlank() ? "Click to write" : text, c.x() + 9, c.y() + 10, c.w() - 18, text.isBlank() ? NeonSkin.OFF : NeonSkin.BODY);
      } else if (id.matches("EDIT:R(STONE|WISH|LIGHT|PRISM)")) {
         int kind = List.of("EDIT:RSTONE", "EDIT:RWISH", "EDIT:RLIGHT", "EDIT:RPRISM").indexOf(id);
         int amount = new int[]{quest.rewardWishstone, quest.rewardWishes, quest.rewardWishlight, quest.rewardWishprism}[kind];
         NeonSkin.well(g, c.x(), c.y(), c.w(), c.h(), hover ? "focus" : "idle");
         QuestWishClient52.icon(g, kind, c.x() + 8, c.y() + 7, 22);
         write(g, new String[]{"Wishstone", "Wishes", "Wishlight", "Wishprism"}[kind], c.x() + 36, c.y() + 8, c.w() - 42, NeonSkin.LABEL);
         write(g, amount == 0 ? "None" : String.valueOf(amount), c.x() + 36, c.y() + 20, c.w() - 42, amount == 0 ? NeonSkin.OFF : NeonSkin.Tone.GOLD.color);
      } else {
         String label = id.equals(resetArmed) ? "Click again to confirm" : id.equals("DELETE") && deleteArmed ? "Really delete?" : id.equals("CLOSE") && closeArmed ? "Discard?"
            : id.equals("SAVE") && saving ? "Saving..." : id.equals("REWARD_WISH_TYPE") ? "Kind: " + QuestWish52.kind(quest).label : c.label();
         boolean icon = id.startsWith("CAT:") && c.w() >= 90;
         NeonSkin.frame(g, c.x(), c.y(), c.w(), c.h(), c.tone(), enabled, hover, c.chosen());
         String shown = NeonSkin.fit(font, label, c.w() - (icon ? 34 : c.w() < 48 ? 4 : 14));
         if (icon) QuestIcons12.at(g, id.substring(4), c.x() + 7, c.y() + 6, 16);
         g.drawString(font, shown, c.x() + (icon ? 8 : 0) + (c.w() - font.width(shown)) / 2, c.y() + (c.h() - 7) / 2,
            !enabled ? NeonSkin.OFF : c.chosen() ? c.tone().color : NeonSkin.BODY, enabled);
      }
   }

   private static void drawTextEditOverlay(GuiGraphics var0, int var1, int var2, int var3, int var4) {
      var0.flush();
      PoseStack var5 = var0.pose();
      var5.pushPose();
      var5.translate(0.0, 0.0, 500.0);

      try {
         var0.fill(0, 0, var1, var2, 0xb8030817);
         int var6 = (var1 - 560) / 2;
         int var7 = (var2 - 156) / 2;
         NeonSkin.popup(var0, var6, var7, 560, 156, NeonSkin.Tone.ICE);
         NeonSkin.heading(var0, editFieldLabel(), var6 + 22, var7 + 20);
         NeonSkin.well(var0, var6 + 20, var7 + 42, 520, 32, "focus");
         var font = Minecraft.getInstance().font;
         // Scroll so the cursor always stays inside the box.
         int var8 = 0;
         while (var8 < cursor && font.width(editBuffer.substring(var8, cursor)) > 490) var8++;
         String var10 = font.plainSubstrByWidth(editBuffer.substring(var8), 502);
         if (selectAll) var0.fill(var6 + 27, var7 + 51, var6 + 29 + font.width(var10), var7 + 65, 0xff245a86);
         var0.drawString(font, var10, var6 + 28, var7 + 54, NeonSkin.BODY, false);
         if (System.currentTimeMillis() / 500L % 2L == 0L) {
            int caret = var6 + 28 + font.width(editBuffer.substring(var8, Math.max(var8, cursor)));
            var0.fill(caret, var7 + 51, caret + 1, var7 + 65, NeonSkin.Tone.ICE.color);
         }

         pixelLeft(var0, "Enter applies, Esc cancels, Ctrl+A selects everything.", var6 + 22, var7 + 88, -7231297);

         for (QuestEditorLayout11.Control var12 : QuestEditorLayout11.textControls(var1, var2)) {
            drawWorkshopControl(var0, var12, var3, var4);
         }

         var0.flush();
      } finally {
         var5.popPose();
      }
   }

   private static boolean handlePlayerModalClick(double var0, double var2, int var4, int var5) {
      return clickCelestialBoard(Board.of(var4, var5), var0, var2);
   }

   private static boolean handleEditorClick(double var0, double var2, int var4, int var5) {
      if (!filterMenu.isEmpty()) {
         clickFilterMenu(var0, var2);
         return true;
      } else if (!editField.isEmpty()) {
         for (QuestEditorLayout11.Control var16 : QuestEditorLayout11.textControls(var4, var5)) {
            if (var16.contains(var0, var2)) {
               if (var16.id().equals("APPLY")) {
                  commitTextEdit();
               } else {
                  editField = "";
                  editBuffer = "";
               }
            }
         }

         return true;
      } else if (saving) {
         return true;
      } else {
         followMode();
         QuestEditorLayout11 var6 = workshop(var4, var5);

         for (QuestEditorLayout11.Control var8 : var6.controls) {
            if (var8.contains(var0, var2)) {
               if (!var8.enabled()) {
                  return true;
               }

               String var9 = var8.id();
               QuestDefinition67 var10 = selectedDef();
               if (!var9.equals(resetArmed)) {
                  resetArmed = "";
               }

               if (!var9.equals("CLOSE")) {
                  closeArmed = false;
               }

               if (!var9.equals("DELETE")) {
                  deleteArmed = false;
               }

               if (var9.equals("CLOSE")) {
                  requestClose();
                  return true;
               }

               if (editorDraft == null) {
                  return true;
               }

               editorNotice = "";
               if (var9.equals("BUDGET")) {
                  QuestBudgetScreen18.open(editorDraft, var0x -> {
                     QuestBudget18.apply(editorDraft, var0x);
                     editorNotice = "Budget filled in. Press Save all to use it.";
                  });
               } else if (!var9.equals("RESET_ALL") && !var9.equals("RESET_CLAIMS")) {
                  if (var9.equals("SCOPE")) {
                     QuestCatalog12.allModes = !QuestCatalog12.allModes;
                     showSelected();
                  } else if (var9.equals("RESTORE")) {
                     List<QuestDefinition67> missing = QuestEditorLayout11.missing(editorDraft);
                     editorDraft.quests.addAll(missing);
                     editorNotice = missing.size() + (missing.size() == 1 ? " quest" : " quests") + " added. Press Save all to use them.";
                  } else if (var9.equals("SYSTEM")) {
                     editorDraft.enabled = !editorDraft.enabled;
                  } else if (var9.startsWith("DAILY:") || var9.startsWith("WEEKLY:") || var9.startsWith("MONTHLY:") || var9.startsWith("EVENT:")) {
                     QuestView67.Cycle var19 = editorCycle(var9);
                     String var20 = var9.substring(var9.indexOf(58) + 1);
                     switch (var20) {
                        case "ON":
                           var19.enabled = !var19.enabled;
                           break;
                        case "-":
                           var19.questsPerCycle = Math.max(1, var19.questsPerCycle - 1);
                           break;
                        case "+":
                           var19.questsPerCycle = Math.min(64, var19.questsPerCycle + 1);
                           break;
                        case "COUNT":
                        case "HOUR":
                           beginEdit(var9, String.valueOf(var20.equals("COUNT") ? var19.questsPerCycle : var19.resetHourUtc));
                           break;
                        case "DAY":
                           var19.resetDay = var19.resetDay % 7 + 1;
                           break;
                        case "START":
                        case "END":
                           beginEdit(
                              var9,
                              QuestEditorLayout11.date(var20.equals("START") ? var19.startsAtEpochMs : var19.endsAtEpochMs)
                                 .replace("SET UTC DATE", LocalDate.now(ZoneOffset.UTC) + "T00:00")
                           );
                     }
                  } else if (var9.startsWith("DURATION:")) {
                     QuestEditorLayout11.durationFilter = var9.substring(9);
                     questPage = 0;
                     List var11 = QuestEditorLayout11.visible(editorDraft);
                     if (!var11.isEmpty()) {
                        selectedQuest = (Integer)var11.get(0);
                     }
                  } else if (var9.startsWith("ROW:")) {
                     selectedQuest = Integer.parseInt(var9.substring(4));
                     conditionOffset = 0;
                     typePicker = false;
                  } else if (var9.equals("PREV")) {
                     questPage--;
                  } else if (var9.equals("NEXT")) {
                     questPage++;
                  } else if (var9.startsWith("TAB:")) {
                     editorTab = var9.substring(4);
                     conditionOffset = 0;
                     typePicker = false;
                  } else if (var9.startsWith("CAT:")) {
                     pickerCategory = var9.substring(4);
                  } else if (var9.equals("PICK_CANCEL")) {
                     typePicker = false;
                  } else if (var9.startsWith("PICK:")) {
                     if (pickerNew) {
                        addQuest();
                     }

                     QuestCatalog12.apply(selectedDef(), Integer.parseInt(var9.substring(5)));
                     typePicker = false;
                     editorTab = "OBJECTIVE";
                     conditionOffset = 0;
                  } else if (var9.equals("ADD")) {
                     typePicker = true;
                     pickerNew = true;
                     pickerCategory = QuestCatalog12.offered("COLLECTION") ? "COLLECTION" : "GACHA";
                  } else if (var9.equals("COPY")) {
                     copyQuest();
                  } else if (var9.equals("DELETE")) {
                     if (deleteArmed) {
                        deleteQuest();
                        deleteArmed = false;
                     } else {
                        deleteArmed = true;
                        editorNotice = "Click Delete again to remove this quest.";
                     }
                  } else if (var9.equals("SAVE")) {
                     saveEditor();
                  } else if (var10 != null) {
                     if (var9.equals("EXTRA_REWARD")) {
                        ShopScreen67.editQuestReward(var10.extraReward, var1 -> {
                           var10.extraReward = var1;
                           editorNotice = "Reward changed. Press Save all to use it.";
                        });
                     } else if (var9.equals("REMOVE_REWARD")) {
                        var10.extraReward = null;
                     } else if (var9.equals("TYPE")) {
                        typePicker = true;
                        pickerNew = false;
                        pickerCategory = QuestCatalog12.category(var10.type);
                     } else if (var9.equals("ENABLED")) {
                        var10.enabled = !var10.enabled;
                     } else if (var9.startsWith("CYCLE:")) {
                        var10.cycle = var9.substring(6);
                        if (!QuestEditorLayout11.durationFilter.equals("ALL")) QuestEditorLayout11.durationFilter = var10.cycle;
                        showSelected();
                     } else if (var9.startsWith("MODE:")) {
                        var10.mode = var9.substring(5);
                        // A quest handed to another mode stays in view.
                        if (!QuestCatalog12.shown(var10)) QuestCatalog12.allModes = true;
                        showSelected();
                     } else if (var9.equals("REWARD_WISH_TYPE")) {
                        QuestWish52.type(var10, com.cobbleserverutils.economy.WishKind27.values()[(QuestWish52.kind(var10).ordinal() + 1) % 4]);
                     } else if (var9.equals("TARGET-")) {
                        var10.target = Math.max(1, var10.target - 1);
                     } else if (var9.equals("TARGET+")) {
                        var10.target = Math.min(1000000, var10.target + 1);
                     } else if (var9.startsWith("EDIT:")) {
                        String var17 = var9.substring(5);

                        beginEdit(var17, switch (var17) {
                           case "ID" -> var10.id;
                           case "TITLE" -> var10.title;
                           case "DESCRIPTION" -> var10.description;
                           case "TARGET" -> var10.target + "";
                           case "RSTONE" -> var10.rewardWishstone + "";
                           case "RWISH" -> var10.rewardWishes + "";
                           case "RLIGHT" -> var10.rewardWishlight + "";
                           case "RPRISM" -> var10.rewardWishprism + "";
                           default -> var10.weight + "";
                        });
                     } else if (var9.equals("CONDITION")) {
                        addCondition(var10);
                     } else if (var9.equals("UP")) {
                        conditionOffset--;
                     } else if (var9.equals("DOWN")) {
                        conditionOffset++;
                     } else if (var9.contains(":")) {
                        int var18 = Integer.parseInt(var9.substring(var9.indexOf(58) + 1));
                        QuestDefinition67.Condition var12 = var10.conditions.get(var18);
                        if (var9.startsWith("KEY:") || var9.startsWith("OP:") || var9.startsWith("VALUE:")) {
                           filterMenu = var9.substring(0, var9.indexOf(58));
                           filterIndex = var18;
                           filterPage = 0;
                           filterQuery = "";
                           filterOptions = filterMenu.equals("KEY")
                              ? QuestFilters.keys(var10.type)
                              : (filterMenu.equals("OP") ? List.of("EQUALS", "CONTAINS") : QuestFilterLists.values(var10, var12));
                           filterX = Math.max(12, Math.min(var8.x(), var4 - 376));
                           filterY = Math.max(48, Math.min(var8.y() + var8.h() + 4, var5 - 360));
                        } else if (var9.startsWith("REMOVE:")) {
                           var10.conditions.remove(var18);
                           conditionOffset = Math.max(0, Math.min(conditionOffset, var10.conditions.size() - QuestEditorLayout11.FILTERS));
                        }
                     }
                  }
               } else {
                  if (dirty()) {
                     editorNotice = "Save or discard your changes before resetting.";
                     return true;
                  }

                  if (resetArmed.equals(var9)) {
                     ClientPlayNetworking.send(new QuestRequest67(var9 + ":" + editorDraft.resetToken));
                     saving = true;
                     saveStarted = System.currentTimeMillis();
                     resetArmed = "";
                  } else {
                     resetArmed = var9;
                     editorNotice = "Click again to reset for all players.";
                  }
               }

               return true;
            }
         }

         return true;
      }
   }

   private static void drawFilterMenu(GuiGraphics var0, int var1, int var2, int var3, int var4) {
      int var5 = filterX;
      int var6 = filterY;
      short var7 = 364;
      List var8 = QuestFilterLists.search(filterOptions, filterQuery);
      NeonSkin.popup(var0, var5, var6, var7, 310, NeonSkin.Tone.ICE);
      NeonSkin.heading(var0, filterMenu.equals("KEY") ? "Choose a detail" : filterMenu.equals("OP") ? "Choose how to match" : "Choose a value", var5 + 12, var6 + 12);
      NeonSkin.well(var0, var5 + 10, var6 + 28, var7 - 20, 23, "focus");
      pixelLeft(var0, filterQuery.isEmpty() ? "Type to search..." : filterQuery, var5 + 18, var6 + 37, -4007441);

      for (int var9 = 0; var9 < 8 && filterPage * 8 + var9 < var8.size(); var9++) {
         String var10 = (String)var8.get(filterPage * 8 + var9);
         int var11 = var6 + 60 + var9 * 25;
         boolean var12 = inside(var3, var4, var5 + 10, var11, var7 - 20, 23);
         NeonSkin.row(var0, var5 + 10, var11, var7 - 20, 23, NeonSkin.Tone.ICE, var12);
         pixelLeft(var0, truncate(filterMenu.equals("KEY") ? QuestFilterLists.name(var10) : filterMenu.equals("OP") ? QuestFilterLists.operator(var10) : var10.equals(QuestFilterLists.CUSTOM) ? "Write my own..." : var10, 58), var5 + 18, var11 + 8, var10.equals("CUSTOM VALUE...") ? -1783936 : -2364417);
      }

      if (var8.isEmpty()) {
         pixelLeft(var0, "Nothing found", var5 + 18, var6 + 74, -4077611);
      }

      smallButton(var0, var5 + 10, var6 + 270, 54, 26, "<", var3, var4, filterPage > 0);
      smallButton(var0, var5 + var7 - 64, var6 + 270, 54, 26, ">", var3, var4, (filterPage + 1) * 8 < var8.size());
      pixelCenter(var0, "Page " + (filterPage + 1) + " / " + Math.max(1, (var8.size() + 7) / 8), var5 + var7 / 2, var6 + 280, -5257249);

      for (int var13 = 0; var13 < 8 && filterPage * 8 + var13 < var8.size(); var13++) {
         if (inside(var3, var4, var5 + 10, var6 + 60 + var13 * 25, var7 - 20, 23)) {
            String var14 = (String)var8.get(filterPage * 8 + var13);
            if (filterMenu.equals("KEY")) {
               drawFilterHelp(var0, var14, var3, var4, var1, var2);
            } else if (var14.equals("CUSTOM VALUE...")) {
               drawFilterHelp(var0, selectedDef().conditions.get(filterIndex).key, var3, var4, var1, var2);
            }
         }
      }
   }

   private static void clickFilterMenu(double var0, double var2) {
      int var4 = filterX;
      int var5 = filterY;
      short var6 = 364;
      List var7 = QuestFilterLists.search(filterOptions, filterQuery);
      if (inside(var0, var2, var4 + 10, var5 + 270, 54, 26)) {
         filterPage = Math.max(0, filterPage - 1);
      } else if (inside(var0, var2, var4 + var6 - 64, var5 + 270, 54, 26)) {
         filterPage = Math.min(Math.max(0, (var7.size() - 1) / 8), filterPage + 1);
      } else {
         QuestDefinition67 var8 = selectedDef();
         if (var8 != null && filterIndex < var8.conditions.size()) {
            for (int var9 = 0; var9 < 8 && filterPage * 8 + var9 < var7.size(); var9++) {
               if (inside(var0, var2, var4 + 10, var5 + 60 + var9 * 25, var6 - 20, 23)) {
                  String var10 = (String)var7.get(filterPage * 8 + var9);
                  QuestDefinition67.Condition var11 = var8.conditions.get(filterIndex);
                  if (filterMenu.equals("KEY")) {
                     var11.key = var10;
                     normalizeCondition(var11);
                  } else if (filterMenu.equals("OP")) {
                     var11.operator = var10;
                  } else if (var10.equals("CUSTOM VALUE...")) {
                     beginEdit("COND:" + filterIndex, var11.value);
                  } else {
                     var11.value = var10;
                  }

                  filterMenu = "";
                  return;
               }
            }

            if (!inside(var0, var2, var4, var5, var6, 310)) {
               filterMenu = "";
            }
         } else {
            filterMenu = "";
         }
      }
   }

   private static void drawFilterHelp(GuiGraphics var0, String var1, int var2, int var3, int var4, int var5) {
      String[] var6 = QuestFilterLists.help(var1);
      short var7 = 260;
      int var8 = 22 + var6.length * 14;
      int var9 = Math.max(8, Math.min(var2 + 12, var4 - var7 - 8));
      int var10 = Math.max(8, Math.min(var3 + 18, var5 - var8 - 8));
      NeonSkin.popup(var0, var9, var10, var7, var8, NeonSkin.Tone.GOLD);

      for (int var11 = 0; var11 < var6.length; var11++) {
         pixelLeft(var0, var6[var11], var9 + 10, var10 + 12 + var11 * 14, -2299404);
      }
   }

   private static void requestClose() {
      if (saving) {
         editorNotice = "Waiting for the server to save.";
      } else if (editorDraft != null && dirty() && !closeArmed) {
         closeArmed = true;
         editorNotice = "You have unsaved changes. Close again to throw them away.";
      } else {
         closeModal();
      }
   }

   private static void addQuest() {
      QuestDefinition67 var0 = new QuestDefinition67();
      int var1 = editorDraft.quests.size() + 1;
      var0.id = uniqueId("cobblegacha:quest_" + var1);
      var0.title = "New quest " + var1;
      var0.description = "Make a wish on any banner.";
      var0.cycle = QuestEditorLayout11.durationFilter.equals("ALL") ? "DAILY" : QuestEditorLayout11.durationFilter;
      var0.type = "PULL";
      var0.target = 1;
      editorDraft.quests.add(var0);
      selectedQuest = editorDraft.quests.size() - 1;
      showSelected();
      conditionOffset = 0;
   }

   private static void copyQuest() {
      QuestDefinition67 var0 = selectedDef();
      if (var0 != null) {
         QuestDefinition67 var1 = var0.copy();
         var1.id = uniqueId(var0.id + "_copy");
         var1.title = truncate(var0.title + " copy", 72);
         editorDraft.quests.add(var1);
         selectedQuest = editorDraft.quests.size() - 1;
         showSelected();
         conditionOffset = 0;
      }
   }

   private static void deleteQuest() {
      if (!editorDraft.quests.isEmpty()) {
         editorDraft.quests.remove(Math.max(0, Math.min(selectedQuest, editorDraft.quests.size() - 1)));
         selectedQuest = Math.max(0, Math.min(selectedQuest, editorDraft.quests.size() - 1));
         List var0 = QuestEditorLayout11.visible(editorDraft);
         if (!var0.isEmpty() && !var0.contains(selectedQuest)) {
            selectedQuest = (Integer)var0.get(0);
         }

         showSelected();
         conditionOffset = 0;
      }
   }

   private static void addCondition(QuestDefinition67 var0) {
      if (var0.conditions == null) {
         var0.conditions = new ArrayList<>();
      }

      if (var0.conditions.size() >= 16) {
         editorNotice = "A quest can have 16 filters.";
      } else {
         QuestDefinition67.Condition var1 = new QuestDefinition67.Condition();
         var1.key = QuestFilters.keys(var0.type).getFirst();
         normalizeCondition(var1);
         var0.conditions.add(var1);
         conditionOffset = Math.max(0, var0.conditions.size() - QuestEditorLayout11.FILTERS);
      }
   }

   private static void normalizeCondition(QuestDefinition67.Condition condition) {
      String only = QuestFilters.operator(condition.key);
      condition.operator = !only.isEmpty() ? only : List.of("LABEL", "FORM", "ASPECT").contains(condition.key) ? "CONTAINS" : "EQUALS";
      condition.value = switch (condition.key) {
         case "SHINY" -> "true";
         case "MIN_LEVEL" -> "1";
         case "MAX_LEVEL" -> "100";
         case "LABEL" -> "legendary";
         case "RARITY" -> "LEGENDARY";
         case "WAY" -> "RUN";
         default -> "";
      };
   }

   private static String uniqueId(String var0) {
      String var1 = var0;
      int var2 = 2;
      HashSet var3 = new HashSet();

      for (QuestDefinition67 var5 : editorDraft.quests) {
         var3.add(var5.id);
      }

      while (var3.contains(var1)) {
         var1 = var0 + "_" + var2++;
      }

      return var1;
   }

   private static void beginEdit(String var0, String var1) {
      editField = var0;
      editBuffer = safe(var1);
      cursor = editBuffer.length();
      selectAll = true;
   }

   private static void commitTextEdit() {
      QuestDefinition67 var0 = selectedDef();
      if (editField.startsWith("DAILY:") || editField.startsWith("WEEKLY:") || editField.startsWith("MONTHLY:") || editField.startsWith("EVENT:")) {
         QuestView67.Cycle var1 = editorCycle(editField);
         if (editField.endsWith(":START") || editField.endsWith(":END")) {
            try {
               long var2 = LocalDateTime.parse(editBuffer.trim()).toInstant(ZoneOffset.UTC).toEpochMilli();
               if (editField.endsWith(":START")) {
                  var1.startsAtEpochMs = var2;
               } else {
                  var1.endsAtEpochMs = var2;
               }
            } catch (Exception var5) {
               editorNotice = "Write the date like 2026-12-24T18:00.";
               return;
            }
         } else if (editField.endsWith(":COUNT")) {
            var1.questsPerCycle = parseBounded(editBuffer, var1.questsPerCycle, 1, 64);
         } else {
            var1.resetHourUtc = parseBounded(editBuffer, var1.resetHourUtc, 0, 23);
         }
      }

      if (var0 != null) {
         if (editField.equals("ID")) {
            var0.id = editBuffer;
         } else if (editField.equals("TITLE")) {
            var0.title = editBuffer;
         } else if (editField.equals("DESCRIPTION")) {
            var0.description = editBuffer;
         } else if (editField.equals("TARGET")) {
            var0.target = parseBounded(editBuffer, var0.target, 1, 1000000);
         } else if (editField.equals("RSTONE")) {
            var0.rewardWishstone = parseBounded(editBuffer, var0.rewardWishstone, 0, 10000);
         } else if (editField.equals("RWISH")) {
            var0.rewardWishes = parseBounded(editBuffer, var0.rewardWishes, 0, 10000);
         } else if (editField.equals("RLIGHT")) {
            var0.rewardWishlight = parseBounded(editBuffer, var0.rewardWishlight, 0, 10000);
         } else if (editField.equals("RPRISM")) {
            var0.rewardWishprism = parseBounded(editBuffer, var0.rewardWishprism, 0, 10000);
         } else if (editField.equals("WEIGHT")) {
            var0.weight = parseBounded(editBuffer, var0.weight, 1, 1000000);
         } else if (editField.startsWith("COND:")) {
            try {
               int var6 = Integer.parseInt(editField.substring(5));
               if (var0.conditions != null && var6 >= 0 && var6 < var0.conditions.size()) {
                  var0.conditions.get(var6).value = editBuffer;
               }
            } catch (Exception var4) {
            }
         }
      }

      editField = "";
      editBuffer = "";
   }

   private static int editLimit(String var0) {
      if (var0.equals("ID")) {
         return 96;
      } else if (var0.equals("TITLE")) {
         return 72;
      } else if (var0.equals("DESCRIPTION")) {
         return 120;
      } else {
         return !var0.equals("TARGET") && !var0.equals("WEIGHT") ? 80 : 7;
      }
   }

   private static String editFieldLabel() {
      return switch (editField) {
         case "RSTONE" -> "Wishstone reward";
         case "RWISH" -> "Wishes reward";
         case "RLIGHT" -> "Wishlight reward";
         case "RPRISM" -> "Wishprism reward";
         case "TITLE" -> "Quest name";
         case "DESCRIPTION" -> "Text players read under the name";
         case "TARGET" -> "How many are needed";
         case "WEIGHT" -> "Chance to be picked (100 is normal, 200 is twice as likely)";
         case "ID" -> "Internal name (changing it restarts everyone's progress)";
         default -> editField.startsWith("COND:") ? "Filter value" : editField.endsWith("COUNT") ? "Quests shown at once" : editField.endsWith("HOUR") ? "Reset hour in UTC (0 to 23)"
            : editField.endsWith("START") ? "Event start in UTC, such as 2026-12-24T18:00" : editField.endsWith("END") ? "Event end in UTC, such as 2026-12-31T18:00" : editField;
      };
   }

   private static void saveEditor() {
      if (editorDraft != null && !saving) {
         String var0 = QuestEditorRules11.validate(editorDraft);
         if (!var0.isEmpty()) {
            editorNotice = var0;
         } else {
            try {
               String var1 = QuestTestService67.JSON.toJson(editorDraft);
               try {
                  QuestWire17.pack("SAVE_EDITOR:" + var1);
               } catch (IllegalArgumentException tooLarge) {
                  editorNotice = "Too many quests to save at once. Delete some you don't use.";
                  return;
               }
               ClientPlayNetworking.send(new QuestRequest67("SAVE_EDITOR:" + var1));
               saving = true;
               saveStarted = System.currentTimeMillis();
               editorNotice = "Saving...";
            } catch (Throwable var3) {
               editorNotice = "Saving failed.";
               System.err.println("[CobbleGacha] Quest editor save failed: " + var3);
            }
         }
      }
   }

   private static QuestDefinition67 selectedDef() {
      if (editorDraft != null && editorDraft.quests != null && !editorDraft.quests.isEmpty()) {
         selectedQuest = Math.max(0, Math.min(selectedQuest, editorDraft.quests.size() - 1));
         // With nothing to list, nothing is chosen either.
         return QuestEditorLayout11.visible(editorDraft).contains(selectedQuest) ? editorDraft.quests.get(selectedQuest) : null;
      } else {
         return null;
      }
   }

   private static QuestView67.Editor copyEditor(QuestView67.Editor var0) {
      QuestView67.Editor var1 = new QuestView67.Editor();
      var1.enabled = var0.enabled;
      var1.monthlyWishBudget = var0.monthlyWishBudget;
      var1.resetToken = var0.resetToken;
      var1.daily = copyCycle(var0.daily);
      var1.weekly = copyCycle(var0.weekly);
      var1.monthly = copyCycle(var0.monthly);
      var1.event = copyCycle(var0.event);
      var1.quests = new ArrayList<>();
      if (var0.quests != null) {
         for (QuestDefinition67 var3 : var0.quests) {
            if (var3 != null) {
               var1.quests.add(var3.copy());
            }
         }
      }

      var1.configPath = var0.configPath;
      return var1;
   }

   private static QuestView67.Cycle copyCycle(QuestView67.Cycle var0) {
      QuestView67.Cycle var1 = new QuestView67.Cycle();
      if (var0 != null) {
         var1.startsAtEpochMs = var0.startsAtEpochMs;
         var1.endsAtEpochMs = var0.endsAtEpochMs;
         var1.enabled = var0.enabled;
         var1.questsPerCycle = var0.questsPerCycle;
         var1.resetHourUtc = var0.resetHourUtc;
         var1.resetDay = var0.resetDay;
         var1.seedSalt = var0.seedSalt;
      }

      return var1;
   }

   private static QuestView67.Quest previewQuest(QuestDefinition67 var0) {
      QuestView67.Quest var1 = new QuestView67.Quest();
      if (var0 == null) {
         return var1;
      } else {
         var1.id = var0.id;
         var1.cycle = var0.cycle;
         var1.type = var0.type;
         var1.title = var0.title;
         var1.description = var0.description;
         var1.target = Math.max(1, var0.target);
         var1.progress = var1.target;
         var1.reward = QuestCatalog12.rewards(var0);
         var1.rewardWishstone = var0.rewardWishstone;
         QuestWish52.copy(var1, var0);
         var1.rewardWishes = var0.rewardWishes;
         var1.rewardWishlight = var0.rewardWishlight;
         var1.rewardWishprism = var0.rewardWishprism;
         var1.extraReward = var0.extraReward == null
            ? null
            : (ShopModel67.Offer)new Gson().fromJson(new Gson().toJson(var0.extraReward), ShopModel67.Offer.class);
         return var1;
      }
   }

   private static void smallButton(GuiGraphics var0, int var1, int var2, int var3, int var4, String var5, int var6, int var7, boolean var8) {
      EditorSkin43.questSmallButton(var0, var1, var2, var3, var4, var5, var6, var7, var8);
   }

   private static String resetText(long var0) {
      long var2 = Math.max(0L, var0 - System.currentTimeMillis());
      long var4 = var2 / 60000L;
      long var6 = var4 / 1440L;
      long var8 = var4 / 60L % 24L;
      return var6 > 0L ? var6 + "D " + var8 + "H" : var8 + "H " + var4 % 60L + "M";
   }

   private static String two(int var0) {
      return var0 < 10 ? "0" + var0 : String.valueOf(var0);
   }

   private static String phase(Object var0) {
      try {
         Field var1 = var0.getClass().getDeclaredField("phase");
         var1.setAccessible(true);
         return String.valueOf(var1.get(var0));
      } catch (Exception var2) {
         return "";
      }
   }

   private static boolean editorMain() {
      try {
         if (!BannerEditorHooks.isOpen()) {
            return false;
         } else {
            Field var0 = BannerEditorHooks.class.getDeclaredField("mode");
            var0.setAccessible(true);
            return "MAIN".equals(var0.get(null));
         }
      } catch (Exception var1) {
         return false;
      }
   }

   private static void pixelCenter(GuiGraphics var0, String var1, int var2, int var3, int var4) {
      EditorSkin43.textCentered(var0, var1, var2, var3, var4);
   }

   private static void pixelLeft(GuiGraphics var0, String var1, int var2, int var3, int var4) {
      EditorSkin43.text(var0, var1, var2, var3, var4);
   }

   private static boolean inside(double var0, double var2, int var4, int var5, int var6, int var7) {
      return var0 >= var4 && var0 < var4 + var6 && var2 >= var5 && var2 < var5 + var7;
   }

   private static String safe(String var0) {
      return var0 == null ? "" : var0;
   }

   private static String upper(String var0) {
      return safe(var0).trim().toUpperCase(Locale.ROOT);
   }

   private static int parseBounded(String var0, int var1, int var2, int var3) {
      try {
         return Math.max(var2, Math.min(var3, Integer.parseInt(safe(var0).trim())));
      } catch (Exception var5) {
         return var1;
      }
   }

   private static String truncate(String var0, int var1) {
      String var2 = safe(var0);
      return var2.length() <= var1 ? var2 : var2.substring(0, Math.max(0, var1 - 3)) + "...";
   }

   private static QuestView67.State placeholder() {
      QuestView67.State var0 = new QuestView67.State();
      QuestView67.Quest var1 = new QuestView67.Quest();
      var1.id = "cobblegacha:catch_2_pokemon";
      var1.cycle = "DAILY";
      var1.title = "CATCH 2 POKEMON";
      var1.description = "Catch any 2 Pokemon.";
      var1.target = 2;
      QuestView67.Quest var2 = new QuestView67.Quest();
      var2.id = "cobblegacha:catch_legendary";
      var2.cycle = "WEEKLY";
      var2.title = "CATCH A LEGENDARY";
      var2.description = "Catch any Legendary Pokemon.";
      var2.target = 1;
      var0.daily.add(var1);
      var0.weekly.add(var2);
      return var0;
   }

   public static boolean editorClick(double var0, double var2, int var4, int var5, int var6) {
      return BannerToolbarBridge26.questClick(var0, var2, var4, var5, var6);
   }

   private static final class ProgressToast {
      final String cycle;
      final String title;
      final int progress;
      final int target;
      final boolean complete;

      ProgressToast(String var1, String var2, int var3, int var4, boolean var5) {
         this.cycle = var1;
         this.title = var2;
         this.progress = var3;
         this.target = var4;
         this.complete = var5;
      }
   }

   private static final class RewardHover {
      final QuestClient67.RewardSlot slot;

      RewardHover(QuestClient67.RewardSlot var1) {
         this.slot = var1;
      }
   }

   private static final class RewardSlot {
      final int kind;
      final int amount;
      final ItemStack stack;
      final String label;
      final String detail;

      RewardSlot(int var1, int var2, ItemStack var3, String var4, String var5) {
         this.kind = var1;
         this.amount = var2;
         this.stack = var3;
         this.label = var4;
         this.detail = var5;
      }
   }
}
