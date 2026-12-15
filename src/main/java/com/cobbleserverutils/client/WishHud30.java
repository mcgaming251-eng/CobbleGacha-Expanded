package com.cobbleserverutils.client;

import com.cobbleserverutils.*;
import com.cobbleserverutils.quest.QuestClient67;
import com.cobbleserverutils.banner.*;
import com.cobbleserverutils.economy.*;
import com.cobbleserverutils.compat.FittedPokemonPreview;
import net.minecraft.*;
import com.cobbleserverutils.platform.client.networking.v1.ClientPlayNetworking;
import java.lang.reflect.*;
import java.util.*;

/** Idle presentation only. Original screen owns networking, cooldowns and animation lifecycle. */
public final class WishHud30 {
 static final int INK=0xffe5e8df,MUTED=0xff91a4b6,GOLD=0xffd7c38a,CYAN=0xff85d6dd;
 private static final WishKind27[] WISH_TYPES=WishKind27.values();
 private static final net.minecraft.resources.ResourceLocation[] WISH_ICONS=Arrays.stream(WISH_TYPES)
     .map(kind->net.minecraft.resources.ResourceLocation.fromNamespaceAndPath("cobbleserverutils","textures/item/wish_flat_"+kind.name().toLowerCase(Locale.ROOT)+".png"))
     .toArray(net.minecraft.resources.ResourceLocation[]::new);
 static final Map<Object,Ui> states=new WeakHashMap<>();
 static final Map<String,Method> methods=new HashMap<>();
 static final Map<String,Field> fields=new HashMap<>();
 static final class Ui {
  String page="WISH";boolean pokemonRewards=true;Boolean companionRewards;int offset,poolPage;WishKind27 viewedWish;int upcomingSel,upcomingListPage;boolean upcomingPool;List<Hit> hits=new ArrayList<>();boolean failed;
  final List<ModelRegion> models=new ArrayList<>();
  final Map<ModelKey,Float> modelYaw=new HashMap<>();
  ModelKey draggedModel;
 }
 record ModelKey(int banner,String view,int index,String mode,String reward){}
 record ModelRegion(ModelKey key,int x,int y,int width,int height){
  boolean contains(double px,double py){return px>=x&&px<x+width&&py>=y&&py<y+height;}
 }
 record Hit(int x,int y,int w,int h,Runnable action){boolean has(double a,double b){return a>=x&&a<x+w&&b>=y&&b<y+h;}}
 public record Preview(boolean pokemon,Object stack){}
 public record Layout(double scale,double x,double y){public static Layout of(int w,int h){double s=Math.min(w/960d,h/540d);return new Layout(s,(w-960*s)/2,(h-540*s)/2);}}
 static Field field(Object o,String n)throws Exception{Class<?> c=o instanceof Class<?> t?t:o.getClass();String key=c.getName()+"#"+n;Field f=fields.get(key);if(f==null){f=c.getDeclaredField(n);f.setAccessible(true);fields.put(key,f);}return f;}
 static Object get(Object o,String n){try{return field(o,n).get(o instanceof Class<?>?null:o);}catch(Exception e){throw new IllegalStateException(e);}}
 static void set(Object o,String n,Object v){try{field(o,n).set(o,v);}catch(Exception e){throw new IllegalStateException(e);}}
 static Object invoke(Object o,String n,Object...args){try{Class<?> c=o instanceof Class<?> t?t:o.getClass();String key=c.getName()+"#"+n+"/"+args.length;Method m=methods.get(key);if(m==null){for(Method a:c.getDeclaredMethods())if(a.getName().equals(n)&&a.getParameterCount()==args.length){m=a;break;}if(m==null)throw new NoSuchMethodException(key);m.setAccessible(true);methods.put(key,m);}return m.invoke(o instanceof Class<?>?null:o,args);}catch(Exception e){throw new IllegalStateException(e);}}
 static Ui ui(Object o){return states.computeIfAbsent(o,k->new Ui());}
 static boolean active(Object o){return !ui(o).failed&&get(o,"phase").toString().equals("IDLE")&&!BannerEditorHooks.isOpen()&&!QuestClient67.gachaModalOpen();}
 static net.minecraft.client.gui.Font font(){return net.minecraft.client.Minecraft.getInstance().font;}
 static void text(net.minecraft.client.gui.GuiGraphics g,String s,int x,int y,int color){g.drawString(font(),s,x,y,color);}
 static void rect(net.minecraft.client.gui.GuiGraphics g,int x,int y,int w,int h,int color){g.fill(x,y,x+w,y+h,color);}
 static void line(net.minecraft.client.gui.GuiGraphics g,int x,int y,int w,int c){rect(g,x,y,w,1,c);}
 static String str(Object o,String f){return String.valueOf(get(o,f));}
 static void button(Ui u,net.minecraft.client.gui.GuiGraphics g,int x,int y,int w,int h,String label,int accent,boolean enabled,int mx,int my,Runnable run){
  boolean hover=mx>=x&&mx<x+w&&my>=y&&my<y+h;MainUiButtons.menu(g,x,y,w,h,label,accent==CYAN,enabled,hover);if(enabled)u.hits.add(new Hit(x,y,w,h,run));
 }
 @SuppressWarnings("unchecked") static Map<Integer,Object> banners(){return (Map<Integer,Object>)get(BannerDirectHooks.class,"clientBanners");}
 @SuppressWarnings("unchecked") static List<Integer> order(){return (List<Integer>)get(BannerDirectHooks.class,"visibleBannerOrder");}
 @SuppressWarnings("unchecked") static List<Object> pool(int id){return ((Map<Integer,List<Object>>)get(BannerDirectHooks.class,"cachedPools")).getOrDefault(id,List.of());}
 static void icon(net.minecraft.client.gui.GuiGraphics g,net.minecraft.world.item.Item item,int x,int y){if(item!=null){g.renderItem(new net.minecraft.world.item.ItemStack(item),x,y);g.flush();}}
 static void preview(net.minecraft.client.gui.GuiGraphics g,Object entry,int x,int y,int w,int h,int id){
  preview(g,entry,x,y,w,h,id,null);
 }
 static void rotatablePreview(Ui u,int banner,String view,int index,net.minecraft.client.gui.GuiGraphics g,Object entry,int x,int y,int w,int h,int id){
  var key=new ModelKey(banner,view,index,WishClient27.state.mode,str(entry,"itemId"));
  if(preview(g,entry,x,y,w,h,id,u.modelYaw.get(key)))u.models.add(new ModelRegion(key,x,y,w,h));
 }
 private static boolean preview(net.minecraft.client.gui.GuiGraphics g,Object entry,int x,int y,int w,int h,int id,Float yaw){
  if(!(invoke(entry,"getStack") instanceof net.minecraft.world.item.ItemStack stack)||stack.isEmpty())return false;
  if((Boolean)get(entry,"pokemon")){
   if(!WishClient27.pokemonMode())return false;
   Preview p=new Preview(true,stack);
   FittedPokemonPreview.windowBackground(g,x,y,x+w,y+h,0,0,p);
   return FittedPokemonPreview.draw(g,p,x+w/2,y+h/2,Math.min(w,h),net.minecraft.Util.getMillis(),id,yaw==null?0:yaw);
  }else{
   RewardModelPreview.draw(g,stack,x,y,w,h,yaw);
   return true;
  }
 }
 public static boolean legacyFeatured(Object graphics,int banner,int left,int y,int right){
  if(WishClient27.pokemonMode() && !WishClient27.mixedMode())return false;
  if(Boolean.TRUE.equals(get(BannerDirectHooks.class,"upcomingOpen")))return true;
  var entries=Gallery32.featured(pool(banner));
  var g=(net.minecraft.client.gui.GuiGraphics)graphics;
  int start=(left+right-entries.size()*32+4)/2;
  for(int i=0;i<entries.size();i++){
   int x=start+i*32;
   rect(g,x,y+36,28,28,0xb0112635);
   preview(g,entries.get(i),x,y+36,28,28,banner*4+i);
  }
  return true;
 }
 public static boolean featuredReward(Object entry) {
  if ((Boolean)get(entry,"pokemon")) return WishClient27.pokemonMode() && (Boolean)get(entry,"featured");
  return invoke(entry,"getStack") instanceof net.minecraft.world.item.ItemStack stack
      && com.cobbleserverutils.banner.BannerItemStacks.featured(stack);
 }
 public static String rewardName(Object entry){
  String name = str(entry,"name");
  if(!(Boolean)get(entry,"pokemon")&&invoke(entry,"getStack") instanceof net.minecraft.world.item.ItemStack stack&&!stack.isEmpty())
   name = WishClient27.companionMode()?com.cobbleserverutils.mode.CompanionRewards.name(stack).getString():stack.getHoverName().getString();
  return "Bottle oâ€™ Enchanting".equals(name) ? "Bottle o’ Enchanting" : name;
 }
 static String time(long ms){long s=Math.max(0,ms/1000);return s>=86400?(s/86400)+"d "+s/3600%24+"h":s>=3600?s/3600+"h "+s/60%60+"m":s/60+"m "+s%60+"s";}
 public static boolean render(Object owner,net.minecraft.client.gui.GuiGraphics g,int mx,int my,float dt){
  // A wish plays its own soundtrack: keep Minecraft's background music off from the charge to the last reveal.
  try{if(!"IDLE".equals(String.valueOf(get(owner,"phase"))))net.minecraft.client.Minecraft.getInstance().getMusicManager().stopPlaying();}catch(RuntimeException ignored){}
  if(AstralLoom.render(owner,g,mx,my))return true;
  if((!active(owner)&&!Cosmic33.transition)||(!UiStyle36.modern()&&!Cosmic33.transition))return false;Ui u=ui(owner);net.minecraft.client.gui.screens.Screen screen=(net.minecraft.client.gui.screens.Screen)owner;Layout l=Layout.of(screen.width,screen.height);u.hits.clear();u.models.clear();g.fill(0,0,screen.width,screen.height,0xff080e16);
  g.pose().pushPose();try{g.pose().translate((float)l.x,(float)l.y,0);g.pose().scale((float)l.scale,(float)l.scale,1);draw(owner,u,g,(int)((mx-l.x)/l.scale),(int)((my-l.y)/l.scale));}
  catch(Exception e){u.failed=true;System.err.println("[CobbleGacha] New wish UI unavailable; restoring previous screen: "+e);return false;}
  finally{g.flush();g.pose().popPose();}return true;
 }
 static void draw(Object owner,Ui u,net.minecraft.client.gui.GuiGraphics g,int mx,int my){
  var state=(GachaStateS2C)get(owner,"state");int selected=BannerDirectHooks.normalizeSelectedForClient((Integer)get(owner,"cobbleBannerTest$selectedBanner"));set(owner,"cobbleBannerTest$selectedBanner",selected);Object b=banners().get(selected);var kind=WishClient27.selected(owner);
  CelestialSkin31.background(g,selected);
  
  long stone=WishClient27.state.currencies.getOrDefault("WISHSTONE",0L),light=WishClient27.state.currencies.getOrDefault("WISHLIGHT",0L),prism=WishClient27.state.currencies.getOrDefault("WISHPRISM",0L);
  Polish51.header(g,stone,light,prism);
  boolean regularOnly=WishClient27.regularOnly();
  WishKind27 viewed=regularOnly?WishKind27.GACHA:u.viewedWish==null?kind:u.viewedWish;
  Long total=WishClient27.state.balances.get(viewed.name());
  button(u,g,241,9,150,26,"",0xff000000|viewed.color,true,mx,my,()->{
   if(!regularOnly)u.viewedWish=WISH_TYPES[(viewed.ordinal()+1)%WISH_TYPES.length];
  });
  String balance=font().plainSubstrByWidth(viewed.label+": "+(total==null?"...":total)+(regularOnly?"":"  >"),119);
  int iconX=316-(20+font().width(balance))/2;
  g.flush();
  com.mojang.blaze3d.systems.RenderSystem.enableBlend();
  g.blit(WISH_ICONS[viewed.ordinal()],iconX,14,0f,0f,16,16,16,16);
  g.flush();
  com.mojang.blaze3d.systems.RenderSystem.disableBlend();
  text(g,balance,iconX+20,18,INK);
  button(u,g,869,9,75,26,"CLOSE",GOLD,true,mx,my,()->((net.minecraft.client.gui.screens.Screen)owner).onClose());
  rect(g,0,43,82,497,0x450c151f);rect(g,81,43,1,497,0xff354452);
  boolean upcomingPage=u.page.equals("UPCOMING");
  String[] nav={"WISH","SHOP","QUESTS","RANKINGS","EDITOR"};int visible=0;for(int i=0;i<nav.length;i++){final int n=i;if(i==4&&!Gallery32.admin()||i==3&&!WishClient27.rankingsEnabled())continue;int yy=69+visible++*75;button(u,g,9,yy,64,53,"",i==0?CYAN:GOLD,true,mx,my,()->{if(n==0)u.page="WISH";else if(n==1)ShopClient67.open(false);else if(n==2)invoke(QuestClient67.class,"open",false);else if(n==3)BankScreen52.open(false);else if(Gallery32.admin())net.minecraft.client.Minecraft.getInstance().player.connection.sendCommand("gachabanner editor");});Gallery32.nav(g,i==3?8:i==4?3:i,25,yy+3);g.drawCenteredString(font(),nav[i],41,yy+35,INK);}
  button(u,g,6,62+visible*75,70,27,UiStyle36.wishFxLabel(),CYAN,true,mx,my,UiStyle36::toggleWishAnimation);
  if(upcomingPage){button(u,g,9,482,64,27,"OLD UI",GOLD,true,mx,my,UiStyle36::toggle);if(state==null){text(g,"Waiting for server...",305,100,INK);return;}UpcomingPage70.draw(owner,u,g,mx,my);return;}
  text(g,"BANNERS",99,62,GOLD);List<Integer> ids=order();int pages=Math.max(1,(ids.size()+3)/4);u.offset=Math.min(u.offset,pages-1);
  for(int i=0;i<4;i++){int at=u.offset*4+i;if(at>=ids.size())break;int id=ids.get(at);Object banner=banners().get(id);if(banner==null)continue;int y=82+i*87;boolean on=id==selected;CelestialSkin31.card(g,96,y,164,77,on);
   BackgroundClient39.card(g,id,99,y+3,158,71);WishFrames.frame(g,WishFrames.Family.CARD,96,y,164,77,on?0xff000000|(Integer)get(banner,"accent"):WishFrames.SILVER,on);var featured=Gallery32.featured(pool(id));int count=featured.size();for(int slot=0;slot<count;slot++)preview(g,featured.get(slot),102+(152-count*50)/2+slot*50,y+4,50,48,id*4+slot);
   text(g,font().plainSubstrByWidth(str(banner,"name"),144),105,y+60,on?INK:MUTED);u.hits.add(new Hit(96,y,164,77,()->{set(owner,"cobbleBannerTest$selectedBanner",id);u.viewedWish=null;u.page="WISH";u.poolPage=0;u.companionRewards=null;}));}
  button(u,g,96,439,37,23,"<",GOLD,u.offset>0,mx,my,()->u.offset--);text(g,(u.offset+1)+" / "+pages,157,447,MUTED);button(u,g,223,439,37,23,">",GOLD,u.offset+1<pages,mx,my,()->u.offset++);
  button(u,g,96,477,164,25,"UPCOMING",GOLD,true,mx,my,()->{u.page="UPCOMING";u.upcomingPool=false;u.poolPage=0;});
  boolean daily=state!=null&&state.getDailyTimerMs()>=0;button(u,g,96,509,164,23,daily&&state.getDailyReady()?"CLAIM DAILY REWARD":daily?"DAILY / "+time((Long)invoke(owner,"liveDailyMs")):"DAILY DISABLED",GOLD,daily&&state.getDailyReady(),mx,my,()->ClientPlayNetworking.send(new ClaimDailyC2S()));
  rect(g,276,57,668,352,u.page.equals("WISH")?0x22152331:0xef101d2a);CelestialSkin31.finish(g);button(u,g,9,482,64,27,"OLD UI",GOLD,true,mx,my,UiStyle36::toggle);
  if(state==null){text(g,"Waiting for server...",305,100,INK);return;}
  if(u.page.equals("WISH"))stage(owner,u,g,b,selected,kind);
  else if(u.page.equals("DETAILS"))ProgressPage71.details(owner,u,g,mx,my);
  else if(u.page.equals("HISTORY"))ProgressPage71.history(owner,u,g,mx,my);
  else if(u.page.equals("UPCOMING"))upcoming(u,g,mx,my);else pools(u,g,selected,mx,my);
  String[] tabs={"WISH","DETAILS","HISTORY","REWARDS"};for(int i=0;i<4;i++){String tab=tabs[i];button(u,g,276+i*105,419,99,24,tab,u.page.equals(tab)?CYAN:GOLD,true,mx,my,()->u.page=tab);}
  pity(owner,g,kind);
  int multi=Math.max(2,PackClient46.mult(state,owner));long cooldown=(Long)invoke(owner,"liveGachaCd");int amount=WishClient27.count(null,owner);long cost=state.getCostWishes();
  button(u,g,720,459,102,40,"WISH x1",GOLD,cooldown<=0&&amount>=cost,mx,my,()->pull(owner,false));button(u,g,832,459,112,40,"WISH x"+multi,CYAN,cooldown<=0&&amount>=cost*multi,mx,my,()->pull(owner,true));
  text(g,"Cost: "+cost,731,507,MUTED);text(g,"Cost: "+cost*multi,844,507,MUTED);
  if(cooldown>0)text(g,"Ready in "+time(cooldown),720,529,GOLD);
  Object message=get(owner,"message");if(message!=null&&(Long)get(owner,"messageUntil")>net.minecraft.Util.getMillis())text(g,font().plainSubstrByWidth(((net.minecraft.network.chat.Component)message).getString(),430),281,528,0xffefb78c);
 }
 static void pull(Object o,boolean multi){set(o,"multiMode",multi);if((Boolean)invoke(o,"canSpinWish"))invoke(o,"startSpin",PaymentType.WISH);}
 static void stage(Object owner,Ui u,net.minecraft.client.gui.GuiGraphics g,Object b,int selected,WishKind27 kind){
  if(b==null){text(g,"Waiting for banners...",301,98,MUTED);return;}CelestialSkin31.stage(g);long elapsed=System.currentTimeMillis()-(Long)get(BannerDirectHooks.class,"bannerSyncAtMs");
  text(g,(Boolean)get(b,"permanent")?"STANDARD BANNER":"FEATURED BANNER",302,86,CYAN);g.pose().pushPose();g.pose().translate(302,108,0);g.pose().scale(1.6f,1.6f,1);text(g,font().plainSubstrByWidth(str(b,"name"),195),0,0,INK);g.pose().popPose();
  text(g,(Boolean)get(b,"permanent")?"Always available":"Remaining: "+time((Long)get(b,"remainingMs")-elapsed),302,135,GOLD);
  text(g,WishClient27.pokemonMode()?"A new companion. A new adventure.":"Rewards from this banner’s collection.",302,163,MUTED);text(g,"Uses "+kind.label,302,181,0xff000000|kind.color);
  if((Boolean)get(b,"fiftyFifty"))text(g,(Boolean)get(b,"guaranteed")?"Featured guarantee ready":"Featured 50 / 50 enabled",302,204,GOLD);
  var featured=Gallery32.featured(pool(selected));
  if(!featured.isEmpty()){
   rotatablePreview(u,selected,"WISH",0,g,featured.getFirst(),563,89,360,268,selected);
   text(g,font().plainSubstrByWidth(rewardName(featured.getFirst()),240),640,371,GOLD);
   text(g,"Drag to rotate",640,386,MUTED);
  }
  for(int i=1;i<featured.size();i++){int x=302+(i-1)*121;rect(g,x,261,112,126,0xa5101c28);WishFrames.frame(g,WishFrames.Family.CARD,x,261,112,126,0xffe6c27a,false);rotatablePreview(u,selected,"WISH",i,g,featured.get(i),x+8,270,96,85,selected*5+i);text(g,font().plainSubstrByWidth(rewardName(featured.get(i)),102),x+6,368,INK);}

 }
 static void pity(Object owner,net.minecraft.client.gui.GuiGraphics g,WishKind27 kind){Gallery32.pity(g,kind);}
 @SuppressWarnings("unchecked") static void upcoming(Ui u,net.minecraft.client.gui.GuiGraphics g,int mx,int my){
  text(g,"UPCOMING BANNERS",303,80,GOLD);var list=(List<Object>)get(BannerDirectHooks.class,"upcomingBanners");if(list.isEmpty())text(g,"No upcoming banners scheduled.",303,120,MUTED);
  int pages=Math.max(1,(list.size()+2)/3);u.poolPage=Math.min(u.poolPage,pages-1);
  for(int i=0;i<3;i++){int at=u.poolPage*3+i;if(at>=list.size())break;Object b=list.get(at);int y=103+i*86,accent=(Integer)get(b,"accent");
   rect(g,294,y,630,78,0xdf101d2b);CelestialSkin31.frame(g,294,y,630,78,accent);
   String art=str(b,"texture");if(!art.isBlank())invoke(BannerDirectHooks.class,"drawBannerTexture",g,art,300,y+5,170,68);
   rect(g,475,y+5,1,68,0xff415463);text(g,font().plainSubstrByWidth(str(b,"name"),410),489,y+8,INK);
   boolean waiting=(Boolean)get(b,"waiting");long remaining=(Long)invoke(b,"remaining");text(g,waiting&&remaining<=0?"WAITING FOR SLOT":"STARTS IN "+time(remaining),489,y+24,CYAN);
   if(!WishClient27.pokemonMode())continue;
   String[] rateups=str(b,"rateups").split(",");int shown=0;
   for(String raw:rateups){String id=raw.trim();if(id.isEmpty()||shown>=3)continue;int x=489+shown*142;
    Object stack=invoke(BannerDirectHooks.class,"createPokemonStackFromId",id);if(stack instanceof net.minecraft.world.item.ItemStack item){g.renderItem(item,x,y+47);g.flush();}
    String name=id.substring(id.lastIndexOf(':')+1).replace('_',' ');text(g,font().plainSubstrByWidth(name,119),x+20,y+51,GOLD);shown++;
   }
   if(shown==0)text(g,"No rate-up Pokemon announced",489,y+51,MUTED);
  }
  button(u,g,303,372,40,23,"<",GOLD,u.poolPage>0,mx,my,()->u.poolPage--);text(g,(u.poolPage+1)+" / "+pages,578,379,MUTED);button(u,g,876,372,40,23,">",GOLD,u.poolPage+1<pages,mx,my,()->u.poolPage++);
 }
 static void pools(Ui u,net.minecraft.client.gui.GuiGraphics g,int selected,int mx,int my){Gallery32.rewards(u,g,selected,mx,my);}
 public static boolean click(Object owner,double x,double y,int button){
  if(AstralLoom.click(owner,x,y,button))return true;
  if(!active(owner)||!UiStyle36.modern())return false;
  if(button!=0)return true;
  var screen=(net.minecraft.client.gui.screens.Screen)owner;
  var layout=Layout.of(screen.width,screen.height);var u=ui(owner);
  double a=(x-layout.x)/layout.scale,b=(y-layout.y)/layout.scale;
  u.draggedModel=null;
  for(Hit hit:u.hits)if(hit.has(a,b)){hit.action.run();return true;}
  for(ModelRegion model:u.models)if(model.contains(a,b)){u.draggedModel=model.key;break;}
  return true;
 }
 public static boolean dragPreview(Object owner,int button,double deltaX){
  var u=states.get(owner);
  if(button!=0||u==null||u.draggedModel==null||!active(owner)||!UiStyle36.modern())return false;
  var screen=(net.minecraft.client.gui.screens.Screen)owner;
  if(deltaX!=0){
   float delta=(float)(deltaX/Layout.of(screen.width,screen.height).scale);
   u.modelYaw.merge(u.draggedModel,delta,(current,change)->(current+change)%360);
  }
  return true;
 }
 public static boolean releasePreview(Object owner,int button){
  var u=states.get(owner);
  if(button!=0||u==null||u.draggedModel==null)return false;
  u.draggedModel=null;
  return true;
 }
}

