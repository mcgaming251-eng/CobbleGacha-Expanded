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

/** The gacha menu's state, mouse and data; ResonanceMenu draws it. The original screen owns networking, cooldowns and the animations. */
public final class WishHud30 {
 static final int INK=0xffe5e8df,MUTED=0xff91a4b6,GOLD=0xffd7c38a,CYAN=0xff85d6dd;
 static final Map<Object,Ui> states=new WeakHashMap<>();
 static final Map<String,Method> methods=new HashMap<>();
 static final Map<String,Field> fields=new HashMap<>();
 static final class Ui {
  String page="WISH";boolean pokemonRewards=true;Boolean companionRewards;int offset,poolPage;WishKind27 viewedWish;int upcomingSel,upcomingListPage;boolean upcomingPool;List<Hit> hits=new ArrayList<>();boolean failed;
  final ResonanceMenu.State resonance=new ResonanceMenu.State();
  final List<ModelRegion> models=new ArrayList<>();
  /** How far each model was turned: to the right, and its front downward. */
  final Map<ModelKey,float[]> turns=new HashMap<>();
  ModelKey draggedModel;
  /** How far the pressed model was dragged, which tells a click from a turn. */
  double dragged,dragX,dragY;
  /** Whether the banner looked at last has been chosen again. */
  boolean restored;
  /** The featured rewards in the order the banner page shows them: the large one, then the two behind it. */
  int[] order={0,1,2};int orderBanner=Integer.MIN_VALUE;
 }
 record ModelKey(int banner,String view,int index,String mode,String reward){}
 record ModelRegion(ModelKey key,Object entry,int x,int y,int width,int height){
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
 @SuppressWarnings("unchecked") static Map<Integer,Object> banners(){return (Map<Integer,Object>)get(BannerDirectHooks.class,"clientBanners");}
 @SuppressWarnings("unchecked") static List<Integer> order(){return (List<Integer>)get(BannerDirectHooks.class,"visibleBannerOrder");}
 @SuppressWarnings("unchecked") static List<Object> pool(int id){return ((Map<Integer,List<Object>>)get(BannerDirectHooks.class,"cachedPools")).getOrDefault(id,List.of());}
 static void icon(net.minecraft.client.gui.GuiGraphics g,net.minecraft.world.item.Item item,int x,int y){if(item!=null){g.renderItem(new net.minecraft.world.item.ItemStack(item),x,y);g.flush();}}
 static void preview(net.minecraft.client.gui.GuiGraphics g,Object entry,int x,int y,int w,int h,int id){
  preview(g,entry,x,y,w,h,id,null);
 }
 static void rotatablePreview(Ui u,int banner,String view,int index,net.minecraft.client.gui.GuiGraphics g,Object entry,int x,int y,int w,int h,int id){
  var key=new ModelKey(banner,view,index,WishClient27.state.mode,str(entry,"itemId"));
  if(preview(g,entry,x,y,w,h,id,u.turns.get(key)))u.models.add(new ModelRegion(key,entry,x,y,w,h));
 }
 /** The whole card around a model, which also takes clicks and drags. */
 static void card(Ui u,int banner,String view,int index,Object entry,int x,int y,int w,int h){
  u.models.add(new ModelRegion(new ModelKey(banner,view,index,WishClient27.state.mode,str(entry,"itemId")),entry,x,y,w,h));
 }
 /** A reward drawn with a stack of its own, such as the regional form the banner gives. */
 static void rotatableStack(Ui u,int banner,String view,int index,net.minecraft.client.gui.GuiGraphics g,Object entry,net.minecraft.world.item.ItemStack stack,int x,int y,int w,int h,int id){
  card(u,banner,view,index,entry,x,y,w,h);
  preview(g,(Boolean)get(entry,"pokemon"),stack,x,y,w,h,id,u.turns.get(u.models.getLast().key));
 }
 private static boolean preview(net.minecraft.client.gui.GuiGraphics g,Object entry,int x,int y,int w,int h,int id,float[] turn){
  if(!(invoke(entry,"getStack") instanceof net.minecraft.world.item.ItemStack stack)||stack.isEmpty())return false;
  return preview(g,(Boolean)get(entry,"pokemon"),stack,x,y,w,h,id,turn);
 }
 static boolean preview(net.minecraft.client.gui.GuiGraphics g,boolean pokemon,net.minecraft.world.item.ItemStack stack,int x,int y,int w,int h,int id,float[] turn){
  if(pokemon){
   if(!WishClient27.pokemonMode())return false;
   Preview p=new Preview(true,stack);
   FittedPokemonPreview.windowBackground(g,x,y,x+w,y+h,0,0,p);
   return FittedPokemonPreview.draw(g,p,x+w/2,y+h/2,Math.min(w,h),net.minecraft.Util.getMillis(),id,turn==null?0:turn[0],turn==null?0:turn[1]);
  }else{
   RewardModelPreview.draw(g,stack,x,y,w,h,turn==null?null:turn[0],turn==null?0:turn[1],1,0,0);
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
  try{if("IDLE".equals(String.valueOf(get(owner,"phase"))))MenuMusic.tick();
   else{net.minecraft.client.Minecraft.getInstance().getMusicManager().stopPlaying();if(GachaOptions.Switch.SKIP_OPENING.on())skipOpening(owner);}
  }catch(RuntimeException ignored){}
  if(AstralLoom.render(owner,g,mx,my))return true;
  if((!active(owner)&&!Cosmic33.transition)||(!UiStyle36.modern()&&!Cosmic33.transition))return false;
  var u=ui(owner);var screen=(net.minecraft.client.gui.screens.Screen)owner;var page=ResonanceKit.Page.of(screen.width,screen.height);u.hits.clear();u.models.clear();
  try{ResonanceMenu.render(owner,u,g,page,(mx-page.x())/page.scale(),(my-page.y())/page.scale());}
  catch(Exception | LinkageError e){u.failed=true;System.err.println("[CobbleGacha] New wish UI unavailable; restoring previous screen: "+e);e.printStackTrace();return false;}
  if(u.page.equals(RewardStatsPage.PAGE))ResonanceStats.tooltip(mx,my);
  return true;
 }
 /** The older animations have a skip button of their own; this presses it. */
 private static void skipOpening(Object owner){
  Object scene=((Map<?,?>)get(AstralPull65.class,"SCENES")).get(owner);if(scene!=null)set(scene,"skip",true);
 }
 /** Opens the menu on the banner the player looked at last, and keeps track of it. */
 static int remembered(Ui u,int selected){
  if(!GachaOptions.Switch.REMEMBER_BANNER.on())return selected;
  if(!u.restored&&!order().isEmpty()){
   u.restored=true;String last=GachaOptions.lastBanner();
   for(int id:order())if(banners().get(id)!=null&&str(banners().get(id),"id").equals(last))return id;
  }
  if(u.restored&&banners().get(selected)!=null)GachaOptions.lastBanner(str(banners().get(selected),"id"));
  return selected;
 }
 /** Makes a wish. A multi wish is asked about first when the player wants that. */
 static void pull(Object o,boolean multi,boolean confirmed){
  if(multi&&!confirmed&&GachaOptions.Switch.CONFIRM_MULTI.on()){var s=ui(o).resonance;s.dialog="MULTI";s.dialogAt=net.minecraft.Util.getMillis();return;}
  set(o,"multiMode",multi);if((Boolean)invoke(o,"canSpinWish"))invoke(o,"startSpin",PaymentType.WISH);}
 public static boolean click(Object owner,double x,double y,int button){
  if(AstralLoom.click(owner,x,y,button))return true;
  if(!active(owner)||!UiStyle36.modern())return false;
  var screen=(net.minecraft.client.gui.screens.Screen)owner;
  var layout=ResonanceKit.Page.of(screen.width,screen.height);var u=ui(owner);
  double a=(x-layout.x())/layout.scale(),b=(y-layout.y())/layout.scale();
  if(button==1){
   // Right click: a reward's stats, and back again from the stats page.
   if(u.page.equals(RewardStatsPage.PAGE)){RewardStatsPage.close(u);return true;}
   for(ModelRegion model:u.models)if(model.entry!=null&&model.contains(a,b)){RewardStatsPage.open(u,model.entry,model.key.banner);break;}
   return true;
  }
  if(button!=0)return true;
  u.draggedModel=null;u.dragged=0;u.dragX=a;u.dragY=b;
  ResonanceKit.press(a,b);
  for(Hit hit:List.copyOf(u.hits))if(hit.has(a,b)){hit.action.run();GachaOptions.click();return true;}
  for(ModelRegion model:u.models)if(model.contains(a,b)){u.draggedModel=model.key;break;}
  return true;
 }
 public static boolean dragPreview(Object owner,int button,double deltaX){
  var u=states.get(owner);
  if(button!=0||u==null||u.draggedModel==null||!active(owner)||!UiStyle36.modern())return false;
  var screen=(net.minecraft.client.gui.screens.Screen)owner;
  // The Fabric screen only passes the sideways movement on, so both directions are read from the mouse itself.
  var client=net.minecraft.client.Minecraft.getInstance();var layout=ResonanceKit.Page.of(screen.width,screen.height);
  double a=(client.mouseHandler.xpos()*screen.width/client.getWindow().getScreenWidth()-layout.x())/layout.scale();
  double b=(client.mouseHandler.ypos()*screen.height/client.getWindow().getScreenHeight()-layout.y())/layout.scale();
  double across=a-u.dragX,down=b-u.dragY;u.dragX=a;u.dragY=b;
  if(across!=0||down!=0){
   u.dragged+=Math.abs(across)+Math.abs(down);
   turn(u.turns.computeIfAbsent(u.draggedModel,key->new float[2]),across*.7,down*.7);
  }
  return true;
 }
 /** Turns a model with the mouse, all the way round both ways. Upside down, its near side still follows the mouse. */
 public static void turn(float[] turn,double across,double down){
  if(Math.cos(Math.toRadians(turn[1]))<0)across=-across;
  turn[0]=(float)((turn[0]+across)%360);turn[1]=(float)((turn[1]+down)%360);
 }
 public static boolean releasePreview(Object owner,int button){
  var u=states.get(owner);
  if(button!=0||u==null||u.draggedModel==null)return false;
  var key=u.draggedModel;u.draggedModel=null;
  // A click that did not turn a model brings it forward, in place of the large one.
  if(u.dragged<4&&u.page.equals("WISH")&&key.view.equals("WISH")&&key.banner==u.orderBanner)
   for(int i=1;i<u.order.length;i++)if(u.order[i]==key.index){u.order[i]=u.order[0];u.order[0]=key.index;break;}
  return true;
 }
}

