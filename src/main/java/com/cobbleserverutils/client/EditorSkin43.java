package com.cobbleserverutils.client;

import net.minecraft.*;

/** Shared, compact editor surfaces. Geometry and interaction remain owned by each editor. */
public final class EditorSkin43 {
    private EditorSkin43() {}
    public static void widget(net.minecraft.client.gui.GuiGraphics graphics,int x,int y,int width,int height,String label,int accent,boolean enabled,boolean hover){CelestialSkin31.button(graphics,x,y,width,height,label,accent,enabled,hover);}
    public static void panel(Object gui,int x,int y,int width,int height,int background,int edge){
        EditorBounds44.remember(x,y,width,height);
        var graphics=(net.minecraft.client.gui.GuiGraphics)gui;
        if(height>220&&width>360){CelestialSkin31.texture(graphics,"observatory",x,y,width,height,.32f,0xffffff,0);graphics.fillGradient(x,y,x+width,y+height,0xec172a38,0xf40b1926);}
        else graphics.fillGradient(x,y,x+width,y+height,0xff1b3040,0xff102333);
        int border=height>80?0xff6c8d96:0xff486b7e;
        graphics.fill(x,y,x+width,y+1,border);graphics.fill(x,y+height-1,x+width,y+height,border);graphics.fill(x,y,x+1,y+height,border);graphics.fill(x+width-1,y,x+width,y+height,border);
    }
    public static void button(Object gui,int x,int y,int width,int height,String label,int background,int colour){
        int accent=label.equals("X")||label.equals("CANCEL")||label.equals("DELETE")||label.equals("STOP")?0xffc38696:label.contains("SAVE")||label.contains("CREATE")||label.equals("ON")||label.startsWith("+ ADD")?0xff90d9bf:0xff8daeba;
        CelestialSkin31.button((net.minecraft.client.gui.GuiGraphics)gui,x,y,width,height,label,accent,background!=-15065045,MenuEffects.editorMouseX()>=x&&MenuEffects.editorMouseX()<x+width&&MenuEffects.editorMouseY()>=y&&MenuEffects.editorMouseY()<y+height);
    }
    public static void chip(Object gui,int x,int y,int width,String label,int background,int colour){button(gui,x,y,width,18,label,background,colour);}
    public static void text(Object gui,String label,int x,int y,int colour){
        var graphics=(net.minecraft.client.gui.GuiGraphics)gui;
        if(label.startsWith("SCHED ")||label.equals("LIVE")){graphics.pose().pushPose();graphics.pose().translate(x,y,0);graphics.pose().scale(.8f,.8f,1);graphics.drawString(WishHud30.font(),label,0,0,colour);graphics.pose().popPose();}
        else graphics.drawString(WishHud30.font(),EditorBounds44.fit(WishHud30.font(),label,x,y),x,y,colour);
    }
    public static void textCentered(Object gui,String label,int x,int y,int colour){
        // QuestHeader43 owns these titles. Avoid painting a second legacy title.
        if(label.startsWith("QUEST WORKSHOP / ")||label.equals("GLOBAL SCHEDULE / ALL QUESTS"))return;
        ((net.minecraft.client.gui.GuiGraphics)gui).drawCenteredString(WishHud30.font(),label,x,y,colour);
    }
    public static void rect(Object gui,int x,int y,int right,int bottom,int colour){
        var graphics=(net.minecraft.client.gui.GuiGraphics)gui;
        if(x==0&&y==0&&right>500&&bottom>250){CelestialSkin31.texture(graphics,"observatory",0,0,right,bottom,.45f,0xffffff,0);graphics.fill(x,y,right,bottom,0xe80a1724);}
        else graphics.fill(x,y,right,bottom,colour);
    }
    public static void questPanel(net.minecraft.client.gui.GuiGraphics graphics,int x,int y,int width,int height,String title){panel(graphics,x,y,width,height,0,0);graphics.fillGradient(x+1,y+1,x+width-1,y+38,0xff253d4a,0xff19313f);if(!title.equals("QUEST WORKSHOP"))textCentered(graphics,title,x+width/2,y+15,0xffe8d6aa);}
    public static void questStudioPanel(net.minecraft.client.gui.GuiGraphics graphics,int x,int y,int width,int height,int accent){panel(graphics,x,y,width,height,0,accent);graphics.fill(x,y,x+width,y+2,accent);}
    public static void questButton(net.minecraft.client.gui.GuiGraphics graphics,int x,int y,int width,int height,String label,int background,int colour){button(graphics,x,y,width,height,label,background,colour);}
    public static void questSmallButton(net.minecraft.client.gui.GuiGraphics graphics,int x,int y,int width,int height,String label,int background,int colour,boolean enabled){CelestialSkin31.button(graphics,x,y,width,height,label,0xff8daeba,enabled,MenuEffects.editorMouseX()>=x&&MenuEffects.editorMouseX()<x+width&&MenuEffects.editorMouseY()>=y&&MenuEffects.editorMouseY()<y+height);}
}
