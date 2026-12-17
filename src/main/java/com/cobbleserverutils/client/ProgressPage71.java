package com.cobbleserverutils.client;

import com.cobbleserverutils.GachaTier;
import com.cobbleserverutils.banner.BannerDirectHooks;
import com.cobbleserverutils.economy.Pity28;
import java.text.SimpleDateFormat;
import java.util.*;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.world.item.ItemStack;

/** Reads the pull history, and draws the small panels and labels of a shop offer's page. */
final class ProgressPage71 {
 private static final int GOLD=0xffe6ce93;
 private static final Pattern MON=Pattern.compile("^(.+?) \\(Lv\\. ?(\\d+)\\)(.*?)(?:\\|\\s*IVs:?\\s*(.*))?$");
 private static final Pattern ITEM=Pattern.compile("^(\\d+)x (.+)$");
 static final SimpleDateFormat WHEN=new SimpleDateFormat("dd/MM HH:mm");
 private static final Map<String,ItemStack> ITEM_CACHE=new HashMap<>();
 private static final Map<String,Object> MON_CACHE=new HashMap<>();
 private static Map<String,net.minecraft.world.item.Item> itemsByName;

 private ProgressPage71(){}

 // ---------- small drawing helpers ----------
 private static net.minecraft.client.gui.Font font(){return WishHud30.font();}
 private static int width(String s){return font().width(s);}
 static void fill(GuiGraphics g,int x,int y,int w,int h,int c){if(w>0&&h>0)g.fill(x,y,x+w,y+h,c);}
 private static int alpha(int c,int a){return (Math.max(0,Math.min(255,a))<<24)|(c&0xffffff);}
 private static void text(GuiGraphics g,String s,int x,int y,int c){g.drawString(font(),s,x,y,c,false);}
 private static void shadow(GuiGraphics g,String s,int x,int y,int c){g.drawString(font(),s,x,y,c,true);}
 static void scaled(GuiGraphics g,String s,int x,int y,float k,int c){g.pose().pushPose();g.pose().translate(x,y,0);g.pose().scale(k,k,1);g.drawString(font(),s,0,0,c,true);g.pose().popPose();}
 static String fit(String s,int w){return width(s)<=w?s:font().plainSubstrByWidth(s,Math.max(0,w-width("..")))+"..";}
 private static void cutFill(GuiGraphics g,int x,int y,int w,int h,int c,int color){
  for(int i=0;i<c;i++){fill(g,x+c-i,y+i,w-2*(c-i),1,color);fill(g,x+c-i,y+h-1-i,w-2*(c-i),1,color);}
  fill(g,x,y+c,w,h-2*c,color);
 }
 static void panel(GuiGraphics g,WishFrames.Family f,int x,int y,int w,int h,int body,int accent,float glow){cutFill(g,x+1,y+1,w-2,h-2,Math.min(5,h/3),body);WishFrames.frame(g,f,x,y,w,h,accent,glow);}
 static int chipWidth(String label){return width(label)+14;}
 static void chip(GuiGraphics g,String label,int x,int y,int color,boolean filled){
  int w=chipWidth(label);
  cutFill(g,x+1,y+1,w-2,13,3,filled?alpha(color,70):0xd0081016);WishFrames.frame(g,WishFrames.Family.COMPACT,x,y,w,15,color,filled);
  text(g,label,x+7,y+4,color);
 }
 private static void diamond(GuiGraphics g,int x,int y,int color){fill(g,x+2,y,2,1,color);fill(g,x+1,y+1,4,1,color);fill(g,x,y+2,6,2,color);fill(g,x+1,y+4,4,1,color);fill(g,x+2,y+5,2,1,color);}
 static void heading(GuiGraphics g,String label,int x,int y,int w,int accent){
  diamond(g,x,y,accent);shadow(g,label,x+11,y-1,GOLD);int lx=x+15+width(label);WishFrames.divider(g,lx,y+1,x+w-lx,accent,.9f);
 }
 static void item(GuiGraphics g,ItemStack stack,int x,int y,int size){
  g.pose().pushPose();g.pose().translate(x,y,0);float k=size/16f;g.pose().scale(k,k,1);g.renderItem(stack,0,0);g.pose().popPose();g.flush();
 }

 // ---------- data helpers ----------
 static int rank(String tier){
  try{return switch(GachaTier.valueOf(tier)){case RARO->1;case EPICO->2;case ULTRA->3;case LENDARIO->4;default->0;};}catch(Exception e){return 0;}
 }
 static String wishName(String key){return key==null?"Legacy":ProgressClient28.name(key);}

 /** Whether the selected banner runs a 50/50 between its featured rewards and the rest of the tier. */
 static boolean fifty(Object owner){
  try{int index=(Integer)WishHud30.get(owner,"cobbleBannerTest$selectedBanner");Object b=WishHud30.banners().get(index);return b!=null&&Boolean.TRUE.equals(WishHud30.get(b,"fiftyFifty"));}
  catch(Exception e){return WishClient27.pokemonMode();}
 }

 record Row(String name,String detail,boolean shiny,boolean pokemon,String itemName){}
 static Row parse(String desc){
  String d=desc==null?"":desc.replaceAll("§.","").trim();
  boolean shiny=Pity28.shiny(d);
  Matcher m=MON.matcher(d);
  if(m.matches()){
   String detail="Lv. "+m.group(2)+(m.group(4)!=null&&!m.group(4).isBlank()?"  -  IVs "+m.group(4).trim():"");
   return new Row(m.group(1).trim(),detail,shiny,true,m.group(1).trim());
  }
  Matcher it=ITEM.matcher(d);
  return new Row(d,"",shiny,false,it.matches()?it.group(2).trim():d);
 }
 static ItemStack itemFor(String name){
  return ITEM_CACHE.computeIfAbsent(name.toLowerCase(Locale.ROOT),n->{
   if(itemsByName==null){
    itemsByName=new HashMap<>();
    for(var it:net.minecraft.core.registries.BuiltInRegistries.ITEM){try{itemsByName.putIfAbsent(com.cobbleserverutils.mode.CompanionRewards.title(new ItemStack(it)).toLowerCase(Locale.ROOT),it);}catch(Exception ignored){}}
   }
   var it=itemsByName.get(n);return it==null?ItemStack.EMPTY:new ItemStack(it);
  });
 }
 static Object monFor(String name){
  return MON_CACHE.computeIfAbsent(name.toLowerCase(Locale.ROOT),n->{
   try{Object s=WishHud30.invoke(BannerDirectHooks.class,"createPokemonStackFromId",n.replaceAll("[^a-z0-9]",""));return s instanceof ItemStack st&&!st.isEmpty()?st:ItemStack.EMPTY;}catch(Exception e){return ItemStack.EMPTY;}
  });
 }
 /** A 2D sprite for a species if a resource pack supplies one, at textures/gui/pokemon/<species>[_shiny].png. */
 private static final Map<String,Optional<net.minecraft.resources.ResourceLocation>> SPRITES=new HashMap<>();
 static Optional<net.minecraft.resources.ResourceLocation> sprite(String name,boolean shiny){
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
}
