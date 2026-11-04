package com.cobbleserverutils.quest;

import com.cobblemon.mod.common.api.events.CobblemonEvents;
import com.cobblemon.mod.common.api.events.pokemon.PokemonCapturedEvent;
import com.cobblemon.mod.common.pokemon.Pokemon;
import com.cobbleserverutils.ConfigFiles56;
import com.cobbleserverutils.economy.Economy67;
import com.cobbleserverutils.economy.ShopModel67;
import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.DirectoryStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.nio.file.StandardOpenOption;
import java.util.ArrayList;
import java.util.Base64;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import com.cobbleserverutils.platform.command.v2.CommandRegistrationCallback;
import com.cobbleserverutils.platform.event.lifecycle.v1.ServerLifecycleEvents;
import com.cobbleserverutils.platform.event.lifecycle.v1.ServerLifecycleEvents.ServerStarted;
import com.cobbleserverutils.platform.event.lifecycle.v1.ServerLifecycleEvents.ServerStopped;
import com.cobbleserverutils.platform.networking.v1.PayloadTypeRegistry;
import com.cobbleserverutils.platform.networking.v1.ServerPlayConnectionEvents;
import com.cobbleserverutils.platform.networking.v1.ServerPlayNetworking;
import com.cobbleserverutils.platform.networking.v1.ServerPlayConnectionEvents.Join;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.storage.LevelResource;

public final class QuestTestService67 {
   public static final Gson JSON = new GsonBuilder().setPrettyPrinting().create();
   private static final Map<UUID, QuestTestService67.PlayerProgress> CACHE = new HashMap<>();
   private static Path directory;
   private static boolean registered;
   private static final Map<UUID, String> resetTokens = new HashMap<>();

   private QuestTestService67() {
   }

   public static synchronized void register() {
      if (!registered) {
         registered = true;
         PayloadTypeRegistry.playC2S().register(QuestRequest67.TYPE, QuestRequest67.CODEC);
         PayloadTypeRegistry.playS2C().register(QuestState67.TYPE, QuestState67.CODEC);
         ServerPlayNetworking.registerGlobalReceiver(
            QuestRequest67.TYPE, (var0, var1) -> var1.server().execute(() -> handleRequest(var1.player(), var0.action()))
         );
         CommandRegistrationCallback.EVENT.register((CommandRegistrationCallback)(var0, var1, var2) -> registerCommands(var0));
         ServerPlayConnectionEvents.JOIN.register((Join)(var0, var1, var2) -> var2.execute(() -> send(var0.player, false)));
         ServerLifecycleEvents.SERVER_STARTED.register((ServerStarted)var0 -> {
            directory = ConfigFiles56.relocate(var0.getWorldPath(LevelResource.ROOT).resolve("data/cobblegacha-quests"));

            try {
               Files.createDirectories(directory);
            } catch (IOException var4) {
               System.err.println("[CobbleGacha] Could not create quest progress directory: " + var4);
            }

            synchronized (QuestTestService67.class) {
               CACHE.clear();
            }
         });
         ServerLifecycleEvents.SERVER_STOPPED.register((ServerStopped)var0 -> {
            synchronized (QuestTestService67.class) {
               CACHE.clear();
               directory = null;
            }
         });
         CobblemonEvents.POKEMON_CAPTURED.subscribe(QuestTestService67::captured);
         QuestEvents12.register();
      }
   }

