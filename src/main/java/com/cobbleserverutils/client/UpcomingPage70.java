package com.cobbleserverutils.client;

import com.cobbleserverutils.banner.BannerDirectHooks;
import com.cobbleserverutils.economy.Pity28;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Instant;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.*;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.resources.ResourceLocation;

/** Full-page Upcoming tab of the modern wish screen (960x540 virtual canvas). */
final class UpcomingPage70 {
 private static final int INK=0xffe1e9ea,MUTED=0xff8faebd,GOLD=0xffe6ce93,CYAN=0xff7fd9e3,BASE=0xff0c1a27,RATE_GOLD=0xffffc857;
 private static final int X0=98,LY=96,CARD_W=262,CARD_H=96,CARD_STEP=103,PER_PAGE=4;
 private static final int DX=374,DY=96,DW=570,DH=430;
 private static final DateTimeFormatter WHEN=DateTimeFormatter.ofPattern("EEE d MMM  HH:mm",Locale.ENGLISH);
 private static final String[] TIERS={"","Common","Rare","Epic","Ultra","Legendary"};
 private static final int[] TIER_COLORS={0,0xff6f8796,0xff5fb6e6,0xffc38bff,0xffeba35f,0xffffc857};
 private static final Map<String,ResourceLocation> ICONS=new HashMap<>();
 private static Set<String> reminders;

 private UpcomingPage70(){}

 // ---------- data ----------
 @SuppressWarnings("unchecked") static List<Object> list(){return (List<Object>)WishHud30.get(BannerDirectHooks.class,"upcomingBanners");}
 private static String id(Object b){return WishHud30.str(b,"id");}
 private static int index(Object b){return (Integer)WishHud30.get(b,"index");}
 private static int accent(Object b){return 0xff000000|(Integer)WishHud30.get(b,"accent");}
 private static long remaining(Object b){return (Long)WishHud30.invoke(b,"remaining");}
 private static long duration(Object b){return (Long)WishHud30.get(b,"durationMs");}
 private static boolean waiting(Object b){return (Boolean)WishHud30.get(b,"waiting")&&remaining(b)<=0;}
 private static List<Object> pool(Object b){return WishHud30.pool(-1-index(b));}
 private static String countdown(Object b){return waiting(b)?"WAITING FOR SLOT":"STARTS IN "+WishHud30.time(remaining(b));}
 private static String when(long epochMs){return WHEN.format(Instant.ofEpochMilli(epochMs).atZone(ZoneId.systemDefault()));}
 private static String days(long ms){long h=Math.max(0,ms/3_600_000L);return h>=48?(h/24)+" days":h>=24?"1 day":h+"h";}
 private static List<String> rateupIds(Object b){List<String> out=new ArrayList<>();for(String raw:WishHud30.str(b,"rateups").split(",")){String s=raw.trim();if(!s.isEmpty())out.add(s);}return out;}

 // ---------- reminders (the server sends the chat message; this only remembers the toggle) ----------
 private static Path reminderFile(){return net.minecraft.client.Minecraft.getInstance().gameDirectory.toPath().resolve("config/cobbleserverutils-client-reminders.txt");}
 private static Set<String> reminders(){
  if(reminders==null){reminders=new LinkedHashSet<>();try{Path p=reminderFile();if(Files.exists(p))for(String line:Files.readAllLines(p))if(!line.isBlank())reminders.add(line.trim());}catch(Exception ignored){}}
  return reminders;
 }
 private static void saveReminders(){
  try{Set<String> live=new HashSet<>();for(Object b:list())live.add(id(b).toLowerCase(Locale.ROOT));reminders().retainAll(live);Path p=reminderFile();Files.createDirectories(p.getParent());Files.write(p,reminders());}catch(Exception ignored){}
 }
 private static void command(String text){var player=net.minecraft.client.Minecraft.getInstance().player;if(player!=null)player.connection.sendCommand(text);}
 private static void toggleReminder(Object b){String key=id(b).toLowerCase(Locale.ROOT);if(!reminders().remove(key))reminders().add(key);saveReminders();command("gacharemind toggle "+id(b));}
 private static void remindAll(){for(Object b:list())reminders().add(id(b).toLowerCase(Locale.ROOT));saveReminders();command("gacharemind all");}

