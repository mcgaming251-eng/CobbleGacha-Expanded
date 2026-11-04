package com.cobbleserverutils.economy;
import com.cobbleserverutils.client.UiStyle36;
public final class ShopTabs44 {
    private ShopTabs44(){}
    public static int left(boolean premium,int tabWidth){return 24+(premium?tabWidth+10:0);}
    public static void draw(net.minecraft.client.gui.GuiGraphics g,boolean premium,int width,int tabWidth){
        if(!UiStyle36.modern()){ShopTheme72.tabs(g,premium,width);return;}
        int x=left(premium,tabWidth);
        g.fill(x+7,103,x+tabWidth-7,105,premium?0xffc6a2ec:0xff86d6df);
    }
}
