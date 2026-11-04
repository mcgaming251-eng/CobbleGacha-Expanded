package com.cobbleserverutils.client;
import com.cobbleserverutils.quest.*;import com.cobbleserverutils.economy.*;import net.minecraft.*;import java.util.*;
public final class QuestWishClient52 {
 public static boolean click(double x,double y,int w,int h){
  var t=QuestClient67.class;
  if(!"REWARDS".equals(WishHud30.get(t,"editorTab"))||!"".equals(WishHud30.get(t,"editField"))||!"".equals(WishHud30.get(t,"filterMenu"))||Boolean.TRUE.equals(WishHud30.get(t,"saving")))return false;
  var draft=(QuestView67.Editor)WishHud30.get(t,"editorDraft");var q=(QuestDefinition67)WishHud30.invoke(t,"selectedDef");if(q==null||WishClient27.regularOnly())return false;
  var l=QuestEditorLayout11.build(draft,(Integer)WishHud30.get(t,"selectedQuest"),(Integer)WishHud30.get(t,"questPage"),(Integer)WishHud30.get(t,"conditionOffset"),w,h,"REWARDS","",false);
  for(var c:l.controls)if(c.id().equals("REWARD_WISH_TYPE")&&c.contains(x,y)){QuestWish52.type(q,WishKind27.values()[(QuestWish52.kind(q).ordinal()+1)%4]);WishHud30.set(t,"editorNotice","WISH TYPE UPDATED - SAVE ALL TO APPLY");return true;}return false;
 }
 public static void editorIcon(net.minecraft.client.gui.GuiGraphics g){
  if(!"REWARDS".equals(WishHud30.get(QuestClient67.class,"editorTab")))return;var q=WishHud30.invoke(QuestClient67.class,"selectedDef");if(q==null)return;
  // The original icon call is redirected through icon(), so no overpainting is needed.
 }
 public static void icon(net.minecraft.client.gui.GuiGraphics g,int kind,int x,int y,int size){
  if(kind!=1){CurrencyTextures18.draw(g,kind,x,y,size);return;}
  Object q=WishHud30.invoke(QuestClient67.class,"selectedDef");WishKind27 k=WishClient27.regularOnly()?WishKind27.GACHA:QuestWish52.kind(q);draw(g,WishTypes27.item(k),x,y,size);
 }
 static void draw(net.minecraft.client.gui.GuiGraphics g,net.minecraft.world.item.Item item,int x,int y,int size){var p=g.pose();p.pushPose();try{p.translate(x,y,0);p.scale(size/16f,size/16f,1);g.renderItem(new net.minecraft.world.item.ItemStack(item),0,0);g.flush();}finally{p.popPose();}}
 @SuppressWarnings({"unchecked","rawtypes"})public static List<?> slots(List<?> slots,Object q){
  try{List result=new ArrayList(slots);var k=WishClient27.regularOnly()?WishKind27.GACHA:QuestWish52.kind(q);for(int i=0;i<result.size();i++){Object old=result.get(i);if(((Number)WishHud30.get(old,"kind")).intValue()!=1)continue;int amount=((Number)WishHud30.get(old,"amount")).intValue();var constructor=old.getClass().getDeclaredConstructors()[0];constructor.setAccessible(true);result.set(i,constructor.newInstance(1,amount,new net.minecraft.world.item.ItemStack(WishTypes27.item(k)),k.label.toUpperCase(),amount+" banked "+k.label+(amount==1?"":"s")));}return result;
  }catch(ReflectiveOperationException e){throw new IllegalStateException(e);}
 }
}
