package com.cobbleserverutils;

import com.cobbleserverutils.banner.BannerPoolClientNet;
import com.cobbleserverutils.client.RevealExperience63;
import kotlin.Metadata;
import kotlin.jvm.internal.Intrinsics;
import com.cobbleserverutils.platform.loader.ClientModInitializer;
import com.cobbleserverutils.platform.client.event.lifecycle.v1.ClientTickEvents;
import com.cobbleserverutils.platform.client.keybinding.v1.KeyBindingHelper;
import com.cobbleserverutils.platform.client.networking.v1.ClientPlayNetworking;
import com.cobbleserverutils.platform.client.networking.v1.ClientPlayNetworking.Context;
import org.jetbrains.annotations.NotNull;

public final class ServerUtilsClient implements ClientModInitializer {
   @NotNull
   public static final ServerUtilsClient INSTANCE = new ServerUtilsClient();
   private static net.minecraft.client.KeyMapping openGachaKey;

   private ServerUtilsClient() {
   }

   public void onInitializeClient() {
      net.minecraft.client.KeyMapping var10000 = KeyBindingHelper.registerKeyBinding(new net.minecraft.client.KeyMapping("key.cobbleserverutils.open_gacha", 71, "key.categories.cobbleserverutils"));
      Intrinsics.checkNotNullExpressionValue(var10000, "registerKeyBinding(...)");
      openGachaKey = var10000;
      ClientTickEvents.END_CLIENT_TICK.register(ServerUtilsClient::onInitializeClient$lambda$0);
      ClientPlayNetworking.registerGlobalReceiver(GachaStateS2C.Companion.getTYPE(), ServerUtilsClient::onInitializeClient$lambda$1);
      ClientPlayNetworking.registerGlobalReceiver(PullResultS2C.Companion.getTYPE(), ServerUtilsClient::onInitializeClient$lambda$2);
      ClientPlayNetworking.registerGlobalReceiver(DailyResultS2C.Companion.getTYPE(), ServerUtilsClient::onInitializeClient$lambda$3);
      BannerPoolClientNet.registerReceiver();
      RevealExperience63.install();
   }

   @NotNull
   public final net.minecraft.client.Minecraft client() {
      net.minecraft.client.Minecraft var10000 = net.minecraft.client.Minecraft.getInstance();
      Intrinsics.checkNotNullExpressionValue(var10000, "getInstance(...)");
      return var10000;
   }

   private static final void onInitializeClient$lambda$0(net.minecraft.client.Minecraft client) {
      while (true) {
         net.minecraft.client.KeyMapping var10000 = openGachaKey;
         if (openGachaKey == null) {
            Intrinsics.throwUninitializedPropertyAccessException("openGachaKey");
            var10000 = null;
         }

         if (!var10000.consumeClick()) {
            return;
         }

         if (client.player != null && client.screen == null) {
            ClientPlayNetworking.send(new OpenGachaC2S());
         }
      }
   }

   private static final void onInitializeClient$lambda$1(GachaStateS2C payload, Context context) {
      context.client().execute(() -> onInitializeClient$lambda$1$0(payload));
   }

   private static final void onInitializeClient$lambda$1$0(GachaStateS2C $payload) {
      GachaScreen.Companion var10000 = GachaScreen.Companion;
      Intrinsics.checkNotNull($payload);
      var10000.onState($payload);
   }

   private static final void onInitializeClient$lambda$2(PullResultS2C payload, Context context) {
      context.client().execute(() -> onInitializeClient$lambda$2$0(payload));
   }

   private static final void onInitializeClient$lambda$2$0(PullResultS2C $payload) {
      GachaScreen.Companion var10000 = GachaScreen.Companion;
      Intrinsics.checkNotNull($payload);
      var10000.onPullResult($payload);
   }

   private static final void onInitializeClient$lambda$3(DailyResultS2C payload, Context context) {
      context.client().execute(() -> onInitializeClient$lambda$3$0(payload));
   }

   private static final void onInitializeClient$lambda$3$0(DailyResultS2C $payload) {
      GachaScreen.Companion var10000 = GachaScreen.Companion;
      Intrinsics.checkNotNull($payload);
      var10000.onDailyResult($payload);
   }
}
