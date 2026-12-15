package com.cobbleserverutils.quest;

import com.cobbleserverutils.banner.BannerEditorHooks;
import com.cobbleserverutils.banner.PreviewCompatHooks;
import com.cobbleserverutils.client.BannerToolbarBridge26;
import com.cobbleserverutils.client.CelestialKit;
import com.cobbleserverutils.client.EditorSkin43;
import com.cobbleserverutils.client.NeonSkin;
import com.cobbleserverutils.client.MenuEffects;
import com.cobbleserverutils.client.QuestControls44;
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
   private static final int CARD_W = 78;
   private static final int CARD_H = 56;
   private static final int MARGIN = 14;
   private static Method PIXEL_TEXT;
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
   private static final long TOAST_HOLD_MS = 3200L;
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
                  questPage = Math.max(0, QuestEditorLayout11.visible(editorDraft).indexOf(selectedQuest)) / 5;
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
      if (var1 != null && var1.target > 0) {
         int var2 = var0 == null ? 0 : var0.progress;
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

   public static void overlay(Object var0, Object var1, int var2, int var3) {
      if (var0 instanceof Screen var4 && var1 instanceof GuiGraphics var5 && !BannerEditorHooks.isOpen()) {
         if ("IDLE".equals(phase(var0))) {
            if (modalOpen && !modalEditor) {
               drawModal(var5, var4.width, var4.height, var2, var3, false);
            } else {
               int var6 = var4.width - 14 - 78;
               byte var7 = 100;
               drawQuestCard(var5, var6, var7, var2, var3);
            }
         }
      }
   }

   public static boolean click(Object var0, double var1, double var3, int var5) {
      if (!(var0 instanceof Screen var6 && !BannerEditorHooks.isOpen() && var5 == 0 && "IDLE".equals(phase(var0)))) {
         return false;
      } else if (modalOpen && !modalEditor) {
         return QuestViewport38.click(var1, var3, var6.width, var6.height);
      } else {
         int var7 = var6.width - 14 - 78;
         byte var8 = 100;
         if (inside(var1, var3, var7, var8, 78, 56)) {
            open(false);
            return true;
         } else {
            return false;
         }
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

   private static void closeModal() {
      resetArmed = "";
      modalOpen = false;
      editField = "";
      editBuffer = "";
   }

   private static void drawQuestCard(GuiGraphics var0, int var1, int var2, int var3, int var4) {
      boolean var5 = inside(var3, var4, var1, var2, 78, 56);
      int var6 = 0;
      int var7 = 0;

      for (List var9 : List.of(state.daily, state.weekly, state.monthly, state.event)) {
         for (QuestView67.Quest var11 : (Iterable<QuestView67.Quest>)(Iterable<?>)(Iterable<QuestView67.Quest>)(Iterable<?>)var9) {
            var7++;
            if (var11.complete && !var11.claimed) {
               var6++;
            }
         }
      }

      int var12 = var5 ? -731234 : (var6 > 0 ? -2312596 : -10187605);
      var0.fill(var1, var2, var1 + 78, var2 + 56, var12);
      var0.fillGradient(var1 + 2, var2 + 2, var1 + 78 - 2, var2 + 56 - 2, var5 ? -13611932 : -14665907, -15655632);
      QuestJournal16.draw(var0, var1 + 5, var2 + 7);
      pixelCenter(var0, "QUESTS", var1 + 49, var2 + 12, -7257);
      pixelCenter(var0, stateReceived ? var7 + " ACTIVE" : "OPEN", var1 + 49, var2 + 25, -5714980);
      pixelCenter(var0, var6 > 0 ? var6 + " TO CLAIM" : "QUEST JOURNAL", var1 + 39, var2 + 43, var6 > 0 ? -7412035 : -5784879);
      double var13 = System.nanoTime() / 1.0E9;
      int var14 = 90 + (int)(50.0 * (1.0 + Math.sin(var13 * 1.8)));
      var0.fill(var1 + 5, var2 + 56 - 5, var1 + 78 - 5, var2 + 56 - 4, var14 << 24 | var12 & 16777215);
      if (var6 > 0) {
         var0.fill(var1 + 78 - 7, var2 + 5, var1 + 78 - 4, var2 + 8, -8313);
      }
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
      if (com.cobbleserverutils.client.UiStyle36.modern()) {
         drawCelestialBoard(var0, Board.of(var1, var2), var3, var4, var1, var2);
         return;
      }

      int var5 = QuestLayout37.panelWidth(720, var1 - 36);
      int var6 = QuestLayout37.panelHeight(430, var2 - 28);
      int var7 = (var1 - var5) / 2;
      int var8 = (var2 - var6) / 2;
      QuestSkin36.panel(var0, var7, var8, var5, var6, "COBBLEGACHA QUEST BOARD");
      int var9 = (var5 - 56) / 4;

      for (int var10 = 0; var10 < 4; var10++) {
         String var11 = QuestThemes14.KINDS.get(var10);
         int var12 = var7 + 28 + var10 * var9;
         QuestThemes14.banner(var0, var11, var12, var8 + 48, var9 - 4, 30);
         pixelCenter(var0, var11, var12 + (var9 - 4) / 2, var8 + 58, var11.equals(playerTab) ? -1 : QuestThemes14.accent(var11));
         if (var11.equals(playerTab)) {
            var0.fill(var12, var8 + 76, var12 + var9 - 4, var8 + 79, QuestThemes14.accent(var11));
         }
      }

      List var17 = playerQuests();
      int var18 = QuestThemes14.accent(playerTab);
      if (var17 != null && !var17.isEmpty()) {
         int var19 = var7 + 28;
         int var13 = var5 - 56;
         int var14 = var8 + 84;
         playerPage = Math.max(0, Math.min(playerPage, (var17.size() - 1) / QuestLayout37.pageSize()));
         int var15 = Math.min(QuestLayout37.pageSize(), var17.size() - playerPage * QuestLayout37.pageSize());

         for (int var16 = 0; var16 < var15; var16++) {
            drawQuestRow(
               var0,
               (QuestView67.Quest)var17.get(playerPage * QuestLayout37.pageSize() + var16),
               var19,
               var14 + var16 * QuestLayout37.rowStep(),
               var13,
               QuestLayout37.rowHeight(),
               var18,
               var3,
               var4
            );
         }
      } else {
         pixelCenter(var0, "NO ACTIVE " + playerTab + " QUESTS", var1 / 2, var8 + 180, -6309935);
      }

      if (!stateReceived) {
         pixelCenter(var0, "SYNCING QUEST PROGRESS FROM SERVER...", var1 / 2, var8 + var6 - 70, -14481);
      } else {
         pixelCenter(
            var0, state.editorMessage.isBlank() ? "COMPLETE A QUEST, THEN CLAIM ITS REWARD." : state.editorMessage, var1 / 2, var8 + var6 - 68, -6309935
         );
      }

      smallButton(var0, var7 + 28, var8 + var6 - 42, 52, 26, "<", var3, var4, playerPage > 0);
      smallButton(
         var0, var7 + var5 - 80, var8 + var6 - 42, 52, 26, ">", var3, var4, var17 != null && (playerPage + 1) * QuestLayout37.pageSize() < var17.size()
      );
      button(var0, var7 + var5 / 2 - 70, var8 + var6 - 42, 140, 26, "CLOSE", var3, var4);
      drawRewardTooltip(var0, rewardHover, var3, var4, var1, var2);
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
      int count = quests == null ? 0 : quests.size(), pages = Math.max(1, (count + Board.ROWS - 1) / Board.ROWS);
      playerPage = Math.max(0, Math.min(playerPage, pages - 1));
      CelestialKit.Tone tone = kitTone(playerTab);

      CelestialKit.backdrop(g, width, height);
      CelestialKit.window(g, board.x(), board.y(), board.w(), board.h());
      CelestialKit.title(g, "Quest board", board.left(), board.y() + 23);
      if (count > 0) {
         String reset = (playerTab.equals("EVENT") ? "Ends in " : "Resets in ") + resetText(quests.get(0).resetsAtEpochMs).toLowerCase(Locale.ROOT);
         g.drawString(font, reset, board.x() + (board.w() - font.width(reset)) / 2, board.y() + 26, CelestialKit.MUTED, false);
      }
      kitButton(g, board.close(), "Close", CelestialKit.Tone.ICE, true, mx, my);
      CelestialKit.rule(g, board.left(), board.y() + 49, board.inner());
      String[] names = {"Daily", "Weekly", "Monthly", "Event"};
      for (int i = 0; i < 4; i++) {
         String kind = QuestThemes14.KINDS.get(i);
         int[] tab = board.tab(i);
         CelestialKit.tab(g, tab[0], tab[1], tab[2], tab[3], names[i], kitTone(kind), true, kind.equals(playerTab), hit(mx, my, tab));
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

      String note = !stateReceived ? "Loading quest progress from the server..." : state.editorMessage.isBlank() ? "Complete a quest, then claim its reward." : com.cobbleserverutils.client.ScheduleSkin.display(state.editorMessage);
      g.drawString(font, font.plainSubstrByWidth(note, board.inner()), board.left(), board.y() + 412, CelestialKit.MUTED, false);
      kitButton(g, board.previous(), "< Previous", CelestialKit.Tone.ICE, playerPage > 0, mx, my);
      kitButton(g, board.next(), "Next >", CelestialKit.Tone.ICE, playerPage + 1 < pages, mx, my);
      g.drawCenteredString(font, "Page " + (playerPage + 1) + " / " + pages, width / 2, board.y() + board.h() - 33, CelestialKit.MUTED);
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
      int right = slotsLeft - 14, left = x + 16;
      QuestIcons12.draw(g, QuestCatalog12.icon(quest.type), left, y + 10, 1);
      String progress = quest.progress + " / " + quest.target;
      int room = right - left - 24 - CelestialKit.width(progress) - 10;
      g.drawString(font, font.plainSubstrByWidth(quest.title, room), left + 24, y + 10, CelestialKit.BODY, true);
      CelestialKit.label(g, progress, right - CelestialKit.width(progress), y + 10, 1, tone.color);
      g.drawString(font, font.plainSubstrByWidth(quest.description, right - left - 24), left + 24, y + 23, CelestialKit.MUTED, false);
      CelestialKit.progress(g, left, y + 39, right - left, 9, quest.progress / (double)Math.max(1, quest.target), tone);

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
      kitButton(g, claim, quest.claimed ? "Claimed" : quest.complete ? "Claim" : resetText(quest.resetsAtEpochMs).toLowerCase(Locale.ROOT),
         quest.complete ? CelestialKit.Tone.GOLD : tone, ready, mx, my);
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
      int count = quests == null ? 0 : quests.size();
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

   private static List<QuestView67.Quest> playerQuests() {
      String var0 = playerTab;

      return switch (var0) {
         case "WEEKLY" -> state.weekly;
         case "MONTHLY" -> state.monthly;
         case "EVENT" -> state.event;
         default -> state.daily;
      };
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

   private static void drawQuestRow(GuiGraphics var0, QuestView67.Quest var1, int var2, int var3, int var4, int var5, int var6, int var7, int var8) {
      QuestRows44.row(var0, var1, var2, var3, var4, var5, var6, var7, var8);
   }

   private static void drawQuestRewards(GuiGraphics var0, QuestView67.Quest var1, int var2, int var3, int var4, int var5) {
      List var6 = rewardSlots(var1);
      if (var6.isEmpty()) {
         pixelLeft(var0, "NO REWARD", var2 - 56, var3 + 9, -7363139);
      } else {
         int var7 = Math.min(5, var6.size());
         byte var8 = 24;
         byte var9 = 5;
         int var10 = var7 * var8 + Math.max(0, var7 - 1) * var9;
         int var11 = var2 - var10;

         for (int var12 = 0; var12 < var7; var12++) {
            int var13 = var11 + var12 * (var8 + var9);
            QuestClient67.RewardSlot var15 = (QuestClient67.RewardSlot)var6.get(var12);
            drawRewardSlot(var0, var15, var13, var3, var8);
            if (var4 >= 0 && var5 >= 0 && inside(var4, var5, var13, var3, var8, var8)) {
               rewardHover = new QuestClient67.RewardHover(var15);
            }
         }

         if (var6.size() > var7) {
            int var16 = var11 - 34;
            int var17 = var3 + 6;
            var0.fill(var16, var17, var16 + 30, var17 + 13, -11375738);
            var0.fill(var16 + 1, var17 + 1, var16 + 29, var17 + 12, -15062208);
            pixelCenter(var0, "+" + (var6.size() - var7), var16 + 15, var17 + 4, -1577225);
         }
      }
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

   private static void drawRewardSlot(GuiGraphics var0, QuestClient67.RewardSlot var1, int var2, int var3, int var4) {
      QuestRows44.slot(var0, var1, var2, var3, var4);
   }

   private static void drawScaledItem(GuiGraphics var0, ItemStack var1, int var2, int var3, float var4) {
      if (var0 != null && var1 != null) {
         PoseStack var5 = var0.pose();
         var5.pushPose();

         try {
            var5.translate(var2, var3, 0.0);
            var5.scale(var4, var4, 1.0F);
            var0.renderItem(var1, 0, 0);
            var0.flush();
         } finally {
            var5.popPose();
         }
      }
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

   private static void drawEditor(GuiGraphics var0, int var1, int var2, int var3, int var4) {
      rewardHover = null;
      if (saving && System.currentTimeMillis() - saveStarted > 10000L) {
         saving = false;
         editorNotice = "NO SAVE CONFIRMATION - RETRY";
      }

      QuestEditorLayout11 var5 = QuestEditorLayout11.build(
         editorDraft, selectedQuest, questPage, conditionOffset, var1, var2, editorTab, pickerCategory, typePicker
      );
      panel(var0, var5.x, var5.y, var5.w, var5.h, "QUEST WORKSHOP");
      String var6 = editorTab.equals("GLOBAL") ? "MONTHLY" : (selectedDef() == null ? "DAILY" : selectedDef().cycle);
      NeonSkin.title(var0, editorTab.equals("GLOBAL") ? "Quest workshop / Schedule" : "Quest workshop / " + com.cobbleserverutils.client.ScheduleSkin.display(var6), var5.x + 22, var5.y + 16, 1.5f);
      NeonSkin.rule(var0, var5.x + 16, var5.y + 43, var5.w - 32);
      pixelLeft(
         var0,
         editorTab.equals("GLOBAL") ? "SHARED RESET TIMES AND EVENT DATES / ALL QUESTS" : QuestThemes14.subtitle(var6) + " / CREATE. REWARD. SCHEDULE.",
         var5.x + 24,
         var5.y + 55,
         -5847333
      );
      if (editorDraft != null) {
         studioPanel(var0, var5.x + 16, var5.bodyY, 252, var5.h - 124, -10168666);
         studioPanel(var0, var5.detailX, var5.bodyY, var5.detailW, var5.h - 150, -6702882);
         pixelLeft(var0, "YOUR QUESTS / " + QuestEditorLayout11.durationFilter, var5.x + 28, var5.bodyY + 14, -1452376);
         pixelCenter(
            var0,
            "PAGE " + (questPage + 1) + " / " + Math.max(1, (QuestEditorLayout11.visible(editorDraft).size() + 4) / 5),
            var5.x + 142,
            var5.y + var5.h - 102,
            -5784879
         );
         int var8 = var5.detailX + 14;
         int var9 = var5.bodyY;
         QuestDefinition67 var10 = selectedDef();
         if (typePicker) {
            pixelLeft(var0, "CHOOSE AN OBJECTIVE CATEGORY", var8, var9 + 16, -1452376);
         } else if (editorTab.equals("TOOLS")) {
            pixelLeft(var0, "QUEST REWARDS AND RESETS / ALL PLAYERS", var8, var9 + 20, -1452376);
            pixelLeft(var0, "Choose a target from 30 to 240 Wishes per reference month.", var8, var9 + 66, -4666145);
            pixelLeft(var0, "Preview payouts, apply to draft, then SAVE ALL.", var8, var9 + 134, -7217471);
            pixelLeft(var0, "Reset claims lets completed quests be claimed again.", var8, var9 + 204, -2835991);
            pixelLeft(var0, "Keeps progress. Already-paid rewards are never removed.", var8, var9 + 274, -4666145);
            pixelLeft(var0, "Reset all restarts progress AND claim eligibility for everyone.", var8, var9 + 330, -16729);
            pixelLeft(var0, "Includes offline players, all durations and Event quests.", var8, var9 + 400, -4666145);
            pixelLeft(var0, "Both reset actions are immediate and require a second click.", var8, var9 + 428, -4666145);
         } else if (editorTab.equals("GLOBAL")) {
            pixelLeft(var0, "GLOBAL SCHEDULE", var8, var9 + 16, -1452376);
            pixelLeft(var0, "Applies to every quest in each duration group.", var8, var9 + 46, -5784879);
            pixelLeft(var0, "DAILY / RESETS EACH DAY", var8, var9 + 114, QuestThemes14.accent("DAILY"));
            pixelLeft(var0, "WEEKLY / CHOOSE RESET DAY", var8, var9 + 176, QuestThemes14.accent("WEEKLY"));
            pixelLeft(var0, "MONTHLY / FIRST DAY OF MONTH", var8, var9 + 238, QuestThemes14.accent("MONTHLY"));
            pixelLeft(var0, "EVENT / SHARED WINDOW FOR ALL EVENT QUESTS", var8, var9 + 300, QuestThemes14.accent("EVENT"));
            String var19 = !editorDraft.event.enabled
               ? "PAUSED"
               : (
                  editorDraft.event.startsAtEpochMs > 0L && editorDraft.event.endsAtEpochMs > editorDraft.event.startsAtEpochMs
                     ? (
                        System.currentTimeMillis() < editorDraft.event.startsAtEpochMs
                           ? "SCHEDULED"
                           : (System.currentTimeMillis() >= editorDraft.event.endsAtEpochMs ? "ENDED" : "ACTIVE")
                     )
                     : "NEEDS START AND END DATES"
               );
            pixelLeft(var0, var19, var8 + 206, var9 + 330, var19.startsWith("NEEDS") ? -25213 : -5784879);
            pixelLeft(var0, "UTC DATES: YYYY-MM-DDTHH:MM", var8, var9 + 410, -5784879);
            pixelLeft(var0, "New start = fresh progress. Extend the end to keep progress.", var8, var9 + 440, -8151625);
         } else if (editorTab.equals("SCHEDULE") && var10 != null) {
            NeonSkin.card(var0, var8, var9 + 58, var5.detailW - 28, 54, QuestThemes14.neon(var10.cycle));
            pixelLeft(var0, truncate(var10.title, 62), var8 + 12, var9 + 76, -1182465);
            pixelLeft(var0, "SETTINGS FOR THIS QUEST ONLY", var8, var9 + 134, QuestThemes14.accent(var10.cycle));
            pixelLeft(var0, "Uses the shared reset times or event dates in Global Schedule.", var8, var9 + 204, -5784879);
            pixelLeft(
               var0,
               var10.cycle.equals("EVENT")
                  ? "All Event quests run together; selection weight is unused."
                  : "Higher weight increases its chance of appearing in the rotation.",
               var8,
               var9 + 294,
               -5784879
            );
            pixelLeft(var0, "ADVANCED / KEEP THIS ID STABLE TO PRESERVE PROGRESS", var8, var9 + 330, -8151625);
            pixelLeft(var0, "Manage shared times separately:", var8, var9 + 404, -5784879);
         } else if (var10 == null) {
            pixelLeft(var0, "USE + NEW QUEST TO CHOOSE AN OBJECTIVE.", var8, var9 + 150, -7217471);
         } else if (editorTab.equals("OBJECTIVE")) {
            QuestIcons12.draw(var0, QuestCatalog12.icon(var10.type), var8, var9 + 66, 2);
            pixelLeft(var0, QuestCatalog12.name(var10.type), var8 + 48, var9 + 84, -7217471);
            pixelLeft(var0, "QUEST NAME", var8, var9 + 128, -5784879);
            pixelLeft(var0, "PLAYER DESCRIPTION", var8, var9 + 198, -5784879);
            pixelLeft(var0, "HOW MANY?", var8, var9 + 276, -5784879);
            pixelLeft(var0, "Counts new actions while this quest is active.", var8, var9 + 352, -8151625);
         } else if (!editorTab.equals("REWARDS")) {
            if (editorTab.equals("FILTERS")) {
               pixelLeft(var0, "OPTIONAL / EVERY FILTER MUST MATCH", var8, var9 + 66, -7217471);
               if (!QuestCatalog12.pokemonFilters(var10.type)) {
                  pixelLeft(var0, "This objective counts all matching actions. No Pokemon filters.", var8, var9 + 120, -5784879);
               } else if (var10.conditions.isEmpty()) {
                  pixelLeft(var0, "Any Pokemon counts. Add filters to narrow the objective.", var8, var9 + 120, -5784879);
               } else {
                  pixelLeft(var0, "PROPERTY", var8, var9 + 96, -8151625);
                  pixelLeft(var0, "MATCH", var8 + 120, var9 + 96, -8151625);
                  pixelLeft(var0, "VALUE", var8 + 232, var9 + 96, -8151625);
               }

               pixelLeft(var0, "Species, type, shiny, level, form and labels are supported.", var8, var9 + 440, -8151625);
            }
         } else {
            pixelLeft(var0, "COMPLETION REWARDS", var8, var9 + 70, -1452376);
            if (editField.isEmpty() && filterMenu.isEmpty()) {
               for (int var11 = 0; var11 < 4; var11++) {
                  QuestWishClient52.icon(var0, var11, var8 + 8, var9 + 86 + var11 * 64, 42);
               }
            }

            for (int var18 = 0; var18 < 4; var18++) {
               pixelLeft(var0, "Click to edit. Zero disables this reward.", var8 + 64, var9 + 128 + var18 * 64, -8151625);
            }

            pixelLeft(var0, "Claim once per rotation. Currencies go to the bank.", var8, var9 + 404, -7217471);
            pixelLeft(var0, "PLAYER CARD PREVIEW", var8, var9 + 424, -8151625);
            if (editField.isEmpty() && filterMenu.isEmpty()) {
               drawQuestRewards(var0, previewQuest(var10), var8 + 390, var9 + 416, var3, var4);
            }

            pixelLeft(var0, truncate(QuestCatalog12.rewards(var10), 96), var8, var9 + 446, -1452376);
         }

         pixelLeft(
            var0,
            truncate(editorNotice.isEmpty() ? (dirty() ? "UNSAVED CHANGES" : "ALL CHANGES SAVED") : editorNotice, 138),
            var5.x + 20,
            var5.y + var5.h - 42,
            -1850758
         );
         pixelLeft(var0, "CTRL+S SAVE / ESC BACK", var5.x + 20, var5.y + var5.h - 26, -8151625);
      }

      for (QuestEditorLayout11.Control var14 : var5.controls) {
         String var16 = var14.label();
         if (var14.id().equals(resetArmed)) {
            var16 = "CONFIRM RESET FOR EVERYONE";
         }

         if (var14.id().equals("DELETE") && deleteArmed) {
            var16 = "CONFIRM?";
         }

         if (var14.id().equals("CLOSE") && closeArmed) {
            var16 = "DISCARD?";
         }

         if (var14.id().equals("SAVE") && saving) {
            var16 = "SAVING...";
         }

         if (var14.id().startsWith("PICK:")) {
            QuestCatalog12.Template var21 = QuestCatalog12.TEMPLATES.get(Integer.parseInt(var14.id().substring(5)));
            NeonSkin.card(var0, var14.x(), var14.y(), var14.w(), var14.h(), var14.contains(var3, var4) ? NeonSkin.Tone.MINT : NeonSkin.Tone.ICE);
            QuestIcons12.draw(
               var0,
               var21.type().equals("HATCH")
                  ? "EGG"
                  : (var21.type().equals("FOSSIL") ? "FOSSIL" : (var21.key().equals("SHINY") ? "STAR" : QuestCatalog12.icon(var21.type()))),
               var14.x() + 12,
               var14.y() + 14,
               2
            );
            pixelLeft(var0, var21.title(), var14.x() + 54, var14.y() + 20, -1182465);
            pixelLeft(var0, truncate(var21.hint(), 56), var14.x() + 12, var14.y() + 52, -5784879);
         } else if (var14.id().startsWith("CAT:")) {
            drawControl(var0, var14, var16, !editField.isEmpty() || saving);
            QuestIcons12.draw(var0, var14.id().substring(4), var14.x() + 8, var14.y() + 7, 1);
         } else if (var14.id().startsWith("ROW:")) {
            QuestDefinition67 var20 = editorDraft.quests.get(Integer.parseInt(var14.id().substring(4)));
            NeonSkin.row(var0, var14.x(), var14.y(), var14.w(), var14.h(), QuestThemes14.neon(var20.cycle),
               Integer.parseInt(var14.id().substring(4)) == selectedQuest || editField.isEmpty() && !saving && var14.contains(var3, var4));
            QuestIcons12.draw(var0, QuestCatalog12.icon(var20.type), var14.x() + 8, var14.y() + 12, 1);
            pixelLeft(var0, truncate(var20.title, 45), var14.x() + 32, var14.y() + 14, -1);
            pixelLeft(var0, var20.cycle + " / " + QuestCatalog12.category(var20.type), var14.x() + 32, var14.y() + 32, -5784879);
         } else {
            drawControl(var0, var14, truncate(var16, Math.max(4, (var14.w() - 16) / 4)), !editField.isEmpty() || saving);
         }
      }

      if (!editField.isEmpty()) {
         drawTextEditOverlay(var0, var1, var2, var3, var4);
      } else if (!filterMenu.isEmpty()) {
         drawFilterMenu(var0, var1, var2, var3, var4);
      } else if (editorDraft != null && editorTab.equals("FILTERS") && !typePicker) {
         for (QuestEditorLayout11.Control var15 : var5.controls) {
            if (var15.contains(var3, var4) && (var15.id().startsWith("KEY:") || var15.id().startsWith("VALUE:") || var15.id().startsWith("OP:"))) {
               int var17 = Integer.parseInt(var15.id().substring(var15.id().indexOf(58) + 1));
               drawFilterHelp(
                  var0, var15.id().startsWith("OP:") && var15.enabled() ? "OPERATOR" : selectedDef().conditions.get(var17).key, var3, var4, var1, var2
               );
               break;
            }
         }
      }

      if (editField.isEmpty() && filterMenu.isEmpty()) {
         drawRewardTooltip(var0, rewardHover, var3, var4, var1, var2);
      }

   }

   private static void studioPanel(GuiGraphics var0, int var1, int var2, int var3, int var4, int var5) {
      EditorSkin43.questStudioPanel(var0, var1, var2, var3, var4, var5);
   }

   private static void drawControl(GuiGraphics var0, QuestEditorLayout11.Control var1, String var2, boolean var3) {
      QuestControls44.draw(var0, var1, var2, var3);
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
         pixelLeft(var0, "EDIT " + editFieldLabel(), var6 + 22, var7 + 20, -1452376);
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

         pixelLeft(var0, "CTRL+A SELECT ALL / ARROWS MOVE / ENTER APPLY / ESC CANCEL", var6 + 22, var7 + 88, -7231297);

         for (QuestEditorLayout11.Control var12 : QuestEditorLayout11.textControls(var1, var2)) {
            drawControl(var0, var12, var12.label(), false);
         }

         var0.flush();
      } finally {
         var5.popPose();
      }
   }

   private static boolean handlePlayerModalClick(double var0, double var2, int var4, int var5) {
      if (com.cobbleserverutils.client.UiStyle36.modern()) return clickCelestialBoard(Board.of(var4, var5), var0, var2);
      int var6 = QuestLayout37.panelWidth(720, var4 - 36);
      int var7 = QuestLayout37.panelHeight(430, var5 - 28);
      int var8 = (var4 - var6) / 2;
      int var9 = (var5 - var7) / 2;
      int var10 = (var6 - 56) / 4;

      for (int var11 = 0; var11 < 4; var11++) {
         if (inside(var0, var2, var8 + 28 + var11 * var10, var9 + 48, var10 - 4, 30)) {
            playerTab = QuestThemes14.KINDS.get(var11);
            playerPage = 0;
            return true;
         }
      }

      List var14 = playerQuests();
      if (inside(var0, var2, var8 + 28, var9 + var7 - 42, 52, 26)) {
         playerPage = Math.max(0, playerPage - 1);
         return true;
      } else if (inside(var0, var2, var8 + var6 - 80, var9 + var7 - 42, 52, 26)) {
         playerPage = Math.min(Math.max(0, (var14.size() - 1) / QuestLayout37.pageSize()), playerPage + 1);
         return true;
      } else {
         for (int var12 = 0; var12 < QuestLayout37.pageSize() && playerPage * QuestLayout37.pageSize() + var12 < var14.size(); var12++) {
            QuestView67.Quest var13 = (QuestView67.Quest)var14.get(playerPage * QuestLayout37.pageSize() + var12);
            if (var13.complete && !var13.claimed && inside(var0, var2, var8 + var6 - 146, var9 + 96 + var12 * QuestLayout37.rowStep(), 106, 24)) {
               ClientPlayNetworking.send(new QuestRequest67("CLAIM:" + var13.cycle + ":" + var13.id));
               return true;
            }
         }

         if (inside(var0, var2, var8 + var6 / 2 - 70, var9 + var7 - 42, 140, 26)) {
            closeModal();
            return true;
         } else {
            return true;
         }
      }
   }

   private static boolean handleEditorClick(double var0, double var2, int var4, int var5) {
      if (QuestWishClient52.click(var0, var2, var4, var5)) {
         return true;
      } else if (!filterMenu.isEmpty()) {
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
         QuestEditorLayout11 var6 = QuestEditorLayout11.build(
            editorDraft, selectedQuest, questPage, conditionOffset, var4, var5, editorTab, pickerCategory, typePicker
         );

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
                     editorNotice = "BUDGET APPLIED TO DRAFT - SAVE ALL TO PUBLISH";
                  });
               } else if (!var9.equals("RESET_ALL") && !var9.equals("RESET_CLAIMS")) {
                  if (var9.equals("SYSTEM")) {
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
                     if (editorTab.equals("GLOBAL") || editorTab.equals("TOOLS")) {
                        editorTab = "SCHEDULE";
                     }
                  } else if (var9.equals("PREV")) {
                     questPage--;
                  } else if (var9.equals("NEXT")) {
                     questPage++;
                  } else if (var9.startsWith("TAB:")) {
                     editorTab = var9.substring(4);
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
                     pickerCategory = "COLLECTION";
                  } else if (var9.equals("COPY")) {
                     copyQuest();
                  } else if (var9.equals("DELETE")) {
                     if (deleteArmed) {
                        deleteQuest();
                        deleteArmed = false;
                     } else {
                        deleteArmed = true;
                        editorNotice = "CLICK CONFIRM TO DELETE THIS QUEST";
                     }
                  } else if (var9.equals("SAVE")) {
                     saveEditor();
                  } else if (var10 != null) {
                     if (var9.equals("EXTRA_REWARD")) {
                        ShopScreen67.editQuestReward(var10.extraReward, var1 -> {
                           var10.extraReward = var1;
                           editorNotice = "REWARD UPDATED - SAVE ALL TO APPLY";
                        });
                     } else if (var9.equals("REMOVE_REWARD")) {
                        var10.extraReward = null;
                     } else if (var9.equals("TYPE")) {
                        typePicker = true;
                        pickerNew = false;
                        pickerCategory = QuestCatalog12.category(var10.type);
                     } else if (var9.equals("ENABLED")) {
                        var10.enabled = !var10.enabled;
                     } else if (var9.equals("CYCLE")) {
                        var10.cycle = QuestThemes14.KINDS.get((QuestThemes14.KINDS.indexOf(var10.cycle) + 1) % 4);
                        if (!QuestEditorLayout11.durationFilter.equals("ALL")) {
                           QuestEditorLayout11.durationFilter = var10.cycle;
                        }

                        questPage = Math.max(0, QuestEditorLayout11.visible(editorDraft).indexOf(selectedQuest)) / 5;
                     } else if (var9.equals("TARGET-")) {
                        var10.target = Math.max(1, var10.target - 1);
                     } else if (var9.equals("TARGET+")) {
                        var10.target = Math.min(1000000, var10.target + 1);
                     } else if (var9.equals("WEIGHT-")) {
                        var10.weight = Math.max(1, var10.weight - 10);
                     } else if (var9.equals("WEIGHT+")) {
                        var10.weight = Math.min(1000000, var10.weight + 10);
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
                              ? QuestFilterOptions13.keys()
                              : (filterMenu.equals("OP") ? List.of("EQUALS", "CONTAINS") : QuestFilterOptions13.values(var10, var12));
                           filterX = Math.max(12, Math.min(var8.x(), var4 - 376));
                           filterY = Math.max(48, Math.min(var8.y() + var8.h() + 4, var5 - 360));
                        } else if (var9.startsWith("REMOVE:")) {
                           var10.conditions.remove(var18);
                           conditionOffset = Math.max(0, Math.min(conditionOffset, var10.conditions.size() - 4));
                        }
                     }
                  }
               } else {
                  if (dirty()) {
                     editorNotice = "SAVE OR DISCARD YOUR DRAFT BEFORE RESETTING";
                     return true;
                  }

                  if (resetArmed.equals(var9)) {
                     ClientPlayNetworking.send(new QuestRequest67(var9 + ":" + editorDraft.resetToken));
                     saving = true;
                     saveStarted = System.currentTimeMillis();
                     resetArmed = "";
                  } else {
                     resetArmed = var9;
                     editorNotice = "CLICK CONFIRM TO RESET FOR ALL PLAYERS";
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
      List var8 = QuestFilterOptions13.search(filterOptions, filterQuery);
      NeonSkin.popup(var0, var5, var6, var7, 310, NeonSkin.Tone.ICE);
      pixelLeft(var0, "SELECT " + filterMenu + " / ESC CLOSE", var5 + 12, var6 + 12, -1058132);
      NeonSkin.well(var0, var5 + 10, var6 + 28, var7 - 20, 23, "focus");
      pixelLeft(var0, filterQuery.isEmpty() ? "TYPE TO SEARCH..." : filterQuery, var5 + 18, var6 + 37, -4007441);

      for (int var9 = 0; var9 < 8 && filterPage * 8 + var9 < var8.size(); var9++) {
         String var10 = (String)var8.get(filterPage * 8 + var9);
         int var11 = var6 + 60 + var9 * 25;
         boolean var12 = inside(var3, var4, var5 + 10, var11, var7 - 20, 23);
         NeonSkin.row(var0, var5 + 10, var11, var7 - 20, 23, NeonSkin.Tone.ICE, var12);
         pixelLeft(var0, truncate(var10, 82), var5 + 18, var11 + 8, var10.equals("CUSTOM VALUE...") ? -1783936 : -2364417);
      }

      if (var8.isEmpty()) {
         pixelLeft(var0, "NO MATCHES", var5 + 18, var6 + 74, -4077611);
      }

      smallButton(var0, var5 + 10, var6 + 270, 54, 26, "<", var3, var4, filterPage > 0);
      smallButton(var0, var5 + var7 - 64, var6 + 270, 54, 26, ">", var3, var4, (filterPage + 1) * 8 < var8.size());
      pixelCenter(var0, "PAGE " + (filterPage + 1) + " / " + Math.max(1, (var8.size() + 7) / 8), var5 + var7 / 2, var6 + 280, -5257249);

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
      List var7 = QuestFilterOptions13.search(filterOptions, filterQuery);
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
                     var11.value = "";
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
      String[] var6 = QuestFilterOptions13.help(var1);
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
         editorNotice = "WAITING FOR SERVER SAVE CONFIRMATION";
      } else if (editorDraft != null && dirty() && !closeArmed) {
         closeArmed = true;
         editorNotice = "UNSAVED CHANGES - CLOSE AGAIN TO DISCARD OR SAVE";
      } else {
         closeModal();
      }
   }

   private static void addQuest() {
      QuestDefinition67 var0 = new QuestDefinition67();
      int var1 = editorDraft.quests.size() + 1;
      var0.id = uniqueId("cobblegacha:quest_" + var1);
      var0.title = "NEW QUEST " + var1;
      var0.description = "Catch a Pokemon.";
      var0.cycle = QuestEditorLayout11.durationFilter.equals("ALL") ? "DAILY" : QuestEditorLayout11.durationFilter;
      var0.type = "CAPTURE";
      var0.target = 1;
      editorDraft.quests.add(var0);
      selectedQuest = editorDraft.quests.size() - 1;
      questPage = Math.max(0, QuestEditorLayout11.visible(editorDraft).indexOf(selectedQuest)) / 5;
      conditionOffset = 0;
   }

   private static void copyQuest() {
      QuestDefinition67 var0 = selectedDef();
      if (var0 != null) {
         QuestDefinition67 var1 = var0.copy();
         var1.id = uniqueId(var0.id + "_copy");
         var1.title = truncate(var0.title + " COPY", 72);
         editorDraft.quests.add(var1);
         selectedQuest = editorDraft.quests.size() - 1;
         questPage = Math.max(0, QuestEditorLayout11.visible(editorDraft).indexOf(selectedQuest)) / 5;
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

         questPage = Math.max(0, QuestEditorLayout11.visible(editorDraft).indexOf(selectedQuest)) / 5;
         conditionOffset = 0;
      }
   }

   private static void addCondition(QuestDefinition67 var0) {
      if (var0.conditions == null) {
         var0.conditions = new ArrayList<>();
      }

      if (var0.conditions.size() >= 16) {
         editorNotice = "MAXIMUM 16 CONDITIONS PER QUEST";
      } else {
         QuestDefinition67.Condition var1 = new QuestDefinition67.Condition();
         var1.key = "LABEL";
         var1.operator = "CONTAINS";
         var1.value = "legendary";
         var0.conditions.add(var1);
         conditionOffset = Math.max(0, var0.conditions.size() - 4);
      }
   }

   private static String nextConditionKey(String var0) {
      List var1 = List.of("SPECIES", "TYPE", "LABEL", "SHINY", "MIN_LEVEL", "MAX_LEVEL", "FORM", "ASPECT");
      int var2 = var1.indexOf(upper(var0));
      return (String)var1.get((var2 + 1 + var1.size()) % var1.size());
   }

   private static void normalizeCondition(QuestDefinition67.Condition var0) {
      String var1 = upper(var0.key);
      if (var1.equals("SHINY")) {
         var0.operator = "EQUALS";
         var0.value = "true";
      } else if (var1.equals("MIN_LEVEL")) {
         var0.operator = "AT_LEAST";
         var0.value = "1";
      } else if (var1.equals("MAX_LEVEL")) {
         var0.operator = "AT_MOST";
         var0.value = "100";
      } else {
         var0.operator = "CONTAINS";
         if (var0.value == null || var0.value.isBlank() || var0.value.equals("true")) {
            var0.value = var1.equals("LABEL") ? "legendary" : "";
         }
      }
   }

   private static String nextOperator(QuestDefinition67.Condition var0) {
      String var1 = upper(var0.key);
      if (var1.equals("MIN_LEVEL")) {
         return "AT_LEAST";
      } else if (var1.equals("MAX_LEVEL")) {
         return "AT_MOST";
      } else if (var1.equals("SHINY")) {
         var0.value = truthy(var0.value) ? "false" : "true";
         return "EQUALS";
      } else {
         return "EQUALS".equals(upper(var0.operator)) ? "CONTAINS" : "EQUALS";
      }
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
               editorNotice = "INVALID UTC DATE: USE YYYY-MM-DDTHH:MM";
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
      if (editField.startsWith("COND:")) {
         return "FILTER VALUE";
      } else if (editField.equals("RSTONE")) {
         return "WISHSTONE REWARD";
      } else if (editField.equals("RWISH")) {
         return "WISH REWARD";
      } else if (editField.equals("RLIGHT")) {
         return "WISHLIGHT REWARD";
      } else {
         return editField.equals("RPRISM") ? "WISHPRISM REWARD" : editField;
      }
   }

   private static void saveEditor() {
      if (editorDraft != null && !saving) {
         String var0 = QuestEditorRules11.validate(editorDraft);
         if (!var0.isEmpty()) {
            editorNotice = var0;
         } else {
            try {
               String var1 = QuestTestService67.JSON.toJson(editorDraft);
               String var2 = Base64.getEncoder().encodeToString(var1.getBytes(StandardCharsets.UTF_8));
               if (var2.length() > 1048576) {
                  editorNotice = "CONFIG TOO LARGE - SHORTEN TEXT OR REMOVE UNUSED QUESTS";
                  return;
               }

               QuestWire17.pack("SAVE_EDITOR:" + var2);
               ClientPlayNetworking.send(new QuestRequest67("SAVE_EDITOR:" + var2));
               saving = true;
               saveStarted = System.currentTimeMillis();
               editorNotice = "SAVING...";
            } catch (Throwable var3) {
               editorNotice = "SAVE FAILED";
               System.err.println("[CobbleGacha] Quest editor save failed: " + var3);
            }
         }
      }
   }

   private static QuestDefinition67 selectedDef() {
      if (editorDraft != null && editorDraft.quests != null && !editorDraft.quests.isEmpty()) {
         selectedQuest = Math.max(0, Math.min(selectedQuest, editorDraft.quests.size() - 1));
         return editorDraft.quests.get(selectedQuest);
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

   private static void panel(GuiGraphics var0, int var1, int var2, int var3, int var4, String var5) {
      EditorSkin43.questPanel(var0, var1, var2, var3, var4, var5);
   }

   private static void button(GuiGraphics var0, int var1, int var2, int var3, int var4, String var5, int var6, int var7) {
      EditorSkin43.questButton(var0, var1, var2, var3, var4, var5, var6, var7);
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

   private static String dayName(int var0) {
      return switch (Math.max(1, Math.min(7, var0))) {
         case 1 -> "MON";
         case 2 -> "TUE";
         case 3 -> "WED";
         case 4 -> "THU";
         case 5 -> "FRI";
         case 6 -> "SAT";
         default -> "SUN";
      };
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

   private static boolean truthy(String var0) {
      String var1 = safe(var0).trim().toLowerCase(Locale.ROOT);
      return var1.equals("true") || var1.equals("yes") || var1.equals("1") || var1.equals("on");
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
