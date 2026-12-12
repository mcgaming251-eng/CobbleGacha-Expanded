package com.cobbleserverutils.client;
import net.minecraft.*;

/** Local preview and banner-draft choice. Applying never pulls or grants rewards. */
public final class AnimationScreen45 extends net.minecraft.client.gui.screens.Screen {
 final net.minecraft.client.gui.screens.Screen previous;String selected;int tier=1;long started=System.nanoTime();boolean sound=true;double scale,ox,oy;final PackOpening45.State audio=new PackOpening45.State();
 AnimationScreen45(net.minecraft.client.gui.screens.Screen previous){super(net.minecraft.network.chat.Component.literal("Banner Animation"));this.previous=previous;selected=availableAnimation(BackgroundClient39.draft.animation);}
 private static java.util.List<String> choices(){
  return WishClient27.mixedMode()?java.util.List.of("PACK","COSMIC","FORGE","CONSTELLATION")
      :java.util.List.of("PACK",WishClient27.alternateAnimation());
 }
 public static String availableAnimation(String animation) {
  return animation!=null && choices().contains(animation) ? animation : "PACK";
 }
 public static String animationLabel(String animation){
  return switch(animation){case "COSMIC" -> "Cosmic Capture";case "FORGE" -> "Wish Forge";case "CONSTELLATION" -> "Companion Constellation";default -> "Card Opening";};
 }
 public static void open(){var client=net.minecraft.client.Minecraft.getInstance();client.setScreen(new AnimationScreen45(client.screen));}
 protected void init(){scale=Math.min((width-12)/760d,(height-12)/490d);ox=(width-760*scale)/2;oy=(height-490*scale)/2;}
 public boolean isPauseScreen(){return false;}
 public void renderBackground(net.minecraft.client.gui.GuiGraphics g,int mx,int my,float dt){}
 void replay(){PackOpening45.stop(audio);audio.cues=0;started=System.nanoTime();}
 public void onClose(){PackOpening45.stop(audio);net.minecraft.client.Minecraft.getInstance().setScreen(previous);}
 public boolean mouseClicked(double x,double y,int button){if(button!=0)return false;x=(x-ox)/scale;y=(y-oy)/scale;
  if(y>=44&&y<70){int i=0;for(String animation:choices()){
   if(x>=20+i*146&&x<159+i*146){selected=animation;replay();return true;}i++;
  }if(x>=612&&x<740){sound=!sound;if(!sound)PackOpening45.stop(audio);return true;}}
  if(y>=80&&y<104)for(int i=0;i<4;i++)if(x>=20+i*182&&x<190+i*182){tier=i+1;replay();return true;}
  if(y>=440&&y<468){if(x>=20&&x<235){replay();return true;}if(x>=252&&x<490){BackgroundClient39.draft.animation=selected;onClose();return true;}if(x>=508&&x<740){onClose();return true;}}
  return true;
 }
 void button(net.minecraft.client.gui.GuiGraphics g,int x,int y,int w,int h,String label,boolean active,int mx,int my){EditorSkin43.widget(g,x,y,w,h,label,active?0xff8ee0c6:0xff8eafc0,true,mx>=x&&mx<x+w&&my>=y&&my<y+h);}
 public void render(net.minecraft.client.gui.GuiGraphics g,int mx,int my,float dt){g.fill(0,0,width,height,0xff07111e);var p=g.pose();p.pushPose();try{p.translate(ox,oy,0);p.scale((float)scale,(float)scale,1);int ax=(int)((mx-ox)/scale),ay=(int)((my-oy)/scale);
  EditorSkin43.panel(g,0,0,760,490,0,0);g.drawString(WishHud30.font(),"BANNER ANIMATION / PREVIEW",20,18,0xffead59c);
  int option=0;for(String animation:choices()){button(g,20+option*146,44,139,26,animationLabel(animation),selected.equals(animation),ax,ay);option++;}
  button(g,612,44,128,26,"Sound "+(sound?"on":"off"),sound,ax,ay);
  String[] names={"BLUE / RARE","VIOLET / EPIC","GOLD / ULTRA","CRIMSON / LEGENDARY"};for(int i=0;i<4;i++)button(g,20+i*182,80,170,24,(tier==i+1?"> ":"")+names[i],tier==i+1,ax,ay);
  double t=(System.nanoTime()-started)/1e9;var stage=g.pose();stage.pushPose();stage.translate(124,116,0);stage.scale(.8f,.8f,1);
  try{if(!selected.equals("COSMIC")){PackOpening45.render(g,Math.min(t,PackOpening45.duration(tier)-.5),tier,t>=2.45,5,null,selected);if(sound&&t<PackOpening45.duration(tier))PackOpening45.audio(audio,t,t>=2.45,PackOpening45.variant(tier));}
  else{Cosmic33.sky(g,t,0,tier);Cosmic33.particles(g,t,tier);Cosmic33.descent(g,t,tier,true);Cosmic33.portal(g,t,0,tier);if(t>5)g.drawCenteredString(WishHud30.font(),"COSMIC CAPTURE / EXISTING ANIMATION",320,170,0xffd9e7ef);}}
  finally{g.flush();stage.popPose();}
  g.drawCenteredString(WishHud30.font(),"Preview only / no wishes spent. Pack colour follows the highest reward rarity.",380,416,0xffa6bdcc);
  button(g,20,440,215,28,"REPLAY PREVIEW",false,ax,ay);button(g,252,440,238,28,"APPLY TO BANNER DRAFT",true,ax,ay);button(g,508,440,232,28,"CANCEL",false,ax,ay);
 }finally{g.flush();p.popPose();}}
}