   private static void handleRequest(ServerPlayer var0, String var1) {
      if (var0 != null) {
         String var2 = var1 == null ? "SYNC" : var1;
         if (!var2.startsWith("RESET_ALL:") && !var2.startsWith("RESET_CLAIMS:")) {
            if (var2.startsWith("CLAIM:")) {
               claim(var0, var2.substring(6));
            } else if ("EDITOR_SYNC".equals(var2)) {
               send(var0, true);
            } else if (!var2.startsWith("SAVE_EDITOR:")) {
               send(var0, false);
            } else if (!var0.hasPermissions(2)) {
               send(var0, false, "SAVE DENIED - OPERATOR PERMISSION REQUIRED");
            } else {
               try {
                  if (var2.length() > 1048576) {
                     throw new IllegalArgumentException("Quest config exceeds packet limit");
                  }

                  String var9 = var2.substring("SAVE_EDITOR:".length());
                  String var10 = new String(Base64.getDecoder().decode(var9), StandardCharsets.UTF_8);
                  QuestView67.Editor var11 = (QuestView67.Editor)JSON.fromJson(var10, QuestView67.Editor.class);
                  saveEditor(var11);
                  send(var0, true, "SAVED TO SERVER");
               } catch (Throwable var7) {
                  System.err.println("[CobbleGacha] Could not save quest editor config: " + var7);
                  send(
                     var0, false, var7 instanceof IllegalArgumentException ? "SAVE FAILED: " + var7.getMessage() : "SAVE FAILED - CHECK VALUES AND SERVER LOG"
                  );
               }
            }
         } else if (!var0.hasPermissions(2)) {
            send(var0, false, "RESET DENIED - OPERATOR PERMISSION REQUIRED");
         } else {
            String var3 = var2.substring(var2.indexOf(58) + 1);
            if (!QuestReset18.consume(resetTokens, var0.getUUID(), var3)) {
               send(var0, true, "Reset request expired. Please try again.");
            } else {
               try {
                  QuestFrameworkConfig var4 = QuestReset18.next(QuestFrameworkConfig.get(), var2.startsWith("RESET_ALL:"));
                  QuestFrameworkConfig.save(var4);

                  for (ServerPlayer var6 : var0.getServer().getPlayerList().getPlayers()) {
                     send(var6, false);
                  }

                  send(
                     var0,
                     true,
                     var2.startsWith("RESET_ALL:")
                        ? "All quest progress and reward claims reset for everyone."
                        : "Reward claims reset for everyone; progress retained."
                  );
               } catch (Exception var8) {
                  send(var0, true, "RESET FAILED - CHECK SERVER LOG");
                  System.err.println("[CobbleGacha] Reset failed: " + var8);
               }
            }
         }
      }
   }

   private static synchronized void saveEditor(QuestView67.Editor var0) throws IOException {
      if (var0 == null) {
         throw new IllegalArgumentException("Missing quest editor payload");
      } else {
         String var1 = QuestEditorRules11.validate(var0);
         if (!var1.isEmpty()) {
            throw new IllegalArgumentException(var1);
         } else {
            QuestFrameworkConfig var2 = (QuestFrameworkConfig)JSON.fromJson(JSON.toJson(QuestFrameworkConfig.get()), QuestFrameworkConfig.class);
            var2.enabled = var0.enabled;
            var2.monthlyWishBudget = var0.monthlyWishBudget;
            applyCycle(var2.daily, var0.daily, false);
            applyCycle(var2.weekly, var0.weekly, true);
            applyCycle(var2.monthly, var0.monthly, false);
            applyCycle(var2.event, var0.event, false);
            ArrayList var3 = new ArrayList();
            if (var0.quests != null) {
               for (QuestDefinition67 var5 : var0.quests) {
                  if (var5 != null) {
                     QuestDefinition67 var6 = var5.copy();
                     if (var6.extraReward != null) {
                        Economy67.prepareQuestReward(var6.extraReward);
                     }

                     var3.add(var6);
                  }
               }
            }

            var2.quests = var3;
            QuestFrameworkConfig.save(var2);
         }
      }
   }

   private static void applyCycle(QuestFrameworkConfig.Cycle var0, QuestView67.Cycle var1, boolean var2) {
      if (var0 != null && var1 != null) {
         var0.enabled = var1.enabled;
         var0.startsAtEpochMs = var1.startsAtEpochMs;
         var0.endsAtEpochMs = var1.endsAtEpochMs;
         var0.questsPerCycle = Math.max(1, Math.min(64, var1.questsPerCycle));
         var0.resetHourUtc = Math.max(0, Math.min(23, var1.resetHourUtc));
         var0.resetDay = var2 ? Math.max(1, Math.min(7, var1.resetDay)) : 1;
         if (var1.seedSalt != null && !var1.seedSalt.isBlank()) {
            var0.seedSalt = var1.seedSalt.trim();
         }
      }
   }

