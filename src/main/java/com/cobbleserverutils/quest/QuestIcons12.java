package com.cobbleserverutils.quest;

import com.cobbleserverutils.client.NeonSkin;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.resources.ResourceLocation;

/** One picture for each kind of quest: textures/quests/(name).png. */
public final class QuestIcons12 {
   private static final Map<String, ResourceLocation> PICTURES = new HashMap<>();
   private static Object resources;

   private QuestIcons12() {}

   public static void draw(GuiGraphics g, String key, int x, int y, int scale) { at(g, key, x, y, 14 * scale); }

   public static void at(GuiGraphics g, String key, int x, int y, int size) {
      Object now = Minecraft.getInstance().getResourceManager();
      if (now != resources) {
         resources = now;
         PICTURES.clear();
      }
      NeonSkin.picture(g, PICTURES.computeIfAbsent(key, QuestIcons12::find), x, y, size);
   }

   private static ResourceLocation find(String key) {
      var texture = texture(key);
      return Minecraft.getInstance().getResourceManager().getResource(texture).isPresent() ? texture : texture("COLLECTION");
   }

   private static ResourceLocation texture(String key) {
      return ResourceLocation.fromNamespaceAndPath("cobblegacha_astral", "textures/quests/" + key.toLowerCase(Locale.ROOT) + ".png");
   }
}
