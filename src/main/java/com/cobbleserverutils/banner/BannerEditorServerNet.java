package com.cobbleserverutils.banner;

import com.cobbleserverutils.ConfigFiles56;
import com.cobbleserverutils.ServerUtils;
import com.cobbleserverutils.Util;
import com.cobbleserverutils.economy.WishTypes27;
import java.io.BufferedReader;
import java.io.IOException;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.lang.reflect.Modifier;
import java.nio.charset.StandardCharsets;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.nio.file.StandardOpenOption;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Base64;
import java.util.Collection;
import java.util.Collections;
import java.util.Comparator;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Properties;
import java.util.Set;
import java.util.WeakHashMap;
import java.util.concurrent.atomic.AtomicInteger;
import com.cobbleserverutils.platform.networking.v1.PayloadTypeRegistry;
import com.cobbleserverutils.platform.networking.v1.ServerPlayNetworking;
import net.minecraft.server.level.ServerPlayer;

public final class BannerEditorServerNet {
   private static final String PREFIX = "@CBEDITOR_ACTION|";
   private static final Path CONFIG = ConfigFiles56.relocate(
      ConfigPathHooks.relocate(ConfigFiles56.relocate(Path.of("config", "cobbleserverutils-banners.properties")))
   );
   private static volatile boolean registered;
   private static final Set<Object> AUTHORIZED = Collections.newSetFromMap(new WeakHashMap<>());
   private static volatile Map<String, String> pokemonTierCache;
   private static volatile List<String> pokemonIdCache;
   private static volatile List<String> pokemonSourceCache;
   private static volatile List<String> itemIdCache;
   private static final String[] TIER_KEYS = new String[]{"common", "rare", "epic", "ultra", "legendary"};
   private static final int MAX_EDITOR_CHUNK_CHARS = 12000;
   private static final AtomicInteger EDITOR_BATCH_COUNTER = new AtomicInteger();

   private BannerEditorServerNet() {
   }

   public static void authorize(Object var0) {
      if (var0 != null) {
         synchronized (AUTHORIZED) {
            AUTHORIZED.add(var0);
         }
      }
   }

   private static boolean isAuthorized(Object var0) {
      synchronized (AUTHORIZED) {
         return AUTHORIZED.contains(var0);
      }
   }

   public static synchronized void register() {
      if (!registered) {
         try {
            PayloadTypeRegistry.playC2S().register(BannerEditorC2S.TYPE, BannerEditorC2S.CODEC);
            ServerPlayNetworking.registerGlobalReceiver(BannerEditorC2S.TYPE, (var0, var1x) -> {
               String var2 = var0.getData();
               if (var2 != null && var2.startsWith("@CBEDITOR_ACTION|")) {
                  ServerPlayer var3 = var1x.player();
                  if (var3 != null) {
                     var3.server.execute(() -> process(var3, var2.substring("@CBEDITOR_ACTION|".length())));
                  }
               }
            });
            registered = true;
            System.out.println("[CobbleGacha] Banner Editor Alpha 3.6 direct networking registered.");
         } catch (Throwable var1) {
            System.err.println("[CobbleGacha] Banner Editor networking registration failed: " + var1);
            var1.printStackTrace();
         }
      }
   }

   private static void process(Object var0, String var1) {
      try {
         if (!isAuthorized(var0) && !hasAdmin(var0)) {
            result(var0, false, "Permission denied", null);
            return;
         }

         String[] var2 = var1.split("\\|", -1);
         if (var2.length == 0) {
            return;
         }

         String var3 = var2[0].toUpperCase(Locale.ROOT);
         System.out.println("[CobbleGacha] Banner Editor action: " + var3 + (var2.length > 1 ? " " + var2[1] : ""));
         switch (var3) {
            case "CATALOG":
               sendCatalog(var0);
               break;
            case "DETAIL":
               sendDetail(var0, arg(var2, 1));
               break;
            case "SEARCH":
               sendSearch(var0, arg(var2, 1), unb64(arg(var2, 2)), unb64(arg(var2, 3)));
               break;
            case "AUTOCONFIG":
               sendAutoConfig(var0);
               break;
            case "PITYCONFIG":
               sendPityConfig(var0);
               break;
            case "DAILYCONFIG":
               sendDailyConfig(var0);
               break;
            case "DAILYSAVE":
               boolean var6 = Boolean.parseBoolean(arg(var2, 1));
               List var7 = parseDailyRewards(unb64(arg(var2, 2)));
               boolean var8 = DailyRewardSettings21.save(var6, var7);
               result(
                  var0,
                  var8,
                  var8
                     ? "Saved daily reward settings"
                     : (var6 && var7.isEmpty() ? "Add at least one daily reward before enabling" : "Could not save daily reward settings"),
                  null
               );
               sendDailyConfig(var0);
               sync(var0);
               break;
            case "AUTOSAVE":
               int var9 = (int)parseLong(arg(var2, 1), 3L);
               int var10 = (int)parseLong(arg(var2, 2), 9L);
               long var11 = parseLong(arg(var2, 3), 86400000L);
               boolean var13 = AutoSchedulerSettings.apply(var9, var10, var11);
               AutoSchedulerRefreshHooks.realign();
               result(var0, var13, var13 ? "Saved + realigned auto scheduler" : "Could not save auto scheduler settings", null);
               sendAutoConfig(var0);
               syncAndCatalog(var0);
               break;
            case "PITYSAVE":
               int var14 = (int)parseLong(arg(var2, 1), 10L);
               int var15 = (int)parseLong(arg(var2, 2), 30L);
               int var16 = (int)parseLong(arg(var2, 3), 90L);
               boolean var17 = savePitySettings(var14, var15, var16);
               result(var0, var17, var17 ? "Saved pity counters" : "Could not save pity settings", null);
               sendPityConfig(var0);
               sync(var0);
               break;
            case "START":
               String var18 = arg(var2, 1);
               boolean var19 = BannerTestRuntime.startBannerDefault(var18);
               result(var0, var19, var19 ? "Started " + var18 : "Could not start banner", var18);
               syncAndCatalog(var0);
               break;
            case "STOP":
               String var20 = arg(var2, 1);
               BannerEditorAutoCompat.beforeStop(var20);
               boolean var21 = BannerAdminMutationHooks.stop(var20);
               result(var0, var21, var21 ? "Stopped " + var20 : "Banner is not active or cannot be stopped", var20);
               syncAndCatalog(var0);
               break;
            case "SCHEDULE":
               String var22 = arg(var2, 1);
               long var23 = parseLong(arg(var2, 2), 3600000L);
               long var25 = parseLong(arg(var2, 3), 86400000L);
               boolean var27 = BannerTestRuntime.scheduleBanner(var22, var23, var25);
               result(var0, var27, var27 ? "Scheduled " + var22 : "Could not schedule banner", var22);
               syncAndCatalog(var0);
               break;
            case "SAVE":
               String var28 = arg(var2, 1);
               LinkedHashMap var29 = new LinkedHashMap();

               for (int var30 = 2; var30 < var2.length; var30++) {
                  int var45 = var2[var30].indexOf(61);
                  if (var45 > 0) {
                     var29.put(var2[var30].substring(0, var45), var2[var30].substring(var45 + 1));
                  }
               }

               boolean var44 = saveBannerSettings(var28, var29);
               result(var0, var44, var44 ? "Saved and verified " + var28 : "Save verification failed", var28);
               syncAndCatalog(var0);
               break;
            case "SAVEFULL":
               String var31 = arg(var2, 1);
               String var32 = saveFull(var31, false, var2);
               boolean var33 = var32 != null;
               result(var0, var33, var33 ? "Saved banner " + var32 : "Could not save banner", var32);
               syncAndCatalog(var0);
               break;
            case "CREATEFULL":
               String var34 = saveFull("", true, var2);
               boolean var35 = var34 != null;
               result(var0, var35, var35 ? "Created banner " + var34 : "Could not create banner", var34);
               syncAndCatalog(var0);
               break;
            case "DUPLICATE":
               String var36 = arg(var2, 1);
               String var37 = duplicateBanner(var36);
               boolean var38 = var37 != null;
               result(var0, var38, var38 ? "Created copy " + var37 : "Could not duplicate banner", var37);
               syncAndCatalog(var0);
               break;
            case "CREATE":
               String var39 = createBlankBanner();
               boolean var40 = var39 != null;
               result(var0, var40, var40 ? "Created " + var39 : "Could not create banner", var39);
               syncAndCatalog(var0);
               break;
            case "DELETE":
               String var41 = arg(var2, 1);
               boolean var42 = BannerAdminMutationHooks.delete(var41);
               result(var0, var42, var42 ? "Deleted " + var41 : "Could not delete banner", null);
               syncAndCatalog(var0);
               break;
            default:
               result(var0, false, "Unknown editor action", null);
         }
      } catch (Throwable var43) {
         System.err.println("[CobbleGacha] Banner Editor action failed: " + var43);
         var43.printStackTrace();
         result(var0, false, "Editor action failed", null);
      }
   }