 // ---------- drawing helpers ----------
 private static void fill(GuiGraphics g,int x,int y,int w,int h,int c){if(w>0&&h>0)g.fill(x,y,x+w,y+h,c);}
 private static int alpha(int c,int a){return (Math.max(0,Math.min(255,a))<<24)|(c&0xffffff);}
 private static int mix(int c,double k){int out=0xff000000;for(int sh=16;sh>=0;sh-=8){int a=(c>>sh)&255,b=(BASE>>sh)&255;out|=((int)Math.round(b+(a-b)*k))<<sh;}return out;}
 private static void hgrad(GuiGraphics g,int x,int y,int w,int h,int c0,int c1){
  int steps=Math.max(1,Math.min(32,w/4));
  for(int i=0;i<steps;i++){int x0=x+w*i/steps,x1=x+w*(i+1)/steps;double t=steps==1?0:(double)i/(steps-1);int a=(int)Math.round(((c0>>>24)&255)*(1-t)+((c1>>>24)&255)*t);g.fill(x0,y,x1,y+h,alpha(c0,a));}
 }
 private static void cutFill(GuiGraphics g,int x,int y,int w,int h,int c,int color){
  for(int i=0;i<c;i++){fill(g,x+c-i,y+i,w-2*(c-i),1,color);fill(g,x+c-i,y+h-1-i,w-2*(c-i),1,color);}
  fill(g,x,y+c,w,h-2*c,color);
 }
 private static void cutBorder(GuiGraphics g,int x,int y,int w,int h,int c,int color){
  fill(g,x+c,y,w-2*c,1,color);fill(g,x+c,y+h-1,w-2*c,1,color);fill(g,x,y+c,1,h-2*c,color);fill(g,x+w-1,y+c,1,h-2*c,color);
  for(int i=0;i<c;i++){fill(g,x+c-1-i,y+i+1,1,1,color);fill(g,x+w-c+i,y+i+1,1,1,color);fill(g,x+c-1-i,y+h-2-i,1,1,color);fill(g,x+w-c+i,y+h-2-i,1,1,color);}
 }
 private static void frame(GuiGraphics g,int x,int y,int w,int h,int accent,int c,int body,boolean selected){cutFill(g,x,y,w,h,c,body);}
 private static void chip(GuiGraphics g,String label,int x,int y,int color,boolean filled){
  int w=WishHud30.font().width(label)+14;
  cutFill(g,x+1,y+1,w-2,13,3,filled?alpha(color,70):0xd0081016);WishFrames.frame(g,WishFrames.Family.COMPACT,x,y,w,15,color,filled);
  g.drawString(WishHud30.font(),label,x+7,y+4,color,false);
 }
 private static int chipWidth(String label){return WishHud30.font().width(label)+14;}
 private static void diamond(GuiGraphics g,int x,int y,int color){fill(g,x+2,y,2,1,color);fill(g,x+1,y+1,4,1,color);fill(g,x,y+2,6,2,color);fill(g,x+1,y+4,4,1,color);fill(g,x+2,y+5,2,1,color);}
 private static void heading(GuiGraphics g,String label,int x,int y,int w,int accent){
  diamond(g,x,y,accent);WishHud30.text(g,label,x+11,y-1,GOLD);int lx=x+15+WishHud30.font().width(label);WishFrames.divider(g,lx,y+1,x+w-lx,accent,.9f);
 }
 private static void clock(GuiGraphics g,int x,int y,int c){fill(g,x+2,y,5,1,c);fill(g,x+2,y+8,5,1,c);fill(g,x,y+2,1,5,c);fill(g,x+8,y+2,1,5,c);fill(g,x+1,y+1,1,1,c);fill(g,x+7,y+1,1,1,c);fill(g,x+1,y+7,1,1,c);fill(g,x+7,y+7,1,1,c);fill(g,x+4,y+2,1,3,c);fill(g,x+4,y+4,2,1,c);}
 private static void stack(GuiGraphics g,int x,int y,int c){for(int i=0;i<3;i++)fill(g,x,y+6-i*3,9,2,c);}
 private static void bell(GuiGraphics g,int x,int y,int c){fill(g,x+3,y,3,1,c);fill(g,x+2,y+1,5,4,c);fill(g,x+1,y+5,7,2,c);fill(g,x+3,y+8,3,1,c);}
 private static void icon(GuiGraphics g,String name,int x,int y,int size){
  var loc=ICONS.computeIfAbsent(name,n->ResourceLocation.fromNamespaceAndPath("cobbleserverutils","textures/gui/upcoming/"+n+".png"));
  g.flush();com.mojang.blaze3d.systems.RenderSystem.enableBlend();com.mojang.blaze3d.systems.RenderSystem.defaultBlendFunc();
  g.blit(loc,x,y,size,size,0f,0f,16,16,16,16);g.flush();com.mojang.blaze3d.systems.RenderSystem.disableBlend();
 }
 private static void art(GuiGraphics g,Object b,int x,int y,int w,int h){
  // Same art as the live banner list: the banner's own New UI background (uploads included), then its legacy art.
  var saved=WishClient27.state.backgrounds==null?null:WishClient27.state.backgrounds.get(id(b));
  if(saved!=null&&saved.modern!=null&&saved.modern.asset!=null&&saved.modern.asset.startsWith("upload:")){
   try{BackgroundClient39.draw(g,saved.modern,x,y,w,h,false);return;}catch(RuntimeException ignored){}
  }
  String tex=WishHud30.str(b,"texture");
  if(BackgroundClient39.legacy(g,tex,x,y,w,h))return;
  if(!tex.isBlank())WishHud30.invoke(BannerDirectHooks.class,"drawBannerTexture",g,tex,x,y,w,h);else fill(g,x,y,w,h,mix(accent(b),.3));
 }
 private static void ring(GuiGraphics g,int cx,int cy,int rx,int ry,int color){for(int a=0;a<360;a+=3){double r=Math.toRadians(a);fill(g,(int)Math.round(cx+rx*Math.cos(r)),(int)Math.round(cy+ry*Math.sin(r)),2,1,color);}}
 private static void button(WishHud30.Ui u,GuiGraphics g,int x,int y,int w,int h,String label,boolean primary,boolean enabled,int mx,int my,Runnable run){WishHud30.button(u,g,x,y,w,h,label,primary?WishHud30.CYAN:WishHud30.GOLD,enabled,mx,my,run);}
 private static String fit(String s,int w){return WishHud30.font().plainSubstrByWidth(s,w);}

