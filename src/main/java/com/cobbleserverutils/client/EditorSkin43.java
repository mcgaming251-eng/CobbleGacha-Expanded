package com.cobbleserverutils.client;

import net.minecraft.*;

/** Shared, compact editor surfaces. Geometry and interaction remain owned by each editor. */
public final class EditorSkin43 {
    private EditorSkin43() {}
    public static void widget(net.minecraft.client.gui.GuiGraphics graphics,int x,int y,int width,int height,String label,int accent,boolean enabled,boolean hover){
        // Player-facing pull and pack buttons keep their celebratory gold frame.
        if(label.startsWith("WISH x")||height>=40&&accent==0xffd6bf86){CelestialSkin31.button(graphics,x,y,width,height,label,accent,enabled,hover);return;}
        ScheduleSkin.button(graphics,x,y,width,height,label,tone(label,accent),enabled,hover);
    }
    /** Maps the old accent colours onto the schedule tones: rose is destructive, green and gold are the main action. */
    static ScheduleSkin.Tone tone(String label,int accent){
        var byLabel=ScheduleSkin.tone(label);if(byLabel!=ScheduleSkin.Tone.NORMAL)return byLabel;
        int r=accent>>16&255,g=accent>>8&255,b=accent&255;
        if(r>g+30&&b+8>=g&&b<=g+32)return ScheduleSkin.Tone.DANGER; // rose, not lilac or pink
        if(g>b+10||r>b+40&&g>b+20)return ScheduleSkin.Tone.PRIMARY;
        return ScheduleSkin.Tone.NORMAL;
    }
    static ScheduleSkin.Tone labelTone(String label){
        var byLabel=ScheduleSkin.tone(label);if(byLabel!=ScheduleSkin.Tone.NORMAL)return byLabel;
        return label.contains("SAVE")||label.contains("CREATE")||label.equals("ON")||label.startsWith("+ ADD")||label.startsWith("APPLY")?ScheduleSkin.Tone.PRIMARY:ScheduleSkin.Tone.NORMAL;
    }
    static boolean hover(int x,int y,int width,int height){int mx=MenuEffects.editorMouseX(),my=MenuEffects.editorMouseY();return mx>=x&&mx<x+width&&my>=y&&my<y+height;}
    public static void panel(Object gui,int x,int y,int width,int height,int background,int edge){
        EditorBounds44.remember(x,y,width,height);
        var graphics=(net.minecraft.client.gui.GuiGraphics)gui;
        // Only a screen's outer frame carries the observatory artwork; everything inside is a flat schedule section.
        if(x<=16&&y<=16&&height>220&&width>360){
            CelestialSkin31.texture(graphics,"observatory",x,y,width,height,.32f,0xffffff,0);graphics.fillGradient(x,y,x+width,y+height,0xec172a38,0xf40b1926);
            int border=0xff6c8d96;
            graphics.fill(x,y,x+width,y+1,border);graphics.fill(x,y+height-1,x+width,y+height,border);graphics.fill(x,y,x+1,y+height,border);graphics.fill(x+width-1,y,x+width,y+height,border);
        }else ScheduleSkin.section(graphics,x,y,width,height);
    }
    public static void button(Object gui,int x,int y,int width,int height,String label,int background,int colour){
        ScheduleSkin.button((net.minecraft.client.gui.GuiGraphics)gui,x,y,width,height,label,labelTone(label),background!=-15065045,hover(x,y,width,height));
    }
    public static void chip(Object gui,int x,int y,int width,String label,int background,int colour){button(gui,x,y,width,18,label,background,colour);}
    public static void text(Object gui,String label,int x,int y,int colour){
        var graphics=(net.minecraft.client.gui.GuiGraphics)gui;
        if(label.startsWith("SCHED ")||label.equals("LIVE")){graphics.pose().pushPose();graphics.pose().translate(x,y,0);graphics.pose().scale(.8f,.8f,1);graphics.drawString(WishHud30.font(),label,0,0,colour);graphics.pose().popPose();}
        else graphics.drawString(WishHud30.font(),EditorBounds44.fit(WishHud30.font(),label,x,y),x,y,colour,false);
    }
    public static void textCentered(Object gui,String label,int x,int y,int colour){
        // QuestHeader43 owns these titles. Avoid painting a second legacy title.
        if(label.startsWith("QUEST WORKSHOP / ")||label.equals("GLOBAL SCHEDULE / ALL QUESTS"))return;
        var font=WishHud30.font();((net.minecraft.client.gui.GuiGraphics)gui).drawString(font,label,x-font.width(label)/2,y,colour,false);
    }
    public static void rect(Object gui,int x,int y,int right,int bottom,int colour){
        var graphics=(net.minecraft.client.gui.GuiGraphics)gui;
        if(x==0&&y==0&&right>500&&bottom>250){CelestialSkin31.texture(graphics,"observatory",0,0,right,bottom,.45f,0xffffff,0);graphics.fill(x,y,right,bottom,0xe80a1724);}
        else graphics.fill(x,y,right,bottom,colour);
    }
    public static void questPanel(net.minecraft.client.gui.GuiGraphics graphics,int x,int y,int width,int height,String title){panel(graphics,x,y,width,height,0,0);graphics.fill(x+1,y+1,x+width-1,y+38,0xe5132a3a);graphics.fill(x+1,y+38,x+width-1,y+39,ScheduleSkin.HAIRLINE);if(!title.equals("QUEST WORKSHOP"))textCentered(graphics,title,x+width/2,y+15,0xffe8d6aa);}
    public static void questStudioPanel(net.minecraft.client.gui.GuiGraphics graphics,int x,int y,int width,int height,int accent){panel(graphics,x,y,width,height,0,accent);graphics.fill(x,y,x+width,y+2,accent);}
    public static void questButton(net.minecraft.client.gui.GuiGraphics graphics,int x,int y,int width,int height,String label,int background,int colour){button(graphics,x,y,width,height,label,background,colour);}
    public static void questSmallButton(net.minecraft.client.gui.GuiGraphics graphics,int x,int y,int width,int height,String label,int background,int colour,boolean enabled){ScheduleSkin.button(graphics,x,y,width,height,label,labelTone(label),enabled,hover(x,y,width,height));}
}
