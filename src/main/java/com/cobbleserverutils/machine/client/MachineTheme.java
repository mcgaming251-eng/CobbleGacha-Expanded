package com.cobbleserverutils.machine.client;

import com.cobbleserverutils.client.EditorSkin43;
import com.cobbleserverutils.client.ScheduleSkin;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.network.chat.Component;

/** Use the mod's existing celestial artwork and beveled controls for service/admin screens. */
final class MachineTheme {
    static void panel(GuiGraphics g,int x,int y,int w,int h){EditorSkin43.panel(g,x,y,w,h,0,0);}
    static void button(GuiGraphics g,int x,int y,int w,int h,String label,boolean enabled,boolean hover){
        var tone=ScheduleSkin.tone(label);
        if(tone==ScheduleSkin.Tone.NORMAL&&(label.startsWith("Confirm:")||label.startsWith("Save")||label.startsWith("Apply")||label.startsWith("Add")||label.equals("Run test")))tone=ScheduleSkin.Tone.PRIMARY;
        ScheduleSkin.button(g,x,y,w,h,label,tone,enabled,hover);
    }
    static EditBox field(Font font,int x,int y,int w,int h,Component label){
        var field=new EditBox(font,x+4,y,w-8,h,label){
            @Override public void renderWidget(GuiGraphics g,int mx,int my,float dt){
                g.fillGradient(getX()-4,getY(),getX()+getWidth()+4,getY()+getHeight(),0xff102334,0xff091724);
                int edge=isFocused()?0xffb7d7ce:0xff486b7e;
                g.fill(getX()-4,getY()+getHeight()-1,getX()+getWidth()+4,getY()+getHeight(),edge);
                super.renderWidget(g,mx,my,dt);
            }
        };
        field.setBordered(false);field.setTextColor(0xffe4e7e8);field.setTextColorUneditable(0xff859ba9);return field;
    }
}