 // ---------- page ----------
 static void draw(Object owner,WishHud30.Ui u,GuiGraphics g,int mx,int my){
  var all=list();
  int pages=Math.max(1,(all.size()+PER_PAGE-1)/PER_PAGE);
  u.upcomingSel=Math.max(0,Math.min(u.upcomingSel,Math.max(0,all.size()-1)));
  u.upcomingListPage=Math.max(0,Math.min(u.upcomingListPage,pages-1));

  g.pose().pushPose();g.pose().translate(X0,52,0);g.pose().scale(1.6f,1.6f,1);WishHud30.text(g,"UPCOMING BANNERS",0,0,GOLD);g.pose().popPose();
  clock(g,X0,70,CYAN);
  String sub=all.isEmpty()?"No banners are scheduled right now.":all.size()+(all.size()==1?" banner":" banners")+" scheduled.  Next rotation "+(waiting(all.getFirst())?"is waiting for a free slot.":"in "+WishHud30.time(remaining(all.getFirst()))+".");
  WishHud30.text(g,sub,X0+14,71,MUTED);
  button(u,g,788,50,156,24,"Remind me of all",false,!all.isEmpty(),mx,my,UpcomingPage70::remindAll);
  WishFrames.divider(g,X0,86,846,GOLD,.8f);
  if(all.isEmpty()){frame(g,X0,LY,846,120,CYAN,10,0xf00f2131,false);WishFrames.frame(g,WishFrames.Family.STAGE,X0,LY,846,120,CYAN,false);WishHud30.text(g,"Check back later. New banners appear here as soon as they are scheduled.",X0+20,LY+54,MUTED);return;}

  // banner list
  for(int i=0;i<PER_PAGE;i++){
   int at=u.upcomingListPage*PER_PAGE+i;if(at>=all.size())break;
   Object b=all.get(at);int y=LY+i*CARD_STEP,acc=accent(b);boolean on=at==u.upcomingSel;
   frame(g,X0,y,CARD_W,CARD_H,acc,9,alpha(mix(acc,on?.16:.08),0xf0),on);
   hgrad(g,X0+2,y+2,150,CARD_H-4,alpha(acc,on?60:26),alpha(acc,0));
   int ax=X0+12,ay=y+12;
   cutFill(g,ax-3,ay-3,104,70,4,alpha(acc,on?90:40));art(g,b,ax,ay,98,64);WishFrames.frame(g,WishFrames.Family.COMPACT,ax-3,ay-3,104,70,on?acc:WishFrames.SILVER,on);
   for(int k=0;k<3;k++)fill(g,ax+4+k*30,ay+72,26,3,mix(acc,on?.55:.3));
   WishFrames.frame(g,WishFrames.Family.CARD,X0,y,CARD_W,CARD_H,on?acc:WishFrames.SILVER,on);
   WishHud30.text(g,fit(WishHud30.str(b,"name"),136),X0+120,y+12,on?0xfff2f4ee:0xffc9d5d8);
   chip(g,fit(countdown(b),118),X0+120,y+27,CYAN,on);
   clock(g,X0+120,y+50,MUTED);WishHud30.text(g,fit(waiting(b)?"Starts when a slot opens":when(System.currentTimeMillis()+remaining(b)),126),X0+133,y+51,MUTED);
   int rateups=Math.max(rateupIds(b).size(),Gallery32.featured(pool(b)).size());
   stack(g,X0+120,y+66,MUTED);WishHud30.text(g,fit(rateups+" rate-up"+(rateups==1?"":"s")+"  -  "+days(duration(b)),126),X0+133,y+67,MUTED);
   if(reminders().contains(id(b).toLowerCase(Locale.ROOT)))bell(g,X0+CARD_W-20,y+12,GOLD);
   if(on)for(int k=0;k<8;k++)fill(g,X0+CARD_W+2+k,y+CARD_H/2-7+k,1,15-2*k,acc);
   final int pick=at;u.hits.add(new WishHud30.Hit(X0,y,CARD_W,CARD_H,()->{if(u.upcomingSel!=pick){u.upcomingSel=pick;u.upcomingPool=false;u.poolPage=0;}}));
  }
  if(pages>1){
   int py=LY+PER_PAGE*CARD_STEP+2;
   button(u,g,X0,py,40,22,"<",false,u.upcomingListPage>0,mx,my,()->u.upcomingListPage--);
   String label=(u.upcomingListPage+1)+" / "+pages;WishHud30.text(g,label,X0+CARD_W/2-WishHud30.font().width(label)/2,py+7,MUTED);
   button(u,g,X0+CARD_W-40,py,40,22,">",false,u.upcomingListPage+1<pages,mx,my,()->u.upcomingListPage++);
  }

  // detail panel
  Object b=all.get(u.upcomingSel);int acc=accent(b);var entries=pool(b);
  frame(g,DX,DY,DW,DH,acc,12,0xf20c1b29,true);WishFrames.frame(g,WishFrames.Family.STAGE,DX,DY,DW,DH,acc,true);
  double t=CelestialSkin31.clock();
  for(int k=0;k<18;k++){float sx=DX+20+(k*197)%(DW-40),sy=DY+140+(k*89)%(DH-190);float a=(float)(.18+.14*Math.sin(t*1.3+k*1.7));CelestialSkin31.texture(g,"star_04",sx,sy,k%5==0?7:4,k%5==0?7:4,a,0x9fc4d8,0);}

  int hx=DX+8,hy=DY+8,hw=DW-16,hh=120;
  art(g,b,hx,hy,hw,hh);
  hgrad(g,hx,hy,360,hh,0xf40a1420,0x000a1420);
  g.fillGradient(hx,hy+80,hx+hw,hy+hh,0x000c1b29,0xff0c1b29);
  WishFrames.frame(g,WishFrames.Family.COMPACT,hx,hy,hw,hh,acc,.8f);
  chip(g,"LIMITED BANNER",hx+14,hy+12,acc,true);
  String name=fit(WishHud30.str(b,"name"),260);
  g.pose().pushPose();g.pose().translate(hx+14,hy+32,0);g.pose().scale(2,2,1);WishHud30.text(g,name,0,0,0xfff2f4ee);g.pose().popPose();
  int nameW=WishHud30.font().width(name)*2;fill(g,hx+14,hy+53,nameW,2,acc);fill(g,hx+14,hy+53,Math.min(40,nameW),2,0xffffffff);
  String cd=countdown(b);chip(g,cd,hx+14,hy+62,CYAN,true);
  String partner=alongside(all,b);if(partner!=null)chip(g,fit("Runs alongside "+partner,hw-60-chipWidth(cd)),hx+22+chipWidth(cd),hy+62,MUTED,false);
  clock(g,hx+14,hy+88,INK);
  long start=System.currentTimeMillis()+remaining(b);
  WishHud30.text(g,waiting(b)?"Starts as soon as a banner slot opens  ("+days(duration(b))+")":when(start)+"   ->   "+when(start+duration(b))+"   ("+days(duration(b))+")",hx+28,hy+89,INK);

  int ry=DY+140;
  if(u.upcomingPool)fullPool(u,g,b,entries,acc,ry,mx,my);
  else{rateUps(u,g,b,entries,acc,ry);details(owner,g,b,entries,acc,ry+150);odds(g,entries,acc,ry+208);}

  WishFrames.divider(g,DX+18,DY+DH-48,DW-36,acc,.7f);
  boolean reminded=reminders().contains(id(b).toLowerCase(Locale.ROOT));
  button(u,g,DX+18,DY+DH-38,176,25,reminded?"Reminder set  /  Cancel":"Remind me when live",!reminded,true,mx,my,()->toggleReminder(b));
  button(u,g,DX+204,DY+DH-38,156,25,u.upcomingPool?"Back to details":"Preview full pool",false,!entries.isEmpty(),mx,my,()->{u.upcomingPool=!u.upcomingPool;u.poolPage=0;});
  WishHud30.text(g,entries.isEmpty()?"Pool is announced closer to launch.":"Rates are final once it goes live.",DX+372,DY+DH-29,MUTED);
 }