   private static void registerCommands(CommandDispatcher<CommandSourceStack> var0) {
      for (String var4 : new String[]{"gachaquests", "cobblegachaquests"}) {
         LiteralArgumentBuilder<CommandSourceStack> var5 = Commands.literal(var4);
         var5.requires(var0x -> var0x != null && var0x.hasPermission(2));
         var5.then(
            Commands.literal("resetall")
               .executes(
                  var0x -> {
                     CommandSourceStack var1 = (CommandSourceStack)var0x.getSource();
                     int var2 = resetAllProgress();
                     int var3 = 0;

                     try {
                        for (ServerPlayer var5x : var1.getServer().getPlayerList().getPlayers()) {
                           send(var5x, false);
                           var3++;
                        }
                     } catch (Throwable var6) {
                        System.err.println("[CobbleGacha] Could not refresh quest state after reset: " + var6);
                     }

                     int var7 = var3;
                     var1.sendSuccess(
                        () -> Component.literal(
                           "[CobbleGacha] Reset all quest progress for everyone. Cleared " + var2 + " saved file(s); refreshed " + var7 + " online player(s)."
                        ),
                        false
                     );
                     return 1;
                  }
               )
         );
         var5.then(
            Commands.literal("givewishstone")
               .then(
                  Commands.argument("player", StringArgumentType.word())
                     .then(
                        Commands.argument("amount", IntegerArgumentType.integer(1, 1000000000))
                           .executes(
                              var0x -> {
                                 CommandSourceStack var1 = (CommandSourceStack)var0x.getSource();
                                 String var2 = StringArgumentType.getString(var0x, "player");
                                 int var3 = IntegerArgumentType.getInteger(var0x, "amount");
                                 ServerPlayer var4x = var1.getServer().getPlayerList().getPlayerByName(var2);
                                 if (var4x == null) {
                                    var1.sendSuccess(() -> Component.literal("[CobbleGacha] Player '" + var2 + "' is not online."), false);
                                    return 0;
                                 } else {
                                    try {
                                       long var5x = Economy67.giveWishstone(var4x, var3);
                                       var1.sendSuccess(
                                          () -> Component.literal("[CobbleGacha] Gave " + var3 + " Wishstone to " + var2 + ". New balance: " + var5x + "."),
                                          false
                                       );
                                       return 1;
                                    } catch (Exception var7) {
                                       var1.sendSuccess(() -> Component.literal("[CobbleGacha] Could not give Wishstone: " + var7.getMessage()), false);
                                       return 0;
                                    }
                                 }
                              }
                           )
                     )
               )
         );
         var0.register(var5);
      }
   }

   private static synchronized int resetAllProgress() {
      CACHE.clear();
      if (directory != null && Files.exists(directory)) {
         int var0 = 0;

         try (DirectoryStream var1 = Files.newDirectoryStream(directory)) {
            for (Path var3 : (Iterable<Path>)(Iterable<?>)(Iterable<Path>)(Iterable<?>)var1) {
               if (Files.isRegularFile(var3)) {
                  String var4 = var3.getFileName().toString();
                  if (var4.endsWith(".json") || var4.endsWith(".tmp")) {
                     try {
                        if (Files.deleteIfExists(var3)) {
                           var0++;
                        }
                     } catch (IOException var7) {
                        System.err.println("[CobbleGacha] Could not delete quest progress file " + var3 + ": " + var7);
                     }
                  }
               }
            }
         } catch (IOException var9) {
            System.err.println("[CobbleGacha] Could not scan quest progress directory for reset: " + var9);
         }

         return var0;
      } else {
         return 0;
      }
   }

   private static void captured(PokemonCapturedEvent var0) {
      record(var0.getPlayer(), "CAPTURE", var0.getPokemon(), 1);
   }

   public static void record(ServerPlayer var0, String var1, Pokemon var2, int var3) {
      if (var0 != null && var3 > 0 && directory != null) {
         boolean var4;
         synchronized (QuestTestService67.class) {
            QuestFrameworkConfig var6 = QuestFrameworkConfig.get();
            if (!var6.enabled) {
               return;
            }

            QuestTestService67.PlayerProgress var7 = progress(var0);
            QuestCycleManager.CycleSnapshot var8 = QuestCycleManager.daily();
            QuestCycleManager.CycleSnapshot var9 = QuestCycleManager.weekly();
            normalize(var7, var8, var9);
            Map var10 = definitions(var6);
            var4 = applyEvent(var7.daily, var8, var10, var1, var2, var3)
               | applyEvent(var7.weekly, var9, var10, var1, var2, var3)
               | applyEvent(var7.monthly, QuestCycleManager.monthly(), var10, var1, var2, var3)
               | applyEvent(var7.event, QuestCycleManager.event(), var10, var1, var2, var3);
            if (var4) {
               save(var0.getUUID(), var7);
            }
         }

         if (var4) {
            send(var0, false);
         }
      }
   }

