package com.cobbleserverutils.client;

import com.cobbleserverutils.GachaEntry;
import com.cobbleserverutils.GachaTier;
import com.cobbleserverutils.banner.BannerDirectHooks;
import com.cobbleserverutils.economy.Pity28;
import com.cobbleserverutils.economy.WishKind27;
import com.mojang.blaze3d.systems.RenderSystem;
import java.text.SimpleDateFormat;
import java.util.*;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;

/** Modern Details and History pages inside the wish screen's content panel (960x540 virtual canvas). */
final class ProgressPage71 {
 private static final int INK=0xffe1e9ea,MUTED=0xff8faebd,GOLD=0xffe6ce93,CYAN=0xff7fd9e3,ACC=0xff85d6dd,BASE=0xff0c1a27,SILVER=0xffc9d4dc;
 private static final String[] RARITY={"Common","Rare","Epic","Ultra","Legendary"};
 private static final String[] EMBLEM={"common","rare","epic","ultra","legendary"};
 private static final int[] RARITY_COLOR={0xff9fb3bf,0xff5fd0e6,0xffc38bff,0xffeccb6a,0xffff8f7a};
 private static final int[] FILTER_COLOR={0xffdccc98,0xff9ed8e5,0xffecc36c,0xffc3a3f2,0xff92dfb0};
 private static final int PER_PAGE=7;
 private static final Pattern MON=Pattern.compile("^(.+?) \\(Lv\\. ?(\\d+)\\)(.*?)(?:\\|\\s*IVs:?\\s*(.*))?$");
 private static final Pattern ITEM=Pattern.compile("^(\\d+)x (.+)$");
 private static final SimpleDateFormat WHEN=new SimpleDateFormat("dd/MM HH:mm");
 private static final Map<String,ResourceLocation> TEX=new HashMap<>();
 private static final Map<String,ItemStack> ITEM_CACHE=new HashMap<>();
 private static final Map<String,Object> MON_CACHE=new HashMap<>();
 private static Map<String,net.minecraft.world.item.Item> itemsByName;

 private ProgressPage71(){}

 // ---------- small drawing helpers ----------
 private static net.minecraft.client.gui.Font font(){return WishHud30.font();}
 private static int width(String s){return font().width(s);}
 private static void fill(GuiGraphics g,int x,int y,int w,int h,int c){if(w>0&&h>0)g.fill(x,y,x+w,y+h,c);}
 private static int alpha(int c,int a){return (Math.max(0,Math.min(255,a))<<24)|(c&0xffffff);}
 private static int mix(int c,double k){int out=0xff000000;for(int sh=16;sh>=0;sh-=8){int a=(c>>sh)&255,b=(BASE>>sh)&255;out|=((int)Math.round(b+(a-b)*k))<<sh;}return out;}
 private static void text(GuiGraphics g,String s,int x,int y,int c){g.drawString(font(),s,x,y,c,false);}
 private static void shadow(GuiGraphics g,String s,int x,int y,int c){g.drawString(font(),s,x,y,c,true);}
 private static void scaled(GuiGraphics g,String s,int x,int y,float k,int c){g.pose().pushPose();g.pose().translate(x,y,0);g.pose().scale(k,k,1);g.drawString(font(),s,0,0,c,true);g.pose().popPose();}
 private static String fit(String s,int w){return width(s)<=w?s:font().plainSubstrByWidth(s,Math.max(0,w-width("..")))+"..";}
 private static void hgrad(GuiGraphics g,int x,int y,int w,int h,int c0,int c1){
  int steps=Math.max(1,Math.min(32,w/4));
  for(int i=0;i<steps;i++){int x0=x+w*i/steps,x1=x+w*(i+1)/steps;double t=steps==1?0:(double)i/(steps-1);int a=(int)Math.round(((c0>>>24)&255)*(1-t)+((c1>>>24)&255)*t);g.fill(x0,y,x1,y+h,alpha(c0,a));}
 }
 private static void cutFill(GuiGraphics g,int x,int y,int w,int h,int c,int color){
  for(int i=0;i<c;i++){fill(g,x+c-i,y+i,w-2*(c-i),1,color);fill(g,x+c-i,y+h-1-i,w-2*(c-i),1,color);}
  fill(g,x,y+c,w,h-2*c,color);
 }
 private static void panel(GuiGraphics g,WishFrames.Family f,int x,int y,int w,int h,int body,int accent,float glow){cutFill(g,x+1,y+1,w-2,h-2,Math.min(5,h/3),body);WishFrames.frame(g,f,x,y,w,h,accent,glow);}
 private static int chipWidth(String label){return width(label)+14;}
 private static void chip(GuiGraphics g,String label,int x,int y,int color,boolean filled){
  int w=chipWidth(label);
  cutFill(g,x+1,y+1,w-2,13,3,filled?alpha(color,70):0xd0081016);WishFrames.frame(g,WishFrames.Family.COMPACT,x,y,w,15,color,filled);
  text(g,label,x+7,y+4,color);
 }
 private static void diamond(GuiGraphics g,int x,int y,int color){fill(g,x+2,y,2,1,color);fill(g,x+1,y+1,4,1,color);fill(g,x,y+2,6,2,color);fill(g,x+1,y+4,4,1,color);fill(g,x+2,y+5,2,1,color);}
 private static void heading(GuiGraphics g,String label,int x,int y,int w,int accent){
  diamond(g,x,y,accent);shadow(g,label,x+11,y-1,GOLD);int lx=x+15+width(label);WishFrames.divider(g,lx,y+1,x+w-lx,accent,.9f);
 }
 private static void blit(GuiGraphics g,String path,int x,int y,int size,int src){
  var loc=TEX.computeIfAbsent(path,p->p.contains(":")?ResourceLocation.parse(p):ResourceLocation.fromNamespaceAndPath("cobbleserverutils",p));
  g.flush();RenderSystem.enableBlend();RenderSystem.defaultBlendFunc();
  g.blit(loc,x,y,size,size,0f,0f,src,src,src,src);g.flush();RenderSystem.disableBlend();
 }
 private static void emblem(GuiGraphics g,int rank,int x,int y,int size){blit(g,"textures/gui/celestial31/icon52_"+EMBLEM[Math.max(0,Math.min(4,rank))]+".png",x,y,size,128);}
 private static void item(GuiGraphics g,ItemStack stack,int x,int y,int size){
  g.pose().pushPose();g.pose().translate(x,y,0);float k=size/16f;g.pose().scale(k,k,1);g.renderItem(stack,0,0);g.pose().popPose();g.flush();
 }
 private static void bullet(GuiGraphics g,int x,int y,int c){fill(g,x,y,1,7,c);fill(g,x+1,y+1,1,5,c);fill(g,x+2,y+2,1,3,c);fill(g,x+3,y+3,1,1,c);}

