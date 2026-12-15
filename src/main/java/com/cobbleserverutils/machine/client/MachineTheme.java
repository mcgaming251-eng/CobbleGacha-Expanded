package com.cobbleserverutils.machine.client;

import com.cobbleserverutils.client.NeonSkin;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.network.chat.Component;

/** The service and admin screens' controls, drawn with the neon editor kit. */
final class MachineTheme {
    static void panel(GuiGraphics g,int x,int y,int w,int h){if(h<=64)NeonSkin.row(g,x,y,w,h,NeonSkin.Tone.ICE,false);else NeonSkin.panel(g,x,y,w,h);}
    static void button(GuiGraphics g,int x,int y,int w,int h,String label,boolean enabled,boolean hover){NeonSkin.button(g,x,y,w,h,label,enabled,hover);}
    static EditBox field(Font font,int x,int y,int w,int h,Component label){return NeonSkin.field(font,x,y,w,h,label);}
}
