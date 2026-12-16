package com.cobbleserverutils.banner;

import com.cobbleserverutils.machine.BannerCheck;
import com.cobbleserverutils.client.NeonSkin;
import com.cobbleserverutils.client.BannerBuilderSkin41;
import com.cobbleserverutils.client.BannerToolbar26;
import com.cobbleserverutils.client.BannerToolbarBridge26;
import com.cobbleserverutils.client.EditorSkin43;
import com.cobbleserverutils.client.MenuEffects;
import com.cobbleserverutils.client.ProgressClient28;
import com.cobbleserverutils.client.WishClient27;
import com.cobbleserverutils.economy.ShopPicker68;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Base64;
import java.util.Comparator;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import com.cobbleserverutils.platform.client.networking.v1.ClientPlayNetworking;

public final class BannerEditorHooks {
   private static volatile boolean open;
   private static volatile int selectedIndex = -1;
   private static volatile int page;
   private static volatile String pendingSelectId = "";
   private static volatile String notice = "";
   private static volatile String mode = "MAIN";
   private static volatile String filter = "ALL";
   /** How the banner list is ordered; kept while the game runs. */
   private enum Order { DEFAULT("Default"), STATUS("Status"), NAME("A to Z"); final String label; Order(String label) { this.label = label; } }
   private static Order order = Order.DEFAULT;
   private static volatile boolean noticeOk = true;
   private static volatile long noticeUntil;
   private static double draftRate;
   private static boolean draftFifty;
   private static boolean builderCreate;
   private static String draftBannerId = "";
   private static int durationChoice = 3;
   private static int scheduleDelayChoice = 0;
   private static int scheduleDurationChoice = 3;
   private static String draftName = "NEW BANNER";
   private static String draftTexture = "cobbleserverutils:textures/gui/banner_standard.png";
   private static String builderTab = "POKEMON";
   private static String inputTarget = "";
   private static final ArrayList<BannerEditorHooks.DraftEntry> draftPokemon = new ArrayList<>();
   private static final ArrayList<BannerEditorHooks.DraftEntry> draftItems = new ArrayList<>();
   private static int builderPage;
   private static int searchPage;
   private static int imagePage;
   private static String searchQuery = "";
   private static String searchType = "POKEMON";
   private static String searchSource = "ALL";
   private static final ArrayList<String> searchSources = new ArrayList<>(List.of("ALL", "cobblemon"));
   private static final ArrayList<BannerEditorHooks.SearchEntry> searchResults = new ArrayList<>();
   private static final int[] draftIvMin = new int[]{0, 0, 0, 0, 3};
   private static final int[] draftIvMax = new int[]{0, 0, 0, 0, 6};
   private static int autoSlots = 3;
   private static int autoUpcoming = 9;
   private static int autoDurationChoice = 3;
   private static int pityEpic = 10;
   private static int pityUltra = 30;
   private static int pityLegendary = 90;
   private static volatile boolean dailyRewardEnabled = true;
   private static final ArrayList<BannerEditorHooks.DailyDraftEntry> dailyRewards = new ArrayList<>();
   private static int dailyPage;
   private static boolean dailySearchActive;
   private static int dailyEditIndex = -1;
   private static int dailyEditMin = 1;
   private static int dailyEditMax = 1;
   private static int dailyEditWeight = 100;
   private static int itemAmountIndex = -1;
   private static int itemAmountMin = 1;
   private static int itemAmountMax = 1;
   private static long autoDurationMs = 86400000L;
   private static final long[] DURATIONS = new long[]{3600000L, 21600000L, 43200000L, 86400000L, 259200000L, 604800000L};
   private static final String[] DURATION_NAMES = new String[]{"1 HOUR", "6 HOURS", "12 HOURS", "1 DAY", "3 DAYS", "7 DAYS"};
   private static final long[] DELAYS = new long[]{3600000L, 21600000L, 43200000L, 86400000L, 259200000L, 604800000L};
   private static final String[] RARITIES = new String[]{"common", "rare", "epic", "ultra", "legendary"};
   private static final Map<Integer, BannerEditorHooks.CatalogBanner> catalog = new LinkedHashMap<>();
   private static volatile long catalogSyncAtMs;
   private static volatile boolean init;
   private static Field clientBannersField;
   private static Field cachedPoolsField;
   private static Field cbIndex;
   private static Field cbId;
   private static Field cbName;
   private static Field cbTexture;
   private static Field cbPermanent;
   private static Field cbRemaining;
   private static Field cbAccent;
   private static Field cbFifty;
   private static Field cbMultiplier;
   private static Field peName;
   private static Field peFeatured;
   private static Field pePokemon;
   private static Method peGetStack;
   private static Method drawBannerTexture;
   private static Method drawPixelText;
   private static Method drawPixelTextCentered;
   private static Method drawItem;
   private static Method fill;
   private static Method createPokemonStackFromId;
   private static Method resolveItemStack;

   private BannerEditorHooks() {
   }

   public static boolean acceptControl(String var0) {
      if (PokemonEntrySettingsHooks.acceptControl(var0)) {
         return true;
      } else if (var0 != null && var0.startsWith("@CBEDITOR|")) {
         String var1 = var0.substring("@CBEDITOR|".length());
         if (var1.startsWith("OPEN")) {
            open = true;
            page = 0;
            selectedIndex = -1;
            mode = "MAIN";
            filter = "ALL";
            notice = "";
            requestCatalog();
            sendActionRaw("DAILYCONFIG", false);
         } else if (var1.startsWith("CLOSE")) {
            open = false;
         } else if (var1.startsWith("CATALOG|")) {
            acceptCatalog(var1.substring("CATALOG|".length()));
         } else if (var1.startsWith("DETAIL|")) {
            acceptDetail(var1.substring("DETAIL|".length()));
         } else if (var1.startsWith("SEARCH|")) {
            acceptSearch(var1.substring("SEARCH|".length()));
         } else if (var1.startsWith("SEARCHSOURCES|")) {
            acceptSearchSources(var1.substring("SEARCHSOURCES|".length()));
         } else if (var1.startsWith("AUTOCONFIG|")) {
            acceptAutoConfig(var1.substring("AUTOCONFIG|".length()));
         } else if (var1.startsWith("PITYCONFIG|")) {
            acceptPityConfig(var1.substring("PITYCONFIG|".length()));
         } else if (var1.startsWith("DAILYCONFIG|")) {
            acceptDailyConfig(var1.substring("DAILYCONFIG|".length()));
         } else if (var1.startsWith("RESULT|")) {
            String[] var2 = var1.split("\\|", 5);
            noticeOk = var2.length > 1 && var2[1].equalsIgnoreCase("OK");
            notice = var2.length > 2 ? var2[2] : "Action complete";
            noticeUntil = System.currentTimeMillis() + 3500L;
            if (var2.length > 3 && !var2[3].isBlank()) {
               pendingSelectId = var2[3];
            }

            mode = "MAIN";
            inputTarget = "";
            finished(noticeOk, var2.length > 3 ? var2[3] : "");
         }

         return true;
      } else {
         return false;
      }
   }

   private static void acceptCatalog(String var0) {
      try {
         LinkedHashMap var1 = new LinkedHashMap();
         if (var0 != null && !var0.isBlank()) {
            for (String var5 : var0.split(";")) {
               if (!var5.isBlank()) {
                  String[] var6 = var5.split(",", 13);
                  if (var6.length >= 13) {
                     int var7 = Integer.parseInt(var6[0]);
                     boolean var8 = "1".equals(var6[1]);
                     long var9 = Long.parseLong(var6[2]);
                     int var11 = Integer.parseInt(var6[3]);
                     boolean var12 = "1".equals(var6[4]);
                     double var13 = Double.parseDouble(var6[5]);
                     long var15 = Long.parseLong(var6[6]);
                     boolean var17 = "1".equals(var6[7]);
                     long var18 = Long.parseLong(var6[8]);
                     String var20 = unb64(var6[9]);
                     String var21 = unb64(var6[10]);
                     String var22 = unb64(var6[11]);
                     String var23 = unb64(var6[12]);
                     var1.put(var7, new BannerEditorHooks.CatalogBanner(var7, var20, var21, var22, var8, var9, var11, var12, var13, var15, var17, var18, var23));
                  }
               }
            }
         }

         synchronized (catalog) {
            catalog.clear();
            catalog.putAll(var1);
            catalogSyncAtMs = System.currentTimeMillis();
         }

         page = 0;
         featuredRequestedAt = 0;
      } catch (Throwable var26) {
         System.err.println("[CobbleGacha] Banner Editor catalog parse failed: " + var26);
         localNotice(false, "Could not load full banner catalog");
      }
   }

   private static void acceptDetail(String var0) {
      label21: {
         try {
            String[] var1 = var0.split("\\|", 9);
            if (var1.length < 8) {
               break label21;
            }

            String var2 = unb64(var1[0]);
            draftBannerId = var2;
            draftName = unb64(var1[1]);
            draftTexture = unb64(var1[2]);
            draftRate = Double.parseDouble(var1[3]);
            draftFifty = Boolean.parseBoolean(var1[4]);
            durationChoice = nearestDuration(Long.parseLong(var1[5]));
            draftPokemon.clear();
            draftItems.clear();
            resetIvDefaults();
            parseDraftSpec(unb64(var1[6]), false, draftPokemon);
            parseDraftSpec(unb64(var1[7]), true, draftItems);
            if (var1.length > 8) {
               parseIvSpec(unb64(var1[8]));
            }

            builderCreate = false;
            builderTab = initialRewardTab();
            builderPage = 0;
            inputTarget = "";
            mode = "BUILDER";
            draftMode = "";
            draftFacts = null;
            ask("BANNER_STATUS", draftBannerId, "", "EDITOR");
         } catch (Throwable var3) {
            System.err.println("[CobbleGacha] Banner Editor detail parse failed: " + var3);
            localNotice(false, "Could not open banner builder");
            mode = "MAIN";
         }

         WishClient27.detail(var0);
         return;
      }

      WishClient27.detail(var0);
   }

   private static void parseDraftSpec(String var0, boolean var1, List<BannerEditorHooks.DraftEntry> var2) {
      if (var0 != null && !var0.isBlank()) {
         for (String var6 : var0.split(";")) {
            String[] var7 = var6.split("~", 5);
            if (var7.length >= 2) {
               int var8 = var1 && var7.length > 2 ? parseInt(var7[2], 1) : 1;
               int var9 = var1 && var7.length > 3 ? parseInt(var7[3], var8) : var8;
               var2.add(new BannerEditorHooks.DraftEntry(var7[0], var7[1], !var1 && var7.length > 2 && var7[2].equals("1"), var1, var8, var9));
            }
         }
      }
   }

   private static void resetIvDefaults() {
      for (int var0 = 0; var0 < 5; var0++) {
         draftIvMin[var0] = 0;
         draftIvMax[var0] = 0;
      }

      draftIvMin[4] = 3;
      draftIvMax[4] = 6;
   }

   private static void parseIvSpec(String var0) {
      if (var0 != null && !var0.isBlank()) {
         for (String var4 : var0.split(";")) {
            String[] var5 = var4.split("~", 3);
            if (var5.length >= 3) {
               int var6 = rarityIndex(var5[0]);
               if (var6 >= 0) {
                  int var7 = Math.max(0, Math.min(6, parseInt(var5[1], draftIvMin[var6])));
                  int var8 = Math.max(0, Math.min(6, parseInt(var5[2], draftIvMax[var6])));
                  if (var8 < var7) {
                     var8 = var7;
                  }

                  draftIvMin[var6] = var7;
                  draftIvMax[var6] = var8;
               }
            }
         }
      }
   }

   private static int parseInt(String var0, int var1) {
      try {
         return Integer.parseInt(var0);
      } catch (Throwable var3) {
         return var1;
      }
   }

   private static void acceptSearch(String var0) {
      try {
         String[] var1 = var0.split("\\|", 2);
         String var2 = var1.length > 0 ? var1[0] : "POKEMON";
         String var3 = var1.length > 1 ? var1[1] : "";
         if (!var2.equalsIgnoreCase(searchType)) {
            return;
         }

         searchResults.clear();
         if (!var3.isBlank()) {
            for (String var7 : var3.split(";")) {
               String[] var8 = var7.split(",", 2);
               if (var8.length >= 1) {
                  searchResults.add(new BannerEditorHooks.SearchEntry(unb64(var8[0]), var8.length > 1 ? var8[1] : "rare"));
               }
            }
         }

         searchPage = 0;
      } catch (Throwable var9) {
         localNotice(false, "Search results failed");
      }
   }

   private static void acceptSearchSources(String var0) {
      try {
         ArrayList var1 = new ArrayList();
         var1.add("ALL");
         if (var0 != null && !var0.isBlank()) {
            for (String var5 : var0.split(",")) {
               String var6 = var5 == null ? "" : var5.trim().toLowerCase(Locale.ROOT);
               if (!var6.isBlank() && !var6.equals("all") && !var1.contains(var6)) {
                  var1.add(var6);
               }
            }
         }

         searchSources.clear();
         searchSources.addAll(var1);
         boolean var8 = searchSources.stream().anyMatch(var0x -> var0x.equalsIgnoreCase(searchSource));
         if (!var8) {
            searchSource = "ALL";
         }
      } catch (Throwable var7) {
         searchSources.clear();
         searchSources.add("ALL");
         searchSources.add("cobblemon");
         searchSource = "ALL";
      }
   }

   private static void acceptAutoConfig(String var0) {
      try {
         String[] var1 = var0.split("\\|", 3);
         autoSlots = Math.max(1, Math.min(3, parseInt(var1.length > 0 ? var1[0] : "3", 3)));
         autoUpcoming = Math.max(0, Math.min(30, parseInt(var1.length > 1 ? var1[1] : "9", 9)));
         autoDurationMs = Math.max(3600000L, parseLongLocal(var1.length > 2 ? var1[2] : "86400000", 86400000L));
         autoDurationChoice = nearestDuration(autoDurationMs);
         mode = "AUTO";
         inputTarget = "";
      } catch (Throwable var2) {
         localNotice(false, "Could not load auto scheduler settings");
      }
   }

   private static void acceptPityConfig(String var0) {
      try {
         String[] var1 = var0.split("\\|", 3);
         pityEpic = Math.max(1, Math.min(999, parseInt(var1.length > 0 ? var1[0] : "10", 10)));
         pityUltra = Math.max(1, Math.min(999, parseInt(var1.length > 1 ? var1[1] : "30", 30)));
         pityLegendary = Math.max(1, Math.min(999, parseInt(var1.length > 2 ? var1[2] : "90", 90)));
         mode = "PITY";
         inputTarget = "";
      } catch (Throwable var2) {
         localNotice(false, "Could not load pity settings");
      }
   }

   private static void acceptDailyConfig(String var0) {
      try {
         String[] var1 = var0.split("\\|", 2);
         dailyRewardEnabled = Boolean.parseBoolean(var1.length > 0 ? var1[0].trim() : "true");
         dailyRewards.clear();
         String var2 = var1.length > 1 ? unb64(var1[1]) : "";
         if (!var2.isBlank()) {
            for (String var6 : var2.split(";")) {
               if (var6 != null && !var6.isBlank()) {
                  String[] var7 = var6.split("~", -1);
                  if (var7.length >= 4) {
                     String var8 = var7[0].trim();
                     int var9 = Math.max(1, Math.min(64, parseInt(var7[1], 1)));
                     int var10 = Math.max(var9, Math.min(64, parseInt(var7[2], var9)));
                     int var11 = Math.max(1, Math.min(1000, parseInt(var7[3], 100)));
                     if (!var8.isBlank()) {
                        dailyRewards.add(new BannerEditorHooks.DailyDraftEntry(var8, var9, var10, var11));
                     }
                  }
               }
            }
         }

         dailyPage = 0;
         dailyEditIndex = -1;
         if (mode.equals("DAILY")) {
            inputTarget = "";
         }
      } catch (Throwable var12) {
         localNotice(false, "Could not load daily reward settings");
      }
   }

   private static long parseLongLocal(String var0, long var1) {
      try {
         return Long.parseLong(var0);
      } catch (Throwable var4) {
         return var1;
      }
   }

   private static String unb64(String var0) {
      try {
         return new String(Base64.getUrlDecoder().decode(var0), StandardCharsets.UTF_8);
      } catch (Exception var2) {
         return "";
      }
   }

   private static String b64(String var0) {
      return Base64.getUrlEncoder().withoutPadding().encodeToString((var0 == null ? "" : var0).getBytes(StandardCharsets.UTF_8));
   }

   public static boolean isOpen() {
      return open;
   }

   public static void close() {
      open = false;
   }