 // ---------- data helpers ----------
 private static int rank(String tier){
  try{return switch(GachaTier.valueOf(tier)){case RARO->1;case EPICO->2;case ULTRA->3;case LENDARIO->4;default->0;};}catch(Exception e){return 0;}
 }
 private static String wishName(String key){return key==null?"Legacy":ProgressClient28.name(key);}
 private static int wishColor(String key){if(key==null)return MUTED;for(int i=0;i<ProgressClient28.KEYS.length;i++)if(ProgressClient28.KEYS[i].equals(key))return FILTER_COLOR[i];return MUTED;}

 /** Whether the selected banner runs a 50/50 between its featured rewards and the rest of the tier. */
 private static boolean fifty(Object owner){
  try{int index=(Integer)WishHud30.get(owner,"cobbleBannerTest$selectedBanner");Object b=WishHud30.banners().get(index);return b!=null&&Boolean.TRUE.equals(WishHud30.get(b,"fiftyFifty"));}
  catch(Exception e){return WishClient27.pokemonMode();}
 }

 // =================================================================== DETAILS
 static void details(Object owner,WishHud30.Ui u,GuiGraphics g,int mx,int my){
  var state=(com.cobbleserverutils.GachaStateS2C)WishHud30.get(owner,"state");
  WishKind27 kind=WishClient27.selected(owner);
  var v=ProgressClient28.view();
  boolean pokemon=WishClient27.pokemonMode();
  int kindColor=0xff000000|kind.color;
  // ---- left column: cost and odds ----
  int L=296,LW=300;
  heading(g,"BANNER DETAILS",L,74,LW,ACC);
  panel(g,WishFrames.Family.COMPACT,L,88,LW,50,0xf0142739,kindColor,.55f);
  panel(g,WishFrames.Family.COMPACT,L+7,95,36,36,0xf0081016,kindColor,.8f);
  item(g,new ItemStack(com.cobbleserverutils.economy.WishTypes27.item(kind)),L+13,101,24);
  long cost=state.getCostWishes();
  int multi=Math.max(2,PackClient46.mult(state,owner));
  text(g,fit(kind.label,150),L+52,97,MUTED);
  scaled(g,cost+" per pull",L+52,110,1.5f,INK);
  String mLabel="x"+multi,mCost=(cost*multi)+" wishes";int mw=Math.max(width(mLabel),width(mCost));
  text(g,mLabel,L+LW-10-mw,97,MUTED);shadow(g,mCost,L+LW-10-mw,113,INK);
  int cx=L;
  String guarantee="x"+multi+" GUARANTEES RARE+";chip(g,guarantee,cx,146,CYAN,true);cx+=chipWidth(guarantee)+6;
  boolean fifty=fifty(owner);
  if(fifty)chip(g,"50/50 ON",cx,146,GOLD,false);
  heading(g,"ODDS PER PULL",L,174,LW,ACC);
  double[] odds={0,state.getChanceRare(),state.getChanceEpic(),state.getChanceUltra(),state.getChanceLegendary()};
  odds[0]=Math.max(0,100-odds[1]-odds[2]-odds[3]-odds[4]);
  for(int i=0;i<5;i++){
   int r=4-i,y=188+i*33,c=RARITY_COLOR[r];
   fill(g,L,y,LW,28,0xc0142739);fill(g,L,y,2,28,c);
   emblem(g,r,L+6,y+2,14);
   shadow(g,RARITY[r],L+25,y+5,INK);
   String pct=Gallery32.rate(odds[r]);shadow(g,pct,L+LW-8-width(pct),y+5,c);
   WishFrames.meter(g,L+4,y+15,LW-8,12,(float)Math.max(odds[r]>0?.02:0,Math.sqrt(odds[r]/100d)),c);
  }
  text(g,"Bars use a square-root scale so rare odds stay visible.",L,356,MUTED);
  // ---- right column: pity ----
  int R=616,RW=312;
  if(v==null){heading(g,"PITY",R,74,RW,ACC);text(g,"Waiting for pity settings...",R,92,MUTED);return;}
  boolean global=v.settings.mode.equals("GLOBAL");
  String key=global?"GLOBAL":kind.name();
  String scope=global?"SHARED GLOBALLY":kind.label.toUpperCase(Locale.ROOT);
  int sw=chipWidth(scope);
  heading(g,"PITY",R,74,RW-sw-8,ACC);chip(g,scope,R+RW-sw,67,global?0xff8fe0b0:kindColor,true);
  int[] counts=v.counters.getOrDefault(key,new int[3]),limits=Pity28.limits(v.settings,key,new int[]{10,56,111});
  for(int i=0;i<3;i++){
   int r=i+2,y=88+i*70,c=RARITY_COLOR[r],cur=counts[i],lim=Math.max(1,limits[i]);
   panel(g,WishFrames.Family.COMPACT,R,y,RW,62,0xf0142739,c,.75f);
   emblem(g,r,R+10,y+13,36);
   shadow(g,RARITY[r].toUpperCase(Locale.ROOT),R+56,y+10,c);
   scaled(g,cur+" / "+lim,R+56,y+23,1.5f,INK);
   int left=Math.max(0,lim-cur);
   String hint=left==0?"Guaranteed next pull":left+" more pulls to guarantee";
   if(width(hint)>RW-56-10-width(RARITY[r].toUpperCase(Locale.ROOT))-12)hint=left==0?"Next pull":left+" more pulls";
   text(g,hint,R+RW-10-width(hint),y+11,MUTED);
   WishFrames.meter(g,R+52,y+42,RW-60,14,Math.min(1f,(float)cur/lim),c);
  }
  panel(g,WishFrames.Family.COMPACT,R,300,RW,74,0xc00f2131,SILVER,.35f);
  List<String> rules=new ArrayList<>(List.of("Each rarity keeps its own counter.","Pulling that rarity resets only its counter."));
  if(fifty)rules.add("Lose a 50/50 and the next featured is guaranteed.");
  for(int i=0;i<rules.size();i++){int y=312+i*20;bullet(g,R+12,y,CYAN);text(g,fit(rules.get(i),RW-36),R+22,y,MUTED);}
 }

