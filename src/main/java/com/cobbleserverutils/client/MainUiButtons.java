package com.cobbleserverutils.client;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.BufferUploader;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexFormat;
import java.util.HashMap;
import java.util.Map;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.client.renderer.texture.AbstractTexture;
import net.minecraft.resources.ResourceLocation;
import org.joml.Matrix4f;

/**
 * Textured main menu buttons with the hover light sweep from asset-handoff/main-ui-buttons
 * (source art and specs: art/main-ui-buttons). Shared by the NeoForge and Fabric builds, so it
 * must only depend on vanilla classes and other shared client classes.
 */
public final class MainUiButtons {
 /** Atlas rows, in order. */
 public enum Variant { NEUTRAL, GOLD, MINT, QUIET }
 /** Atlas columns, in order. */
 enum State { IDLE, HOVER, PRESSED, SELECTED, DISABLED }

 private static final ResourceLocation FRAMES = ResourceLocation.fromNamespaceAndPath("cobbleserverutils", "textures/gui/main_ui/buttons.png");
 private static final ResourceLocation SWEEPS = ResourceLocation.fromNamespaceAndPath("cobbleserverutils", "textures/gui/main_ui/sweeps.png");
 private static final float ATLAS_W = 1320, ATLAS_H = 256, FRAME_W = 256, STEP_X = 264, STEP_Y = 64;
 /** Visible frame height in atlas pixels; the 56th row of each cell is transparent. */
 private static final float ART_H = 55;
 /** Clipped end width (0.606 of the height): the status slits stay inside it and only the rails stretch. */
 private static final float CAP = 34;
 /** 45 degree corner cut, used to keep the sweep inside the silhouette. */
 private static final float CORNER = 14;
 private static final float SWEEP_W = 256, SWEEP_H = 12, SWEEP_ROW = 4;
 private static final float SWEEP_MS = 1650, HALF_WIDTH = .46f, TRAVEL_PAD = 1;
 private static final float SIN = (float) Math.sin(Math.toRadians(15)), COS = (float) Math.cos(Math.toRadians(15));
 private static final int INK = 0xffe5e8df, DISABLED_INK = 0xff6c7883, GOLD_INK = 0xfff4e2b4, MINT_INK = 0xffd9fbff;
 private static final Map<String, Long> HOVER_START = new HashMap<>();
 private static final Map<ResourceLocation, AbstractTexture> SMOOTHED = new HashMap<>();

 private MainUiButtons() {}

 /**
  * Picks the variant for a main menu control: the single pull is gold, the multi pull mint,
  * compact utility controls quiet, and everything else neutral (selected when highlighted).
  */
 public static void menu(GuiGraphics g, int x, int y, int w, int h, String label, boolean highlighted, boolean enabled, boolean hover) {
  Variant variant;
  boolean selected = false;
  if (label.equals("WISH x1")) variant = Variant.GOLD;
  else if (label.startsWith("WISH x")) variant = Variant.MINT;
  else if (w <= 75 && h <= 27) variant = Variant.QUIET;
  else { variant = Variant.NEUTRAL; selected = highlighted; }
  draw(g, x, y, w, h, label, variant, selected, enabled, hover);
 }

 public static void draw(GuiGraphics g, int x, int y, int w, int h, String label, Variant variant, boolean selected, boolean enabled, boolean hover) {
  boolean pressed = enabled && hover && NeonSkin.pressing();
  // A hovered selected control keeps its selected frame so the current page stays readable.
  State state = !enabled ? State.DISABLED : pressed ? State.PRESSED : selected ? State.SELECTED : hover ? State.HOVER : State.IDLE;
  float edge = Math.min(w * .32f, CAP * h / ART_H);
  g.flush();
  RenderSystem.enableBlend();
  RenderSystem.defaultBlendFunc();
  RenderSystem.setShader(() -> GameRenderer.getPositionTexShader());
  try {
   frame(g, variant, state, x, y, w, h, edge);
   float progress = sweepProgress(x, y, w, h, enabled && hover && !pressed);
   if (progress >= 0) sweep(g, sweepPalette(variant, selected), x, y, w, h, edge, progress);
  } finally {
   RenderSystem.disableBlend();
  }
  int drop = pressed ? 1 : 0;
  if (label.startsWith("WISH x")) {
   int color = !enabled ? DISABLED_INK : variant == Variant.GOLD ? GOLD_INK : MINT_INK;
   Gallery32.pullLabel(g, label, x + w / 2, y + (h - 12) / 2 + drop, color);
  } else if (!label.isEmpty()) {
   var font = Minecraft.getInstance().font;
   g.drawCenteredString(font, font.plainSubstrByWidth(label, Math.max(1, w - 12)), x + w / 2, y + (h - 8) / 2 + drop, enabled ? INK : DISABLED_INK);
  }
 }