 private static String alongside(List<Object> all,Object b){
  long start=remaining(b);
  for(Object o:all)if(o!=b&&Math.abs(remaining(o)-start)<60_000L&&!waiting(o)&&!waiting(b))return WishHud30.str(o,"name");
  return null;
 }

 private static void rateUps(WishHud30.Ui u,GuiGraphics g,Object b,List<Object> entries,int acc,int ry){
  var featured=Gallery32.featured(entries);
  List<String> ids=rateupIds(b);
  int count=featured.isEmpty()?Math.min(3,ids.size()):featured.size();
  heading(g,"RATE-UP",DX+18,ry,170,acc);
  if(count==0){WishHud30.text(g,"No featured rewards announced yet.",DX+200,ry,MUTED);return;}
  WishHud30.text(g,"Featured rewards get a boosted share of their tier.",DX+200,ry,MUTED);
  double t=CelestialSkin31.clock();
  for(int i=0;i<count;i++){
   int x=DX+18+i*180,y=ry+14,w=170,h=128;
   frame(g,x,y,w,h,RATE_GOLD,7,0xf0142739,false);WishFrames.frame(g,WishFrames.Family.CARD,x,y,w,h,RATE_GOLD,.75f);
   CelestialSkin31.texture(g,"light_01",x+w/2f-60,y+8,120,80,.55f,acc&0xffffff,0);
   for(int k=0;k<6;k++){float a=(float)(.25+.2*Math.sin(t*1.6+k*2.1+i));CelestialSkin31.texture(g,"star_04",x+14+(k*53+i*17)%(w-28),y+10+(k*31)%60,5,5,a,0xffe3a0,0);}
   for(int k=0;k<3;k++)ring(g,x+w/2,y+79,30+k*6,4+k,alpha(RATE_GOLD,150-k*45));
   String title;String rate=null;int rank=5;String tier="LEGENDARY";
   if(!featured.isEmpty()){
    Object entry=featured.get(i);
    WishHud30.rotatablePreview(u,-1-index(b),"UPCOMING",i,g,entry,x+20,y+8,w-40,78,index(b)*7+i);
    title=WishHud30.rewardName(entry);rate=Gallery32.rate((Double)WishHud30.get(entry,"rate"));rank=(Integer)WishHud30.get(entry,"rank");tier=WishHud30.str(entry,"tier");
   }else{
    String sid=ids.get(i);
    if(WishClient27.pokemonMode()&&WishHud30.invoke(BannerDirectHooks.class,"createPokemonStackFromId",sid) instanceof net.minecraft.world.item.ItemStack stack&&!stack.isEmpty()){
     var key=new WishHud30.ModelKey(-1-index(b),"UPCOMING",i,WishClient27.state.mode,sid);
     Float yaw=u.modelYaw.get(key);
     try{
      if(com.cobbleserverutils.compat.FittedPokemonPreview.draw(g,new WishHud30.Preview(true,stack),x+w/2,y+47,78,net.minecraft.Util.getMillis(),index(b)*7+i,yaw==null?0:yaw))
       u.models.add(new WishHud30.ModelRegion(key,x+20,y+8,w-40,78));
     }catch(RuntimeException ignored){}
    }
    title=sid.substring(sid.lastIndexOf(':')+1).replace('_',' ');title=title.isEmpty()?sid:Character.toUpperCase(title.charAt(0))+title.substring(1);
   }
   cutFill(g,x+6,y+92,w-12,30,4,0xe0091520);fill(g,x+6,y+92,3,30,RATE_GOLD);
   int rateW=rate==null?0:WishHud30.font().width(rate)+6;
   WishHud30.text(g,fit(title,w-30-rateW),x+14,y+97,GOLD);
   if(rate!=null)WishHud30.text(g,rate,x+w-12-WishHud30.font().width(rate),y+97,0xffffd27a);
   int color=TIER_COLORS[Math.max(1,Math.min(5,rank))];
   for(int k=0;k<Math.max(1,Math.min(5,rank));k++)diamond(g,x+14+k*9,y+110,color);
   String tierLabel=tier.isBlank()?"":tier.charAt(0)+tier.substring(1).toLowerCase(Locale.ROOT);
   WishHud30.text(g,tierLabel,x+w-12-WishHud30.font().width(tierLabel),y+110,MUTED);
  }
 }

