package hotfixui;

import com.cobbleserverutils.machine.*;
import com.cobbleserverutils.machine.client.ScheduleScreen;
import com.cobbleserverutils.machine.client.MachineScreen;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.*;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import java.nio.file.*;
import java.util.*;

/** Records the actual in-game UI with demonstration data; never publishes a server schedule. */
@net.neoforged.fml.common.EventBusSubscriber(modid="hotfixui",value=net.neoforged.api.distmarker.Dist.CLIENT)
public final class ScheduleCapture {
    private static final Path OUT=Path.of("../output/schedule-wiki/raw");
    private static final String[] STILLS={"calendar","week","banner-browser","rotation","availability","preset-preview","preset-editor","card-editor","publish-review"};
    private static final String[] CLIPS={"move-banner","resize-banner","edit-preset"};
    private static int scene=-1,frame,step,held=-1;private static long start,lastFrame;
    private static double mouseX=18,mouseY=18;
    private static ScheduleScreen screen;
    private static java.lang.reflect.Field field(Object o,String name)throws Exception{for(Class<?> c=o.getClass();c!=null;c=c.getSuperclass())try{var f=c.getDeclaredField(name);f.setAccessible(true);return f;}catch(NoSuchFieldException ignored){}throw new NoSuchFieldException(name);}
    private static Object get(Object o,String name)throws Exception{return field(o,name).get(o);}
    private static void set(Object o,String name,Object value)throws Exception{field(o,name).set(o,value);}
    private static Object call(String name,Class<?>[] args,Object...values)throws Exception{var method=screen.getClass().getDeclaredMethod(name,args);method.setAccessible(true);return method.invoke(screen,values);}
    private static SchedulePlan.Draft copy(SchedulePlan.Draft d){return MachineWire.JSON.fromJson(MachineWire.JSON.toJson(d),SchedulePlan.Draft.class);}
    private static long day(){return java.time.LocalDate.now(java.time.ZoneOffset.UTC).plusDays(1).atStartOfDay().toInstant(java.time.ZoneOffset.UTC).toEpochMilli();}
    private static double x(double local)throws Exception{return (local+((Number)get(screen,"ox")).doubleValue())*((Number)get(screen,"scale")).doubleValue();}
    private static double y(double local)throws Exception{return (local+((Number)get(screen,"oy")).doubleValue())*((Number)get(screen,"scale")).doubleValue();}
    private static void init(){var mc=Minecraft.getInstance();screen.init(mc,mc.getWindow().getGuiScaledWidth(),mc.getWindow().getGuiScaledHeight());}
    private static void prepare()throws Exception{
        var mc=Minecraft.getInstance();screen=new ScheduleScreen(null);mc.setScreen(screen);
        var response=new MachineWire.View();var v=response.schedule=new BannerSchedule.View();v.now=System.currentTimeMillis();v.draft.revision="documentation";v.draft.slots=4;
        v.presets=List.of("Weekend festival","Legendary showcase","Monthly rotation");
        String[] ids={"arcane_clash","genetic_origins","aura_of_life_ruin","eclipse_of_light","radiant_awakening","cosmic_seed","crown_tundra","isle_of_armor","regi_legends","eon_duality","dragon","starter","lake_guardians","creation_reality","tempest_incarnate","crowned_eternity","primal_tempest","island_guardians"};
        String[] names={"Arcane Clash","Genetic Origins","Aura of Life and Ruin","Eclipse of Light","Radiant Awakening","Cosmic Seed","Crown Tundra","Isle of Armor","Regi Legends","Eon Duality","Dragon Banner","Starter Banner","Lake Guardians","Creation Reality","Tempest Incarnate","Crowned Eternity","Primal Tempest","Island Guardians"};
        for(int i=0;i<ids.length;i++){var b=new BannerSchedule.Banner();b.id=ids[i];b.name=names[i];b.mode=i==4?"DRAFT":i%3==0?"AUTO":"MANUAL";b.texture="cobbleserverutils:textures/gui/banners/"+(i==4?"creation_reality":ids[i])+".png";v.banners.add(b);}
        for(int i=0;i<4;i++){var e=new SchedulePlan.Entry();e.banner=ids[i];e.start=day()+(2+i*3)*SchedulePlan.HOUR;e.duration=5*SchedulePlan.HOUR;e.lane=i;v.draft.entries.add(e);}
        screen.update(response);set(screen,"base",day());
        String name=scene<STILLS.length?STILLS[scene]:CLIPS[scene-STILLS.length];
        if(name.equals("week"))set(screen,"span",168*SchedulePlan.HOUR);
        if(name.equals("banner-browser"))set(screen,"modal",1);
        if(name.equals("rotation"))set(screen,"tab",1);
        if(name.equals("availability")){set(screen,"tab",1);set(screen,"modal",1);set(screen,"browserPurpose","availability");}
        if(name.equals("preset-preview")||name.equals("edit-preset")){set(screen,"tab",2);set(screen,"preview",copy(v.draft));set(screen,"presetName","Weekend festival");set(screen,"previewName","Weekend festival");}
        if(name.equals("preset-editor")){call("beginPreset",new Class<?>[]{boolean.class},false);set(screen,"draft",copy(v.draft));set(screen,"base",day());set(screen,"presetName","Weekend festival");}
        if(name.equals("card-editor")){call("select",new Class<?>[]{String.class},"genetic_origins");set(screen,"modal",2);}
        if(name.equals("publish-review"))set(screen,"modal",4);
        init();mouseX=18;mouseY=18;held=-1;frame=0;step=0;start=System.currentTimeMillis();lastFrame=0;
    }
    private static void pointer(double a,double b,boolean drag)throws Exception{double dx=a-mouseX,dy=b-mouseY;mouseX=a;mouseY=b;if(drag&&held>=0)screen.mouseDragged(x(a),y(b),held,dx,dy);}
    private static void press(int button,double a,double b)throws Exception{pointer(a,b,false);held=button;screen.mouseClicked(x(a),y(b),button);}
    private static void release()throws Exception{int button=held;held=-1;screen.mouseReleased(x(mouseX),y(mouseY),button);}
    private static void click(String title)throws Exception{var b=screen.children().stream().filter(c->c instanceof Button).map(c->(Button)c).filter(c->c.getMessage().getString().equals(title)).findFirst().orElseThrow();press(0,b.getX()+b.getWidth()/2.0,b.getY()+14);release();}
    private static double progress(long elapsed,long a,long b){return Math.clamp((elapsed-a)/(double)(b-a),0,1);}
    private static void script(long t)throws Exception{
        int clip=scene-STILLS.length;
        if(clip==0){
            if(t>=700&&step==0){press(0,350,235);step=1;}
            if(step==1){double p=progress(t,700,2600);pointer(350+304*p,235+125*p,true);if(t>=3000){release();step=2;}}
        }else if(clip==1){
            if(t>=650&&step==0){press(1,350,235);step=1;}
            if(step==1){double p=progress(t,650,2250);pointer(350+75*p,235,true);if(t>=2500){release();step=2;}}
            if(t>=3100&&step==2){press(1,350,235);step=3;}
            if(step==3){double p=progress(t,3100,4700);pointer(350-150*p,235,true);if(t>=4900){release();step=4;}}
        }else{
            if(t>=900&&step==0){click("Edit copy");step=1;}
            if(t>=1500&&step==1){press(0,350,235);step=2;}
            if(step==2){double p=progress(t,1500,3300);pointer(350+570*p,235+295*p,true);if(t>=3550){release();step=3;}}
            if(t>=4100&&step==3){((EditBox)get(screen,"presetField")).setValue("Weekend festival revised");pointer(960,662,false);step=4;}
        }
    }
    @net.neoforged.bus.api.SubscribeEvent public static void tick(net.neoforged.neoforge.client.event.ClientTickEvent.Post event)throws Exception{
        var mc=Minecraft.getInstance();if(scene!=-1||mc.getOverlay()!=null||!(mc.screen instanceof net.minecraft.client.gui.screens.TitleScreen))return;
        Files.createDirectories(OUT);MachineScreen.sender=r->{};scene=0;prepare();
    }
    @net.neoforged.bus.api.SubscribeEvent public static void paint(net.neoforged.neoforge.client.event.ScreenEvent.Render.Pre event)throws Exception{
        if(scene<0||scene>=STILLS.length+CLIPS.length||event.getScreen()!=screen)return;
        if(scene>=STILLS.length)script(System.currentTimeMillis()-start);
        event.setCanceled(true);var g=event.getGuiGraphics();screen.render(g,(int)x(mouseX),(int)y(mouseY),0);
        if(scene>=STILLS.length&&mouseX>20){
            int px=(int)x(mouseX),py=(int)y(mouseY),color=held==1?0xffeed199:0xff91e4d4;
            g.pose().pushPose();g.pose().translate(0,0,900);g.fill(px-2,py,px+3,py+1,color);g.fill(px,py-2,px+1,py+3,color);
            if(held>=0)g.drawString(Minecraft.getInstance().font,held==0?"L":"R",px+5,py+4,color,false);g.flush();g.pose().popPose();
        }
    }
    @net.neoforged.bus.api.SubscribeEvent public static void frame(net.neoforged.neoforge.client.event.RenderFrameEvent.Post event)throws Exception{
        if(scene<0||scene>=STILLS.length+CLIPS.length)return;long now=System.currentTimeMillis(),elapsed=now-start;
        if(elapsed<650||now-lastFrame<95)return;lastFrame=now;var mc=Minecraft.getInstance();
        if(scene<STILLS.length){try(var image=net.minecraft.client.Screenshot.takeScreenshot(mc.getMainRenderTarget())){image.writeToFile(OUT.resolve(STILLS[scene]+".png"));}scene++;prepare();return;}
        int clip=scene-STILLS.length;Path folder=OUT.resolve(CLIPS[clip]);Files.createDirectories(folder);
        try(var image=net.minecraft.client.Screenshot.takeScreenshot(mc.getMainRenderTarget())){image.writeToFile(folder.resolve(String.format("%04d.png",frame++)));}
        long length=clip==0?4100:clip==1?5600:5000;
        if(elapsed>=length){scene++;if(scene==STILLS.length+CLIPS.length){Files.writeString(OUT.resolve("capture.txt"),"PASS: actual 4.2.6 schedule UI captured with demonstration data. Nine stills and three gesture/editing clips. No live schedules published. L/R cursor markers identify the held mouse button.\n");mc.stop();}else prepare();}
    }
}
