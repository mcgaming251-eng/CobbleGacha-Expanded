package com.cobbleserverutils.client;
import net.minecraft.*;
import java.util.*;
import static com.cobbleserverutils.client.PackOpening45.*;
/** Material and card palette pass for the existing pack choreography. */
public final class PackScene46 {
 public static int[] rarities(Object owner,int count){int[] tiers=new int[Math.max(1,Math.min(5,count))];if(owner==null){for(int i=0;i<tiers.length;i++)tiers[i]=i%5;return tiers;}
  Object result=WishHud30.get(owner,"revealResults");if(result instanceof List<?> list)for(int i=0;i<Math.min(tiers.length,list.size());i++)tiers[i]=((Enum<?>)WishHud30.invoke(list.get(i),"getFirst")).ordinal();return tiers;
 }
 public static void background(net.minecraft.client.gui.GuiGraphics g,double t,int rgb){
  g.fillGradient(0,0,640,360,0xff050d1b,0xff142a3e);
  sprite(g,"light_01",320,180,430,300,.16,rgb,0);sprite(g,"capture_ring33",320,250,360,95,.15,rgb,0);
  for(int i=0;i<36;i++){double phase=(t*.035+i*.6180339887)%1,x=35+(i*131)%570,y=295-phase*260;double size=i%7==0?8:3;sprite(g,i%7==0?"star_04":"light_01",x,y,size,size,Math.sin(phase*Math.PI)*.3,rgb,0);}
 }
 public static void render(net.minecraft.client.gui.GuiGraphics g,double t,int tier,boolean ready,int count,Object owner){
  int v=variant(tier),rgb=color(v),tint=ready&&t>=2.45?rgb:0x99b5d1;int[] rarities=rarities(owner,count);
  background(g,t,tint);double pressure=PackBurst49.pressure(t,ready),open=PackBurst49.release(t,ready),swell=PackBurst49.swell(t,ready);
  double enter=ease((t-.4)/.6),fall=ready?ease((t-3.65)/.85):0,out=1-ease((t-(duration(tier)-.48))/.36);
  double shake=Math.sin(t*61)*pressure*2.7,packScale=enter*(1-.22*fall),cx=320+shake,cy=174+(1-enter)*45+fall*30;
  double angle=Math.sin(t*1.5)*.022+Math.sin(t*44)*pressure*.035+fall*.28;
  double pw=116*packScale*(1+swell),bodyH=156*packScale*(1-swell*.32),mouth=cy+9*packScale-bodyH/2;
  // Pressure visibly builds inside the foil before the seam lets go.
  if(pressure>0){
   sprite(g,"light_01",cx,mouth+25,80+pressure*80,100+pressure*55,pressure*.32,tint,0);
   for(int i=0;i<12;i++){double p=(t*.9+i*.173)%1,a=i*Math.PI/6,r=85*(1-p);sprite(g,"star_04",320+Math.cos(a)*r,157+Math.sin(a)*r*.6,3+pressure*3,3+pressure*3,pressure*Math.sin(p*Math.PI)*.5,tint,a);}
  }
  if(ready&&t>=3.28){
   double glow=PackBurst49.glow(t);sprite(g,"light_01",320,114,130+open*210,90+open*200,glow*.7,rgb,0);
   double shock=ease((t-3.24)/.65);sprite(g,"capture_ring33",320,135,40+shock*430,22+shock*235,Math.sin(shock*Math.PI)*.55,rgb,0);
   int n=22+v*10;for(int i=0;i<n;i++){double delay=(i%5)*.018,p=PackBurst49.clamp((t-3.28-delay)/1.13),a=i*2.399963+(v==1?t*.9:0),r=30+p*(145+v*15);
    sprite(g,i%3==0?"star_04":"spark_01",320+Math.cos(a)*r,130+Math.sin(a)*r*.58,5+8*(1-p),5+8*(1-p),Math.sin(p*Math.PI)*.7,rgb,a);
   }
   // Small foil strips fly away from the seam, then fade below the title.
   double p=PackBurst49.clamp((t-3.29)/.92);for(int i=0;i<8;i++){double side=i%2==0?-1:1,x=320+side*(45+p*(70+(i%4)*12)),y=117-p*(18+i%3*11)+p*p*78;
    sprite(g,"pack46_"+v+"_seal",x,y,7,3,(1-p)*.8,0xffffff,side*p*(2+i*.2));}
  }
  if(fall<1){
   // The deck stays completely hidden until the seal has finished moving away.
   double alpha=1-fall;
   String material="pack46_"+(ready&&t>=2.45?v:4)+"_body";double split=ready?ease((t-3.25)/.5):0;
   if(split>0){for(int side:new int[]{-1,1})PackFoil49.half(g,material,cx+side*(pw/4+split*42),cy+9*packScale+split*12,pw/2,bodyH,alpha,angle+side*split*.32,side>0);}
   else sprite(g,material,cx,cy+9*packScale,pw,bodyH,alpha,0xffffff,angle);
   Lid motion=lid(v,open);double seamDistance=bodyH/2+9*packScale;double sealX=cx+Math.sin(angle)*seamDistance,sealY=cy+9*packScale-Math.cos(angle)*seamDistance;sprite(g,"pack46_"+(ready&&t>=2.45?v:4)+"_seal",sealX+motion.x(),Math.max(87,sealY+motion.y()),pw,18*packScale,alpha*(1-open),0xffffff,angle+Math.max(-.6,Math.min(.6,motion.angle())));
   if(pressure>0){sprite(g,"spark_01",cx,mouth,pw*.94,4+pressure*8,pressure*.85,tint,0);for(int side:new int[]{-1,1})sprite(g,"light_01",cx+side*pw*.47,cy,5+pressure*7,80*packScale,pressure*.45,tint,angle);}
  }
  // The released cards spring free, briefly scatter, then gather into the reveal deck.
  if(ready&&t>=3.28)for(int i=Math.min(5,Math.max(1,count))-1;i>=0;i--){var pose=PackBurst49.card(t,v,i,count);card(g,pose.x(),pose.y(),73,105,pose.angle(),PackClient46.rarityColor(rarities[i]),pose.alpha()*out);}
  label(g,!ready?"AWAITING YOUR REWARDS":t<2.75?"THE SEAL IS STRAINING":t<3.2?"CONTAINMENT BREAK":v==0?"AZURE / SEAL BREAK":v==1?"VIOLET / ORBIT UNBOUND":v==2?"GOLD / RADIANT BLOOM":"CRIMSON / NOVA BREAK",31,0xff000000|tint);
  label(g,!ready||t<1.2?"A NEW DISCOVERY AWAITS":t<3.28?"SOMETHING IS PUSHING THROUGH":t<4.7?"YOUR REWARDS BREAK FREE":"YOUR REWARDS ARE READY",291,0xffd4e4ef);
  if(count>1)label(g,count+" REWARDS",306,0xff91adbf);
 }

 static void card(net.minecraft.client.gui.GuiGraphics g,double cx,double cy,int w,int h,double angle,int rgb,double alpha){if(alpha<=0)return;sprite(g,PackClient46.cardTexture(rgb),cx,cy,w,h,alpha,0xffffff,angle);}
}
