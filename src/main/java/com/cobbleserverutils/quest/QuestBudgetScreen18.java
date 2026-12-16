package com.cobbleserverutils.quest;

import com.cobbleserverutils.client.NeonSkin;
import net.minecraft.*;
import java.util.function.IntConsumer;

/** Normal Screen input routing gives the budget slider real dragging and keyboard controls. */
public final class QuestBudgetScreen18 extends net.minecraft.client.gui.screens.Screen implements com.cobbleserverutils.client.NeonEditor {
    final net.minecraft.client.gui.screens.Screen previous;final QuestView67.Editor editor;final IntConsumer apply;
    int amount;boolean dragging;double scale,ox,oy;
    public static void open(QuestView67.Editor editor,IntConsumer apply){
        var game=net.minecraft.client.Minecraft.getInstance();game.setScreen(new QuestBudgetScreen18(game.screen,editor,apply));
    }
    private QuestBudgetScreen18(net.minecraft.client.gui.screens.Screen previous,QuestView67.Editor e,IntConsumer apply){
        super(net.minecraft.network.chat.Component.literal("Quest reward budget"));this.previous=previous;editor=e;this.apply=apply;amount=Math.max(30,Math.min(240,e.monthlyWishBudget));
    }
    public boolean isPauseScreen(){return false;}
    public void onClose(){minecraft.setScreen(previous);}
    public void renderBackground(net.minecraft.client.gui.GuiGraphics g,int x,int y,float dt){}
    protected void init(){scale=Math.min(width/760.0,height/480.0);ox=(width-760*scale)/2;oy=(height-480*scale)/2;}
    private void slide(double x){amount=30+(int)Math.round(Math.max(0,Math.min(1,(x-90)/580))*210);}
    public boolean mouseClicked(double x,double y,int b){
        x=(x-ox)/scale;y=(y-oy)/scale;if(b!=0)return false;
        if(y>=150&&y<=190&&x>=80&&x<=680){dragging=true;slide(x);return true;}
        if(y>=398&&y<=430){if(x>=90&&x<=330||x>=430&&x<=670)com.cobbleserverutils.client.GachaOptions.click();if(x>=90&&x<=330){try{QuestBudget18.plan(editor,amount);apply.accept(amount);onClose();}catch(IllegalArgumentException ignored){}return true;}if(x>=430&&x<=670){onClose();return true;}}
        return true;
    }
    public boolean mouseDragged(double x,double y,int b,double dx,double dy){if(dragging&&b==0){slide((x-ox)/scale);return true;}return false;}
    public boolean mouseReleased(double x,double y,int b){dragging=false;return true;}
    public boolean keyPressed(int key,int scan,int mods){if(key==263){amount=Math.max(30,amount-1);return true;}if(key==262){amount=Math.min(240,amount+1);return true;}return super.keyPressed(key,scan,mods);}
    private void text(net.minecraft.client.gui.GuiGraphics g,String s,int y,int color){g.drawCenteredString(font,s,380,y,NeonSkin.tint(color));}
    public void render(net.minecraft.client.gui.GuiGraphics g,int mx,int my,float dt){
        NeonSkin.backdrop(g,width,height);
        var pose=g.pose();pose.pushPose();pose.translate(ox,oy,0);pose.scale((float)scale,(float)scale,1);
        try{
            double localX=(mx-ox)/scale,localY=(my-oy)/scale;
            NeonSkin.panel(g,30,26,700,428);
            NeonSkin.title(g,"Quest reward budget",58,46,1.5f);NeonSkin.rule(g,58,72,644);text(g,"Target: "+amount+" Wishes per reference month",102,0xffd7f4ec);
            NeonSkin.drawSlider(g,84,170,592,(amount-30)/210d,NeonSkin.Tone.MINT,dragging?"pressed":localX>=80&&localX<=680&&localY>=150&&localY<=190?"hover":"idle");
            g.drawString(font,"30",88,188,NeonSkin.LABEL);g.drawString(font,"240",656,188,NeonSkin.LABEL);
            boolean valid=true;try{var p=QuestBudget18.plan(editor,amount);text(g,"Wishstone / quest: daily "+p.daily()+" | weekly "+p.weekly()+" | monthly "+p.monthly(),224,0xffc0e9ed);text(g,"Actual rounded budget: "+p.estimate()+" Wishes",246,0xffffdda2);}catch(IllegalArgumentException ex){valid=false;text(g,ex.getMessage(),235,0xffffaaaa);}
            text(g,"30 daily rotations + 4 weekly rotations + 1 monthly set",280,0xffacc0d7);
            text(g,"Replaces direct Wishes and Wishstone on enabled recurring quests.",306,0xffcfdae9);
            text(g,"Item, Pokemon, Wishlight, Wishprism and Event rewards stay as set.",324,0xffcfdae9);
            text(g,"Those additional rewards are outside this budget. SAVE ALL to publish.",348,0xffacc0d7);
            com.cobbleserverutils.client.EditorSkin43.widget(g,90,398,240,32,"APPLY TO DRAFT",0xff90d9bf,valid,localX>=90&&localX<330&&localY>=398&&localY<430);
            com.cobbleserverutils.client.EditorSkin43.widget(g,430,398,240,32,"CANCEL",0xffc38696,true,localX>=430&&localX<670&&localY>=398&&localY<430);
        }finally{pose.popPose();}
    }
}
