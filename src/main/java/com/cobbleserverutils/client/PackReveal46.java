package com.cobbleserverutils.client;
import com.cobbleserverutils.animation.PokemonCardSupport;
import com.cobbleserverutils.compat.FittedPokemonPreview;
import net.minecraft.*;
import java.util.*;

/** Full-screen continuation of the pack stage. Shows the actual granted rewards; never rolls prizes. */
public final class PackReveal46 {
 public static boolean cinematic(Object owner,Object graphics,int mx,int my){if(PackStage.render(owner,(net.minecraft.client.gui.GuiGraphics)graphics,mx,my)||AstralPull65.render(owner,graphics,mx,my))return true;return render(owner,(net.minecraft.client.gui.GuiGraphics)graphics,mx,my);}
 static final Map<Object,Session> SESSIONS=new WeakHashMap<>();
 static final class Session {Object results;long reveal;List<Card> cards=new ArrayList<>();int page;double scale,ox,oy;}
 static final class Card {Object tier;PokemonCardSupport.Parsed parsed;String description;int rarity;long start;boolean announced;}
 public static boolean active(Object owner){if(owner==null||!"REVEAL".equals(String.valueOf(WishHud30.get(owner,"phase"))))return false;
  Object state=WishHud30.invoke(PackOpening45.class,"state",owner);Object scene=WishHud30.get(state,"scene");return scene!=null&&(Boolean)WishHud30.get(state,"pack")&&((Number)WishHud30.get(scene,"arrival")).longValue()!=0;
 }
 static Session session(Object owner){Object results=WishHud30.get(owner,"revealResults");long reveal=(Long)WishHud30.get(owner,"revealStart");Session old=SESSIONS.get(owner);if(old!=null&&old.results==results&&old.reveal==reveal)return old;
  Session s=new Session();s.results=results;s.reveal=reveal;
  if(results instanceof List<?> list)for(Object pair:list){Card card=new Card();card.tier=WishHud30.invoke(pair,"getFirst");card.rarity=((Enum<?>)card.tier).ordinal();card.description=String.valueOf(WishHud30.invoke(pair,"getSecond"));card.parsed=PokemonCardSupport.parse(card.description);s.cards.add(card);}
  if(s.cards.isEmpty()){Card card=new Card();card.tier=WishHud30.get(owner,"revealTier");card.rarity=((Enum<?>)card.tier).ordinal();card.description=String.valueOf(WishHud30.get(owner,"revealDesc"));card.parsed=PokemonCardSupport.parse(card.description);s.cards.add(card);}
  SESSIONS.put(owner,s);return s;
 }
 public static int[] bounds(int count,int slot){int cols=Math.min(5,Math.max(1,count)),w=cols==1?224:168,h=cols==1?320:240,gap=14,left=(960-cols*w-(cols-1)*gap)/2;return new int[]{left+slot*(w+gap),cols==1?98:130,w,h};}
 static double progress(Card card,long now){return card.start==0?0:Math.max(0,Math.min(1,(now-card.start)/560_000_000d));}
 static boolean complete(Session s,long now){return s.cards.stream().allMatch(c->c.start!=0&&progress(c,now)>=1);}
 public static boolean click(Object owner,double px,double py,int button){return PackStage.click(owner,px,py,button)||PackDeck48.click(owner,px,py,button)||CosmicResults51.click(owner,px,py,button);}

 public static boolean render(Object owner,net.minecraft.client.gui.GuiGraphics g,int mx,int my){return !PackStage.active(owner)&&(PackDeck48.render(owner,g,mx,my)||CosmicResults51.render(owner,g,mx,my));}

 static void drawCard(net.minecraft.client.gui.GuiGraphics g,Object owner,Card c,int[] box,int index,long now){int x=box[0],y=box[1],w=box[2],h=box[3];double progress=progress(c,now);boolean front=progress>=.5&&c.start!=0;var p=g.pose();p.pushPose();try{
  p.translate(x+w/2f,y+h/2f,0);p.scale((float)(progress==0||progress==1?1:Math.max(.025,Math.abs(Math.cos(Math.PI*progress)))),1,1);p.translate(-w/2f,-h/2f,0);p.scale(w/168f,h/240f,1);
  PackCard47.draw(g,c.parsed,c.description,c.rarity,front,index);
  if(front&&!c.announced){c.announced=true;RevealExperience63.revealed(owner,c.description,String.valueOf(WishHud30.invoke(c.tier,"getDisplayKey")));WishAudio63.reveal(c.rarity);}
 }finally{g.flush();p.popPose();}}

 static List<String> wrap(String raw,int width){List<String> result=new ArrayList<>();while(!raw.isEmpty()&&result.size()<2){String part=WishHud30.font().plainSubstrByWidth(raw,width);if(part.isEmpty())break;if(part.length()<raw.length()&&part.lastIndexOf(' ')>0)part=part.substring(0,part.lastIndexOf(' '));result.add(part);raw=raw.substring(part.length()).stripLeading();}return result;}
 static void text(net.minecraft.client.gui.GuiGraphics g,String label,int x,int y,int rgb){g.drawCenteredString(WishHud30.font(),label,x,y,rgb);}
 static void title(net.minecraft.client.gui.GuiGraphics g,String label,int x,int y,int rgb){Gallery32.pullLabel(g,label,x,y,rgb);}
}