   public static boolean handleGlobalClick(double var0, double var2, int var4, int var5, int var6) {
      if (var4 == 0) com.cobbleserverutils.client.NeonSkin.press(var0, var2);
      if (PokemonSettingsUi375.isOpen()) {
         return PokemonSettingsUi375.click(var0, var2, var5, var6);
      } else if (!open) {
         return false;
      } else if (var4 != 0) {
         return true;
      } else {
         try {
            List var7 = banners();
            if (var7.isEmpty()) {
               return true;
            } else {
               applyPendingSelection(var7);
               BannerEditorHooks.ViewBanner var8 = selected(var7);
               if (!mode.equals("MAIN")) {
                  return handleSubscreenClick(var0, var2, var5, var6, var8);
               } else if (BannerToolbarBridge26.inside(var0, var2, var5 - 88, 12, 72, 22, var5)) {
                  open = false;
                  return true;
               } else {
                  byte var9 = 16;
                  int var10 = BannerToolbar26.bodyBase(var5);
                  if (BannerToolbarBridge26.inside(var0, var2, var9, var10, 112, 18, var5)) {
                     filter = "ALL";
                     page = 0;
                     ensureSelected(filtered(var7));
                     return true;
                  } else if (BannerToolbarBridge26.inside(var0, var2, var9 + 118, var10, 112, 18, var5)) {
                     filter = "ACTIVE";
                     page = 0;
                     ensureSelected(filtered(var7));
                     return true;
                  } else if (BannerToolbar26.layout(var5).get("SCHEDULED").contains(var0, var2)) {
                     filter = "SCHEDULED";
                     page = 0;
                     ensureSelected(filtered(var7));
                     return true;
                  } else if (BannerToolbarBridge26.inside(var0, var2, var9 + 236, var10, 190, 18, var5)) {
                     mode = "AUTO";
                     inputTarget = "";
                     sendActionRaw("AUTOCONFIG", false);
                     return true;
                  } else if (BannerToolbarBridge26.inside(var0, var2, var9 + 432, var10, 132, 18, var5)) {
                     mode = "PITY";
                     inputTarget = "";
                     sendActionRaw("PITYCONFIG", false);
                     return true;
                  } else if (BannerToolbarBridge26.inside(var0, var2, var9 + 570, var10, 110, 18, var5)) {
                     mode = "DAILY";
                     inputTarget = "";
                     dailyPage = 0;
                     dailySearchActive = false;
                     dailyEditIndex = -1;
                     sendActionRaw("DAILYCONFIG", false);
                     return true;
                  } else {
                     List var13 = filtered(var7);
                     ensureSelected(var13);
                     var8 = selected(var7);
                     MainPage layout = MainPage.of(var5, var6, var13.size());
                     page = Math.max(0, Math.min(page, layout.pages() - 1));
                     if (layout.sort().contains(var0, var2)) {
                        order = Order.values()[(order.ordinal() + 1) % Order.values().length];
                        page = 0;
                        return true;
                     }
                     if (layout.previous().contains(var0, var2)) {
                        page = Math.max(0, page - 1);
                        return true;
                     }
                     if (layout.next().contains(var0, var2)) {
                        page = Math.min(layout.pages() - 1, page + 1);
                        return true;
                     }
                     for (int row = 0; row < layout.perPage() && page * layout.perPage() + row < var13.size(); row++) {
                        if (layout.row(row).contains(var0, var2)) {
                           selectedIndex = ((BannerEditorHooks.ViewBanner)var13.get(page * layout.perPage() + row)).index;
                           return true;
                        }
                     }
                     if (layout.create().contains(var0, var2)) {
                        openCreate(var7);
                        return true;
                     }
                     for (int button = 0; button < 7; button++) {
                        if (!layout.action(button).contains(var0, var2)) continue;
                        String id = var8.id;
                        switch (button) {
                           case 0 -> {
                              mode = "BUILDER_LOADING";
                              sendActionRaw("DETAIL|" + id, false);
                           }
                           case 1 -> {
                              starting = id;
                              saveSent = false;
                              sendAction("START|" + id);
                           }
                           case 2 -> {
                              if (var8.permanent) {
                                 localNotice(false, "Permanent banners cannot be scheduled");
                              } else {
                                 mode = "SCHEDULE";
                                 scheduleDelayChoice = 0;
                                 scheduleDurationChoice = nearestDuration(var8.defaultDurationMs);
                              }
                           }
                           case 3 -> mode = "DUPLICATE";
                           case 4 -> sendAction("STOP|" + id);
                           case 5 -> previewSelected(var8);
                           default -> mode = "DELETE";
                        }
                        return true;
                     }
                     return true;
                  }
               }
            }
         } catch (Throwable var27) {
            System.err.println("[CobbleGacha] Banner Editor click failed: " + var27);
            localNotice(false, "Editor click failed");
            return true;
         }
      }
   }

   private static void openCreate(List<BannerEditorHooks.ViewBanner> var0) {
      PokemonEntrySettingsHooks.onOpenCreate();
      builderCreate = true;
      draftBannerId = "";
      draftName = "";
      draftRate = 1.5;
      draftFifty = false;
      durationChoice = 3;
      draftPokemon.clear();
      draftItems.clear();
      resetIvDefaults();
      builderTab = initialRewardTab();
      builderPage = 0;
      inputTarget = "NAME";
      draftTexture = "cobbleserverutils:textures/gui/banner_standard.png";

      for (BannerEditorHooks.ViewBanner var2 : var0) {
         if (var2.permanent && !var2.texture.isBlank()) {
            draftTexture = var2.texture;
            break;
         }
      }

      mode = "BUILDER";
      draftMode = "DRAFT";
      draftFacts = null;
      WishClient27.newDraft();
   }

   private static boolean handleSubscreenClick(double var0, double var2, int var4, int var5, BannerEditorHooks.ViewBanner var6) throws Exception {
      if (mode.equals("BUILDER") || mode.equals("BUILDER_LOADING")) {
         return handleBuilderClick(var0, var2, var4, var5);
      } else if (mode.equals("ITEM_AMOUNT")) {
         return handleItemAmountClick(var0, var2, var4, var5);
      } else if (mode.equals("DAILY")) {
         return handleDailyClick(var0, var2, var4, var5);
      } else if (mode.equals("DAILY_REWARD")) {
         return handleDailyRewardClick(var0, var2, var4, var5);
      } else if (mode.equals("SEARCH_POKEMON") || mode.equals("SEARCH_ITEM")) {
         return handleSearchClick(var0, var2, var4, var5);
      } else if (mode.equals("IMAGE")) {
         return handleImageClick(var0, var2, var4, var5);
      } else if (mode.equals("IV")) {
         return handleIvClick(var0, var2, var4, var5);
      } else if (mode.equals("AUTO")) {
         return handleAutoClick(var0, var2, var4, var5);
      } else if (mode.equals("PITY")) {
         return handlePityClick(var0, var2, var4, var5);
      } else {
         int var7 = Math.min(620, var4 - 80);
         int var8 = Math.min(390, var5 - 100);
         int var9 = (var4 - var7) / 2;
         int var10 = (var5 - var8) / 2;
         if (!inside(var0, var2, var9 + var7 - 34, var10 + 7, 24, 20) && !inside(var0, var2, var9 + 18, var10 + var8 - 42, 110, 24)) {
            String var11 = var6.id;
            if (mode.equals("SCHEDULE")) {
               int var12 = var9 + 34;
               int var13 = var10 + 120;
               if (inside(var0, var2, var12 + 250, var13, 42, 22)) {
                  scheduleDelayChoice = (scheduleDelayChoice + DELAYS.length - 1) % DELAYS.length;
                  return true;
               }

               if (inside(var0, var2, var12 + 298, var13, 42, 22)) {
                  scheduleDelayChoice = (scheduleDelayChoice + 1) % DELAYS.length;
                  return true;
               }

               if (inside(var0, var2, var12 + 250, var13 + 48, 42, 22)) {
                  scheduleDurationChoice = (scheduleDurationChoice + DURATIONS.length - 1) % DURATIONS.length;
                  return true;
               }

               if (inside(var0, var2, var12 + 298, var13 + 48, 42, 22)) {
                  scheduleDurationChoice = (scheduleDurationChoice + 1) % DURATIONS.length;
                  return true;
               }

               if (inside(var0, var2, var9 + var7 - 160, var10 + var8 - 42, 142, 24)) {
                  sendAction("SCHEDULE|" + var11 + "|" + DELAYS[scheduleDelayChoice] + "|" + DURATIONS[scheduleDurationChoice]);
                  return true;
               }
            } else if (mode.equals("DUPLICATE")) {
               if (inside(var0, var2, var9 + var7 - 190, var10 + var8 - 42, 172, 24)) {
                  sendAction("DUPLICATE|" + var11);
                  return true;
               }
            } else if (mode.equals("DELETE") && inside(var0, var2, var9 + var7 - 190, var10 + var8 - 42, 172, 24)) {
               sendAction("DELETE|" + var11);
               return true;
            }

            return true;
         } else {
            mode = "MAIN";
            return true;
         }
      }
   }

   // ------------------------------------------------------------------ availability and the banner check

   private static final int STATUS_W = 130, CHECK_W = 132;
   /** DRAFT, MANUAL ("Scheduled") or AUTO as chosen in the editor; empty until the server has told. Saved with the banner. */
   private static String draftMode = "";
   private static BannerCheck.Facts draftFacts;
   private static boolean saveSent;
   private static String starting = "";

   private static int statusX(int left, int width) { return left + width - 452; }
   private static int checkX(int left, int width) { return left + width - 314; }

   private static void ask(String action, String id, String value, String why) {
      var request = new com.cobbleserverutils.machine.MachineWire.Request();
      request.action = action;
      request.id = id;
      request.value = value;
      request.query = why;
      com.cobbleserverutils.machine.client.MachineScreen.sender.accept(request);
   }

   private static void cycleMode() {
      if (draftMode.isEmpty() || draftFacts != null && draftFacts.permanent) return;
      draftMode = switch (draftMode) { case "DRAFT" -> "MANUAL"; case "MANUAL" -> "AUTO"; default -> "DRAFT"; };
   }

   private static String modeHint() {
      if (draftFacts != null && draftFacts.permanent) return "This banner is always on.";
      return switch (draftMode) {
         case "DRAFT" -> "Draft: hidden from players and cannot start. Applied when you save.";
         case "MANUAL" -> "Scheduled: runs when you start or schedule it. Applied when you save.";
         case "AUTO" -> "Automatic: takes part in the rotation. Applied when you save.";
         default -> "Asking the server...";
      };
   }

   private static void showReport(boolean editor, BannerCheck.Facts facts) {
      if (editor && !draftMode.isEmpty()) facts.mode = draftMode;
      var draft = editor ? rewardsForCheck(facts.pokemon) : null;
      com.cobbleserverutils.machine.client.BannerCheckScreen.show(editor ? draftName : facts.name, BannerCheck.run(draft, facts), editor);
   }

   private static BannerCheck.Draft rewardsForCheck(boolean pokemon) {
      var rewards = new ArrayList<BannerCheck.Reward>();
      for (DraftEntry entry : draftPokemon) {
         String problem = "", base = PokemonVariantCatalog24.baseId(entry.id).trim().toLowerCase(Locale.ROOT);
         if (pokemon) try {
            var id = net.minecraft.resources.ResourceLocation.parse(base.contains(":") ? base : "cobblemon:" + base);
            if (com.cobblemon.mod.common.api.pokemon.PokemonSpecies.getByIdentifier(id) == null) problem = "unknown";
         } catch (RuntimeException invalid) {
            problem = "unknown";
         }
         String name = base.substring(base.indexOf(':') + 1).replace('_', ' ');
         if (!name.isEmpty()) name = Character.toUpperCase(name.charAt(0)) + name.substring(1);
         rewards.add(new BannerCheck.Reward(BannerCheck.tier(entry.rarity), name, true, entry.rateUp, problem));
      }
      var registries = net.minecraft.client.Minecraft.getInstance().level.registryAccess();
      for (DraftEntry entry : draftItems) {
         String name = BannerItemStacks.encoded(entry.id) ? "A custom item" : entry.id, problem = "";
         try {
            var stack = BannerItemStacks.parse(entry.id, registries);
            if (stack.isEmpty()) problem = "missing";
            else name = stack.getHoverName().getString();
         } catch (Exception missing) {
            problem = "missing";
         }
         rewards.add(new BannerCheck.Reward(BannerCheck.tier(entry.rarity), name, false, entry.featured(), problem));
      }
      return new BannerCheck.Draft(draftName, draftFifty, rewards);
   }

   /** The server's answer to ask(...). The session says why it was asked. */
   public static void acceptFacts(com.cobbleserverutils.machine.MachineWire.View view) {
      String why = view.session;
      if (view.banner == null) {
         localNotice(false, view.message);
         noticeUntil = System.currentTimeMillis() + 6000L;
         return;
      }
      boolean same = mode.equals("BUILDER") && view.banner.id.equals(builderCreate ? "" : draftBannerId);
      switch (why) {
         case "EDITOR" -> {
            if (!same) return;
            draftFacts = view.banner;
            draftMode = view.banner.mode;
         }
         case "REPORT" -> {
            if (!same) return;
            if (!builderCreate) draftFacts = view.banner;
            if (draftMode.isEmpty()) draftMode = view.banner.mode;
            String saved = view.banner.mode;
            showReport(true, view.banner);
            view.banner.mode = saved;
         }
         case "SAVED", "MODE" -> {
            if (why.equals("MODE")) {
               requestCatalog();
               localNotice(true, view.banner.name + " is now " + BannerCheck.modeName(view.banner.mode));
            }
            // A draft may be unfinished; anything players can reach should work.
            if (!view.banner.permanent && view.banner.mode.equals("DRAFT")) return;
            if (BannerCheck.broken(BannerCheck.run(null, view.banner))) showReport(false, view.banner);
         }
         case "STARTED", "NOT_STARTED" -> {
            var found = BannerCheck.run(null, view.banner);
            if (why.equals("NOT_STARTED") && !found.isEmpty() || BannerCheck.broken(found)) showReport(false, view.banner);
         }
         default -> {}
      }
   }

   /** After a save the chosen availability follows, since only the server knows a new banner's name. */
   private static void finished(boolean done, String id) {
      boolean saved = saveSent;
      String started = starting;
      saveSent = false;
      starting = "";
      if (saved && done && !id.isBlank()) {
         boolean changed = !draftMode.isEmpty() && (draftFacts == null || !draftFacts.permanent)
               && !draftMode.equals(draftFacts == null ? "DRAFT" : draftFacts.mode);
         ask(changed ? "BANNER_MODE" : "BANNER_STATUS", id, draftMode, changed ? "MODE" : "SAVED");
      } else if (!started.isEmpty()) {
         ask("BANNER_STATUS", started, "", done ? "STARTED" : "NOT_STARTED");
      }
   }

   private static int[] builderBox(int var0, int var1) {
      int var2 = Math.min(920, var0 - 36);
      int var3 = Math.min(540, var1 - 36);
      return new int[]{(var0 - var2) / 2, (var1 - var3) / 2, var2, var3};
   }

   private static boolean handleBuilderClick(double var0, double var2, int var4, int var5) {
      if (WishClient27.builderClick(var0, var2, var4, var5)) {
         return true;
      } else if (PokemonEntrySettingsHooks.handleBuilderClick(var0, var2, var4, var5)) {
         return true;
      } else if (mode.equals("BUILDER_LOADING")) {
         mode = "MAIN";
         return true;
      } else {
         int[] var7 = builderBox(var4, var5);
         int var8 = var7[0];
         int var9 = var7[1];
         int var10 = var7[2];
         int var11 = var7[3];
         if (!inside(var0, var2, var8 + var10 - 34, var9 + 7, 24, 20) && !inside(var0, var2, var8 + 16, var9 + var11 - 38, 92, 22)) {
            int var12 = var8 + 24;
            int var13 = var9 + 54;
            if (inside(var0, var2, var12 + 110, var13 - 3, 300, 22)) {
               inputTarget = "NAME";
               return true;
            } else if (inside(var0, var2, var12 + 110, var13 + 30, 160, 24)) {
               mode = "IMAGE";
               imagePage = 0;
               inputTarget = "";
               return true;
            } else if (inside(var0, var2, var12 + 110, var13 + 64, 26, 22)) {
               draftRate = Math.max(1.0, Math.round((draftRate - 0.05) * 100.0) / 100.0);
               return true;
            } else if (inside(var0, var2, var12 + 318, var13 + 64, 26, 22)) {
               draftRate = Math.min(10.0, Math.round((draftRate + 0.05) * 100.0) / 100.0);
               return true;
            } else if (inside(var0, var2, var12 + 110, var13 + 96, 82, 22)) {
               draftFifty = !draftFifty;
               return true;
            } else if (inside(var0, var2, var12 + 110, var13 + durationOffset(), 26, 22)) {
               durationChoice = (durationChoice + DURATIONS.length - 1) % DURATIONS.length;
               return true;
            } else if (inside(var0, var2, var12 + 318, var13 + durationOffset(), 26, 22)) {
               durationChoice = (durationChoice + 1) % DURATIONS.length;
               return true;
            } else if (com.cobbleserverutils.client.WishClient27.pokemonMode() && inside(var0, var2, var12 + 110, var13 + 158, 160, 24)) {
               mode = "IV";
               inputTarget = "";
               return true;
            } else {
               int var14 = var8 + 455;
               int var15 = var9 + 56;
               int var16 = var10 - 480;
               var tabs = rewardTabs();
               for (int i = 0; i < tabs.size(); i++) {
                  if (inside(var0, var2, var14 + i * 124, var15, 118, 22)) {
                     builderTab = tabs.get(i);
                     builderPage = 0;
                     return true;
                  }
               }
               {
                  var var17 = visibleRewards();
                  int var18 = Math.max(5, Math.min(9, (var11 - 170) / 38));
                  int var19 = Math.max(1, (var17.size() + var18 - 1) / var18);
                  builderPage = Math.max(0, Math.min(builderPage, var19 - 1));
                  int var20 = builderPage * var18;
                  int var21 = var15 + 36;

                  for (int var22 = 0; var22 < var18 && var20 + var22 < var17.size(); var22++) {
                     BannerEditorHooks.DraftEntry var23 = (BannerEditorHooks.DraftEntry)var17.get(var20 + var22);
                     int var24 = var21 + var22 * 38;
                     if (var23.item && inside(var0, var2, editButtonX(var14, var16), var24 + 4, 80, 24)) {
                        if (builderTab.equals("ENTITY")) {
                           openCompanion(var23);
                           return true;
                        }
                        itemAmountIndex = draftItems.indexOf(var23);
                        itemAmountMin = var23.minAmount;
                        itemAmountMax = var23.maxAmount;
                        mode = "ITEM_AMOUNT";
                        com.cobbleserverutils.client.BannerItemEditor.openEdit();
                        inputTarget = "";
                        return true;
                     }

                     if (inside(var0, var2, var14 + var16 - 210, var24 + 4, 100, 24)) {
                        var23.rarity = nextRarity(var23.rarity);
                        return true;
                     }

                     if (inside(var0, var2, var14 + var16 - 104, var24 + 4, 68, 24)) {
                        var23.toggleRateUp();
                        return true;
                     }

                     if (inside(var0, var2, var14 + var16 - 30, var24 + 4, 26, 24)) {
                        (var23.item ? draftItems : draftPokemon).remove(var23);
                        if (builderPage > 0 && builderPage * var18 >= var17.size() - 1) {
                           builderPage--;
                        }

                        return true;
                     }
                  }

                  int var25 = var9 + var11 - 66;
                  if (inside(var0, var2, var14, var25, 140, 24)) {
                     if (builderTab.equals("ENTITY")) {
                        openCompanion(null);
                        return true;
                     }
                     searchType = builderTab.equals("POKEMON") ? "POKEMON" : "ITEM";
                     if (searchType.equals("POKEMON")) {
                        searchSource = "ALL";
                     }

                     searchQuery = "";
                     searchResults.clear();
                     searchPage = 0;
                     mode = searchType.equals("POKEMON") ? "SEARCH_POKEMON" : "SEARCH_ITEM";
                     inputTarget = "SEARCH";
                     runSearch();
                     return true;
                  } else if (inside(var0, var2, var14 + 150, var25, 36, 24) && builderPage > 0) {
                     builderPage--;
                     return true;
                  } else if (inside(var0, var2, var14 + 192, var25, 36, 24) && builderPage + 1 < var19) {
                     builderPage++;
                     return true;
                  } else if (inside(var0, var2, statusX(var8, var10), var9 + var11 - 38, STATUS_W, 22)) {
                     cycleMode();
                     return true;
                  } else if (inside(var0, var2, checkX(var8, var10), var9 + var11 - 38, CHECK_W, 22)) {
                     ask("BANNER_STATUS", builderCreate ? "" : draftBannerId, "", "REPORT");
                     return true;
                  } else if (inside(var0, var2, var8 + var10 - 174, var9 + var11 - 38, 158, 22)) {
                     saveBuilder();
                     return true;
                  } else {
                     return true;
                  }
               }
            }
         } else {
            mode = "MAIN";
            inputTarget = "";
            return true;
         }
      }
   }

