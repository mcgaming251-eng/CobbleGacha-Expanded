package com.cobbleserverutils.client;
import net.minecraft.*;
import java.util.*;

/** Separate cosmic-results screen. Reads granted rewards only; never renders legacy tabs. */
public final class CosmicResults51 {
 private CosmicResults51(){}
 public static boolean active(Object owner){
  if(!UiStyle36.modern()||!"REVEAL".equals(String.valueOf(WishHud30.get(owner,"phase")))||PackClient46.selected(owner))return false;
  var scenes=(Map<?,?>)WishHud30.get(AstralPull65.class,"SCENES");Object scene=scenes.get(owner);
  return scene==null||((Number)WishHud30.get(scene,"arrival")).longValue()!=0;
 }
 public static int[] bounds(int count,int index){
  int cols=Math.min(5,Math.max(1,count)),rows=Math.max(1,(count+4)/5),w=rows>1?132:176,h=rows>1?189:252,gap=18,left=(960-cols*w-(cols-1)*gap)/2;
  return new int[]{left+(index%5)*(w+gap),rows>1?64+(index/5)*201:112,w,h};
 }
 static void background(net.minecraft.client.gui.GuiGraphics g,double t){
  g.fillGradient(0,0,960,540,0xff080f24,0xff17384b);
  // Quiet curved stardust trails, independent of banner/menu artwork.
  for(int band=0;band<3;band++)for(int i=0;i<80;i++){double x=i*13,y=330+band*27+Math.sin(i*.037+band*.6)*54;int c=((18-band*4)<<24)|0x85d7e5;WishHud30.rect(g,(int)x,(int)y,13,2,c);}
  for(int i=0;i<46;i++){int x=19+(i*173)%924,y=18+(i*79)%481;int a=(int)(25+18*(1+Math.sin(t*.55+i)));WishHud30.rect(g,x,y,i%9==0?2:1,1,(a<<24)|0xc0e8f1);}
  g.fillGradient(0,440,960,540,0x0007111e,0xff07111e);
 }
 public static boolean render(Object owner,net.minecraft.client.gui.GuiGraphics g,int mx,int my){
  if(!active(owner))return false;var s=PackReveal46.session(owner);net.minecraft.client.gui.screens.Screen screen=(net.minecraft.client.gui.screens.Screen)owner;var l=WishHud30.Layout.of(screen.width,screen.height);s.scale=l.scale();s.ox=l.x();s.oy=l.y();
  g.fill(0,0,screen.width,screen.height,0xff080f24);var p=g.pose();p.pushPose();
  try{p.translate(s.ox,s.oy,0);p.scale((float)s.scale,(float)s.scale,1);long now=System.nanoTime();background(g,now/1e9);
   Gallery32.pullLabel(g,"WISH DISCOVERIES",480,20,0xffefdfac);g.drawCenteredString(WishHud30.font(),s.cards.size()+" REWARDS / COSMIC CAPTURE",480,40,0xff98c1d4);
   s.page=Math.min(s.page,(s.cards.size()-1)/10);int first=s.page*10,shown=Math.min(10,s.cards.size()-first);
   for(int i=0;i<shown;i++)PackReveal46.drawCard(g,owner,s.cards.get(first+i),bounds(shown,i),first+i,now);
   int done=(int)s.cards.stream().filter(c->c.start!=0&&PackReveal46.progress(c,now)>=1).count();boolean complete=PackReveal46.complete(s,now);
   g.drawCenteredString(WishHud30.font(),done+" / "+s.cards.size()+" REVEALED",480,474,0xffb4d3df);
   int x=(int)((mx-s.ox)/s.scale),y=(int)((my-s.oy)/s.scale);
   if(s.cards.size()>10){CelestialSkin31.button(g,70,492,92,30,"PREVIOUS",0xff96c8d8,s.page>0,x>=70&&x<162&&y>=492&&y<522);CelestialSkin31.button(g,798,492,92,30,"NEXT",0xff96c8d8,first+shown<s.cards.size(),x>=798&&x<890&&y>=492&&y<522);}
   CelestialSkin31.button(g,350,492,260,30,complete?"CONTINUE":"REVEAL ALL",0xffd8c28f,true,x>=350&&x<610&&y>=492&&y<522);
  }finally{g.flush();p.popPose();}return true;
 }
 public static boolean click(Object owner,double px,double py,int button){
  if(!active(owner))return false;var s=PackReveal46.session(owner);if(button!=0||s.scale<=0)return true;double x=(px-s.ox)/s.scale,y=(py-s.oy)/s.scale;long now=System.nanoTime();
  if(s.cards.size()>10&&y>=492&&y<522&&((x>=70&&x<162)||(x>=798&&x<890))){s.page=Math.max(0,Math.min((s.cards.size()-1)/10,s.page+(x<162?-1:1)));return true;}
  if(x>=350&&x<610&&y>=492&&y<522){
   if(PackReveal46.complete(s,now)){Object phase=WishHud30.get(owner,"phase");@SuppressWarnings({"unchecked","rawtypes"})Object idle=Enum.valueOf((Class)phase.getClass(),"IDLE");WishHud30.set(owner,"phase",idle);PackOpening45.phase(owner,"IDLE");WishHud30.invoke(RevealExperience63.class,"finish",true);PackReveal46.SESSIONS.remove(owner);}
   else{int delay=0;for(var c:s.cards)if(c.start==0)c.start=now+delay++*65_000_000L;WishAudio63.flip();}
  }else for(int i=s.page*10;i<Math.min(s.cards.size(),s.page*10+10);i++){int[] b=bounds(Math.min(10,s.cards.size()-s.page*10),i%10);if(x>=b[0]&&x<b[0]+b[2]&&y>=b[1]&&y<b[1]+b[3]){var c=s.cards.get(i);if(c.start==0){c.start=now;WishAudio63.flip();}break;}}
  return true;
 }
}
