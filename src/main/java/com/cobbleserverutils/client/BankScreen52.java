package com.cobbleserverutils.client;
import com.cobbleserverutils.economy.*;import net.minecraft.*;
import com.cobbleserverutils.platform.client.networking.v1.ClientPlayNetworking;import java.util.*;

/** Bank rankings and OP bank-only editing, with an explicit review step. */
public final class BankScreen52 extends net.minecraft.client.gui.screens.Screen implements NeonEditor {
 /** Admins get the editor look; the public leaderboard keeps the players' one. */
 public boolean neon(){return admin||statusMode;}
 private static final String[] KINDS={"GACHA","SOLAR","LUNAR","VERDANT"};
 private static final CelestialKit.Tone[] TONES={CelestialKit.Tone.ICE,CelestialKit.Tone.GOLD,CelestialKit.Tone.VIOLET,CelestialKit.Tone.MINT};
 /** The players' page: left and right content edges, and where the ranking rows sit. */
 private static final int LEFT=46,RIGHT=914,ROWS=146,STEP=30,ROW=28;
 final net.minecraft.client.gui.screens.Screen previous;final boolean admin;BankServer52.State state=new BankServer52.State();String query="",currency="GACHA",amount="0",reason="",operation="SET";int page;static final java.util.concurrent.atomic.AtomicLong SEQUENCES=new java.util.concurrent.atomic.AtomicLong();long sequence,sentAt,settingSequence,settingSentAt;boolean settingsWaiting,waiting,manage,confirm,statusMode;BankServer52.Row selected;net.minecraft.client.gui.components.EditBox search,amountField,reasonField;double scale,ox,oy;
 BankScreen52(boolean admin,net.minecraft.client.gui.screens.Screen previous){super(net.minecraft.network.chat.Component.literal(admin?"Player Banks":"Wish Leaderboard"));this.admin=admin;this.previous=previous;state.admin=admin&&WishClient27.state.admin;state.leaderboardEnabled=WishClient27.state.rankingsEnabled;state.leaderboardRevision=WishClient27.state.rankingsRevision;}
 public static void register(){ClientPlayNetworking.registerGlobalReceiver(BankReply52.TYPE,(p,c)->c.client().execute(()->{try{var reply=Economy67.JSON.fromJson(p.json(),BankServer52.State.class);WishClient27.rankingUpdate(reply.leaderboardEnabled,reply.leaderboardRevision);if(c.client().screen instanceof BankScreen52 s)s.receive(reply);}catch(Exception ex){if(c.client().screen instanceof BankScreen52 s){s.waiting=false;s.settingsWaiting=false;s.state.message="Invalid bank response; Refresh to retry";s.init();}}}));}
 void receive(BankServer52.State reply){
  if(statusMode){
   if(RankingFlow59.applies(reply.sequence,sequence)){waiting=false;state=reply;if(!reply.error&&reply.syncStatus!=null)state.message="Updated at "+java.time.LocalTime.now().withNano(0);init();}
   return;
  }
  rankingUpdate(WishClient27.state.rankingsEnabled,WishClient27.state.rankingsRevision);
  if(RankingFlow59.applies(reply.sequence,settingSequence)){settingsWaiting=false;state.admin=admin&&reply.admin;state.message=reply.message;init();return;}
  if(!RankingFlow59.applies(reply.sequence,sequence))return;
  waiting=false;
  if(reply.error||reply.settingsOnly){state.admin=admin&&reply.admin;state.message=reply.message;if(!admin&&!WishClient27.rankingsEnabled()){state.rows.clear();state.total=0;}init();return;}
  state=reply;state.leaderboardEnabled=WishClient27.state.rankingsEnabled;state.leaderboardRevision=WishClient27.state.rankingsRevision;page=reply.page;selected=null;manage=false;confirm=false;init();
 }
 public void rankingUpdate(boolean enabled,long revision){if(revision>state.leaderboardRevision){state.leaderboardEnabled=enabled;state.leaderboardRevision=revision;}if(!admin&&!WishClient27.rankingsEnabled()){state.rows.clear();state.total=0;selected=null;state.message="Public rankings are disabled by the server";}init();}
 public void rankingsDisabled(){rankingUpdate(false,WishClient27.state.rankingsRevision);}
 public void tick(){super.tick();if(RankingFlow59.expired(settingsWaiting,settingSentAt,System.currentTimeMillis())){settingsWaiting=false;state.message="Settings confirmation delayed. Refresh before retrying.";init();}if(RankingFlow59.expired(waiting,sentAt,System.currentTimeMillis())){waiting=false;state.message="The server has not replied yet. Refresh to retry, or Close.";init();}}
 public static void open(boolean admin){var mc=net.minecraft.client.Minecraft.getInstance();var s=new BankScreen52(admin,mc.screen);mc.setScreen(s);s.request("QUERY");}
 public static void openStatus(){
  var mc=net.minecraft.client.Minecraft.getInstance();var modal=new BankScreen52(true,mc.screen);
  modal.statusMode=true;mc.setScreen(modal);modal.request("STATUS");
 }
 void request(String action){boolean setting=action.equals("LEADERBOARD");if(setting?settingsWaiting:waiting)return;if(search!=null)query=search.getValue();var r=new BankServer52.Request();r.admin=admin;r.query=query;r.currency=currency;r.page=page;r.sequence=SEQUENCES.incrementAndGet();if(setting)settingSequence=r.sequence;else sequence=r.sequence;r.action=action;
  if(action.equals("LEADERBOARD")){r.expectedLeaderboard=state.leaderboardEnabled;r.expectedLeaderboardRevision=state.leaderboardRevision;r.leaderboardEnabled=!state.leaderboardEnabled;}else if(!action.equals("QUERY")&&!action.equals("STATUS")){if(selected==null)return;capture();r.target=selected.uuid;r.amount=Long.parseLong(amount);r.expected=selected.bank.getOrDefault(currency,0L);r.reason=reason;r.token=UUID.randomUUID().toString();}
  if(setting){settingsWaiting=true;settingSentAt=System.currentTimeMillis();}else{waiting=true;sentAt=System.currentTimeMillis();}try{ClientPlayNetworking.send(new BankRequest52(Economy67.JSON.toJson(r)));}catch(Exception e){if(setting)settingsWaiting=false;else waiting=false;state.message="Could not send request. Close and reconnect to retry.";}init();
 }
 void capture(){if(amountField!=null)amount=amountField.getValue();if(reasonField!=null)reason=reasonField.getValue();}
 void review(String op){capture();try{long value=Long.parseLong(amount);if(value<0||value>1_000_000_000L)throw new IllegalArgumentException("Amount must be 0 to 1,000,000,000");if(reason.isBlank())throw new IllegalArgumentException("Enter a reason for the audit log");long next=op.equals("SET")?value:selected.bank.getOrDefault(currency,0L)+(op.equals("ADD")?value:-value);if(next<0||next>1_000_000_000L)throw new IllegalArgumentException("Insufficient bank balance or balance limit");operation=op;confirm=true;state.message="";init();}catch(Exception e){state.message=e.getMessage();}}
 long next(){long n=Long.parseLong(amount),old=selected.bank.getOrDefault(currency,0L);return operation.equals("SET")?n:old+(operation.equals("ADD")?n:-n);}
 void button(int x,int y,int w,String label,boolean enabled,Runnable run){var b=new Action(x,y,w,label,run);b.active=enabled;addRenderableWidget(b);}
 void tab(int x,int y,int w,String label,CelestialKit.Tone tone,boolean chosen,Runnable run){var b=new Action(x,y,w,label,run);b.tone=tone;b.chosen=chosen;b.active=!waiting;addRenderableWidget(b);}
 final class Action extends net.minecraft.client.gui.components.Button {final int x,y,w;final String label;CelestialKit.Tone tone;boolean chosen;Action(int x,int y,int w,String label,Runnable run){super(x,y,w,26,net.minecraft.network.chat.Component.literal(label),v->run.run(),DEFAULT_NARRATION);this.x=x;this.y=y;this.w=w;this.label=label;}public void renderWidget(net.minecraft.client.gui.GuiGraphics g,int mx,int my,float dt){
  boolean over=mx>=x&&mx<x+w&&my>=y&&my<y+26||isFocused();
  if(neon())EditorSkin43.widget(g,x,y,w,26,label,0xffa6d4df,active,over);
  else if(tone!=null)CelestialKit.tab(g,x,y,w,26,label,tone,active||chosen,chosen,over);
  else CelestialKit.button(g,x,y,w,26,label,CelestialKit.Tone.ICE,active,over);
 }}
 net.minecraft.client.gui.components.EditBox input(int x,int y,int w,String value,int max){var name=net.minecraft.network.chat.Component.literal("Bank input");var f=neon()?NeonSkin.field(font,x,y,w,26,name):CelestialKit.search(font,x,y,w,26,name);f.setMaxLength(max);f.setValue(value);addRenderableWidget(f);return f;}
 protected void init(){
  if(search!=null)query=search.getValue();capture();search=null;amountField=null;reasonField=null;clearWidgets();var l=WishHud30.Layout.of(width,height);scale=l.scale();ox=l.x();oy=l.y();
  if(statusMode){
   button(195,442,125,"REFRESH",!waiting,()->request("STATUS"));
   button(645,442,120,"CLOSE",true,this::onClose);
   return;
  }
  if(!admin){
   button(RIGHT-62,24,62,"CLOSE",true,this::onClose);
   if(!WishClient27.rankingsEnabled())return;
   search=input(LEFT,62,700,query,64);search.setHint(net.minecraft.network.chat.Component.literal("Search player names").withColor(0x7f95b3));
   button(756,62,74,"SEARCH",!waiting,()->{page=0;request("QUERY");});button(840,62,74,"REFRESH",!waiting,()->request("QUERY"));
   int count=WishClient27.regularOnly()?1:KINDS.length,wide=(RIGHT-LEFT-12*(count-1))/count;
   for(int i=0;i<count;i++){String key=KINDS[i];tab(LEFT+i*(wide+12),96,wide,ScheduleSkin.display(key),TONES[i],key.equals(currency),()->{currency=key;page=0;request("QUERY");});}
   button(LEFT,488,82,"< PREVIOUS",!waiting&&page>0,()->{page--;request("QUERY");});button(RIGHT-82,488,82,"NEXT >",!waiting&&(page+1)*10<state.total,()->{page++;request("QUERY");});
   return;
  }
  button(818,15,110,"CLOSE",true,this::onClose);
  if(!manage)button(605,15,198,settingsWaiting?"RANKINGS: SAVING...":state.leaderboardEnabled?"RANKINGS: ON":"RANKINGS: OFF",!settingsWaiting&&state.admin&&state.leaderboardRevision>=0,()->request("LEADERBOARD"));

  if(manage&&selected!=null){
   if(confirm){button(240,366,230,"CONFIRM "+operation,!waiting,()->request(operation));button(490,366,230,"BACK",!waiting,()->{confirm=false;init();});return;}
   amountField=input(160,220,260,amount,10);reasonField=input(160,283,640,reason,120);
   button(160,340,145,"SET BALANCE",!waiting,()->review("SET"));button(325,340,145,"ADD",!waiting,()->review("ADD"));button(490,340,145,"REMOVE",!waiting,()->review("REMOVE"));button(655,340,145,"ZERO BANK",!waiting,()->{amount="0";amountField.setValue("0");review("SET");});
   button(365,395,230,"BACK TO PLAYERS",!waiting,()->{manage=false;init();});return;
  }
  search=input(32,61,430,query,64);button(476,61,110,"SEARCH",!waiting,()->{page=0;request("QUERY");});button(598,61,110,"REFRESH",!waiting,()->request("QUERY"));
  String[] keys=BankServer52.CURRENCIES;
  for(int i=0;i<keys.length;i++){String key=keys[i];button(32+i*129,104,120,(key.equals(currency)?"> ":"")+key,!waiting,()->{currency=key;page=0;request("QUERY");});}
  if(selected!=null&&state.admin)button(730,446,198,"MANAGE "+currency,!waiting,()->{amount="0";reason="";manage=true;init();});
  button(32,493,100,"PREVIOUS",!waiting&&page>0,()->{page--;request("QUERY");});button(828,493,100,"NEXT",!waiting&&(page+1)*10<state.total,()->{page++;request("QUERY");});
 }
 public boolean isPauseScreen(){return false;}
 public void renderBackground(net.minecraft.client.gui.GuiGraphics g,int mx,int my,float dt){} // Prevent Screen.render from blurring already-painted content.
 public void onClose(){if(manage){confirm=false;manage=false;init();}else minecraft.setScreen(previous);}
 void text(net.minecraft.client.gui.GuiGraphics g,String s,int x,int y,int color){if(neon())NeonSkin.text(g,s,x,y,color);else WishHud30.text(g,s,x,y,color);}
 public void render(net.minecraft.client.gui.GuiGraphics g,int mx,int my,float dt){
  if(neon())NeonSkin.backdrop(g,width,height);else CelestialKit.backdrop(g,width,height);var p=g.pose();p.pushPose();try{p.translate(ox,oy,0);p.scale((float)scale,(float)scale,1);
   if(statusMode){
    NeonSkin.panel(g,170,60,620,430);
    NeonSkin.title(g,"Server sync status",195,80,1.4f);
    var snapshot=state.syncStatus;
    if(snapshot!=null){
     text(g,"PostgreSQL enabled: "+(snapshot.postgresqlEnabled()?"Yes":"No"),195,115,0xffdbe8f3);
     text(g,"Settings sync enabled: "+(snapshot.syncEnabled()?"Yes":"No"),195,139,0xffdbe8f3);
     int y=172;
     if(snapshot.categories().isEmpty())text(g,"Shared settings: None",195,y,0xffb8d0df);
     for(String category:snapshot.categories()){
      String name=switch(category){
       case "shop"->"Shop offers";case "auto-shop"->"Auto Shop";case "quests"->"Quest settings";case "rankings"->"Rankings";case "quest-progress"->"Quest progress";case "pity-history"->"Pity and history";case "banners"->"Banners";case "backgrounds"->"Backgrounds";case "prism"->"Potential Prism";case "chest-loot"->"Chest loot";case "player-stats"->"Names and statistics";default->category;
      };
      var health=snapshot.health()==null?null:snapshot.health().get(category);
      String detail=health==null?"":health.state();
      if(health!=null&&health.lastSuccessEpochMs()>0){
       var checked=java.time.Instant.ofEpochMilli(health.lastSuccessEpochMs()).atZone(java.time.ZoneId.systemDefault()).toLocalTime().withNano(0);
       detail+=" / "+checked;
      }
      text(g,name+" / "+detail,195,y,0xffb8d0df);
      y+=19;
     }
    }
    if(waiting||snapshot==null||!state.message.isBlank())text(g,waiting?"Loading server status...":state.message,195,416,0xffe4cd96);
   }else if(!admin)leaderboard(g,(mx-ox)/scale,(my-oy)/scale);
   else{
   NeonSkin.title(g,"Player banks",32,19,1.65f);
   if(manage&&selected!=null){drawManager(g);}
   else {text(g,"Search players by name or UUID / select a row to manage",32,47,0xffa3bed1);
    text(g,"Rank",36,144,0xff91b1c5);text(g,"Player",104,144,0xff91b1c5);text(g,ScheduleSkin.display(currency)+" bank",382,144,0xff91b1c5);text(g,"50/50 wins",544,144,0xff91b1c5);text(g,"Early legends",746,144,0xff91b1c5);
    for(int i=0;i<Math.min(10,state.rows.size());i++){var r=state.rows.get(i);int y=163+i*24,rank=r.rank>0?r.rank:page*10+i+1;NeonSkin.row(g,32,y,896,22,rank==1?NeonSkin.Tone.GOLD:rank==2?NeonSkin.Tone.ICE:rank==3?NeonSkin.Tone.VIOLET:NeonSkin.Tone.ICE,r==selected);
     if(rank<=3)medal(g,rank,y,new int[]{0xffedcd7a,0xffbecfe4,0xffd89b72}[rank-1]);
     else text(g,""+rank,44,y+7,0xffbecad6);
     text(g,font.plainSubstrByWidth(r.name,250),104,y+7,-1);text(g,""+r.bank.getOrDefault(currency,0L),382,y+7,0xffe5d79e);text(g,font.plainSubstrByWidth(LuckStats53.rate(r.luck.wins,r.luck.trials),174),544,y+7,0xffbda8ef);text(g,font.plainSubstrByWidth(LuckStats53.rate(r.luck.early,r.luck.legends),174),746,y+7,0xff9dddc9);
    }
    if(state.rows.isEmpty())text(g,waiting?"Loading banks...":"No matching bank records.",40,180,0xffc8d7df);
    if(selected!=null&&state.admin){text(g,selected.name+" / "+selected.uuid,32,415,0xffe0d5ae);int i=0;for(String key:BankServer52.CURRENCIES){text(g,key+": "+selected.bank.getOrDefault(key,0L),32+(i%4)*220,432+(i/4)*15,0xffbcd2e1);i++;}text(g,"Carried "+currency+": "+(selected.online?selected.carried.getOrDefault(currency,0L):"UNKNOWN"),32,465,0xffa8bfd0);}
    else {text(g,"50/50 excludes guarantees. Early = Legendary before half its hard-pity threshold.",32,430,0xffb2c8d8);text(g,"Observed from Alpha53 onward. NO DATA means no recorded trials, not 0% luck.",32,448,0xff92afc2);}
    text(g,font.plainSubstrByWidth(state.message,890),32,479,0xff99b4c8);g.drawCenteredString(font,"Page "+(page+1)+" / "+Math.max(1,(state.total+9)/10)+"  /  "+state.total+" players",480,504,0xffcfdeeb);
   }
   }
   super.render(g,(int)((mx-ox)/scale),(int)((my-oy)/scale),dt);
  }finally{g.flush();p.popPose();}
 }
/** The players' ranking: medals for the first three places overall, plain numbers for everyone else. */
 private void leaderboard(net.minecraft.client.gui.GuiGraphics g,double mx,double my){
  var font=WishHud30.font();
  CelestialKit.window(g,14,6,932,528);
  CelestialKit.title(g,"Wish leaderboard",LEFT,28);
  CelestialKit.rule(g,LEFT,55,RIGHT-LEFT);
  if(!WishClient27.rankingsEnabled()){
   CelestialKit.labelCentred(g,"Rankings are turned off",480,240,1.4f,CelestialKit.TITLE);
   g.drawCenteredString(font,"Public rankings are disabled by the server.",480,266,CelestialKit.MUTED);
   return;
  }
  int[] columns={58,122,400,570,750};
  String[] heads={"Rank","Player",ScheduleSkin.display(currency)+" bank","50/50 wins","Early legends"};
  for(int i=0;i<heads.length;i++)g.drawString(font,heads[i],columns[i],132,0xffadc6e1,false);
  for(int i=0;i<Math.min(10,state.rows.size());i++){
   var r=state.rows.get(i);int y=ROWS+i*STEP,rank=r.rank>0?r.rank:page*10+i+1;
   CelestialKit.rank(g,LEFT,y,RIGHT-LEFT,ROW,CelestialKit.place(rank),mx>=LEFT&&mx<RIGHT&&my>=y&&my<y+ROW);
   CelestialKit.medal(g,rank,columns[0]+12,y+ROW/2f,24);
   int ty=y+(ROW-7)/2;
   g.drawString(font,font.plainSubstrByWidth(r.name,260),columns[1],ty,CelestialKit.BODY,true);
   g.drawString(font,String.format(Locale.ROOT,"%,d",r.bank.getOrDefault(currency,0L)),columns[2],ty,CelestialKit.Tone.GOLD.color,true);
   g.drawString(font,font.plainSubstrByWidth(ScheduleSkin.display(LuckStats53.rate(r.luck.wins,r.luck.trials)),170),columns[3],ty,r.luck.trials>0?CelestialKit.Tone.VIOLET.color:CelestialKit.OFF,true);
   g.drawString(font,font.plainSubstrByWidth(ScheduleSkin.display(LuckStats53.rate(r.luck.early,r.luck.legends)),155),columns[4],ty,r.luck.legends>0?CelestialKit.Tone.MINT.color:CelestialKit.OFF,true);
  }
  if(state.rows.isEmpty())g.drawCenteredString(font,waiting?"Loading the rankings...":"No players match this search.",480,270,CelestialKit.MUTED);
  g.drawString(font,"Banked wishes only. 50/50 leaves out guaranteed wins. Early means a Legendary before half its hard pity.",LEFT,453,CelestialKit.MUTED,false);
  g.drawString(font,"Counted from Alpha53 onward. \"No data\" means nothing recorded yet, not 0% luck.",LEFT,467,CelestialKit.OFF,false);
  String status=font.plainSubstrByWidth(state.message,560);
  if(!status.isEmpty())g.drawCenteredString(font,status,480,484,CelestialKit.Tone.ICE.color);
  g.drawCenteredString(font,"Page "+(page+1)+" / "+Math.max(1,(state.total+9)/10)+"  /  "+state.total+(state.total==1?" player":" players"),480,498,CelestialKit.MUTED);
 }
 void medal(net.minecraft.client.gui.GuiGraphics g,int rank,int y,int color){
  int alpha=35+(int)(15*(1+Math.sin(System.nanoTime()/500_000_000d+rank)));g.fill(39,y,68,y+22,(alpha<<24)|(color&0xffffff));
  // Stepped metal rim and short ribbons, clear at Minecraft GUI scales.
  g.fill(48,y+1,60,y+20,color);g.fill(43,y+5,65,y+16,color);g.fill(46,y+3,62,y+18,color);g.fill(46,y+6,62,y+16,0xff243c4b);g.fill(49,y+3,59,y+18,0xff243c4b);
  g.fill(45,y+18,49,y+22,color);g.fill(59,y+18,63,y+22,color);g.drawCenteredString(font,""+rank,54,y+7,color);
 }
 void drawManager(net.minecraft.client.gui.GuiGraphics g){NeonSkin.panel(g,120,110,720,340);NeonSkin.title(g,font.plainSubstrByWidth(selected.name+" / "+currency,480),160,132,1.3f);text(g,"Stored bank: "+selected.bank.getOrDefault(currency,0L)+" / carried items are unaffected",160,162,0xffb7d2df);
  if(confirm){text(g,operation+" / "+selected.bank.getOrDefault(currency,0L)+" -> "+next(),160,220,0xfff3dba2);text(g,"Reason: "+font.plainSubstrByWidth(reason,610),160,260,0xffb8d1df);text(g,"This changes only this player's selected bank currency.",160,300,0xffc3d4df);}
  else {text(g,"AMOUNT / whole number",160,202,0xffabc4d5);text(g,"AUDIT REASON",160,265,0xffabc4d5);}
  text(g,font.plainSubstrByWidth(waiting?"Saving...":state.message,640),160,466,0xffdfbd9b);
 }
 public boolean mouseClicked(double x,double y,int b){double a=(x-ox)/scale,c=(y-oy)/scale;if(b==0&&!statusMode&&!manage&&!waiting&&admin&&a>=32&&a<928&&c>=163&&c<403){int row=(int)(c-163)/24;if(row<state.rows.size()){selected=state.rows.get(row);init();GachaOptions.click();}return true;}return super.mouseClicked(a,c,b);}
 public boolean mouseDragged(double x,double y,int b,double dx,double dy){return super.mouseDragged((x-ox)/scale,(y-oy)/scale,b,dx/scale,dy/scale);}
 public boolean mouseReleased(double x,double y,int b){return super.mouseReleased((x-ox)/scale,(y-oy)/scale,b);}
}