 /** Three-slice blit: the clipped ends keep their proportions and only the centre stretches. */
 private static void frame(GuiGraphics g, Variant variant, State state, int x, int y, int w, int h, float edge) {
  bind(FRAMES);
  float u = state.ordinal() * STEP_X, v = variant.ordinal() * STEP_Y;
  Matrix4f pose = g.pose().last().pose();
  BufferBuilder buffer = Tesselator.getInstance().begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_TEX);
  quad(buffer, pose, x, y, x + edge, y + h, u, v, u + CAP, v + ART_H, ATLAS_W, ATLAS_H);
  quad(buffer, pose, x + edge, y, x + w - edge, y + h, u + CAP, v, u + FRAME_W - CAP, v + ART_H, ATLAS_W, ATLAS_H);
  quad(buffer, pose, x + w - edge, y, x + w, y + h, u + FRAME_W - CAP, v, u + FRAME_W, v + ART_H, ATLAS_W, ATLAS_H);
  BufferUploader.drawWithShader(buffer.buildOrThrow());
 }

 /**
  * Draws the gradient band 15 degrees off vertical, one row at a time, clipped to the frame's
  * octagonal silhouette so the light stays inside the button.
  */
 private static void sweep(GuiGraphics g, int palette, int x, int y, int w, int h, float edge, float progress) {
  bind(SWEEPS);
  float halfWidth = HALF_WIDTH * h, pad = TRAVEL_PAD * h;
  float centerX = x - pad + progress * (w + 2 * pad), centerY = y + h / 2f;
  float scaleX = edge / CAP, scaleY = h / ART_H;
  float v = (palette * SWEEP_ROW + SWEEP_ROW / 2f) / SWEEP_H;
  Matrix4f pose = g.pose().last().pose();
  BufferBuilder buffer = Tesselator.getInstance().begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_TEX);
  boolean any = false;
  for (int row = 0; row < h; row++) {
   float sourceRow = (row + .5f) / scaleY;
   float inset = Math.max(0, Math.max(CORNER - sourceRow, sourceRow - (ART_H - CORNER))) * scaleX;
   float left = x + inset, right = x + w - inset;
   float dy = y + row + .5f - centerY;
   float start = centerX + (-halfWidth - dy * SIN) / COS, end = centerX + (halfWidth - dy * SIN) / COS;
   float from = Math.max(start, left), to = Math.min(end, right);
   if (to <= from) continue;
   // Sample texel centres only so linear filtering never reaches past the strip ends.
   float u0 = .5f + (from - start) / (end - start) * (SWEEP_W - 1), u1 = .5f + (to - start) / (end - start) * (SWEEP_W - 1);
   quad(buffer, pose, from, y + row, to, y + row + 1, u0, v * SWEEP_H, u1, v * SWEEP_H, SWEEP_W, SWEEP_H);
   any = true;
  }
  if (any) BufferUploader.drawWithShader(buffer.buildOrThrow());
  else buffer.build();
 }

 /** Returns 0..1 while a sweep is running, or -1. One sweep plays per pointer entry. */
 private static float sweepProgress(int x, int y, int w, int h, boolean hovering) {
  String key = x + ":" + y + ":" + w + ":" + h;
  if (!hovering) { HOVER_START.remove(key); return -1; }
  long now = System.nanoTime();
  long start = HOVER_START.computeIfAbsent(key, k -> now);
  if (!CelestialSkin31.motion) return -1;
  float progress = (now - start) / 1_000_000f / SWEEP_MS;
  return progress < 1 ? progress : -1;
 }

 /** Sweep strip row: 0 neutral, 1 gold, 2 mint. Quiet uses neutral; selected neutral uses mint. */
 private static int sweepPalette(Variant variant, boolean selected) {
  return switch (variant) {
   case GOLD -> 1;
   case MINT -> 2;
   case NEUTRAL -> selected ? 2 : 0;
   case QUIET -> 0;
  };
 }

 private static void quad(BufferBuilder buffer, Matrix4f pose, float x0, float y0, float x1, float y1, float u0, float v0, float u1, float v1, float textureW, float textureH) {
  buffer.addVertex(pose, x0, y0, 0).setUv(u0 / textureW, v0 / textureH);
  buffer.addVertex(pose, x0, y1, 0).setUv(u0 / textureW, v1 / textureH);
  buffer.addVertex(pose, x1, y1, 0).setUv(u1 / textureW, v1 / textureH);
  buffer.addVertex(pose, x1, y0, 0).setUv(u1 / textureW, v0 / textureH);
 }

 /** Binds a texture with linear filtering: the art is authored at 2x and nearest sampling would alias. */
 private static void bind(ResourceLocation id) {
  AbstractTexture texture = Minecraft.getInstance().getTextureManager().getTexture(id);
  // A resource reload replaces the texture object, so smoothing is re-applied when that happens.
  if (SMOOTHED.get(id) != texture) { texture.setFilter(true, false); SMOOTHED.put(id, texture); }
  RenderSystem.setShaderTexture(0, id);
  RenderSystem.setShaderColor(1, 1, 1, 1);
 }
}