   private static boolean hasAdmin(Object var0) {
      if (var0 == null) {
         return false;
      } else {
         try {
            Object var1 = null;

            for (Method var5 : var0.getClass().getMethods()) {
               if (var5.getParameterCount() == 0 && var5.getReturnType().getName().equals("net.minecraft.commands.CommandSourceStack")) {
                  try {
                     var1 = var5.invoke(var0);
                     if (var1 != null) {
                        break;
                     }
                  } catch (Throwable var9) {
                  }
               }
            }

            if (var1 != null) {
               for (Method var17 : BannerAdminCommands.class.getDeclaredMethods()) {
                  if (var17.getName().equals("hasAdmin") && var17.getParameterCount() == 1) {
                     var17.setAccessible(true);
                     return Boolean.TRUE.equals(var17.invoke(null, var1));
                  }
               }
            }

            for (Method var18 : var0.getClass().getMethods()) {
               if (var18.getReturnType() == boolean.class && var18.getParameterCount() == 1 && var18.getParameterTypes()[0] == int.class) {
                  String var6 = var18.getName().toLowerCase(Locale.ROOT);
                  if (var6.contains("permission") || var6.equals("hasPermissions") || var6.equals("hasPermission")) {
                     try {
                        if (Boolean.TRUE.equals(var18.invoke(var0, 2))) {
                           return true;
                        }
                     } catch (Throwable var8) {
                     }
                  }
               }
            }
         } catch (Throwable var10) {
         }

         return false;
      }
   }

   private static synchronized boolean saveBannerSettings(String var0, Map<String, String> var1) throws IOException {
      if (var0 != null && !var0.isBlank() && Files.exists(CONFIG)) {
         BannerTestRuntime.BannerDef var2 = BannerTestRuntime.byId(var0);
         boolean var3 = var2 != null && !var2.permanent && BannerTestRuntime.isActive(var2);
         ArrayList var4 = new ArrayList<>(Files.readAllLines(CONFIG, StandardCharsets.UTF_8));
         String var5 = "banner." + var0 + ".";
         if (var4.stream().noneMatch(var1x -> ((String)var1x).startsWith(var5))) {
            return false;
         } else {
            Double var6 = null;
            Boolean var7 = null;
            Long var8 = null;
            if (var1.containsKey("rate")) {
               String var9 = cleanDouble((String)var1.get("rate"), 1.5);
               var6 = Double.parseDouble(var9);
               setLine(var4, var5 + "rateUpMultiplier", var9);
            }

            if (var1.containsKey("fifty")) {
               var7 = Boolean.parseBoolean((String)var1.get("fifty"));
               setLine(var4, var5 + "fiftyFifty", String.valueOf(var7));
            }

            if (var1.containsKey("duration")) {
               var8 = Math.max(60000L, parseLong((String)var1.get("duration"), 86400000L));
               setLine(var4, var5 + "defaultDuration", durationToken(var8));
            }

            writeAtomic(var4);
            BannerTestRuntime.reload();
            BannerTestRuntime.BannerDef var13 = BannerTestRuntime.byId(var0);
            if (var13 == null) {
               return false;
            } else if (var6 != null && Math.abs(var13.rateUpMultiplier - var6) > 1.0E-4) {
               return false;
            } else if (var7 != null && var13.fiftyFifty != var7) {
               return false;
            } else if (var8 != null && var13.defaultDurationMs != var8) {
               return false;
            } else {
               if (var8 != null && var3) {
                  if (!BannerTestRuntime.startBanner(var0, var8)) {
                     return false;
                  }

                  BannerTestRuntime.BannerDef var10 = BannerTestRuntime.byId(var0);
                  long var11 = var10 == null ? 0L : BannerTestRuntime.remainingMs(var10);
                  if (Math.abs(var11 - var8) > 10000L) {
                     return false;
                  }
               }

               return true;
            }
         }
      } else {
         return false;
      }
   }

