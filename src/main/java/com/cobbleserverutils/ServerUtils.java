package com.cobbleserverutils;

import com.cobbleserverutils.banner.AutoRotationHooks;
import com.cobbleserverutils.banner.BannerAdminCommands;
import com.mojang.brigadier.CommandDispatcher;
import kotlin.Metadata;
import kotlin.jvm.internal.Intrinsics;
import kotlin.jvm.internal.Ref.BooleanRef;
import com.cobbleserverutils.platform.loader.ModInitializer;
import com.cobbleserverutils.platform.command.v2.CommandRegistrationCallback;
import com.cobbleserverutils.platform.event.lifecycle.v1.ServerLifecycleEvents;
import com.cobbleserverutils.platform.event.lifecycle.v1.ServerTickEvents;
import com.cobbleserverutils.platform.loader.PlatformLoader;
import net.minecraft.server.MinecraftServer;
import org.jetbrains.annotations.NotNull;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public final class ServerUtils implements ModInitializer {
   @NotNull
   public static final ServerUtils INSTANCE = new ServerUtils();
   @NotNull
   public static final String MOD_ID = "cobbleserverutils";
   @NotNull
   private static final Logger LOGGER;
   private static UtilsConfig config;

   private ServerUtils() {
   }

   @NotNull
   public final Logger getLOGGER() {
      return LOGGER;
   }

   @NotNull
   public final UtilsConfig getConfig() {
      if (config != null) {
         return config;
      } else {
         Intrinsics.throwUninitializedPropertyAccessException("config");
         return null;
      }
   }

   public void onInitialize() {
      config = UtilsConfig.Companion.load();
      ModItems.INSTANCE.register();
      ServerNetworking.INSTANCE.register();
      TrainerDropHandler.INSTANCE.register();
      ChestLoot.INSTANCE.register();
      CommandRegistrationCallback.EVENT.register(ServerUtils::onInitialize$lambda$0);
      ServerLifecycleEvents.SERVER_STARTED.register(ServerUtils::onInitialize$lambda$1);
      if (PlatformLoader.getInstance().isModLoaded("rctmod")) {
         BooleanRef loggedTypes = new BooleanRef();
         ServerTickEvents.END_SERVER_TICK.register(server -> onInitialize$lambda$2(loggedTypes, server));
      }

      ServerLifecycleEvents.END_DATA_PACK_RELOAD.register(ServerUtils::onInitialize$lambda$3);
      LOGGER.info("Cobblemon Server Utils inicializado: /sethome, /home, /rtp + tela de Gacha e Desejo de Arceus");
      AutoRotationHooks.register();
   }

   private static final void onInitialize$lambda$0(CommandDispatcher dispatcher, net.minecraft.commands.CommandBuildContext var1, net.minecraft.commands.Commands.CommandSelection var2) {
      HomeCommands var10000 = HomeCommands.INSTANCE;
      Intrinsics.checkNotNull(dispatcher);
      var10000.register(dispatcher);
      RtpCommand.INSTANCE.register(dispatcher);
      BannerAdminCommands.register(dispatcher);
      GachaMenuCommand.register(dispatcher);
   }

   private static final void onInitialize$lambda$1(MinecraftServer server) {
      PlayerDataStore var10000 = PlayerDataStore.INSTANCE;
      Intrinsics.checkNotNull(server);
      var10000.init(server);
      GachaPools.INSTANCE.rebuild();
   }

   private static final void onInitialize$lambda$2(BooleanRef $loggedTypes, MinecraftServer var1) {
      if (!$loggedTypes.element && RctBridge.INSTANCE.logTrainerTypesIfReady()) {
         $loggedTypes.element = true;
      }
   }

   private static final void onInitialize$lambda$3(MinecraftServer var0, net.minecraft.server.packs.resources.ResourceManager var1, boolean success) {
      if (success) {
         GachaPools.INSTANCE.rebuild();
      }
   }

   static {
      Logger var10000 = LoggerFactory.getLogger("Cobblemon Server Utils");
      Intrinsics.checkNotNullExpressionValue(var10000, "getLogger(...)");
      LOGGER = var10000;
   }
}
