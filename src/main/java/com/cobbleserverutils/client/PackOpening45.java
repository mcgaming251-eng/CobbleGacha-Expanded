package com.cobbleserverutils.client;

import net.minecraft.*;
import java.util.*;

/** Original foil-pack presentation. No rewards, RNG, payments or result transitions live here. */
public final class PackOpening45 {
 private static final Map<Object,State> STATES=new WeakHashMap<>();
 static final class State {boolean pack,audioReset;String animation="PACK";Object scene;int cues;double last=-1;final List<Object> sounds=new ArrayList<>();}
 public static int variant(int tier){return tier>=4?3:tier==3?2:tier==2?1:0;}
 public static double duration(int tier){return switch(tier){case 1->6.35;case 2->6.70;case 3->7.05;case 4->7.80;default->6.10;};}
 public static int color(int variant){return new int[]{0x71cfff,0xc5a0ff,0xffd477,0xff6d86}[Math.max(0,Math.min(3,variant))];}
 private static State state(Object screen){
  Object scene=((Map<?,?>)WishHud30.get(AstralPull65.class,"SCENES")).get(screen);State old=STATES.get(screen);
  if(old!=null&&old.scene==scene)return old;if(old!=null)stop(old);
  State s=new State();s.scene=scene;try{int index=(Integer)WishHud30.get(screen,"cobbleBannerTest$selectedBanner");var cfg=WishClient27.state.backgroundIndices.get(index);s.pack=cfg!=null&&!"COSMIC".equals(cfg.animation)&&!AstralLoom.ID.equals(cfg.animation);if(s.pack)s.animation=cfg.animation;}catch(RuntimeException ignored){}
  STATES.put(screen,s);return s;
 }
 public static void phase(Object screen,String phase){
  // The Astral Loom brings its own sounds and music, so the deck and wish cues stay silent for it.
  if(screen!=null&&AstralLoom.astral(screen)){DeckAudio48.phase(screen,"IDLE");WishAudio63.phase(screen,"IDLE");AstralLoom.phase(screen,phase);return;}
  DeckAudio48.phase(screen,phase);if(screen==null){WishAudio63.phase(null,phase);return;}State s=state(screen);if(!s.pack){WishAudio63.phase(screen,phase);return;}
  if(!s.audioReset){WishAudio63.phase(screen,"IDLE");s.audioReset=true;}
  if(phase.equals("IDLE")){stop(s);WishAudio63.phase(screen,"IDLE");STATES.remove(screen);}
 }
 public static boolean draw(Object screen,Object gui,Object scene,double t){State s=state(screen);if(!s.pack)return false;
  if(s.scene!=scene){stop(s);s.scene=scene;s.cues=0;s.last=-1;}
  boolean ready=(Boolean)WishHud30.get(scene,"ready"),skip=(Boolean)WishHud30.get(scene,"skip");int tier=(Integer)WishHud30.get(scene,"tier"),count=(Integer)WishHud30.get(scene,"count");
  render((net.minecraft.client.gui.GuiGraphics)gui,t,tier,ready,count,screen,s.animation);if(skip){stop(s);s.cues=31;}else audio(s,t,ready,variant(tier));s.last=t;return true;
 }
 static void stop(State s){for(Object sound:s.sounds)try{WishHud30.invoke(WishAudio63.class,"stop",sound);}catch(RuntimeException ignored){}s.sounds.clear();}
 static void cue(State s,int bit,double t,double at,String name,float volume){if(t>=at&&(s.cues&bit)==0){s.cues|=bit;if(t-at>.45)return;try{s.sounds.add(WishHud30.invoke(WishAudio63.class,"play","pack_"+name,false,volume));}catch(RuntimeException e){System.err.println("[CobbleGacha] Pack audio unavailable: "+e.getMessage());}}}
 static void audio(State s,double t,boolean ready,int variant){cue(s,1,t,.72,"arrive",.42f);cue(s,2,t,1.55,"foil",.36f);if(ready){cue(s,4,t,2.76,"tear",.52f);cue(s,8,t,3.34,"reveal_"+variant,.58f);cue(s,16,t,3.30,"cards",.38f);}}
 static double ease(double p){return Cosmic33.smooth(p);}
 public record Lid(double x,double y,double angle){}
 public static Lid lid(int variant,double open){double p=Math.max(0,Math.min(1,open));return switch(variant){case 1->new Lid(-p*80,-Math.sin(p*Math.PI/2)*75,-p*1.5);case 2->new Lid(0,-p*105,p*.28);case 3->new Lid(p*135,-p*65,p*2.1);default->new Lid(p*90,-p*38,p*.9);};}
 public record Deal(double x,double y,double angle,double alpha){}
 public static Deal deal(int variant,int index,int count,double fan){
  double p=Math.max(0,Math.min(1,fan)),offset=index-(count-1)/2d,x=320+offset*66*p,y=163+Math.abs(offset)*6,angle=offset*.10*p,alpha=ease(p*2);
  switch(variant){
   case 1->{double orbit=offset*.8+(1-p)*Math.PI*2;x+=Math.sin(orbit)*(1-p)*100;y+=Math.cos(orbit)*(1-p)*45;angle+=(1-p)*.6;}
   case 2->{double rise=ease((p-index*.045)/(1-index*.045));x=320+offset*66*rise;y-=(1-rise)*60;angle=offset*.10*rise;alpha=ease(rise*2);}
   case 3->{x+=offset*20*(1-p);y-=Math.sin(p*Math.PI)*(45+Math.abs(offset)*10);angle+=(1-p)*offset*.4;}
   default->y+=(1-p)*25;
  }
  return new Deal(x,y,angle,alpha);
 }
 static void sprite(net.minecraft.client.gui.GuiGraphics g,String name,double x,double y,double w,double h,double a,int rgb,double angle){CelestialSkin31.texture(g,name,(float)(x-w/2),(float)(y-h/2),(float)w,(float)h,(float)a,rgb,(float)angle);}
 static void label(net.minecraft.client.gui.GuiGraphics g,String text,int y,int color){g.drawCenteredString(WishHud30.font(),text,320,y,color);}
 public static void render(net.minecraft.client.gui.GuiGraphics g,double t,int tier,boolean ready,int count){PackScene46.render(g,t,tier,ready,count,null);}
 static void render(net.minecraft.client.gui.GuiGraphics g,double t,int tier,boolean ready,int count,Object owner,String animation){
  if("PACK".equals(animation))PackScene46.render(g,t,tier,ready,count,owner);
  else ModeReveal.render(g,t,tier,ready,count,owner,"FORGE".equals(animation));
 }
 static void card(net.minecraft.client.gui.GuiGraphics g,double cx,double cy,int w,int h,double angle,int rgb,double alpha){if(alpha<=0)return;sprite(g,"pack45_card",cx,cy,w,h,alpha,rgb,angle);}
}
