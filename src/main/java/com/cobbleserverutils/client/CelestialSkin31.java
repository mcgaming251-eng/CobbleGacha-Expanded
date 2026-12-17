package com.cobbleserverutils.client;

import net.minecraft.*;
import com.mojang.blaze3d.systems.RenderSystem;
import org.joml.Quaternionf;
import java.util.*;

/** Asset-backed celestial skin. No gameplay state; effects are bounded and client-side. */
public final class CelestialSkin31 {
 static final String ROOT="textures/gui/celestial31/";
 static final Map<String,net.minecraft.resources.ResourceLocation> TEXTURES=new HashMap<>();
 static final Map<String,Float> HOVER=new HashMap<>();
 static boolean motion=true;
 static long pausedAt,pausedTotal;
 static double clock(){return ((motion?System.nanoTime():pausedAt)-pausedTotal)/1_000_000_000d;}
 public static void texture(net.minecraft.client.gui.GuiGraphics g,String name,float x,float y,float w,float h,float alpha,int tint,float angle){
  if(alpha<=0)return;g.flush();var p=g.pose();p.pushPose();
  try{p.translate(x+w/2,y+h/2,0);if(angle!=0)p.mulPose(new Quaternionf().rotationZ(angle));p.scale(w,h,1);p.translate(-.5f,-.5f,0);
   RenderSystem.enableBlend();RenderSystem.defaultBlendFunc();RenderSystem.setShaderColor(((tint>>16)&255)/255f,((tint>>8)&255)/255f,(tint&255)/255f,Math.max(0,Math.min(1,alpha)));
   g.blit(TEXTURES.computeIfAbsent(name,n->net.minecraft.resources.ResourceLocation.fromNamespaceAndPath("cobbleserverutils",ROOT+n+".png")),0,0,0f,0f,1,1,1,1);g.flush();
  }finally{RenderSystem.setShaderColor(1,1,1,1);RenderSystem.disableBlend();p.popPose();}
 }
 static void frame(net.minecraft.client.gui.GuiGraphics g,int x,int y,int w,int h,int color){
  if(h<=40){
   // Match the button bevel exactly; compact controls have no ornament bars.
   WishHud30.line(g,x+6,y,w-12,color);WishHud30.line(g,x+6,y+h-1,w-12,color);
   WishHud30.rect(g,x,y+6,1,h-12,color);WishHud30.rect(g,x+w-1,y+6,1,h-12,color);
   for(int i=1;i<6;i++){int inset=6-i;WishHud30.rect(g,x+inset,y+i,1,1,color);WishHud30.rect(g,x+w-1-inset,y+i,1,1,color);WishHud30.rect(g,x+inset,y+h-1-i,1,1,color);WishHud30.rect(g,x+w-1-inset,y+h-1-i,1,1,color);}
   return;
  }
  int dim=(color&0xffffff)|0x65000000;WishHud30.line(g,x+9,y,w-18,dim);WishHud30.line(g,x+9,y+h-1,w-18,dim);WishHud30.rect(g,x,y+9,1,h-18,dim);WishHud30.rect(g,x+w-1,y+9,1,h-18,dim);
  for(int i=0;i<7;i++){WishHud30.rect(g,x+7-i,y+i,1,1,color);WishHud30.rect(g,x+w-8+i,y+i,1,1,color);WishHud30.rect(g,x+i,y+h-8+i,1,1,color);WishHud30.rect(g,x+w-1-i,y+h-8+i,1,1,color);}
  WishHud30.line(g,x+10,y+3,18,color);WishHud30.line(g,x+w-28,y+h-4,18,color);
 }
 static void button(net.minecraft.client.gui.GuiGraphics g,int x,int y,int w,int h,String label,int accent,boolean enabled,boolean hover){
  String key=x+":"+y;float a=HOVER.getOrDefault(key,0f);a+=( (enabled&&hover?1:0)-a)*.22f;HOVER.put(key,a);boolean pull=label.startsWith("WISH x");
  int top=enabled?(pull?0xffece7d3:0xe5223544):0xd019222b,bottom=enabled?(pull?0xffb7b8a9:0xe50e1c29):0xd0121a22;
  // Bevel the full clickable rectangle inward, with a safe generous hit area.
  for(int i=0;i<6;i++){int inset=6-i;WishHud30.rect(g,x+inset,y+i,w-2*inset,1,top);WishHud30.rect(g,x+inset,y+h-1-i,w-2*inset,1,bottom);}g.fillGradient(x,y+6,x+w,y+h-6,top,bottom);
  if(a>.01f){int glow=((int)(a*(pull?30:45))<<24)|0xbee9eb;
   for(int row=2;row<h-2;row++){int inset=row<6?6-row:row>=h-6?row-(h-6):0;WishHud30.rect(g,x+inset+2,y+row,w-2*inset-4,1,glow);}
  }
  frame(g,x,y,w,h,enabled?(pull?0xfff0deb0:accent):0xff45535c);
  if(pull&&enabled){double phase=(clock()*.19+x*.01)%1;float shine=(float)(Math.sin(phase*Math.PI)*.28);texture(g,"spark_01",x+8+(float)phase*(w-48),y-2,40,h+4,shine,0xffffff,0);}
  if(pull)Gallery32.pullLabel(g,label,x+w/2,y+(h-12)/2,enabled?0xff172636:0xff667885);else g.drawCenteredString(WishHud30.font(),WishHud30.font().plainSubstrByWidth(label,Math.max(1,w-12)),x+w/2,y+(h-8)/2,enabled?WishHud30.INK:0xff667885);
 }
}