   private static synchronized String saveFull$base(String var0, boolean var1, String[] var2) throws IOException {
      if (!Files.exists(CONFIG)) {
         return null;
      } else {
         String var3 = unb64(arg(var2, 2)).trim();
         String var4 = unb64(arg(var2, 3)).trim();
         double var5 = parseDouble(arg(var2, 4), 1.5);
         boolean var7 = Boolean.parseBoolean(arg(var2, 5));
         long var8 = Math.max(60000L, parseLong(arg(var2, 6), 86400000L));
         String var10 = unb64(arg(var2, 7));
         String var11 = unb64(arg(var2, 8));
         String var12 = unb64(arg(var2, 9));
         if (var3.isBlank()) {
            var3 = "NEW BANNER";
         }

         if (var4.isBlank()) {
            var4 = "cobbleserverutils:textures/gui/banner_standard.png";
         }

         ArrayList var13 = new ArrayList<>(Files.readAllLines(CONFIG, StandardCharsets.UTF_8));
         String var14 = var0;
         boolean var15 = false;
         if (var1) {
            var14 = uniqueId(var13, slug(var3));
            var13.add("");
            var13.add("# Created by CobbleGacha Banner Editor");
            var13.add("banner." + var14 + ".name=" + var3);
            var13.add("banner." + var14 + ".permanent=false");
            var13.add("banner." + var14 + ".accent=#D28BFF");
            var13.add("banner." + var14 + ".fiftyFiftyTier=legendary");
            var13.add("banner." + var14 + ".guaranteeGroup=limited");
            appendToOrder(var13, var14);
         } else {
            BannerTestRuntime.BannerDef var16 = BannerTestRuntime.byId(var0);
            if (var16 == null) {
               return null;
            }

            var15 = !var16.permanent && BannerTestRuntime.isActive(var16);
         }

         String var30 = "banner." + var14 + ".";
         setLine(var13, var30 + "name", sanitizeProperty(var3));
         setLine(var13, var30 + "texture", sanitizeProperty(var4));
         setLine(var13, var30 + "defaultDuration", durationToken(var8));
         setLine(var13, var30 + "rateUpMultiplier", String.format(Locale.ROOT, "%.2f", Math.max(0.1, Math.min(10.0, var5))));
         setLine(var13, var30 + "fiftyFifty", String.valueOf(var7));
         setLine(var13, var30 + "customPools", "true");
         LinkedHashMap var17 = tierMap();
         LinkedHashMap var18 = tierMap();
         LinkedHashSet var19 = new LinkedHashSet();
         LinkedHashSet var20 = new LinkedHashSet();

         for (String var22 : splitSpec(var10)) {
            String[] var23 = var22.split("~", 3);
            if (var23.length >= 2) {
               String var24 = canonicalPokemonId(var23[0]);
               String var25 = cleanTier(var23[1]);
               if (!var24.isBlank() && var25 != null) {
                  ((List)var17.get(var25)).add(var24);
                  var19.add(var24);
                  if (var23.length > 2 && var23[2].equals("1")) {
                     var20.add(var24);
                  }
               }
            }
         }

         LinkedHashMap var31 = tierMap();

         for (String var35 : splitSpec(var11)) {
            String[] var40 = var35.split("~", 4);
            if (var40.length >= 2) {
               String var43 = cleanResourceId(var40[0]);
               String var26 = cleanTier(var40[1]);
               if (!var43.isBlank() && var26 != null) {
                  int var27 = var40.length > 2 ? Math.max(1, (int)parseLong(var40[2], 1L)) : 1;
                  int var28 = var40.length > 3 ? Math.max(var27, (int)parseLong(var40[3], var27)) : var27;
                  ((List)var18.get(var26)).add(var43);
                  ((List)var31.get(var26)).add(var43 + "~" + var27 + "~" + var28);
               }
            }
         }

         setLine(var13, var30 + "pokemon", String.join(",", var19));
         setLine(var13, var30 + "rateUpPokemon", String.join(",", var20));

         for (String var44 : TIER_KEYS) {
            setLine(var13, var30 + "pokemon." + var44, String.join(",", (Iterable<? extends CharSequence>)var17.get(var44)));
            setLine(var13, var30 + "items." + var44, String.join(",", (Iterable<? extends CharSequence>)var18.get(var44)));
            setLine(var13, var30 + "itemAmounts." + var44, String.join(";", (Iterable<? extends CharSequence>)var31.get(var44)));
         }

         int[][] var34 = defaultIvRanges();

         for (String var42 : splitSpec(var12)) {
            String[] var45 = var42.split("~", 3);
            if (var45.length >= 3) {
               String var46 = cleanTier(var45[0]);
               if (var46 != null) {
                  int var47 = tierIndex(var46);
                  int var48 = Math.max(0, Math.min(6, (int)parseLong(var45[1], var34[var47][0])));
                  int var29 = Math.max(0, Math.min(6, (int)parseLong(var45[2], var34[var47][1])));
                  if (var29 < var48) {
                     var29 = var48;
                  }

                  var34[var47][0] = var48;
                  var34[var47][1] = var29;
               }
            }
         }

         for (int var38 = 0; var38 < TIER_KEYS.length; var38++) {
            setLine(var13, var30 + "iv." + TIER_KEYS[var38] + ".min", String.valueOf(var34[var38][0]));
            setLine(var13, var30 + "iv." + TIER_KEYS[var38] + ".max", String.valueOf(var34[var38][1]));
         }

         WishTypes27.saveLines(var13, var2);
         writeAtomic(var13);
         BannerTestRuntime.reload();
         BannerTestRuntime.BannerDef var39 = BannerTestRuntime.byId(var14);
         if (var39 == null) {
            return null;
         } else {
            return var15 && !BannerTestRuntime.startBanner(var14, var8) ? null : var14;
         }
      }
   }

   private static synchronized String duplicateBanner(String var0) throws IOException {
      if (var0 != null && !var0.isBlank() && Files.exists(CONFIG)) {
         ArrayList var1 = new ArrayList<>(Files.readAllLines(CONFIG, StandardCharsets.UTF_8));
         String var2 = "banner." + var0 + ".";
         ArrayList var3 = new ArrayList();

         for (String var5 : (Iterable<String>)(Iterable<?>)(Iterable<String>)(Iterable<?>)var1) {
            if (var5.startsWith(var2)) {
               var3.add(var5);
            }
         }

         if (var3.isEmpty()) {
            return null;
         } else {
            String var11 = uniqueId(var1, var0 + "_copy");
            ArrayList var12 = new ArrayList();
            var12.add("");
            var12.add("# Created by CobbleGacha Banner Editor");

            for (String var7 : (Iterable<String>)(Iterable<?>)(Iterable<String>)(Iterable<?>)var3) {
               int var8 = var7.indexOf(61);
               if (var8 >= 0) {
                  String var9 = var7.substring(var2.length(), var8);
                  String var10 = var7.substring(var8 + 1);
                  if (!var9.equals("startAt") && !var9.equals("scheduledDuration")) {
                     if (var9.equals("name")) {
                        var10 = var10 + " COPY";
                     }

                     if (var9.equals("permanent")) {
                        var10 = "false";
                     }

                     var12.add("banner." + var11 + "." + var9 + "=" + var10);
                  }
               }
            }

            if (var12.stream().noneMatch(var1x -> ((String)var1x).startsWith("banner." + var11 + ".permanent="))) {
               var12.add("banner." + var11 + ".permanent=false");
            }

            var1.addAll(var12);
            appendToOrder(var1, var11);
            writeAtomic(var1);
            BannerTestRuntime.reload();
            return BannerTestRuntime.byId(var11) != null ? var11 : null;
         }
      } else {
         return null;
      }
   }

   private static synchronized String createBlankBanner() throws IOException {
      if (!Files.exists(CONFIG)) {
         return null;
      } else {
         ArrayList var0 = new ArrayList<>(Files.readAllLines(CONFIG, StandardCharsets.UTF_8));
         String var1 = uniqueId(var0, "new_banner");
         var0.add("");
         var0.add("# Created by CobbleGacha Banner Editor");
         var0.add("banner." + var1 + ".name=NEW BANNER");
         var0.add("banner." + var1 + ".permanent=false");
         var0.add("banner." + var1 + ".defaultDuration=1d");
         var0.add("banner." + var1 + ".texture=cobbleserverutils:textures/gui/banner_standard.png");
         var0.add("banner." + var1 + ".accent=#D28BFF");
         var0.add("banner." + var1 + ".pokemon=");
         var0.add("banner." + var1 + ".rateUpPokemon=");
         var0.add("banner." + var1 + ".rateUpMultiplier=1.5");
         var0.add("banner." + var1 + ".fiftyFifty=false");
         var0.add("banner." + var1 + ".fiftyFiftyTier=legendary");
         var0.add("banner." + var1 + ".guaranteeGroup=limited");
         appendToOrder(var0, var1);
         writeAtomic(var0);
         BannerTestRuntime.reload();
         return BannerTestRuntime.byId(var1) != null ? var1 : null;
      }
   }

   private static synchronized boolean deleteBanner(String var0) throws IOException {
      if (var0 != null && !var0.isBlank() && Files.exists(CONFIG)) {
         BannerTestRuntime.BannerDef var1 = BannerTestRuntime.byId(var0);
         if (var1 != null) {
            BannerEditorAutoCompat.beforeStop(var0);
            BannerTestRuntime.unscheduleBanner(var0);
            BannerTestRuntime.stopBanner(var0);
            ArrayList var2 = new ArrayList<>(Files.readAllLines(CONFIG, StandardCharsets.UTF_8));
            String var3 = "banner." + var0 + ".";
            boolean var4 = var2.removeIf(var1x -> ((String)var1x).startsWith(var3));
            if (!var4) {
               return false;
            } else {
               removeFromOrder(var2, var0);
               writeAtomic(var2);
               BannerTestRuntime.reload();
               return BannerTestRuntime.byId(var0) == null;
            }
         } else {
            return false;
         }
      } else {
         return false;
      }
   }

