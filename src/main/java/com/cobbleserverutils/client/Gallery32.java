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
}
