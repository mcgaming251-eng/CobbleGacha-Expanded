package com.cobbleserverutils.quest;

import com.cobbleserverutils.client.UiStyle36;
import java.lang.reflect.Method;
/** A stable design canvas for the modern player board, including its hit testing. */
public final class QuestViewport38 {
    public static final int WIDTH = 880;
    public static final int HEIGHT = 500;
    private static final Method DRAW = method("drawPlayerBoard", net.minecraft.client.gui.GuiGraphics.class, int.class, int.class, int.class, int.class);
    private static final Method CLICK = method("handlePlayerModalClick", double.class, double.class, int.class, int.class);

    private QuestViewport38() {}

    public record Layout(double scaleX, double scaleY) {
        public double logicalX(double screenX) { return screenX / scaleX; }
        public double logicalY(double screenY) { return screenY / scaleY; }
        public double screenX(double logicalX) { return logicalX * scaleX; }
        public double screenY(double logicalY) { return logicalY * scaleY; }
    }

    public static Layout layout(int screenWidth, int screenHeight) {
        return new Layout(Math.max(1, screenWidth) / (double) WIDTH,
                          Math.max(1, screenHeight) / (double) HEIGHT);
    }

    public static void render(net.minecraft.client.gui.GuiGraphics graphics, int width, int height, int mouseX, int mouseY) {
        if (!UiStyle36.modern()) {
            invokeDraw(graphics, width, height, mouseX, mouseY);
            return;
        }
        Layout layout = layout(width, height);
        graphics.pose().pushPose();
        try {
            graphics.pose().scale((float) layout.scaleX(), (float) layout.scaleY(), 1f);
            invokeDraw(graphics, WIDTH, HEIGHT,
                    (int) layout.logicalX(mouseX), (int) layout.logicalY(mouseY));
            graphics.flush();
        } finally {
            graphics.pose().popPose();
        }
    }

    public static boolean click(double mouseX, double mouseY, int width, int height) {
        if (!UiStyle36.modern()) return invokeClick(mouseX, mouseY, width, height);
        Layout layout = layout(width, height);
        return invokeClick(layout.logicalX(mouseX), layout.logicalY(mouseY), WIDTH, HEIGHT);
    }

    private static Method method(String name, Class<?>... parameters) {
        try {
            Method method = QuestClient67.class.getDeclaredMethod(name, parameters);
            method.setAccessible(true);
            return method;
        } catch (ReflectiveOperationException exception) {
            throw new IllegalStateException("Quest board method unavailable: " + name, exception);
        }
    }

    private static void invokeDraw(net.minecraft.client.gui.GuiGraphics graphics, int width, int height, int mouseX, int mouseY) {
        try {
            DRAW.invoke(null, graphics, width, height, mouseX, mouseY);
        } catch (ReflectiveOperationException exception) {
            throw new IllegalStateException("Quest board rendering failed", exception);
        }
    }

    private static boolean invokeClick(double mouseX, double mouseY, int width, int height) {
        try {
            return (boolean) CLICK.invoke(null, mouseX, mouseY, width, height);
        } catch (ReflectiveOperationException exception) {
            throw new IllegalStateException("Quest board click failed", exception);
        }
    }
}
