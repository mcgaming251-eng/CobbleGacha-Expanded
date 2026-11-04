package com.cobbleserverutils.client;
import org.joml.Matrix4f;
import org.joml.Vector3f;

public final class EditorBounds44 {
    private static int left,top,right,bottom;
    private static int textLeft,textTop,textRight,textBottom;
    private EditorBounds44() {}
    public static void remember(int x,int y,int width,int height){left=x;top=y;right=x+width;bottom=y+height;textBottom=0;}
    public static void textRegion(int x,int y,int width,int height){textLeft=x;textTop=y;textRight=x+width;textBottom=y+height;}
    public static String fit(net.minecraft.client.gui.Font font,String label,int x,int y){
        if(x>=textLeft&&x<textRight&&y>=textTop&&y<textBottom)return font.plainSubstrByWidth(label,Math.max(1,textRight-x));
        return x>=left&&x<right&&y>=top&&y<bottom?font.plainSubstrByWidth(label,Math.max(1,right-x-8)):label;
    }
    public static int[] clip(Matrix4f matrix,int x,int y,int width,int height){
        var first=matrix.transformPosition(new Vector3f(x,y,0));var last=matrix.transformPosition(new Vector3f(x+width,y+height,0));
        return new int[]{(int)Math.floor(Math.min(first.x,last.x)),(int)Math.floor(Math.min(first.y,last.y)),(int)Math.ceil(Math.max(first.x,last.x)),(int)Math.ceil(Math.max(first.y,last.y))};
    }
}
