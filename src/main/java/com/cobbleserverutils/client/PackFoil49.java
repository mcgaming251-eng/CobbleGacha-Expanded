package com.cobbleserverutils.client;
import net.minecraft.*;import com.mojang.blaze3d.systems.RenderSystem;import org.joml.Quaternionf;
/** UV-cropped wrapper halves: same material, physical split instead of a second wrapper. */
public final class PackFoil49 {
 public static void half(net.minecraft.client.gui.GuiGraphics g,String name,double cx,double cy,double w,double h,double alpha,double angle,boolean right){if(alpha<=0)return;
  g.flush();var p=g.pose();p.pushPose();try{p.translate(cx,cy,0);p.mulPose(new Quaternionf().rotationZ((float)angle));p.scale((float)(w/192),(float)(h/516),1);p.translate(-96,-258,0);
   RenderSystem.enableBlend();RenderSystem.defaultBlendFunc();RenderSystem.setShaderColor(1,1,1,(float)alpha);
   g.blit(net.minecraft.resources.ResourceLocation.fromNamespaceAndPath("cobbleserverutils","textures/gui/celestial31/"+name+".png"),0,0,right?192:0,0,192,516,384,516);g.flush();
  }finally{RenderSystem.setShaderColor(1,1,1,1);RenderSystem.disableBlend();p.popPose();}
 }
}