   public static void sendCatalog(Object var0) {
      try {
         BannerTestRuntime.reload();
         Map var1 = upcomingStarts();
         StringBuilder var2 = new StringBuilder("@CBEDITOR|CATALOG|");
         boolean var3 = true;
         List var4 = BannerTestRuntime.allBanners();
         System.out.println("[CobbleGacha] Banner Editor catalog contains " + var4.size() + " banners; upcoming=" + var1.size() + ".");

         for (BannerTestRuntime.BannerDef var6 : (Iterable<BannerTestRuntime.BannerDef>)(Iterable<?>)(Iterable<BannerTestRuntime.BannerDef>)(Iterable<?>)var4) {
            if (!var3) {
               var2.append(';');
            }

            var3 = false;
            Long var7 = (Long)var1.get(var6.id.toLowerCase(Locale.ROOT));
            boolean var8 = !BannerTestRuntime.isActive(var6) && var7 != null;
            String var9 = String.join(",", canonicalRateUps(var6.rateUpIds));
            var2.append(var6.index)
               .append(',')
               .append((char)(var6.permanent ? '1' : '0'))
               .append(',')
               .append(BannerTestRuntime.remainingMs(var6))
               .append(',')
               .append(var6.accent)
               .append(',')
               .append((char)(var6.fiftyFifty ? '1' : '0'))
               .append(',')
               .append(var6.rateUpMultiplier)
               .append(',')
               .append(var6.defaultDurationMs)
               .append(',')
               .append((char)(var8 ? '1' : '0'))
               .append(',')
               .append(var7 == null ? -1L : Math.max(0L, var7))
               .append(',')
               .append(b64(var6.id))
               .append(',')
               .append(b64(var6.name))
               .append(',')
               .append(b64(var6.texture))
               .append(',')
               .append(b64(var9));
         }

         sendRaw(var0, var2.toString());
      } catch (Throwable var10) {
         System.err.println("[CobbleGacha] Editor catalog send failed: " + var10);
         var10.printStackTrace();
      }
   }

   private static void sendDetail$base(Object var0, String var1) {
      try {
         BannerTestRuntime.reload();
         BannerTestRuntime.BannerDef var2 = BannerTestRuntime.byId(var1);
         if (var2 == null) {
            result(var0, false, "Banner not found", null);
            return;
         }

         Properties var3 = BannerHighTiers52.editor(loadProps(), var1);
         String var4 = "banner." + var2.id + ".";
         Set var5 = canonicalSpeciesKeys(csv(var3.getProperty(var4 + "rateUpPokemon", "")));
         LinkedHashMap var6 = tierMap();
         boolean var7 = false;

         for (String var11 : TIER_KEYS) {
            String var12 = var3.getProperty(var4 + "pokemon." + var11);
            if (var12 != null) {
               var7 = true;
               ((List)var6.get(var11)).addAll(canonicalPokemonIds(csv(var12)));
            }
         }

         if (!var7) {
            for (String var23 : canonicalPokemonIds(csv(var3.getProperty(var4 + "pokemon", "")))) {
               ((List)var6.get(inferPokemonTier(var23))).add(var23);
            }
         }

         ArrayList var22 = new ArrayList();

         for (String var32 : TIER_KEYS) {
            for (String var14 : (Iterable<String>)(Iterable<?>)(Iterable<String>)(Iterable<?>)(List)var6.get(var32)) {
               var22.add(var14 + "~" + var32 + "~" + (var5.contains(canonicalPokemonId(var14)) ? "1" : "0"));
            }
         }

         ArrayList var25 = new ArrayList();
         boolean var27 = false;

         for (String var42 : TIER_KEYS) {
            if (var3.getProperty(var4 + "items." + var42) != null) {
               var27 = true;
               break;
            }
         }

         if (!var27) {
            var25.addAll(legacyItemSpec());
         } else {
            for (String var43 : TIER_KEYS) {
               Map var15 = parseAmountMap(var3.getProperty(var4 + "itemAmounts." + var43, ""));

               for (String var17 : csv(var3.getProperty(var4 + "items." + var43, ""))) {
                  String var18 = cleanResourceId(var17);
                  int[] var19 = (int[])var15.getOrDefault(var18, new int[]{1, 1});
                  var25.add(var18 + "~" + var43 + "~" + var19[0] + "~" + var19[1]);
               }
            }
         }

         int[][] var31 = defaultIvRanges();

         for (int var35 = 0; var35 < TIER_KEYS.length; var35++) {
            String var39 = TIER_KEYS[var35];
            var31[var35][0] = clampIv((int)parseLong(var3.getProperty(var4 + "iv." + var39 + ".min"), var31[var35][0]));
            var31[var35][1] = clampIv((int)parseLong(var3.getProperty(var4 + "iv." + var39 + ".max"), var31[var35][1]));
            if (var31[var35][1] < var31[var35][0]) {
               var31[var35][1] = var31[var35][0];
            }
         }

         StringBuilder var36 = new StringBuilder();

         for (int var40 = 0; var40 < TIER_KEYS.length; var40++) {
            if (var36.length() > 0) {
               var36.append(';');
            }

            var36.append(TIER_KEYS[var40]).append('~').append(var31[var40][0]).append('~').append(var31[var40][1]);
         }

         String var41 = "@CBEDITOR|DETAIL|"
            + b64(var2.id)
            + "|"
            + b64(var2.name)
            + "|"
            + b64(var2.texture)
            + "|"
            + var2.rateUpMultiplier
            + "|"
            + var2.fiftyFifty
            + "|"
            + var2.defaultDurationMs
            + "|"
            + b64(String.join(";", var22))
            + "|"
            + b64(String.join(";", var25))
            + "|"
            + b64(var36.toString());
         sendRaw(var0, var41);
      } catch (Throwable var20) {
         System.err.println("[CobbleGacha] Editor detail failed: " + var20);
         result(var0, false, "Could not load banner details", var1);
      }
   }

   private static Object liveConfig() throws Exception {
      Class var0 = Class.forName("com.cobbleserverutils.ServerUtils");
      Object var1 = var0.getField("INSTANCE").get(null);
      return var0.getMethod("getConfig").invoke(var1);
   }

   private static int cfgInt(Object var0, String var1, int var2) {
      try {
         return ((Number)var0.getClass().getMethod(var1).invoke(var0)).intValue();
      } catch (Throwable var4) {
         return var2;
      }
   }

   private static boolean savePitySettings(int var0, int var1, int var2) {
      try {
         Object var3 = liveConfig();
         var0 = Math.max(1, Math.min(999, var0));
         var1 = Math.max(1, Math.min(999, var1));
         var2 = Math.max(1, Math.min(999, var2));
         var3.getClass().getMethod("setPityEpicPulls", int.class).invoke(var3, var0);
         var3.getClass().getMethod("setPityUltraPulls", int.class).invoke(var3, var1);
         var3.getClass().getMethod("setPityLegendaryPulls", int.class).invoke(var3, var2);
         var3.getClass().getMethod("save").invoke(var3);
         return cfgInt(var3, "getPityEpicPulls", -1) == var0
            && cfgInt(var3, "getPityUltraPulls", -1) == var1
            && cfgInt(var3, "getPityLegendaryPulls", -1) == var2;
      } catch (Throwable var4) {
         System.err.println("[CobbleGacha] Pity settings save failed: " + var4);
         return false;
      }
   }

