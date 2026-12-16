package com.cobbleserverutils.client;

import net.minecraft.*;

/** Shared, compact editor surfaces. Geometry and interaction remain owned by each editor. */
public final class EditorSkin43 {
    private EditorSkin43() {}
    public static void widget(net.minecraft.client.gui.GuiGraphics graphics,int x,int y,int width,int height,String label,int accent,boolean enabled,boolean hover){
        // Player-facing pull and pack buttons keep their celebratory gold frame.
        if(label.startsWith("WISH x")||height>=40&&accent==0xffd6bf86){CelestialSkin31.button(graphics,x,y,width,height,label,accent,enabled,hover);return;}
        if(NeonSkin.on()){NeonSkin.button(graphics,x,y,width,height,label,enabled,hover);return;}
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
        if(NeonSkin.on()){neonPanel(graphics,x,y,width,height,background,edge);return;}
        // Only a screen's outer frame carries the observatory artwork; everything inside is a flat schedule section.
        if(x<=16&&y<=16&&height>220&&width>360){
            CelestialSkin31.texture(graphics,"observatory",x,y,width,height,.32f,0xffffff,0);graphics.fillGradient(x,y,x+width,y+height,0xec172a38,0xf40b1926);
            int border=0xff6c8d96;
            graphics.fill(x,y,x+width,y+1,border);graphics.fill(x,y+height-1,x+width,y+height,border);graphics.fill(x,y,x+1,y+height,border);graphics.fill(x+width-1,y,x+width,y+height,border);
        }else ScheduleSkin.section(graphics,x,y,width,height);
    }
    /** The editors' old surfaces carry their meaning in their colours: rows, value cells, title strips, inputs and boxes. */
    private static void neonPanel(net.minecraft.client.gui.GuiGraphics g,int x,int y,int w,int h,int background,int edge){
        if(x<=0&&y<=0&&w>500&&h>250){NeonSkin.backdrop(g,w,h);return;}
        if(background==-14405303||background==-14338991){NeonSkin.rule(g,x+14,y+h-1,w-28);return;}
        if(background==-15261391||background==-14337451){
            boolean selected=background==-14337451;
            NeonSkin.row(g,x,y,w,h,selected?NeonSkin.Tone.MINT:NeonSkin.Tone.ICE,selected||hover(x,y,w,h));if(hover(x,y,w,h))NeonSkin.point();return;
        }
        if(h<=34){NeonSkin.well(g,x,y,w,h,edge==-10902||edge==-11442?"focus":"idle");return;}
        if(h>=150&&w>=200)NeonSkin.panel(g,x,y,w,h);else NeonSkin.card(g,x,y,w,h,NeonSkin.Tone.ICE);
    }
    /** Backgrounds that mark a button as a read-only value between its minus and plus. */
    private static boolean valueCell(int background){return background==-15261131||background==-14997957;}
    public static void button(Object gui,int x,int y,int width,int height,String label,int background,int colour){
        var graphics=(net.minecraft.client.gui.GuiGraphics)gui;
        if(NeonSkin.on()){
            if(valueCell(background)){NeonSkin.well(graphics,x,y,width,height,"idle");var font=WishHud30.font();String shown=ScheduleSkin.display(label);graphics.drawString(font,shown,x+(width-font.width(shown))/2,y+(height-7)/2,NeonSkin.tint(colour),false);}
            else NeonSkin.button(graphics,x,y,width,height,label,background!=-15065045,hover(x,y,width,height));
            return;
        }
        ScheduleSkin.button(graphics,x,y,width,height,label,labelTone(label),background!=-15065045,hover(x,y,width,height));
    }
    public static void chip(Object gui,int x,int y,int width,String label,int background,int colour){button(gui,x,y,width,18,label,background,colour);}
    public static void text(Object gui,String label,int x,int y,int colour){
        var graphics=(net.minecraft.client.gui.GuiGraphics)gui;
        if(NeonSkin.on()){
            // Gold capitals are the old titles and section headings.
            boolean caps=label.length()>3&&label.equals(label.toUpperCase(java.util.Locale.ROOT))&&!Character.isDigit(label.charAt(0));
            if(caps&&colour==-10133)NeonSkin.title(graphics,ScheduleSkin.display(label),x,y-2,1.25f);
            else if(caps&&(colour==-11442||colour==-1452376))NeonSkin.heading(graphics,EditorBounds44.fit(WishHud30.font(),ScheduleSkin.display(label),x,y),x,y);
            else graphics.drawString(WishHud30.font(),EditorBounds44.fit(WishHud30.font(),NeonSkin.caption(label,colour),x,y),x,y,NeonSkin.tint(colour),false);
            return;
        }
        if(label.startsWith("SCHED ")||label.equals("LIVE")){graphics.pose().pushPose();graphics.pose().translate(x,y,0);graphics.pose().scale(.8f,.8f,1);graphics.drawString(WishHud30.font(),label,0,0,colour);graphics.pose().popPose();}
        else graphics.drawString(WishHud30.font(),EditorBounds44.fit(WishHud30.font(),label,x,y),x,y,colour,false);
    }
    public static void textCentered(Object gui,String label,int x,int y,int colour){
        if(label.startsWith("QUEST WORKSHOP / ")||label.equals("GLOBAL SCHEDULE / ALL QUESTS"))return;
        if(NeonSkin.on()){label=NeonSkin.caption(label,colour);colour=NeonSkin.tint(colour);}
        var font=WishHud30.font();((net.minecraft.client.gui.GuiGraphics)gui).drawString(font,label,x-font.width(label)/2,y,colour,false);
    }
    public static void rect(Object gui,int x,int y,int right,int bottom,int colour){
        var graphics=(net.minecraft.client.gui.GuiGraphics)gui;
        if(NeonSkin.on()){
            if(x<=0&&y<=0&&right>500&&bottom>250)NeonSkin.backdrop(graphics,right,bottom);
            // A dialog's title strip becomes a hairline under the title.
            else if(colour==-14405303)NeonSkin.rule(graphics,x+14,bottom-1,right-x-28);
            else graphics.fill(x,y,right,bottom,colour);
            return;
        }
        if(x==0&&y==0&&right>500&&bottom>250){CelestialSkin31.texture(graphics,"observatory",0,0,right,bottom,.45f,0xffffff,0);graphics.fill(x,y,right,bottom,0xe80a1724);}
        else graphics.fill(x,y,right,bottom,colour);
    }
    public static void questPanel(net.minecraft.client.gui.GuiGraphics graphics,int x,int y,int width,int height,String title){panel(graphics,x,y,width,height,0,0);if(NeonSkin.on())return;graphics.fill(x+1,y+1,x+width-1,y+38,0xe5132a3a);graphics.fill(x+1,y+38,x+width-1,y+39,ScheduleSkin.HAIRLINE);if(!title.equals("QUEST WORKSHOP"))textCentered(graphics,title,x+width/2,y+15,0xffe8d6aa);}
    public static void questStudioPanel(net.minecraft.client.gui.GuiGraphics graphics,int x,int y,int width,int height,int accent){panel(graphics,x,y,width,height,0,accent);if(!NeonSkin.on())graphics.fill(x,y,x+width,y+2,accent);}
    public static void questButton(net.minecraft.client.gui.GuiGraphics graphics,int x,int y,int width,int height,String label,int background,int colour){button(graphics,x,y,width,height,label,background,colour);}
    public static void questSmallButton(net.minecraft.client.gui.GuiGraphics graphics,int x,int y,int width,int height,String label,int background,int colour,boolean enabled){if(NeonSkin.on()){NeonSkin.button(graphics,x,y,width,height,label,enabled,hover(x,y,width,height));return;}ScheduleSkin.button(graphics,x,y,width,height,label,labelTone(label),enabled,hover(x,y,width,height));}
}
