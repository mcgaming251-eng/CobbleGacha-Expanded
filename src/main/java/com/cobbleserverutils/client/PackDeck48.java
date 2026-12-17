package com.cobbleserverutils.client;
import com.cobbleserverutils.animation.PokemonCardSupport;
import com.cobbleserverutils.compat.FittedPokemonPreview;
import net.minecraft.*;
import java.util.*;

/** Full-screen continuation of the pack stage. Shows the actual granted rewards; never rolls prizes. */
public final class PackDeck48 {
 public static boolean cinematic(Object owner,Object graphics,int mx,int my){if(AstralPull65.render(owner,graphics,mx,my))return true;return render(owner,(net.minecraft.client.gui.GuiGraphics)graphics,mx,my);}
 static final Map<Object,Session> SESSIONS=new WeakHashMap<>();
 static final class Session {Object results;long reveal;List<Card> cards=new ArrayList<>();int page;DeckProgress48 deck;double scale,ox,oy;}
 static final class Card {Object tier;PokemonCardSupport.Parsed parsed;String description;int rarity;long start;boolean announced;}
 public static boolean active(Object owner){if(owner==null||!"REVEAL".equals(String.valueOf(WishHud30.get(owner,"phase"))))return false;
  Object state=WishHud30.invoke(PackOpening45.class,"state",owner);Object scene=WishHud30.get(state,"scene");return scene!=null&&(Boolean)WishHud30.get(state,"pack")&&((Number)WishHud30.get(scene,"arrival")).longValue()!=0;
 }
 static Session session(Object owner){Object results=WishHud30.get(owner,"revealResults");long reveal=(Long)WishHud30.get(owner,"revealStart");Session old=SESSIONS.get(owner);if(old!=null&&old.results==results&&old.reveal==reveal)return old;
  Session s=new Session();s.results=results;s.reveal=reveal;
  if(results instanceof List<?> list)for(Object pair:list){Card card=new Card();card.tier=WishHud30.invoke(pair,"getFirst");card.rarity=((Enum<?>)card.tier).ordinal();card.description=String.valueOf(WishHud30.invoke(pair,"getSecond"));card.parsed=PokemonCardSupport.parse(card.description);s.cards.add(card);}
  if(s.cards.isEmpty()){Card card=new Card();card.tier=WishHud30.get(owner,"revealTier");card.rarity=((Enum<?>)card.tier).ordinal();card.description=String.valueOf(WishHud30.get(owner,"revealDesc"));card.parsed=PokemonCardSupport.parse(card.description);s.cards.add(card);}
  s.deck=new DeckProgress48(s.cards.size());SESSIONS.put(owner,s);return s;
 }
 public static int[] bounds(int count,int slot){int cols=Math.min(5,Math.max(1,count)),w=cols==1?224:168,h=cols==1?320:240,gap=14,left=(960-cols*w-(cols-1)*gap)/2;return new int[]{left+slot*(w+gap),cols==1?98:130,w,h};}
 static double progress(Card card,long now){return card.start==0?0:Math.max(0,Math.min(1,(now-card.start)/560_000_000d));}
 static boolean complete(Session s,long now){return s.cards.stream().allMatch(c->c.start!=0&&progress(c,now)>=1);}
 public static boolean click(Object owner,double px,double py,int button){if(!active(owner))return false;Session s=session(owner);if(s.scale<=0||button!=0)return true;double x=(px-s.ox)/s.scale,y=(py-s.oy)/s.scale;long now=System.nanoTime();
  if((x>=350&&x<610&&y>=468&&y<508)||(x>=368&&x<=592&&y>=92&&y<=412)){
   int action=s.deck.advance(now);
   if(action==1){s.cards.get(s.deck.index).start=now;WishAudio63.flip();}
   if(action==2)DeckAudio48.swipe();
   if(action==3){Object phase=WishHud30.get(owner,"phase");@SuppressWarnings({"unchecked","rawtypes"})Object idle=Enum.valueOf((Class)phase.getClass(),"IDLE");WishHud30.set(owner,"phase",idle);PackOpening45.phase(owner,"IDLE");WishHud30.invoke(RevealExperience63.class,"finish",true);SESSIONS.remove(owner);}
  }return true;
 }