   private static void sendPityConfig(Object var0) {
      try {
         Object var1 = liveConfig();
         sendRaw(
            var0,
            "@CBEDITOR|PITYCONFIG|"
               + cfgInt(var1, "getPityEpicPulls", 10)
               + "|"
               + cfgInt(var1, "getPityUltraPulls", 30)
               + "|"
               + cfgInt(var1, "getPityLegendaryPulls", 90)
         );
      } catch (Throwable var2) {
         System.err.println("[CobbleGacha] Pity settings send failed: " + var2);
         result(var0, false, "Could not load pity settings", null);
      }
   }

   private static void sendDailyConfig(Object var0) {
      try {
         List var1 = DailyRewardSettings21.getRewards(ServerUtils.INSTANCE.getConfig().getDailyRewards());
         StringBuilder var2 = new StringBuilder();

         for (DailyRewardSettings21.Reward var4 : (Iterable<DailyRewardSettings21.Reward>)(Iterable<?>)(Iterable<DailyRewardSettings21.Reward>)(Iterable<?>)var1) {
            if (var2.length() > 0) {
               var2.append(';');
            }

            var2.append(var4.item).append('~').append(var4.min).append('~').append(var4.max).append('~').append(var4.weight);
         }

         sendRaw(var0, "@CBEDITOR|DAILYCONFIG|" + DailyRewardSettings21.isEnabled() + "|" + b64(var2.toString()));
      } catch (Throwable var5) {
         System.err.println("[CobbleGacha] Daily reward setting send failed: " + var5);
         result(var0, false, "Could not load daily reward setting", null);
      }
   }

   private static List<DailyRewardSettings21.Reward> parseDailyRewards(String var0) {
      ArrayList var1 = new ArrayList();
      if (var0 != null && !var0.isBlank()) {
         for (String var5 : var0.split(";")) {
            if (var5 != null && !var5.isBlank()) {
               String[] var6 = var5.split("~", -1);
               if (var6.length >= 4) {
                  String var7 = var6[0].trim();
                  int var8 = (int)Math.max(1L, Math.min(64L, parseLong(var6[1], 1L)));
                  int var9 = (int)Math.max((long)var8, Math.min(64L, parseLong(var6[2], var8)));
                  int var10 = (int)Math.max(1L, Math.min(1000L, parseLong(var6[3], 100L)));
                  if (var7.isBlank() || Util.INSTANCE.resolveItem(var7) == null) {
                     throw new IllegalArgumentException("Unknown daily reward item: " + var7);
                  }

                  var1.add(new DailyRewardSettings21.Reward(var7, var8, var9, var10));
               }
            }
         }

         return var1;
      } else {
         return var1;
      }
   }

   private static void sendAutoConfig(Object var0) {
      try {
         sendRaw(
            var0,
            "@CBEDITOR|AUTOCONFIG|"
               + AutoSchedulerSettings.getActiveSlots()
               + "|"
               + AutoSchedulerSettings.getUpcomingCount()
               + "|"
               + AutoSchedulerSettings.getDurationMs()
         );
      } catch (Throwable var2) {
         System.err.println("[CobbleGacha] Auto scheduler settings send failed: " + var2);
         result(var0, false, "Could not load auto scheduler settings", null);
      }
   }

   private static void sendSearch(Object var0, String var1, String var2, String var3) {
      try {
         String var4 = var2 == null ? "" : var2.trim().toLowerCase(Locale.ROOT);
         String var5 = var3 != null && !var3.isBlank() ? var3.trim().toLowerCase(Locale.ROOT) : "all";
         ArrayList var6 = new ArrayList();
         if (var1.equalsIgnoreCase("POKEMON")) {
            List var11 = pokemonSources();
            sendRaw(var0, "@CBEDITOR|SEARCHSOURCES|" + String.join(",", var11));

            for (String var13 : allPokemonIds()) {
               if ((var5.equals("all") || PokemonVariantCatalog24.source(var13).equals(var5))
                  && (var4.isEmpty() || var13.contains(var4) || pretty(var13).toLowerCase(Locale.ROOT).contains(var4))) {
                  var6.add(b64(var13) + "," + inferPokemonTier(var13));
               }
            }
         } else {
            int var7 = var4.isEmpty() ? 80 : 200;

            for (String var9 : allItemIds()) {
               if (var4.isEmpty() || var9.contains(var4) || pretty(var9).toLowerCase(Locale.ROOT).contains(var4)) {
                  var6.add(b64(var9) + ",common");
                  if (var6.size() >= var7) {
                     break;
                  }
               }
            }
         }

         sendRaw(var0, "@CBEDITOR|SEARCH|" + (var1.equalsIgnoreCase("POKEMON") ? "POKEMON" : "ITEM") + "|" + String.join(";", var6));
      } catch (Throwable var10) {
         System.err.println("[CobbleGacha] Editor search failed: " + var10);
         result(var0, false, "Search failed", null);
      }
   }

   private static Map<String, Long> upcomingStarts() {
      LinkedHashMap<String,Long> var0 = new LinkedHashMap<>();

      try {
         ArrayList var1 = new ArrayList<>(BannerTestRuntime.upcomingBanners());
         List var8 = AutoRotationHooks.mergeUpcoming(var1);
         if (var8 != null) {
            for (Object var4 : var8) {
               if (var4 instanceof BannerTestRuntime.UpcomingDef var5 && var5.banner != null && var5.banner.id != null) {
                  var0.merge(var5.banner.id.toLowerCase(Locale.ROOT), Math.max(0L, var5.startsInMs), (var0x, var1x) -> Math.min(var0x, var1x));
               }
            }
         }
      } catch (Throwable var7) {
         try {
            for (BannerTestRuntime.UpcomingDef var3 : BannerTestRuntime.upcomingBanners()) {
               if (var3.banner != null && var3.banner.id != null) {
                  var0.put(var3.banner.id.toLowerCase(Locale.ROOT), Math.max(0L, var3.startsInMs));
               }
            }
         } catch (Throwable var6) {
         }

         System.err.println("[CobbleGacha] Banner Editor upcoming scan failed: " + var7);
      }

      return var0;
   }

   private static List<String> allPokemonIds() {
      List var0 = pokemonIdCache;
      if (var0 != null && !var0.isEmpty()) {
         return var0;
      } else {
         ArrayList var1 = new ArrayList();

         for (PokemonVariantCatalog24.Entry var3 : PokemonVariantCatalog24.entries()) {
            var1.add(var3.id());
         }

         if (var1.isEmpty()) {
            var1.addAll(pokemonTiers().keySet());
         }

         var1.sort(Comparator.comparing(PokemonVariantCatalog24::source).thenComparing(PokemonVariantCatalog24::display));
         pokemonIdCache = var1;
         pokemonSourceCache = null;
         LinkedHashMap<String,Integer> var5 = new LinkedHashMap<>();

         for (String var4 : (Iterable<String>)(Iterable<?>)(Iterable<String>)(Iterable<?>)var1) {
            var5.merge(PokemonVariantCatalog24.source(var4), 1, Integer::sum);
         }

         System.out
            .println(
               "[CobbleGacha] Banner Editor Pokemon search index contains " + var1.size() + " species/forms across " + var5.size() + " source(s): " + var5
            );
         return var1;
      }
   }