   private static void saveBuilder() {
      StringBuilder var1 = new StringBuilder();
      StringBuilder var2 = new StringBuilder();
      StringBuilder var3 = new StringBuilder();

      for (BannerEditorHooks.DraftEntry var5 : draftPokemon) {
         if (var1.length() > 0) {
            var1.append(';');
         }

         var1.append(var5.id).append('~').append(var5.rarity).append('~').append((char)(var5.rateUp ? '1' : '0'));
      }

      for (BannerEditorHooks.DraftEntry var10 : draftItems) {
         if (var2.length() > 0) {
            var2.append(';');
         }

         var2.append(var10.id).append('~').append(var10.rarity).append('~').append(var10.minAmount).append('~').append(var10.maxAmount);
      }

      for (int var8 = 0; var8 < RARITIES.length; var8++) {
         if (var3.length() > 0) {
            var3.append(';');
         }

         var3.append(RARITIES[var8]).append('~').append(draftIvMin[var8]).append('~').append(draftIvMax[var8]);
      }

      String var9 = builderCreate ? "CREATEFULL" : "SAVEFULL";
      String var11 = draftBannerId;
      String var6 = var9
         + "|"
         + var11
         + "|"
         + b64(draftName)
         + "|"
         + b64(draftTexture)
         + "|"
         + String.format(Locale.ROOT, "%.2f", draftRate)
         + "|"
         + draftFifty
         + "|"
         + DURATIONS[durationChoice]
         + "|"
         + b64(var1.toString())
         + "|"
         + b64(var2.toString())
         + "|"
         + b64(var3.toString());
      saveSent = true;
      starting = "";
      sendAction(var6);
   }

   private static boolean handleIvClick(double var0, double var2, int var4, int var5) {
      int var6 = Math.min(620, var4 - 70);
      int var7 = Math.min(420, var5 - 70);
      int var8 = (var4 - var6) / 2;
      int var9 = (var5 - var7) / 2;
      if (!inside(var0, var2, var8 + var6 - 34, var9 + 7, 24, 20)
         && !inside(var0, var2, var8 + 18, var9 + var7 - 40, 100, 22)
         && !inside(var0, var2, var8 + var6 - 128, var9 + var7 - 40, 110, 22)) {
         int var10 = var8 + 42;
         int var11 = var9 + 88;

         for (int var12 = 0; var12 < RARITIES.length; var12++) {
            int var13 = var11 + var12 * 46;
            if (inside(var0, var2, var10 + 110, var13 + 1, 22, 22)) {
               draftIvMin[var12] = Math.max(0, draftIvMin[var12] - 1);
               return true;
            }

            if (inside(var0, var2, var10 + 254, var13 + 1, 22, 22)) {
               draftIvMin[var12] = Math.min(6, draftIvMin[var12] + 1);
               if (draftIvMax[var12] < draftIvMin[var12]) {
                  draftIvMax[var12] = draftIvMin[var12];
               }

               return true;
            }

            if (inside(var0, var2, var10 + 320, var13 + 1, 22, 22)) {
               draftIvMax[var12] = Math.max(0, draftIvMax[var12] - 1);
               if (draftIvMin[var12] > draftIvMax[var12]) {
                  draftIvMin[var12] = draftIvMax[var12];
               }

               return true;
            }

            if (inside(var0, var2, var10 + 464, var13 + 1, 22, 22)) {
               draftIvMax[var12] = Math.min(6, draftIvMax[var12] + 1);
               return true;
            }
         }

         return true;
      } else {
         mode = "BUILDER";
         return true;
      }
   }

   private static boolean handleAutoClick(double var0, double var2, int var4, int var5) {
      if (AutoSchedulerRefreshHooks.handleAutoClick(var0, var2, var4, var5)) {
         return true;
      } else {
         int var6 = Math.min(680, var4 - 70);
         int var7 = Math.min(440, var5 - 70);
         int var8 = (var4 - var6) / 2;
         int var9 = (var5 - var7) / 2;
         if (!inside(var0, var2, var8 + var6 - 34, var9 + 7, 24, 20) && !inside(var0, var2, var8 + 18, var9 + var7 - 40, 100, 22)) {
            int var10 = var8 + 46;
            int var11 = var9 + 104;
            if (inside(var0, var2, var10 + 200, var11, 30, 22)) {
               autoSlots = Math.max(1, autoSlots - 1);
               return true;
            } else if (inside(var0, var2, var10 + 396, var11, 30, 22)) {
               autoSlots = Math.min(3, autoSlots + 1);
               return true;
            } else if (inside(var0, var2, var10 + 200, var11 + 58, 30, 22)) {
               autoUpcoming = Math.max(0, autoUpcoming - 1);
               return true;
            } else if (inside(var0, var2, var10 + 396, var11 + 58, 30, 22)) {
               autoUpcoming = Math.min(30, autoUpcoming + 1);
               return true;
            } else if (inside(var0, var2, var10 + 300, var11 + 116, 38, 22)) {
               autoDurationChoice = (autoDurationChoice + DURATIONS.length - 1) % DURATIONS.length;
               autoDurationMs = DURATIONS[autoDurationChoice];
               return true;
            } else if (inside(var0, var2, var10 + 344, var11 + 116, 38, 22)) {
               autoDurationChoice = (autoDurationChoice + 1) % DURATIONS.length;
               autoDurationMs = DURATIONS[autoDurationChoice];
               return true;
            } else if (inside(var0, var2, var8 + var6 - 190, var9 + var7 - 40, 172, 22)) {
               autoDurationMs = DURATIONS[autoDurationChoice];
               sendAction("AUTOSAVE|" + autoSlots + "|" + autoUpcoming + "|" + autoDurationMs);
               return true;
            } else {
               return true;
            }
         } else {
            mode = "MAIN";
            return true;
         }
      }
   }

   private static boolean handleDailyClick(double var0, double var2, int var4, int var5) {
      int var6 = Math.min(820, var4 - 60);
      int var7 = Math.min(520, var5 - 60);
      int var8 = (var4 - var6) / 2;
      int var9 = (var5 - var7) / 2;
      if (!inside(var0, var2, var8 + var6 - 34, var9 + 7, 24, 20) && !inside(var0, var2, var8 + 18, var9 + var7 - 42, 100, 24)) {
         if (inside(var0, var2, var8 + 28, var9 + 56, 230, 26)) {
            dailyRewardEnabled = !dailyRewardEnabled;
            return true;
         } else {
            int var10 = var8 + 28;
            int var11 = var6 - 56;
            int var12 = var9 + 118;
            int var13 = Math.max(5, Math.min(7, (var7 - 210) / 42));
            int var14 = Math.max(1, (dailyRewards.size() + var13 - 1) / var13);
            dailyPage = Math.max(0, Math.min(dailyPage, var14 - 1));
            int var15 = dailyPage * var13;

            for (int var16 = 0; var16 < var13 && var15 + var16 < dailyRewards.size(); var16++) {
               int var17 = var15 + var16;
               int var18 = var12 + var16 * 42;
               if (inside(var0, var2, var10 + var11 - 370, var18 + 4, 100, 26) || inside(var0, var2, var10 + var11 - 260, var18 + 4, 180, 26)) {
                  BannerEditorHooks.DailyDraftEntry var19 = dailyRewards.get(var17);
                  dailyEditIndex = var17;
                  dailyEditMin = var19.minAmount;
                  dailyEditMax = var19.maxAmount;
                  dailyEditWeight = var19.weight;
                  mode = "DAILY_REWARD";
                  inputTarget = "";
                  return true;
               }

               if (inside(var0, var2, var10 + var11 - 32, var18 + 4, 26, 26)) {
                  dailyRewards.remove(var17);
                  if (dailyPage > 0 && dailyPage * var13 >= dailyRewards.size()) {
                     dailyPage--;
                  }

                  return true;
               }
            }

            int var20 = var9 + var7 - 42;
            if (inside(var0, var2, var8 + 134, var20, 130, 24)) {
               searchType = "ITEM";
               searchQuery = "";
               searchResults.clear();
               searchPage = 0;
               dailySearchActive = true;
               mode = "SEARCH_ITEM";
               inputTarget = "SEARCH";
               runSearch();
               return true;
            } else if (inside(var0, var2, var8 + var6 / 2 - 76, var20, 36, 24) && dailyPage > 0) {
               dailyPage--;
               return true;
            } else if (inside(var0, var2, var8 + var6 / 2 + 40, var20, 36, 24) && dailyPage + 1 < var14) {
               dailyPage++;
               return true;
            } else if (!inside(var0, var2, var8 + var6 - 184, var20, 166, 24)) {
               return true;
            } else {
               if (dailyRewardEnabled && dailyRewards.isEmpty()) {
                  localNotice(false, "Add at least one daily reward first");
               } else {
                  saveDailySettings();
               }

               return true;
            }
         }
      } else {
         mode = "MAIN";
         dailySearchActive = false;
         dailyEditIndex = -1;
         inputTarget = "";
         return true;
      }
   }

   private static boolean handleDailyRewardClick(double var0, double var2, int var4, int var5) {
      int var6 = Math.min(620, var4 - 80);
      int var7 = Math.min(400, var5 - 80);
      int var8 = (var4 - var6) / 2;
      int var9 = (var5 - var7) / 2;
      if (!inside(var0, var2, var8 + var6 - 34, var9 + 7, 24, 20) && !inside(var0, var2, var8 + 18, var9 + var7 - 42, 110, 24)) {
         int var10 = var8 + 42;
         int var11 = var9 + 112;
         if (inside(var0, var2, var10 + 130, var11, 30, 24)) {
            dailyEditMin = Math.max(1, dailyEditMin - 1);
            if (dailyEditMax < dailyEditMin) {
               dailyEditMax = dailyEditMin;
            }

            return true;
         } else if (inside(var0, var2, var10 + 426, var11, 30, 24)) {
            dailyEditMin = Math.min(64, dailyEditMin + 1);
            if (dailyEditMax < dailyEditMin) {
               dailyEditMax = dailyEditMin;
            }

            return true;
         } else if (inside(var0, var2, var10 + 130, var11 + 52, 30, 24)) {
            dailyEditMax = Math.max(dailyEditMin, dailyEditMax - 1);
            return true;
         } else if (inside(var0, var2, var10 + 426, var11 + 52, 30, 24)) {
            dailyEditMax = Math.min(64, dailyEditMax + 1);
            return true;
         } else {
            int var12 = var11 + 118;
            if (inside(var0, var2, var10 + 92, var12, 34, 24)) {
               dailyEditWeight = Math.max(1, dailyEditWeight - 10);
               return true;
            } else if (inside(var0, var2, var10 + 130, var12, 30, 24)) {
               dailyEditWeight = Math.max(1, dailyEditWeight - 1);
               return true;
            } else if (inside(var0, var2, var10 + 426, var12, 30, 24)) {
               dailyEditWeight = Math.min(1000, dailyEditWeight + 1);
               return true;
            } else if (inside(var0, var2, var10 + 460, var12, 34, 24)) {
               dailyEditWeight = Math.min(1000, dailyEditWeight + 10);
               return true;
            } else if (inside(var0, var2, var8 + var6 - 168, var9 + var7 - 42, 150, 24)) {
               if (dailyEditIndex >= 0 && dailyEditIndex < dailyRewards.size()) {
                  BannerEditorHooks.DailyDraftEntry var13 = dailyRewards.get(dailyEditIndex);
                  var13.minAmount = Math.max(1, Math.min(64, dailyEditMin));
                  var13.maxAmount = Math.max(var13.minAmount, Math.min(64, dailyEditMax));
                  var13.weight = Math.max(1, Math.min(1000, dailyEditWeight));
               }

               mode = "DAILY";
               dailyEditIndex = -1;
               return true;
            } else {
               return true;
            }
         }
      } else {
         mode = "DAILY";
         dailyEditIndex = -1;
         return true;
      }
   }

   private static void saveDailySettings() {
      StringBuilder var0 = new StringBuilder();

      for (BannerEditorHooks.DailyDraftEntry var2 : dailyRewards) {
         if (var0.length() > 0) {
            var0.append(';');
         }

         var0.append(var2.id)
            .append('~')
            .append(Math.max(1, Math.min(64, var2.minAmount)))
            .append('~')
            .append(Math.max(var2.minAmount, Math.min(64, var2.maxAmount)))
            .append('~')
            .append(Math.max(1, Math.min(1000, var2.weight)));
      }

      sendActionRaw("DAILYSAVE|" + dailyRewardEnabled + "|" + b64(var0.toString()), true);
   }

   private static double dailyChancePercent(int var0, int var1) {
      long var2 = 0L;
      int var4 = Math.max(1, var1);

      for (int var5 = 0; var5 < dailyRewards.size(); var5++) {
         int var6 = var5 == var0 ? var4 : Math.max(1, dailyRewards.get(var5).weight);
         var2 += var6;
      }

      return var2 <= 0L ? 0.0 : var4 * 100.0 / var2;
   }

   private static boolean handlePityClick(double var0, double var2, int var4, int var5) {
      int var6 = Math.min(680, var4 - 70);
      int var7 = Math.min(400, var5 - 70);
      int var8 = (var4 - var6) / 2;
      int var9 = (var5 - var7) / 2;
      if (!inside(var0, var2, var8 + var6 - 34, var9 + 7, 24, 20) && !inside(var0, var2, var8 + 18, var9 + var7 - 40, 100, 22)) {
         int var10 = var8 + 46;
         int var11 = var9 + 104;
         int[] var12 = new int[]{pityEpic, pityUltra, pityLegendary};

         for (int var13 = 0; var13 < 3; var13++) {
            int var14 = var11 + var13 * 58;
            if (inside(var0, var2, var10 + 300, var14, 38, 22)) {
               var12[var13] = Math.max(1, var12[var13] - 1);
               setPityValue(var13, var12[var13]);
               return true;
            }

            if (inside(var0, var2, var10 + 344, var14, 38, 22)) {
               var12[var13] = Math.min(999, var12[var13] + 1);
               setPityValue(var13, var12[var13]);
               return true;
            }

            if (inside(var0, var2, var10 + 392, var14, 48, 22)) {
               var12[var13] = Math.max(1, var12[var13] - 10);
               setPityValue(var13, var12[var13]);
               return true;
            }

            if (inside(var0, var2, var10 + 446, var14, 48, 22)) {
               var12[var13] = Math.min(999, var12[var13] + 10);
               setPityValue(var13, var12[var13]);
               return true;
            }
         }

         if (inside(var0, var2, var8 + var6 - 168, var9 + var7 - 40, 150, 22)) {
            sendAction("PITYSAVE|" + pityEpic + "|" + pityUltra + "|" + pityLegendary);
            return true;
         } else {
            return true;
         }
      } else {
         mode = "MAIN";
         return true;
      }
   }

   private static void setPityValue(int var0, int var1) {
      if (var0 == 0) {
         pityEpic = var1;
      } else if (var0 == 1) {
         pityUltra = var1;
      } else {
         pityLegendary = var1;
      }
   }

   private static boolean handleSearchClick(double var0, double var2, int var4, int var5) {
      int var6 = Math.min(760, var4 - 60);
      int var7 = Math.min(520, var5 - 60);
      int var8 = (var4 - var6) / 2;
      int var9 = (var5 - var7) / 2;
      if (!inside(var0, var2, var8 + var6 - 34, var9 + 7, 24, 20) && !inside(var0, var2, var8 + 16, var9 + var7 - 38, 92, 22)) {
         int var10 = searchType.equals("POKEMON") ? var6 - 294 : var6 - 174;
         if (inside(var0, var2, var8 + 28, var9 + 58, var10, 24)) {
            inputTarget = "SEARCH";
            return true;
         } else if (searchType.equals("POKEMON") && inside(var0, var2, var8 + var6 - 256, var9 + 58, 110, 24)) {
            cycleSearchSource();
            return true;
         } else if (inside(var0, var2, var8 + var6 - 136, var9 + 58, 106, 24)) {
            runSearch();
            return true;
         } else {
            int var11 = var9 + 100;
            int var12 = Math.max(6, Math.min(10, (var7 - 170) / 34));
            int var13 = Math.max(1, (searchResults.size() + var12 - 1) / var12);
            searchPage = Math.max(0, Math.min(searchPage, var13 - 1));
            int var14 = searchPage * var12;

            for (int var15 = 0; var15 < var12 && var14 + var15 < searchResults.size(); var15++) {
               BannerEditorHooks.SearchEntry var16 = searchResults.get(var14 + var15);
               int var17 = var11 + var15 * 34;
               if (inside(var0, var2, var8 + 28, var17, var6 - 56, 30)) {
                  addSearchEntry(var16);
                  return true;
               }
            }

            if (inside(var0, var2, var8 + var6 / 2 - 60, var9 + var7 - 38, 36, 22) && searchPage > 0) {
               searchPage--;
               return true;
            } else if (inside(var0, var2, var8 + var6 / 2 + 24, var9 + var7 - 38, 36, 22) && searchPage + 1 < var13) {
               searchPage++;
               return true;
            } else {
               return true;
            }
         }
      } else {
         mode = dailySearchActive ? "DAILY" : "BUILDER";
         dailySearchActive = false;
         inputTarget = "";
         return true;
      }
   }

