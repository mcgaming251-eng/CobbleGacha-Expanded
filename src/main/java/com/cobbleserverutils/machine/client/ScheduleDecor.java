package com.cobbleserverutils.machine.client;

import net.minecraft.client.gui.GuiGraphics;

/** Crisp, hand-drawn celestial trim, rendered at the same scale as the UI. */
final class ScheduleDecor {
    static void button(GuiGraphics g,int x,int y,int w,int h,boolean primary,boolean hover){
        com.cobbleserverutils.client.ScheduleSkin.frame(g,x,y,w,h,primary?com.cobbleserverutils.client.ScheduleSkin.Tone.PRIMARY:com.cobbleserverutils.client.ScheduleSkin.Tone.NORMAL,true,hover);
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
