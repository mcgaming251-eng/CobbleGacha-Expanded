package com.cobbleserverutils.client;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.*;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.resources.ResourceLocation;

final class PouchRenderer {
    private static final FoilPouch POUCH = new FoilPouch();
    /** Worn until the server's answer says which pack this is. */
    private static final ResourceLocation SEALED = ResourceLocation.fromNamespaceAndPath("cobbleserverutils","textures/gui/celestial31/pop_pouch_4.png");
    /** print is the texture of the printed wrapper, or 0 for the sealed one. */
    static void draw(GuiGraphics g,int print,double x,double y,double w,double h,double angle,double alpha,double t,boolean still){
        if(alpha<=0)return;
        g.flush();
        var pose=g.pose();
        pose.pushPose();
        try {
            pose.translate(x,y,0);
            pose.mulPose(com.mojang.math.Axis.ZP.rotation((float)angle));
            pose.scale((float)(w/100),(float)(h/139.58333),1);
            POUCH.project(t,still);
            RenderSystem.enableBlend();
            RenderSystem.defaultBlendFunc();
            RenderSystem.disableCull();
            if(print==0)RenderSystem.setShaderTexture(0,SEALED);else RenderSystem.setShaderTexture(0,print);
            var matrix=pose.last().pose();
            for(int pass=t>2.76 && !still ? -1:0;pass<2;pass++){
                if(pass==0)RenderSystem.setShader(GameRenderer::getPositionTexColorShader);
                else RenderSystem.setShader(GameRenderer::getPositionColorShader);
                var buffer=Tesselator.getInstance().begin(VertexFormat.Mode.TRIANGLES,
                    pass==0?DefaultVertexFormat.POSITION_TEX_COLOR:DefaultVertexFormat.POSITION_COLOR);
                for(int f=0;f<POUCH.triangles.length;f+=3){
                    if(pass<0 ? !POUCH.inner(f) : !POUCH.visible(f))continue;
                    for(int j=0;j<3;j++){
                        var p=POUCH.points[POUCH.triangles[f+j]];
                        var vertex=buffer.addVertex(matrix,p.sx,p.sy,0);
                        if(pass==0)vertex.setUv(p.u,p.v).setColor(p.light,p.light,p.light,(int)(255*alpha));
                        else if(pass<0)vertex.setColor(21,19,48,(int)(alpha*255));
                        else vertex.setColor(255,255,255,(int)(p.shine*alpha));
                    }
                }
                MeshData mesh=buffer.build();
                if(mesh!=null)BufferUploader.drawWithShader(mesh);
            }
        } finally {
            RenderSystem.enableCull();
            RenderSystem.defaultBlendFunc();
            RenderSystem.disableBlend();
            pose.popPose();
        }
    }
}

