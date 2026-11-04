package com.cobbleserverutils.economy;

import com.cobbleserverutils.ModItems;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

public final class CurrencyTextures18 {
   private static final ResourceLocation STONE = ResourceLocation.fromNamespaceAndPath("cobbleserverutils", "textures/item/wishstone.png");

   public static void draw(GuiGraphics var0, int var1, int var2, int var3, int var4) {
      if (var1 == 0) {
         RenderSystem.enableBlend();
         RenderSystem.defaultBlendFunc();

         try {
            var0.blit(STONE, var2, var3, var4, var4, 0.0F, 0.0F, 1254, 1254, 1254, 1254);
            var0.flush();
         } finally {
            RenderSystem.disableBlend();
         }
      } else {
         Item var5 = var1 == 1 ? ModItems.INSTANCE.getARCEUS_WISH() : (var1 == 2 ? Economy67.WISHLIGHT : Economy67.WISHPRISM);
         if (var5 != null) {
            PoseStack var6 = var0.pose();
            var6.pushPose();

            try {
               var6.translate(var2, var3, 0.0);
               var6.scale(var4 / 16.0F, var4 / 16.0F, 1.0F);
               var0.renderItem(new ItemStack(var5), 0, 0);
               var0.flush();
            } finally {
               var6.popPose();
            }
         }
      }
   }
}
