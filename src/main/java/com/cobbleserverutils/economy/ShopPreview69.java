package com.cobbleserverutils.economy;

import com.cobbleserverutils.banner.PreviewCompatHooks;
import com.cobbleserverutils.compat.FittedPokemonPreview;
import com.cobbleserverutils.compat.PokemonPreviewCompat;
import com.mojang.blaze3d.vertex.PoseStack;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ItemLike;

public final class ShopPreview69 {
   private final Map<String, ShopPreview69.Preview> cache = new LinkedHashMap<>();
   private final Map<String, Long> retries = new HashMap<>();
   private boolean logged;

   public void clear() {
      this.cache.clear();
      this.retries.clear();
   }

   public int[] stats(ShopModel67.Offer var1) {
      return var1.previewStats;
   }

   private ShopPreview69.Preview preview(ShopModel67.Offer var1) {
      String var2 = var1.kind + "|" + var1.value + "|" + var1.form + "|" + var1.shiny;
      ShopPreview69.Preview var3 = this.cache.get(var2);
      if (var3 != null) {
         return var3;
      } else if (System.currentTimeMillis() < this.retries.getOrDefault(var2, 0L)) {
         return null;
      } else {
         try {
            Object var4;
            if (var1.kind.equals("POKEMON")) {
               var4 = PreviewCompatHooks.createPokemonStack(var1.value, var1.form);
               if (var4 == null) {
                  throw new IllegalStateException("Species preview data unavailable for " + var1.value);
               }

               if (var1.shiny) {
                  String var5 = var1.value.substring(var1.value.indexOf(58) + 1).replace("_", "").replace("-", "");
                  Class var6 = Class.forName("com.cobblemon.mod.common.api.pokemon.PokemonSpecies");
                  Object var7 = var6.getMethod("getByIdentifier", ResourceLocation.class).invoke(null, ResourceLocation.parse(var1.value));
                  if (var7 == null) {
                     var7 = var6.getMethod("getByName", String.class).invoke(null, var5);
                  }

                  HashSet var8 = new HashSet();
                  var8.add("shiny");
                  String var9 = var1.form.toLowerCase(Locale.ROOT);

                  var9 = switch (var9) {
                     case "alola", "alolan" -> "alolan";
                     case "galar", "galarian" -> "galarian";
                     case "hisui", "hisuian" -> "hisuian";
                     case "paldea", "paldean" -> "paldean";
                     case "normal", "standard", "default", "none" -> "";
                     default -> var9;
                  };
                  if (!var9.isBlank()) {
                     var8.add(var9);
                  }

                  var4 = Class.forName("com.cobblemon.mod.common.item.PokemonItem")
                     .getMethod("from", var7.getClass(), String[].class)
                     .invoke(null, var7, var8.toArray(String[]::new));
                  PokemonPreviewCompat.register(var4, PokemonPreviewCompat.createRenderable(var7, var8));
               }
            } else {
               var4 = new ItemStack((ItemLike)BuiltInRegistries.ITEM.get(ResourceLocation.parse(var1.value)));
            }

            ShopPreview69.Preview var13 = new ShopPreview69.Preview(var1.kind.equals("POKEMON"), var4);
            if (this.cache.size() > 80) {
               this.cache.clear();
            }

            this.cache.put(var2, var13);
            return var13;
         } catch (Throwable var12) {
            this.retries.put(var2, System.currentTimeMillis() + 2000L);
            if (!this.logged) {
               this.logged = true;
               System.err.println("[CobbleGacha] Shop preview creation failed for " + var1.value);
               var12.printStackTrace();
            }

            return null;
         }
      }
   }

   /** The offer as an item stack, or null until it can be made. */
   public Object stack(ShopModel67.Offer offer) {
      ShopPreview69.Preview preview = this.preview(offer);
      return preview == null ? null : preview.stack();
   }

   public void draw(GuiGraphics var1, ShopModel67.Offer var2, int var3, int var4, int var5, int var6) {
      draw(var1, var2, var3, var4, var5, var6, true);
   }

   /** Without the backdrop the reward stands on whatever the page drew behind it. */
   public void draw(GuiGraphics var1, ShopModel67.Offer var2, int var3, int var4, int var5, int var6, boolean backdrop) {
      ShopPreview69.Preview var7 = this.preview(var2);
      if (var7 == null) {
         if (backdrop) var1.fillGradient(var3, var4, var3 + var5, var4 + var6, -15259587, -15853527);
         var1.drawCenteredString(Minecraft.getInstance().font, "Preview unavailable", var3 + var5 / 2, var4 + var6 / 2, -5719086);
      } else {
         if (var7.pokemon()) {
            FittedPokemonPreview.windowBackground(var1, var3, var4, var3 + var5, var4 + var6, backdrop ? -15721685 : 0, backdrop ? -16183525 : 0, var7);
            if (!FittedPokemonPreview.draw(var1, var7, var3 + var5 / 2, var4 + var6 / 2, Math.min(var5, var6), System.currentTimeMillis(), 0)) {
               var1.drawCenteredString(Minecraft.getInstance().font, "Preview unavailable", var3 + var5 / 2, var4 + var6 / 2, -5719086);
            }
         } else {
            if (backdrop) var1.fillGradient(var3, var4, var3 + var5, var4 + var6, -15259587, -15853527);
            // Companion tokens and spawn eggs show who they summon.
            if (com.cobbleserverutils.client.RewardModelPreview.drawCompanion(var1, (ItemStack)var7.stack(), var3, var4, var5, var6, null, 0)) return;
            float var8 = Math.min(var5, var6) * 0.65F / 16.0F;
            PoseStack var9 = var1.pose();
            var9.pushPose();

            try {
               var9.translate(var3 + (var5 - 16.0F * var8) / 2.0F, var4 + (var6 - 16.0F * var8) / 2.0F, 0.0);
               var9.scale(var8, var8, 1.0F);
               var1.renderItem((ItemStack)var7.stack(), 0, 0);
               var1.flush();
            } finally {
               var9.popPose();
            }
         }
      }
   }

   public record Preview(boolean pokemon, Object stack) {
   }
}
