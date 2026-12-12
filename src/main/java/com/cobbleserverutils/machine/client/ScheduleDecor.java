package com.cobbleserverutils.machine.client;

import net.minecraft.client.gui.GuiGraphics;

/** Crisp, hand-drawn celestial trim, rendered at the same scale as the UI. */
final class ScheduleDecor {
    static void button(GuiGraphics g,int x,int y,int w,int h,boolean primary,boolean hover){
        int cut=w<50?3:5,edge=primary?0xff85d8cd:hover?0xffa4ced9:0xff5c8297;

        g.fillGradient(x+cut,y,x+w-cut,y+h,primary?(hover?0xff376b70:0xff294e5c):(hover?0xff2c485d:0xff1e3449),primary?0xff142e3f:0xff101e30);
        g.fillGradient(x,y+cut,x+w,y+h-cut,primary?(hover?0xff315c66:0xff244653):(hover?0xff284357:0xff192f43),0xff112333);
        g.fill(x+cut,y,x+w-cut,y+1,edge);g.fill(x+cut,y+h-1,x+w-cut,y+h,edge);
        g.fill(x,y+cut,x+1,y+h-cut,edge);g.fill(x+w-1,y+cut,x+w,y+h-cut,edge);
        for(int i=0;i<cut;i++){g.fill(x+i,y+cut-i,x+i+1,y+cut-i+1,edge);g.fill(x+w-i-1,y+cut-i,x+w-i,y+cut-i+1,edge);g.fill(x+i,y+h-cut+i-1,x+i+1,y+h-cut+i,edge);g.fill(x+w-i-1,y+h-cut+i-1,x+w-i,y+h-cut+i,edge);}
        g.fill(x+cut+3,y+3,x+w-cut-3,y+4,0x486eb9c5);g.fill(x+cut+3,y+h-4,x+w-cut-3,y+h-3,0x303d647d);
        if(primary&&w>=80){double phase=(net.minecraft.Util.getMillis()%14000)/14000.0;int spark=x+cut+3+(int)((w-2*cut-12)*phase);int glow=(int)(40*Math.sin(phase*Math.PI));g.fill(spark,y+3,spark+9,y+4,(glow<<24)|0xc9f5e4);}
        if(w>=80){int length=Math.min(24,w/5);g.fill(x+cut+2,y,x+cut+2+length,y+2,primary?0xffb6eddb:0xff9cbed0);g.fill(x+w-cut-length-2,y+h-2,x+w-cut-2,y+h,primary?0xffdbc793:0xff7298af);}
    }
    static void ambient(GuiGraphics g,long millis){
        // Sparse, slow glints stay in decorative areas, away from labels and calendar content.
        double time=millis/1000.0;
        for(int i=0;i<7;i++){
            double phase=(time/18+i*.143)%1;
            int alpha=(int)(34*Math.pow(Math.sin(phase*Math.PI),2));
            int x=740+i*47+(int)(3*Math.sin(time/11+i)),y=78+(i*11)%21;
            g.fill(x,y,x+1,y+3,(alpha<<24)|0xb7e9e3);g.fill(x-1,y+1,x+2,y+2,(alpha<<24)|0xb7e9e3);
        }
        int glow=(int)(30+12*Math.sin(time/5));
        g.fill(31,603,142,604,(glow<<24)|0x89cfc9);
        g.fill(85,600,88,603,(glow<<24)|0xe2ce98);
        g.fill(85,604,88,607,(glow<<24)|0xe2ce98);
    }
    static void frame(GuiGraphics g,int x,int y,int w,int h,int color){
        int length=Math.min(12,Math.max(3,w/5));
        g.fill(x,y,x+length,y+1,color);g.fill(x,y,x+1,y+8,color);
        g.fill(x+w-length,y,x+w,y+1,color);g.fill(x+w-1,y,x+w,y+8,color);
        g.fill(x,y+h-1,x+length,y+h,color);g.fill(x,y+h-8,x+1,y+h,color);
        g.fill(x+w-length,y+h-1,x+w,y+h,color);g.fill(x+w-1,y+h-8,x+w,y+h,color);
    }
}
