package com.cobbleserverutils.economy;

import com.cobbleserverutils.ModItems;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

/**
 * Currency icons. Wishstone, Wishlight and Wishprism draw GPT's animated pixel strips
 * (24 frames, 4 ticks each): the 16 px set for small slots, the 48 px set for larger panels.
 */
public final class CurrencyTextures18 {
   private static final String[] NAMES = {"wishstone", null, "wishlight", "wishprism"};
   private static final ResourceLocation[][] STRIPS = new ResourceLocation[4][2];
   private static final int FRAMES = 24;

   static {
      for (int i = 0; i < NAMES.length; i++) {
         if (NAMES[i] == null) continue;
         STRIPS[i][0] = ResourceLocation.fromNamespaceAndPath("cobbleserverutils", "textures/gui/currency/" + NAMES[i] + "_idle_16.png");
         STRIPS[i][1] = ResourceLocation.fromNamespaceAndPath("cobbleserverutils", "textures/gui/currency/" + NAMES[i] + "_idle_48.png");
      }
   }

   public static void draw(GuiGraphics g, int kind, int x, int y, int size) {
      if (kind >= 0 && kind < NAMES.length && NAMES[kind] != null) {
         // Pick by real screen pixels: GUI scale and any canvas scaling both enlarge the icon.
         float scale = g.pose().last().pose().m00() * (float) net.minecraft.client.Minecraft.getInstance().getWindow().getGuiScale();
         boolean large = size * Math.abs(scale) > 20f;
         int frame = (int) ((net.minecraft.Util.getMillis() / 200L) % FRAMES);
         int px = large ? 48 : 16;
         RenderSystem.enableBlend();
         RenderSystem.defaultBlendFunc();
         try {
            g.blit(STRIPS[kind][large ? 1 : 0], x, y, size, size, 0.0F, frame * px, px, px, px, px * FRAMES);
            g.flush();
         } finally {
            RenderSystem.disableBlend();
         }
         return;
      }
      Item item = kind == 1 ? ModItems.INSTANCE.getARCEUS_WISH() : null;
      if (item != null) {
         PoseStack pose = g.pose();
         pose.pushPose();
         try {
            pose.translate(x, y, 0.0);
            pose.scale(size / 16.0F, size / 16.0F, 1.0F);
            g.renderItem(new ItemStack(item), 0, 0);
            g.flush();
         } finally {
            pose.popPose();
         }
      }
   }
}