   private static boolean applyEvent(
      Map<String, Integer> var0, QuestCycleManager.CycleSnapshot var1, Map<String, QuestDefinition67> var2, String var3, Pokemon var4, int var5
   ) {
      return QuestProgress12.apply(
         var0,
         var1.selectedQuestIds(),
         var2,
         var1.kind(),
         var1.enabled(),
         var3,
         var5,
         var1x -> var1x.conditions.isEmpty() || var4 != null && matchesCapture(var1x, var4)
      );
   }

   private static String receipt(QuestCycleManager.CycleSnapshot var0, String var1) {
      return QuestReset18.receipt(QuestFrameworkConfig.get().claimEpoch, var0.kind(), var0.cycleKey(), var1);
   }

   private static synchronized void claim(ServerPlayer var0, String var1) {
      try {
         QuestFrameworkConfig var2 = QuestFrameworkConfig.get();
         if (!var2.enabled) {
            send(var0, false, "QUESTS ARE DISABLED");
            return;
         }

         QuestTestService67.PlayerProgress var3 = progress(var0);
         QuestCycleManager.CycleSnapshot var4 = QuestCycleManager.daily();
         QuestCycleManager.CycleSnapshot var5 = QuestCycleManager.weekly();
         normalize(var3, var4, var5);
         Map var6 = definitions(var2);

         for (QuestCycleManager.CycleSnapshot var8 : List.of(var4, var5, QuestCycleManager.monthly(), QuestCycleManager.event())) {
            for (String var10 : var8.selectedQuestIds()) {
               if (var1.equals(var8.kind() + ":" + var10)) {
                  QuestDefinition67 var11 = (QuestDefinition67)var6.get(var10);
                  String var13 = var8.kind();

                  Map<String,Integer> var12 = switch (var13) {
                     case "WEEKLY" -> var3.weekly;
                     case "MONTHLY" -> var3.monthly;
                     case "EVENT" -> var3.event;
                     default -> var3.daily;
                  };
                  if (var8.enabled() && var11 != null && var11.enabled && var8.kind().equals(var11.cycle) && var12.getOrDefault(var10, 0) >= var11.target) {
                     save(var0.getUUID(), var3);
                     boolean var16 = QuestWish52.grant(
                        var0,
                        receipt(var8, var10),
                        var11.rewardWishes,
                        var11.rewardWishlight,
                        var11.rewardWishprism,
                        var11.rewardWishstone,
                        var11.extraReward,
                        var11
                     );
                     send(var0, false, var16 ? "QUEST REWARDS RECEIVED" : "REWARD ALREADY CLAIMED");
                     return;
                  }
                  break;
               }
            }
         }

         send(var0, false, "COMPLETE THIS QUEST BEFORE CLAIMING");
      } catch (Exception var15) {
         System.err.println("[CobbleGacha] Quest reward failed: " + var15);
         send(var0, false, var15 instanceof IllegalArgumentException ? var15.getMessage() : "REWARD NOT SENT - PLEASE RETRY");
      }
   }

   private static boolean matchesCapture(QuestDefinition67 var0, Pokemon var1) {
      if (var0.conditions != null && !var0.conditions.isEmpty()) {
         for (QuestDefinition67.Condition var3 : var0.conditions) {
            if (var3 == null || !matchCaptureCondition(var3, var1)) {
               return false;
            }
         }

         return true;
      } else {
         return true;
      }
   }

