package com.cobbleserverutils.client;

/** Pure presentation timeline in the pull screen's 640 x 360 coordinate space. */
public final class PackShow {
    private PackShow() {}
    /** The name under which the pouch itself is asked for. */
    static final String POUCH = "pouch";
    public interface Draw {
        void sprite(String texture, double x, double y, double w, double h, double opacity, int tint, double angle);
    }
    private static final int WHITE = 0xffffff;
    private static final int[] INK = {0x7dfaff,0xe0a4ff,0xffdf4a,0xff5e79,0xffffff};
    private static double unit(double x) {return Math.max(0,Math.min(1,x));}
    private static double smooth(double x) {x=unit(x);return x*x*(3-2*x);}
    private static double mix(double a,double b,double t){return a+(b-a)*t;}
    private static double bump(double t,double at,double width){
        double u=(t-at)/width;
        return Math.exp(-u*u);
    }

    /** cover makes the backdrop reach the edges of a window that is wider or taller than the stage. */
    public static void render(Draw d,double t,int variant,boolean ready,boolean still,double cover){
        double motion=still?0:1;
        int foil=ready&&t>=2.45?variant:4;
        double age=ready?t-3.3:-1;
        double open=smooth(age/.38);
        double shake=motion*(bump(t,1.52,.1)+1.35*bump(t,2.11,.12)+2.2*bump(t,3.04,.21));
        double hit=motion*bump(age,.08,.105);
        double cx=320+hit*5*Math.sin(age*88),cy=176+hit*4*Math.sin(age*67);
        d.sprite("pop_stage",cx,cy,662*cover,374*cover,1,WHITE,0);
        d.sprite("light_01",cx,cy,565,390,.24+open*.22,INK[foil],0);
        if(age<.58){
            double enter=unit((t-.34)/.38);
            double bounce=motion*(bump(t,.84,.085)*20+bump(t,1.04,.05)*4);
            double squash=motion*(.16*bump(t,.72,.046)-.06*bump(t,.86,.09)+.09*bump(t,1.54,.076)+.12*bump(t,2.12,.076));
            double swell=ready?smooth((t-2.45)/.76):0;
            double scale=(1+.19*swell)*(.65+.35*enter);
            double x=cx+shake*2.7*Math.sin(t*69);
            double y=cy-295*motion*(1-enter*enter)-bounce+108*squash+motion*3*Math.sin(t*4);
            double w=151*scale*(1+squash),h=203*scale*(1-squash);
            double a=motion*(-.55*(1-enter)+.045*Math.sin(t*4)+shake*.052*Math.sin(t*52));
            double opacity=1-smooth(age/.45);
            d.sprite("pop_shadow",320,294,200+80*squash,35,opacity*enter,WHITE,0);
            d.sprite("light_01",x,y,300,305,opacity*(.32+swell*.6),INK[foil],0);
            if(!still){
                double land=unit((t-.705)/.44);
                if(land>0&&land<1){
                    double spread=1-Math.pow(1-land,3);
                    d.sprite("pop_orbit",320,290,110+260*spread,15+38*spread,1-land,WHITE,0);
                    for(int k=-1;k<=1;k+=2){
                        d.sprite("pop_puff",320+k*(53+76*spread),286-19*land,56+38*land,31+22*land,1-land*land,WHITE,k*.22);
                    }
                }
                double charge=ready?unit((t-2.46)/.84):0;
                if(charge>0&&age<0){
                    d.sprite("pop_streak",x,y,615-charge*214,452-charge*130,.7*charge,INK[foil],.024);
                    for(int j=0;j<13;j++){
                        double u=(charge*1.85+j*.618)%1,r=222-135*u,b=j*2.4+.32*charge;
                        d.sprite("star_04",x+r*Math.cos(b),y+.78*r*Math.sin(b),7+13*u,7+13*u,
                            Math.sin(u*Math.PI)*charge,INK[foil],b);
                    }
                }
            }
            if(shake>.02){
                for(int k=-1;k<=1;k+=2)for(int i=0;i<3;i++)
                    d.sprite("pop_chip",x+k*(w*.61+10+i*3),y-48+i*29,6,19,unit(shake),WHITE,k*(.95+.6*i));
            }
            if(shake>.12){
                for(int side=-1;side<=1;side+=2){
                    double bolt=22+18*shake;
                    d.sprite("pop_zap",x+side*(w*.59+19),y-72,bolt,bolt,unit(shake*1.4),WHITE,side==1?.13:-1.44);
                }
            }
            double drop=motion*unit(age/.55);
            d.sprite(POUCH,x,y+drop*drop*120,w,h*1.04,opacity,WHITE,a+.6*drop);
            if(ready&&!still&&t>=2.45&&t<2.78){
                double sweep=(t-2.45)/.33;
                d.sprite("star_04",x+w*(sweep-.5),y-h*(.29+.13*sweep),29,29,Math.sin(sweep*Math.PI),WHITE,sweep*1.4);
                d.sprite("light_01",x+w*(sweep-.5),y,w*.32,h,Math.sin(sweep*Math.PI)*.54,WHITE,a+.15);
            }
            double rip=ready?smooth((t-2.76)/.56):0;
            if(rip>0&&rip<1)d.sprite("spark_01",x+w*(rip-.5),y-h*.48,42,42,Math.sin(Math.PI*rip),WHITE,rip);
        }
        if(age<0)return;
        if(!still&&age<1.65){
            double ring=unit(age/.68);
            if(ring<1){
                double radius=140+565*(1-Math.pow(1-ring,2));
                d.sprite("pop_orbit",cx,cy,radius,radius,.79*(1-ring),INK[foil],ring*.56);
            }
            for(int i=0;i<12;i++){
                double u=unit((age-.028*(i%3))/.86);
                if(u<=0||u>=1)continue;
                double a=i*Math.PI/6+.19, r=65+(155+25*(i%3))*(1-Math.pow(1-u,3));
                double size=58+53*Math.sin(u*Math.PI);
                d.sprite("pop_puff",cx+Math.cos(a)*r,cy+Math.sin(a)*r*.62-22*u,size,size*.74,
                        (1-smooth((u-.37)/.63))*smooth(u*7),WHITE,a+u*.46);
            }
            double impact=1-smooth((age-.115)/.32);
            double radius=500*smooth(age/.15);
            d.sprite("pop_bang",cx,cy,radius,radius*.8,impact,WHITE,-.11+age*.35);
            d.sprite("pop_streak",cx,cy,360+open*415,250+open*345,1-smooth(age/.65),INK[foil],0);
            for(int i=0;i<38+variant*7;i++){
                double u=unit((age-i%4*.018)/1.5),angle=i*2.39996;
                double r=(155+i*31%238)*(1-Math.pow(1-u,3));
                double dx=r*Math.cos(angle),dy=r*.6*Math.sin(angle)-220*u+490*u*u;
                if(Math.abs(dx)>332||Math.abs(dy)>196)continue;
                d.sprite(i%6==0?"star_04":i%5==0?"pop_curl":"pop_chip",cx+dx,cy+dy,(i%5==0?15:7)*Math.abs(Math.cos(i+u*15))+1,i%5==0?24:6+i%9,
                        1-u*u,INK[(i+variant)%5],angle+u*9);
            }
        }
    }
}
