package com.cobbleserverutils.client;

import com.mojang.blaze3d.systems.RenderSystem;
import java.util.HashMap;
import java.util.Map;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.resources.ResourceLocation;

/**
 * GPT's wish UI frames: nine-slice metal + glass rails with a glow mask tinted to an accent.
 * Draw backings and art first, then the frame, then icons, models and text.
 */
public final class WishFrames {
 public enum Family { STAGE(14), CARD(12), COMPACT(8); final int corner; Family(int corner){this.corner=corner;} }
 public static final int SILVER=0xffc9d4dc;
 private static final Map<String,ResourceLocation> TEXTURES=new HashMap<>();
 private WishFrames(){}

 private static ResourceLocation tex(String name){return TEXTURES.computeIfAbsent(name,n->ResourceLocation.fromNamespaceAndPath("cobbleserverutils","textures/gui/frames/"+n+".png"));}
 private static void color(int rgb,float alpha){RenderSystem.setShaderColor(((rgb>>16)&255)/255f,((rgb>>8)&255)/255f,(rgb&255)/255f,alpha);}

 /** Frame at full glow (selected) or dimmer glow (idle). */
 public static void frame(GuiGraphics g,Family family,int x,int y,int w,int h,int accent,boolean lit){frame(g,family,x,y,w,h,accent,lit?1f:.45f);}

 public static void frame(GuiGraphics g,Family family,int x,int y,int w,int h,int accent,float glow){
  if(w<4||h<4)return;
  String base=family.name().toLowerCase(java.util.Locale.ROOT);
  int c=Math.max(2,Math.min(family.corner,Math.min(w/2,h/2)));
  g.flush();RenderSystem.enableBlend();RenderSystem.defaultBlendFunc();
  try{
   color(0xffffff,1f);nine(g,tex(base+"-metal"),x,y,w,h,c);
   nine(g,tex(base+"-glass"),x,y,w,h,c);
   color(accent,Math.max(0,Math.min(1,glow)));nine(g,tex(base+"-glow-mask"),x,y,w,h,c);
  }finally{RenderSystem.setShaderColor(1,1,1,1);RenderSystem.disableBlend();}
 }

 private static void nine(GuiGraphics g,ResourceLocation t,int x,int y,int w,int h,int c){
  int mw=w-2*c,mh=h-2*c;
  piece(g,t,x,y,c,c,0,0,32,32);
  piece(g,t,x+c,y,mw,c,32,0,64,32);
  piece(g,t,x+w-c,y,c,c,96,0,32,32);
  piece(g,t,x,y+c,c,mh,0,32,32,64);
  piece(g,t,x+w-c,y+c,c,mh,96,32,32,64);
  piece(g,t,x,y+h-c,c,c,0,96,32,32);
  piece(g,t,x+c,y+h-c,mw,c,32,96,64,32);
  piece(g,t,x+w-c,y+h-c,c,c,96,96,32,32);
 }
 private static void piece(GuiGraphics g,ResourceLocation t,int x,int y,int w,int h,int u,int v,int uw,int vh){if(w>0&&h>0)g.blit(t,x,y,w,h,u,v,uw,vh,128,128);}

 /** Horizontal strip with 5-pixel end caps (meter track, meter fill, section divider). */
 private static void strip(GuiGraphics g,String name,int x,int y,int w,int h,int srcH,boolean left,boolean right){
  int cap=Math.max(1,Math.round(5f*h/srcH));
  ResourceLocation t=tex(name);
  int lx=x,rx=x+w;
  if(left&&w>cap){g.blit(t,x,y,cap,h,0,0,5,srcH,64,srcH);lx+=cap;}
  if(right&&w>cap*(left?2:1)){g.blit(t,x+w-cap,y,cap,h,59,0,5,srcH,64,srcH);rx-=cap;}
  if(rx>lx)g.blit(t,lx,y,rx-lx,h,5,0,54,srcH,64,srcH);
 }

 public static void divider(GuiGraphics g,int x,int y,int w,int accent,float alpha){
  if(w<12)return;
  g.flush();RenderSystem.enableBlend();RenderSystem.defaultBlendFunc();
  try{color(accent,alpha);strip(g,"section-divider",x,y,w,5,5,true,true);}finally{RenderSystem.setShaderColor(1,1,1,1);RenderSystem.disableBlend();}
 }

 public static void track(GuiGraphics g,int x,int y,int w,int h){
  g.flush();RenderSystem.enableBlend();RenderSystem.defaultBlendFunc();
  try{color(0xffffff,1f);strip(g,"meter-track",x,y,w,h,9,true,true);}finally{RenderSystem.setShaderColor(1,1,1,1);RenderSystem.disableBlend();}
 }

 /** One tinted run of the meter fill; caps only at the ends of the whole meter. */
 public static void fill(GuiGraphics g,int x,int y,int w,int h,int color,boolean leftEnd,boolean rightEnd){
  if(w<1)return;
  g.flush();RenderSystem.enableBlend();RenderSystem.defaultBlendFunc();
  try{color(color,1f);strip(g,"meter-fill",x,y,w,h,9,leftEnd,rightEnd);}finally{RenderSystem.setShaderColor(1,1,1,1);RenderSystem.disableBlend();}
 }

 /** Progress bar: GPT's liquid glass reservoir, with the liquid colour picked from the accent. */
 public static void meter(GuiGraphics g,int x,int y,int w,int h,float progress,int color){
  LiquidBar.draw(g,x,y,w,h,progress,LiquidBar.of(color));
 }
}