   private static void addSearchEntry(BannerEditorHooks.SearchEntry var0) {
      if (!ShopPicker68.selected(var0)) {
         if (dailySearchActive) {
            for (BannerEditorHooks.DailyDraftEntry var5 : dailyRewards) {
               if (var5.id.equalsIgnoreCase(var0.id)) {
                  localNotice(false, "Already added");
                  dailySearchActive = false;
                  mode = "DAILY";
                  inputTarget = "";
                  return;
               }
            }

            dailyRewards.add(new BannerEditorHooks.DailyDraftEntry(var0.id, 1, 1, 100));
            dailyPage = Math.max(0, (dailyRewards.size() - 1) / 7);
            localNotice(true, "Added " + pretty(var0.id));
            dailySearchActive = false;
            mode = "DAILY";
            inputTarget = "";
         } else {
            ArrayList var1 = searchType.equals("POKEMON") ? draftPokemon : draftItems;

            for (BannerEditorHooks.DraftEntry var3 : (Iterable<BannerEditorHooks.DraftEntry>)(Iterable<?>)(Iterable<BannerEditorHooks.DraftEntry>)(Iterable<?>)var1) {
               if (var3.id.equalsIgnoreCase(var0.id)) {
                  localNotice(false, "Already added");
                  return;
               }
            }

            var1.add(new BannerEditorHooks.DraftEntry(var0.id, var0.rarity, false, !searchType.equals("POKEMON")));
            localNotice(true, "Added " + pretty(var0.id));
         }
      }
   }

   private static void runSearch() {
      String var0 = searchType.equals("POKEMON") ? searchSource
            : !dailySearchActive && com.cobbleserverutils.client.WishClient27.companionMode() ? "ITEMS_ONLY" : "ALL";
      sendActionRaw("SEARCH|" + searchType + "|" + b64(searchQuery) + "|" + b64(var0), false);
   }

   private static void cycleSearchSource() {
      if (searchType.equals("POKEMON")) {
         if (searchSources.isEmpty()) {
            searchSources.add("ALL");
            searchSources.add("cobblemon");
         }

         int var0 = 0;

         for (int var1 = 0; var1 < searchSources.size(); var1++) {
            if (searchSources.get(var1).equalsIgnoreCase(searchSource)) {
               var0 = var1;
               break;
            }
         }

         searchSource = searchSources.get((var0 + 1) % searchSources.size());
         searchPage = 0;
         runSearch();
      }
   }

   private static String searchSourceLabel() {
      if (searchSource != null && !searchSource.isBlank() && !searchSource.equalsIgnoreCase("ALL")) {
         String var0 = searchSource.toLowerCase(Locale.ROOT);

         return switch (var0) {
            case "starlightfusion" -> "STARLIGHT FUSION";
            case "mega_showdown" -> "MEGA SHOWDOWN";
            case "zamega" -> "ZA MEGA";
            case "mr_lively_mons" -> "LIVELY MONS";
            case "cobblemon_alatia" -> "ALATIA";
            default -> var0.replace('_', ' ').replace('-', ' ').toUpperCase(Locale.ROOT);
         };
      } else {
         return "ALL MODS";
      }
   }

   private static boolean handleImageClick(double var0, double var2, int var4, int var5) {
      int var6 = Math.min(800, var4 - 60);
      int var7 = Math.min(520, var5 - 60);
      int var8 = (var4 - var6) / 2;
      int var9 = (var5 - var7) / 2;
      if (!inside(var0, var2, var8 + var6 - 34, var9 + 7, 24, 20) && !inside(var0, var2, var8 + 16, var9 + var7 - 38, 92, 22)) {
         List var10 = imageChoices();
         int var11 = Math.max(5, Math.min(8, (var7 - 100) / 48));
         int var12 = Math.max(1, (var10.size() + var11 - 1) / var11);
         imagePage = Math.max(0, Math.min(imagePage, var12 - 1));
         int var13 = imagePage * var11;
         int var14 = var9 + 56;

         for (int var15 = 0; var15 < var11 && var13 + var15 < var10.size(); var15++) {
            BannerEditorHooks.ImageChoice var16 = (BannerEditorHooks.ImageChoice)var10.get(var13 + var15);
            int var17 = var14 + var15 * 48;
            if (inside(var0, var2, var8 + 24, var17, var6 - 48, 42)) {
               draftTexture = var16.texture;
               mode = "BUILDER";
               return true;
            }
         }

         if (inside(var0, var2, var8 + var6 / 2 - 60, var9 + var7 - 38, 36, 22) && imagePage > 0) {
            imagePage--;
            return true;
         } else if (inside(var0, var2, var8 + var6 / 2 + 24, var9 + var7 - 38, 36, 22) && imagePage + 1 < var12) {
            imagePage++;
            return true;
         } else {
            return true;
         }
      } else {
         mode = "BUILDER";
         return true;
      }
   }

   public static boolean handleCharTyped(char var0, int var1) {
      if (PokemonSettingsUi375.isOpen()) {
         return PokemonSettingsUi375.charTyped(var0, var1);
      } else if (PokemonEntrySettingsHooks.handleCharTyped(var0, var1)) {
         return true;
      } else if (!open) {
         return false;
      } else if (var0 < ' ' || var0 == 127) {
         return true;
      } else if (inputTarget.equals("SEARCH")) {
         if (searchQuery.length() < 48) {
            searchQuery = searchQuery + var0;
            runSearch();
         }

         return true;
      } else if (inputTarget.equals("NAME") && mode.equals("BUILDER")) {
         if (draftName.length() < 48) {
            draftName = draftName + var0;
         }

         return true;
      } else {
         return true;
      }
   }

   public static boolean handleKeyPressed(int var0, int var1, int var2) {
      if (PokemonSettingsUi375.isOpen()) {
         return PokemonSettingsUi375.keyPressed(var0, var1, var2);
      } else if (PokemonEntrySettingsHooks.handleKeyPressed(var0, var1, var2)) {
         return true;
      } else if (!open) {
         return false;
      } else if (var0 == 256) {
         if (mode.equals("MAIN")) {
            open = false;
         } else if (!mode.equals("SEARCH_POKEMON") && !mode.equals("SEARCH_ITEM") && !mode.equals("IMAGE") && !mode.equals("IV")) {
            mode = "MAIN";
            inputTarget = "";
         } else {
            mode = "BUILDER";
            inputTarget = "";
         }

         return true;
      } else if (var0 == 259) {
         if (inputTarget.equals("SEARCH") && !searchQuery.isEmpty()) {
            searchQuery = searchQuery.substring(0, searchQuery.length() - 1);
            runSearch();
         } else if (inputTarget.equals("NAME") && !draftName.isEmpty()) {
            draftName = draftName.substring(0, draftName.length() - 1);
         }

         return true;
      } else if ((var0 == 257 || var0 == 335) && inputTarget.equals("SEARCH")) {
         runSearch();
         return true;
      } else {
         return true;
      }
   }

   private static int nearestDuration(long var0) {
      int var2 = 3;
      long var3 = Long.MAX_VALUE;

      for (int var5 = 0; var5 < DURATIONS.length; var5++) {
         long var6 = Math.abs(DURATIONS[var5] - var0);
         if (var6 < var3) {
            var3 = var6;
            var2 = var5;
         }
      }

      return var2;
   }

   public static void render(Object var0, int var1, int var2) {
      label95: {
         label108: {
            if (PokemonSettingsUi375.isOpen()) {
               NeonSkin.beginSliders();
               PokemonSettingsUi375.render(var0, var1, var2);
            } else if (open && var0 != null) {
               try {
                  init(var0);
                  NeonSkin.beginSliders();
                  List var3 = banners();
                  if (!var3.isEmpty()) {
                     applyPendingSelection(var3);
                     BannerEditorHooks.ViewBanner var17 = selected(var3);
                     if (!mode.equals("MAIN")) {
                        renderSubscreen(var0, var17, var1, var2);
                        renderNotice(var0, var1);
                        break label108;
                     }

                     List var5 = filtered(var3);
                     ensureSelected(var5);
                     var17 = selected(var3);
                     byte var6 = 16;
                     int var7 = BannerToolbar26.bodyBase(var1);
                     var graphics = (net.minecraft.client.gui.GuiGraphics)var0;
                     rect(var0, 0, 0, var1, var2, -418771433);
                     NeonSkin.title(graphics, "Banner editor", 18, 12, 1.65f);
                     NeonSkin.heading(graphics, "ADMIN", var1 - 136 - NeonSkin.headingWidth("ADMIN"), 17, 0xff62ffd7);
                     BannerToolbarBridge26.button(var0, var1 - 88, 12, 72, 22, "CLOSE", -11918288, -1333838, var1);
                     int var12 = 0;

                     for (BannerEditorHooks.ViewBanner var14 : (Iterable<BannerEditorHooks.ViewBanner>)(Iterable<?>)(Iterable<BannerEditorHooks.ViewBanner>)(Iterable<?>)var3) {
                        if (var14.active()) {
                           var12++;
                        }
                     }

                     BannerToolbarBridge26.chip(
                        var0, var6, var7, 112, "ALL " + var3.size(), filter.equals("ALL") ? -13546637 : -14338995, filter.equals("ALL") ? -1 : -4598273, var1
                     );
                     BannerToolbarBridge26.chip(
                        var0,
                        var6 + 118,
                        var7,
                        112,
                        "ACTIVE " + var12,
                        filter.equals("ACTIVE") ? -14131127 : -14598088,
                        filter.equals("ACTIVE") ? -1 : -7343934,
                        var1
                     );
                     long waiting = ((List<BannerEditorHooks.ViewBanner>)var3).stream().filter(BannerEditorHooks.ViewBanner::waiting).count();
                     BannerToolbarBridge26.chip(var0, var6, var7, 112, "SCHEDULED " + waiting, filter.equals("SCHEDULED") ? -14131127 : -14598088, -1, var1);
                     BannerToolbarBridge26.chip(var0, var6 + 236, var7, 190, "AUTO SCHEDULER SETTINGS", -13877154, -4204033, var1);
                     BannerToolbarBridge26.chip(var0, var6 + 432, var7, 132, "PITY SETTINGS", -12832418, -2504705, var1);
                     BannerToolbarBridge26.chip(
                        var0, var6 + 570, var7, 110, "DAILY REWARDS", dailyRewardEnabled ? -14396867 : -10868429, dailyRewardEnabled ? -10902 : -28773, var1
                     );
                     renderMain(var0, var5, var17, var1, var2);
                     renderNotice(var0, var1);
                     break label95;
                  }

                  rect(var0, 0, 0, var1, var2, -301396714);
                  textCentered(var0, "BANNER EDITOR - LOADING FULL CATALOG", var1 / 2, var2 / 2, -10902);
               } catch (Throwable var16) {
                  Throwable var4 = var16;

                  try {
                     rect(var0, 0, 0, var1, var2, -301396714);
                     textCentered(var0, "BANNER EDITOR RENDER ERROR", var1 / 2, var2 / 2 - 8, -38022);
                     textCentered(var0, truncate(String.valueOf(var4), 70), var1 / 2, var2 / 2 + 8, -1);
                  } catch (Throwable var15) {
                  }

                  System.err.println("[CobbleGacha] Banner Editor render failed: " + var16);
                  break label95;
               }

               PokemonEntrySettingsHooks.renderEditor(var0, var1, var2);
            } else {
               PokemonEntrySettingsHooks.renderEditor(var0, var1, var2);
            }

            return;
         }

         PokemonEntrySettingsHooks.renderEditor(var0, var1, var2);
         return;
      }

      PokemonEntrySettingsHooks.renderEditor(var0, var1, var2);
   }

   private static void renderNotice(Object var0, int var1) throws Exception {
      if (System.currentTimeMillis() < noticeUntil) {
         var graphics = (net.minecraft.client.gui.GuiGraphics)var0;
         var font = net.minecraft.client.Minecraft.getInstance().font;
         String shown = NeonSkin.fit(font, notice, 420);
         int width = Math.max(180, font.width(shown) + 40), left = (var1 - width) / 2;
         graphics.flush();
         graphics.pose().pushPose();
         graphics.pose().translate(0, 0, 300);
         NeonSkin.popup(graphics, left, 8, width, 24, noticeOk ? NeonSkin.Tone.MINT : NeonSkin.Tone.RED);
         graphics.drawString(font, shown, left + (width - font.width(shown)) / 2, 16, noticeOk ? NeonSkin.Tone.MINT.color : NeonSkin.Tone.RED.color, false);
         graphics.flush();
         graphics.pose().popPose();
      }
   }

   /** Where everything on the main page sits; drawing and clicking both read it. */
   private record MainPage(int top, int bottom, int listWidth, int perPage, int pages, int right, int rightWidth) {
      static final int LEFT = 16, ROW = 24;

      static MainPage of(int width, int height, int banners) {
         int top = BannerToolbar26.bodyBase(width) + 28, bottom = height - 14;
         int list = Math.min(250, Math.max(200, width / 4));
         int perPage = Math.max(5, (bottom - 66 - (top + 30)) / ROW);
         int right = LEFT + list + 12;
         return new MainPage(top, bottom, list, perPage, Math.max(1, (banners + perPage - 1) / perPage), right, width - right - LEFT);
      }

      BannerToolbar26.Rect row(int index) { return new BannerToolbar26.Rect(LEFT + 13, top + 30 + index * ROW, listWidth - 26, ROW - 3); }
      BannerToolbar26.Rect sort() { return new BannerToolbar26.Rect(LEFT + listWidth - 97, top + 7, 84, 18); }
      BannerToolbar26.Rect previous() { return new BannerToolbar26.Rect(LEFT + 13, bottom - 60, 40, 19); }
      BannerToolbar26.Rect next() { return new BannerToolbar26.Rect(LEFT + listWidth - 53, bottom - 60, 40, 19); }
      BannerToolbar26.Rect create() { return new BannerToolbar26.Rect(LEFT + 13, bottom - 34, listWidth - 26, 22); }

      BannerToolbar26.Rect action(int index) {
         int width = (rightWidth - 28 - 30) / 7;
         return new BannerToolbar26.Rect(right + 14 + index * (width + 5), bottom - 34, width, 22);
      }
   }

   private static void renderMain(Object var0, List<BannerEditorHooks.ViewBanner> banners, BannerEditorHooks.ViewBanner banner, int width, int height)
      throws Exception {
      var g = (net.minecraft.client.gui.GuiGraphics)var0;
      var font = net.minecraft.client.Minecraft.getInstance().font;
      MainPage layout = MainPage.of(width, height, banners.size());
      int mx = com.cobbleserverutils.client.MenuEffects.editorMouseX(), my = com.cobbleserverutils.client.MenuEffects.editorMouseY();
      page = Math.max(0, Math.min(page, layout.pages() - 1));

      NeonSkin.panel(g, MainPage.LEFT, layout.top(), layout.listWidth(), layout.bottom() - layout.top());
      NeonSkin.heading(g, filter.equals("ACTIVE") ? "Active banners" : filter.equals("SCHEDULED") ? "Scheduled" : "Loaded banners", MainPage.LEFT + 14, layout.top() + 13);
      pageButton(g, layout.sort(), "Sort: " + order.label, true, mx, my);
      for (int i = 0; i < layout.perPage() && page * layout.perPage() + i < banners.size(); i++) {
         BannerEditorHooks.ViewBanner entry = banners.get(page * layout.perPage() + i);
         var row = layout.row(i);
         String state = entry.active() ? "LIVE" : entry.scheduled ? "IN " + shortDelay(entry.startsInNow()) : "INACTIVE";
         NeonSkin.entry(g, row.x(), row.y(), row.w(), row.h(), entry.name, state, tone(entry), entry.index == selectedIndex, row.contains(mx, my));
      }
      if (banners.isEmpty()) {
         NeonSkin.text(g, "No banners in this view", MainPage.LEFT + 16, layout.top() + 38, -7497041);
      }
      pageButton(g, layout.previous(), "<", page > 0, mx, my);
      pageButton(g, layout.next(), ">", page + 1 < layout.pages(), mx, my);
      String pages = page + 1 + " / " + layout.pages();
      NeonSkin.heading(g, pages, MainPage.LEFT + (layout.listWidth() - NeonSkin.headingWidth(pages)) / 2f, layout.bottom() - 55);
      pageButton(g, layout.create(), "+ CREATE BANNER", true, mx, my);

      int left = layout.right() + 16, inner = layout.rightWidth() - 32, top = layout.top();
      NeonSkin.panel(g, layout.right(), top, layout.rightWidth(), layout.bottom() - top);
      NeonSkin.heading(g, "Selected banner", left, top + 13);
      NeonSkin.Tone tone = tone(banner);
      String status = banner.active() ? "LIVE" : banner.scheduled ? "STARTS IN " + longDelay(banner.startsInNow()) : "INACTIVE";
      NeonSkin.heading(g, status, left + inner - NeonSkin.headingWidth(status), top + 13, tone.color);

      // The free height goes to the artwork first, then to the reward cards.
      int heroTop = top + 29, free = layout.bottom() - 44 - heroTop - 108;
      int hero = Math.max(58, Math.min(150, free - 84)), cards = Math.max(62, Math.min(112, free - hero));
      invoke(drawBannerTexture, var0, banner.texture, left + 2, heroTop + 2, inner - 4, hero - 4);
      NeonSkin.heroShade(g, left + 2, heroTop + 2, inner - 4, hero - 4);
      NeonSkin.banner(g, left, heroTop, inner, hero);
      int middle = heroTop + hero / 2;
      NeonSkin.heading(g, "FEATURED COLLECTION", left + 18, middle - 30);
      float size = Math.min(2.1f, (inner - 40) / (float)Math.max(1, NeonSkin.headingWidth(banner.name)));
      NeonSkin.bigHeading(g, banner.name, left + 18, middle - 12, size);
      int featured = featuredSummary != null && banner.id.equals(featuredBanner) && !rewardPreview ? featuredSummary.size() : 0;
      String timing = banner.active() ? (banner.permanent ? "Always available" : banner.remainingNow() > 0L ? longDelay(banner.remainingNow()) + " remaining" : "Live now") : banner.scheduled ? "Starts in " + longDelay(banner.startsInNow()) : "Not running";
      g.drawString(font, (featured == 0 ? "" : featured + (featured == 1 ? " featured reward / " : " featured rewards / ")) + timing, left + 18, middle + 17, NeonSkin.BODY, true);

      int featuredTop = heroTop + hero + 12;
      renderFeatured(var0, banner, left, featuredTop, inner, cards);

      int settings = featuredTop + 14 + cards + 11;
      NeonSkin.rule(g, left, settings, inner);
      NeonSkin.heading(g, "Banner settings", left, settings + 9);
      int column = (inner - 40) / 3, label = settings + 25;
      g.drawString(font, "Banner ID", left, label, NeonSkin.LABEL, false);
      NeonSkin.well(g, left, label + 11, column, 20, "idle");
      g.drawString(font, NeonSkin.fit(font, banner.id, column - 14), left + 7, label + 18, NeonSkin.BODY, false);
      setting(g, left + column + 20, label, column, "Rate up", String.format(Locale.ROOT, "%.2fx", banner.multiplier), (banner.multiplier - 1) / 9, NeonSkin.Tone.ICE);
      setting(g, left + (column + 20) * 2, label, column, "50/50 rule", banner.fifty ? "On" : "Off", banner.fifty ? 1 : 0, NeonSkin.Tone.VIOLET);

      String[] actions = {"EDIT", "START", "SCHEDULE", "DUPLICATE", "STOP", "PREVIEW", "DELETE"};
      for (int i = 0; i < actions.length; i++) pageButton(g, layout.action(i), actions[i], true, mx, my);
   }