   private static List<String> pokemonSources() {
      List var0 = pokemonSourceCache;
      if (var0 != null && !var0.isEmpty()) {
         return var0;
      } else {
         LinkedHashSet var1 = new LinkedHashSet();
         var1.add("ALL");

         for (String var3 : allPokemonIds()) {
            var1.add(PokemonVariantCatalog24.source(var3));
         }

         ArrayList var4 = new ArrayList(var1);
         var4.remove("ALL");
         var4.sort(String.CASE_INSENSITIVE_ORDER);
         ArrayList var5 = new ArrayList();
         var5.add("ALL");
         var5.addAll(var4);
         pokemonSourceCache = var5;
         return var5;
      }
   }

   private static String pokemonNamespace(String var0) {
      return PokemonVariantCatalog24.source(var0);
   }

   private static Map<String, String> pokemonTiers() {
      Map var0 = pokemonTierCache;
      if (var0 != null && !var0.isEmpty()) {
         return var0;
      } else {
         LinkedHashMap var1 = new LinkedHashMap();

         try {
            Class var2 = Class.forName("com.cobbleserverutils.GachaPools");
            Object var3 = var2.getField("INSTANCE").get(null);

            for (String[] var7 : new String[][]{{"getRare", "rare"}, {"getEpic", "epic"}, {"getUltra", "ultra"}, {"getLegendary", "legendary"}}) {
               Object var8 = var2.getMethod(var7[0]).invoke(var3);
               if (var8 instanceof Iterable) {
                  for (Object var10 : (Iterable)var8) {
                     String var11 = canonicalPokemonId(BannerTestRuntime.fullSpeciesId(var10));
                     if (!var11.isBlank()) {
                        var1.putIfAbsent(var11, var7[1]);
                     }
                  }
               }
            }
         } catch (Throwable var13) {
            System.err.println("[CobbleGacha] Pokemon search index build failed: " + var13);
         }

         if (var1.isEmpty()) {
            try {
               Class var14 = Class.forName("com.cobbleserverutils.GachaPools");
               Object var15 = var14.getField("INSTANCE").get(null);
               var14.getMethod("rebuild").invoke(var15);

               for (String[] var19 : new String[][]{{"getRare", "rare"}, {"getEpic", "epic"}, {"getUltra", "ultra"}, {"getLegendary", "legendary"}}) {
                  Object var20 = var14.getMethod(var19[0]).invoke(var15);
                  if (var20 instanceof Iterable) {
                     for (Object var22 : (Iterable)var20) {
                        String var23 = canonicalPokemonId(BannerTestRuntime.fullSpeciesId(var22));
                        if (!var23.isBlank()) {
                           var1.putIfAbsent(var23, var19[1]);
                        }
                     }
                  }
               }
            } catch (Throwable var12) {
            }
         }

         pokemonTierCache = var1;
         return var1;
      }
   }

   private static String inferPokemonTier(String var0) {
      String var1 = pokemonTiers().get(canonicalPokemonId(PokemonVariantCatalog24.baseId(var0)));
      return var1 == null ? "rare" : var1;
   }

   private static List<String> allItemIds() {
      List var0 = itemIdCache;
      if (var0 != null && !var0.isEmpty()) {
         return var0;
      } else {
         ArrayList var1 = new ArrayList();

         try {
            Class var2 = Class.forName("net.minecraft.core.registries.BuiltInRegistries");
            Class var3 = Class.forName("net.minecraft.world.item.Item");
            Class var4 = Class.forName("net.minecraft.resources.ResourceLocation");
            Object var5 = null;

            try {
               Field var6 = var2.getField("ITEM");
               var6.setAccessible(true);
               var5 = var6.get(null);
            } catch (Throwable var12) {
            }

            if (var5 != null) {
               collectRegistryIds(var5, var3, var4, var1);
            }

            if (var1.isEmpty()) {
               for (Field var9 : var2.getDeclaredFields()) {
                  if (Modifier.isStatic(var9.getModifiers())) {
                     try {
                        var9.setAccessible(true);
                        Object var10 = var9.get(null);
                        ArrayList var11 = new ArrayList();
                        collectRegistryIds(var10, var3, var4, var11);
                        if (!var11.isEmpty()) {
                           var1.addAll(var11);
                           break;
                        }
                     } catch (Throwable var13) {
                     }
                  }
               }
            }
         } catch (Throwable var14) {
            System.err.println("[CobbleGacha] Item search index build failed: " + var14);
         }

         LinkedHashSet var16 = new LinkedHashSet(var1);
         var1 = new ArrayList(var16);
         var1.sort((var0x, var1x) -> ((String)var0x).compareTo((String)var1x));
         itemIdCache = var1;
         System.out.println("[CobbleGacha] Banner Editor item search index contains " + var1.size() + " registered items.");
         return var1;
      }
   }

   private static void collectRegistryIds(Object var0, Class<?> var1, Class<?> var2, List<String> var3) throws Exception {
      if (var0 != null && var0 instanceof Iterable var4) {
         Iterator var5 = var4.iterator();
         if (var5.hasNext()) {
            Object var6 = var5.next();
            if (var6 != null && var1.isInstance(var6)) {
               Method var7 = null;

               for (Method var11 : var0.getClass().getMethods()) {
                  if (var11.getParameterCount() == 1 && var2.isAssignableFrom(var11.getReturnType())) {
                     Class var12 = var11.getParameterTypes()[0];
                     if (var12 == Object.class || var12.isAssignableFrom(var1) || var12.isInstance(var6)) {
                        var7 = var11;
                        break;
                     }
                  }
               }

               if (var7 != null) {
                  var7.setAccessible(true);
                  String var13 = String.valueOf(var7.invoke(var0, var6));
                  if (var13 != null && !var13.isBlank()) {
                     var3.add(var13);
                  }

                  while (var5.hasNext()) {
                     Object var14 = var5.next();
                     if (var14 != null && var1.isInstance(var14)) {
                        String var15 = String.valueOf(var7.invoke(var0, var14));
                        if (var15 != null && !var15.isBlank()) {
                           var3.add(var15);
                        }
                     }
                  }
               }
            }
         }
      }
   }

   private static List<String> legacyItemSpec() {
      LinkedHashMap<String,String> var0 = new LinkedHashMap<>();

      try {
         Object var1 = serverConfig();
         addItemRewards(var0, "common", invokeList(var1, "getCommonRewards"));
         addStringItems(var0, "rare", invokeList(var1, "getRareBattleItems"));
         addItemRewards(var0, "rare", invokeList(var1, "getRareMaterials"));
         addItemRewards(var0, "epic", invokeList(var1, "getEpicMaterials"));
         addStringItems(var0, "epic", invokeList(var1, "getMegaStoneExtraItemIds"));
         addDetectedMegaStones(var0);
      } catch (Throwable var2) {
         System.err.println("[CobbleGacha] Could not read inherited legacy item rewards: " + var2);
      }

      return new ArrayList<>(var0.values());
   }

   private static Object serverConfig() throws Exception {
      Class var0 = Class.forName("com.cobbleserverutils.ServerUtils");
      Object var1 = var0.getField("INSTANCE").get(null);
      return var0.getMethod("getConfig").invoke(var1);
   }

   private static List<?> invokeList(Object var0, String var1) {
      try {
         return var0.getClass().getMethod(var1).invoke(var0) instanceof List var2 ? var2 : List.of();
      } catch (Throwable var4) {
         return List.of();
      }
   }

