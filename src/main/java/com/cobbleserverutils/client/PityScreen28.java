package com.cobbleserverutils.client;
import com.cobbleserverutils.economy.*;
import net.minecraft.*;
import com.cobbleserverutils.platform.client.networking.v1.ClientPlayNetworking;

/** Operator controls use screen-owned widgets so clicks cannot leak to the editor. */
public final class PityScreen28 extends net.minecraft.client.gui.screens.Screen implements NeonEditor {
 final net.minecraft.client.gui.screens.Screen previous;Pity28.Settings draft;String scope="GLOBAL",error="";net.minecraft.client.gui.components.EditBox[] inputs=new net.minecraft.client.gui.components.EditBox[3];double scale,ox,oy;
 PityScreen28(net.minecraft.client.gui.screens.Screen previous,Pity28.View view){super(net.minecraft.network.chat.Component.literal("Pity Settings"));this.previous=previous;draft=view==null?null:Economy67.JSON.fromJson(Economy67.JSON.toJson(view.settings),Pity28.Settings.class);}
 int x(int v){return (int)(ox+v*scale);}int y(int v){return (int)(oy+v*scale);}int size(int v){return Math.max(1,(int)(v*scale));}
 net.minecraft.client.gui.components.Button button(int x,int y,int w,String name,Runnable action){return addRenderableWidget(new EditorButton(x,y,w,name,action));}
 final class EditorButton extends net.minecraft.client.gui.components.Button {
  final int x,y,w;final String label;float hover;
  EditorButton(int x,int y,int w,String label,Runnable run){super(x,y,w,24,net.minecraft.network.chat.Component.literal(label),b->run.run(),DEFAULT_NARRATION);this.x=x;this.y=y;this.w=w;this.label=label;}
  public void renderWidget(net.minecraft.client.gui.GuiGraphics g,int mx,int my,float dt){
   hover+=((mx>=x&&mx<x+w&&my>=y&&my<y+24)?1-hover:-hover)*.25f;
   int color=label.equals("CLOSE")||label.equals("CANCEL")?0xff582936:label.contains("SAVE")||label.startsWith(">")?0xff245a4a:0xff2e4665;
   if(!active)color=0xff192737;else if(hover>.15)color+=0x080808;
   EditorSkin43.widget(g,x,y,w,24,label,0xff8daeba,active,hover>.15);
  }
 }
 protected void init(){
  clearWidgets();
  scale=Math.min(2.5,Math.min((width-12)/600d,(height-12)/420d));ox=(width-600*scale)/2;oy=(height-420*scale)/2;
  button(490,8,90,"CLOSE",this::onClose);
  if(draft==null){button(180,150,240,"Refresh",()->{var v=ProgressClient28.view();if(v!=null){draft=Economy67.JSON.fromJson(Economy67.JSON.toJson(v.settings),Pity28.Settings.class);init();}});return;}
  button(20,52,560,"WISH TYPES: "+(draft.regularWishOnly?"REGULAR WISH ONLY":"ALL FOUR ENABLED")+" / CHANGE",()->{if(capture()){draft.regularWishOnly=!draft.regularWishOnly;scope="GLOBAL";init();}});
  button(20,88,560,"PITY SHARING: "+draft.mode.replace('_',' ')+" / CHANGE",()->{if(capture()){draft.mode=draft.mode.equals("GLOBAL")?"WISH_TYPE":"GLOBAL";init();}});
  String[] labels={"Global","Gacha","Solar","Lunar","Verdant"};
  for(int i=0;i<5;i++){final String key=ProgressClient28.KEYS[i];button(20+i*113,144,108,(scope.equals(key)?"> ":"")+labels[i].toUpperCase(),()->{if(capture()){scope=key;init();}}).active=!draft.regularWishOnly||i<2;}
  int[] limits=Pity28.limits(draft,scope,new int[]{10,56,111});
  for(int i=0;i<3;i++){inputs[i]=NeonSkin.number(font,20+i*190,203,180,26,net.minecraft.network.chat.Component.literal("Threshold"),1,100000);inputs[i].setValue(String.valueOf(limits[i]));inputs[i].setMaxLength(6);addRenderableWidget(inputs[i]);}
  button(20,249,260,"USE GLOBAL THRESHOLDS",()->{draft.thresholds.remove(scope);init();}).active=!scope.equals("GLOBAL")&&draft.thresholds.containsKey(scope);
  button(20,374,265,"SAVE SETTINGS",()->{if(capture()){ClientPlayNetworking.send(new PityRequest28(Economy67.JSON.toJson(draft)));onClose();}});
  button(305,374,275,"CANCEL",this::onClose);
 }
 boolean capture(){
  if(draft==null)return false;
  try{int[] values=new int[3];for(int i=0;i<3;i++){values[i]=Integer.parseInt(inputs[i].getValue().trim());if(values[i]<1||values[i]>100000)throw new IllegalArgumentException();}
   int[] inherited=Pity28.limits(draft,"GLOBAL",new int[]{10,56,111});
   if(scope.equals("GLOBAL")||draft.thresholds.containsKey(scope)||!java.util.Arrays.equals(values,inherited))draft.thresholds.put(scope,values);
   error="";return true;
  }catch(Exception e){error="Enter whole numbers from 1 to 100000.";return false;}
 }
 public void onClose(){net.minecraft.client.Minecraft.getInstance().setScreen(previous);}
 public boolean isPauseScreen(){return false;}
 public void renderBackground(net.minecraft.client.gui.GuiGraphics g,int mx,int my,float dt){} // Screen.render must not blur our already-painted UI.
 public boolean mouseClicked(double x,double y,int b){return super.mouseClicked((x-ox)/scale,(y-oy)/scale,b);}
 public boolean mouseReleased(double x,double y,int b){return super.mouseReleased((x-ox)/scale,(y-oy)/scale,b);}
 public boolean mouseDragged(double x,double y,int b,double dx,double dy){return super.mouseDragged((x-ox)/scale,(y-oy)/scale,b,dx/scale,dy/scale);}
 public void render(net.minecraft.client.gui.GuiGraphics g,int mx,int my,float dt){
  NeonSkin.backdrop(g,width,height);var p=g.pose();p.pushPose();p.translate(ox,oy,0);p.scale((float)scale,(float)scale,1);
  NeonSkin.panel(g,0,0,600,420);NeonSkin.title(g,"Pity and wish settings",20,13,1.4f);NeonSkin.rule(g,20,40,560);
  if(draft==null)NeonSkin.text(g,"Waiting for server settings...",20,113,0xffabc0d5);
  else{
   NeonSkin.heading(g,"Thresholds for",20,124);NeonSkin.rule(g,20,312,560);String[] names={"Epic","Ultra","Legendary"};NeonSkin.Tone[] tones={NeonSkin.Tone.VIOLET,NeonSkin.Tone.GOLD,NeonSkin.Tone.RED};
   for(int i=0;i<3;i++)NeonSkin.text(g,names[i],20+i*190,187,tones[i].color);
   NeonSkin.text(g,scope.equals("GLOBAL")?"Global defaults also apply to wishes without an override.":draft.thresholds.containsKey(scope)?"Custom thresholds for this wish type.":"Inheriting global thresholds. Edit a value to override.",20,284,0xffabc0d5);
   NeonSkin.text(g,error.isEmpty()?"Changing modes preserves both sets of progress; it does not merge them.":error,20,296,error.isEmpty()?0xff8298b0:0xffff8585);
   NeonSkin.text(g,draft.regularWishOnly?"All banners use Gacha Wish. Extra wishes are hidden in the shop.":"Each banner can use Gacha, Solar, Lunar or Verdant Wish.",20,323,0xff96c9ba);
   NeonSkin.text(g,"Saved balances and banner choices are kept when extra types are disabled.",20,338,0xff8298b0);
  }
  super.render(g,(int)((mx-ox)/scale),(int)((my-oy)/scale),dt);g.flush();p.popPose();
 }
}
