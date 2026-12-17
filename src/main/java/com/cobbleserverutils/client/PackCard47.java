package com.cobbleserverutils.client;
import com.cobbleserverutils.animation.PokemonCardSupport;
import com.cobbleserverutils.compat.FittedPokemonPreview;
import java.util.ArrayList;
import java.util.List;
/** Card-only design. Pack foils deliberately never appear on card fronts/backs. */
public final class PackCard47 {
 public static String texture(int rarity,boolean front,boolean pokemon){return "card47_"+(front?(pokemon?"front_pokemon_":"front_item_"):"back_")+Math.max(0,Math.min(4,rarity));}
 public static String name(String description){return description.replaceFirst("^\\d+\\s*[x×]\\s*","").replaceFirst("\\s*\\(Lv\\..*$","").strip();}
 public static void draw(net.minecraft.client.gui.GuiGraphics g,PokemonCardSupport.Parsed parsed,String description,int rarity,boolean front,int index){
  if(front && rarity==4 && !description.startsWith("No configured")){

   legendary(g,parsed,description,index);
   return;
  }
  CelestialSkin31.texture(g,texture(rarity,front,parsed.pokemon()),0,0,168,240,1,0xffffff,0);
  int ink=0xff25384a,muted=0xff536375;boolean notice=description.startsWith("No configured");
  if(!front){center(g,"COBBLEGACHA",84,22,0xffe7e4c9);center(g,PackClient46.rarity(rarity),84,40,PackClient46.rarityColor(rarity));center(g,"CLICK TO REVEAL",84,211,0xffe6e9de);return;}
  left(g,parsed.pokemon()?"POKEMON":"ITEM",14,12,muted);
  var lines=wrap(notice?"Unconfigured reward":name(parsed.displayName()),139);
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
 static void legendary(net.minecraft.client.gui.GuiGraphics g,PokemonCardSupport.Parsed parsed,String description,int index){
  boolean pokemon=parsed.pokemon();
  double clock=CelestialSkin31.clock();
  String frame=pokemon?"prism_companion_":"prism_item_";
  // The frame has a true transparent 140 x 100 window. Keep art below the foil.
  g.fillGradient(14,35,154,135,pokemon?0xfff9dda9:0xffb0cbef,pokemon?0xfffff3da:0xffe8faff);
  CelestialSkin31.texture(g,frame+"base",0,0,168,240,1,0xffffff,0);
  float tilt=(float)(.5-.5*Math.cos(clock*1.9+index));
  CelestialSkin31.texture(g,frame+"shift",0,0,168,240,tilt,0xffffff,0);
  var font=WishHud30.font();
  var pose=g.pose();
  int ink=0xff111826;
  String title=name(parsed.displayName());
  int width=pokemon?90:124;
  float scale=Math.max(.78f,Math.min(1.28f,width/(float)Math.max(1,font.width(title))));
  int limit=(int)(width/scale);
  if(font.width(title)>limit)title=font.plainSubstrByWidth(title,limit-font.width("..."))+"...";
  pose.pushPose();
  try{
   pose.translate(12,22-4*scale,0);
   pose.scale(scale,scale,1);
   left(g,title,0,0,ink);
  }finally{pose.popPose();}
  if(pokemon){
   var level=java.util.regex.Pattern.compile("Lv\\.\\s*(\\d+)").matcher(description);
   if(level.find())right(g,"LV."+level.group(1),137,18,ink);
   if(description.contains("SHINY"))left(g,"SHINY",87,6,0xff603008);
   FittedPokemonPreview.windowBackground(g,14,35,154,135,0,0,parsed);
   FittedPokemonPreview.draw(g,parsed,84,85,94,net.minecraft.Util.getMillis(),index);
   int[] ivs=parsed.ivs();
   int[] order={0,1,2,5,3,4}; // HP, Attack, Defense, Speed, Sp. Atk, Sp. Def
   for(int i=0;i<order.length;i++){
    int stat=order[i];
    right(g,ivs!=null&&stat<ivs.length?Integer.toString(ivs[stat]):"-",78+i%2*72,160+i/2*18,ink);
   }
  }else{
   Object item=parsed.itemStack();
   if(item==null)item=RewardItems48.resolve(name(parsed.displayName()));
   if(item instanceof net.minecraft.world.item.ItemStack stack && !stack.isEmpty()){
    pose.pushPose();
    try{
     pose.translate(52,53+Math.sin(clock*2.2)*2,0);
     pose.scale(4,4,1);
     g.renderItem(stack,0,0);
     g.flush();
    }finally{pose.popPose();}
   }else center(g,"?",84,81,ink);
   center(g,"x "+parsed.itemCount(),107,186,ink);
  }
  for(int i=0;i<4;i++){
   float pulse=(float)Math.pow(Math.max(0,Math.sin(clock*2.6+i*1.57)),5);
   if(pulse>.01f)CelestialSkin31.texture(g,"star_04",i%2==0?5:151,i<2?26:132,12,12,pulse,0xffffff,0);
  }
 }

 static void left(net.minecraft.client.gui.GuiGraphics g,String s,int x,int y,int c){g.drawString(WishHud30.font(),s,x,y,c,false);}
 static void center(net.minecraft.client.gui.GuiGraphics g,String s,int x,int y,int c){left(g,s,x-WishHud30.font().width(s)/2,y,c);}
 static void right(net.minecraft.client.gui.GuiGraphics g,String s,int x,int y,int c){left(g,s,x-WishHud30.font().width(s),y,c);}
 static List<String> wrap(String raw,int width){List<String> result=new ArrayList<>();while(!raw.isEmpty()&&result.size()<2){String part=WishHud30.font().plainSubstrByWidth(raw,width);if(part.isEmpty())break;if(part.length()<raw.length()&&part.lastIndexOf(' ')>0)part=part.substring(0,part.lastIndexOf(' '));result.add(part);raw=raw.substring(part.length()).stripLeading();}return result;}
}