   private static NeonSkin.Tone tone(BannerEditorHooks.ViewBanner banner) {
      return banner.active() ? NeonSkin.Tone.MINT : banner.scheduled ? NeonSkin.Tone.GOLD : banner.permanent ? NeonSkin.Tone.VIOLET : NeonSkin.Tone.ICE;
   }

   private static void pageButton(net.minecraft.client.gui.GuiGraphics g, BannerToolbar26.Rect box, String label, boolean enabled, int mx, int my) {
      NeonSkin.button(g, box.x(), box.y(), box.w(), box.h(), label, enabled, box.contains(mx, my));
   }

   /** A slider between a minus and a plus; the caller's setter keeps the old limits and steps. */
   private static void slider(Object gui, String id, int x, int y, int width, double value, double min, double max, double step, NeonSkin.Tone tone, java.util.function.DoubleConsumer set) {
      NeonSkin.slider((net.minecraft.client.gui.GuiGraphics)gui, id, x, y, width, (value - min) / (max - min), tone, true,
         com.cobbleserverutils.client.MenuEffects.editorMouseX(), com.cobbleserverutils.client.MenuEffects.editorMouseY(),
         t -> set.accept(Math.round((min + t * (max - min)) / step) * step));
   }

   /** A read-only value with its bar; Edit opens the sliders that change it. */
   private static void setting(net.minecraft.client.gui.GuiGraphics g, int x, int y, int width, String name, String value, double amount, NeonSkin.Tone tone) {
      g.drawString(net.minecraft.client.Minecraft.getInstance().font, name, x, y, NeonSkin.LABEL, false);
      NeonSkin.heading(g, value, x + width - NeonSkin.headingWidth(value), y - 1, tone.color);
      NeonSkin.meter(g, x, y + 21, width, amount, tone);
   }

   private static String featuredBanner = "";
   private static long featuredRequestedAt;
   private static List<com.cobbleserverutils.machine.MachineWire.Row> featuredSummary = null;
   private static boolean rewardPreview;

   public static void acceptFeatured(com.cobbleserverutils.machine.MachineWire.View view) {
      if (view.session.equals(featuredBanner)) {
         featuredSummary = List.copyOf(view.rows);
         rewardPreview = view.rewardPreview;
      }
   }

   private static void renderFeatured(Object var0, BannerEditorHooks.ViewBanner var1, int x, int y, int width, int height) throws Exception {
      long now = System.currentTimeMillis();
      if (!var1.id.equals(featuredBanner) || now - featuredRequestedAt > 10_000) {
         if (!var1.id.equals(featuredBanner)) featuredSummary = null;
         featuredBanner = var1.id;
         featuredRequestedAt = now;
         var request = new com.cobbleserverutils.machine.MachineWire.Request();
         request.action = "BANNER_FEATURED";
         request.id = var1.id;
         com.cobbleserverutils.machine.client.MachineScreen.sender.accept(request);
      }
      var g = (net.minecraft.client.gui.GuiGraphics)var0;
      boolean preview = featuredSummary != null && !featuredSummary.isEmpty() && rewardPreview;
      NeonSkin.heading(g, preview ? "Reward preview" : "Featured rewards", x, y);
      int top = y + 14;
      if (featuredSummary != null && !featuredSummary.isEmpty()) {
         int columns = Math.min(featuredSummary.size(), Math.min(6, Math.max(1, width / 104)));
         int card = Math.min(170, (width - 8 * (columns - 1)) / columns);
         String note = featuredSummary.size() > columns ? "+" + (featuredSummary.size() - columns) + " more" : preview ? "No rate-ups set" : "";
         if (!note.isEmpty()) NeonSkin.heading(g, note, x + width - NeonSkin.headingWidth(note), y, NeonSkin.LABEL);
         for (int i = 0; i < columns; i++) {
            var row = featuredSummary.get(i);
            Object stack = row.pokemon ? (createPokemonStackFromId == null ? null : createPokemonStackFromId.invoke(null, row.id))
               : com.cobbleserverutils.client.BannerItemEditor.resolveCustom(row.id);
            String name = !row.pokemon && stack instanceof net.minecraft.world.item.ItemStack item
               ? com.cobbleserverutils.mode.CompanionRewards.name(item).getString() : pretty(row.id);
            rewardCard(g, x + i * (card + 8), top, card, height, i, stack, row.pokemon, name, rewardPreview ? row.detail : "Rate up");
         }
         return;
      }
      // Until the server's summary arrives, show what this client already knows.
      List pool = var1.active() ? featuredPool(var1) : List.of();
      int card = Math.min(170, (width - 24) / 4), shown = 0;
      for (Object entry : pool) {
         if (shown == 4) break;
         Object stack = null;
         try {
            stack = peGetStack.invoke(entry);
         } catch (Throwable ignored) {
         }
         rewardCard(g, x + shown * (card + 8), top, card, height, shown, stack, boolField(entry, pePokemon), com.cobbleserverutils.client.WishHud30.rewardName(entry), "Rate up");
         shown++;
      }
      if (shown == 0 && com.cobbleserverutils.client.WishClient27.pokemonMode()) {
         for (String id : canonicalRateUpIds(var1.rateUps)) {
            if (shown == 4) break;
            Object stack = null;
            try {
               stack = createPokemonStackFromId == null ? null : createPokemonStackFromId.invoke(null, id);
            } catch (Throwable ignored) {
            }
            rewardCard(g, x + shown * (card + 8), top, card, height, shown, stack, true, pretty(id), "Rate up");
            shown++;
         }
      }
      if (shown == 0) {
         NeonSkin.card(g, x, top, width, height, NeonSkin.Tone.ICE);
         g.drawCenteredString(net.minecraft.client.Minecraft.getInstance().font,
            featuredSummary == null ? "Loading banner rewards..." : "No rate-ups set. Edit the banner to feature a reward.", x + width / 2, top + height / 2 - 4, NeonSkin.LABEL);
      }
   }

   private static final NeonSkin.Tone[] CARD_TONES = {NeonSkin.Tone.VIOLET, NeonSkin.Tone.ICE, NeonSkin.Tone.GOLD, NeonSkin.Tone.MINT};

   private static void rewardCard(net.minecraft.client.gui.GuiGraphics g, int x, int y, int width, int height, int index, Object stack, boolean pokemon, String name, String note) {
      NeonSkin.Tone tone = CARD_TONES[index % CARD_TONES.length];
      NeonSkin.card(g, x, y, width, height, tone);
      int art = height - 34;
      try {
         if (stack != null && !pokemon && stack instanceof net.minecraft.world.item.ItemStack item) {
            com.cobbleserverutils.client.RewardModelPreview.draw(g, item, x + 8, y + 5, width - 16, art, 0f);
         } else if (stack != null) {
            float scale = Math.max(1, (art - 6) / 16f);
            g.pose().pushPose();
            g.pose().translate(x + width / 2f - 8 * scale, y + 5 + art / 2f - 8 * scale, 0);
            g.pose().scale(scale, scale, 1);
            try {
               invoke(drawItem, g, stack, 0, 0);
               g.flush();
            } finally {
               g.pose().popPose();
            }
         }
      } catch (Throwable ignored) {
      }
      var font = net.minecraft.client.Minecraft.getInstance().font;
      g.drawCenteredString(font, NeonSkin.fit(font, name, width - 14), x + width / 2, y + height - 27, NeonSkin.BODY);
      String shown = NeonSkin.fit(font, note, width - 14);
      g.drawString(font, shown, x + (width - font.width(shown)) / 2, y + height - 15, tone.color, false);
   }

   private static void renderSubscreen(Object var0, BannerEditorHooks.ViewBanner var1, int var2, int var3) throws Exception {
      NeonSkin.backdrop((net.minecraft.client.gui.GuiGraphics)var0, var2, var3);
      if (mode.equals("BUILDER") || mode.equals("BUILDER_LOADING")) {
         renderBuilder(var0, var1, var2, var3);
      } else if (mode.equals("ITEM_AMOUNT")) {
         renderItemAmountSettings(var0, var2, var3);
      } else if (mode.equals("DAILY")) {
         renderDailySettings(var0, var2, var3);
      } else if (mode.equals("DAILY_REWARD")) {
         renderDailyRewardSettings(var0, var2, var3);
      } else if (mode.equals("SEARCH_POKEMON") || mode.equals("SEARCH_ITEM")) {
         renderSearch(var0, var2, var3);
      } else if (mode.equals("IMAGE")) {
         renderImagePicker(var0, var2, var3);
      } else if (mode.equals("IV")) {
         renderIvSettings(var0, var2, var3);
      } else if (mode.equals("AUTO")) {
         renderAutoSettings(var0, var2, var3);
      } else if (mode.equals("PITY")) {
         renderPitySettings(var0, var2, var3);
      } else {
         int var4 = Math.min(620, var2 - 80);
         int var5 = Math.min(390, var3 - 100);
         int var6 = (var2 - var4) / 2;
         int var7 = (var3 - var5) / 2;
         panel(var0, var6, var7, var4, var5, -15590872, -12496787);
         rect(var0, var6 + 1, var7 + 1, var6 + var4 - 1, var7 + 34, -14405303);
         text(var0, mode + " BANNER", var6 + 18, var7 + 14, -10133);
         button(var0, var6 + var4 - 34, var7 + 7, 24, 20, "X", -10868429, -1);
         text(var0, truncate(var1.name, 48), var6 + 18, var7 + 48, -1);
         text(var0, "ID: " + var1.id, var6 + 18, var7 + 64, -6969147);
         button(var0, var6 + 18, var7 + var5 - 42, 110, 24, "CANCEL", -14077369, -1);
         if (mode.equals("SCHEDULE")) {
            int var8 = var6 + 34;
            int var9 = var7 + 120;
            text(var0, "STARTS IN", var8, var9 + 7, -4799272);
            button(var0, var8 + 250, var9, 42, 22, "<", -14077369, -1);
            button(var0, var8 + 298, var9, 42, 22, ">", -14077369, -1);
            text(var0, DURATION_NAMES[scheduleDelayChoice], var8 + 360, var9 + 7, -10133);
            text(var0, "RUN FOR", var8, var9 + 55, -4799272);
            button(var0, var8 + 250, var9 + 48, 42, 22, "<", -14077369, -1);
            button(var0, var8 + 298, var9 + 48, 42, 22, ">", -14077369, -1);
            text(var0, DURATION_NAMES[scheduleDurationChoice], var8 + 360, var9 + 55, -10133);
            button(var0, var6 + var4 - 160, var7 + var5 - 42, 142, 24, "SCHEDULE", -14072470, -1);
         } else if (mode.equals("DUPLICATE")) {
            text(var0, "Create a new banner by copying this banner's settings and pools?", var6 + 34, var7 + 126, -2629137);
            button(var0, var6 + var4 - 190, var7 + var5 - 42, 172, 24, "DUPLICATE BANNER", -14072470, -1);
         } else if (mode.equals("DELETE")) {
            text(var0, "Permanently delete this banner from the server configuration?", var6 + 34, var7 + 126, -14387);
            text(var0, "This removes it from banner.order, active rotation, and schedules.", var6 + 34, var7 + 148, -7364424);
            text(var0, "This action cannot be undone.", var6 + 34, var7 + 170, -28773);
            button(var0, var6 + var4 - 190, var7 + var5 - 42, 172, 24, "DELETE BANNER", -9949895, -1);
         }
      }
   }

   private static void renderBuilder(Object var0, BannerEditorHooks.ViewBanner var1, int var2, int var3) throws Exception {
      int[] var4 = builderBox(var2, var3);
      int var5 = var4[0];
      int var6 = var4[1];
      int var7 = var4[2];
      int var8 = var4[3];
      BannerBuilderSkin41.panel(var0, var5, var6, var7, var8, -15656922, -12496787);
      BannerBuilderSkin41.rect(var0, var5 + 1, var6 + 1, var5 + var7 - 1, var6 + 36, -14405303);
      BannerBuilderSkin41.text(var0, builderCreate ? "CREATE BANNER" : "EDIT BANNER", var5 + 18, var6 + 14, -10133);
      BannerBuilderSkin41.button(var0, var5 + var7 - 34, var6 + 7, 24, 20, "X", -10868429, -1);
      if (mode.equals("BUILDER_LOADING")) {
         BannerBuilderSkin41.textCentered(var0, "LOADING BANNER DETAILS...", var5 + var7 / 2, var6 + var8 / 2, -10902);
      } else {
         int var9 = var5 + 24;
         int var10 = var6 + 54;
         BannerBuilderSkin41.text(var0, "NAME", var9, var10 + 6, -7100476);
         BannerBuilderSkin41.panel(var0, var9 + 110, var10 - 3, 300, 22, -15854303, inputTarget.equals("NAME") ? -10902 : -13352098);
         BannerBuilderSkin41.text(var0, truncate(draftName + (inputTarget.equals("NAME") ? "_" : ""), 42), var9 + 118, var10 + 5, -1);
         BannerBuilderSkin41.text(var0, "BANNER IMAGE", var9, var10 + 36, -7100476);
         BannerBuilderSkin41.button(var0, var9 + 110, var10 + 30, 160, 24, "CHOOSE IMAGE", -14072470, -1);
         {
            BannerBuilderSkin41.text(var0, "RATE-UP", var9, var10 + 71, -7100476);
            BannerBuilderSkin41.button(var0, var9 + 110, var10 + 64, 26, 22, "-", -14077369, -1);
            slider(var0, "rate", var9 + 142, var10 + 75, 170, draftRate, 1, 10, 0.05, NeonSkin.Tone.ICE, value -> draftRate = Math.round(value * 100.0) / 100.0);
            BannerBuilderSkin41.button(var0, var9 + 318, var10 + 64, 26, 22, "+", -14077369, -1);
            NeonSkin.heading((net.minecraft.client.gui.GuiGraphics)var0, String.format(Locale.ROOT, "%.2fx", draftRate), var9 + 352, var10 + 70, NeonSkin.Tone.ICE.color);
         }
         int duration = var10 + durationOffset();
         BannerBuilderSkin41.text(var0, "DURATION", var9, duration + 7, -7100476);
         BannerBuilderSkin41.button(var0, var9 + 110, duration, 26, 22, "<", -14077369, -1);
         slider(var0, "duration", var9 + 142, duration + 11, 170, durationChoice, 0, DURATIONS.length - 1, 1, NeonSkin.Tone.GOLD, value -> durationChoice = (int)value);
         BannerBuilderSkin41.button(var0, var9 + 318, duration, 26, 22, ">", -14077369, -1);
         BannerBuilderSkin41.text(var0, DURATION_NAMES[durationChoice], var9 + 352, duration + 7, -10902);
         // The 50/50 applies to every featured reward, so it is offered in all gacha modes.
         BannerBuilderSkin41.text(var0, "50/50", var9, var10 + 103, -7100476);
         BannerBuilderSkin41.fiftySwitch(var0, var9 + 110, var10 + 96, draftFifty);
         if (com.cobbleserverutils.client.WishClient27.pokemonMode()) {
            BannerBuilderSkin41.text(var0, "PERFECT IVS", var9, var10 + 167, -7100476);
            BannerBuilderSkin41.button(var0, var9 + 110, var10 + 158, 160, 24, "IV SETTINGS", -13024149, -1);
            BannerBuilderSkin41.text(var0, "L " + draftIvMin[4] + "-" + draftIvMax[4], var9 + 282, var10 + 167, -3622913);
         }
         int var11 = var5 + 455;
         int var12 = var6 + 56;
         int var13 = var7 - 480;
         boolean pokemonMode = com.cobbleserverutils.client.WishClient27.pokemonMode();
         boolean companionMode = com.cobbleserverutils.client.WishClient27.companionMode();
         if ((!pokemonMode && builderTab.equals("POKEMON")) || (!companionMode && builderTab.equals("ENTITY"))) builderTab = initialRewardTab();
         var tabs = rewardTabs();
         int companions = companionMode ? (int) draftItems.stream().filter(DraftEntry::companion).count() : 0;
         for (int i = 0; i < tabs.size(); i++) {
            String tab = tabs.get(i);
            String label = switch (tab) {
               case "POKEMON" -> "POKÉMON " + draftPokemon.size();
               case "ENTITY" -> "ENTITIES " + companions;
               default -> "ITEMS " + (draftItems.size() - companions);
            };
            BannerBuilderSkin41.chip(var0, var11 + i * 124, var12, 118, label, builderTab.equals(tab) ? -13546637 : -14338995, -1);
         }
         var var14 = visibleRewards();
         int var15 = Math.max(5, Math.min(9, (var8 - 170) / 38));
         int var16 = Math.max(1, (var14.size() + var15 - 1) / var15);
         builderPage = Math.max(0, Math.min(builderPage, var16 - 1));
         int var17 = builderPage * var15;
         int var18 = var12 + 36;

         for (int var19 = 0; var19 < var15 && var17 + var19 < var14.size(); var19++) {
            BannerEditorHooks.DraftEntry var20 = (BannerEditorHooks.DraftEntry)var14.get(var17 + var19);
            int var21 = var18 + var19 * 38;
            BannerBuilderSkin41.panel(var0, var11, var21, var13, 32, -15261391, -13944751);

            try {
               Object var22 = var20.item
                  ? (resolveItemStack == null ? null : resolveItemStack.invoke(null, var20.id))
                  : (createPokemonStackFromId == null ? null : createPokemonStackFromId.invoke(null, var20.id));
               if (builderTab.equals("ENTITY") && var22 instanceof net.minecraft.world.item.ItemStack stack) {
                  com.cobbleserverutils.client.RewardModelPreview.draw((net.minecraft.client.gui.GuiGraphics)var0, stack, var11 + 3, var21 + 1, 34, 30, 0f);
               } else if (var22 != null) {
                  BannerBuilderSkin41.invoke(drawItem, new Object[]{var0, var22, var11 + 7, var21 + 7});
               }
            } catch (Throwable var23) {
            }

            String label = builderTab.equals("ENTITY") ? var20.companionName() : com.cobbleserverutils.client.BannerItemEditor.builderName(var20.id);
            int nameX = var11 + (builderTab.equals("ENTITY") ? 40 : 30);
            var font = net.minecraft.client.Minecraft.getInstance().font;
            BannerBuilderSkin41.text(var0, font.plainSubstrByWidth(label, Math.max(32, editButtonX(var11, var13) - nameX - 6)), nameX, var21 + 8, -1);
            if (var20.item) {
               BannerBuilderSkin41.button(
                  var0,
                  editButtonX(var11, var13),
                  var21 + 4,
                  80,
                  24,
                  "x" + var20.minAmount + (var20.maxAmount == var20.minAmount ? "" : "-" + var20.maxAmount),
                  -14077369,
                  -1
               );
            }

            BannerBuilderSkin41.button(var0, var11 + var13 - 210, var21 + 4, 100, 24, var20.rarity.toUpperCase(Locale.ROOT), rarityColor(var20.rarity), -1);
            {
               boolean featured = var20.featured();
               BannerBuilderSkin41.button(
                  var0,
                  var11 + var13 - 104,
                  var21 + 4,
                  68,
                  24,
                  featured ? "RATE-UP" : "NORMAL",
                  featured ? -10137059 : -14077369,
                  featured ? -10902 : -2629137
               );
            }

            BannerBuilderSkin41.button(var0, var11 + var13 - 30, var21 + 4, 26, 24, "X", -10868429, -1);
         }

         if (var14.isEmpty()) {
            BannerBuilderSkin41.text(var0, switch (builderTab) {
               case "POKEMON" -> "No Pokémon added yet";
               case "ENTITY" -> "No companions added yet";
               default -> "No items added yet";
            }, var11 + 8, var18 + 12, -7497041);
         }

         int var24 = var6 + var8 - 66;
         BannerBuilderSkin41.button(var0, var11, var24, 140, 24, switch (builderTab) {
            case "POKEMON" -> "+ ADD POKEMON";
            case "ENTITY" -> "+ ADD COMPANION";
            default -> "+ ADD ITEM";
         }, -14396867, -1);
         BannerBuilderSkin41.button(var0, var11 + 150, var24, 36, 24, "<", builderPage > 0 ? -14077369 : -15065045, -1);
         BannerBuilderSkin41.textCentered(var0, builderPage + 1 + "/" + var16, var11 + 270, var24 + 8, -5589560);
         BannerBuilderSkin41.button(var0, var11 + 192, var24, 36, 24, ">", builderPage + 1 < var16 ? -14077369 : -15065045, -1);
         BannerBuilderSkin41.button(var0, var5 + 16, var6 + var8 - 38, 92, 22, "CANCEL", -14077369, -1);
         BannerBuilderSkin41.button(var0, var5 + var7 - 174, var6 + var8 - 38, 158, 22, builderCreate && draftMode.equals("DRAFT") ? "CREATE BANNER" : "SAVE BANNER", -14396867, -1);
         int rowY = var6 + var8 - 38;
         BannerBuilderSkin41.status(var0, statusX(var5, var7), rowY, STATUS_W, draftMode, draftFacts != null && draftFacts.permanent);
         BannerBuilderSkin41.button(var0, checkX(var5, var7), rowY, CHECK_W, 22, "CHECK BANNER", -14072470, -1);
         BannerBuilderSkin41.text(
            var0,
            BannerBuilderSkin41.hovered(statusX(var5, var7), rowY, STATUS_W) ? modeHint()
            : BannerBuilderSkin41.hovered(checkX(var5, var7), rowY, CHECK_W) ? "Finds problems in this banner and tells you how to fix them."
            : switch (builderTab) {
               case "ENTITY" -> "Edit a companion to customize its summon.";
               case "ITEM" -> "Edit items to set components and quantities.";
               default -> "Click rarity to cycle tier. Pokemon can also be toggled RATE-UP.";
            },
            var5 + 122,
            var6 + var8 - 52,
            -8417885
         );
      }

      WishClient27.builder(var0, var2, var3);
   }

