package com.cobbleserverutils.platform.client.rendering.v1;
import net.minecraft.client.gui.GuiGraphics;import net.minecraft.client.DeltaTracker;import com.cobbleserverutils.platform.event.Event;
public interface HudRenderCallback{Event<HudRenderCallback> EVENT=new Event<>(HudRenderCallback.class);void onHudRender(GuiGraphics graphics,DeltaTracker tick);}