   private static void addStringItems(Map<String, String> var0, String var1, List<?> var2) {
      for (Object var4 : var2) {
         String var5 = cleanResourceId(String.valueOf(var4));
         if (!var5.isBlank()) {
            var0.putIfAbsent(var1 + "|" + var5, var5 + "~" + var1 + "~1~1");
         }
      }
   }

   private static void addItemRewards(Map<String, String> var0, String var1, List<?> var2) {
      for (Object var4 : var2) {
         try {
            String var5 = cleanResourceId(String.valueOf(var4.getClass().getMethod("getItem").invoke(var4)));
            int var6 = Math.max(1, ((Number)var4.getClass().getMethod("getMin").invoke(var4)).intValue());
            int var7 = Math.max(var6, ((Number)var4.getClass().getMethod("getMax").invoke(var4)).intValue());
            if (!var5.isBlank()) {
               var0.putIfAbsent(var1 + "|" + var5, var5 + "~" + var1 + "~" + var6 + "~" + var7);
            }
         } catch (Throwable var8) {
         }
      }
   }

   private static void addDetectedMegaStones(Map<String, String> var0) {
      try {
         Class var1 = Class.forName("com.cobbleserverutils.GachaPools");
         Object var2 = var1.getField("INSTANCE").get(null);
         Object var3 = var1.getMethod("getMegaStones").invoke(var2);
         if (var3 instanceof Iterable) {
            for (Object var5 : (Iterable)var3) {
               String var6 = resourceIdForItem(var5);
               if (!var6.isBlank()) {
                  var0.putIfAbsent("epic|" + var6, var6 + "~epic~1~1");
               }
            }
         }
      } catch (Throwable var7) {
      }
   }

   private static String resourceIdForItem(Object var0) {
      if (var0 == null) {
         return "";
      } else {
         try {
            Class var1 = Class.forName("net.minecraft.core.registries.BuiltInRegistries");
            Class var2 = Class.forName("net.minecraft.resources.ResourceLocation");
            Field var3 = var1.getField("ITEM");
            var3.setAccessible(true);
            Object var4 = var3.get(null);

            for (Method var8 : var4.getClass().getMethods()) {
               if (var8.getParameterCount() == 1 && var2.isAssignableFrom(var8.getReturnType())) {
                  Class var9 = var8.getParameterTypes()[0];
                  if (var9 == Object.class || var9.isInstance(var0) || var9.isAssignableFrom(var0.getClass())) {
                     try {
                        Object var10 = var8.invoke(var4, var0);
                        if (var10 != null) {
                           return cleanResourceId(String.valueOf(var10));
                        }
                     } catch (Throwable var11) {
                     }
                  }
               }
            }
         } catch (Throwable var12) {
         }

         return "";
      }
   }

   private static Map<String, int[]> parseAmountMap(String var0) {
      LinkedHashMap var1 = new LinkedHashMap();
      if (var0 != null && !var0.isBlank()) {
         for (String var5 : var0.split(";")) {
            String[] var6 = var5.split("~", 3);
            if (var6.length >= 1) {
               String var7 = cleanResourceId(var6[0]);
               int var8 = var6.length > 1 ? Math.max(1, (int)parseLong(var6[1], 1L)) : 1;
               int var9 = var6.length > 2 ? Math.max(var8, (int)parseLong(var6[2], var8)) : var8;
               var1.put(var7, new int[]{var8, var9});
            }
         }
      }

      return var1;
   }

   private static int[][] defaultIvRanges() {
      return new int[][]{{0, 0}, {0, 0}, {0, 0}, {0, 0}, {3, 6}};
   }

   private static int tierIndex(String var0) {
      for (int var1 = 0; var1 < TIER_KEYS.length; var1++) {
         if (TIER_KEYS[var1].equals(var0)) {
            return var1;
         }
      }

      return 1;
   }

   private static int clampIv(int var0) {
      return Math.max(0, Math.min(6, var0));
   }

   private static LinkedHashMap<String, List<String>> tierMap() {
      LinkedHashMap<String,List<String>> var0 = new LinkedHashMap<>();

      for (String var4 : TIER_KEYS) {
         var0.put(var4, new ArrayList());
      }

      return var0;
   }

   private static String cleanTier(String var0) {
      if (var0 == null) {
         return null;
      } else {
         var0 = var0.toLowerCase(Locale.ROOT);

         for (String var4 : TIER_KEYS) {
            if (var4.equals(var0)) {
               return var4;
            }
         }

         return null;
      }
   }

   private static List<String> splitSpec(String var0) {
      return var0 != null && !var0.isBlank() ? Arrays.asList(var0.split(";")) : List.of();
   }

   private static List<String> csv(String var0) {
      ArrayList var1 = new ArrayList();
      if (var0 != null) {
         for (String var5 : var0.split(",")) {
            var5 = var5.trim();
            if (!var5.isBlank()) {
               var1.add(var5);
            }
         }
      }

      return var1;
   }

   private static List<String> canonicalPokemonIds(Collection<String> var0) {
      LinkedHashMap var1 = new LinkedHashMap();
      if (var0 != null) {
         for (String var3 : var0) {
            String var4 = canonicalPokemonId(var3);
            if (!var4.isBlank()) {
               var1.putIfAbsent(var4, var4);
            }
         }
      }

      return new ArrayList<>(var1.values());
   }

   private static Set<String> canonicalSpeciesKeys(Collection<String> var0) {
      LinkedHashSet var1 = new LinkedHashSet();
      if (var0 != null) {
         for (String var3 : var0) {
            String var4 = canonicalPokemonId(var3);
            if (!var4.isBlank()) {
               var1.add(var4);
            }
         }
      }

      return var1;
   }

   private static List<String> canonicalRateUps(Collection<String> var0) {
      return canonicalPokemonIds(var0);
   }

   private static String canonicalPokemonId(String var0) {
      if (var0 == null) {
         return "";
      } else {
         String var1 = var0.trim().toLowerCase(Locale.ROOT);
         if (var1.isBlank()) {
            return "";
         } else {
            return var1.contains(":") ? var1 : "cobblemon:" + var1;
         }
      }
   }

   private static String speciesKey(String var0) {
      String var1 = var0 == null ? "" : var0.trim().toLowerCase(Locale.ROOT);
      int var2 = var1.indexOf(58);
      return var2 >= 0 ? var1.substring(var2 + 1) : var1;
   }

   private static String cleanResourceId(String var0) {
      return var0 == null ? "" : var0.trim().toLowerCase(Locale.ROOT).replace(' ', '_');
   }

   private static String uniqueId(Collection<String> var0, String var1) {
      String var2 = slug(var1);
      String var3 = var2;
      int var4 = 2;

      while (hasBannerId(var0, var3)) {
         var3 = var2 + "_" + var4++;
      }

      return var3;
   }

   private static boolean hasBannerId(Collection<String> var0, String var1) {
      if (var0 != null && var1 != null && !var1.isBlank()) {
         String var2 = "banner." + var1 + ".";

         for (String var4 : var0) {
            if (var4 != null && var4.trim().startsWith(var2)) {
               return true;
            }
         }

         return false;
      } else {
         return false;
      }
   }

   private static String slug(String var0) {
      String var1 = var0 == null ? "new_banner" : var0.toLowerCase(Locale.ROOT).replaceAll("[^a-z0-9]+", "_").replaceAll("^_+|_+$", "");
      return var1.isBlank() ? "new_banner" : var1;
   }

