package hotfixui;

import com.cobbleserverutils.machine.*;
import com.cobbleserverutils.machine.client.MachineRenderer;
import com.mojang.blaze3d.vertex.*;
import com.mojang.math.Axis;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.renderer.*;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import java.nio.file.*;
import java.util.*;

/** Disposable client harness: compare the old and optimized vertex streams and CPU submission. */
@net.neoforged.fml.common.EventBusSubscriber(modid="hotfixui",value=net.neoforged.api.distmarker.Dist.CLIENT)
public final class PerfProbe {
    private static final Path OUT=Path.of("../output/machine-opt426");
    private static final BaselineMachineRenderer OLD=new BaselineMachineRenderer(null);
    private static final MachineRenderer NEW=new MachineRenderer(null);
    private static int stage=-1;private static long at;private static volatile double sink;
    private static final String[] SCENES={"classic","neon","claw_neon","claw_rose"};
    private static java.lang.reflect.Field field(String name)throws Exception{var f=MachineEntity.class.getDeclaredField(name);f.setAccessible(true);return f;}
    private static MachineEntity entity(String model)throws Exception{
        var variant=Arrays.stream(MachineVariants.ALL).filter(v->v.model().equals(model)).findFirst().orElseThrow();
        var block=BuiltInRegistries.BLOCK.get(ResourceLocation.fromNamespaceAndPath("cobbleserverutils",variant.id()));
        if(!(block instanceof MachineBlock))throw new AssertionError("Missing registered machine "+model);
        return new MachineEntity(BlockPos.ZERO,block.defaultBlockState());
    }
    private static void state(MachineEntity entity,int pick,float seconds)throws Exception{field("animationPick").setInt(entity,pick);field("openingTick").setLong(entity,seconds<0?Long.MIN_VALUE:-(long)(seconds*20));}
    private static final class Trace implements MultiBufferSource,VertexConsumer {
        float[] values=new float[200_000];int vertices,index;
        public VertexConsumer getBuffer(RenderType type){return this;}
        public VertexConsumer addVertex(float x,float y,float z){index=vertices++*14;if(index+14>values.length)values=Arrays.copyOf(values,values.length*2);values[index]=x;values[index+1]=y;values[index+2]=z;return this;}
        public VertexConsumer setColor(int r,int g,int b,int a){values[index+3]=r;values[index+4]=g;values[index+5]=b;values[index+6]=a;return this;}
        public VertexConsumer setUv(float u,float v){values[index+7]=u;values[index+8]=v;return this;}
        public VertexConsumer setUv1(int u,int v){values[index+9]=(u&65535)|(v<<16);return this;}
        public VertexConsumer setUv2(int u,int v){values[index+10]=(u&65535)|(v<<16);return this;}
        public VertexConsumer setNormal(float x,float y,float z){values[index+11]=x;values[index+12]=y;values[index+13]=z;return this;}
    }
    private static final class Counter implements MultiBufferSource,VertexConsumer {
        double sum;
        public VertexConsumer getBuffer(RenderType t){return this;}
        public VertexConsumer addVertex(float x,float y,float z){sum+=x+y+z;return this;}
        public VertexConsumer setColor(int r,int g,int b,int a){sum+=r+g+b+a;return this;}
        public VertexConsumer setUv(float u,float v){sum+=u+v;return this;}
        public VertexConsumer setUv1(int u,int v){sum+=u+v;return this;}
        public VertexConsumer setUv2(int u,int v){sum+=u+v;return this;}
        public VertexConsumer setNormal(float x,float y,float z){sum+=x+y+z;return this;}
    }
    private static PoseStack pose(){var p=new PoseStack();p.translate(.33,.72,-.2);p.mulPose(Axis.YP.rotationDegrees(37));p.scale(1.1f,.9f,1.05f);return p;}
    private static void verify()throws Exception{
        int checks=0;long vertices=0;float maximum=0;
        for(var variant:MachineVariants.ALL)for(int pick:new int[]{0,3,6})for(float time:new float[]{-1,0,.65f,2.3f,4.7f,5.9f}){
            var entity=entity(variant.model());state(entity,pick,time);var a=new Trace();var b=new Trace();
            OLD.render(entity,0,pose(),a,LightTexture.FULL_BRIGHT,0);NEW.render(entity,0,pose(),b,LightTexture.FULL_BRIGHT,0);
            if(a.vertices!=b.vertices)throw new AssertionError("Vertex count changed: "+variant.id());
            for(int i=0;i<a.vertices*14;i++){
                float delta=Math.abs(a.values[i]-b.values[i]);maximum=Math.max(maximum,delta);
                if(delta>.00001f)throw new AssertionError("Vertex attribute changed: "+variant.id()+" pick "+pick+" time "+time+" attribute "+(i%14)+": "+a.values[i]+" vs "+b.values[i]);
            }checks++;vertices+=a.vertices;
        }
        Files.writeString(OUT.resolve("equivalence.txt"),"PASS: "+checks+" complete render stream comparisons across all 20 variants, three picks and six animation states.\nCompared "+vertices+" vertices with all positions, colours, UVs, lighting, overlay and normals. Maximum attribute difference: "+maximum+".\n");
    }
    private static long bytes(){var bean=java.lang.management.ManagementFactory.getThreadMXBean();return bean instanceof com.sun.management.ThreadMXBean memory?memory.getThreadAllocatedBytes(Thread.currentThread().threadId()):0;}
    private static double[] measure(BlockEntityRenderer<MachineEntity> renderer,MachineEntity e,boolean active,int count)throws Exception{
        var poses=new PoseStack();poses.translate(.33,.72,-.2);poses.mulPose(Axis.YP.rotationDegrees(37));var animation=field("openingTick");
        try(var memory=new ByteBufferBuilder(4*1024*1024)){
            long address=memory.reserve(4*1024*1024-1);org.lwjgl.system.MemoryUtil.memSet(address,0,4*1024*1024-1);memory.clear();
            long allocated=bytes(),start=System.nanoTime();long total=0;
            for(int batch=0;batch<count;batch+=8){
                memory.clear();var builder=new BufferBuilder(memory,VertexFormat.Mode.QUADS,DefaultVertexFormat.NEW_ENTITY);MultiBufferSource output=type->builder;
                for(int i=batch;i<Math.min(count,batch+8);i++){animation.setLong(e,active?-(i%119):Long.MIN_VALUE);renderer.render(e,0,poses,output,LightTexture.FULL_BRIGHT,0);}
                try(var mesh=builder.buildOrThrow()){total+=mesh.drawState().vertexCount();}
            }
            long elapsed=System.nanoTime()-start;allocated=bytes()-allocated;sink=total;
            return new double[]{elapsed/1000.0/count,allocated/(double)count};
        }
    }
    private static void benchmark()throws Exception{
        StringBuilder report=new StringBuilder("variant,state,baseline_us,optimized_us,cpu_reduction_percent,baseline_bytes,optimized_bytes\n");
        for(String model:SCENES)for(boolean active:new boolean[]{false,true}){
            var e=entity(model);state(e,6,active?1:-1);measure(OLD,e,active,120);measure(NEW,e,active,120);
            double[][] old=new double[5][],optimized=new double[5][];
            for(int trial=0;trial<5;trial++){if(trial%2==0){old[trial]=measure(OLD,e,active,120);optimized[trial]=measure(NEW,e,active,120);}else{optimized[trial]=measure(NEW,e,active,120);old[trial]=measure(OLD,e,active,120);}}
            Arrays.sort(old,Comparator.comparingDouble(a->a[0]));Arrays.sort(optimized,Comparator.comparingDouble(a->a[0]));var a=old[2];var b=optimized[2];
            report.append(String.format(Locale.ROOT,"%s,%s,%.3f,%.3f,%.1f,%.0f,%.0f%n",model,active?"advancing-animation":"shared-idle-frame",a[0],b[0],100*(1-b[0]/a[0]),a[1],b[1]));
        }
        Files.writeString(OUT.resolve("cpu-benchmark.csv"),report);
    }
    private static final class Preview extends Screen {
        final boolean optimized;final MachineEntity entity;
        Preview(String model,boolean optimized)throws Exception{super(Component.literal("Machine visual parity"));this.optimized=optimized;entity=entity(model);state(entity,3,model.startsWith("claw")?3.2f:4.7f);}
        @Override public void render(GuiGraphics g,int mx,int my,float dt){
            g.fill(0,0,width,height,0xff10202d);
            g.pose().pushPose();g.pose().translate(width/2f,height*.67f,300);g.pose().scale(48,-48,48);g.pose().mulPose(Axis.XP.rotationDegrees(15));g.pose().mulPose(Axis.YP.rotationDegrees(212));g.pose().translate(-1,-.75,-1);
            com.mojang.blaze3d.platform.Lighting.setupForEntityInInventory();
            (optimized?NEW:OLD).render(entity,0,g.pose(),g.bufferSource(),LightTexture.FULL_BRIGHT,0);g.flush();g.pose().popPose();
            com.mojang.blaze3d.platform.Lighting.setupFor3DItems();
        }
        @Override public boolean isPauseScreen(){return false;}
        @Override public void renderBackground(GuiGraphics g,int x,int y,float dt){}
    }
    @net.neoforged.bus.api.SubscribeEvent public static void tick(net.neoforged.neoforge.client.event.ClientTickEvent.Post event)throws Exception{
        var mc=Minecraft.getInstance();if(stage!=-1||mc.getOverlay()!=null||!(mc.screen instanceof net.minecraft.client.gui.screens.TitleScreen))return;
        Files.createDirectories(OUT);Files.deleteIfExists(OUT.resolve("failure.txt"));Files.deleteIfExists(OUT.resolve("result.txt"));
        try{verify();benchmark();stage=0;mc.setScreen(new Preview(SCENES[0],false));at=System.currentTimeMillis();}
        catch(Throwable error){Files.writeString(OUT.resolve("failure.txt"),error.toString());error.printStackTrace();stage=99;mc.stop();}
    }
    @net.neoforged.bus.api.SubscribeEvent public static void capture(net.neoforged.neoforge.client.event.RenderFrameEvent.Post event)throws Exception{
        if(stage<0||stage>=SCENES.length*2||System.currentTimeMillis()-at<700)return;
        var mc=Minecraft.getInstance();String name=SCENES[stage/2]+(stage%2==0?"-baseline":"-optimized");
        try(var image=net.minecraft.client.Screenshot.takeScreenshot(mc.getMainRenderTarget())){image.writeToFile(OUT.resolve(name+".png"));}
        stage++;if(stage==SCENES.length*2){Files.writeString(OUT.resolve("result.txt"),"PASS: full render streams, CPU submission benchmark and four matched visual captures completed.\n");mc.stop();}
        else{mc.setScreen(new Preview(SCENES[stage/2],stage%2!=0));at=System.currentTimeMillis();}
    }
}
