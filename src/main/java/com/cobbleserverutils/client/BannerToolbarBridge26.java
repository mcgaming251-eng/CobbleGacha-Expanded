package com.cobbleserverutils.client;

import java.lang.reflect.*;

/** Narrow adapter: existing actions and animations are retained, only geometry changes. */
public final class BannerToolbarBridge26 {
    private static Object call(String type,String name,Class<?>[] types,Object...args){
        try {Method m=Class.forName("com.cobbleserverutils."+type).getDeclaredMethod(name,types);m.setAccessible(true);return m.invoke(null,args);}
        catch(ReflectiveOperationException e){throw new IllegalStateException("Banner toolbar: "+name,e);}
    }
    private static boolean main(){
        try{
            Class<?> c=Class.forName("com.cobbleserverutils.banner.BannerEditorHooks");
            Field mode=c.getDeclaredField("mode");mode.setAccessible(true);
            return (boolean)c.getMethod("isOpen").invoke(null)&&"MAIN".equals(mode.get(null))
                &&!(boolean)call("banner.PokemonSettingsUi375","isOpen",new Class<?>[0]);
        }catch(ReflectiveOperationException e){throw new IllegalStateException(e);}
    }
    public static void button(Object gui,int x,int y,int w,int h,String label,int color,int text,int width){
        String id=BannerToolbar26.id(label);
        if(id!=null){var r=BannerToolbar26.layout(width).get(id);x=r.x();y=r.y();w=r.w();h=r.h();}
        if("AUTO".equals(id))label="BANNER SCHEDULE";
        // The chosen list filter stays lit.
        if(("ALL".equals(id)&&color==-13546637)||(("ACTIVE".equals(id)||"SCHEDULED".equals(id))&&color==-14131127))label="> "+label;
        call("client.EditorSkin43","button",new Class<?>[]{Object.class,int.class,int.class,int.class,int.class,String.class,int.class,int.class},gui,x,y,w,h,label,color,text);
    }
    public static void chip(Object gui,int x,int y,int w,String label,int color,int text,int width){button(gui,x,y,w,18,label,color,text,width);}
    public static boolean inside(double mx,double my,int x,int y,int w,int h,int width){
        var r=BannerToolbar26.legacy(x,y,w,h,width);
        if(r!=null)return r.contains(mx,my);
        return (boolean)call("client.MenuEffects","inside",new Class<?>[]{double.class,double.class,int.class,int.class,int.class,int.class},mx,my,x,y,w,h);
    }
    public static void shopButtons(Object gui,int width){
        if(!main())return;
        button(gui,width-126,10,110,22,"ADMIN TOOLS",0xff315a52,0xffbff3dc,width);
        button(gui,0,0,0,0,"CHEST LOOT",0xff315a52,0xffbff3dc,width);
        button(gui,0,0,0,0,"SHOP EDITOR",0xff354466,0xffdfd2ff,width);
        if(itemEditor())button(gui,0,0,0,0,"ITEM EDITOR",0xff654477,0xffffd7f5,width);
        button(gui,0,0,0,0,"SYNC STATUS",0xff354466,0xffdfd2ff,width);
    }
    public static void questButton(Object gui,int width,int height){
        if(main())button(gui,0,0,0,0,"QUESTS",0xff315a52,0xffbff3dc,width);
    }
    /** Its items belong to Pokemon and companions, so the plain item mode has none to edit. */
    private static boolean itemEditor(){return WishClient27.pokemonMode()||WishClient27.companionMode();}
    public static boolean shopClick(double x,double y,int b,int width){
        if(b!=0||!main())return false;
        if(x>=width-126&&x<width-16&&y>=10&&y<32){call("machine.client.AdminHubScreen","open",new Class<?>[0]);return true;}
        var l=BannerToolbar26.layout(width);
        if(l.get("AUTO").contains(x,y)){call("machine.client.ScheduleScreen","open",new Class<?>[0]);return true;}
        if(l.get("SYNC").contains(x,y)){BankScreen52.openStatus();return true;}
        if(l.get("LOOT").contains(x,y)){ChestLootScreen55.open();return true;}
        if(l.get("SHOP").contains(x,y)){call("economy.ShopClient67","open",new Class<?>[]{boolean.class},true);return true;}
        if(itemEditor()&&l.get("PRISM").contains(x,y)){com.cobbleserverutils.machine.client.ItemEditorScreen.open();return true;}
        return false;
    }
    public static boolean questClick(double x,double y,int b,int width,int height){
        if((boolean)call("quest.QuestClient67","editorModalOpen",new Class<?>[0]))
            return (boolean)call("quest.QuestClient67","editorClickAlpha25",new Class<?>[]{double.class,double.class,int.class,int.class,int.class},x,y,b,width,height);
        if(b!=0||!main()||!BannerToolbar26.layout(width).get("QUESTS").contains(x,y))return false;
        call("quest.QuestClient67","open",new Class<?>[]{boolean.class},true);return true;
    }
}