   private static String pretty(String var0) {
      if (var0 == null) {
         return "";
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

   private static Properties loadProps() throws IOException {
      Properties var0 = new Properties();

      try (BufferedReader var1 = Files.newBufferedReader(CONFIG, StandardCharsets.UTF_8)) {
         var0.load(var1);
      }

      return var0;
   }

   private static String b64(String var0) {
      return Base64.getUrlEncoder().withoutPadding().encodeToString((var0 == null ? "" : var0).getBytes(StandardCharsets.UTF_8));
   }

   private static String unb64(String var0) {
      try {
         return new String(Base64.getUrlDecoder().decode(var0), StandardCharsets.UTF_8);
      } catch (Throwable var2) {
         return "";
      }
   }

   private static void syncAndCatalog(Object var0) {
      sync(var0);
      sendCatalog(var0);
   }

   private static void sync(Object var0) {
      try {
         Class var1 = Class.forName("com.cobbleserverutils.ServerNetworking");
         Object var2 = var1.getField("INSTANCE").get(null);

         for (Method var6 : var1.getMethods()) {
            if (var6.getName().equals("sendState") && var6.getParameterCount() == 1) {
               var6.invoke(var2, var0);
               break;
            }
         }
      } catch (Throwable var7) {
         System.err.println("[CobbleGacha] Editor resync failed: " + var7);
      }
   }

   private static void result(Object var0, boolean var1, String var2, String var3) {
      sendRaw(var0, "@CBEDITOR|RESULT|" + (var1 ? "OK" : "ERR") + "|" + sanitize(var2) + "|" + (var3 == null ? "" : var3));
   }

   private static void sendRaw(Object var0, String var1) {
      try {
         if (!(var0 instanceof ServerPlayer var2)) {
            System.err.println("[CobbleGacha] Editor packet send skipped: player is not ServerPlayerEntity");
            return;
         }

         String var3 = var1 == null ? "" : var1;
         if (var3.length() <= 12000) {
            ServerPlayNetworking.send(var2, new BannerPoolS2C(var3));
            return;
         }

         List var4 = chunkEditor(var3, 12000);
         int var5 = EDITOR_BATCH_COUNTER.updateAndGet(var0x -> var0x == Integer.MAX_VALUE ? 1 : var0x + 1);
         System.out.println("[CobbleGacha] Chunking oversized editor payload chars=" + var3.length() + " chunks=" + var4.size() + " batch=" + var5);

         for (int var6 = 0; var6 < var4.size(); var6++) {
            String var7 = "@CBEDITORCHUNK|" + var5 + "|" + var6 + "|" + var4.size() + "\n" + (String)var4.get(var6);
            ServerPlayNetworking.send(var2, new BannerPoolS2C(var7));
         }
      } catch (Throwable var8) {
         System.err.println("[CobbleGacha] Editor packet send failed: " + var8);
         var8.printStackTrace();
      }
   }

   private static List<String> chunkEditor(String var0, int var1) {
      if (var0 != null && !var0.isEmpty()) {
         if (var0.length() <= var1) {
            return List.of(var0);
         } else {
            ArrayList var2 = new ArrayList();
            int var3 = 0;

            while (var3 < var0.length()) {
               int var4 = Math.min(var0.length(), var3 + var1);
               var2.add(var0.substring(var3, var4));
               var3 = var4;
            }

            return var2;
         }
      } else {
         return List.of("");
      }
   }

   private static boolean hasBanner(List<String> var0, String var1) {
      String var2 = "banner." + var1 + ".";

      for (String var4 : var0) {
         if (var4.startsWith(var2)) {
            return true;
         }
      }

      return false;
   }

   private static void appendToOrder(List<String> var0, String var1) {
      for (int var2 = 0; var2 < var0.size(); var2++) {
         if (((String)var0.get(var2)).startsWith("banner.order=")) {
            String var3 = ((String)var0.get(var2)).substring("banner.order=".length()).trim();
            var0.set(var2, "banner.order=" + (var3.isEmpty() ? var1 : var3 + "," + var1));
            return;
         }
      }

      var0.add(0, "banner.order=" + var1);
   }

   private static void removeFromOrder(List<String> var0, String var1) {
      for (int var2 = 0; var2 < var0.size(); var2++) {
         if (((String)var0.get(var2)).startsWith("banner.order=")) {
            String var3 = ((String)var0.get(var2)).substring("banner.order=".length()).trim();
            ArrayList var4 = new ArrayList();
            if (!var3.isEmpty()) {
               for (String var8 : var3.split(",")) {
                  if (!var8.trim().equalsIgnoreCase(var1)) {
                     var4.add(var8.trim());
                  }
               }
            }

            var0.set(var2, "banner.order=" + String.join(",", var4));
            return;
         }
      }
   }

   private static void setLine(List<String> var0, String var1, String var2) {
      String var3 = var1 + "=";

      for (int var4 = 0; var4 < var0.size(); var4++) {
         if (((String)var0.get(var4)).startsWith(var3)) {
            var0.set(var4, var3 + var2);
            return;
         }
      }

      var0.add(var3 + var2);
   }

   private static void writeAtomic(List<String> var0) throws IOException {
      Path var1 = CONFIG.getParent();
      if (var1 != null) {
         Files.createDirectories(var1);
      }

      Path var2 = ConfigFiles56.relocate(CONFIG.resolveSibling(CONFIG.getFileName() + ".editor.tmp"));
      Files.write(var2, var0, StandardCharsets.UTF_8, StandardOpenOption.CREATE, StandardOpenOption.TRUNCATE_EXISTING);

      try {
         Files.move(var2, CONFIG, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
      } catch (AtomicMoveNotSupportedException var4) {
         Files.move(var2, CONFIG, StandardCopyOption.REPLACE_EXISTING);
      }
   }

   private static String cleanDouble(String var0, double var1) {
      try {
         double var3 = Double.parseDouble(var0);
         var3 = Math.max(0.1, Math.min(10.0, var3));
         return String.format(Locale.ROOT, "%.2f", var3);
      } catch (Exception var5) {
         return String.valueOf(var1);
      }
   }

   private static double parseDouble(String var0, double var1) {
      try {
         return Double.parseDouble(var0);
      } catch (Throwable var4) {
         return var1;
      }
   }

   private static String durationToken(long var0) {
      if (var0 % 86400000L == 0L) {
         return var0 / 86400000L + "d";
      } else if (var0 % 3600000L == 0L) {
         return var0 / 3600000L + "h";
      } else {
         return var0 % 60000L == 0L ? var0 / 60000L + "m" : String.valueOf(var0);
      }
   }

   private static long parseLong(String var0, long var1) {
      try {
         return Long.parseLong(var0);
      } catch (Exception var4) {
         return var1;
      }
   }

   private static String arg(String[] var0, int var1) {
      return var1 < var0.length ? var0[var1] : "";
   }

   private static String sanitize(String var0) {
      return var0 == null ? "" : var0.replace('|', '/').replace('\n', ' ');
   }

   private static String sanitizeProperty(String var0) {
      return var0 == null ? "" : var0.replace('\n', ' ').replace('\r', ' ').replace('=', '-');
   }

   private static synchronized String saveFull(String var0, boolean var1, String[] var2) throws IOException {
      String var3 = saveFull$base(var0, var1, var2);
      PokemonEntrySettingsHooks.persistAfterSave(var3, var2);
      BackgroundServer39.bannerSaved(var3);
      return var3;
   }

   private static void sendDetail(Object var0, String var1) {
      WishTypes27.sync((ServerPlayer)var0);
      sendDetail$base(var0, var1);
      PokemonEntrySettingsHooks.sendSettingsAfterDetail(var0, var1);
   }
}
