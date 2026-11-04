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
   private static final int SHOP_W = 78;
   private static final int SHOP_H = 76;
   private static final int SHOP_MARGIN = 14;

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

   public static void openPrismEditor() {
      ShopModel67.Request var0 = new ShopModel67.Request();
      var0.action = "PRISM_ADMIN";
      ClientPlayNetworking.send(new ShopRequest67(Economy67.JSON.toJson(var0)));
   }

   public static void overlay(Object var0, Object var1, int var2, int var3) {
      if (var0 instanceof Screen var4 && var1 instanceof GuiGraphics var5 && !BannerEditorHooks.isOpen()) {
         String var6 = phase(var0);
         if ("REVEAL".equals(var6)) {
            pullRewards(var0, var5);
         } else if ("IDLE".equals(var6)) {
            int var7 = var4.width - 14 - 78;
            byte var8 = 14;
            wishShopCard(var5, var7, var8, 78, 76, var2, var3);
         }
      }
   }

   public static boolean click(Object var0, double var1, double var3, int var5) {
      if (var0 instanceof Screen var6 && !BannerEditorHooks.isOpen() && var5 == 0 && "IDLE".equals(phase(var0))) {
         int var7 = var6.width - 14 - 78;
         byte var8 = 14;
         if (var1 >= var7 && var1 < var7 + 78 && var3 >= var8 && var3 < var8 + 76) {
            open(false);
            return true;
         } else {
            return false;
         }
      } else {
         return false;
      }
   }

   public static void editorButton(Object var0, int var1) {
      BannerToolbarBridge26.shopButtons(var0, var1);
   }

   public static boolean editorClick(double var0, double var2, int var4, int var5) {
      return BannerToolbarBridge26.shopClick(var0, var2, var4, var5);
   }

   private static int toolbarX(int var0, int var1) {
      return Math.max(16, var0 - 96 - var1 * 86);
   }

   private static boolean editorMain() {
      try {
         return BannerEditorHooks.isOpen() && "MAIN".equals(ShopPicker68.get("mode"));
      } catch (Exception var1) {
         return false;
      }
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

   private static void wishShopCard(GuiGraphics var0, int var1, int var2, int var3, int var4, int var5, int var6) {
      boolean var7 = var5 >= var1 && var5 < var1 + var3 && var6 >= var2 && var6 < var2 + var4;
      double var8 = System.nanoTime() * 1.0E-9;
      double var10 = 0.5 + 0.5 * Math.sin(var8 * 2.6);
      int var12 = var7 ? -7782 : -2770840;
      var0.fill(var1 - 1, var2 - 1, var1 + var3 + 1, var2 + var4 + 1, 1143898296);
      var0.fill(var1, var2, var1 + var3, var2 + var4, var12);
      var0.fillGradient(var1 + 2, var2 + 2, var1 + var3 - 2, var2 + var4 - 2, var7 ? -299549863 : -300471997, -301197527);
      var0.fill(var1 + 5, var2 + 5, var1 + var3 - 5, var2 + var4 - 17, 1714112613);
      var0.fill(var1 + 7, var2 + 7, var1 + var3 - 7, var2 + var4 - 19, -2012209612);
      int var13 = var1 + var3 / 2;
      int var14 = var2 + 28;
      int var15 = (int)(18.0 + 5.0 * var10);
      var0.fill(var13 - var15, var14 - 1, var13 + var15, var14 + 1, 861723880);
      var0.fill(var13 - 1, var14 - var15, var13 + 1, var14 + var15, 861723880);

      for (int var16 = 0; var16 < 6; var16++) {
         double var17 = var8 * 0.8 + var16 * Math.PI / 3.0;
         int var19 = var13 + (int)(Math.cos(var17) * (25.0 + 2.0 * var10));
         int var20 = var14 + (int)(Math.sin(var17) * (16.0 + 2.0 * var10));
         var0.fill(var19, var20, var19 + 2, var20 + 2, var16 % 2 == 0 ? -8001296 : -11397);
      }

      drawItem(var0, ModItems.INSTANCE.getARCEUS_WISH(), var13 - 16, var14 - 16, 2.0F);
      var0.drawCenteredString(Minecraft.getInstance().font, "WISH SHOP", var1 + var3 / 2, var2 + var4 - 12, var7 ? -6488 : -1518171);
   }

   private static void pullRewards(Object var0, GuiGraphics var1) {
      try {
         if (!revealComplete(var0)) {
            return;
         }

         Field var2 = var0.getClass().getDeclaredField("revealResults");
         var2.setAccessible(true);
         List var3 = (List)var2.get(var0);
         if (var3 == null || var3.isEmpty()) {
            return;
         }

         int var4 = var3.size() * 5;
         int var5 = 0;

         for (Object var7 : var3) {
            if (var7 instanceof Pair var8 && var8.getFirst() instanceof Enum var9) {
               var5 += ShopModel67.premium(var9.name());
            }
         }

         byte var12 = 18;
         byte var13 = 18;
         short var14 = 192;
         byte var15 = 58;
         var1.fill(var12, var13, var12 + var14, var13 + var15, -7690552);
         var1.fillGradient(var12 + 1, var13 + 1, var12 + var14 - 1, var13 + var15 - 1, -300142515, -301263063);
         var1.fill(var12 + 5, var13 + 5, var12 + var14 - 5, var13 + 18, -2010035351);
         var1.drawCenteredString(Minecraft.getInstance().font, "PULL REWARDS", var12 + var14 / 2, var13 + 8, -6995);
         drawItem(var1, Economy67.WISHLIGHT, var12 + 10, var13 + 26, 1.25F);
         var1.drawString(Minecraft.getInstance().font, "+" + var4 + " Wishlight", var12 + 36, var13 + 29, -4329740);
         drawItem(var1, Economy67.WISHPRISM, var12 + 112, var13 + 26, 1.25F);
         var1.drawString(Minecraft.getInstance().font, "+" + var5, var12 + 138, var13 + 29, -1783553);
      } catch (Exception var11) {
      }
   }

   private static boolean revealComplete(Object var0) {
      try {
         Class var1 = Class.forName("com.cobbleserverutils.client.CardUnboxing65");
         Field var2 = var1.getDeclaredField("SESSIONS");
         var2.setAccessible(true);
         Object var3 = ((Map)var2.get(null)).get(var0);
         if (var3 == null) {
            return false;
         } else {
            Field var4 = var3.getClass().getDeclaredField("cards");
            var4.setAccessible(true);
            List var5 = (List)var4.get(var3);
            if (var5 != null && !var5.isEmpty()) {
               long var6 = System.nanoTime();

               for (Object var9 : var5) {
                  Field var10 = var9.getClass().getDeclaredField("start");
                  var10.setAccessible(true);
                  long var11 = var10.getLong(var9);
                  if (var11 == 0L) {
                     return false;
                  }

                  Field var13 = var9.getClass().getDeclaredField("power");
                  var13.setAccessible(true);
                  int var14 = var13.getInt(var9);
                  double var15 = Math.max(0.0, Math.min(1.0, (double)(var6 - var11) / (420000000L + var14 * 75000000L)));
                  if (var15 < 1.0) {
                     return false;
                  }
               }

               return true;
            } else {
               return false;
            }
         }
      } catch (Throwable var17) {
         return false;
      }
   }

   private static void drawItem(GuiGraphics var0, Item var1, int var2, int var3, float var4) {
      if (var1 != null) {
         PoseStack var5 = var0.pose();
         var5.pushPose();

         try {
            var5.translate(var2, var3, 0.0);
            var5.scale(var4, var4, 1.0F);
            var0.renderItem(new ItemStack(var1), 0, 0);
            var0.flush();
         } finally {
            var5.popPose();
         }
      }
   }
}
