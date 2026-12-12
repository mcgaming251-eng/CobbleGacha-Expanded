package hotfixui;

import com.cobbleserverutils.machine.*;
import com.mojang.blaze3d.vertex.*;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.*;
import net.minecraft.client.renderer.blockentity.*;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import org.joml.Matrix4f;

public final class BaselineMachineRenderer implements BlockEntityRenderer<MachineEntity> {
    private final java.util.Map<String,BaselineMachineModel> models = new java.util.HashMap<>();
    private final java.util.Map<String,net.minecraft.world.item.ItemStack> displayIcons=new java.util.LinkedHashMap<>(64,.75f,true) {
        @Override protected boolean removeEldestEntry(java.util.Map.Entry<String,net.minecraft.world.item.ItemStack> entry){return size()>512;}
    };
    private static final java.util.Map<String,ResourceLocation> TEXTURES = new java.util.HashMap<>();
    public BaselineMachineRenderer(BlockEntityRendererProvider.Context context) {}
    @Override public void render(MachineEntity entity, float partialTick, PoseStack poses, MultiBufferSource buffers, int light, int overlay) {
        String id = BuiltInRegistries.BLOCK.getKey(entity.getBlockState().getBlock()).getPath();
        MachineVariants.Variant variant = MachineVariants.find(id);
        BaselineMachineModel model = models.computeIfAbsent(variant.model(), BaselineMachineModel::new);
        double tick = entity.getLevel() == null ? 0 : entity.getLevel().getGameTime() + partialTick;
        float opening = entity.opening(tick);
        Matrix4f[] matrices = model.animate(opening >= 0, opening >= 0 ? opening : (float) ((tick % 240) / 20), entity.animationPick());
        poses.pushPose();
        poses.translate(1, 0, 1);
        poses.mulPose(Axis.YP.rotationDegrees(180 - entity.getBlockState().getValue(MachineBlock.FACING).toYRot()));
        ResourceLocation texture = TEXTURES.computeIfAbsent(id, key -> ResourceLocation.fromNamespaceAndPath("cobbleserverutils", "textures/block/"+key+".png"));
        ResourceLocation lcdTexture = TEXTURES.computeIfAbsent("lcd_"+variant.model(), key -> ResourceLocation.fromNamespaceAndPath("cobbleserverutils", "textures/block/"+key+".png"));
        for (int pass = 0; pass < (model.hasLcd ? 4 : 3); pass++) {
            VertexConsumer vertices = buffers.getBuffer(pass == 0 ? RenderType.entityCutoutNoCull(texture) : pass == 1 ? RenderType.entityTranslucent(texture) : RenderType.entityTranslucentEmissive(pass == 3 ? lcdTexture : texture));
            int lampIndex = 0;
            for (BaselineMachineModel.Cube cube : model.cubes) {
                int phase = lampIndex++;
                if (pass != 3 && (cube.glass() ? 1 : cube.emissive() ? 2 : 0) != pass) continue;
                if (pass == 3 && !cube.emissive()) continue;
                poses.pushPose(); poses.mulPose(matrices[cube.group()]);
                PoseStack.Pose pose = poses.last();
                int packedLight = cube.emissive() ? LightTexture.FULL_BRIGHT : light;
                // Unshaded emissive pass makes lamps visibly bright even without shaders.
                // Active cycles run a travelling pulse, followed by a delivery celebration.
                double wave = .5 + .5 * Math.sin((opening >= 0 ? opening * 8 : tick * .10) - phase * .85);
                boolean celebration = opening >= 4.0f && opening < 5.4f;
                int glow = cube.emissive() ? (int)((opening >= 0 ? 110 : 205) + (opening >= 0 ? 145 : 50) * wave) : 255;
                if (cube.emissive() && celebration) glow = (int)(220 + 35 * wave);
                for (BaselineMachineModel.Face face : cube.faces()) {
                    if (face.lcd() != (pass == 3)) continue;
                    float[] xyz = face.vertices(), uv = face.uvChoices() == null ? face.uv() : face.uvChoices()[entity.animationPick()], n = face.normal();
                    for (int i = 0; i < 4; i++) {
                        // Reverse the sampling offset to move the image left-to-right, wrapping over two identical tiles.
                        float u = uv[i*2], v = uv[i*2+1];
                        if (face.lcd()) {
                            float left = Math.min(uv[0],uv[2]), right = Math.max(uv[0],uv[2]);
                            float top = Math.min(uv[1],uv[5]), bottom = Math.max(uv[1],uv[5]);
                            u = ((u-left)/(right-left) + 1f-(float)((tick%240)/240.0))*.5f;
                            v = (v-top)/(bottom-top);
                        }
                        vertices.addVertex(pose, xyz[i * 3], xyz[i * 3 + 1], xyz[i * 3 + 2]).setColor(face.lcd() ? 255 : glow, face.lcd() ? 255 : glow, face.lcd() ? 255 : glow, 255)
                            .setUv(u, v).setOverlay(overlay).setLight(packedLight).setNormal(pose, n[0], n[1], n[2]);
                    }
                }
                poses.popPose();
            }
        }
        renderPrizes(entity,poses,buffers,overlay,tick);
        poses.popPose();
    }
    private void renderPrizes(MachineEntity entity,PoseStack poses,MultiBufferSource buffers,int overlay,double tick) {
        if(entity.display.isEmpty() || entity.getLevel()==null)return;
        var mc=net.minecraft.client.Minecraft.getInstance();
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
            String name=mc.font.plainSubstrByWidth(row.label,92);
            mc.font.drawInBatch(name,-mc.font.width(name)/2f,0,0xffd9edf1,false,poses.last().pose(),buffers,net.minecraft.client.gui.Font.DisplayMode.NORMAL,0,LightTexture.FULL_BRIGHT);
            poses.popPose();
        }
    }
    // Geometry extends beyond the anchor cell; clipping must use the whole cabinet.
    @Override public boolean shouldRenderOffScreen(MachineEntity entity) { return true; }
    @Override public int getViewDistance() { return 48; }
}
