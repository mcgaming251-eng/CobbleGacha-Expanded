package com.cobbleserverutils.client;
import net.minecraft.*;

/** Presentation-only replacement for sky, flight and portal; shipped scene owns result timing. */
public final class Cosmic33 {
 static boolean transition;
 static double smooth(double p){p=Math.max(0,Math.min(1,p));return p*p*(3-2*p);}
 public record Point(double x,double y){}
 public static Point flight(double raw){double p=smooth(raw);return new Point(512-192*p+Math.sin(p*Math.PI)*46*(1-p),42+130*p-Math.sin(p*Math.PI)*24*(1-p));}
 public static Point tail(double raw,int sample){return flight(Math.max(0,Math.min(1,raw)-sample*.024));}
 static int color(int tier){return switch(tier){case 1->0x80cfef;case 2->0xc299ec;case 3->0xf3d58f;case 4->0xffd18c;default->0xadcfea;};}
 static void sprite(net.minecraft.client.gui.GuiGraphics g,String name,double cx,double cy,double w,double h,double alpha,int rgb,double angle){CelestialSkin31.texture(g,name,(float)(cx-w/2),(float)(cy-h/2),(float)w,(float)h,(float)alpha,rgb,(float)angle);}
 public static Object menuUnderlay(Object owner,String[] ignored,Object[] args){
  // Called directly by the cinematic fade. Never recursively enter the old GachaScreen renderer.
  transition=true;try{WishHud30.render(owner,(net.minecraft.client.gui.GuiGraphics)args[0],((Number)args[1]).intValue(),((Number)args[2]).intValue(),0f);}finally{transition=false;WishHud30.ui(owner).hits.clear();}return null;
 }
 public static void sky(Object gui,double t,int base,int tier){var g=(net.minecraft.client.gui.GuiGraphics)gui;double zoom=1+.025*smooth(t/7.8);sprite(g,"cosmic33",320,180,640*zoom,360*zoom,1,0xffffff,0);
  g.fillGradient(0,0,640,360,0x23040919,0x3e020916);
  if(t>=2.45){double rise=smooth((t-2.45)/.7);sprite(g,"light_01",320,172,370,270,.09*rise,color(tier),0);}
 }
 public static void quiet(Object gui,double t){} // Old abstract alignment lines intentionally removed.
 public static void particles(Object gui,double t,int tier){var g=(net.minecraft.client.gui.GuiGraphics)gui;int rgb=t<2.45?0xc8e7ff:color(tier);for(int i=0;i<12;i++){double phase=(t*.07+i*.61803398875)%1,x=58+(i*137)%525,y=260-phase*208,a=Math.sin(phase*Math.PI)*.28;double size=i%4==0?11:5;sprite(g,i%4==0?"star_04":"light_01",x,y,size,size,a,rgb,0);}}
 public static void descent(Object gui,double t,int tier,boolean ready){var g=(net.minecraft.client.gui.GuiGraphics)gui;double raw=(t-1.28)/1.10;if(raw<=0)return;double fade=1-smooth((t-2.67)/.14);if(fade<=0)return;int rgb=ready&&t>=2.45?color(tier):0xd7ecff;Point head=flight(raw);double arrived=smooth((t-2.36)/.08);
  // Sample older points on the same curve, never extrapolate a tangent beyond the head.
  for(int i=20;i>=1;i--){double past=Math.max(0,Math.min(1,raw))-i*.024;if(past<0)continue;Point q=tail(raw,i);double strength=(1-i/21d)*(1-arrived)*fade;double size=5+15*(1-i/21d);sprite(g,"light_01",q.x,q.y,size,size,.55*strength,rgb,0);if(i%4==0)sprite(g,"star_04",q.x,q.y,7,7,.65*strength,0xffffff,0);}
  double pulse=1+.05*Math.sin(t*10);sprite(g,"light_01",head.x,head.y,(48+arrived*24)*pulse,(48+arrived*24)*pulse,.85*fade,rgb,0);sprite(g,"star_04",head.x,head.y,22+18*arrived,22+18*arrived,.98*fade,0xffffff,t*.08);
 }
 public static void portal(Object gui,double t,int ignored,int tier){var g=(net.minecraft.client.gui.GuiGraphics)gui;double show=smooth((t-2.05)/.60)*(1-smooth((t-4.65)/.5));if(show<=0)return;int rgb=t<2.45?0xb4d9fa:color(tier);double size=46+135*smooth((t-2.05)/.80);
  sprite(g,"capture_ring33",320,172,size,size*.52,.35*show,rgb,t*.06);sprite(g,"capture_ring33",320,172,size*.76,size*.76,.14*show,0xdfeeff,-t*.04);
  for(int i=0;i<8;i++){double a=i*Math.PI/4-t*.5;double x=320+Math.cos(a)*size*.38,y=172+Math.sin(a)*size*.19;sprite(g,"star_04",x,y,9,9,.6*show,rgb,0);}
  double impact=smooth((t-2.82)/.13)*(1-smooth((t-3.22)/.32));if(impact>0){double expansion=1+smooth((t-2.82)/.7)*2;sprite(g,"capture_ring33",320,172,100*expansion,100*expansion,.45*impact,rgb,0);sprite(g,"light_01",320,172,160,160,.42*impact,0xffffff,0);}
 }
}