   private static boolean handleItemAmountClick(double var0, double var2, int var4, int var5) {
      int var6 = Math.min(560, var4 - 80);
      int var7 = Math.min(320, var5 - 100);
      int var8 = (var4 - var6) / 2;
      int var9 = (var5 - var7) / 2;
      if (!inside(var0, var2, var8 + var6 - 34, var9 + 7, 24, 20) && !inside(var0, var2, var8 + 18, var9 + var7 - 42, 110, 24)) {
         int var10 = var8 + 42;
         int var11 = var9 + 116;
         if (inside(var0, var2, var10 + 130, var11, 30, 24)) {
            itemAmountMin = Math.max(1, itemAmountMin - 1);
            if (itemAmountMax < itemAmountMin) {
               itemAmountMax = itemAmountMin;
            }

            return true;
         } else if (inside(var0, var2, var10 + 376, var11, 30, 24)) {
            itemAmountMin = Math.min(64, itemAmountMin + 1);
            if (itemAmountMax < itemAmountMin) {
               itemAmountMax = itemAmountMin;
            }

            return true;
         } else if (inside(var0, var2, var10 + 130, var11 + 52, 30, 24)) {
            itemAmountMax = Math.max(itemAmountMin, itemAmountMax - 1);
            return true;
         } else if (inside(var0, var2, var10 + 376, var11 + 52, 30, 24)) {
            itemAmountMax = Math.min(64, itemAmountMax + 1);
            return true;
         } else if (inside(var0, var2, var8 + var6 - 158, var9 + var7 - 42, 140, 24)) {
            if (itemAmountIndex >= 0 && itemAmountIndex < draftItems.size()) {
               BannerEditorHooks.DraftEntry var12 = draftItems.get(itemAmountIndex);
               var12.minAmount = Math.max(1, Math.min(64, itemAmountMin));
               var12.maxAmount = Math.max(var12.minAmount, Math.min(64, itemAmountMax));
            }

            mode = "BUILDER";
            itemAmountIndex = -1;
            return true;
         } else {
            return true;
         }
      } else {
         mode = "BUILDER";
         itemAmountIndex = -1;
         return true;
      }
   }

   private static void renderDailySettings(Object var0, int var1, int var2) throws Exception {
      int var3 = Math.min(820, var1 - 60);
      int var4 = Math.min(520, var2 - 60);
      int var5 = (var1 - var3) / 2;
      int var6 = (var2 - var4) / 2;
      panel(var0, var5, var6, var3, var4, -15656922, -12496787);
      rect(var0, var5 + 1, var6 + 1, var5 + var3 - 1, var6 + 36, -14405303);
      text(var0, "DAILY REWARD SETTINGS", var5 + 18, var6 + 14, -10133);
      button(var0, var5 + var3 - 34, var6 + 7, 24, 20, "X", -10868429, -1);
      button(
         var0,
         var5 + 28,
         var6 + 56,
         230,
         26,
         dailyRewardEnabled ? "DAILY REWARDS: ENABLED" : "DAILY REWARDS: DISABLED",
         dailyRewardEnabled ? -14396867 : -10868429,
         dailyRewardEnabled ? -10902 : -28773
      );
      text(var0, "Configure the daily item pool, amount range, and relative rarity for each reward.", var5 + 276, var6 + 64, -6509377);
      text(var0, "Lower weight = rarer. Chance is calculated from all weights in this pool.", var5 + 28, var6 + 94, -7364424);
      int var7 = var5 + 28;
      int var8 = var3 - 56;
      int var9 = var6 + 118;
      int var10 = Math.max(5, Math.min(7, (var4 - 210) / 42));
      int var11 = Math.max(1, (dailyRewards.size() + var10 - 1) / var10);
      dailyPage = Math.max(0, Math.min(dailyPage, var11 - 1));
      int var12 = dailyPage * var10;

      for (int var13 = 0; var13 < var10 && var12 + var13 < dailyRewards.size(); var13++) {
         int var14 = var12 + var13;
         BannerEditorHooks.DailyDraftEntry var15 = dailyRewards.get(var14);
         int var16 = var9 + var13 * 42;
         panel(var0, var7, var16, var8, 34, -15261391, -13944751);

         try {
            Object var17 = resolveItemStack == null ? null : resolveItemStack.invoke(null, var15.id);
            if (var17 != null) {
               invoke(drawItem, var0, var17, var7 + 7, var16 + 8);
            }
         } catch (Throwable var20) {
         }

         text(var0, truncate(pretty(var15.id), 31), var7 + 30, var16 + 10, -1);
         String var22 = "x" + var15.minAmount + (var15.maxAmount == var15.minAmount ? "" : "-" + var15.maxAmount);
         button(var0, var7 + var8 - 370, var16 + 4, 100, 26, var22, -14077369, -1);
         double var18 = dailyChancePercent(var14, var15.weight);
         button(var0, var7 + var8 - 260, var16 + 4, 180, 26, "WEIGHT " + var15.weight + "  ·  " + String.format(Locale.ROOT, "%.1f%%", var18), -13024149, -1);
         button(var0, var7 + var8 - 32, var16 + 4, 26, 26, "X", -10868429, -1);
      }

      if (dailyRewards.isEmpty()) {
         textCentered(var0, "No daily rewards configured", var5 + var3 / 2, var9 + 76, -7497041);
         textCentered(
            var0,
            dailyRewardEnabled ? "Add an item before saving while enabled." : "Daily rewards are currently disabled.",
            var5 + var3 / 2,
            var9 + 98,
            -7364424
         );
      }

      int var21 = var6 + var4 - 42;
      button(var0, var5 + 18, var21, 100, 24, "BACK", -14077369, -1);
      button(var0, var5 + 134, var21, 130, 24, "+ ADD ITEM", -14072470, -1);
      button(var0, var5 + var3 / 2 - 76, var21, 36, 24, "<", -14077369, -1);
      textCentered(var0, "PAGE " + (dailyPage + 1) + " / " + var11, var5 + var3 / 2, var21 + 9, -7364424);
      button(var0, var5 + var3 / 2 + 40, var21, 36, 24, ">", -14077369, -1);
      button(var0, var5 + var3 - 184, var21, 166, 24, "SAVE SETTINGS", -14396867, -1);
   }

   private static void renderDailyRewardSettings(Object var0, int var1, int var2) throws Exception {
      int var3 = Math.min(620, var1 - 80);
      int var4 = Math.min(400, var2 - 80);
      int var5 = (var1 - var3) / 2;
      int var6 = (var2 - var4) / 2;
      panel(var0, var5, var6, var3, var4, -15656922, -12496787);
      rect(var0, var5 + 1, var6 + 1, var5 + var3 - 1, var6 + 36, -14405303);
      text(var0, "DAILY REWARD ITEM", var5 + 18, var6 + 14, -10133);
      button(var0, var5 + var3 - 34, var6 + 7, 24, 20, "X", -10868429, -1);
      String var7 = dailyEditIndex >= 0 && dailyEditIndex < dailyRewards.size() ? pretty(dailyRewards.get(dailyEditIndex).id) : "Selected item";
      text(var0, truncate(var7, 50), var5 + 42, var6 + 56, -1);
      text(var0, "Set the granted quantity and how often this item should be selected.", var5 + 42, var6 + 78, -6509377);
      int var8 = var5 + 42;
      int var9 = var6 + 112;
      text(var0, "MINIMUM AMOUNT", var8, var9 + 8, -4799272);
      button(var0, var8 + 130, var9, 30, 24, "-", -14077369, -1);
      slider(var0, "dailyEditMin", var8 + 168, var9 + 12, 250, dailyEditMin, 1, 64, 1, NeonSkin.Tone.ICE, value -> {
         dailyEditMin = (int)value;
         dailyEditMax = Math.max(dailyEditMin, dailyEditMax);
      });
      button(var0, var8 + 426, var9, 30, 24, "+", -14077369, -1);
      textCentered(var0, String.valueOf(dailyEditMin), var8 + 492, var9 + 8, -10902);
      text(var0, "MAXIMUM AMOUNT", var8, var9 + 60, -4799272);
      button(var0, var8 + 130, var9 + 52, 30, 24, "-", -14077369, -1);
      slider(var0, "dailyEditMax", var8 + 168, var9 + 64, 250, dailyEditMax, 1, 64, 1, NeonSkin.Tone.ICE, value -> dailyEditMax = Math.max(dailyEditMin, (int)value));
      button(var0, var8 + 426, var9 + 52, 30, 24, "+", -14077369, -1);
      textCentered(var0, String.valueOf(dailyEditMax), var8 + 492, var9 + 60, -10902);
      int var10 = var9 + 118;
      text(var0, "RARITY WEIGHT", var8, var10 + 8, -4799272);
      button(var0, var8 + 92, var10, 34, 24, "-10", -14077369, -1);
      button(var0, var8 + 130, var10, 30, 24, "-", -14077369, -1);
      slider(var0, "dailyEditWeight", var8 + 168, var10 + 12, 250, dailyEditWeight, 1, 1000, 1, NeonSkin.Tone.VIOLET, value -> dailyEditWeight = (int)value);
      button(var0, var8 + 426, var10, 30, 24, "+", -14077369, -1);
      button(var0, var8 + 460, var10, 34, 24, "+10", -14077369, -1);
      textCentered(var0, String.valueOf(dailyEditWeight), var8 + 516, var10 + 8, -10902);
      double var11 = dailyChancePercent(dailyEditIndex, dailyEditWeight);
      text(var0, "Estimated daily selection chance: " + String.format(Locale.ROOT, "%.2f%%", var11), var8, var10 + 44, -3622913);
      text(var0, "Weight range: 1-1000. Lower weight means the reward is rarer.", var8, var10 + 66, -7364424);
      String var13 = dailyEditMin == dailyEditMax ? "Fixed amount: x" + dailyEditMin : "Random amount: x" + dailyEditMin + " to x" + dailyEditMax;
      text(var0, var13, var8, var10 + 88, -7364424);
      button(var0, var5 + 18, var6 + var4 - 42, 110, 24, "CANCEL", -14077369, -1);
      button(var0, var5 + var3 - 168, var6 + var4 - 42, 150, 24, "SAVE REWARD", -14396867, -1);
   }

   private static void renderItemAmountSettings(Object var0, int var1, int var2) throws Exception {
      int var3 = Math.min(560, var1 - 80);
      int var4 = Math.min(320, var2 - 100);
      int var5 = (var1 - var3) / 2;
      int var6 = (var2 - var4) / 2;
      panel(var0, var5, var6, var3, var4, -15656922, -12496787);
      rect(var0, var5 + 1, var6 + 1, var5 + var3 - 1, var6 + 36, -14405303);
      text(var0, "ITEM REWARD AMOUNT", var5 + 18, var6 + 14, -10133);
      button(var0, var5 + var3 - 34, var6 + 7, 24, 20, "X", -10868429, -1);
      String var7 = itemAmountIndex >= 0 && itemAmountIndex < draftItems.size() ? pretty(draftItems.get(itemAmountIndex).id) : "Selected item";
      text(var0, truncate(var7, 48), var5 + 42, var6 + 58, -1);
      text(var0, "Choose the quantity granted when this item reward is selected.", var5 + 42, var6 + 79, -6509377);
      int var8 = var5 + 42;
      int var9 = var6 + 116;
      text(var0, "MINIMUM AMOUNT", var8, var9 + 8, -4799272);
      button(var0, var8 + 130, var9, 30, 24, "-", -14077369, -1);
      slider(var0, "itemAmountMin", var8 + 168, var9 + 12, 200, itemAmountMin, 1, 64, 1, NeonSkin.Tone.ICE, value -> {
         itemAmountMin = (int)value;
         itemAmountMax = Math.max(itemAmountMin, itemAmountMax);
      });
      button(var0, var8 + 376, var9, 30, 24, "+", -14077369, -1);
      textCentered(var0, String.valueOf(itemAmountMin), var8 + 436, var9 + 8, -10902);
      text(var0, "MAXIMUM AMOUNT", var8, var9 + 60, -4799272);
      button(var0, var8 + 130, var9 + 52, 30, 24, "-", -14077369, -1);
      slider(var0, "itemAmountMax", var8 + 168, var9 + 64, 200, itemAmountMax, 1, 64, 1, NeonSkin.Tone.ICE, value -> itemAmountMax = Math.max(itemAmountMin, (int)value));
      button(var0, var8 + 376, var9 + 52, 30, 24, "+", -14077369, -1);
      textCentered(var0, String.valueOf(itemAmountMax), var8 + 436, var9 + 60, -10902);
      String var10 = itemAmountMin == itemAmountMax ? "Fixed reward: x" + itemAmountMin : "Random reward amount: x" + itemAmountMin + " to x" + itemAmountMax;
      text(var0, var10, var8, var9 + 108, -3622913);
      text(var0, "Allowed range: 1-64. Set MIN and MAX equal for a fixed amount.", var8, var9 + 130, -7364424);
      button(var0, var5 + 18, var6 + var4 - 42, 110, 24, "CANCEL", -14077369, -1);
      button(var0, var5 + var3 - 158, var6 + var4 - 42, 140, 24, "SAVE AMOUNT", -14396867, -1);
   }

