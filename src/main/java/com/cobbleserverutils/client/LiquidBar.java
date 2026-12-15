package com.cobbleserverutils.client;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.*;
import java.util.HashMap;
import java.util.Map;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.resources.ResourceLocation;
import org.joml.Matrix4f;

/**
 * GPT's liquid glass progress bar (asset-handoff/wish-progress-bar-liquid-glass).
 * Layers, back to front: translucent channel tint, animated liquid with a round leading edge and a lengthwise
 * tint, glass reflection, channel outline, then the metal housing. Everything inside the opening is clipped to
 * the capsule by drawing thin columns, so the art behind the bar shows through the glass.
 */
public final class LiquidBar {
 public enum Liquid {
  VIOLET("violet",0x6027bd,0xa14ce9,0xdea6ff,0xf9e2ff),
  GOLD("gold",0xa05217,0xe89a37,0xffdb83,0xfff4bf),
  CORAL("coral",0xa9304e,0xeb626b,0xffb09a,0xfff0d0),
  CYAN("cyan",0x195a9d,0x238ec3,0x83ebf3,0xdcfff7);
  final String id;final int depth,mid,surface,specular;
  Liquid(String id,int depth,int mid,int surface,int specular){this.id=id;this.depth=depth;this.mid=mid;this.surface=surface;this.specular=specular;}
 }

 private static final Map<String,ResourceLocation> TEX=new HashMap<>();
 private static final int FRAMES=32,FRAME_MS=65;
 private LiquidBar(){}

 private static ResourceLocation tex(String name){return TEX.computeIfAbsent(name,n->ResourceLocation.fromNamespaceAndPath("cobbleserverutils","textures/gui/frames/liquid/"+n+".png"));}

 /** Picks the palette closest to a UI colour: purple to violet, yellow/orange to gold, red/pink to coral, anything else cyan. */
 public static Liquid of(int rgb){
  float r=((rgb>>16)&255)/255f,g=((rgb>>8)&255)/255f,b=(rgb&255)/255f;
  float max=Math.max(r,Math.max(g,b)),min=Math.min(r,Math.min(g,b)),d=max-min;
  if(d<.12f)return Liquid.CYAN;
  float h=max==r?((g-b)/d+6)%6:max==g?(b-r)/d+2:(r-g)/d+4;h*=60;
  if(h>=250&&h<325)return Liquid.VIOLET;
  if(h>=28&&h<75)return Liquid.GOLD;
  if(h>=325||h<28)return Liquid.CORAL;
  return Liquid.CYAN;
 }

