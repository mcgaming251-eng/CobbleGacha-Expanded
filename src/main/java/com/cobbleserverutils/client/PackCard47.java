package com.cobbleserverutils.client;
import com.cobbleserverutils.animation.PokemonCardSupport;
import com.cobbleserverutils.compat.FittedPokemonPreview;
import net.minecraft.*;
/** Card-only design. Pack foils deliberately never appear on card fronts/backs. */
public final class PackCard47 {
 public static String texture(int rarity,boolean front,boolean pokemon){return "card47_"+(front?(pokemon?"front_pokemon_":"front_item_"):"back_")+Math.max(0,Math.min(4,rarity));}
 public static String name(String description){return description.replaceFirst("^\\d+\\s*[x×]\\s*","").replaceFirst("\\s*\\(Lv\\..*$","").strip();}
 public static void draw(net.minecraft.client.gui.GuiGraphics g,PokemonCardSupport.Parsed parsed,String description,int rarity,boolean front,int index){
  CelestialSkin31.texture(g,texture(rarity,front,parsed.pokemon()),0,0,168,240,1,0xffffff,0);
  int ink=0xff25384a,muted=0xff536375;boolean notice=description.startsWith("No configured");
  if(!front){center(g,"COBBLEGACHA",84,22,0xffe7e4c9);center(g,PackClient46.rarity(rarity),84,40,PackClient46.rarityColor(rarity));center(g,"CLICK TO REVEAL",84,211,0xffe6e9de);return;}
  left(g,parsed.pokemon()?"POKEMON":"ITEM",14,12,muted);
  var lines=PackReveal46.wrap(notice?"Unconfigured reward":name(parsed.displayName()),139);
  for(int i=0;i<Math.min(2,lines.size());i++)left(g,lines.get(i),14,26+i*11,ink);
  if(parsed.pokemon()){
   // Supply a transparent window: the model fitter otherwise paints its own
   // opaque fallback square. Keep its bounds/clipping, retain our landscape.
   FittedPokemonPreview.windowBackground(g,14,52,154,151,0,0,parsed);
   FittedPokemonPreview.draw(g,parsed,84,101,94,net.minecraft.Util.getMillis(),index);
   java.util.regex.Matcher level=java.util.regex.Pattern.compile("Lv\\.\\s*(\\d+)").matcher(description);
   left(g,level.find()?"LEVEL "+level.group(1):"POKEMON REWARD",14,162,muted);
   if(description.contains("SHINY"))right(g,"SHINY",154,162,0xff8c6428);
   int[] ivs=parsed.ivs();if(ivs!=null){String[] labels={"HP","ATK","DEF","SPA","SPD","SPE"};
    for(int i=0;i<Math.min(6,ivs.length);i++)left(g,labels[i]+" "+ivs[i],18+(i%3)*46,188+(i/3)*17,ink);
   }else center(g,"INDIVIDUAL VALUES",84,198,muted);
  }else{
   Object item=parsed.itemStack();if(item==null&&!notice)item=RewardItems48.resolve(name(parsed.displayName()));
   if(item instanceof net.minecraft.world.item.ItemStack stack){var p=g.pose();p.pushPose();try{p.translate(53,72,0);p.scale(4,4,1);g.renderItem(stack,0,0);g.flush();}finally{p.popPose();}}
   if(notice){center(g,"!",84,99,ink);center(g,"CHECK BANNER POOL",84,193,ink);}else{left(g,"ITEM REWARD",14,162,muted);center(g,"QUANTITY  x"+parsed.itemCount(),84,196,ink);}
  }
  center(g,PackClient46.rarity(rarity),84,226,ink);
 }
 static void left(net.minecraft.client.gui.GuiGraphics g,String s,int x,int y,int c){g.drawString(WishHud30.font(),s,x,y,c,false);}
 static void center(net.minecraft.client.gui.GuiGraphics g,String s,int x,int y,int c){left(g,s,x-WishHud30.font().width(s)/2,y,c);}
 static void right(net.minecraft.client.gui.GuiGraphics g,String s,int x,int y,int c){left(g,s,x-WishHud30.font().width(s),y,c);}
}