 // =================================================================== HISTORY
 private record Row(String name,String detail,boolean shiny,boolean pokemon,String itemName){}
 private static Row parse(String desc){
  String d=desc==null?"":desc.replaceAll("§.","").trim();
  boolean shiny=d.toUpperCase(Locale.ROOT).contains("SHINY");
  Matcher m=MON.matcher(d);
  if(m.matches()){
   String detail="Lv. "+m.group(2)+(m.group(4)!=null&&!m.group(4).isBlank()?"  -  IVs "+m.group(4).trim():"");
   return new Row(m.group(1).trim(),detail,shiny,true,m.group(1).trim());
  }
  Matcher it=ITEM.matcher(d);
  return new Row(d,"",shiny,false,it.matches()?it.group(2).trim():d);
 }
 private static ItemStack itemFor(String name){
  return ITEM_CACHE.computeIfAbsent(name.toLowerCase(Locale.ROOT),n->{
   if(itemsByName==null){
    itemsByName=new HashMap<>();
    for(var it:net.minecraft.core.registries.BuiltInRegistries.ITEM){try{itemsByName.putIfAbsent(new ItemStack(it).getHoverName().getString().toLowerCase(Locale.ROOT),it);}catch(Exception ignored){}}
   }
   var it=itemsByName.get(n);return it==null?ItemStack.EMPTY:new ItemStack(it);
  });
 }
 private static Object monFor(String name){
  return MON_CACHE.computeIfAbsent(name.toLowerCase(Locale.ROOT),n->{
   try{Object s=WishHud30.invoke(BannerDirectHooks.class,"createPokemonStackFromId",n.replaceAll("[^a-z0-9]",""));return s instanceof ItemStack st&&!st.isEmpty()?st:ItemStack.EMPTY;}catch(Exception e){return ItemStack.EMPTY;}
  });
 }
 /** A 2D sprite for a species if a resource pack supplies one, at textures/gui/pokemon/<species>[_shiny].png. */
 private static final Map<String,Optional<net.minecraft.resources.ResourceLocation>> SPRITES=new HashMap<>();
 private static Optional<net.minecraft.resources.ResourceLocation> sprite(String name,boolean shiny){
  String species=name.toLowerCase(Locale.ROOT).replaceAll("[^a-z0-9]","");
  return SPRITES.computeIfAbsent(species+(shiny?"_shiny":""),key->{
   var resources=net.minecraft.client.Minecraft.getInstance().getResourceManager();
   for(String file:shiny?new String[]{species+"_shiny",species}:new String[]{species}){
    var id=net.minecraft.resources.ResourceLocation.fromNamespaceAndPath("cobbleserverutils","textures/gui/pokemon/"+file+".png");
    if(resources.getResource(id).isPresent())return Optional.of(id);
   }
   return Optional.empty();
  });
 }
 private static void rewardIcon(GuiGraphics g,Row row,int rank,int x,int y,int seed){
  try{
   if(row.pokemon()){
    var art=sprite(row.itemName(),row.shiny());
    if(art.isPresent()){
     g.flush();RenderSystem.enableBlend();g.blit(art.get(),x+1,y+1,0,0f,0f,19,19,19,19);g.flush();return;
    }
    if(monFor(row.itemName()) instanceof ItemStack st&&!st.isEmpty()){
     // The page is drawn on a scaled canvas, and the scissor takes screen coordinates.
     BackgroundClip43.begin(g,x,y,21,21);
     boolean ok;
     try{ok=com.cobbleserverutils.compat.FittedPokemonPreview.draw(g,new WishHud30.Preview(true,st),x+10,y+20,20,net.minecraft.Util.getMillis(),seed,0f);}
     finally{g.disableScissor();}
     if(ok)return;
    }
   }else{ItemStack st=itemFor(row.itemName());if(!st.isEmpty()){item(g,st,x+2,y+2,16);return;}}
  }catch(Exception ignored){}
  emblem(g,rank,x+2,y+2,17);
 }