   private static void renderIvSettings(Object var0, int var1, int var2) throws Exception {
      int var3 = Math.min(620, var1 - 70);
      int var4 = Math.min(420, var2 - 70);
      int var5 = (var1 - var3) / 2;
      int var6 = (var2 - var4) / 2;
      panel(var0, var5, var6, var3, var4, -15656922, -12496787);
      rect(var0, var5 + 1, var6 + 1, var5 + var3 - 1, var6 + 36, -14405303);
      text(var0, "POKEMON IV SETTINGS", var5 + 18, var6 + 14, -10133);
      button(var0, var5 + var3 - 34, var6 + 7, 24, 20, "X", -10868429, -1);
      text(var0, "Choose how many perfect 31-IV stats a Pokemon can receive for each rarity.", var5 + 24, var6 + 52, -6509377);
      int var7 = var5 + 42;
      int var8 = var6 + 88;
      text(var0, "RARITY", var7, var8 - 22, -8219733);
      text(var0, "MIN PERFECT", var7 + 138, var8 - 22, -8219733);
      text(var0, "MAX PERFECT", var7 + 348, var8 - 22, -8219733);

      for (int var9 = 0; var9 < RARITIES.length; var9++) {
         int var10 = var8 + var9 * 46;
         panel(var0, var7, var10 - 5, var3 - 84, 34, -15261391, -13944751);
         text(var0, RARITIES[var9].toUpperCase(Locale.ROOT), var7 + 12, var10 + 7, -1);
         int rarity = var9;
         button(var0, var7 + 110, var10 + 1, 22, 22, "-", -14077369, -1);
         slider(var0, "ivMin" + rarity, var7 + 138, var10 + 12, 110, draftIvMin[rarity], 0, 6, 1, NeonSkin.Tone.ICE, value -> {
            draftIvMin[rarity] = (int)value;
            draftIvMax[rarity] = Math.max(draftIvMin[rarity], draftIvMax[rarity]);
         });
         button(var0, var7 + 254, var10 + 1, 22, 22, "+", -14077369, -1);
         textCentered(var0, String.valueOf(draftIvMin[rarity]), var7 + 292, var10 + 8, -10902);
         button(var0, var7 + 320, var10 + 1, 22, 22, "-", -14077369, -1);
         slider(var0, "ivMax" + rarity, var7 + 348, var10 + 12, 110, draftIvMax[rarity], 0, 6, 1, NeonSkin.Tone.VIOLET, value -> {
            draftIvMax[rarity] = (int)value;
            draftIvMin[rarity] = Math.min(draftIvMin[rarity], draftIvMax[rarity]);
         });
         button(var0, var7 + 464, var10 + 1, 22, 22, "+", -14077369, -1);
         textCentered(var0, String.valueOf(draftIvMax[rarity]), var7 + 502, var10 + 8, -10902);
      }

      text(var0, "0-0 = no guaranteed perfect IVs. 6-6 = guaranteed 6 perfect IVs.", var5 + 24, var6 + var4 - 66, -7364424);
      button(var0, var5 + 18, var6 + var4 - 40, 100, 22, "BACK", -14077369, -1);
      button(var0, var5 + var3 - 128, var6 + var4 - 40, 110, 22, "DONE", -14396867, -1);
   }

   private static void renderAutoSettings(Object var0, int var1, int var2) throws Exception {
      int var3 = Math.min(680, var1 - 70);
      int var4 = Math.min(440, var2 - 70);
      int var5 = (var1 - var3) / 2;
      int var6 = (var2 - var4) / 2;
      panel(var0, var5, var6, var3, var4, -15656922, -12496787);
      rect(var0, var5 + 1, var6 + 1, var5 + var3 - 1, var6 + 36, -14405303);
      text(var0, "AUTO SCHEDULER SETTINGS", var5 + 18, var6 + 14, -10133);
      button(var0, var5 + var3 - 34, var6 + 7, 24, 20, "X", -10868429, -1);
      text(var0, "These settings affect automatic banner rotation only. Manual schedules are unchanged.", var5 + 24, var6 + 52, -6509377);
      int var7 = var5 + 46;
      int var8 = var6 + 104;
      panel(var0, var7 - 14, var8 - 14, var3 - 64, 44, -15261391, -13944751);
      text(var0, "ACTIVE AUTO BANNERS", var7, var8 + 7, -1);
      button(var0, var7 + 200, var8, 30, 22, "-", -14077369, -1);
      slider(var0, "autoSlots", var7 + 238, var8 + 11, 150, autoSlots, 1, 3, 1, NeonSkin.Tone.MINT, value -> autoSlots = (int)value);
      button(var0, var7 + 396, var8, 30, 22, "+", -14077369, -1);
      textCentered(var0, String.valueOf(autoSlots), var7 + 446, var8 + 7, -7343934);
      text(var0, "Up to 3 at once", var7 + 470, var8 + 7, -8219733);
      panel(var0, var7 - 14, var8 + 44, var3 - 64, 44, -15261391, -13944751);
      text(var0, "AUTO SCHEDULED / UPCOMING", var7, var8 + 65, -1);
      button(var0, var7 + 200, var8 + 58, 30, 22, "-", -14077369, -1);
      slider(var0, "autoUpcoming", var7 + 238, var8 + 69, 150, autoUpcoming, 0, 30, 1, NeonSkin.Tone.GOLD, value -> autoUpcoming = (int)value);
      button(var0, var7 + 396, var8 + 58, 30, 22, "+", -14077369, -1);
      textCentered(var0, String.valueOf(autoUpcoming), var7 + 446, var8 + 65, -10902);
      text(var0, "Queued banners", var7 + 470, var8 + 65, -8219733);
      panel(var0, var7 - 14, var8 + 102, var3 - 64, 44, -15261391, -13944751);
      text(var0, "AUTO BANNER DURATION", var7, var8 + 123, -1);
      button(var0, var7 + 300, var8 + 116, 38, 22, "<", -14077369, -1);
      button(var0, var7 + 344, var8 + 116, 38, 22, ">", -14077369, -1);
      text(var0, DURATION_NAMES[autoDurationChoice], var7 + 402, var8 + 123, -10902);
      text(var0, "Save or Refresh immediately realigns live + upcoming AUTO banners.", var5 + 32, var6 + var4 - 78, -7364424);
      button(var0, var5 + 18, var6 + var4 - 40, 100, 22, "BACK", -14077369, -1);
      button(var0, var5 + var3 - 190, var6 + var4 - 40, 172, 22, "SAVE AUTO SETTINGS", -14396867, -1);
      AutoSchedulerRefreshHooks.renderAutoSettings(var0, var1, var2);
   }

   private static void renderPitySettings(Object var0, int var1, int var2) throws Exception {
      int var3 = Math.min(680, var1 - 70);
      int var4 = Math.min(400, var2 - 70);
      int var5 = (var1 - var3) / 2;
      int var6 = (var2 - var4) / 2;
      panel(var0, var5, var6, var3, var4, -15656922, -12496787);
      rect(var0, var5 + 1, var6 + 1, var5 + var3 - 1, var6 + 36, -14405303);
      text(var0, "PITY COUNTER SETTINGS", var5 + 18, var6 + 14, -10133);
      button(var0, var5 + var3 - 34, var6 + 7, 24, 20, "X", -10868429, -1);
      text(var0, "Hard pity = maximum pulls without that rarity before it is forced.", var5 + 24, var6 + 52, -6509377);
      int var7 = var5 + 46;
      int var8 = var6 + 104;
      String[] var9 = new String[]{"EPIC HARD PITY", "ULTRA HARD PITY", "LEGENDARY HARD PITY"};
      int[] var10 = new int[]{pityEpic, pityUltra, pityLegendary};
      int[] var11 = new int[]{-3830529, -10041089, -38022};

      for (int var12 = 0; var12 < 3; var12++) {
         int var13 = var8 + var12 * 58;
         panel(var0, var7 - 14, var13 - 14, var3 - 64, 44, -15261391, -13944751);
         text(var0, var9[var12], var7, var13 + 7, var11[var12]);
         button(var0, var7 + 300, var13, 38, 22, "-", -14077369, -1);
         button(var0, var7 + 344, var13, 38, 22, "+", -14077369, -1);
         button(var0, var7 + 392, var13, 48, 22, "-10", -14077369, -1);
         button(var0, var7 + 446, var13, 48, 22, "+10", -14077369, -1);
         text(var0, var10[var12] + " PULLS", var7 + 510, var13 + 7, -10902);
      }

      text(var0, "Changes apply globally to all players and banners using the normal pity system.", var5 + 24, var6 + var4 - 70, -7364424);
      button(var0, var5 + 18, var6 + var4 - 40, 100, 22, "BACK", -14077369, -1);
      button(var0, var5 + var3 - 168, var6 + var4 - 40, 150, 22, "SAVE PITY", -14396867, -1);
   }

   private static void renderSearch(Object var0, int var1, int var2) throws Exception {
      int var3 = Math.min(760, var1 - 60);
      int var4 = Math.min(520, var2 - 60);
      int var5 = (var1 - var3) / 2;
      int var6 = (var2 - var4) / 2;
      panel(var0, var5, var6, var3, var4, -15656922, -12496787);
      rect(var0, var5 + 1, var6 + 1, var5 + var3 - 1, var6 + 36, -14405303);
      text(var0, "SEARCH " + searchType, var5 + 18, var6 + 14, -10133);
      button(var0, var5 + var3 - 34, var6 + 7, 24, 20, "X", -10868429, -1);
      int var7 = searchType.equals("POKEMON") ? var3 - 294 : var3 - 174;
      panel(var0, var5 + 28, var6 + 58, var7, 24, -15920096, -10902);
      text(var0, truncate(searchQuery + "_", searchType.equals("POKEMON") ? 48 : 60), var5 + 36, var6 + 66, -1);
      if (searchType.equals("POKEMON")) {
         button(var0, var5 + var3 - 256, var6 + 58, 110, 24, truncate(searchSourceLabel(), 17), -13722945, -1);
      }

      button(var0, var5 + var3 - 136, var6 + 58, 106, 24, "SEARCH", -14072470, -1);
      int var8 = var6 + 100;
      int var9 = Math.max(6, Math.min(10, (var4 - 170) / 34));
      int var10 = Math.max(1, (searchResults.size() + var9 - 1) / var9);
      searchPage = Math.max(0, Math.min(searchPage, var10 - 1));
      int var11 = searchPage * var9;

      for (int var12 = 0; var12 < var9 && var11 + var12 < searchResults.size(); var12++) {
         BannerEditorHooks.SearchEntry var13 = searchResults.get(var11 + var12);
         int var14 = var8 + var12 * 34;
         panel(var0, var5 + 28, var14, var3 - 56, 30, -15261391, -13944751);

         try {
            Object var15 = searchType.equals("ITEM")
               ? (resolveItemStack == null ? null : resolveItemStack.invoke(null, var13.id))
               : (createPokemonStackFromId == null ? null : createPokemonStackFromId.invoke(null, var13.id));
            if (var15 != null) {
               invoke(drawItem, var0, var15, var5 + 34, var14 + 7);
            }
         } catch (Throwable var16) {
         }

         text(var0, truncate(pretty(var13.id), 24), var5 + 58, var14 + 10, -1);
         text(var0, truncate(var13.id, 30), var5 + 236, var14 + 10, -7364424);
         chip(var0, var5 + var3 - 176, var14 + 6, 92, var13.rarity.toUpperCase(Locale.ROOT), rarityColor(var13.rarity), -1);
         text(var0, "+", var5 + var3 - 58, var14 + 10, -7343934);
      }

      if (searchResults.isEmpty()) {
         String var17 = searchQuery.isBlank()
            ? (searchType.equals("POKEMON") ? "No Pokemon in source: " + searchSourceLabel() : "Start typing to search the full server registry.")
            : "No registered matches.";
         text(var0, truncate(var17, 78), var5 + 30, var8 + 12, -7497041);
      }

      button(var0, var5 + 16, var6 + var4 - 38, 92, 22, "BACK", -14077369, -1);
      button(var0, var5 + var3 / 2 - 60, var6 + var4 - 38, 36, 22, "<", searchPage > 0 ? -14077369 : -15065045, -1);
      textCentered(var0, searchPage + 1 + "/" + var10, var5 + var3 / 2, var6 + var4 - 30, -5589560);
      button(var0, var5 + var3 / 2 + 24, var6 + var4 - 38, 36, 22, ">", searchPage + 1 < var10 ? -14077369 : -15065045, -1);
   }

   private static void renderImagePicker(Object var0, int var1, int var2) throws Exception {
      int var3 = Math.min(800, var1 - 60);
      int var4 = Math.min(520, var2 - 60);
      int var5 = (var1 - var3) / 2;
      int var6 = (var2 - var4) / 2;
      panel(var0, var5, var6, var3, var4, -15656922, -12496787);
      rect(var0, var5 + 1, var6 + 1, var5 + var3 - 1, var6 + 36, -14405303);
      text(var0, "SELECT BANNER IMAGE", var5 + 18, var6 + 14, -10133);
      button(var0, var5 + var3 - 34, var6 + 7, 24, 20, "X", -10868429, -1);
      List var7 = imageChoices();
      int var8 = Math.max(5, Math.min(8, (var4 - 100) / 48));
      int var9 = Math.max(1, (var7.size() + var8 - 1) / var8);
      imagePage = Math.max(0, Math.min(imagePage, var9 - 1));
      int var10 = imagePage * var8;
      int var11 = var6 + 56;

      for (int var12 = 0; var12 < var8 && var10 + var12 < var7.size(); var12++) {
         BannerEditorHooks.ImageChoice var13 = (BannerEditorHooks.ImageChoice)var7.get(var10 + var12);
         int var14 = var11 + var12 * 48;
         panel(var0, var5 + 24, var14, var3 - 48, 42, var13.texture.equals(draftTexture) ? -14337451 : -15261391, -13944751);
         invoke(drawBannerTexture, var0, var13.texture, var5 + 30, var14 + 4, 180, 34);
         text(var0, truncate(var13.name, 30), var5 + 226, var14 + 14, -1);
         if (var13.texture.equals(draftTexture)) {
            text(var0, "SELECTED", var5 + var3 - 106, var14 + 14, -7343934);
         }
      }

      button(var0, var5 + 16, var6 + var4 - 38, 92, 22, "BACK", -14077369, -1);
      button(var0, var5 + var3 / 2 - 60, var6 + var4 - 38, 36, 22, "<", imagePage > 0 ? -14077369 : -15065045, -1);
      textCentered(var0, imagePage + 1 + "/" + var9, var5 + var3 / 2, var6 + var4 - 30, -5589560);
      button(var0, var5 + var3 / 2 + 24, var6 + var4 - 38, 36, 22, ">", imagePage + 1 < var9 ? -14077369 : -15065045, -1);
      text(var0, "Images come from banner textures already installed in the resource pack.", var5 + 24, var6 + var4 - 66, -8417885);
   }

   private static List<BannerEditorHooks.ImageChoice> imageChoices() {
      LinkedHashMap var0 = new LinkedHashMap();
      synchronized (catalog) {
         for (BannerEditorHooks.CatalogBanner var3 : catalog.values()) {
            if (var3.texture != null && !var3.texture.isBlank()) {
               var0.putIfAbsent(var3.texture, new BannerEditorHooks.ImageChoice(var3.name, var3.texture));
            }
         }
      }

      return new ArrayList<>(var0.values());
   }

   private static void requestCatalog() {
      sendActionRaw("CATALOG", false);
   }

   private static void sendAction(String var0) {
      var0 = WishClient27.action(PokemonEntrySettingsHooks.decorateSaveAction(var0));
      sendActionRaw(var0, true);
   }

   private static void sendActionRaw(String var0, boolean var1) {
      if (!ProgressClient28.intercept(var0)) {
         try {
            ClientPlayNetworking.send(new BannerEditorC2S("@CBEDITOR_ACTION|" + var0));
            if (var1) {
               localNotice(true, "Sending...");
            }
         } catch (Throwable var3) {
            System.err.println("[CobbleGacha] Editor send failed: " + var3);
            if (var1) {
               localNotice(false, "Could not send editor action");
            }
         }
      }
   }

   private static void previewSelected(BannerEditorHooks.ViewBanner var0) {
      try {
         var screen = net.minecraft.client.Minecraft.getInstance().screen;
         var var3 = screen instanceof com.cobbleserverutils.GachaScreen current ? current : null;

         if (var3 != null) {
            Field var10 = var3.getClass().getDeclaredField("cobbleBannerTest$selectedBanner");
            var10.setAccessible(true);
            var10.setInt(var3, var0.index);
            open = false;
            mode = "MAIN";
         } else {
            localNotice(false, "Gacha screen not available");
         }
      } catch (Throwable var9) {
         localNotice(false, "Preview failed");
      }
   }

   private static void localNotice(boolean var0, String var1) {
      noticeOk = var0;
      notice = var1;
      noticeUntil = System.currentTimeMillis() + 2800L;
   }

   private static List<BannerEditorHooks.ViewBanner> filtered(List<BannerEditorHooks.ViewBanner> var0) {
      record Place(BannerEditorHooks.ViewBanner banner, int group, long start) {}
      // Read each banner's state once: it changes with the clock, which must not move while the list is being sorted.
      var places = new ArrayList<Place>();
      for (BannerEditorHooks.ViewBanner banner : var0) {
         boolean active = banner.active(), waiting = !active && banner.scheduled;
         if (filter.equals("ACTIVE") && !active || filter.equals("SCHEDULED") && !waiting) continue;
         places.add(new Place(banner, active ? 0 : waiting ? 1 : 2, waiting ? banner.startsInMs + banner.syncAt : 0));
      }
      var name = java.util.Comparator.comparing((Place place) -> place.banner.name, String.CASE_INSENSITIVE_ORDER);
      if (order == Order.NAME) places.sort(name);
      // Live first, then the next to start, then the inactive ones.
      if (order == Order.STATUS) places.sort(java.util.Comparator.comparingInt(Place::group).thenComparingLong(place -> place.start / 1000).thenComparing(name));
      var shown = new ArrayList<BannerEditorHooks.ViewBanner>();
      for (Place place : places) shown.add(place.banner);
      return shown;
   }

   private static void applyPendingSelection(List<BannerEditorHooks.ViewBanner> var0) {
      if (pendingSelectId != null && !pendingSelectId.isBlank()) {
         for (BannerEditorHooks.ViewBanner var2 : var0) {
            if (var2.id.equalsIgnoreCase(pendingSelectId)) {
               selectedIndex = var2.index;
               pendingSelectId = "";
               return;
            }
         }
      }
   }

   private static boolean inside(double var0, double var2, int var4, int var5, int var6, int var7) {
      return MenuEffects.inside(var0, var2, var4, var5, var6, var7);
   }

   private static void ensureSelected(List<BannerEditorHooks.ViewBanner> var0) {
      if (var0 != null && !var0.isEmpty()) {
         for (BannerEditorHooks.ViewBanner var2 : var0) {
            if (var2.index == selectedIndex) {
               return;
            }
         }

         BannerEditorHooks.ViewBanner var4 = null;

         for (BannerEditorHooks.ViewBanner var3 : var0) {
            if (!var3.permanent && var3.active()) {
               var4 = var3;
               break;
            }
         }

         if (var4 == null) {
            for (BannerEditorHooks.ViewBanner var7 : var0) {
               if (!var7.permanent) {
                  var4 = var7;
                  break;
               }
            }
         }

         if (var4 == null) {
            var4 = (BannerEditorHooks.ViewBanner)var0.get(0);
         }

         selectedIndex = var4.index;
      }
   }

   private static BannerEditorHooks.ViewBanner selected(List<BannerEditorHooks.ViewBanner> var0) {
      for (BannerEditorHooks.ViewBanner var2 : var0) {
         if (var2.index == selectedIndex) {
            return var2;
         }
      }

      return (BannerEditorHooks.ViewBanner)var0.get(0);
   }