 private static void details(Object owner,GuiGraphics g,Object b,List<Object> entries,int acc,int sy){
  heading(g,"DETAILS",DX+18,sy,DW-36,acc);
  var state=(com.cobbleserverutils.GachaStateS2C)WishHud30.get(owner,"state");
  long cost=state==null?0:state.getCostWishes();
  int multi=state==null?10:Math.max(2,PackClient46.mult(state,owner));
  var v=ProgressClient28.view();
  String pity="-",carry="-";
  if(v!=null){
   boolean global=v.settings.mode.equals("GLOBAL");
   var kind=com.cobbleserverutils.economy.WishKind27.parse(WishClient27.state.banners.getOrDefault(id(b),"GACHA"));
   String key=global?"GLOBAL":kind.name();
   int[] counts=v.counters.getOrDefault(key,new int[3]),limits=Pity28.limits(v.settings,key,new int[]{10,56,111});
   pity=counts[2]+" / "+limits[2];
   carry=global?"All banners":"Per wish type";
  }
  String[][] stats={{"cost","COST",cost+" wishes"},{"ten_pull","x"+multi+" PULL",Long.toString(cost*multi)},{"pity","PITY",pity},{"pool","POOL",entries.isEmpty()?"TBA":entries.size()+" rewards"},{"pity_carry","CARRIES",carry}};
  for(int i=0;i<stats.length;i++){
   int x=DX+18+i*107,y=sy+13;
   cutFill(g,x,y,100,36,5,0xf0142739);WishFrames.frame(g,WishFrames.Family.COMPACT,x,y,100,36,acc,.45f);
   cutFill(g,x+6,y+6,24,24,3,0xf0081016);WishFrames.frame(g,WishFrames.Family.COMPACT,x+6,y+6,24,24,acc,.6f);
   icon(g,stats[i][0],x+10,y+10,16);
   g.drawString(WishHud30.font(),fit(stats[i][1],62),x+35,y+8,MUTED,false);
   WishHud30.text(g,fit(stats[i][2],62),x+35,y+21,INK);
  }
 }

