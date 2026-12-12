package machinetest;
public final class EditorLayoutProbe extends net.minecraft.client.gui.screens.Screen {
    private boolean header;private String error="";
    public EditorLayoutProbe(){super(net.minecraft.network.chat.Component.literal("Editor layout check"));}
    private static void set(String name,Object value)throws Exception{var field=com.cobbleserverutils.banner.BannerEditorHooks.class.getDeclaredField(name);field.setAccessible(true);field.set(null,value);}
    @Override public void render(net.minecraft.client.gui.GuiGraphics g,int mx,int my,float dt){
        g.fill(0,0,width,height,0xff0a1421);g.pose().pushPose();g.pose().scale(width/960f,height/540f,1);
        try{
            var type=com.cobbleserverutils.banner.BannerEditorHooks.class;var init=type.getDeclaredMethod("init",Object.class);init.setAccessible(true);init.invoke(null,g);set("mode",header?"MAIN":"BUILDER");set("open",true);set("draftRate",1.5);
            if(header){com.cobbleserverutils.client.EditorSkin43.rect(g,8,8,952,34,0xff172938);g.drawString(font,"COBBLEGACHA BANNER EDITOR",18,17,0xffe5cf95,false);g.drawString(font,"ADMIN",822,17,0xff7bd4b1,false);com.cobbleserverutils.client.BannerToolbarBridge26.shopButtons(g,960);}
            else{var viewType=Class.forName(type.getName()+"$ViewBanner");Object view=new com.google.gson.Gson().fromJson("{\"id\":\"standard\",\"name\":\"Standard\",\"texture\":\"cobbleserverutils:textures/gui/banner_standard.png\"}",viewType);var render=type.getDeclaredMethod("renderBuilder",Object.class,viewType,int.class,int.class);render.setAccessible(true);render.invoke(null,g,view,960,540);}
        }catch(Exception ex){error=ex.toString();}g.drawString(font,"Layout check: F9 toggles header / banner editor",20,522,0xffe8d7ab,false);if(!error.isEmpty())g.drawString(font,error,20,500,0xffffaaaa,false);g.pose().popPose();
    }
    @Override public boolean keyPressed(int key,int scan,int modifiers){if(key==298){header=!header;return true;}return super.keyPressed(key,scan,modifiers);}
    @Override public boolean isPauseScreen(){return false;}
    @Override public void renderBackground(net.minecraft.client.gui.GuiGraphics g,int x,int y,float dt){}
}
