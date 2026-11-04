package com.cobbleserverutils.client;
import java.lang.reflect.*;import java.util.*;

/** Presentation-only reveal state; rewards are still granted by the existing server flow. */
public final class CardUnboxing65 {
 private static final Map<Object,Session> SESSIONS=new WeakHashMap<>();
 private static final Map<String,Method> METHODS=new HashMap<>();
 private static boolean failed;
 private static final class Session {String key;List<Card> cards=new ArrayList<>();double mx,my;Rect all,done;long lastSound;}
 private static final class Card {Object parsed,tier;String label,description;int rgb,power;boolean pokemon,sounded;long start;Rect rect;}
 private record Rect(double x,double y,double r,double b){boolean hit(double px,double py){return px>=x&&px<r&&py>=y&&py<b;}}
 public static void begin(Object screen,int mx,int my){try{WishAudio63.phase(screen,String.valueOf(field(screen,"phase")));if(!"REVEAL".equals(String.valueOf(field(screen,"phase")))){SESSIONS.remove(screen);return;}Session s=SESSIONS.get(screen);if(s!=null){s.mx=mx;s.my=my;}}catch(Throwable e){error(e);}}
 public static void deferSound(Object screen,Object tier){}
 private static Session session(Object screen)throws Exception{
  Object results=field(screen,"revealResults");List<?> list=results instanceof List<?> l?l:List.of();String key=String.valueOf(field(screen,"revealStart"))+"|"+list;
  Session s=SESSIONS.get(screen);if(s!=null&&key.equals(s.key))return s;s=new Session();s.key=key;
  if(list.isEmpty())s.cards.add(card(field(screen,"revealTier"),String.valueOf(field(screen,"revealDesc"))));
  else for(Object pair:list)s.cards.add(card(call(pair,"getFirst"),String.valueOf(call(pair,"getSecond"))));
  SESSIONS.put(screen,s);return s;
 }
 private static Card card(Object tier,String desc)throws Exception{Card c=new Card();c.tier=tier;c.description=desc;c.label=String.valueOf(tier);c.label=switch(c.label){case "COMUM"->"COMMON";case "RARO"->"RARE";case "EPICO"->"EPIC";case "LENDARIO"->"LEGENDARY";default->c.label;};c.rgb=((Number)call(tier,"getRgb")).intValue();c.parsed=mod("com.cobbleserverutils.animation.PokemonCardSupport","parse",desc);c.pokemon=Boolean.TRUE.equals(call(c.parsed,"pokemon"));c.power=!c.pokemon?0:c.label.contains("LEGEND")?4:c.label.contains("ULTRA")?3:c.label.contains("EPIC")?2:1;return c;}
 public static boolean click(Object screen,double mx,double my,int button){
  try{if(!AstralPull65.cardsReady(screen))return true;if(failed||!"REVEAL".equals(String.valueOf(field(screen,"phase"))))return false;Session s=session(screen);if(button!=0)return true;long now=System.nanoTime();
   if(complete(s,now)&&s.done!=null&&s.done.hit(mx,my)){call(screen,"click");return false;}
   if(s.all!=null&&s.all.hit(mx,my)&&!complete(s,now)){int n=0;for(Card c:s.cards)if(c.start==0)c.start=now+(n++)*65_000_000L;if(n>0)WishAudio63.flip();return true;}
   for(Card c:s.cards)if(c.rect!=null&&c.rect.hit(mx,my)){if(c.start==0){c.start=now;WishAudio63.flip();}return true;}
   return true;
  }catch(Throwable e){error(e);return false;}
 }
 static double progress(long start,long now,int power){return start==0?0:Math.max(0,Math.min(1,(now-start)/(double)(420_000_000L+power*75_000_000L)));}
 private static boolean complete(Session s,long now){for(Card c:s.cards)if(c.start==0||progress(c.start,now,c.power)<1)return false;return true;}
 public static void multi(Object screen,Object gui){
  try{Session s=session(screen);Object font=font(screen);int pl=((Number)call(screen,"pl")).intValue(),pt=((Number)call(screen,"pt")).intValue(),cx=((Number)call(screen,"capsuleX")).intValue();
   fill(gui,pl+4,pt+42,pl+516,pt+366,0xff080d17);border(gui,pl+4,pt+42,pl+516,pt+366,1,0x664c586c);
   text(gui,font,"YOUR "+s.cards.size()+" REWARDS",cx,pt+48,0xffe9cb75,.9f);
   int cols=Math.min(5,s.cards.size()),rows=(s.cards.size()+cols-1)/cols,w=cols>=5?98:Math.min(124,(504-(cols-1)*5)/cols),h=rows<=1?184:140,gap=cols>=5?3:5,left=cx-(cols*w+(cols-1)*gap)/2;
   Object pose=pushShake(gui,s);try{for(int i=0;i<s.cards.size();i++)renderCard(screen,gui,font,s,s.cards.get(i),left+i%cols*(w+gap),pt+64+i/cols*(h+6),w,h,i,false);panelFlash(gui,s,pl,pt);}finally{pop(gui,pose);}
   footer(screen,gui,font,s,pl,pt);
  }catch(Throwable e){error(e);try{mod("com.cobbleserverutils.animation.MultiPrizeCardHooks","render",screen,gui);}catch(Throwable ignored){}}
 }
 public static void single(Object screen,Object gui,int cx,int y,float alpha){
  try{Session s=session(screen);Object f=font(screen);int pl=((Number)call(screen,"pl")).intValue(),pt=((Number)call(screen,"pt")).intValue();fill(gui,pl+4,pt+42,pl+516,pt+366,0xff080d17);border(gui,pl+4,pt+42,pl+516,pt+366,1,0x664c586c);text(gui,f,"YOUR REWARD",cx,pt+48,0xffe9cb75,.9f);Object pose=pushShake(gui,s);try{renderCard(screen,gui,f,s,s.cards.get(0),cx-152,pt+96,304,200,0,true);panelFlash(gui,s,pl,pt);}finally{pop(gui,pose);}footer(screen,gui,f,s,pl,pt);}
  catch(Throwable e){error(e);try{mod("com.cobbleserverutils.animation.PrizeCardHooks","render",screen,gui,cx,y,alpha);}catch(Throwable ignored){}}
 }
 private static void renderCard(Object screen,Object gui,Object font,Session s,Card c,int x,int y,int w,int h,int index,boolean single)throws Exception{
  long now=System.nanoTime();double p=progress(c.start,now,c.power);c.rect=rect(gui,x,y,x+w,y+h);boolean hover=c.rect.hit(s.mx,s.my),front=c.start!=0&&p>=.5;Object pose=call(gui,new String[]{"pose","getMatrices","pose"});
  call(pose,new String[]{"pushPose","push","pushPose"});
  try{double arrive=AstralPull65.arrival(screen);if(arrive<1){double flight=AstralPull65.smooth((arrive*.90-(index/5)*.08)/.75),sx=((Number)call(screen,"capsuleX")).doubleValue(),sy=((Number)call(screen,"pt")).doubleValue()+175;numeric(pose,new String[]{"translate","translate"},(sx-x-w/2.0)*(1-flight),(sy-y-h/2.0)*(1-flight),0);numeric(pose,new String[]{"translate","translate"},x+w/2.0,y+h/2.0,0);numeric(pose,new String[]{"scale","scale"},.12+.88*flight,.12+.88*flight,1);numeric(pose,new String[]{"translate","translate"},-x-w/2.0,-y-h/2.0,0);}
   double width=p==0||p==1?1:Math.max(.035,Math.abs(Math.cos(Math.PI*p)));double lift=p>0&&p<1?-4*Math.sin(Math.PI*p):c.start==0&&hover?-2:0;
   numeric(pose,new String[]{"translate","translate"},x+w/2.0,y+h/2.0+lift,0);numeric(pose,new String[]{"scale","scale"},width,1,1);numeric(pose,new String[]{"translate","translate"},-x-w/2.0,-y-h/2.0,0);
   if(!front){back(gui,font,x,y,w,h,index,hover,now);if(c.power>0&&p>0){int a=(int)(p*210);border(gui,x+3,y+3,x+w-3,y+h-3,2,a<<24|0xc8f2ff);}}
   else {if(single)mod("com.cobbleserverutils.animation.PrizeCardHooks","render",screen,gui,x+w/2,y,1f);else mod("com.cobbleserverutils.animation.MultiPrizeCardHooks","drawCard",gui,font,x,y,w,h,c.rgb,c.label,c.parsed,System.currentTimeMillis(),index);
    if(!c.sounded){c.sounded=true;RevealExperience63.revealed(screen,c.description,String.valueOf(call(c.tier,"getDisplayKey")));WishAudio63.reveal(c.power);}
    if(c.pokemon){effects(gui,c,x,y,w,h,p,now);celebrate(gui,c,x,y,w,h,now);}
   }
  }finally{try{call(gui,new String[]{"flush","draw","flush"});}finally{call(pose,new String[]{"popPose","pop","popPose"});}}
 }
 private static void back(Object g,Object f,int x,int y,int w,int h,int index,boolean hover,long now)throws Exception{
  gradient(g,x,y,x+w,y+h,hover?0xff233859:0xff182a46,0xff0b1123);border(g,x,y,x+w,y+h,2,hover?0xffe3cd86:0xffa6aec0);border(g,x+4,y+4,x+w-4,y+h-4,1,0xff536c91);
  int cx=x+w/2,cy=y+h/2,r=Math.min(17,w/5);for(int yy=-r;yy<=r;yy++){int half=(int)Math.sqrt(r*r-yy*yy);fill(g,cx-half,cy+yy,cx+half+1,cy+yy+1,yy<0?0xff7bace0:0xffe1e0d0);}fill(g,cx-r,cy-1,cx+r+1,cy+2,0xff182339);fill(g,cx-5,cy-5,cx+6,cy+6,0xff182339);fill(g,cx-2,cy-2,cx+3,cy+3,0xffebd58f);
  for(int i=0;i<4;i++){int px=x+12+(i*23)%(w-24),py=y+33+(i*37)%(h-57);int a=(int)(40+35*(1+Math.sin(now/900_000_000.0+i)));star(g,px,py,1,a<<24|0xbadfff);}
  text(g,f,"WISH",cx,y+15,0xffe8d793,.85f);text(g,f,"CLICK TO REVEAL",cx,y+h-21,hover?0xfffaf0c3:0xffaabbd2,w>200?.8f:.59f);text(g,f,String.format("%02d",index+1),cx,y+h-11,0xff7186a3,.6f);
 }
 private static void effects(Object g,Card c,int x,int y,int w,int h,double p,long now)throws Exception{
  int color=c.power>=3?0xffd98b:c.power==2?0xc4a4fa:0x9fdaed;double t=(now-c.start)/1e9-(.42+c.power*.075)/2;float burst=(float)Math.max(0,1-t/1.0);int a=(int)(25+12*Math.sin(now/900_000_000.0));border(g,x-1,y-1,x+w+1,y+h+1,1,a<<24|color);
  for(int i=0;i<2+c.power*2;i++){double along=(i/(double)(2+c.power*2)+now/18e9)%1,perimeter=2.0*(w+h),d=along*perimeter;int px,py;if(d<w){px=x+(int)d;py=y+3;}else if((d-=w)<h){px=x+w-3;py=y+(int)d;}else if((d-=h)<w){px=x+w-(int)d;py=y+h-3;}else{px=x+3;py=y+h-(int)(d-w);}star(g,px,py,1,((int)(35+burst*90))<<24|color);}
  if(burst>0&&t>=0){int spread=2+(int)((1-burst)*(3+c.power));border(g,x-spread,y-spread,x+w+spread,y+h+spread,1,((int)(burst*(45+c.power*14)))<<24|color);}
 }

