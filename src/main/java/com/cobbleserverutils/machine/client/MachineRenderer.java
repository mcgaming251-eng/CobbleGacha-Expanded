package com.cobbleserverutils.machine.client;

import com.cobbleserverutils.machine.*;
import com.mojang.blaze3d.vertex.*;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.*;
import net.minecraft.client.renderer.blockentity.*;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import org.joml.Matrix4f;

public final class MachineRenderer implements BlockEntityRenderer<MachineEntity> {
    private static final class Mesh {
        final MachineModel model;final PoseStack.Pose[] poses;
        Mesh(String id){model=new MachineModel(id);poses=new PoseStack.Pose[model.groups.length];}
    }
    private record Skin(Mesh mesh,RenderType[] passes) {}
    private record Label(String text,float left) {}
    private final java.util.Map<String,Mesh> models=new java.util.HashMap<>();
    private final java.util.Map<net.minecraft.world.level.block.Block,Skin> skins=new java.util.IdentityHashMap<>();
    private final org.joml.Vector3f normal=new org.joml.Vector3f(),position=new org.joml.Vector3f();
    private final java.util.Map<String,Label> labels=new java.util.LinkedHashMap<>(64,.75f,true){
        @Override protected boolean removeEldestEntry(java.util.Map.Entry<String,Label> e){return size()>512;}
    };
    private java.lang.ref.WeakReference<net.minecraft.world.level.Level> iconLevel=new java.lang.ref.WeakReference<>(null);
    private final java.util.Map<String,net.minecraft.world.item.ItemStack> displayIcons=new java.util.LinkedHashMap<>(64,.75f,true) {
        @Override protected boolean removeEldestEntry(java.util.Map.Entry<String,net.minecraft.world.item.ItemStack> entry){return size()>512;}
    };
    public MachineRenderer(BlockEntityRendererProvider.Context context) {}
    @Override public void render(MachineEntity entity, float partialTick, PoseStack poses, MultiBufferSource buffers, int light, int overlay) {
        Skin skin=skins.computeIfAbsent(entity.getBlockState().getBlock(),block->{
            String id=BuiltInRegistries.BLOCK.getKey(block).getPath();var variant=MachineVariants.find(id);
            Mesh mesh=models.computeIfAbsent(variant.model(),Mesh::new);
            var texture=ResourceLocation.fromNamespaceAndPath("cobbleserverutils","textures/block/"+id+".png");
            var lcd=ResourceLocation.fromNamespaceAndPath("cobbleserverutils","textures/block/lcd_"+variant.model()+".png");
            return new Skin(mesh,new RenderType[]{RenderType.entityCutoutNoCull(texture),RenderType.entityTranslucent(texture),RenderType.entityTranslucentEmissive(texture),RenderType.entityTranslucentEmissive(lcd)});
        });
        Mesh mesh=skin.mesh;MachineModel model=mesh.model;
        double tick=entity.getLevel()==null?0:entity.getLevel().getGameTime()+partialTick;
        float opening=entity.opening(tick);int pick=Math.clamp(entity.animationPick(),0,6);
        Matrix4f[] matrices=model.animate(opening>=0,opening>=0?opening:(float)((tick%240)/20),pick);
        float lcdOffset=(1f-(float)((tick%240)/240.0))*.5f;
        boolean celebration=opening>=4.0f&&opening<5.4f;
        java.util.Arrays.fill(mesh.poses,null);
        poses.pushPose();poses.translate(1,0,1);
        poses.mulPose(Axis.YP.rotationDegrees(180-entity.getBlockState().getValue(MachineBlock.FACING).toYRot()));
        for(int pass=0;pass<model.passes.length;pass++){
            if(model.passes[pass].length==0)continue;
            VertexConsumer vertices=buffers.getBuffer(skin.passes[pass]);
            for(var draw:model.passes[pass]){
                var cube=draw.source();int group=cube.group();
                PoseStack.Pose pose=mesh.poses[group];
                if(pose==null){poses.pushPose();poses.mulPose(matrices[group]);pose=poses.last().copy();poses.popPose();mesh.poses[group]=pose;}
                int packedLight=cube.emissive()?LightTexture.FULL_BRIGHT:light,glow=255;
                if(cube.emissive()&&pass!=3){
                    double wave=.5+.5*Math.sin((opening>=0?opening*8:tick*.10)-draw.phase()*.85);
                    glow=celebration?(int)(220+35*wave):(int)((opening>=0?110:205)+(opening>=0?145:50)*wave);
                }
                for(var prepared:draw.faces()){
                    var face=prepared.source();float[] xyz=face.vertices(),uv=prepared.choices()==null?prepared.uv():prepared.choices()[pick],n=face.normal();
                    // A quad shares one normal. Preserve PoseStack's exact normal handling, once per face.
                    pose.transformNormal(n[0],n[1],n[2],normal);
                    float nx=normal.x,ny=normal.y,nz=normal.z;
                    int color=0xff000000|(glow<<16)|(glow<<8)|glow;
                    float offset=face.lcd()?lcdOffset:0;
                    for(int i=0;i<4;i++){
                        pose.pose().transformPosition(xyz[i*3],xyz[i*3+1],xyz[i*3+2],position);
                        // BufferBuilder writes a complete entity vertex through its bulk fast path.
                        vertices.addVertex(position.x,position.y,position.z,color,uv[i*2]+offset,uv[i*2+1],overlay,packedLight,nx,ny,nz);
                    }
                }
            }
        }
        renderPrizes(entity,poses,buffers,overlay,tick);
        poses.popPose();
    }
    private void renderPrizes(MachineEntity entity,PoseStack poses,MultiBufferSource buffers,int overlay,double tick) {
        if(entity.display.isEmpty() || entity.getLevel()==null)return;
        var mc=net.minecraft.client.Minecraft.getInstance();
        if(iconLevel.get()!=entity.getLevel()){displayIcons.clear();iconLevel=new java.lang.ref.WeakReference<>(entity.getLevel());}
        var board=buffers.getBuffer(RenderType.debugQuads());
        var pose=poses.last();
        board.addVertex(pose,-.68f,1.43f,.70f).setColor(10,21,35,255);
        board.addVertex(pose,-.68f,2.24f,.70f).setColor(10,21,35,255);
        board.addVertex(pose,.68f,2.24f,.70f).setColor(10,21,35,255);
        board.addVertex(pose,.68f,1.43f,.70f).setColor(10,21,35,255);
        int offset=((int)(tick/100)*9)%entity.display.size();
        for(int i=0;i<Math.min(9,entity.display.size());i++){
            var row=entity.display.get((offset+i)%entity.display.size());
            double x=.43-(i%3)*.43,y=2.10-(i/3)*.25;
            poses.pushPose();poses.translate(x,y,.67);poses.mulPose(Axis.YP.rotationDegrees(180));poses.scale(.22f,.22f,.035f);
            try {var stack=displayIcons.computeIfAbsent(row.icon,data->com.cobbleserverutils.machine.MachineService.stack(data,entity.getLevel().registryAccess()));mc.getItemRenderer().renderStatic(stack,net.minecraft.world.item.ItemDisplayContext.FIXED,LightTexture.FULL_BRIGHT,overlay,poses,buffers,entity.getLevel(),i);}catch(Exception ignored){}
            poses.popPose();
            poses.pushPose();poses.translate(x,y-.10,.65);poses.scale(-.004f,-.004f,.004f);
            Label label=labels.computeIfAbsent(row.label,text->{String name=mc.font.plainSubstrByWidth(text,92);return new Label(name,-mc.font.width(name)/2f);});
            mc.font.drawInBatch(label.text,label.left,0,0xffd9edf1,false,poses.last().pose(),buffers,net.minecraft.client.gui.Font.DisplayMode.NORMAL,0,LightTexture.FULL_BRIGHT);
            poses.popPose();
        }
    }
    // Geometry extends beyond the anchor cell; clipping must use the whole cabinet.
    @Override public boolean shouldRenderOffScreen(MachineEntity entity) { return true; }
    @Override public int getViewDistance() { return 48; }
}
