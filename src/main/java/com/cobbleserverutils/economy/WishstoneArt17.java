package com.cobbleserverutils.economy;

import net.minecraft.*;

/** Original pixel-cut crystal and conversion panel. No external artwork or shaders. */
public final class WishstoneArt17 {
    public static void icon(net.minecraft.client.gui.GuiGraphics g,int x,int y,int scale){CurrencyTextures18.draw(g,0,x,y,17*scale);}
    private static void center(net.minecraft.client.gui.GuiGraphics g,String text,int x,int y,int color){g.drawCenteredString(net.minecraft.client.Minecraft.getInstance().font,text,x,y,color);}
    public static void panel(net.minecraft.client.gui.GuiGraphics g,long stones,long banked,int quantity,double time){
        g.fill(95,130,805,530,0xff779fc1);
        g.fillGradient(97,132,803,528,0xff243653,0xff101c31);
        g.fill(107,142,793,143,0xffd6c69a);
        center(g,"TURN YOUR JOURNEY INTO WISHES",450,154,0xfff4e2b4);
        center(g,"Earn Wishstone through quests. Keep it safely in your bank.",450,175,0xffadc5dd);
        for(int i=0;i<12;i++){
            int x=142+(i*139)%615,y=215+(i*43)%111;
            int a=35+(int)(25*(1+Math.sin(time*1.5+i)));
            g.fill(x-2,y,x+3,y+1,(a<<24)|0xb9d9ff);
            g.fill(x,y-2,x+1,y+3,(a<<24)|0xb9d9ff);
        }
        icon(g,239,221,5);
        // Receiving frame; ShopScreen draws the mod's actual Gacha Wish item inside it.
        g.fill(574,217,666,309,0xff8d825d);
        g.fillGradient(576,219,664,307,0xff182e48,0xff111d30);
        g.fill(574,217,588,220,0xffefdaa0);g.fill(652,306,666,309,0xffefdaa0);
        for(int i=0;i<5;i++){
            int x=385+i*24,a=80+(int)(85*(.5+.5*Math.sin(time*2-i*.65)));
            g.fill(x,260,x+8,263,(a<<24)|0xb9f5ed);
        }
        g.fill(513,255,516,268,0xffd7e8f6);g.fill(516,258,519,265,0xffd7e8f6);g.fill(519,261,522,263,0xffd7e8f6);
        center(g,"160 WISHSTONE",274,324,0xffbcedf4);
        center(g,"FIXED RATE / NO FEES",450,350,0xff95adc8);
        g.fill(122,373,778,374,0xff445e7d);
        center(g,"WISHES TO RECEIVE: "+quantity,450,391,0xfff7e4b1);
        center(g,"Spend "+((long)quantity*Wishstone17.RATE)+" Wishstone",450,451,0xffc5dff5);
        center(g,"Banked Wishes: "+banked+"  >  "+(banked+quantity),450,468,0xffa6e0c8);
        center(g,stones>=((long)quantity*160)?"Wishstone remaining: "+(stones-(long)quantity*160):"Complete quests to earn more Wishstone.",450,549,0xffb9cde3);
    }
}