   private static boolean matchCaptureCondition(QuestDefinition67.Condition var0, Pokemon var1) {
      String var2 = upper(var0.key);
      String var3 = upper(var0.operator);
      String var4 = safe(var0.value).trim();

      try {
         return switch (var2) {
            case "SPECIES" -> textMatch(var1.getSpecies() == null ? "" : var1.getSpecies().getName(), var4, var3)
               || var1.getSpecies() != null && textMatch(String.valueOf(var1.getSpecies().getResourceIdentifier()), var4, var3);
            case "TYPE" -> var1.getSpecies() != null
               && (
                  textMatch(var1.getSpecies().getPrimaryType() == null ? "" : var1.getSpecies().getPrimaryType().getName(), var4, var3)
                     || textMatch(var1.getSpecies().getSecondaryType() == null ? "" : var1.getSpecies().getSecondaryType().getName(), var4, var3)
               );
            case "LABEL" -> var1.getSpecies() != null
               && var1.getSpecies().getLabels() != null
               && var1.getSpecies().getLabels().stream().anyMatch(var2x -> textMatch(var2x, var4, var3));
            case "SHINY" -> var1.getShiny() == truthy(var4);
            case "MIN_LEVEL" -> var1.getLevel() >= parseInt(var4, 1);
            case "MAX_LEVEL" -> var1.getLevel() <= parseInt(var4, 100);
            case "FORM" -> var1.getForm() != null && textMatch(var1.getForm().getName(), var4, var3);
            case "ASPECT" -> var1.getAspects() != null && var1.getAspects().stream().anyMatch(var2x -> textMatch(var2x, var4, var3));
            default -> false;
         };
      } catch (Throwable var7) {
         return false;
      }
   }

   private static boolean textMatch(String var0, String var1, String var2) {
      String var3 = safe(var0).trim().toLowerCase(Locale.ROOT);
      String var4 = safe(var1).trim().toLowerCase(Locale.ROOT);
      if (var4.isEmpty()) {
         return false;
      } else {
         return "EQUALS".equals(var2) ? var3.equals(var4) : var3.contains(var4);
      }
   }

   public static void send(ServerPlayer var0) {
      send(var0, false);
   }

   public static void send(ServerPlayer var0, boolean var1) {
      send(var0, var1, "");
   }

   private static void send(ServerPlayer var0, boolean var1, String var2) {
      if (var0 != null) {
         QuestView67.State var3;
         synchronized (QuestTestService67.class) {
            QuestTestService67.PlayerProgress var5 = progress(var0);
            QuestFrameworkConfig var6 = QuestFrameworkConfig.get();
            QuestCycleManager.CycleSnapshot var7 = QuestCycleManager.daily();
            QuestCycleManager.CycleSnapshot var8 = QuestCycleManager.weekly();
            boolean var9 = normalize(var5, var7, var8);
            migrateLegacy(var5);
            if (var9) {
               save(var0.getUUID(), var5);
            }

            var3 = view(var0, var5, var6, var7, var8, var1 && var0.hasPermissions(2));
         }

         var3.editorMessage = var2;
         ServerPlayNetworking.send(var0, new QuestState67(JSON.toJson(var3)));
      }
   }

   private static QuestView67.State view(
      ServerPlayer var0,
      QuestTestService67.PlayerProgress var1,
      QuestFrameworkConfig var2,
      QuestCycleManager.CycleSnapshot var3,
      QuestCycleManager.CycleSnapshot var4,
      boolean var5
   ) {
      QuestView67.State var6 = new QuestView67.State();
      var6.serverEpochMs = System.currentTimeMillis();
      var6.canEdit = var5;
      Map var7 = definitions(var2);
      var6.daily = viewCycle(var0, var1.daily, var3, var7);
      var6.weekly = viewCycle(var0, var1.weekly, var4, var7);
      var6.monthly = viewCycle(var0, var1.monthly, QuestCycleManager.monthly(), var7);
      var6.event = viewCycle(var0, var1.event, QuestCycleManager.event(), var7);
      if (var5) {
         var6.editor = editorView(var2);
         var6.editor.resetToken = UUID.randomUUID().toString();
         resetTokens.put(var0.getUUID(), var6.editor.resetToken);
      }

      return var6;
   }

