package com.cobbleserverutils.economy;

import com.cobbleserverutils.ModItems;
import com.cobbleserverutils.banner.BannerEditorHooks;
import com.cobbleserverutils.client.BannerToolbarBridge26;
import com.mojang.blaze3d.vertex.PoseStack;
import java.lang.reflect.Field;
import java.util.List;
import java.util.Map;
import kotlin.Pair;
import com.cobbleserverutils.platform.loader.ClientModInitializer;
import com.cobbleserverutils.platform.client.item.v1.ItemTooltipCallback;
import com.cobbleserverutils.platform.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

public class ShopClient67 implements ClientModInitializer {
   static Screen previous;
   public void onInitializeClient() {
      ClientPlayNetworking.registerGlobalReceiver(ShopState67.TYPE, (var0, var1) -> var1.client().execute(() -> {
         ShopModel67.State var2 = (ShopModel67.State)Economy67.JSON.fromJson(var0.json(), ShopModel67.State.class);
         if (var1.client().screen instanceof ShopScreen67 var3) {
            var3.update(var2);
         } else {
            previous = var1.client().screen;
            var1.client().setScreen(new ShopScreen67(var2, previous));
         }
      }));
      ItemTooltipCallback.EVENT.register((ItemTooltipCallback)(var0, var1, var2, var3) -> {
         if (var0.is(ModItems.INSTANCE.getARCEUS_WISH())) {
            var3.add(Component.literal("Right-click: deposit 1 Gacha Wish."));
            var3.add(Component.literal("Sneak + right-click: deposit the whole stack."));
            var3.add(Component.literal("Use deposited Wishes from the Gacha screen."));
         } else if (var0.is(Economy67.WISHLIGHT)) {
            var3.add(Component.literal("Right-click: deposit 1 Wishlight."));
            var3.add(Component.literal("Sneak + right-click: deposit the whole stack."));
            var3.add(Component.literal("Spend Wishlight in the Wish Exchange."));
         } else if (var0.is(Economy67.WISHPRISM)) {
            var3.add(Component.literal("Right-click: deposit 1 Wishprism."));
            var3.add(Component.literal("Sneak + right-click: deposit the whole stack."));
            var3.add(Component.literal("Spend Wishprism in the Wish Exchange."));
         } else if (var0.is(Economy67.IV_PRISM)) {
            var3.add(Component.literal("Right-click: use the Potential Prism."));
            var3.add(Component.literal("Effect, cost and usage limits are server-configurable."));
         }
      });
   }

   public static void open(boolean var0) {
      ShopModel67.Request var1 = new ShopModel67.Request();
      var1.action = var0 ? "EDIT" : "OPEN";
      ClientPlayNetworking.send(new ShopRequest67(Economy67.JSON.toJson(var1)));
   }

   public static void editorButton(Object var0, int var1) {
      BannerToolbarBridge26.shopButtons(var0, var1);
   }

   public static boolean editorClick(double var0, double var2, int var4, int var5) {
      return BannerToolbarBridge26.shopClick(var0, var2, var4, var5);
   }

}
