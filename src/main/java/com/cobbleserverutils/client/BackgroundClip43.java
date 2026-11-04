package com.cobbleserverutils.client;
import org.joml.Vector3f;

/** Minecraft's scissor accepts GUI coordinates, not the current pose's local coordinates. */
public final class BackgroundClip43 {
    private BackgroundClip43() {}
    public static void begin(net.minecraft.client.gui.GuiGraphics graphics,int x,int y,int width,int height){
        var matrix=graphics.pose().last().pose();
        int[] bounds=EditorBounds43.clip(matrix,x,y,width,height);graphics.enableScissor(bounds[0],bounds[1],bounds[2],bounds[3]);
    }
}
