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
        if(height==32&&background==-15261391){NeonSkin.row(graphics,x,y,width,height,NeonSkin.Tone.ICE,hover(x,y,width,height));if(hover(x,y,width,height))NeonSkin.point();}
        else if(height>250&&width>500)NeonSkin.panel(graphics,x,y,width,height);
        else if(height<=26)NeonSkin.well(graphics,x,y,width,height,edge==-10902?"focus":"idle");
        else NeonSkin.card(graphics,x,y,width,height,NeonSkin.Tone.ICE);
    }
    private static boolean hover(int x,int y,int width,int height){int mx=MenuEffects.editorMouseX(),my=MenuEffects.editorMouseY();return mx>=x&&mx<x+width&&my>=y&&my<y+height;}
    public static void rect(Object gui,int x,int y,int right,int bottom,int colour){
        var graphics=(net.minecraft.client.gui.GuiGraphics)gui;NeonSkin.rule(graphics,x+14,bottom-1,right-x-28);
    }
    public static void button(Object gui,int x,int y,int width,int height,String label,int background,int colour){
        // The background extension draws this slot once with its new label.
        if(label.equals("CHOOSE IMAGE"))return;
        if(label.equals("BACKGROUNDS / PREVIEW"))label="Backgrounds";
        if(label.equals("CREATE BANNER"))label="SAVE DRAFT";
        if(width==80 && label.matches("x[0-9]+(?:-[0-9]+)?"))label="EDIT";
        NeonSkin.button((net.minecraft.client.gui.GuiGraphics)gui,x,y,width,height,label,rarityTone(label),background!=-15065045,hover(x,y,width,height));
    }
    /** The kit's colours stand in for the rarities: blue, violet, gold and red follow the game, common takes green. */
    private static NeonSkin.Tone rarityTone(String label){return label.equals("NORMAL")?NeonSkin.Tone.ICE:NeonSkin.tone(label);}
    public static void chip(Object gui,int x,int y,int width,String label,int background,int colour){
        button(gui,x,y,width,22,(background==0xff314b73||background==-13546637?"> ":"")+label,background,colour);
    }
    public static void text(Object gui,String label,int x,int y,int colour){
        if(label.startsWith("Click an item"))label="Edit items to set components and quantities.";
        var graphics=(net.minecraft.client.gui.GuiGraphics)gui;
        if(label.equals("EDIT BANNER")||label.equals("CREATE BANNER"))NeonSkin.title(graphics,ScheduleSkin.display(label),x,y-3,1.35f);
        else NeonSkin.text(graphics,label,x,y,colour);
    }
    public static void textCentered(Object gui,String label,int x,int y,int colour){var font=WishHud30.font();((net.minecraft.client.gui.GuiGraphics)gui).drawString(font,NeonSkin.caption(label,colour),x-font.width(NeonSkin.caption(label,colour))/2,y,NeonSkin.tint(colour),false);}
    public static Object invoke(Method method,Object[] arguments)throws Exception{
        if(method!=null&&method.getName().equals("drawBannerTexture"))return null;
        return method.invoke(null,arguments);
    }
    /** The availability control: green runs by itself, blue waits for its time, gold is still hidden. */
    public static void status(Object gui,int x,int y,int width,String mode,boolean permanent){
        var tone=permanent||mode.equals("AUTO")?NeonSkin.Tone.MINT:mode.equals("MANUAL")?NeonSkin.Tone.ICE:NeonSkin.Tone.GOLD;
        NeonSkin.button((net.minecraft.client.gui.GuiGraphics)gui,x,y,width,22,permanent?"Always on":com.cobbleserverutils.machine.BannerCheck.modeName(mode),tone,!permanent&&!mode.isEmpty(),hovered(x,y,width));
    }
    public static boolean hovered(int x,int y,int width){return hover(x,y,width,22);}
    private static int[] box(int width,int height){return (int[])WishHud30.invoke(BannerEditorHooks.class,"builderBox",width,height);}
    public static int wishRow(){return WishClient27.pokemonMode()?244:214;}
    /** The 50/50 control: GPT's Quick Switch with an On/Off label, in the slot of the old ON/OFF button. */
    public static void fiftySwitch(Object gui,int x,int y,boolean on){
        var graphics=(net.minecraft.client.gui.GuiGraphics)gui;graphics.flush();com.mojang.blaze3d.systems.RenderSystem.enableBlend();
        graphics.blit(net.minecraft.resources.ResourceLocation.fromNamespaceAndPath("cobbleserverutils",on?"textures/gui/switch/quick_switch_on.png":"textures/gui/switch/quick_switch_off.png"),x,y+2,30,18,1f,7f,30,18,32,32);graphics.flush();
        graphics.drawString(WishHud30.font(),on?"On":"Off",x+38,y+7,on?NeonSkin.Tone.MINT.color:NeonSkin.LABEL,false);
    }
    public static void preview(Object gui,int width,int height){
        if(!"BUILDER".equals(WishHud30.get(BannerEditorHooks.class,"mode")))return;
        var graphics=(net.minecraft.client.gui.GuiGraphics)gui;int[] box=box(width,height);int x=box[0]+24,y=box[1]+wishRow()+70,w=410,h=box[3]-wishRow()-142;
        button(graphics,box[0]+24,box[1]+wishRow()+34,410,22,WishClient27.pokemonMode()?"Rarity weights and shop prices":"Rarity weights",0xff2e4665,0xffe8edf2);
        if(h<70)return;
        NeonSkin.card(graphics,x,y,w,h,NeonSkin.Tone.ICE);
        button(graphics,x+8,y+5,105,22,modernPreview?"> NEW UI":"NEW UI",0xff2e4665,0xffe8edf2);
        button(graphics,x+119,y+5,105,22,modernPreview?"LEGACY UI":"> LEGACY UI",0xff2e4665,0xffe8edf2);
        button(graphics,x+230,y+5,172,22,"BACKGROUND SETTINGS",0xff2e4665,0xffe8edf2);
        int available=h-64,drawW=modernPreview?Math.min(w-16,(available*16)/9):w-16,drawH=modernPreview?(drawW*9)/16:Math.min(84,available);
        int px=x+(w-drawW)/2,py=y+31+(available-drawH)/2;
        BackgroundClient39.draw(graphics,modernPreview?BackgroundClient39.draft.modern:BackgroundClient39.draft.legacy,px,py,drawW,drawH,true);
        NeonSkin.banner(graphics,px-1,py-1,drawW+2,drawH+2);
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
