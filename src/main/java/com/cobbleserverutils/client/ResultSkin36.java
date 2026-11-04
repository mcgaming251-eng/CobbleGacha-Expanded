package com.cobbleserverutils.client;

import net.minecraft.*;
import java.util.List;

/** Underlay for the existing reward cards. Cards and reveal timing remain original. */
public final class ResultSkin36 {
 private ResultSkin36(){}
 public static void header(Object owner,net.minecraft.client.gui.GuiGraphics g){
  if(!UiStyle36.modern()||!WishHud30.get(owner,"phase").toString().equals("REVEAL"))return;
  int pl=(Integer)WishHud30.invoke(owner,"pl"),pt=(Integer)WishHud30.invoke(owner,"pt");
  int x=pl+4,y=pt+3,w=512,h=36;
  g.fillGradient(x,y,x+w,y+h,0xf01d3443,0xea0c1b29);
  g.fill(x,y,x+w,y+2,0xffd6c38a);g.fill(x,y+h-1,x+w,y+h,0xff7198a5);
  g.fill(x+8,y+7,x+29,y+8,0xffd6c38a);g.fill(x+w-29,y+7,x+w-8,y+8,0xffd6c38a);
  var font=net.minecraft.client.Minecraft.getInstance().font;
  g.drawCenteredString(font,"WISH RESULTS",pl+260,y+7,0xfff1dfb3);
  Object rewards=WishHud30.get(owner,"revealResults");int count=rewards instanceof List<?> list?list.size():0;
  if(count>0)g.drawCenteredString(font,count+" REWARDS",pl+260,y+20,0xffa6cbd5);
 }
 public static void backdrop(net.minecraft.client.gui.GuiGraphics g,int pl,int pt){
  if(!UiStyle36.modern())return;
  int x=pl+4,y=pt+42,w=512,h=324;
  CelestialSkin31.texture(g,"observatory",x,y,w,h,.8f,0xffffff,0);
  g.fillGradient(x,y,x+w,y+h,0xa8081927,0xed08121f);
  g.fill(x,y,x+w,y+2,0xffd7c18a);
  g.fill(x,y+22,x+w,y+23,0x996b91a3);
  for(int i=0;i<12;i++){int sx=x+17+(i*79)%(w-34),sy=y+31+(i*67)%(h-47);g.fill(sx,sy,sx+1,sy+1,0x778bd8e7);}
  for(int dx:new int[]{x+8,x+w-20}){g.fill(dx,y+7,dx+12,y+9,0xffd9c790);g.fill(dx,y+7,dx+2,y+18,0xffd9c790);}
 }
}
