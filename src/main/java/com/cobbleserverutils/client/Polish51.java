package com.cobbleserverutils.client;
import net.minecraft.*;

/** Shared UI motion/header; Alpha52 uses generated, lightly pixel-styled transparent emblems. */
public final class Polish51 {
 private Polish51(){}
 static void stroke(net.minecraft.client.gui.GuiGraphics g,double x,double y,double a,double b,int c){
  int steps=Math.max(1,(int)Math.ceil(Math.max(Math.abs(a-x),Math.abs(b-y))*1.5));
  for(int i=0;i<=steps;i++){double t=i/(double)steps;int px=(int)Math.round(x+(a-x)*t),py=(int)Math.round(y+(b-y)*t);g.fill(px,py,px+1,py+1,c);}
 }
 static void path(net.minecraft.client.gui.GuiGraphics g,int c,double...p){for(int i=2;i<p.length;i+=2)stroke(g,p[i-2],p[i-1],p[i],p[i+1],c);}
 static void ring(net.minecraft.client.gui.GuiGraphics g,double cx,double cy,double r,int c){double px=cx+r,py=cy;for(int i=1;i<=48;i++){double a=i*Math.PI/24,x=cx+Math.cos(a)*r,y=cy+Math.sin(a)*r;stroke(g,px,py,x,y,c);px=x;py=y;}}
 static void gem(net.minecraft.client.gui.GuiGraphics g,int x,int y,int c){
  for(int row=0;row<24;row++){int half=row<9?row*7/9:(24-row)*7/15;WishHud30.rect(g,x+12-half,y+row,half*2+1,1,row<9?c:0xff466b80);}
  path(g,0xffe6f5ed,x+12,y,x+19,y+9,x+12,y+24,x+5,y+9,x+12,y);path(g,0xff9fe8eb,x+5,y+9,x+19,y+9,x+12,y+24,x+12,y);
 }
 public static void emblem(net.minecraft.client.gui.GuiGraphics g,int type,int x,int y,int size,int color){
  String[] names={"wish","shop","quests","editor","global","epic","ultra","legendary","rankings"};
  CelestialSkin31.texture(g,(type==8?"icon58_":"icon52_")+names[Math.max(0,Math.min(8,type))],x,y,size,size,1,0xffffff,0);
 }

 static void wallet(net.minecraft.client.gui.GuiGraphics g,int x,String label,long value,int type,int accent){
  WishHud30.rect(g,x,7,114,30,0xc3122431);WishHud30.rect(g,x,12,1,20,accent);
  if(type==0)com.cobbleserverutils.economy.WishstoneArt17.icon(g,x+6,12,1);
  else WishHud30.icon(g,type==1?com.cobbleserverutils.economy.Economy67.WISHLIGHT:com.cobbleserverutils.economy.Economy67.WISHPRISM,x+6,12);
  String amount=Long.toString(value);if(amount.length()>12)amount=amount.substring(0,9)+"...";
  WishHud30.text(g,label,x+27,10,0xff93b2c3);WishHud30.text(g,amount,x+27,24,0xffeff3e9);
 }
 public static void header(net.minecraft.client.gui.GuiGraphics g,long stone,long light,long prism){
  g.fillGradient(0,0,960,44,0xf01b3040,0xf00a1724);WishHud30.line(g,0,43,960,0xff496575);
  emblem(g,0,15,6,31,0xff9be0e6);WishHud30.text(g,"COBBLEGACHA",54,11,0xffe9d9a5);WishHud30.text(g,"WISH COLLECTION",54,26,0xff8db1c7);
  wallet(g,488,"Wishstone",stone,0,0xffadaceb);wallet(g,610,"Wishlight",light,1,0xff8cdde5);wallet(g,732,"Wishprism",prism,2,0xffd2b1f1);
 }
 static void history(Object owner,net.minecraft.client.gui.GuiGraphics g,int mx,int my){
  int x=ProgressClient28.metric(owner,"pl")+20,y=ProgressClient28.metric(owner,"pt");
  int[] colors={0xffdccc98,0xff9ed8e5,0xffecc36c,0xffc3a3f2,0xff92dfb0};
  for(int i=0;i<5;i++){int bx=x+i*96;boolean on=ProgressClient28.KEYS[i].equals(ProgressClient28.filter),hover=mx>=bx&&mx<bx+92&&my>=y+48&&my<y+70;
   CelestialSkin31.button(g,bx,y+48,92,22,ProgressClient28.name(ProgressClient28.KEYS[i]),colors[i],true,hover);
   if(on){WishHud30.line(g,bx+10,y+68,72,colors[i]);float phase=(float)((CelestialSkin31.clock()*.22)%1);CelestialSkin31.texture(g,"spark_01",bx+8+phase*56,y+62,20,10,.45f,colors[i],0);}
  }
  CelestialSkin31.button(g,x,y+313,44,20,"<",0xff9dd3df,true,mx>=x&&mx<x+44&&my>=y+313&&my<y+333);
  CelestialSkin31.button(g,x+436,y+313,44,20,">",0xff9dd3df,true,mx>=x+436&&mx<x+480&&my>=y+313&&my<y+333);
 }
}
