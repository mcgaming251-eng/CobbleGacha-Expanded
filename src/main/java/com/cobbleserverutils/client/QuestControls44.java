package com.cobbleserverutils.client;
import com.cobbleserverutils.quest.QuestEditorLayout11;
/** Preserve the shared hit boxes while fitting text around quest-card icons. */
public final class QuestControls44 {
    private QuestControls44(){}
    public static void draw(net.minecraft.client.gui.GuiGraphics g,QuestEditorLayout11.Control c,String label,boolean blocked){
        EditorSkin43.widget(g,c.x(),c.y(),c.w(),c.h(),label,c.color(),c.enabled()&&!blocked,
            c.contains(MenuEffects.editorMouseX(),MenuEffects.editorMouseY()));
        if(c.id().startsWith("ROW:"))EditorBounds44.textRegion(c.x()+30,c.y()+4,c.w()-82,c.h()-8);
        else if(c.id().startsWith("PICK:"))EditorBounds44.textRegion(c.x()+10,c.y()+4,c.w()-20,c.h()-8);
    }
}
