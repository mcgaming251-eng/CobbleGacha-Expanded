package com.cobbleserverutils.economy;

import net.minecraft.*;
import java.lang.reflect.*;
import java.util.*;
import com.cobbleserverutils.banner.PokemonSettingsUi375;

/** Hosts the original searchable settings picker with a temporary, isolated settings entry. */
public final class ShopSettingsPicker70 extends net.minecraft.client.gui.screens.Screen implements com.cobbleserverutils.client.NeonEditor {
    private static final Class<?> UI=PokemonSettingsUi375.class;
    private static final Class<?> HOOKS=com.cobbleserverutils.banner.PokemonEntrySettingsHooks.class;
    private final ShopScreen67 parent;private final String kind;
    private final Map<String,Object> saved=new LinkedHashMap<>();
    private Object oldSpecies,oldSettings,temporary;private String species;private boolean restored,installed;
    private double scale,ox,oy;private final int w=1200,h=800;
    private ShopSettingsPicker70(ShopScreen67 parent,String kind){super(net.minecraft.network.chat.Component.literal("Select "+kind));this.parent=parent;this.kind=kind;}
    @SuppressWarnings("unchecked") public static void open(ShopScreen67 parent,String kind){
        ShopSettingsPicker70 screen=new ShopSettingsPicker70(parent,kind);
        try{
            screen.oldSpecies=field(HOOKS,"openSpecies").get(null);
            screen.species=parent.editing.value.substring(parent.editing.value.indexOf(':')+1);
            Map<String,Object> entries=(Map<String,Object>)field(HOOKS,"CLIENT").get(null);
            screen.oldSettings=entries.get(screen.species);
            Class<?> type=com.cobbleserverutils.banner.PokemonEntrySettingsHooks.Settings.class;
            screen.temporary=type.getDeclaredConstructor().newInstance();
            field(type,"species").set(screen.temporary,screen.species);
            for(String name:List.of("heldItem","nature","ability"))field(type,name).set(screen.temporary,field(ShopModel67.Offer.class,name).get(parent.editing));
            String form=parent.editing.form.toLowerCase(Locale.ROOT);String[] forms=(String[])field(HOOKS,"FORMS").get(null);
            for(int i=0;i<forms.length;i++)if(form.startsWith(forms[i])&&!forms[i].isEmpty())field(type,"formIndex").setInt(screen.temporary,i);
            for(String name:List.of("picker","query","pickerPage","abilityKey","cachedAbilities"))screen.saved.put(name,field(UI,name).get(null));
            entries.put(screen.species,screen.temporary);field(HOOKS,"openSpecies").set(null,screen.species);screen.installed=true;
            invoke("openPicker",kind);
            net.minecraft.client.Minecraft.getInstance().setScreen(screen);
        }catch(Exception e){screen.restore();parent.state.message="Could not open Pokemon selector.";System.err.println("[CobbleGacha] Settings picker open failed");e.printStackTrace();}
    }
    private static Field field(Class<?> owner,String name)throws Exception{Field f=owner.getDeclaredField(name);f.setAccessible(true);return f;}
    private static Object invoke(String name,Object...args)throws Exception{for(Method m:UI.getDeclaredMethods())if(m.getName().equals(name)&&m.getParameterCount()==args.length){m.setAccessible(true);return m.invoke(null,args);}throw new NoSuchMethodException(name);}
    protected void init(){scale=Math.min(width/(double)w,height/(double)h);ox=(width-w*scale)/2;oy=(height-h*scale)/2;}
    public void renderBackground(net.minecraft.client.gui.GuiGraphics g,int x,int y,float dt){}
    public boolean isPauseScreen(){return false;}
    public void render(net.minecraft.client.gui.GuiGraphics g,int mx,int my,float dt){
        com.cobbleserverutils.client.NeonSkin.backdrop(g,width,height);var pose=g.pose();pose.pushPose();pose.translate(ox,oy,0);pose.scale((float)scale,(float)scale,1);
        try{ShopPicker68.call("init",g);invoke("renderPicker",g,w,h);g.flush();}catch(Exception e){parent.state.message="Selector rendering failed.";onClose();}finally{pose.popPose();}
    }
    private void finishIfChosen(){try{if("".equals(field(UI,"picker").get(null))){String name=switch(kind){case "ITEM"->"heldItem";case "NATURE"->"nature";default->"ability";};field(ShopModel67.Offer.class,name).set(parent.editing,field(temporary.getClass(),name).get(temporary));onClose();}}catch(Exception e){onClose();}}
    public boolean mouseClicked(double x,double y,int button){if(button==0)try{invoke("pickerClick",(x-ox)/scale,(y-oy)/scale,w,h);com.cobbleserverutils.client.NeonSkin.clicked();finishIfChosen();}catch(Exception e){onClose();}return true;}
    public boolean charTyped(char ch,int modifiers){return PokemonSettingsUi375.charTyped(ch,modifiers);}
    public boolean keyPressed(int key,int scan,int modifiers){if(key==256){onClose();return true;}boolean consumed=PokemonSettingsUi375.keyPressed(key,scan,modifiers);finishIfChosen();return consumed;}
    public void onClose(){restore();net.minecraft.client.Minecraft.getInstance().setScreen(parent);}
    public void removed(){restore();}
    @SuppressWarnings("unchecked") private void restore(){if(restored)return;restored=true;try{if(installed){Map<String,Object> entries=(Map<String,Object>)field(HOOKS,"CLIENT").get(null);if(oldSettings==null)entries.remove(species);else entries.put(species,oldSettings);field(HOOKS,"openSpecies").set(null,oldSpecies);}for(var entry:saved.entrySet())field(UI,entry.getKey()).set(null,entry.getValue());}catch(Exception e){throw new IllegalStateException("Cannot restore banner settings after shop selection",e);}}
}