 private static double[] tierOdds(List<Object> entries){
  double[] odds=new double[6];
  for(Object e:entries){int rank=(Integer)WishHud30.get(e,"rank");if(rank>=1&&rank<=5)odds[rank]=Math.max(odds[rank],(Double)WishHud30.get(e,"tierRate"));}
  if(odds[1]<=0){double rest=0;for(int r=2;r<=5;r++)rest+=odds[r];odds[1]=Math.max(0,100-rest);}
  return odds;
 }

 private static void odds(GuiGraphics g,List<Object> entries,int acc,int oy){
  heading(g,"ODDS",DX+18,oy,60,acc);
  int bx=DX+86,bw=DW-104;
  WishFrames.track(g,bx-2,oy-2,bw+4,9);
  if(entries.isEmpty()){WishHud30.text(g,"Announced with the pool.",bx+4,oy+13,MUTED);return;}
  double[] odds=tierOdds(entries);double total=0;for(int r=1;r<=5;r++)total+=odds[r];if(total<=0)return;
  int cx=bx;
  int last=1;while(last<=5&&odds[last]<=0)last++;boolean first=true;
  for(int r=5;r>=1;r--){if(odds[r]<=0)continue;int w=r==last?bx+bw-cx:Math.max(4,(int)Math.round(bw*odds[r]/total));WishFrames.fill(g,cx-2*(first?1:0),oy-2,w+2*(first?1:0)+(r==last?2:0),9,TIER_COLORS[r],first,r==last);first=false;cx+=w;}
  int lx=bx;
  for(int r=5;r>=1;r--){if(odds[r]<=0)continue;String s=TIERS[r]+" "+trim(odds[r])+"%";diamond(g,lx,oy+13,TIER_COLORS[r]);WishHud30.text(g,s,lx+9,oy+13,MUTED);lx+=WishHud30.font().width(s)+22;}
 }
 private static String trim(double v){return v>=10?String.format(Locale.ROOT,"%.1f",v):v>=.1?String.format(Locale.ROOT,"%.2f",v):Gallery32.rate(v).replace("%","");}