   private static String timer(BannerEditorHooks.ViewBanner var0) {
      if (var0.permanent) {
         return "PERMANENT";
      } else {
         long var1 = var0.remainingNow();
         return var1 <= 0L ? "--" : longDelay(var1);
      }
   }

   private static String shortDelay(long var0) {
      if (var0 < 0L) {
         return "--";
      } else {
         long var2 = var0 / 60000L;
         if (var2 < 60L) {
            return Math.max(1L, var2) + "M";
         } else {
            long var4 = var2 / 60L;
            long var6 = var4 / 24L;
            return var6 > 0L ? var6 + "D " + var4 % 24L + "H" : var4 + "H";
         }
      }
   }

   private static String longDelay(long var0) {
      if (var0 < 0L) {
         return "--";
      } else {
         long var2 = var0 / 60000L;
         long var4 = var2 / 1440L;
         long var6 = var2 / 60L % 24L;
         long var8 = var2 % 60L;
         if (var4 > 0L) {
            return var4 + "d " + var6 + "h";
         } else {
            return var6 > 0L ? var6 + "h " + var8 + "m" : Math.max(1L, var8) + "m";
         }
      }
   }

   private static List<BannerEditorHooks.ViewBanner> banners() throws Exception {
      init(null);
      ArrayList var0 = new ArrayList();
      Map var1 = (Map)clientBannersField.get(null);
      synchronized (catalog) {
         if (!catalog.isEmpty()) {
            for (BannerEditorHooks.CatalogBanner var10 : catalog.values()) {
               BannerEditorHooks.ViewBanner var11 = new BannerEditorHooks.ViewBanner();
               var11.index = var10.index;
               var11.id = var10.id;
               var11.name = var10.name;
               var11.texture = var10.texture;
               var11.permanent = var10.permanent;
               var11.remainingMs = var10.remainingMs;
               var11.accent = var10.accent;
               var11.fifty = var10.fifty;
               var11.multiplier = var10.multiplier;
               var11.defaultDurationMs = var10.defaultDurationMs;
               var11.scheduled = var10.scheduled;
               var11.startsInMs = var10.startsInMs;
               var11.rateUps = var10.rateUps;
               var11.syncAt = catalogSyncAtMs;
               Object var6 = var1.get(var10.index);
               if (var6 != null) {
                  var11.remainingMs = longField(var6, cbRemaining);
                  var11.syncAt = System.currentTimeMillis();
               }

               var0.add(var11);
            }
         } else {
            for (Object var4 : var1.values()) {
               BannerEditorHooks.ViewBanner var5 = new BannerEditorHooks.ViewBanner();
               var5.index = intField(var4, cbIndex);
               var5.id = strField(var4, cbId);
               var5.name = strField(var4, cbName);
               var5.texture = strField(var4, cbTexture);
               var5.permanent = boolField(var4, cbPermanent);
               var5.remainingMs = longField(var4, cbRemaining);
               var5.accent = intField(var4, cbAccent);
               var5.fifty = boolField(var4, cbFifty);
               var5.multiplier = doubleField(var4, cbMultiplier);
               var5.defaultDurationMs = 86400000L;
               var5.startsInMs = -1L;
               var5.rateUps = "";
               var5.syncAt = System.currentTimeMillis();
               var0.add(var5);
            }
         }
      }

      var0.sort(Comparator.comparingInt(var0x -> ((BannerEditorHooks.ViewBanner)var0x).index));
      return var0;
   }

   private static List<Object> featuredPool(BannerEditorHooks.ViewBanner var0) throws Exception {
      Map var1 = (Map)clientBannersField.get(null);
      Object var2 = var1.get(var0.index);
      if (var2 == null) {
         return List.of();
      } else {
         String var3 = strField(var2, cbId);
         if (!var0.id.equalsIgnoreCase(var3)) {
            return List.of();
         } else {
            Map var4 = (Map)cachedPoolsField.get(null);
            List var5 = (List)var4.get(var0.index);
            if (var5 == null) {
               return List.of();
            } else {
               ArrayList var6 = new ArrayList();
               HashSet var7 = new HashSet();

               for (Object var9 : var5) {
                  if (com.cobbleserverutils.client.WishHud30.featuredReward(var9)) {
                     String var10 = strField(var9, peName).toLowerCase(Locale.ROOT);
                     if (var7.add(var10)) {
                        var6.add(var9);
                     }
                  }
               }

               return var6;
            }
         }
      }
   }

   private static List<String> canonicalRateUpIds(String var0) {
      LinkedHashMap var1 = new LinkedHashMap();
      if (var0 != null && !var0.isBlank()) {
         for (String var5 : var0.split(",")) {
            String var6 = var5 == null ? "" : var5.trim().toLowerCase(Locale.ROOT);
            if (!var6.isEmpty()) {
               int var7 = var6.indexOf(58);
               String var8 = var7 >= 0 ? var6.substring(var7 + 1) : var6;
               if (!var8.isBlank()) {
                  String var9 = var7 >= 0 ? var6 : "cobblemon:" + var8;
                  var1.putIfAbsent(var8, var9);
               }
            }
         }

         return new ArrayList<>(var1.values());
      } else {
         return new ArrayList<>();
      }
   }

   private static int rarityIndex(String var0) {
      for (int var1 = 0; var1 < RARITIES.length; var1++) {
         if (RARITIES[var1].equalsIgnoreCase(var0)) {
            return var1;
         }
      }

      return -1;
   }

   private static String nextRarity(String var0) {
      int var1 = 0;

      while (var1 < RARITIES.length && !RARITIES[var1].equalsIgnoreCase(var0)) {
         var1++;
      }

      return RARITIES[(var1 + 1) % RARITIES.length];
   }

   private static String cleanRarity(String var0) {
      if (var0 != null) {
         for (String var4 : RARITIES) {
            if (var4.equalsIgnoreCase(var0)) {
               return var4;
            }
         }
      }

      return "rare";
   }

   private static int rarityColor(String var0) {
      String var1 = cleanRarity(var0);

      return switch (var1) {
         case "common" -> -12892585;
         case "rare" -> -13544822;
         case "epic" -> -9943666;
         case "ultra" -> -7644379;
         case "legendary" -> -7705827;
         default -> -14077369;
      };
   }

   private static synchronized void init(Object var0) throws Exception {
      if (init) {
         if (var0 != null && fill == null) {
            findFill(var0.getClass());
         }
      } else {
         Class<BannerDirectHooks> var1 = BannerDirectHooks.class;
         clientBannersField = field(var1, "clientBanners");
         cachedPoolsField = field(var1, "cachedPools");
         Class var2 = Class.forName("com.cobbleserverutils.banner.BannerDirectHooks$ClientBanner");
         cbIndex = field(var2, "index");
         cbId = field(var2, "id");
         cbName = field(var2, "name");
         cbTexture = field(var2, "texture");
         cbPermanent = field(var2, "permanent");
         cbRemaining = field(var2, "remainingMs");
         cbAccent = field(var2, "accent");
         cbFifty = field(var2, "fiftyFifty");
         cbMultiplier = field(var2, "multiplier");
         Class var3 = Class.forName("com.cobbleserverutils.banner.BannerDirectHooks$PoolEntry");
         peName = field(var3, "name");
         peFeatured = field(var3, "featured");
         pePokemon = field(var3, "pokemon");
         peGetStack = var3.getDeclaredMethod("getStack");
         peGetStack.setAccessible(true);
         drawBannerTexture = find(var1, "drawBannerTexture", 6);
         drawPixelText = find(var1, "drawPixelText", 5);
         drawPixelTextCentered = find(var1, "drawPixelTextCentered", 5);
         drawItem = find(var1, "drawItem", 4);

         try {
            createPokemonStackFromId = find(var1, "createPokemonStackFromId", 1);
         } catch (Throwable var6) {
         }

         try {
            resolveItemStack = find(var1, "resolveItemStack", 1);
         } catch (Throwable var5) {
         }

         if (var0 != null) {
            findFill(var0.getClass());
         }

         init = true;
      }
   }

   private static void findFill(Class<?> var0) {
      for (Method var4 : var0.getMethods()) {
         if (var4.getName().equals("fill") && var4.getParameterCount() == 5) {
            fill = var4;
            var4.setAccessible(true);
            break;
         }
      }
   }

   private static Field field(Class<?> var0, String var1) throws Exception {
      Field var2 = var0.getDeclaredField(var1);
      var2.setAccessible(true);
      return var2;
   }

   private static Method find(Class<?> var0, String var1, int var2) throws Exception {
      for (Method var6 : var0.getDeclaredMethods()) {
         if (var6.getName().equals(var1) && var6.getParameterCount() == var2) {
            var6.setAccessible(true);
            return var6;
         }
      }

      throw new NoSuchMethodException(var1);
   }

   private static Object invoke(Method var0, Object... var1) throws Exception {
      return var0.invoke(null, var1);
   }

   private static int intField(Object var0, Field var1) throws Exception {
      return var1.getInt(var0);
   }

   private static long longField(Object var0, Field var1) throws Exception {
      return var1.getLong(var0);
   }

   private static double doubleField(Object var0, Field var1) throws Exception {
      return var1.getDouble(var0);
   }

   private static boolean boolField(Object var0, Field var1) throws Exception {
      return var1.getBoolean(var0);
   }

   private static String strField(Object var0, Field var1) throws Exception {
      Object var2 = var1.get(var0);
      return var2 == null ? "" : String.valueOf(var2);
   }

   private static String pretty(String var0) {
      if (var0 == null) {
         return "";
      } else if (PokemonVariantCatalog24.isVariant(var0)) {
         return PokemonVariantCatalog24.display(var0);
      } else {
         int var1 = var0.indexOf(58);
         if (var1 >= 0) {
            var0 = var0.substring(var1 + 1);
         }

         var0 = var0.replace('_', ' ').replace('-', ' ');
         StringBuilder var2 = new StringBuilder();
         boolean var3 = true;

         for (char var7 : var0.toCharArray()) {
            if (var7 == ' ') {
               var2.append(' ');
               var3 = true;
            } else {
               var2.append(var3 ? Character.toUpperCase(var7) : var7);
               var3 = false;
            }
         }

         return var2.toString();
      }
   }

   private static void card(Object var0, int var1, int var2, int var3, int var4) throws Exception {
      rect(var0, var1, var2, var1 + var3, var2 + 54, -15195596);
      rect(var0, var1, var2, var1 + var3, var2 + 2, 0xFF000000 | var4 & 16777215);
   }

   private static void rect(Object var0, int var1, int var2, int var3, int var4, int var5) throws Exception {
      EditorSkin43.rect(var0, var1, var2, var3, var4, var5);
   }

   private static void panel(Object var0, int var1, int var2, int var3, int var4, int var5, int var6) throws Exception {
      EditorSkin43.panel(var0, var1, var2, var3, var4, var5, var6);
   }

   private static void button(Object var0, int var1, int var2, int var3, int var4, String var5, int var6, int var7) throws Exception {
      EditorSkin43.button(var0, var1, var2, var3, var4, var5, var6, var7);
   }

   private static void chip(Object var0, int var1, int var2, int var3, String var4, int var5, int var6) throws Exception {
      EditorSkin43.chip(var0, var1, var2, var3, var4, var5, var6);
   }

   private static void text(Object var0, String var1, int var2, int var3, int var4) throws Exception {
      EditorSkin43.text(var0, var1, var2, var3, var4);
   }

   private static void textCentered(Object var0, String var1, int var2, int var3, int var4) throws Exception {
      EditorSkin43.textCentered(var0, var1, var2, var3, var4);
   }

   private static String truncate(String var0, int var1) {
      if (var0 == null) {
         return "";
      } else {
         return var0.length() <= var1 ? var0 : var0.substring(0, Math.max(0, var1 - 2)) + "..";
      }
   }

   private static final class CatalogBanner {
      final int index;
      final int accent;
      final String id;
      final String name;
      final String texture;
      final String rateUps;
      final boolean permanent;
      final boolean fifty;
      final boolean scheduled;
      final long remainingMs;
      final long defaultDurationMs;
      final long startsInMs;
      final double multiplier;

      CatalogBanner(
         int var1,
         String var2,
         String var3,
         String var4,
         boolean var5,
         long var6,
         int var8,
         boolean var9,
         double var10,
         long var12,
         boolean var14,
         long var15,
         String var17
      ) {
         this.index = var1;
         this.id = var2;
         this.name = var3;
         this.texture = var4;
         this.permanent = var5;
         this.remainingMs = var6;
         this.accent = var8;
         this.fifty = var9;
         this.multiplier = var10;
         this.defaultDurationMs = var12;
         this.scheduled = var14;
         this.startsInMs = var15;
         this.rateUps = var17;
      }
   }

   private static final class DailyDraftEntry {
      String id;
      int minAmount;
      int maxAmount;
      int weight;

      DailyDraftEntry(String var1, int var2, int var3, int var4) {
         this.id = var1;
         this.minAmount = Math.max(1, Math.min(64, var2));
         this.maxAmount = Math.max(this.minAmount, Math.min(64, var3));
         this.weight = Math.max(1, Math.min(1000, var4));
      }
   }

   private static String initialRewardTab() {
      if (com.cobbleserverutils.client.WishClient27.pokemonMode()) return "POKEMON";
      return com.cobbleserverutils.client.WishClient27.companionMode() ? "ENTITY" : "ITEM";
   }

   private static List<String> rewardTabs() {
      if (com.cobbleserverutils.client.WishClient27.mixedMode()) return List.of("POKEMON", "ENTITY", "ITEM");
      var first = initialRewardTab();
      return first.equals("ITEM") ? List.of("ITEM") : List.of(first, "ITEM");
   }

   private static int durationOffset() {
      return 128;
   }

   private static int editButtonX(int left, int width) {
      return left + width - 298;
   }

   private static List<DraftEntry> visibleRewards() {
      if (builderTab.equals("POKEMON")) return draftPokemon;
      if (!com.cobbleserverutils.client.WishClient27.companionMode()) return draftItems;
      return draftItems.stream().filter(row -> row.companion() == builderTab.equals("ENTITY")).toList();
   }

   private static void openCompanion(DraftEntry entry) {
      com.cobbleserverutils.machine.client.BannerCompanionScreen.open(
            entry == null ? null : entry.companionStack(), entry == null ? 1 : entry.minAmount, entry == null ? 1 : entry.maxAmount,
            id -> draftItems.stream().anyMatch(row -> row != entry && row.id.equals(id)),
            (id, min, max) -> {
               if (entry == null) draftItems.add(new DraftEntry(id, "common", false, true, min, max));
               else {
                  entry.id = id;
                  entry.minAmount = min;
                  entry.maxAmount = max;
               }
            });
   }

   private static final class DraftEntry {
      String id;
      String rarity;
      boolean rateUp;
      boolean item;
      int minAmount;
      int maxAmount;
      String checkedId;
      net.minecraft.world.item.ItemStack summonItem;

      net.minecraft.world.item.ItemStack companionStack() {
         if (!id.equals(checkedId)) {
            checkedId = id;
            summonItem = null;
            Object stack = com.cobbleserverutils.client.BannerItemEditor.resolveCustom(id);
            if (stack instanceof net.minecraft.world.item.ItemStack itemStack
                  && com.cobbleserverutils.mode.CompanionRewards.kind(itemStack) != null) summonItem = itemStack;
         }
         return summonItem;
      }

      boolean companion() { return companionStack() != null; }

      boolean featured() {
         if (!item) return rateUp;
         if (!BannerItemStacks.encoded(id)) return false;
         return itemStack() instanceof net.minecraft.world.item.ItemStack stack && BannerItemStacks.featured(stack);
      }

      private Object itemStack() {
         if (!id.equals(cachedPreviewId)) {
            cachedPreviewId = id;
            cachedPreview = com.cobbleserverutils.client.BannerItemEditor.resolveCustom(id);
         }
         return cachedPreview;
      }

      private String cachedPreviewId;
      private Object cachedPreview;

      void toggleRateUp() {
         if (!item) {
            rateUp = !rateUp;
            return;
         }
         if (!(itemStack() instanceof net.minecraft.world.item.ItemStack existing)) return;
         var stack = existing.copy();
         BannerItemStacks.setFeatured(stack, !BannerItemStacks.featured(stack));
         try {
            id = BannerItemStacks.fromStack(stack, net.minecraft.client.Minecraft.getInstance().level.registryAccess());
         } catch (IllegalArgumentException invalid) {
            localNotice(false, invalid.getMessage());
         }
      }

      String companionName() { return com.cobbleserverutils.mode.CompanionRewards.name(companionStack()).getString(); }

      DraftEntry(String var1, String var2, boolean var3, boolean var4) {
         this(var1, var2, var3, var4, 1, 1);
      }

      DraftEntry(String var1, String var2, boolean var3, boolean var4, int var5, int var6) {
         this.id = var1;
         this.rarity = BannerEditorHooks.cleanRarity(var2);
         this.rateUp = var3;
         this.item = var4;
         this.minAmount = Math.max(1, var5);
         this.maxAmount = Math.max(this.minAmount, var6);
      }
   }

   private static final class ImageChoice {
      String name;
      String texture;

      ImageChoice(String var1, String var2) {
         this.name = var1;
         this.texture = var2;
      }
   }

   private static final class SearchEntry {
      String id;
      String rarity;

      SearchEntry(String var1, String var2) {
         this.id = var1;
         this.rarity = BannerEditorHooks.cleanRarity(var2);
      }
   }

   private static final class ViewBanner {
      int index;
      int accent;
      String id;
      String name;
      String texture;
      String rateUps;
      boolean permanent;
      boolean fifty;
      boolean scheduled;
      long remainingMs;
      long defaultDurationMs;
      long startsInMs;
      long syncAt;
      double multiplier;

      boolean active() {
         if (this.permanent) {
            if (this.remainingMs > 0L) {
               return true;
            }
         } else if (this.remainingNow() > 0L) {
            return true;
         }

         return false;
      }

      boolean waiting() { return this.scheduled && !this.active(); }

      long remainingNow() {
         if (this.permanent) {
            return this.remainingMs > 0L ? Long.MAX_VALUE : 0L;
         } else {
            return Math.max(0L, this.remainingMs - Math.max(0L, System.currentTimeMillis() - this.syncAt));
         }
      }

      long startsInNow() {
         return this.startsInMs < 0L ? -1L : Math.max(0L, this.startsInMs - Math.max(0L, System.currentTimeMillis() - this.syncAt));
      }
   }
}
