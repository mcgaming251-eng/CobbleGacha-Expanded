package com.cobbleserverutils.economy;

import com.cobbleserverutils.banner.BannerEditorHooks;
import com.cobbleserverutils.banner.PokemonVariantCatalog24;
import com.cobbleserverutils.client.ResponsiveUi66;
import com.mojang.blaze3d.vertex.PoseStack;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.Map.Entry;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

public final class ShopPicker68 extends Screen implements com.cobbleserverutils.client.NeonEditor {
   private static ShopPicker68 active;
   final ShopScreen67 parent;
   final Map<String, Object> saved = new LinkedHashMap<>();
   double scale;
   int w;
   int h;
   boolean restored;
   boolean held;

   ShopPicker68(ShopScreen67 var1) {
      super(Component.literal("Select shop reward"));
      this.parent = var1;
   }

   public static void open(ShopScreen67 var0) {
      open(var0, false);
   }

   public static void openHeld(ShopScreen67 var0) {
      open(var0, true);
   }

   private static void open(ShopScreen67 var0, boolean var1) {
      ShopPicker68 var2 = new ShopPicker68(var0);
      var2.held = var1;
      String var3 = var1 ? "ITEM" : var0.editing.kind;

      try {
         for (String var5 : List.of("open", "mode", "inputTarget", "searchQuery", "searchType", "searchPage", "searchSource")) {
            var2.saved.put(var5, get(var5));
         }

         var2.saved.put("searchResults", new ArrayList((List)get("searchResults")));
         set("open", true);
         set("mode", "SEARCH_" + var3);
         set("inputTarget", "SEARCH");
         set("searchQuery", "");
         set("searchType", var3);
         set("searchSource", var3.equals("POKEMON") ? "ALL" : "ALL");
         set("searchPage", 0);
         ((List)get("searchResults")).clear();
         active = var2;
         Minecraft.getInstance().setScreen(var2);
         call("runSearch");
      } catch (Exception var6) {
         var2.restore();
         var0.state.message = "Could not open banner catalogue: " + var6.getClass().getSimpleName();
         Minecraft.getInstance().setScreen(var0);
      }
   }

   public static boolean selected(Object var0) {
      if (active == null) {
         return false;
      } else {
         ShopPicker68 var1 = active;

         try {
            Field var2 = var0.getClass().getDeclaredField("id");
            var2.setAccessible(true);
            String var3 = (String)var2.get(var0);
            if (!var3.contains(":")) {
               var3 = (!var1.held && var1.parent.editing.kind.equals("POKEMON") ? "cobblemon:" : "minecraft:") + var3;
            }

            if (var1.held) {
               var1.parent.editing.heldItem = var3;
               var1.onClose();
               return true;
            }

            if (var1.parent.editing.kind.equals("POKEMON") && PokemonVariantCatalog24.isVariant(var3)) {
               var1.parent.editing.value = PokemonVariantCatalog24.baseId(var3);
               var1.parent.editing.form = PokemonVariantCatalog24.form(var3);
            } else {
               var1.parent.editing.value = var3;
            }

            String var4 = PokemonVariantCatalog24.isVariant(var3)
               ? PokemonVariantCatalog24.display(var3)
               : var3.substring(var3.indexOf(58) + 1).replace('_', ' ');
            if (var1.parent.editing.name.isBlank()) {
               var1.parent.editing.name = var4;
            }

            if (var1.parent.editing.id.isBlank()) {
               var1.parent.editing.id = "offer_" + UUID.randomUUID().toString().substring(0, 8);
            }

            var1.onClose();
         } catch (Exception var5) {
            var1.parent.state.message = "Selection failed";
            var1.onClose();
         }

         return true;
      }
   }

   protected void init() {
      ResponsiveUi66.Viewport var1 = ResponsiveUi66.fit(this.width, this.height, 820, 580);
      this.scale = var1.scale();
      this.w = var1.width();
      this.h = var1.height();
   }

   public void renderBackground(GuiGraphics var1, int var2, int var3, float var4) {
   }

   public boolean isPauseScreen() {
      return false;
   }

   public void render(GuiGraphics var1, int var2, int var3, float var4) {
      com.cobbleserverutils.client.NeonSkin.backdrop(var1, this.width, this.height);
      PoseStack var5 = var1.pose();
      var5.pushPose();
      var5.scale((float)this.scale, (float)this.scale, 1.0F);

      try {
         call("init", var1);
         call("renderSearch", var1, this.w, this.h);
         var1.flush();
      } catch (Exception var10) {
         this.parent.state.message = "Catalogue rendering failed";
         this.onClose();
      } finally {
         var5.popPose();
      }
   }

   public boolean mouseClicked(double var1, double var3, int var5) {
      if (var5 != 0) {
         return true;
      } else {
         try {
            call("handleSearchClick", var1 / this.scale, var3 / this.scale, this.w, this.h);
            com.cobbleserverutils.client.NeonSkin.clicked();
            if (active == this && !String.valueOf(get("mode")).startsWith("SEARCH_")) {
               this.onClose();
            }
         } catch (Exception var7) {
            this.onClose();
         }

         return true;
      }
   }

   public boolean charTyped(char var1, int var2) {
      return BannerEditorHooks.handleCharTyped(var1, var2);
   }

   public boolean keyPressed(int var1, int var2, int var3) {
      if (var1 == 256) {
         this.onClose();
         return true;
      } else {
         return BannerEditorHooks.handleKeyPressed(var1, var2, var3);
      }
   }

   public void onClose() {
      this.restore();
      Minecraft.getInstance().setScreen(this.parent);
   }

   public void removed() {
      this.restore();
   }

   private void restore() {
      if (!this.restored) {
         this.restored = true;
         if (active == this) {
            active = null;
         }

         try {
            for (Entry var2 : this.saved.entrySet()) {
               if (((String)var2.getKey()).equals("searchResults")) {
                  List var3 = (List)get("searchResults");
                  var3.clear();
                  var3.addAll((List)var2.getValue());
               } else {
                  set((String)var2.getKey(), var2.getValue());
               }
            }
         } catch (Exception var4) {
            throw new IllegalStateException("Cannot restore banner editor", var4);
         }
      }
   }

   static Object get(String var0) throws Exception {
      Field var1 = BannerEditorHooks.class.getDeclaredField(var0);
      var1.setAccessible(true);
      return var1.get(null);
   }

   static void set(String var0, Object var1) throws Exception {
      Field var2 = BannerEditorHooks.class.getDeclaredField(var0);
      var2.setAccessible(true);
      var2.set(null, var1);
   }

   static Object call(String var0, Object... var1) throws Exception {
      for (Method var5 : BannerEditorHooks.class.getDeclaredMethods()) {
         if (var5.getName().equals(var0) && var5.getParameterCount() == var1.length) {
            var5.setAccessible(true);
            return var5.invoke(null, var1);
         }
      }

      throw new NoSuchMethodException(var0);
   }
}