 public static boolean render(Object owner,net.minecraft.client.gui.GuiGraphics g,int mx,int my){if(!active(owner))return false;Session s=session(owner);net.minecraft.client.gui.screens.Screen screen=(net.minecraft.client.gui.screens.Screen)owner;s.scale=Math.min(screen.width/960d,screen.height/540d);s.ox=(screen.width-960*s.scale)/2;s.oy=(screen.height-540*s.scale)/2;
  g.fill(0,0,screen.width,screen.height,0xff050d1b);var pose=g.pose();pose.pushPose();try{pose.translate(s.ox,s.oy,0);pose.scale((float)s.scale,(float)s.scale,1);long now=System.nanoTime();double t=now/1e9;
   var bg=g.pose();bg.pushPose();bg.scale(1.5f,1.5f,1);boolean comic=PackOpening45.stickerPack(owner); if(comic){PackOpening45.sprite(g,"pop_stage",320,180,662,374,1,0xffffff,0);PackOpening45.sprite(g,"light_01",320,168,400,350,.45,0x87caff,0);}else PackScene46.background(g,t,PackOpening45.color(PackOpening45.variant(s.cards.stream().mapToInt(c->c.rarity).max().orElse(0))));g.flush();bg.popPose();
   title(g,"PACK DISCOVERIES",480,32,0xfff0e4bd);text(g,"YOUR "+s.cards.size()+" REWARD"+(s.cards.size()==1?"":"S"),480,58,0xffa7c9dc);
   s.deck.tick(now);int current=s.deck.index;Card top=s.cards.get(current);int color=PackClient46.rarityColor(top.rarity);
   if(comic&&!NeonSkin.still()){
    double impact=Math.sin(Math.PI*Math.clamp((s.deck.flip(now)-.34)/.58,0,1));
    if(impact>.01)PackOpening45.sprite(g,"pop_bang",480,252,448+impact*56,408,impact*.86,0xffffff,-.1);
   }
   // Back-to-front deck: only the top card can flip or advance.
   for(int depth=Math.min(3,s.cards.size()-current-1);depth>=1;depth--){int dx=depth*6;CelestialSkin31.texture(g,PackCard47.texture(s.cards.get(current+depth).rarity,false,false),368+dx,92-depth*3,224,320,1,0xffffff,depth*.012f);}
   double sliding=s.deck.slide(now),ease=Cosmic33.smooth(sliding);var cardPose=g.pose();cardPose.pushPose();cardPose.translate((float)(-ease*330),(float)(ease*40),0);cardPose.mulPose(new org.joml.Quaternionf().rotationZ((float)(-ease*.10)));drawCard(g,owner,top,new int[]{368,92,224,320},current,now);g.flush();cardPose.popPose();
   double flip=s.deck.flip(now);if(flip>.35&&flip<1&&(!comic||!NeonSkin.still())){double burst=(flip-.35)/.65;for(int i=0;i<18+top.rarity*6;i++){double angle=i*2.399963,r=120+burst*140;PackOpening45.sprite(g,i%3==0?"star_04":"spark_01",480+Math.cos(angle)*r,250+Math.sin(angle)*r*.8,4+(1-burst)*8,4+(1-burst)*8,(1-burst)*.65,color,angle);}}
   text(g,"CARD "+(current+1)+" / "+s.cards.size(),480,435,0xffa5bdcf);
   text(g,s.deck.flipped==0?"CLICK THE TOP CARD TO REVEAL":current+1==s.cards.size()?"CLICK CONTINUE TO RETURN TO THE BANNER":"CLICK AGAIN TO MOVE TO THE NEXT CARD",480,451,0xff829eae);
   int ax=(int)((mx-s.ox)/s.scale),ay=(int)((my-s.oy)/s.scale);EditorSkin43.widget(g,350,468,260,40,s.deck.label(now),0xffd6bf86,s.deck.sliding==0,ax>=350&&ax<610&&ay>=468&&ay<508);

  }finally{g.flush();pose.popPose();}return true;
 }
 static void drawCard(net.minecraft.client.gui.GuiGraphics g,Object owner,Card c,int[] box,int index,long now){int x=box[0],y=box[1],w=box[2],h=box[3];double progress=progress(c,now);boolean front=progress>=.5&&c.start!=0;var p=g.pose();p.pushPose();try{
  p.translate(x+w/2f,y+h/2f,0);p.scale((float)(progress==0||progress==1?1:Math.max(.025,Math.abs(Math.cos(Math.PI*progress)))),1,1);p.translate(-w/2f,-h/2f,0);p.scale(w/168f,h/240f,1);
  PackCard47.draw(g,c.parsed,c.description,c.rarity,front,index);
  if(front&&!c.announced){c.announced=true;RevealExperience63.revealed(owner,c.description,String.valueOf(WishHud30.invoke(c.tier,"getDisplayKey")));WishAudio63.reveal(c.rarity);}
 }finally{g.flush();p.popPose();}}

 static List<String> wrap(String raw,int width){List<String> result=new ArrayList<>();while(!raw.isEmpty()&&result.size()<2){String part=WishHud30.font().plainSubstrByWidth(raw,width);if(part.isEmpty())break;if(part.length()<raw.length()&&part.lastIndexOf(' ')>0)part=part.substring(0,part.lastIndexOf(' '));result.add(part);raw=raw.substring(part.length()).stripLeading();}return result;}
 static void text(net.minecraft.client.gui.GuiGraphics g,String label,int x,int y,int rgb){g.drawCenteredString(WishHud30.font(),label,x,y,rgb);}
 static void title(net.minecraft.client.gui.GuiGraphics g,String label,int x,int y,int rgb){Gallery32.pullLabel(g,label,x,y,rgb);}
}