 /** A short damped movement of the reward area; footer stays still. */
 static double impact(long start,long now,int power){if(start==0||power<2)return 0;double t=(now-start)/1e9-(.42+power*.075)/2;return t<0||t>.32?0:Math.pow(1-t/.32,2)*(power==2?.55:power==3?1.15:1.8);}
 private static double strength(Session s,long now){double v=0;for(Card c:s.cards)v=Math.max(v,impact(c.start,now,c.power));return v;}
 private static Object pushShake(Object gui,Session s)throws Exception{Object p=call(gui,new String[]{"pose","getMatrices","pose"});call(p,new String[]{"pushPose","push","pushPose"});long now=System.nanoTime();double a=strength(s,now);numeric(p,new String[]{"translate","translate"},Math.sin(now/19_000_000.0)*a,Math.cos(now/23_000_000.0)*a*.65,0);return p;}
 private static void pop(Object gui,Object pose)throws Exception{try{call(gui,new String[]{"flush","draw","flush"});}finally{call(pose,new String[]{"popPose","pop","popPose"});}}
 private static void panelFlash(Object gui,Session s,int x,int y)throws Exception{double a=strength(s,System.nanoTime());if(a>0){int alpha=(int)(a*9);border(gui,x+6,y+44,x+514,y+353,3,(alpha<<24)|0xffe5bb);}}
 private static void celebrate(Object g,Card c,int x,int y,int w,int h,long now)throws Exception{
  if(c.power<1||c.start==0)return;double t=(now-c.start)/1e9-(.42+c.power*.075)/2;if(t<0||t>1.15)return;
  double fade=Math.pow(1-t/1.15,2);int color=c.power==1?0xa6f1ff:c.power==2?0xd2b8ff:c.power==3?0xffd875:0xffedb7;
  // Sweep a soft highlight across the card once, without covering its text.
  if(t<.5){int beam=x+(int)((w+30)*t/.5)-15;for(int j=-5;j<=5;j++){int px=beam+j;if(px>x+3&&px<x+w-3)fill(g,px,y+3,px+1,y+h-3,((int)((1-Math.abs(j)/6.0)*(1-t/.5)*(42+c.power*7))<<24)|color);}}
  // Two expanding rings of discrete glints, including Rare, visible outside the flip transform.
  int rays=10+c.power*4;double cx=x+w*.5,cy=y+h*.42;
  for(int i=0;i<rays;i++){double angle=i*Math.PI*2/rays+.18*Math.sin(i*7.0);double dx=Math.cos(angle),dy=Math.sin(angle);double edge=Math.min((w*.48)/Math.max(.001,Math.abs(dx)),(h*.40)/Math.max(.001,Math.abs(dy)));double dist=edge+3+t*(9+c.power*3);int px=(int)(cx+dx*dist),py=(int)(cy+dy*dist);int alpha=(int)(fade*(85+c.power*20));star(g,px,py,i%4==0?2:1,alpha<<24|color);if(c.power>=1){for(int k=2;k<4+c.power;k++)fill(g,px-(int)(dx*k),py-(int)(dy*k),px-(int)(dx*k)+1,py-(int)(dy*k)+1,(alpha/2)<<24|color);}}
 }
 private static void footer(Object screen,Object g,Object f,Session s,int x,int y)throws Exception{
  boolean done=complete(s,System.nanoTime());fill(g,x+5,y+357,x+515,y+387,0xff111927);String label=!AstralPull65.cardsReady(screen)?"MATERIALIZING...":done?"CONTINUE":"REVEAL ALL";int bx=x+337,by=y+361,bw=164,bh=21;Rect r=rect(g,bx,by,bx+bw,by+bh);if(done){s.done=r;s.all=null;}else{s.all=r;s.done=null;}
  fill(g,bx,by,bx+bw,by+bh,r.hit(s.mx,s.my)?0xff3a5274:0xff273d59);border(g,bx,by,bx+bw,by+bh,1,0xff7d91ac);text(g,f,label,bx+bw/2,by+7,0xffece2ba,.75f);long count=s.cards.stream().filter(c->c.start!=0&&progress(c.start,System.nanoTime(),c.power)==1).count();text(g,f,count+" / "+s.cards.size()+" REVEALED",x+160,y+368,0xffaab8ca,.75f);
 }
 private static Rect rect(Object g,int x,int y,int r,int b)throws Exception{Object p=call(g,new String[]{"pose","getMatrices","pose"}),e=call(p,new String[]{"last","peek","last"}),m=call(e,new String[]{"pose","getPositionMatrix","pose"});Class<?> v=Class.forName("org.joml.Vector3f");Object a=v.getConstructor().newInstance(),z=v.getConstructor().newInstance();Method t=m.getClass().getMethod("transformPosition",float.class,float.class,float.class,v);t.invoke(m,(float)x,(float)y,0f,a);t.invoke(m,(float)r,(float)b,0f,z);return new Rect(v.getField("x").getFloat(a),v.getField("y").getFloat(a),v.getField("x").getFloat(z),v.getField("y").getFloat(z));}
 private static void star(Object g,int x,int y,int r,int c)throws Exception{fill(g,x-r,y,x+r+1,y+1,c);fill(g,x,y-r,x+1,y+r+1,c);}
 private static Object font(Object s)throws Exception{return field(s,"font","font");}
 private static void text(Object g,Object f,String s,int x,int y,int c,float scale)throws Exception{mod("com.cobbleserverutils.animation.MultiPrizeCardHooks","drawCenteredScaled",g,f,s,x,y,c,scale);}
 private static void fill(Object g,int x,int y,int r,int b,int c)throws Exception{call(g,new String[]{"fill","fill"},x,y,r,b,c);}
 private static void gradient(Object g,int x,int y,int r,int b,int a,int c)throws Exception{call(g,new String[]{"fillGradient","fillGradient"},x,y,r,b,a,c);}
 private static void border(Object g,int x,int y,int r,int b,int w,int c)throws Exception{fill(g,x,y,r,y+w,c);fill(g,x,b-w,r,b,c);fill(g,x,y,x+w,b,c);fill(g,r-w,y,r,b,c);}
 private static void numeric(Object p,String[] names,double x,double y,double z)throws Exception{for(String n:names)for(Method m:p.getClass().getMethods())if(m.getName().equals(n)&&m.getParameterCount()==3){if(m.getParameterTypes()[0]==float.class)m.invoke(p,(float)x,(float)y,(float)z);else if(m.getParameterTypes()[0]==double.class)m.invoke(p,x,y,z);else continue;return;}throw new NoSuchMethodException();}
 private static Object field(Object o,String... names)throws Exception{for(String n:names)for(Class<?> c=o.getClass();c!=null;c=c.getSuperclass())try{Field f=c.getDeclaredField(n);f.setAccessible(true);return f.get(o);}catch(NoSuchFieldException ignored){}throw new NoSuchFieldException(Arrays.toString(names));}
 private static Object mod(String c,String n,Object... args)throws Exception{return invoke(Class.forName(c),null,new String[]{n},args);}
 private static Object call(Object o,String n,Object...args)throws Exception{return call(o,new String[]{n},args);}
 static Object call(Object o,String[] n,Object...args)throws Exception{return invoke(o.getClass(),o,n,args);}
 private static Object invoke(Class<?> type,Object owner,String[] names,Object...args)throws Exception{String key=type.getName()+Arrays.toString(names)+Arrays.toString(Arrays.stream(args).map(a->a==null?null:a.getClass()).toArray());Method known=METHODS.get(key);if(known!=null)return known.invoke(owner,args);for(Class<?> c=type;c!=null;c=c.getSuperclass())for(Method m:c.getDeclaredMethods())if(Arrays.asList(names).contains(m.getName())&&m.getParameterCount()==args.length){Class<?>[] p=m.getParameterTypes();boolean ok=true;for(int i=0;i<p.length;i++)if(args[i]!=null&&!p[i].isInstance(args[i])&&!(p[i].isPrimitive()&&args[i] instanceof Number))ok=false;if(ok){m.setAccessible(true);METHODS.put(key,m);return m.invoke(owner,args);}}throw new NoSuchMethodException(type+Arrays.toString(names));}
 private static void error(Throwable t){if(!failed){failed=true;System.err.println("[CobbleGacha] Card unboxing failed: "+t);t.printStackTrace();}}
}