 private static void fullPool(WishHud30.Ui u,GuiGraphics g,Object b,List<Object> entries,int acc,int ry,int mx,int my){
  heading(g,"FULL POOL  /  "+entries.size()+" REWARDS",DX+18,ry,DW-120,acc);
  int rows=10,cols=2,per=rows*cols,pages=Math.max(1,(entries.size()+per-1)/per);u.poolPage=Math.max(0,Math.min(u.poolPage,pages-1));
  button(u,g,DX+DW-96,ry-6,34,18,"<",false,u.poolPage>0,mx,my,()->u.poolPage--);
  button(u,g,DX+DW-56,ry-6,34,18,">",false,u.poolPage+1<pages,mx,my,()->u.poolPage++);
  for(int i=0;i<per;i++){
   int at=u.poolPage*per+i;if(at>=entries.size())break;Object e=entries.get(at);
   int col=i/rows,row=i%rows,x=DX+18+col*270,y=ry+14+row*21;
   int rank=Math.max(1,Math.min(5,(Integer)WishHud30.get(e,"rank")));
   fill(g,x,y,262,19,row%2==0?0xa0142739:0x700f2131);fill(g,x,y,2,19,TIER_COLORS[rank]);
   if(WishHud30.invoke(e,"getStack") instanceof net.minecraft.world.item.ItemStack stack&&!stack.isEmpty()){g.renderItem(stack,x+5,y+1);g.flush();}
   boolean featured=WishHud30.featuredReward(e);
   String rate=Gallery32.rate((Double)WishHud30.get(e,"rate"));
   WishHud30.text(g,fit(WishHud30.rewardName(e),170),x+25,y+6,featured?GOLD:INK);
   if(featured)diamond(g,x+25+Math.min(170,WishHud30.font().width(fit(WishHud30.rewardName(e),170)))+5,y+7,RATE_GOLD);
   WishHud30.text(g,rate,x+256-WishHud30.font().width(rate),y+6,TIER_COLORS[rank]);
  }
  WishHud30.text(g,"Page "+(u.poolPage+1)+" / "+pages,DX+18,ry+14+rows*21+4,MUTED);
 }
}