 public static void draw(GuiGraphics g,float x,float y,float w,float h,float progress,Liquid liquid){
  if(w<4||h<4)return;
  float p=Math.max(0,Math.min(1,progress));
  float left=Math.min(w/3f,h*.83f),top=h*.235f,iw=w-left*2,ih=h-top*2;
  if(iw<=0||ih<=0)return;
  float L=x+left,T=y+top,R=ih/2f;
  float step=Math.max(.25f,Math.min(.5f,ih/16f));
  Matrix4f m=g.pose().last().pose();
  g.flush();
  RenderSystem.enableBlend();RenderSystem.defaultBlendFunc();RenderSystem.setShaderColor(1,1,1,1);
  try{
   // 1. channel tint
   RenderSystem.setShader(GameRenderer::getPositionColorShader);
   BufferBuilder b=begin(DefaultVertexFormat.POSITION_COLOR);
   for(float cx=L;cx<L+iw;cx+=step){float x1=Math.min(cx+step,L+iw);float[] e=capsule(cx+(x1-cx)/2,L,T,iw,ih,R);if(e[1]>e[0])quad(b,m,cx,e[0],x1,e[1],0x590a172b);}
   end(b);
   // 2. liquid
   if(p>0){
    int frame=(int)((net.minecraft.Util.getMillis()/FRAME_MS)%FRAMES);
    float fill=iw*p,fx=L+fill,tile=Math.max(ih*7,24);boolean full=p>=.999f;
    float r=ih*.477f,neck=fx-r,cy=T+ih-r;
    float seam=uAt(neck,L,tile);
    float amount=.17f+.14f*p;
    RenderSystem.setShader(GameRenderer::getPositionTexColorShader);RenderSystem.setShaderTexture(0,tex("liquid-"+liquid.id));
    b=begin(DefaultVertexFormat.POSITION_TEX_COLOR);
    float vBase=frame*32f;
    for(float cx=L;cx<fx;cx+=step){
     float x1=Math.min(cx+step,fx),mid=(cx+x1)/2;
     float[] e=capsule(mid,L,T,iw,ih,R);
     boolean cap=!full&&mid>neck;
     if(cap){float dx=mid-neck;if(dx>=r)continue;float half=(float)Math.sqrt(r*r-dx*dx);e[0]=Math.max(e[0],cy-half);e[1]=Math.min(e[1],cy+half);}
     if(e[1]<=e[0])continue;
     float u0,u1;
     if(cap){u0=seam;u1=seam;}else{u0=uAt(cx,L,tile);u1=u0+(x1-cx)/tile*192f;if(u1>192f){u1=192f;}}
     float v0=(vBase+.5f+(e[0]-T)/ih*31f)/1024f,v1=(vBase+.5f+(e[1]-T)/ih*31f)/1024f;
     u0=Math.min(191.5f,Math.max(.5f,u0))/192f;u1=Math.min(191.5f,Math.max(.5f,u1))/192f;
     quadTex(b,m,cx,e[0],x1,e[1],u0,v0,u1,v1,0xffffffff);
     // lengthwise tint laid over the liquid only (approximates the reference's source-atop gradient)
     float t=fill<=0?0:(mid-L)/fill;int tint;float scale;
     if(t<.43f){float k=t/.43f;tint=lerp(liquid.depth,liquid.mid,k);scale=.83f+(.16f-.83f)*k;}
     else{float k=(t-.43f)/.57f;tint=lerp(liquid.mid,liquid.surface,k);scale=.16f+(1f-.16f)*k;}
     int a=Math.round(255*Math.min(1,amount*scale*2.2f));
     quadTex(b,m,cx,e[0],x1,e[1],u0,v0,u1,v1,(a<<24)|tint);
    }
    end(b);
    if(!full){
     RenderSystem.setShader(GameRenderer::getPositionColorShader);
     b=begin(DefaultVertexFormat.POSITION_COLOR);
     float lw=Math.max(.3f,ih*.045f),rr=Math.max(.01f,r-lw*.65f);int col=(122<<24)|liquid.specular;
     for(int deg=-90;deg<=90;deg+=6){double rad=Math.toRadians(deg);float px=(float)(neck+rr*Math.cos(rad)),py=(float)(cy+rr*Math.sin(rad));if(px>=L)quad(b,m,px-lw/2,py-lw/2,px+lw/2,py+lw/2,col);}
     end(b);
    }
   }
   // 3. glass reflection across the whole opening
   RenderSystem.setShader(GameRenderer::getPositionTexColorShader);RenderSystem.setShaderTexture(0,tex("glass-reflection"));
   b=begin(DefaultVertexFormat.POSITION_TEX_COLOR);quadTex(b,m,L,T,L+iw,T+ih,0,0,1,1,0xffffffff);end(b);
   // 4. channel outline
   RenderSystem.setShader(GameRenderer::getPositionColorShader);
   b=begin(DefaultVertexFormat.POSITION_COLOR);
   float lw=Math.max(.35f,h/45f);int oc=(102<<24)|0xbce5fe;
   quad(b,m,L+R,T,L+iw-R,T+lw,oc);quad(b,m,L+R,T+ih-lw,L+iw-R,T+ih,oc);
   for(int deg=90;deg<=270;deg+=10){double rad=Math.toRadians(deg);float cxl=L+R,cxr=L+iw-R,cyc=T+R,rr=R-lw/2;
    float px=(float)(cxl+rr*Math.cos(rad)),py=(float)(cyc+rr*Math.sin(rad));quad(b,m,px-lw/2,py-lw/2,px+lw/2,py+lw/2,oc);
    px=(float)(cxr-rr*Math.cos(rad));quad(b,m,px-lw/2,py-lw/2,px+lw/2,py+lw/2,oc);}
   end(b);
   // 5. metal housing, horizontal three-slice with proportional 62px ends
   RenderSystem.setShader(GameRenderer::getPositionTexColorShader);RenderSystem.setShaderTexture(0,tex("glass-reservoir"));
   b=begin(DefaultVertexFormat.POSITION_TEX_COLOR);
   float capW=Math.min(h*62f/40f,w/2f);
   quadTex(b,m,x,y,x+capW,y+h,0,0,62/256f,1,0xffffffff);
   if(w-capW*2>0)quadTex(b,m,x+capW,y,x+w-capW,y+h,62/256f,0,194/256f,1,0xffffffff);
   quadTex(b,m,x+w-capW,y,x+w,y+h,194/256f,0,1,1,0xffffffff);
   end(b);
  }finally{RenderSystem.setShaderColor(1,1,1,1);RenderSystem.disableBlend();}
 }

 private static float uAt(float px,float L,float tile){float u=((px-L)/tile)%1f;if(u<0)u+=1;return u*192f;}
 private static float[] capsule(float px,float L,float T,float iw,float ih,float R){
  float c;
  if(px<L+R)c=L+R-px;else if(px>L+iw-R)c=px-(L+iw-R);else return new float[]{T,T+ih};
  if(c>=R)return new float[]{0,0};
  float half=(float)Math.sqrt(R*R-c*c);return new float[]{T+R-half,T+R+half};
 }
 private static int lerp(int a,int b,float k){int out=0;for(int sh=16;sh>=0;sh-=8){int x=(a>>sh)&255,y=(b>>sh)&255;out|=Math.round(x+(y-x)*k)<<sh;}return out;}
 private static BufferBuilder begin(VertexFormat format){return Tesselator.getInstance().begin(VertexFormat.Mode.QUADS,format);}
 private static void end(BufferBuilder b){MeshData data=b.build();if(data!=null)BufferUploader.drawWithShader(data);}
 private static void quad(BufferBuilder b,Matrix4f m,float x0,float y0,float x1,float y1,int argb){
  b.addVertex(m,x0,y0,0).setColor(argb);b.addVertex(m,x0,y1,0).setColor(argb);b.addVertex(m,x1,y1,0).setColor(argb);b.addVertex(m,x1,y0,0).setColor(argb);
 }
 private static void quadTex(BufferBuilder b,Matrix4f m,float x0,float y0,float x1,float y1,float u0,float v0,float u1,float v1,int argb){
  b.addVertex(m,x0,y0,0).setUv(u0,v0).setColor(argb);b.addVertex(m,x0,y1,0).setUv(u0,v1).setColor(argb);
  b.addVertex(m,x1,y1,0).setUv(u1,v1).setColor(argb);b.addVertex(m,x1,y0,0).setUv(u1,v0).setColor(argb);
 }
}
