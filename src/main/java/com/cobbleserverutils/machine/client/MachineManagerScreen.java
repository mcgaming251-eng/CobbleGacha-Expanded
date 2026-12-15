package com.cobbleserverutils.machine.client;

import com.cobbleserverutils.client.NeonSkin;
import com.cobbleserverutils.machine.*;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.components.*;
import net.minecraft.network.chat.Component;

public final class MachineManagerScreen extends Screen implements com.cobbleserverutils.client.NeonEditor {
    private MachineWire.View view;
    private final Screen parent;
    private int x,y,w,h,page;
    private double scale;
    private EditBox search;
    private String query="";
    private boolean waiting;
    private long sent;
    private final MenuHelp help=new MenuHelp();
    public MachineManagerScreen(MachineWire.View v,Screen parent){super(Component.literal("Machine administration"));view=v;this.parent=parent;}
    public void update(MachineWire.View v){view=v;waiting=false;init();}
    private void send(String action,String id,boolean enabled,int page){
        if(waiting)return;if(search!=null)query=search.getValue();var r=new MachineWire.Request();r.action=action;r.id=id;r.group=enabled;r.page=page;r.query=query;waiting=true;sent=System.currentTimeMillis();MachineScreen.sender.accept(r);
    }
    private void button(int bx,int by,int bw,String label,Runnable action){var widget=addRenderableWidget(new Button(bx,by,bw,21,Component.literal(label),b->{if(!waiting)action.run();},s->s.get()){
        @Override protected void renderWidget(GuiGraphics g,int mx,int my,float dt){MachineTheme.button(g,getX(),getY(),getWidth(),21,getMessage().getString(),!waiting,isHoveredOrFocused());}
    });help.add(widget,label,MenuHelp.describe(label));}
    @Override protected void init(){clearWidgets();help.clear();scale=Math.min(1,Math.min(width/960.0,height/576.0));w=Math.min(870,(int)(width/scale)-24);h=Math.min(510,(int)(height/scale)-24);x=((int)(width/scale)-w)/2;y=((int)(height/scale)-h)/2;page=view.page;
        button(x+w-86,y+11,66,"Close",this::onClose);
        button(x+20,y+48,220,view.machinesEnabled?"Pause all machines":"Enable all machines",()->send("MANAGER_GLOBAL","",!view.machinesEnabled,page));
        search=addRenderableWidget(MachineTheme.field(font,x+252,y+49,w-372,19,Component.literal("Find owner, mode or coordinates")));search.setMaxLength(120);search.setValue(query);
        help.add(search,"Find a machine","Search known machines by owner, mode, model, dimension or coordinates. Click Refresh to apply the search. Machines in unloaded chunks can still appear.");
        button(x+w-108,y+48,88,"Refresh",()->send("MANAGER_LIST","",false,0));
        int by=y+96;for(var entry:view.machines){
            final var selected=entry;button(x+w-189,by+12,78,entry.disabled?"Enable":"Disable",()->send("MANAGER_TOGGLE",selected.id,!selected.disabled,page));button(x+w-103,by+12,82,"Teleport",()->send("MANAGER_TP",selected.id,false,page));by+=53;
        }
        button(x+20,y+h-35,80,"Previous",()->{if(page>0)send("MANAGER_LIST","",false,page-1);});button(x+w-100,y+h-35,80,"Next",()->{if(page+1<view.pages)send("MANAGER_LIST","",false,page+1);});
    }
    @Override public void render(GuiGraphics g,int mx,int my,float dt){NeonSkin.backdrop(g,width,height);g.pose().pushPose();g.pose().scale((float)scale,(float)scale,1);mx=(int)(mx/scale);my=(int)(my/scale);
        MachineTheme.panel(g,x,y,w,h);NeonSkin.title(g,"Machine directory",x+20,y+15,1.5f);g.drawString(font,view.machinesEnabled?"New plays are enabled. Hover over a control for help.":"New plays are paused for all machines on this server.",x+20,y+78,view.machinesEnabled?NeonSkin.LABEL:NeonSkin.Tone.GOLD.color,false);
        int by=y+96;for(var entry:view.machines){NeonSkin.row(g,x+18,by,w-36,50,entry.disabled?NeonSkin.Tone.RED:view.machinesEnabled?NeonSkin.Tone.MINT:NeonSkin.Tone.GOLD,false);String name=entry.ownerName.isBlank()?entry.owner.isBlank()?"Unassigned":entry.owner:entry.ownerName;
            g.drawString(font,font.plainSubstrByWidth(entry.mode+" / "+name+" / "+(entry.disabled?"Disabled":view.machinesEnabled?"Enabled":"Paused for everyone"),w-245),x+32,by+7,entry.disabled?NeonSkin.Tone.RED.color:NeonSkin.BODY,false);
            g.drawString(font,font.plainSubstrByWidth(entry.model.replace("cobbleserverutils:","")+" / "+entry.dimension+" / "+entry.x+", "+entry.y+", "+entry.z,w-245),x+32,by+21,NeonSkin.LABEL,false);
            g.drawString(font,"ID "+entry.id.substring(0,Math.min(8,entry.id.length())),x+32,by+35,NeonSkin.LABEL,false);by+=53;}
        if(view.machines.isEmpty())g.drawString(font,"No matching machines. Older machines appear when their chunks load.",x+26,y+124,NeonSkin.BODY,false);
        g.drawString(font,font.plainSubstrByWidth(view.message,w-50),x+22,y+h-53,NeonSkin.Tone.GOLD.color,false);g.drawCenteredString(font,"Page "+(page+1)+" of "+view.pages,x+w/2,y+h-27,NeonSkin.LABEL);super.render(g,mx,my,dt);help.draw(g,font,mx,my,(int)(width/scale),(int)(height/scale));g.pose().popPose();
    }
    @Override public void tick(){if(waiting&&System.currentTimeMillis()-sent>8000){waiting=false;view.message="No response. Refresh to try again.";}}
    @Override public boolean mouseClicked(double x,double y,int b){return super.mouseClicked(x/scale,y/scale,b);}
    @Override public boolean mouseDragged(double x,double y,int b,double dx,double dy){return super.mouseDragged(x/scale,y/scale,b,dx/scale,dy/scale);}
    @Override public void onClose(){minecraft.setScreen(parent);}
    @Override public boolean isPauseScreen(){return false;}
    @Override public void renderBackground(GuiGraphics g,int x,int y,float dt){}
}
