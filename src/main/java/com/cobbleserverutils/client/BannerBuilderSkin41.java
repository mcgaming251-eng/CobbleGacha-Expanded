package com.cobbleserverutils.client;

import com.cobbleserverutils.banner.*;
import java.lang.reflect.Method;
import net.minecraft.*;

/** Builder presentation adapters keep the established editing and save controls. */
public final class BannerBuilderSkin41 {
    private static boolean modernPreview=true;
    private BannerBuilderSkin41() {}
    public static void panel(Object gui,int x,int y,int width,int height,int background,int edge){
        // The responsive preview below replaces the legacy empty image frame.
        if(width==410&&height==92)return;
        var graphics=(net.minecraft.client.gui.GuiGraphics)gui;
        if(height>250&&width>500){
            CelestialSkin31.texture(graphics,"observatory",x,y,width,height,.45f,0xffffff,0);
            graphics.fillGradient(x,y,x+width,y+height,0xe6172938,0xf20a1725);
            CelestialSkin31.frame(graphics,x,y,width,height,0xffbaac84);
        }else{
            graphics.fillGradient(x,y,x+width,y+height,height<=26?0xff0b1927:0xe31c3041,0xf00c1b29);
            CelestialSkin31.frame(graphics,x,y,width,height,height<=26?edge:0xff456b7d);
        }
    }
    public static void rect(Object gui,int x,int y,int right,int bottom,int colour){
        var graphics=(net.minecraft.client.gui.GuiGraphics)gui;graphics.fillGradient(x,y,right,bottom,0xef283b48,0xef152938);
        graphics.fill(x+8,bottom-1,right-8,bottom,0xff9c9475);
    }
    public static void button(Object gui,int x,int y,int width,int height,String label,int background,int colour){
        // The background extension draws this slot once with its new label.
        if(label.equals("CHOOSE IMAGE"))return;
        if(label.equals("BACKGROUNDS / PREVIEW"))label="Backgrounds";
        if(label.equals("CREATE BANNER"))label="SAVE DRAFT";
        if(width==80 && label.matches("x[0-9]+(?:-[0-9]+)?"))label="EDIT";
        var graphics=(net.minecraft.client.gui.GuiGraphics)gui;int mx=MenuEffects.editorMouseX(),my=MenuEffects.editorMouseY();
        int accent=label.contains("SAVE")||label.contains("CREATE")||label.startsWith("+ ADD")?0xff8fdfc3:label.equals("X")||label.equals("CANCEL")?0xffc58a98:0xff8baebb;
        CelestialSkin31.button(graphics,x,y,width,height,label,accent,background!=-15065045,mx>=x&&mx<x+width&&my>=y&&my<y+height);
        if(label.equals("COMMON")||label.equals("RARE")||label.equals("EPIC")||label.equals("ULTRA")||label.equals("LEGENDARY"))graphics.fill(x+8,y+height-3,x+width-8,y+height-1,background);
    }
    public static void chip(Object gui,int x,int y,int width,String label,int background,int colour){
        button(gui,x,y,width,22,label,background,colour);
        if(background==0xff314b73||background==-13546637)((net.minecraft.client.gui.GuiGraphics)gui).fill(x+7,y+20,x+width-7,y+22,0xff8fdad6);
    }
    public static void text(Object gui,String label,int x,int y,int colour){
        if(label.startsWith("Click an item"))label="Edit items to set components and quantities.";
        var graphics=(net.minecraft.client.gui.GuiGraphics)gui;
        if(label.equals("EDIT BANNER")||label.equals("CREATE BANNER")){
            graphics.pose().pushPose();graphics.pose().translate(x,y-1,0);graphics.pose().scale(1.15f,1.15f,1);
            graphics.drawString(WishHud30.font(),label,0,0,0xffecd9a9);graphics.pose().popPose();
        }else graphics.drawString(WishHud30.font(),label,x,y,colour);
    }
    public static void textCentered(Object gui,String label,int x,int y,int colour){((net.minecraft.client.gui.GuiGraphics)gui).drawCenteredString(WishHud30.font(),label,x,y,colour);}
    public static Object invoke(Method method,Object[] arguments)throws Exception{
        if(method!=null&&method.getName().equals("drawBannerTexture"))return null;
        return method.invoke(null,arguments);
    }
    private static int[] box(int width,int height){return (int[])WishHud30.invoke(BannerEditorHooks.class,"builderBox",width,height);}
    public static int wishRow(){return WishClient27.pokemonMode()?244:182;}
    public static void preview(Object gui,int width,int height){
        if(!"BUILDER".equals(WishHud30.get(BannerEditorHooks.class,"mode")))return;
        var graphics=(net.minecraft.client.gui.GuiGraphics)gui;int[] box=box(width,height);int x=box[0]+24,y=box[1]+wishRow()+70,w=410,h=box[3]-wishRow()-142;
        button(graphics,box[0]+24,box[1]+wishRow()+34,410,22,WishClient27.pokemonMode()?"Rarity weights and shop prices":"Rarity weights",0xff2e4665,0xffe8edf2);
        if(h<70)return;
        graphics.fillGradient(x,y,x+w,y+h,0xf0172d3c,0xf00b1a28);CelestialSkin31.frame(graphics,x,y,w,h,0xff688b98);
        button(graphics,x+8,y+5,105,22,modernPreview?"> NEW UI":"NEW UI",0xff2e4665,0xffe8edf2);
        button(graphics,x+119,y+5,105,22,modernPreview?"LEGACY UI":"> LEGACY UI",0xff2e4665,0xffe8edf2);
        button(graphics,x+230,y+5,172,22,"BACKGROUND SETTINGS",0xff2e4665,0xffe8edf2);
        int available=h-64,drawW=modernPreview?Math.min(w-16,(available*16)/9):w-16,drawH=modernPreview?(drawW*9)/16:Math.min(84,available);
        int px=x+(w-drawW)/2,py=y+31+(available-drawH)/2;
        BackgroundClient39.draw(graphics,modernPreview?BackgroundClient39.draft.modern:BackgroundClient39.draft.legacy,px,py,drawW,drawH,true);
        CelestialSkin31.frame(graphics,px,py,drawW,drawH,0xff617e89);
        button(graphics,x+8,y+h-25,w-16,20,"Preview "+AnimationScreen45.animationLabel(AnimationScreen45.availableAnimation(BackgroundClient39.draft.animation)),0xff2e4665,0xffa2bfca);
    }
    public static boolean previewClick(double mx,double my,int width,int height){
        if(!"BUILDER".equals(WishHud30.get(BannerEditorHooks.class,"mode"))||WishHud30.get(PokemonEntrySettingsHooks.class,"openSpecies")!=null)return false;
        int[] box=box(width,height);if(mx>=box[0]+24&&mx<box[0]+434&&my>=box[1]+wishRow()+34&&my<box[1]+wishRow()+56){com.cobbleserverutils.machine.client.MachineBannerScreen.openSelected();return true;}if(box[3]-wishRow()-142<70)return false;int x=box[0]+24,y=box[1]+wishRow()+75;
        if(mx>=x+8&&mx<x+402&&my>=box[1]+wishRow()+70+box[3]-wishRow()-142-25&&my<box[1]+wishRow()+70+box[3]-wishRow()-142-5){AnimationScreen45.open();return true;}
        if(my<y||my>=y+22)return false;
        if(mx>=x+8&&mx<x+113){modernPreview=true;return true;}
        if(mx>=x+119&&mx<x+224){modernPreview=false;return true;}
        if(mx>=x+230&&mx<x+402){BackgroundClient39.openPicker();return true;}return false;
    }
}
