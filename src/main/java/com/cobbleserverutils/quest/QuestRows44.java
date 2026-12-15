package com.cobbleserverutils.quest;
import com.cobbleserverutils.client.CelestialKit;
import com.cobbleserverutils.client.EditorSkin43;
import com.cobbleserverutils.client.NeonSkin;
import com.cobbleserverutils.economy.CurrencyTextures18;
import net.minecraft.*;
import java.lang.reflect.*;
import java.util.*;

/** Keep progress, reward amounts and tooltips inside their own reserved spaces. */
public final class QuestRows44 {
    private QuestRows44(){}
    private static final Map<String,Method> METHODS=new HashMap<>();
    private static final Map<String,Field> FIELDS=new HashMap<>();
    private static Object call(String name,Object...args){try{
        var method=METHODS.get(name);if(method==null){method=Arrays.stream(QuestClient67.class.getDeclaredMethods()).filter(m->m.getName().equals(name)).findFirst().orElseThrow();method.setAccessible(true);METHODS.put(name,method);}return method.invoke(null,args);
    }catch(Exception e){throw new IllegalStateException(e);}}
    private static Object field(Object owner,String name){try{
        String key=owner.getClass().getName()+name;var field=FIELDS.get(key);if(field==null){field=owner.getClass().getDeclaredField(name);field.setAccessible(true);FIELDS.put(key,field);}return field.get(owner);
    }catch(Exception e){throw new IllegalStateException(e);}}
    private static net.minecraft.client.gui.Font font(){return net.minecraft.client.Minecraft.getInstance().font;}
    private static void text(net.minecraft.client.gui.GuiGraphics g,String value,int x,int y,int width,int color){g.drawString(font(),font().plainSubstrByWidth(value,Math.max(1,width)),x,y,color);}
    public static void row(net.minecraft.client.gui.GuiGraphics g,QuestView67.Quest q,int x,int y,int w,int h,int accent,int mx,int my){
        if(q==null)return;
        QuestSkin36.rowPanel(g,x,y,w,h,q.claimed?0xff536578:accent);
        g.fillGradient(x+2,y+2,x+w-132,y+h-2,(accent&0xffffff)|0x28000000,0x00102030);
        QuestIcons12.draw(g,QuestCatalog12.icon(q.type),x+10,y+11,1);
        text(g,q.title,x+32,y+7,w-340,0xffedf4ff);
        text(g,q.description,x+32,y+18,w-340,0xffa7bad1);
        call("drawQuestRewards",g,q,x+w-154,y+7,mx,my);
        int barW=w-170,barY=y+h-20;
        int filled=(int)(barW*Math.max(0,Math.min(1,q.progress/(double)Math.max(1,q.target))));
        g.fill(x+32,barY,x+32+barW,barY+3,0xff26374b);
        if(filled>0)g.fill(x+32,barY,x+32+filled,barY+3,accent);
        String count=q.progress+" / "+q.target;
        text(g,count,x+32+barW-font().width(count),y+h-11,barW,0xffb7ccdc);
        String label=q.claimed?"CLAIMED":q.complete?"CLAIM REWARD":String.valueOf(call("resetText",q.resetsAtEpochMs));
        EditorSkin43.widget(g,x+w-118,y+12,106,24,label,accent,q.complete&&!q.claimed,mx>=x+w-118&&mx<x+w-12&&my>=y+12&&my<y+36);
    }
    /** A reward in the celestial frame: the icon above and the amount below it. */
    public static void celestialSlot(net.minecraft.client.gui.GuiGraphics g,Object slot,int x,int y,int size){
        int kind=(Integer)field(slot,"kind"),amount=(Integer)field(slot,"amount");
        CelestialKit.Tone tone=switch(kind){case 0->CelestialKit.Tone.VIOLET;case 1,3->CelestialKit.Tone.GOLD;case 2->CelestialKit.Tone.ICE;default->CelestialKit.Tone.MINT;};
        CelestialKit.slot(g,x,y,size,size,tone);
        icon(g,slot,kind,x+(size-22)/2,y+4,22);
        CelestialKit.labelCentred(g,"x"+call("compactAmount",amount),x+size/2f,y+size-12,.85f,CelestialKit.BODY);
    }
    private static void icon(net.minecraft.client.gui.GuiGraphics g,Object slot,int kind,int x,int y,int size){
        if(kind>=0&&kind<=3&&!(kind==1&&field(slot,"stack") instanceof net.minecraft.world.item.ItemStack))CurrencyTextures18.draw(g,kind,x,y,size);
        else if(field(slot,"stack") instanceof net.minecraft.world.item.ItemStack stack){var pose=g.pose();pose.pushPose();try{pose.translate(x,y,0);pose.scale(size/16f,size/16f,1);g.renderItem(stack,0,0);g.flush();}finally{pose.popPose();}}
        else QuestIcons12.draw(g,kind==5?"COLLECTION":"ADVENTURE",x+(size-16)/2,y+(size-16)/2,1);
    }
    public static void slot(net.minecraft.client.gui.GuiGraphics g,Object slot,int x,int y,int size){
        int kind=(Integer)field(slot,"kind"),amount=(Integer)field(slot,"amount");
        int accent=switch(kind){case 0->0xff88bbff;case 1->0xffffd877;case 2->0xff8ce7e1;case 3->0xffd8a9ff;default->0xffa8d5cc;};
        if(NeonSkin.on())NeonSkin.well(g,x,y,size,size,"idle");else{g.fill(x,y,x+size,y+size,0xff668596);g.fill(x+1,y+1,x+size-1,y+size-1,0xff102030);g.fill(x+2,y+2,x+size-2,y+3,accent);}
        icon(g,slot,kind,x+4,y+3,size-8);
        String value=String.valueOf(call("compactAmount",amount));int width=Math.min(size-2,font().width(value)+2);
        g.fill(x+size-width-1,y+size-10,x+size-1,y+size-1,0xdc091522);
        text(g,value,x+size-2-font().width(value),y+size-9,size-2,0xffedf4ff);
    }
    public static void tooltip(net.minecraft.client.gui.GuiGraphics g,Object hover,int mx,int my,int width,int height){
        if(hover==null||mx<0||my<0)return;Object slot=field(hover,"slot");if(slot==null)return;
        String label=String.valueOf(field(slot,"label")),detail=String.valueOf(field(slot,"detail"));
        int w=Math.max(98,Math.min(Math.min(230,width-12),Math.max(font().width(label),font().width(detail))+16));
        List<String> lines=new ArrayList<>();String rest=detail;
        while(!rest.isEmpty()&&lines.size()<4){String line=font().plainSubstrByWidth(rest,w-16);if(line.isEmpty())break;if(line.length()<rest.length()&&line.lastIndexOf(' ')>0)line=line.substring(0,line.lastIndexOf(' '));lines.add(line);rest=rest.substring(line.length()).stripLeading();}
        int h=24+lines.size()*10,x=Math.max(6,Math.min(width-w-6,mx+12)),y=Math.max(6,Math.min(height-h-6,my+10));
        g.flush();var pose=g.pose();pose.pushPose();
        try{pose.translate(0,0,400);NeonSkin.popup(g,x,y,w,h,NeonSkin.Tone.ICE);
            text(g,label,x+8,y+7,w-16,0xffffe8a9);for(int i=0;i<lines.size();i++)text(g,lines.get(i),x+8,y+20+i*10,w-16,0xffc4d7e4);g.flush();
        }finally{pose.popPose();}
    }
}
