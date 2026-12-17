package com.cobbleserverutils.machine.client;
import com.cobbleserverutils.client.NeonSkin;
import net.minecraft.client.gui.*;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.components.*;
import net.minecraft.network.chat.Component;
abstract class AdminScreenBase extends Screen implements com.cobbleserverutils.client.NeonEditor {
    protected final Screen parent;protected double scale;protected int w,h;protected boolean waiting;protected long sent;protected String message="";protected final MenuHelp help=new MenuHelp();
    AdminScreenBase(String title,Screen parent){super(Component.literal(title));this.parent=parent;}
    @Override protected void init(){scale=Math.min(width/960.0,height/540.0);w=960;h=540;clearWidgets();help.clear();layout();}
    protected abstract void layout();protected abstract void draw(GuiGraphics g);
    protected String subtitle(){return "Hover over a setting or button for help.";}
    protected Button button(int x,int y,int width,String label,Runnable task){return button(x,y,width,label,MenuHelp.describe(label),task);}
    protected Button button(int x,int y,int width,String label,String hint,Runnable task){var button=addRenderableWidget(new Button(x,y,width,23,Component.literal(label),b->{if(!waiting)task.run();},s->s.get()){@Override protected void renderWidget(GuiGraphics g,int mx,int my,float dt){MachineTheme.button(g,getX(),getY(),getWidth(),getHeight(),getMessage().getString(),!waiting&&active,isHoveredOrFocused());}});help.add(button,label,hint);return button;}
    protected EditBox field(int x,int y,int width,String value,int limit){var f=addRenderableWidget(MachineTheme.field(font,x,y,width,21,Component.literal("Value")));f.setMaxLength(limit);f.setValue(value);return f;}
    protected EditBox field(int x,int y,int width,String value,int limit,String label,String hint){var f=field(x,y,width,value,limit);help.add(f,label,hint);return f;}
    protected void card(GuiGraphics g,int x,int y,int width,int height,String label){if(height>=150)NeonSkin.panel(g,x,y,width,height);else NeonSkin.card(g,x,y,width,height,NeonSkin.Tone.ICE);if(!label.isBlank())NeonSkin.heading(g,com.cobbleserverutils.client.ScheduleSkin.display(label),x+14,y+11);}
    protected void text(GuiGraphics g,String value,int x,int y,int color,int width){String shown=value==null?"":NeonSkin.caption(value,color);if((color&0xffffff)==0xeddaa3||(color&0xffffff)==0xe6ce93)NeonSkin.heading(g,font.plainSubstrByWidth(shown,width),x,y-1);else g.drawString(font,font.plainSubstrByWidth(shown,width),x,y,NeonSkin.tint(color),false);}
    @Override public void render(GuiGraphics g,int mx,int my,float dt){NeonSkin.backdrop(g,width,height);g.pose().pushPose();g.pose().scale((float)scale,(float)scale,1);mx=(int)(mx/scale);my=(int)(my/scale);MachineTheme.panel(g,8,8,w-16,h-16);NeonSkin.title(g,com.cobbleserverutils.client.ScheduleSkin.display(title.getString()),26,22,1.5f);text(g,subtitle(),26,46,NeonSkin.LABEL,740);NeonSkin.rule(g,26,63,w-52);draw(g);NeonSkin.rule(g,26,466,w-52);int lineY=472;for(var line:font.split(Component.literal(waiting?"Waiting for the server...":message),900)){if(lineY>484)break;g.drawString(font,line,26,lineY,NeonSkin.Tone.GOLD.color,false);lineY+=11;}super.render(g,mx,my,dt);help.draw(g,font,mx,my,w,h);g.pose().popPose();}
    @Override public boolean mouseClicked(double x,double y,int b){return super.mouseClicked(x/scale,y/scale,b);}
    @Override public boolean mouseDragged(double x,double y,int b,double dx,double dy){return super.mouseDragged(x/scale,y/scale,b,dx/scale,dy/scale);}
    @Override public boolean mouseReleased(double x,double y,int b){return super.mouseReleased(x/scale,y/scale,b);}
    @Override public void tick(){if(waiting&&System.currentTimeMillis()-sent>15000){waiting=false;message="No response. Refresh before trying again.";}}
    @Override public void onClose(){minecraft.setScreen(parent);}
    @Override public boolean isPauseScreen(){return false;}
    @Override public void renderBackground(GuiGraphics g,int x,int y,float dt){}
}