   private static List<QuestView67.Quest> viewCycle(
      ServerPlayer var0, Map<String, Integer> var1, QuestCycleManager.CycleSnapshot var2, Map<String, QuestDefinition67> var3
   ) {
      ArrayList var4 = new ArrayList();
      if (!var2.enabled()) {
         return var4;
      } else {
         for (String var6 : var2.selectedQuestIds()) {
            QuestDefinition67 var7 = (QuestDefinition67)var3.get(var6);
            if (var7 != null && var7.enabled && var2.kind().equals(var7.cycle)) {
               QuestView67.Quest var8 = new QuestView67.Quest();
               var8.id = var7.id;
               var8.type = var7.type;
               var8.reward = QuestCatalog12.rewards(var7);
               var8.rewardWishstone = var7.rewardWishstone;
               QuestWish52.copy(var8, var7);
               var8.rewardWishes = var7.rewardWishes;
               var8.rewardWishlight = var7.rewardWishlight;
               var8.rewardWishprism = var7.rewardWishprism;
               var8.extraReward = var7.extraReward == null
                  ? null
                  : (ShopModel67.Offer)new Gson().fromJson(new Gson().toJson(var7.extraReward), ShopModel67.Offer.class);
               var8.claimed = Economy67.questClaimed(var0, receipt(var2, var7.id));
               var8.cycle = var2.kind();
               var8.title = var7.title;
               var8.description = var7.description;
               var8.target = Math.max(1, var7.target);
               var8.progress = Math.max(0, Math.min(var8.target, var1.getOrDefault(var7.id, 0)));
               var8.complete = var8.progress >= var8.target;
               var8.resetsAtEpochMs = var2.resetsAtEpochMs();
               var4.add(var8);
            }
         }

         return var4;
      }
   }

   private static QuestView67.Editor editorView(QuestFrameworkConfig var0) {
      QuestView67.Editor var1 = new QuestView67.Editor();
      var1.enabled = var0.enabled;
      var1.monthlyWishBudget = var0.monthlyWishBudget;
      var1.daily = cycleView(var0.daily);
      var1.weekly = cycleView(var0.weekly);
      var1.monthly = cycleView(var0.monthly);
      var1.event = cycleView(var0.event);
      var1.quests = new ArrayList<>();
      if (var0.quests != null) {
         for (QuestDefinition67 var3 : var0.quests) {
            if (var3 != null) {
               var1.quests.add(var3.copy());
            }
         }
      }

      var1.configPath = QuestFrameworkConfig.path().toString();
      return var1;
   }

   private static QuestView67.Cycle cycleView(QuestFrameworkConfig.Cycle var0) {
      QuestView67.Cycle var1 = new QuestView67.Cycle();
      var1.enabled = var0.enabled;
      var1.startsAtEpochMs = var0.startsAtEpochMs;
      var1.endsAtEpochMs = var0.endsAtEpochMs;
      var1.questsPerCycle = var0.questsPerCycle;
      var1.resetHourUtc = var0.resetHourUtc;
      var1.resetDay = var0.resetDay;
      var1.seedSalt = var0.seedSalt;
      return var1;
   }

   private static Map<String, QuestDefinition67> definitions(QuestFrameworkConfig var0) {
      LinkedHashMap var1 = new LinkedHashMap();
      if (var0.quests != null) {
         for (QuestDefinition67 var3 : var0.quests) {
            if (var3 != null && var3.id != null) {
               var1.put(var3.id, var3);
            }
         }
      }

      return var1;
   }

   private static QuestTestService67.PlayerProgress progress(ServerPlayer var0) {
      UUID var1 = var0.getUUID();
      QuestTestService67.PlayerProgress var2 = CACHE.get(var1);
      if (var2 != null) {
         return var2;
      } else {
         QuestTestService67.PlayerProgress var3 = load(var1);
         migrateLegacy(var3);
         CACHE.put(var1, var3);
         return var3;
      }
   }

   private static QuestTestService67.PlayerProgress load(UUID var0) {
      Path var1 = file(var0);
      if (var1 != null && Files.exists(var1)) {
         try {
            QuestTestService67.PlayerProgress var2 = (QuestTestService67.PlayerProgress)JSON.fromJson(
               Files.readString(var1, StandardCharsets.UTF_8), QuestTestService67.PlayerProgress.class
            );
            return var2 == null ? new QuestTestService67.PlayerProgress() : var2;
         } catch (Exception var3) {
            System.err.println("[CobbleGacha] Could not read quest progress for " + var0 + ": " + var3);
            return new QuestTestService67.PlayerProgress();
         }
      } else {
         return new QuestTestService67.PlayerProgress();
      }
   }

