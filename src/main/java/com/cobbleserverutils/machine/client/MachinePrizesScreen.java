package com.cobbleserverutils.machine.client;

import com.cobbleserverutils.machine.*;
import net.minecraft.client.gui.*;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.components.Button;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import java.util.*;

/** Public arcade prize cabinet. Scroll locally; no search, editor controls or page requests. */
public final class MachinePrizesScreen extends Screen {
    private MachineWire.View view;
    private final Map<String,ItemStack> icons=new HashMap<>();
    private double scale=1,scroll;
    private int x,y,w,h,columns,cardWidth,top,bottom;
    private boolean waiting,closed,dragging;
    private long sentAt;
    public MachinePrizesScreen(MachineWire.View view){super(Component.literal("Prize Arcade"));this.view=view;}
    public void update(MachineWire.View next){view=next;waiting=false;icons.clear();init();}
    private void send(String action){if(waiting)return;var r=new MachineWire.Request();r.session=view.session;r.action=action;waiting=true;sentAt=System.currentTimeMillis();MachineScreen.sender.accept(r);}
    private void button(int bx,int by,int bw,String label,Runnable action){addRenderableWidget(new Button(bx,by,bw,22,Component.literal(label),b->{if(!waiting)action.run();},s->s.get()){
        @Override protected void renderWidget(GuiGraphics g,int mx,int my,float dt){int edge=isHoveredOrFocused()?0xffffd875:0xff66e9db;frame(g,getX(),getY(),getWidth(),22,edge);g.drawCenteredString(font,getMessage(),getX()+getWidth()/2,getY()+7,waiting?0xff788799:0xfff7f4e9);}
    });}
    @Override protected void init(){
        clearWidgets();scale=Math.min(1,Math.min(width/640.0,height/360.0));int lw=(int)(width/scale),lh=(int)(height/scale);w=Math.min(810,lw-24);h=Math.min(500,lh-20);x=(lw-w)/2;y=(lh-h)/2;top=y+91;bottom=y+h-76;columns=w<700?3:4;cardWidth=(w-48)/columns;
        scroll=Math.clamp(scroll,0,maxScroll());button(x+w-85,y+13,66,"CLOSE",this::onClose);
        boolean paid=!view.phase.equals("IDLE");String label=paid?"COLLECT PRIZE":view.disabled?"MACHINE OFFLINE":view.mode.equals("GACHA_UI")?"OPEN WISHES":"INSERT TOKEN / PLAY";
        button(x+w-235,y+h-41,216,label,()->{if(paid||!view.disabled)send(paid?"COLLECT":"PLAY");});button(x+20,y+h-41,94,"REFRESH",()->send("REFRESH"));
    }
    private int maxScroll(){return Math.max(0,((view.rows.size()+columns-1)/columns)*80-(bottom-top));}
    private static void frame(GuiGraphics g,int x,int y,int w,int h,int edge){g.fill(x,y,x+w,y+h,edge);g.fill(x+1,y+1,x+w-1,y+h-1,0xff14162c);g.fill(x+4,y+4,x+w-4,y+5,0xff3a3d64);}
    @Override public void render(GuiGraphics g,int mx,int my,float dt){
        g.fill(0,0,width,height,0xcc060915);g.pose().pushPose();g.pose().scale((float)scale,(float)scale,1);mx=(int)(mx/scale);my=(int)(my/scale);
        frame(g,x,y,w,h,0xff8561bb);g.fillGradient(x+2,y+2,x+w-2,y+57,0xff30254b,0xff15182d);
        for(int i=0;i<(w-120)/14;i++){int bx=x+17+i*14;int color=(i+(int)(System.currentTimeMillis()/500))%3==0?0xffffcb74:0xff463855;g.fill(bx,y+5,bx+4,y+7,color);}
        g.drawString(font,"P R I Z E   A R C A D E",x+20,y+23,0xffffdc89,false);g.drawString(font,"POSSIBLE REWARDS",x+20,y+43,0xffa8fff0,false);
        g.drawString(font,view.rows.size()+" prizes  /  Hover for details  /  Scroll to explore",x+20,y+70,0xffb4b6d4,false);
        g.fill(x+14,top-3,x+w-14,bottom+2,0xff080d1b);g.enableScissor((int)Math.ceil((x+16)*scale),(int)Math.ceil(top*scale),(int)Math.floor((x+w-18)*scale),(int)Math.floor(bottom*scale));
        MachineWire.Row hovered=null;
        for(int i=0;i<view.rows.size();i++){
            var row=view.rows.get(i);int bx=x+22+(i%columns)*cardWidth,by=top+(i/columns)*80-(int)scroll,cw=cardWidth-8;
            if(by+74<top||by>=bottom)continue;boolean over=mx>=bx&&mx<bx+cw&&my>=Math.max(top,by)&&my<Math.min(bottom,by+73);int accent=row.count==0?0xff64536f:row.pokemon?0xffd795e8:0xff67e4d5;
            frame(g,bx,by,cw,73,over?0xffffd985:accent);g.fillGradient(bx+2,by+2,bx+cw-2,by+35,0xff222841,0xff15162b);
            try{if(!row.icon.isBlank()){var icon=icons.computeIfAbsent(row.icon,data->MachineService.stack(data,minecraft.level.registryAccess()));g.pose().pushPose();g.pose().translate(bx+9,by+11,0);g.pose().scale(1.5f,1.5f,1);try{g.renderItem(icon,0,0);}finally{g.pose().popPose();}}}catch(Exception ignored){}
            g.drawString(font,String.format(Locale.ROOT,"%.2f%%",row.chance*100),bx+42,by+14,0xffffdc89,false);
            g.drawString(font,font.plainSubstrByWidth(row.label,cw-14),bx+7,by+40,0xfff2edfa,false);
            String supply=row.count<0?"UNLIMITED":row.count==0?"SOLD OUT":row.count+" LEFT";int color=row.count==0?0xffff8f9f:row.count<0?0xffa5b1c9:0xff85f1c3;
            g.fill(bx+6,by+55,bx+cw-6,by+67,0xff090e20);g.drawString(font,supply,bx+10,by+57,color,false);if(over)hovered=row;
        }
        if(view.rows.isEmpty())g.drawCenteredString(font,"No prizes configured yet.",x+w/2,top+40,0xffb5bbd1);
        g.disableScissor();if(maxScroll()>0){int track=bottom-top,thumb=Math.max(18,track*track/(track+maxScroll())),sy=top+(int)((track-thumb)*scroll/maxScroll());g.fill(x+w-13,top,x+w-9,bottom,0xff29293f);g.fill(x+w-14,sy,x+w-8,sy+thumb,0xffbd86e8);}
        if(!view.payment.isBlank())try{var item=icons.computeIfAbsent(view.payment,data->MachineService.stack(data,minecraft.level.registryAccess()));g.renderItem(item,x+122,y+h-38);g.drawString(font,font.plainSubstrByWidth(view.paymentCount+" x "+item.getHoverName().getString(),w-380),x+144,y+h-33,0xffb5f1e2,false);}catch(Exception ignored){}
        g.drawString(font,font.plainSubstrByWidth(view.message.isBlank()?(view.disabled?"OFFLINE - existing prizes can still be collected.":"One token payment. One prize. Good luck!"):view.message,w-40),x+20,y+h-64,view.disabled?0xffffa0ac:0xffb4b6d4,false);
        super.render(g,mx,my,dt);
        if(hovered!=null){var lines=new ArrayList<Component>();lines.add(Component.literal(hovered.label));lines.add(Component.literal(String.format(Locale.ROOT,"Chance: %.4f%%",hovered.chance*100)));lines.add(Component.literal(hovered.count<0?"Unlimited stock":hovered.count+" prize bundles remaining"));if(!hovered.detail.isBlank())for(String line:hovered.detail.split(" / "))lines.add(Component.literal(line));if(hovered.ranges.isEmpty())hovered.stats.forEach((k,v)->lines.add(Component.literal(k+": "+v)));else hovered.ranges.forEach((k,v)->lines.add(Component.literal(k+": "+v)));g.renderComponentTooltip(font,lines,mx,my);}
        g.pose().popPose();
    }
    @Override public boolean mouseScrolled(double mx,double my,double horizontal,double vertical){scroll=Math.clamp(scroll-vertical*32,0,maxScroll());return true;}
    @Override public boolean mouseClicked(double mx,double my,int button){mx/=scale;my/=scale;if(button==0&&mx>=x+w-18&&mx<x+w&&my>=top&&my<bottom){dragging=true;dragScroll(my);return true;}return super.mouseClicked(mx,my,button);}
    private void dragScroll(double my){scroll=Math.clamp((my-top)/(bottom-top)*maxScroll(),0,maxScroll());}
    @Override public boolean mouseDragged(double mx,double my,int b,double dx,double dy){if(dragging){dragScroll(my/scale);return true;}return super.mouseDragged(mx/scale,my/scale,b,dx/scale,dy/scale);}
    @Override public boolean mouseReleased(double mx,double my,int b){dragging=false;return super.mouseReleased(mx/scale,my/scale,b);}
    @Override public void tick(){if(waiting&&System.currentTimeMillis()-sentAt>8000){waiting=false;view.message="No response. Refresh or reopen the machine.";}}
    @Override public void removed(){if(!closed){closed=true;MachineScreen.dismiss(view.session);var r=new MachineWire.Request();r.session=view.session;r.action="CLOSE";MachineScreen.sender.accept(r);}super.removed();}
    @Override public boolean isPauseScreen(){return false;}
    @Override public void renderBackground(GuiGraphics g,int x,int y,float dt){}
}
