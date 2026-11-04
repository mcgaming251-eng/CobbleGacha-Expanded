package com.cobbleserverutils.economy;
import net.minecraft.*;
import com.cobbleserverutils.client.CelestialSkin31;
import com.cobbleserverutils.client.UiStyle36;

/** Procedural pixel ornaments; no textures, gameplay state or per-frame allocations. */
public final class ShopTheme72 {
    public static void background(net.minecraft.client.gui.GuiGraphics g,boolean premium,double time){
        background(g,premium,time,900);
    }
    public static void background(net.minecraft.client.gui.GuiGraphics g,boolean premium,double time,int width){
        if(UiStyle36.modern()){
            CelestialSkin31.texture(g,"observatory",0,0,width,600,.82f,0xffffff,0);
            g.fillGradient(0,0,width,600,0x9b0b1823,0xe9071220);
            g.fillGradient(12,12,width-12,588,0x99182534,0xd80a1725);
            g.fill(12,11,width-12,13,premium?0xffb59adb:0xffd6c48f);
            g.fill(12,67,width-12,68,0xff657f8c);
            g.fill(22,108,width-22,109,premium?0xffa58ac1:0xff78bec7);
            for(int i=0;i<18;i++){int x=31+(i*139)%Math.max(1,width-67),y=118+(i*103)%432;int alpha=28+(int)(19*Math.sin(time*.55+i));star(g,x,y,i%6==0?2:1,(alpha<<24)|(premium?0xc1a4eb:0x8bd7e5));}
            int c=premium?0xffbba4d8:0xffcdbb8c;
            corner(g,12,12,1,1,c);corner(g,width-12,12,-1,1,c);
            corner(g,12,588,1,-1,c);corner(g,width-12,588,-1,-1,c);
            return;
        }
        int hue=premium?0xbba0ff:0x73dfdf;
        g.fill(10,10,890,590,0xff526b85);
        g.fillGradient(12,12,888,588,0xff101d31,0xff081221);
        for(int i=0;i<36;i++){
            int x=25+(i*137)%848,y=122+(i*83)%413;
            int a=(int)(12+14*(1+Math.sin(time*.65+i*1.7)));
            star(g,x,y,i%7==0?2:1,(a<<24)|hue);
        }
        // Quiet orbital lines and a faint Pokeball seal stay behind content.
        ball(g,790,442,78,0x102e748f);
        g.fillGradient(14,14,886,67,0xff24344a,0xff17263b);
        g.fill(24,67,876,68,0xff8d8169);
        g.fill(24,68,200,69,0xffd8bd80);
        g.fill(24,109,876,110,0xff30495f);
        // Four properly oriented corner brackets.
        int corner=0xffe2cb94;
        // top-left
        g.fill(14,14,22,16,corner);g.fill(14,14,16,22,corner);
        // top-right
        g.fill(878,14,886,16,corner);g.fill(884,14,886,22,corner);
        // bottom-left -- tucked lower into the bottom frame
        g.fill(14,584,22,586,corner);g.fill(14,578,16,586,corner);
        // bottom-right -- tucked lower into the bottom frame
        g.fill(878,584,886,586,corner);g.fill(884,578,886,586,corner);
    }
    private static void corner(net.minecraft.client.gui.GuiGraphics g,int x,int y,int horizontal,int vertical,int color){
        int left=horizontal>0?x:x-12,top=vertical>0?y:y-12;
        g.fill(left,vertical>0?y:y-2,left+12,vertical>0?y+2:y,color);
        g.fill(horizontal>0?x:x-2,top,horizontal>0?x+2:x,top+12,color);
    }
    public static void tabs(net.minecraft.client.gui.GuiGraphics g,boolean premium){
        tabs(g,premium,900);
    }
    public static void tabs(net.minecraft.client.gui.GuiGraphics g,boolean premium,int width){
        if(UiStyle36.modern()){int tw=(width-68)/3,x=width==900?(premium?219:24):24+(premium?tw+10:0),c=premium?0xffc6a2ec:0xff86d6df;g.fill(x+7,101,x+tw-7,103,c);star(g,x+tw/2,107,2,c);return;}
        int x=premium?219:24,c=premium?0xffcdb0ff:0xff83dfdf;
        g.fill(x+8,103,x+177,105,c);star(g,x+92,108,2,c);
    }
    public static void card(net.minecraft.client.gui.GuiGraphics g,int x,int y,boolean premium,boolean hover,double time,int index){
        card(g,x,y,280,premium,hover,time,index);
    }
    public static void card(net.minecraft.client.gui.GuiGraphics g,int x,int y,int width,boolean premium,boolean hover,double time,int index){
        if(UiStyle36.modern()){
            int c=hover?0xffe9d8ad:premium?0xffad92d4:0xff77aeba;
            g.fill(x+4,y+5,x+width+4,y+212,0x85030711);
            g.fillGradient(x,y,x+width,y+208,hover?0xf0253e51:0xe41a3040,0xf0081422);
            g.fill(x+8,y,x+width-8,y+2,c);g.fill(x,y+8,x+2,y+200,c);g.fill(x+width-2,y+8,x+width,y+200,c);g.fill(x+8,y+206,x+width-8,y+208,c);
            g.fill(x+8,y+129,x+width-8,y+130,0xff486c7c);
            int sx=x+10+(int)((time*14+index*37)%Math.max(1,width-20));star(g,sx,y+1,1,c);
            return;
        }
        int c=premium?0xffae8cdb:0xff588fa0;
        g.fill(x+3,y+4,x+283,y+212,0x60000000);
        g.fill(x,y,x+280,y+208,hover?0xffe0cfaa:c);
        g.fillGradient(x+2,y+2,x+278,y+206,hover?0xff263e53:0xff1d3045,0xff0c192b);
        g.fill(x+4,y+4,x+276,y+5,0x5582b5c7);
        g.fill(x+8,y+129,x+272,y+130,0xff355166);
        ball(g,x+258,y+152,10,0x203e9fc2);
        for(int dx:new int[]{0,272}){g.fill(x+dx,y,x+dx+8,y+2,0xffc7b78b);}
        int sx=x+8+(int)((time*16+index*43)%264);star(g,sx,y+1,1,premium?0xffb7a4d5:0xff87b4c1);
    }
    public static void empty(net.minecraft.client.gui.GuiGraphics g,boolean premium,double time){
        if(UiStyle36.modern()){
            int c=premium?0xffc0a0e6:0xff94dce0;
            g.fillGradient(125,145,775,414,0xb01a3344,0xe00b1927);
            ring(g,450,250,85,0x554facc0);ring(g,450,250,61,0x5585c2d4);
            star(g,450,250,7,c);
            for(int i=0;i<8;i++){double a=i*Math.PI/4+time*.035;star(g,450+(int)(Math.cos(a)*92),250+(int)(Math.sin(a)*62),i%3==0?2:1,c);}
            infoPanel(g,125,435,318,0xff5691a7);infoPanel(g,457,435,318,0xff5691a7);return;
        }
        int c=premium?0xffceb6ff:0xff8bdcde;
        g.fillGradient(125,145,775,414,0x602b3557,0x10102135);
        ring(g,450,252,87,0x27396784);ring(g,450,252,66,0x45477790);
        ball(g,450,252,40,c);
        for(int i=0;i<6;i++){double a=i*Math.PI/3+time*.06;star(g,450+(int)(Math.cos(a)*87),252+(int)(Math.sin(a)*66),i%2+1,0xffbda779);}
        g.fill(238,330,401,331,0xff48566b);g.fill(499,330,662,331,0xff48566b);
        star(g,450,330,3,0xffd9c593);
        infoPanel(g,125,435,318,premium?0xff665584:0xff365e70);
        infoPanel(g,457,435,318,premium?0xff665584:0xff365e70);
    }
    private static void infoPanel(net.minecraft.client.gui.GuiGraphics g,int x,int y,int w,int edge){g.fill(x,y,x+w,y+80,edge);g.fillGradient(x+1,y+1,x+w-1,y+79,0xff182a3f,0xff101d30);g.fill(x+1,y+1,x+3,y+79,0xffbba579);}
    static void star(net.minecraft.client.gui.GuiGraphics g,int x,int y,int r,int c){g.fill(x-r,y,x+r+1,y+1,c);g.fill(x,y-r,x+1,y+r+1,c);}
    static void ring(net.minecraft.client.gui.GuiGraphics g,int cx,int cy,int r,int color){for(int y=-r;y<=r;y+=2){int x=(int)Math.round(Math.sqrt(Math.max(0,r*r-y*y)));g.fill(cx-x,cy+y,cx-x+2,cy+y+2,color);g.fill(cx+x-1,cy+y,cx+x+1,cy+y+2,color);g.fill(cx+y,cy-x,cx+y+2,cy-x+2,color);g.fill(cx+y,cy+x-1,cx+y+2,cy+x+1,color);}}
    static void ball(net.minecraft.client.gui.GuiGraphics g,int cx,int cy,int r,int c){ring(g,cx,cy,r,c);g.fill(cx-r,cy-1,cx-7,cy+1,c);g.fill(cx+7,cy-1,cx+r,cy+1,c);ring(g,cx,cy,7,c);g.fill(cx-2,cy-2,cx+3,cy+3,c);}
}