   private static void save(UUID var0, QuestTestService67.PlayerProgress var1) {
      Path var2 = file(var0);
      if (var2 != null) {
         try {
            Files.createDirectories(var2.getParent());
            Path var3 = ConfigFiles56.relocate(var2.resolveSibling(var2.getFileName() + ".tmp"));
            Files.writeString(
               var3,
               JSON.toJson(var1) + "\n",
               StandardCharsets.UTF_8,
               StandardOpenOption.CREATE,
               StandardOpenOption.TRUNCATE_EXISTING,
               StandardOpenOption.WRITE
            );

            try {
               Files.move(var3, var2, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
            } catch (AtomicMoveNotSupportedException var5) {
               Files.move(var3, var2, StandardCopyOption.REPLACE_EXISTING);
            }
         } catch (Exception var6) {
            System.err.println("[CobbleGacha] Could not save quest progress for " + var0 + ": " + var6);
         }
      }
   }

   private static Path file(UUID var0) {
      return directory == null ? null : ConfigFiles56.relocate(directory.resolve(var0 + ".json"));
   }

   private static boolean normalize(QuestTestService67.PlayerProgress var0, QuestCycleManager.CycleSnapshot var1, QuestCycleManager.CycleSnapshot var2) {
      if (var0.daily == null) {
         var0.daily = new HashMap<>();
      }

      if (var0.weekly == null) {
         var0.weekly = new HashMap<>();
      }

      boolean var3 = false;
      long var4 = QuestFrameworkConfig.get().progressEpoch;
      if (QuestReset18.clearIfOld(var0.progressEpoch, var4, var0.daily, var0.weekly, var0.monthly, var0.event)) {
         var0.dailyCatchCount = 0;
         var0.weeklyLegendaryCount = 0;
         var0.progressEpoch = var4;
         var3 = true;
      }

      if (var0.monthly == null) {
         var0.monthly = new HashMap<>();
      }

      if (var0.event == null) {
         var0.event = new HashMap<>();
      }

      String var6 = QuestCycleManager.monthly().cycleKey();
      String var7 = QuestCycleManager.event().cycleKey();
      if (!var6.equals(var0.monthlyCycle)) {
         var0.monthlyCycle = var6;
         var0.monthly.clear();
         var3 = true;
      }

      if (!var7.equals(var0.eventCycle)) {
         var0.eventCycle = var7;
         var0.event.clear();
         var3 = true;
      }

      if (!var1.cycleKey().equals(var0.dailyCycle)) {
         var0.dailyCycle = var1.cycleKey();
         var0.daily.clear();
         var0.dailyCatchCount = 0;
         var3 = true;
      }

      if (!var2.cycleKey().equals(var0.weeklyCycle)) {
         var0.weeklyCycle = var2.cycleKey();
         var0.weekly.clear();
         var0.weeklyLegendaryCount = 0;
         var3 = true;
      }

      return var3;
   }

   private static void migrateLegacy(QuestTestService67.PlayerProgress var0) {
      if (var0.daily == null) {
         var0.daily = new HashMap<>();
      }

      if (var0.weekly == null) {
         var0.weekly = new HashMap<>();
      }

      if (var0.dailyCatchCount > 0 && !var0.daily.containsKey("cobblegacha:catch_2_pokemon")) {
         var0.daily.put("cobblegacha:catch_2_pokemon", Math.min(2, var0.dailyCatchCount));
      }

      if (var0.weeklyLegendaryCount > 0 && !var0.weekly.containsKey("cobblegacha:catch_legendary")) {
         var0.weekly.put("cobblegacha:catch_legendary", Math.min(1, var0.weeklyLegendaryCount));
      }
   }

   private static int parseInt(String var0, int var1) {
      try {
         return Integer.parseInt(safe(var0).trim());
      } catch (Exception var3) {
         return var1;
      }
   }

   private static boolean truthy(String var0) {
      String var1 = safe(var0).trim().toLowerCase(Locale.ROOT);
      return var1.equals("true") || var1.equals("yes") || var1.equals("1") || var1.equals("on");
   }

   private static String safe(String var0) {
      return var0 == null ? "" : var0;
   }

   private static String upper(String var0) {
      return safe(var0).trim().toUpperCase(Locale.ROOT);
   }

   private static final class PlayerProgress {
      long progressEpoch;
      String monthlyCycle = "";
      String eventCycle = "";
      Map<String, Integer> monthly = new HashMap<>();
      Map<String, Integer> event = new HashMap<>();
      String dailyCycle = "";
      Map<String, Integer> daily = new HashMap<>();
      String weeklyCycle = "";
      Map<String, Integer> weekly = new HashMap<>();
      int dailyCatchCount;
      int weeklyLegendaryCount;
   }
}
