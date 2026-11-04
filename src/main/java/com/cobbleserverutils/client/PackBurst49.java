package com.cobbleserverutils.client;
/** Deterministic presentation timing; no reward or network state. */
public final class PackBurst49 {
 public static double clamp(double p){return Math.max(0,Math.min(1,p));}
 public static double smooth(double p){p=clamp(p);return p*p*(3-2*p);}
 public static double pressure(double t,boolean ready){return ready?smooth((t-1.15)/1.45)*(1-smooth((t-2.78)/.25)):0;}
 public static double release(double t,boolean ready){return ready?smooth((t-2.76)/.43):0;}
 public static double swell(double t,boolean ready){double p=pressure(t,ready);return p*(.10+.035*Math.sin(t*31));}
 public record Pose(double x,double y,double angle,double alpha){}
 public static Pose card(double t,int variant,int index,int count){
  int n=Math.max(1,Math.min(5,count));double offset=index-(n-1)/2d;
  double p=clamp((t-3.28-index*.035)/1.30),arc=Math.sin(p*Math.PI),x=320+index*3*p,y=126+(37-index*3)*p,angle=index*.025*p;
  switch(variant){
   case 1->{double a=(1-p)*Math.PI*2+offset*.44;x+=Math.sin(a)*arc*92;y-=Math.cos(a)*arc*23+arc*18;angle+=Math.sin(a)*arc*.55;}
   case 2->{x+=offset*26*arc;y-=arc*(40+index*1.5);angle+=offset*.18*arc;}
   case 3->{x+=offset*91*arc;y-=arc*(27-Math.abs(offset)*5);angle+=offset*.44*arc;}
   default->{x+=offset*61*arc;y-=arc*39;angle+=offset*.26*arc;}
  }
  double landing=Math.max(0,t-4.65);if(landing>0)y+=Math.sin(landing*19)*Math.exp(-landing*8)*3;
  return new Pose(x,y,angle,smooth(p*8));
 }
 public static double glow(double t){return smooth((t-3.18)/.18)*(1-smooth((t-3.5)/.43));}
}
