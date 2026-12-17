package com.cobbleserverutils.client;
import net.minecraft.*;
import java.util.*;
import static com.cobbleserverutils.client.PackOpening45.*;
/** Foil pack adapter and shared stage helpers. */
public final class PackScene46 {
 public static int[] rarities(Object owner,int count){int[] tiers=new int[Math.max(1,Math.min(5,count))];if(owner==null){for(int i=0;i<tiers.length;i++)tiers[i]=i%5;return tiers;}
  Object result=WishHud30.get(owner,"revealResults");if(result instanceof List<?> list)for(int i=0;i<Math.min(tiers.length,list.size());i++)tiers[i]=((Enum<?>)WishHud30.invoke(list.get(i),"getFirst")).ordinal();return tiers;
 }
 public static void background(net.minecraft.client.gui.GuiGraphics g,double t,int rgb){
  g.fillGradient(0,0,640,360,0xff050d1b,0xff142a3e);
  sprite(g,"light_01",320,180,430,300,.16,rgb,0);sprite(g,"capture_ring33",320,250,360,95,.15,rgb,0);
  for(int i=0;i<36;i++){double phase=(t*.035+i*.6180339887)%1,x=35+(i*131)%570,y=295-phase*260;double size=i%7==0?8:3;sprite(g,i%7==0?"star_04":"light_01",x,y,size,size,Math.sin(phase*Math.PI)*.3,rgb,0);}
 }
 static void card(net.minecraft.client.gui.GuiGraphics g,double cx,double cy,int w,int h,double angle,int rgb,double alpha){if(alpha<=0)return;sprite(g,PackClient46.cardTexture(rgb),cx,cy,w,h,alpha,0xffffff,angle);}
}


