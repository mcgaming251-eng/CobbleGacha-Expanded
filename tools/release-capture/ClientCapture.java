package releasecapture;

import net.minecraft.client.Minecraft;
import java.nio.file.*;

/** Capture the actual game framebuffer: no Windows chrome, desktop cursor or capture overlay. */
@net.neoforged.fml.common.EventBusSubscriber(modid="cgshowcase",value=net.neoforged.api.distmarker.Dist.CLIENT)
public final class ClientCapture {
    private static final Path ROOT=Path.of("../output/release40-raw");
    private static final String[] SCENES={"hero","gacha","gacha_play","claw","claw_play","prizes","service","supply","payment","payments","pokemon","templates","manager","rates","prices","board","recipe","dye","setup","pin"};
    private static final int[] DURATIONS={7000,1800,6900,1800,6900,6500,4500,4500,3500,3500,4500,3500,4500,4500,4500,4500,4500,4500,4500,3500};
    private static int scene=-1,frame;
    private static long readyAt,start,lastFrame;
    private static boolean adjusted,still,done,localAction;
    private static final java.util.concurrent.ExecutorService IO=java.util.concurrent.Executors.newSingleThreadExecutor(r->{var t=new Thread(r,"Showcase image writer");t.setDaemon(true);return t;});
    private static void field(Object target,String name,Object value)throws Exception{var f=target.getClass().getDeclaredField(name);f.setAccessible(true);f.set(target,value);}
    private static Object field(Object target,String name)throws Exception{var f=target.getClass().getDeclaredField(name);f.setAccessible(true);return f.get(target);}
    private static void rebuild(Object target)throws Exception{var method=target.getClass().getDeclaredMethod("init");method.setAccessible(true);method.invoke(target);}
    @net.neoforged.bus.api.SubscribeEvent public static void tick(net.neoforged.neoforge.client.event.ClientTickEvent.Post event){
        var mc=Minecraft.getInstance();if(done||mc.player==null||mc.level==null||mc.getConnection()==null)return;long now=System.currentTimeMillis();
        if(!adjusted){adjusted=true;mc.options.guiScale().set(2);mc.options.fov().set(60);mc.options.pauseOnLostFocus=false;mc.options.framerateLimit().set(60);mc.options.hideGui=true;mc.resizeDisplay();readyAt=now+7000;return;}
        if(now<readyAt)return;
        if(scene<0||now-start>DURATIONS[scene]){
            scene++;if(scene>=SCENES.length){done=true;IO.submit(()->{try{Files.writeString(ROOT.resolve("COMPLETE.txt"),"Captured actual 4.0 game scenes with demo data.\n");}catch(Exception e){e.printStackTrace();}});return;}
            mc.setScreen(null);frame=0;still=false;localAction=false;start=now;lastFrame=0;
            mc.options.hideGui=!java.util.Set.of("board","recipe","dye").contains(SCENES[scene]);
            mc.getConnection().sendCommand("cgshowcase "+SCENES[scene]);
            try{Files.createDirectories(ROOT.resolve(SCENES[scene]));}catch(Exception e){e.printStackTrace();}return;
        }
        try{
            if(now-start>700&&!localAction){
                if(SCENES[scene].equals("prices")&&mc.screen instanceof com.cobbleserverutils.machine.client.MachineBannerScreen){field(mc.screen,"prices",true);rebuild(mc.screen);localAction=true;}
                if(SCENES[scene].equals("supply")&&mc.screen instanceof com.cobbleserverutils.machine.client.MachineScreen){var view=(com.cobbleserverutils.machine.MachineWire.View)field(mc.screen,"view");var row=view.rows.getFirst();field(mc.screen,"selected",row);field(mc.screen,"local","SUPPLY");field(mc.screen,"supplyUnlimited",false);field(mc.screen,"supplyCount","30");field(mc.screen,"supplyCycle","DAILY");rebuild(mc.screen);localAction=true;}
            }
            if(SCENES[scene].equals("prizes")&&now-start>3300&&mc.screen instanceof com.cobbleserverutils.machine.client.MachinePrizesScreen){field(mc.screen,"scroll",Math.min(180d,(now-start-3300)*.08));}
        }catch(Exception e){e.printStackTrace();localAction=true;}
    }
    @net.neoforged.bus.api.SubscribeEvent public static void render(net.neoforged.neoforge.client.event.RenderFrameEvent.Post event){
        var mc=Minecraft.getInstance();if(done||scene<0||mc.level==null||mc.player==null)return;long now=System.currentTimeMillis();if(now-start<550||now-lastFrame<100)return;lastFrame=now;
        try{
            final var image=net.minecraft.client.Screenshot.takeScreenshot(mc.getMainRenderTarget());final Path target=ROOT.resolve(SCENES[scene]).resolve(String.format("%05d.png",frame++));boolean snapshot=!still&&now-start>1800;if(snapshot)still=true;final Path shot=snapshot?ROOT.resolve(SCENES[scene]+".png"):null;
            IO.submit(()->{try{image.writeToFile(target);if(shot!=null)Files.copy(target,shot,StandardCopyOption.REPLACE_EXISTING);}catch(Exception e){e.printStackTrace();}finally{image.close();}});
        }catch(Exception e){e.printStackTrace();}
    }
}
