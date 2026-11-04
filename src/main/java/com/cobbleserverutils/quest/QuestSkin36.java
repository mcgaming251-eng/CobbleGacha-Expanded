package com.cobbleserverutils.quest;

import com.cobbleserverutils.client.CelestialSkin31;
import com.cobbleserverutils.client.UiStyle36;
import net.minecraft.*;

/** Draw-only replacements for the player quest board; editor controls stay untouched. */
public final class QuestSkin36 {
 private QuestSkin36(){}
 public static void panel(net.minecraft.client.gui.GuiGraphics g,int x,int y,int w,int h,String title){
  if(!UiStyle36.modern()){
   g.fill(x,y,x+w,y+h,0xff60758e);g.fillGradient(x+2,y+2,x+w-2,y+h-2,0xff17283d,0xff0e1929);g.fill(x+2,y+2,x+w-2,y+42,0xff294563);
   g.drawCenteredString(net.minecraft.client.Minecraft.getInstance().font,title,x+w/2,y+15,0xffffdfa1);return;
  }
  CelestialSkin31.texture(g,"observatory",x,y,w,h,.78f,0xffffff,0);
  g.fillGradient(x,y,x+w,y+h,0xaa102333,0xed091723);
  g.fill(x,y,x+w,y+2,0xffd5c18b);g.fill(x,y+43,x+w,y+44,0xff668d99);
  g.fill(x,y,x+2,y+h,0xff728b94);g.fill(x+w-2,y,x+w,y+h,0xff728b94);g.fill(x,y+h-2,x+w,y+h,0xff728b94);
  for(int i=0;i<14;i++){int sx=x+22+(i*113)%(Math.max(24,w-44)),sy=y+75+(i*79)%(Math.max(24,h-120));g.fill(sx,sy,sx+2,sy+2,0x508dd4dc);}
  int c=0xffdac78e;
  corner(g,x+8,y+8,1,1,c);corner(g,x+w-8,y+8,-1,1,c);
  corner(g,x+8,y+h-8,1,-1,c);corner(g,x+w-8,y+h-8,-1,-1,c);
  g.drawCenteredString(net.minecraft.client.Minecraft.getInstance().font,title,x+w/2,y+15,0xfff0dcac);
 }
 private static void corner(net.minecraft.client.gui.GuiGraphics g,int x,int y,int horizontal,int vertical,int color){
  int left=horizontal>0?x:x-12,top=vertical>0?y:y-12;
  g.fill(left,vertical>0?y:y-2,left+12,vertical>0?y+2:y,color);
  g.fill(horizontal>0?x:x-2,top,horizontal>0?x+2:x,top+12,color);
 }
 public static void rowPanel(net.minecraft.client.gui.GuiGraphics g,int x,int y,int w,int h,int accent){
  if(!UiStyle36.modern()){g.fill(x,y,x+w,y+h,0xff344961);g.fillGradient(x+1,y+1,x+w-1,y+h-1,0xff14263a,0xff0c192a);g.fill(x+1,y+1,x+w-1,y+3,accent);return;}
  g.fillGradient(x,y,x+w,y+h,0xe51d3b46,0xee0d2030);
  g.fill(x,y,x+w,y+2,accent);g.fill(x,y+2,x+2,y+h-2,accent);
  g.fill(x+8,y+h-1,x+w-8,y+h,0x9968909d);
  if(h>60){g.fill(x+26,y+h-10,x+w-26,y+h-9,0x554f8290);for(int i=0;i<5;i++){int sx=x+35+i*(w-70)/4;g.fill(sx,y+h-15,sx+2,y+h-13,0x779cdbdc);}}
 }
}
