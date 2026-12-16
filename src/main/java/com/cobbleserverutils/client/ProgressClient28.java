package com.cobbleserverutils.client;
import com.cobbleserverutils.*;
import com.cobbleserverutils.banner.*;
import com.cobbleserverutils.economy.*;
import net.minecraft.*;
import java.util.*;
import java.text.SimpleDateFormat;

public final class ProgressClient28 {
 static String filter="GLOBAL";static int page;
 /** The only rarity the history shows, from 0 for common to 4 for legendary, or -1 for all of them. */
 static int rarity=-1;
 static final String[] KEYS={"GLOBAL","GACHA","SOLAR","LUNAR","VERDANT"};
 static String name(String key){return key.equals("GLOBAL")?"All Wishes":WishKind27.valueOf(key).label;}
 static int metric(Object o,String name){try{var m=o.getClass().getDeclaredMethod(name);m.setAccessible(true);return (Integer)m.invoke(o);}catch(Exception e){throw new IllegalStateException(e);}}
 static net.minecraft.client.gui.Font font(){return net.minecraft.client.Minecraft.getInstance().font;}
 static void text(net.minecraft.client.gui.GuiGraphics g,String t,int x,int y,int c){g.drawString(font(),t,x,y,c);}
 static Pity28.View view(){return WishClient27.state.progress;}
 public static boolean intercept(String action){
  if(!action.equals("PITYCONFIG"))return false;
  try{var f=BannerEditorHooks.class.getDeclaredField("mode");f.setAccessible(true);f.set(null,"MAIN");}catch(Exception e){throw new IllegalStateException(e);}
  net.minecraft.client.Minecraft mc=net.minecraft.client.Minecraft.getInstance();mc.setScreen(new PityScreen28(mc.screen,view()));return true;
 }
 public static void info(Object owner,net.minecraft.client.gui.GuiGraphics g){
  int x=metric(owner,"pl")+20,y=metric(owner,"pt")+56;var state=(GachaStateS2C)WishClient27.field(owner,"state");var kind=WishClient27.selected(owner);var v=view();
  text(g,"BANNER DETAILS",x,y,0xfff2d67c);y+=22;
  g.renderItem(new net.minecraft.world.item.ItemStack(WishTypes27.item(kind)),x,y-4);g.flush();
  text(g,"Cost: "+state.getCostWishes()+" "+kind.label+" per pull",x+24,y,0xff000000|kind.color);y+=27;
  text(g,WishClient27.pokemonMode()?"Reward pools and Pokémon overrides follow this banner.":"Reward pools and rates follow this banner.",x,y,0xffb3c6dc);y+=17;
  text(g,"Rare "+Gallery32.rate(state.getChanceRare())+"   Epic "+Gallery32.rate(state.getChanceEpic())+"",x,y,0xffb3c6dc);y+=17;
  text(g,"Ultra "+Gallery32.rate(state.getChanceUltra())+"   Legendary "+Gallery32.rate(state.getChanceLegendary())+"",x,y,0xffb3c6dc);y+=21;
  text(g,state.getMultiPullCount()+"-pull: guarantees at least one Rare or better.",x,y,0xffd5dfeb);y+=26;
  if(v==null){text(g,"Waiting for pity settings...",x,y,0xffb3c6dc);return;}
  String key=v.settings.mode.equals("GLOBAL")?"GLOBAL":kind.name();
  text(g,"PITY / "+(key.equals("GLOBAL")?"SHARED GLOBALLY":kind.label.toUpperCase()),x,y,0xff80dac5);y+=22;
  int[] c=v.counters.getOrDefault(key,new int[3]),m=Pity28.limits(v.settings,key,new int[]{10,56,111});
  String[] names={"Epic","Ultra","Legendary"};int[] colors={0xffbc83df,0xffefc458,0xffee777d};
  for(int i=0;i<3;i++){text(g,names[i]+": "+c[i]+" / "+m[i],x,y,colors[i]);g.fill(x,y+13,x+476,y+17,0xff101a2c);g.fill(x,y+13,x+(int)(476*Math.min(1d,(double)c[i]/m[i])),y+17,colors[i]);y+=32;}
  text(g,"Each rarity has its own counter; only that rarity resets it.",x,y+2,0xff93a9bf);
  if(WishClient27.pokemonMode())text(g,"50/50 guarantees follow the banner's existing guarantee group.",x,y+17,0xff93a9bf);
 }
 static List<GachaEntry> entries(){var v=view();return v==null?List.of():v.history.getOrDefault(filter,List.of());}
 /** What the history lists, oldest first: the latest pulls, or every pull of the chosen rarity the server sent. */
 static List<GachaEntry> shown(){
  List<GachaEntry> latest=entries();if(rarity<0)return latest;
  List<GachaEntry> out=new ArrayList<>();var v=view();
  if(v!=null&&v.older!=null){
   long first=latest.isEmpty()?Long.MAX_VALUE:latest.get(0).getTime();
   for(var e:v.older)if((filter.equals("GLOBAL")||filter.equals(e.wishType28)&&e.getTime()<first)&&ProgressPage71.rank(e.getTier())==rarity)out.add(e);
  }
  for(var e:latest)if(ProgressPage71.rank(e.getTier())==rarity)out.add(e);
  return out;
 }
 public static void history(Object owner,net.minecraft.client.gui.GuiGraphics g){
  if(Boolean.TRUE.equals(WishHud30.get(BannerDirectHooks.class,"upcomingOpen")))return;
  int x=metric(owner,"pl")+20,y=metric(owner,"pt");
  if(!UiStyle36.modern())for(int i=0;i<5;i++){int col=i==0?0xffd7c479:0xff000000|WishKind27.valueOf(KEYS[i]).color;EditorSkin43.button(g,x+i*96,y+48,92,22,name(KEYS[i]),KEYS[i].equals(filter)?0xff354e68:0xff19273c,col);}
  List<GachaEntry> list=entries();int pages=Math.max(1,(list.size()+8)/9);page=Math.min(page,pages-1);
  if(list.isEmpty())text(g,"No recorded pulls for "+name(filter)+" yet.",x,y+92,0xffb3c6dc);
  for(int row=0;row<9;row++){
   int idx=list.size()-1-page*9-row;if(idx<0)break;GachaEntry e=list.get(idx);int yy=y+82+row*25;
   GachaTier tier;try{tier=GachaTier.valueOf(e.getTier());}catch(Exception ex){tier=GachaTier.COMUM;}
   String rarity=net.minecraft.network.chat.Component.translatable(tier.getDisplayKey()).getString();
   text(g,new SimpleDateFormat("dd/MM HH:mm").format(new Date(e.getTime())),x,yy,0xff7f97b2);
   text(g,rarity,x+85,yy,0xff000000|tier.getRgb());
   text(g,e.wishType28==null?"Legacy / unassigned":name(e.wishType28),x+190,yy,0xff9cb4cb);
   text(g,font().plainSubstrByWidth(e.getDesc(),476),x,yy+11,0xffe2e8f0);
  }
  if(!UiStyle36.modern())EditorSkin43.button(g,x,y+313,44,20,"<",0xff2b3b55,0xffcfdeef);
  if(!UiStyle36.modern())EditorSkin43.button(g,x+436,y+313,44,20,">",0xff2b3b55,0xffcfdeef);
  g.drawCenteredString(font(),"PAGE "+(page+1)+" / "+pages,x+240,y+319,0xffd6dfea);
  var v=view();text(g,"Total: "+(v==null?0:v.totals.getOrDefault(filter,0L))+" pulls",x,y+344,0xff9cb4cb);
 }
 public static boolean globalClick(double mx,double my,int button,int pl,int pt,Object owner){
  if(button==0&&WishClient27.field(owner,"tab").toString().equals("HISTORY")){
   double x=mx-pl-20,y=my-pt;
   if(y>=48&&y<70&&x>=0&&x<480){int i=(int)x/96;if(x%96<92){filter=KEYS[i];page=0;return true;}}
   if(y>=313&&y<333){if(x>=0&&x<44){page=Math.max(0,page-1);return true;}if(x>=436&&x<480){page=Math.min(Math.max(0,(entries().size()-1)/9),page+1);return true;}}
  }
  return BannerDirectHooks.handleGlobalClick(mx,my,button,pl,pt);
 }
}
