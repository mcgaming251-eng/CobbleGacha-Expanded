package com.cobbleserverutils.client;
import com.cobbleserverutils.economy.*;
import net.minecraft.*;
import java.util.*;

/** Visual reward browsing and original celestial navigation/pity iconography. */
public final class Gallery32 {
 static final class FontResource {static final net.minecraft.resources.ResourceLocation ID=net.minecraft.resources.ResourceLocation.fromNamespaceAndPath("cobbleserverutils","wish_title");}
 static boolean admin(){var player=net.minecraft.client.Minecraft.getInstance().player;return WishClient27.state.admin&&player!=null&&player.hasPermissions(2);}
 static List<Object> featured(List<Object> entries){
  var marked=entries.stream().filter(WishHud30::featuredReward).limit(3).toList();
  if(!marked.isEmpty())return marked;
  if(!WishClient27.pokemonMode()){
   var items=filtered(entries,false);
   var unique=new LinkedHashMap<String,Object>();
   for(var entry:items){
    unique.putIfAbsent(WishHud30.str(entry,"itemId"),entry);
    if(unique.size()==3)break;
   }
   return List.copyOf(unique.values());
  }
  var pokemon=filtered(entries,true);
  var featured=pokemon.stream().filter(p->(Boolean)WishHud30.get(p,"featured")).limit(3).toList();
  if(!featured.isEmpty())return featured;
  return (pokemon.isEmpty()?filtered(entries,false):pokemon).stream().limit(3).toList();
 }
 static void nav(net.minecraft.client.gui.GuiGraphics g,int n,int x,int y){Polish51.emblem(g,n,x,y,32,0xffa9dfe5);}
 static void pullLabel(net.minecraft.client.gui.GuiGraphics g,String label,int cx,int y,int color){var text=net.minecraft.network.chat.Component.literal(label.replace(" x"," × ")).withStyle(s->s.withFont(FontResource.ID));g.drawString(WishHud30.font(),text,cx-WishHud30.font().width(text)/2,y,color,false);}
 static String rate(double value){return value>0&&value<.01?"<0.01%":String.format(Locale.ROOT,"%.2f%%",value);}
 static int tierColor(String tier){String t=tier.toUpperCase(Locale.ROOT);return t.contains("LEGEND")?0xffe6aa86:t.contains("ULTRA")?0xffe5d093:t.contains("EPIC")?0xffc69bed:0xff9fdae5;}
 static List<Object> filtered(List<Object> all,boolean pokemon){return all.stream().filter(p->(Boolean)WishHud30.get(p,"pokemon")==pokemon).toList();}
 static boolean isCompanion(Object reward){
  return WishHud30.invoke(reward,"getStack") instanceof net.minecraft.world.item.ItemStack stack
      && com.cobbleserverutils.mode.CompanionRewards.kind(stack)!=null;
 }
 static void rewards(WishHud30.Ui u,net.minecraft.client.gui.GuiGraphics g,int selected,int mx,int my){
  var all=WishHud30.pool(selected);boolean pokemonMode=WishClient27.pokemonMode();boolean showPokemon=pokemonMode&&u.pokemonRewards;
  var list=filtered(all,showPokemon);boolean showCompanions=false;
  WishHud30.text(g,"BANNER REWARDS",299,78,WishHud30.GOLD);
  if(!list.isEmpty())WishHud30.text(g,"Drag a model to rotate it",414,78,WishHud30.MUTED);
  if(WishClient27.mixedMode()){
   var pokemon=filtered(all,true);
   var split=filtered(all,false).stream().collect(java.util.stream.Collectors.partitioningBy(Gallery32::isCompanion));
   var entities=split.get(true);var items=split.get(false);
   showCompanions=!showPokemon&&Boolean.TRUE.equals(u.companionRewards);
   list=showPokemon?pokemon:showCompanions?entities:items;
   WishHud30.button(u,g,557,68,114,24,"Pokémon "+pokemon.size(),showPokemon?WishHud30.CYAN:WishHud30.GOLD,true,mx,my,()->{u.pokemonRewards=true;u.poolPage=0;});
   WishHud30.button(u,g,683,68,114,24,"Entities "+entities.size(),showCompanions?WishHud30.CYAN:WishHud30.GOLD,true,mx,my,()->{u.pokemonRewards=false;u.companionRewards=true;u.poolPage=0;});
   WishHud30.button(u,g,809,68,114,24,"Items "+items.size(),!showPokemon&&!showCompanions?WishHud30.CYAN:WishHud30.GOLD,true,mx,my,()->{u.pokemonRewards=false;u.companionRewards=false;u.poolPage=0;});
  }else if(pokemonMode){
  WishHud30.button(u,g,622,68,146,24,"POKEMON / "+filtered(all,true).size(),u.pokemonRewards?WishHud30.CYAN:WishHud30.GOLD,true,mx,my,()->{u.pokemonRewards=true;u.poolPage=0;});
  WishHud30.button(u,g,778,68,146,24,"ITEMS / "+filtered(all,false).size(),!u.pokemonRewards?WishHud30.CYAN:WishHud30.GOLD,true,mx,my,()->{u.pokemonRewards=false;u.poolPage=0;});
  }else if(WishClient27.companionMode()){
   var split=list.stream().collect(java.util.stream.Collectors.partitioningBy(Gallery32::isCompanion));
   var entities=split.get(true);var items=split.get(false);
   showCompanions=u.companionRewards==null?!entities.isEmpty():u.companionRewards;
   list=showCompanions?entities:items;
   WishHud30.button(u,g,622,68,146,24,"Entities "+entities.size(),showCompanions?WishHud30.CYAN:WishHud30.GOLD,true,mx,my,()->{u.companionRewards=true;u.poolPage=0;});
   WishHud30.button(u,g,778,68,146,24,"Items "+items.size(),!showCompanions?WishHud30.CYAN:WishHud30.GOLD,true,mx,my,()->{u.companionRewards=false;u.poolPage=0;});
  }
  int pages=Math.max(1,(list.size()+5)/6);u.poolPage=Math.min(u.poolPage,pages-1);
  String hover="";
  if(list.isEmpty())WishHud30.text(g,showPokemon?"No Pokémon configured on this banner.":"No rewards configured on this banner.",300,150,WishHud30.MUTED);
  for(int i=0;i<6;i++){int at=u.poolPage*6+i;if(at>=list.size())break;Object entry=list.get(at);int x=295+(i%3)*214,y=103+(i/3)*122;String name=WishHud30.rewardName(entry),tier=WishHud30.str(entry,"tier");int color=tierColor(tier);
   WishHud30.rect(g,x,y,202,115,0x98101c2b);WishFrames.frame(g,WishFrames.Family.CARD,x,y,202,115,color,false);
   CelestialSkin31.texture(g,"light_01",x+64,y+14,75,65,.10f,color,0);WishHud30.rotatablePreview(u,selected,showPokemon?"POKEMON":showCompanions?"ENTITY":"ITEMS",at,g,entry,x+8,y+5,186,66,selected*1000+at);
   WishHud30.text(g,WishHud30.font().plainSubstrByWidth(name,185),x+9,y+75,WishHud30.INK);WishHud30.text(g,tier,x+9,y+96,color);double chance=((Number)WishHud30.get(entry,"rate")).doubleValue();String right=chance<=0?"CONFIG POOL":rate(chance);WishHud30.text(g,right,x+193-WishHud30.font().width(right),y+96,WishHud30.MUTED);
   if(mx>=x&&mx<x+202&&my>=y&&my<y+115){hover=name+(showPokemon?"":" / Quantity: "+WishHud30.str(entry,"extra"));WishHud30.line(g,x+9,y+113,184,color);}
   if(showCompanions){
    var stack=(net.minecraft.world.item.ItemStack)WishHud30.invoke(entry,"getStack");
    String source=com.cobbleserverutils.mode.CompanionRewards.kind(stack).label;
    WishHud30.text(g,source,x+193-WishHud30.font().width(source),y+10,WishHud30.GOLD);
   } else if(!showPokemon){String amount=WishHud30.str(entry,"extra");WishHud30.text(g,amount,x+154,y+10,WishHud30.GOLD);}
  }
  if(!hover.isEmpty())WishHud30.text(g,WishHud30.font().plainSubstrByWidth(hover,610),300,351,WishHud30.INK);
  WishHud30.button(u,g,303,372,40,23,"<",WishHud30.GOLD,u.poolPage>0,mx,my,()->u.poolPage--);WishHud30.text(g,(u.poolPage+1)+" / "+pages,578,379,WishHud30.MUTED);WishHud30.button(u,g,876,372,40,23,">",WishHud30.GOLD,u.poolPage+1<pages,mx,my,()->u.poolPage++);
 }
 static void pity(net.minecraft.client.gui.GuiGraphics g,WishKind27 kind){var v=ProgressClient28.view();if(v==null){WishHud30.text(g,"Syncing pity...",281,465,WishHud30.MUTED);return;}String key=v.settings.mode.equals("GLOBAL")?"GLOBAL":kind.name();
  Polish51.emblem(g,key.equals("GLOBAL")?4:0,281,449,22,0xffdccb92);WishHud30.text(g,"PITY  /  "+(key.equals("GLOBAL")?"GLOBAL":kind.label.toUpperCase()),308,457,WishHud30.GOLD);
  int[] counts=v.counters.getOrDefault(key,new int[3]),limits=Pity28.limits(v.settings,key,new int[]{10,56,111});String[] names={"EPIC","ULTRA","LEGENDARY"},icons={"pity_epic","pity_ultra","pity_legendary"};int[] colors={0xffc5a0e9,0xffedcf8c,0xffefa184};
  for(int i=0;i<3;i++){int x=281+i*141;float progress=(float)Math.max(0,Math.min(1,(double)counts[i]/Math.max(1,limits[i])));WishHud30.rect(g,x,473,133,51,0xc5122130);WishFrames.frame(g,WishFrames.Family.COMPACT,x,473,133,51,colors[i],.7f);Polish51.emblem(g,5+i,x+4,478,31,colors[i]);WishHud30.text(g,names[i],x+39,480,colors[i]);WishHud30.text(g,counts[i]+" / "+limits[i],x+39,496,WishHud30.INK);WishFrames.meter(g,x+6,510,121,12,progress,colors[i]);
   if(progress>0){float opacity=(float)(.35+.20*Math.sin(CelestialSkin31.clock()*1.6+i));CelestialSkin31.texture(g,"star_04",x+4+113*progress,511,12,12,opacity,colors[i],0);}
  }
 }
}