 static void history(Object owner,WishHud30.Ui u,GuiGraphics g,int mx,int my){
  int L=292,RW=636;
  // filters
  for(int i=0;i<5;i++){
   int fx=L+i*124,c=FILTER_COLOR[i];boolean on=ProgressClient28.KEYS[i].equals(ProgressClient28.filter),hover=mx>=fx&&mx<fx+118&&my>=68&&my<90;
   panel(g,WishFrames.Family.COMPACT,fx,68,118,22,on?mix(c,.22):0xff0a1520,c,on?1f:hover?.7f:.35f);
   String n=ProgressClient28.name(ProgressClient28.KEYS[i]);shadow(g,n,fx+59-width(n)/2,75,on||hover?c:MUTED);
   final int k=i;u.hits.add(new WishHud30.Hit(fx,68,118,22,()->{ProgressClient28.filter=ProgressClient28.KEYS[k];ProgressClient28.page=0;}));
  }
  List<GachaEntry> list=ProgressClient28.entries();
  var v=ProgressClient28.view();
  long total=v==null?list.size():v.totals.getOrDefault(ProgressClient28.filter,(long)list.size());
  int legend=0,shiny=0,ultra=0,since=-1;
  for(int i=list.size()-1;i>=0;i--){GachaEntry e=list.get(i);int r=rank(e.getTier());if(r==4){legend++;if(since<0)since=list.size()-1-i;}if(r==3)ultra++;if(e.getDesc().toUpperCase(Locale.ROOT).contains("SHINY"))shiny++;}
  boolean pokemon=WishClient27.pokemonMode();
  String[][] stats={
   {"textures/gui/celestial31/icon52_wish.png","TOTAL PULLS",Long.toString(total)},
   {"textures/gui/celestial31/icon52_legendary.png","LEGENDARY",Integer.toString(legend)},
   pokemon?new String[]{"cobblemon:textures/gui/summary/icon_shiny.png","SHINY",Integer.toString(shiny)}:new String[]{"textures/gui/celestial31/icon52_ultra.png","ULTRA RARE",Integer.toString(ultra)},
   {"textures/gui/upcoming/pity.png","LAST LEGENDARY",since<0?"None yet":since==0?"Latest pull":since+(since==1?" pull ago":" pulls ago")}};
  int[] statColor={ACC,RARITY_COLOR[4],pokemon?0xffffe27a:RARITY_COLOR[3],RARITY_COLOR[4]};
  for(int i=0;i<4;i++){
   int x=L+i*160;
   panel(g,WishFrames.Family.COMPACT,x,98,152,34,0xf0142739,statColor[i],.5f);
   String path=stats[i][0];blit(g,path,x+8,107,18,path.startsWith("cobblemon:")||path.contains("/upcoming/")?16:128);
   text(g,stats[i][1],x+33,104,MUTED);shadow(g,fit(stats[i][2],112),x+33,117,INK);
  }
  // rows
  int pages=Math.max(1,(list.size()+PER_PAGE-1)/PER_PAGE);ProgressClient28.page=Math.min(ProgressClient28.page,pages-1);
  if(list.isEmpty())text(g,"No recorded pulls for "+ProgressClient28.name(ProgressClient28.filter)+" yet.",L+8,150,MUTED);
  for(int row=0;row<PER_PAGE;row++){
   int idx=list.size()-1-ProgressClient28.page*PER_PAGE-row;if(idx<0)break;
   GachaEntry e=list.get(idx);int r=rank(e.getTier()),c=RARITY_COLOR[r],y=140+row*33;boolean hi=r>=3;
   Row info=parse(e.getDesc());
   fill(g,L,y,RW,29,hi?0xff132636:(row%2==0?0xff0f1f2d:0xff0c1a27));
   if(hi){hgrad(g,L+2,y,260,29,alpha(c,70),alpha(c,0));WishFrames.frame(g,WishFrames.Family.COMPACT,L,y,RW,29,c,.85f);}
   fill(g,L,y,2,29,c);
   cutFill(g,L+6,y+4,21,21,3,0xf0081016);
   rewardIcon(g,info,r,L+6,y+4,idx);
   // right-hand group, laid out right to left so nothing overlaps
   int rx=L+RW-10;
   String when=WHEN.format(new Date(e.getTime()));rx-=width(when);text(g,when,rx,y+11,MUTED);rx-=12;
   String wish=wishName(e.wishType28);rx-=width(wish);text(g,wish,rx,y+11,wishColor(e.wishType28));rx-=12;
   String rl=r==3?"ULTRA RARE":RARITY[r].toUpperCase(Locale.ROOT);rx-=chipWidth(rl);chip(g,rl,rx,y+7,c,hi);rx-=6;
   if(info.shiny()){rx-=chipWidth("SHINY");chip(g,"SHINY",rx,y+7,0xffffe27a,true);rx-=6;}
   int nameW=rx-(L+34)-6;
   if(info.detail().isEmpty())shadow(g,fit(info.name(),nameW),L+34,y+11,INK);
   else{shadow(g,fit(info.name(),nameW),L+34,y+5,INK);text(g,fit(info.detail(),nameW),L+34,y+17,MUTED);}
  }
  WishHud30.button(u,g,L,376,44,22,"<",CYAN,true,mx,my,()->ProgressClient28.page=Math.max(0,ProgressClient28.page-1));
  WishHud30.button(u,g,L+RW-44,376,44,22,">",CYAN,true,mx,my,()->ProgressClient28.page=Math.min(Math.max(0,(ProgressClient28.entries().size()-1)/PER_PAGE),ProgressClient28.page+1));
  String pg="PAGE "+(ProgressClient28.page+1)+" / "+pages;shadow(g,pg,L+RW/2-width(pg)/2,383,MUTED);
 }
}
