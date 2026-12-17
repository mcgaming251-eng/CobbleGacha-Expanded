package com.cobbleserverutils.client;

import com.cobbleserverutils.banner.*;
import java.lang.reflect.Method;
import net.minecraft.*;

/** Builder presentation adapters keep the established editing and save controls. */
public final class BannerBuilderSkin41 {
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
        // Fabric's own background class still asks for its old button, which the Look card below replaces.
        if(label.equals("BACKGROUNDS / PREVIEW"))return;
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
    public static int wishRow(){return WishClient27.pokemonMode()?210:180;}
    /** The 50/50 control: GPT's Quick Switch with an On/Off label, in the slot of the old ON/OFF button. */
    public static void fiftySwitch(Object gui,int x,int y,boolean on){
        var graphics=(net.minecraft.client.gui.GuiGraphics)gui;graphics.flush();com.mojang.blaze3d.systems.RenderSystem.enableBlend();
        graphics.blit(net.minecraft.resources.ResourceLocation.fromNamespaceAndPath("cobbleserverutils",on?"textures/gui/switch/quick_switch_on.png":"textures/gui/switch/quick_switch_off.png"),x,y+2,30,18,1f,7f,30,18,32,32);graphics.flush();
        graphics.drawString(WishHud30.font(),on?"On":"Off",x+38,y+7,on?NeonSkin.Tone.MINT.color:NeonSkin.LABEL,false);
    }
    /** The card under the settings: what the menu looks like, and the ways to change it. Left, top, width and height. */
    private static int[] look(int[] box){return new int[]{box[0]+24,box[1]+wishRow()+66,410,box[3]-wishRow()-140};}
    /** Its two buttons, beside the picture or, when there is no room for one, on their own. */
    private static int[][] lookButtons(int[] card){
        if(card[3]<96)return new int[][]{{card[0],card[1],202,22},{card[0]+208,card[1],202,22}};
        int x=card[0]+20+picture(card)[2],w=card[0]+card[2]-10-x,middle=card[1]+card[3]/2;
        return new int[][]{{x,middle-30,w,24},{x,middle+34,w,24}};
    }
    private static int[] picture(int[] card){int w=Math.min(256,(card[3]-20)*16/9),h=w*9/16;return new int[]{card[0]+10,card[1]+(card[3]-h)/2,w,h};}
    /** A banner's picture with its placing. The editor's list cuts these settings short, so the saved ones are used when there are any. */
    public static String picture(String id,String texture){
        var look=WishClient27.state.backgrounds==null?null:WishClient27.state.backgrounds.get(id);
        return look==null||look.legacy==null||ResonanceMenu.gone(look.legacy.asset)?texture:Backgrounds39.token(look.legacy);
    }
    private static String animation(){return AnimationScreen45.animationLabel(AnimationScreen45.availableAnimation(BackgroundClient39.draft.animation));}
    public static void preview(Object gui,int width,int height){
        if(!"BUILDER".equals(WishHud30.get(BannerEditorHooks.class,"mode")))return;
        var graphics=(net.minecraft.client.gui.GuiGraphics)gui;int[] box=box(width,height),card=look(box);
        button(graphics,box[0]+24,box[1]+wishRow()+34,410,22,WishClient27.pokemonMode()?"Rarity weights and shop prices":"Rarity weights",0xff2e4665,0xffe8edf2);
        int[][] buttons=lookButtons(card);boolean roomy=card[3]>=96;
        if(roomy){
            NeonSkin.card(graphics,card[0],card[1],card[2],card[3],NeonSkin.Tone.ICE);
            int[] p=picture(card);
            String id=String.valueOf(WishHud30.get(BannerEditorHooks.class,"draftBannerId"));boolean fresh=Boolean.TRUE.equals(WishHud30.get(BannerEditorHooks.class,"builderCreate"));
            int index=fresh?-1:WishHud30.banners().entrySet().stream().filter(e->id.equals(WishHud30.str(e.getValue(),"id"))).map(java.util.Map.Entry::getKey).findFirst().orElse(-1);
            ResonanceMenu.preview(graphics,BackgroundClient39.draft,String.valueOf(WishHud30.get(BannerEditorHooks.class,"draftName")),index,p[0],p[1],p[2],p[3]);
            NeonSkin.banner(graphics,p[0]-1,p[1]-1,p[2]+2,p[3]+2);
            NeonSkin.heading(graphics,"Banner look",buttons[0][0]+2,buttons[0][1]-13);
            NeonSkin.heading(graphics,"Pull animation",buttons[1][0]+2,buttons[1][1]-25);
            graphics.drawString(WishHud30.font(),NeonSkin.fit(WishHud30.font(),animation(),buttons[1][2]-4),buttons[1][0]+2,buttons[1][1]-12,NeonSkin.LABEL,false);
        }
        String[] labels=roomy?new String[]{"CHANGE LOOK","CHANGE ANIMATION"}:new String[]{"BANNER LOOK","PULL ANIMATION"};
        NeonSkin.Tone[] tones={NeonSkin.Tone.GOLD,NeonSkin.Tone.VIOLET};
        for(int i=0;i<2;i++){int[] b=buttons[i];NeonSkin.button(graphics,b[0],b[1],b[2],b[3],labels[i],tones[i],true,hover(b[0],b[1],b[2],b[3]));}
    }
    public static boolean previewClick(double mx,double my,int width,int height){
        if(!"BUILDER".equals(WishHud30.get(BannerEditorHooks.class,"mode"))||WishHud30.get(PokemonEntrySettingsHooks.class,"openSpecies")!=null)return false;
        int[] box=box(width,height);
        if(mx>=box[0]+24&&mx<box[0]+434&&my>=box[1]+wishRow()+34&&my<box[1]+wishRow()+56){com.cobbleserverutils.machine.client.MachineBannerScreen.openSelected();return true;}
        int[][] buttons=lookButtons(look(box));
        for(int i=0;i<2;i++){int[] b=buttons[i];if(mx>=b[0]&&mx<b[0]+b[2]&&my>=b[1]&&my<b[1]+b[3]){if(i==0)BackgroundClient39.openPicker();else AnimationScreen45.open();return true;}}
        return false;
    }
}
