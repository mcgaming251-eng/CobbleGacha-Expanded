package com.cobbleserverutils.client;
import com.cobbleserverutils.quest.*;
/** Paint a single workshop title after the legacy theme/title layers have finished. */
public final class QuestHeader43 {
    private QuestHeader43() {}
    public static void finish(net.minecraft.client.gui.GuiGraphics graphics,int width,int height){
        var type=QuestClient67.class;
        var draft=(QuestView67.Editor)WishHud30.get(type,"editorDraft");if(draft==null)return;
        String tab=(String)WishHud30.get(type,"editorTab");
        var layout=QuestEditorLayout11.build(draft,(Integer)WishHud30.get(type,"selectedQuest"),(Integer)WishHud30.get(type,"questPage"),(Integer)WishHud30.get(type,"conditionOffset"),width,height,tab,(String)WishHud30.get(type,"pickerCategory"),(Boolean)WishHud30.get(type,"typePicker"));
        var quest=(QuestDefinition67)WishHud30.invoke(type,"selectedDef");String kind=tab.equals("GLOBAL")?"MONTHLY":quest==null?"DAILY":quest.cycle;
        graphics.flush();QuestThemes14.banner(graphics,kind,layout.x+3,layout.y+3,layout.w-6,38);graphics.flush();
        graphics.drawCenteredString(WishHud30.font(),tab.equals("GLOBAL")?"GLOBAL QUEST SCHEDULE":"QUEST WORKSHOP / "+kind,layout.x+layout.w/2,layout.y+15,QuestThemes14.accent(kind));
        graphics.flush();
    }
}
