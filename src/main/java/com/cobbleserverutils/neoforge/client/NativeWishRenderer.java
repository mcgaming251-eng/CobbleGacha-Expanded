package com.cobbleserverutils.neoforge.client;

import com.cobbleserverutils.client.WishModels;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.BlockEntityWithoutLevelRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;

/** NeoForge's way of letting wishes draw themselves. */
public final class NativeWishRenderer extends BlockEntityWithoutLevelRenderer {
    public NativeWishRenderer() { super(Minecraft.getInstance().getBlockEntityRenderDispatcher(), Minecraft.getInstance().getEntityModels()); }

    @Override
    public void renderByItem(ItemStack stack, ItemDisplayContext mode, PoseStack poses, MultiBufferSource buffers, int light, int overlay) { WishModels.render(stack, poses, buffers, light, overlay); }
}
