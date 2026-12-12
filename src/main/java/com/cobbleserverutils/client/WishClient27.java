package com.cobbleserverutils.client;
import com.cobbleserverutils.economy.*;
import com.cobbleserverutils.banner.*;
import net.minecraft.*;
import com.cobbleserverutils.platform.loader.ClientModInitializer;
import com.cobbleserverutils.platform.client.networking.v1.ClientPlayNetworking;
import com.cobbleserverutils.platform.client.networking.v1.ClientPlayConnectionEvents;
import com.cobbleserverutils.platform.client.item.v1.ItemTooltipCallback;
import com.cobbleserverutils.platform.client.rendering.v1.ColorProviderRegistry;
import java.lang.reflect.*;
import java.util.*;

public final class WishClient27 implements ClientModInitializer {
    static WishTypes27.Snapshot state=new WishTypes27.Snapshot();
    private static boolean promptedForSetup;
    private static WishKind27 draft=WishKind27.GACHA;
    public static void rankingUpdate(boolean enabled,long revision){var v=RankingFlow59.accept(new RankingFlow59.Version(state.rankingsEnabled,state.rankingsRevision),new RankingFlow59.Version(enabled,revision));state.rankingsEnabled=v.enabled();state.rankingsRevision=v.revision();}
    public static boolean rankingsEnabled(){return state.rankingsEnabled;}
    public void onInitializeClient(){
        BackgroundClient39.register();
        BankScreen52.register();ChestLootScreen55.register();
        ClientPlayNetworking.registerGlobalReceiver(WishSync27.TYPE,(p,c)->c.client().execute(()->{boolean before=regularOnly();var incoming=Economy67.JSON.fromJson(p.json(),WishTypes27.Snapshot.class);var version=RankingFlow59.accept(new RankingFlow59.Version(state.rankingsEnabled,state.rankingsRevision),new RankingFlow59.Version(incoming.rankingsEnabled,incoming.rankingsRevision));incoming.rankingsEnabled=version.enabled();incoming.rankingsRevision=version.revision();state=incoming;if(state.needsSetup&&!promptedForSetup&&c.client().screen instanceof com.cobbleserverutils.GachaScreen){promptedForSetup=true;com.cobbleserverutils.machine.client.GachaProfileScreen.open();}if(before!=regularOnly())ShopScreen67.refreshWishMode();if(c.client().screen instanceof BankScreen52 bank)bank.rankingUpdate(state.rankingsEnabled,state.rankingsRevision);}));
        ClientPlayConnectionEvents.DISCONNECT.register((h,c)->{state=new WishTypes27.Snapshot();promptedForSetup=false;draft=WishKind27.GACHA;});
        for(var k:WishKind27.values())if(k!=WishKind27.GACHA)ColorProviderRegistry.ITEM.register((stack,index)->0xff000000|k.color,WishTypes27.item(k));
        ItemTooltipCallback.EVENT.register((stack,c,t,lines)->{
            var k=WishTypes27.kind(stack);if(k==null||k==WishKind27.GACHA)return;
            lines.add(net.minecraft.network.chat.Component.literal("Used by banners requiring "+k.label+"."));
            lines.add(net.minecraft.network.chat.Component.literal("Right-click banks one; sneak-click banks the stack."));
            lines.add(net.minecraft.network.chat.Component.literal("160 Wishstone each. Stored separately from other wishes."));
        });
    }
    static Object field(Object object,String name){try{Class<?> c=object instanceof Class<?> t?t:object.getClass();Field f=c.getDeclaredField(name);f.setAccessible(true);return f.get(object instanceof Class<?>?null:object);}catch(Exception e){throw new IllegalStateException(e);}}
    static WishKind27 selected(Object owner){int index=(Integer)field(owner,"cobbleBannerTest$selectedBanner");return WishKind27.parse(state.indices.getOrDefault(index,"GACHA"));}
    public static int count(Object ignored,Object owner){return (int)Math.min(Integer.MAX_VALUE,state.balances.getOrDefault(selected(owner).name(),0L));}
    public static net.minecraft.network.chat.MutableComponent label(String key,Object[] args,Object owner){
        if(key.equals("gui.cobbleserverutils.gacha.wishes"))return net.minecraft.network.chat.Component.literal(selected(owner).label+": "+count(null,owner));
        return net.minecraft.network.chat.Component.translatable(key,args);
    }
    public static net.minecraft.network.chat.MutableComponent failure(String key,Object owner){return key.equals("gui.cobbleserverutils.gacha.no_wish")?net.minecraft.network.chat.Component.literal("Not enough "+selected(owner).label+"s for this banner."):net.minecraft.network.chat.Component.translatable(key);}
    public static String alternateAnimation() {
        return switch(state.mode) {
            case "ITEM" -> "FORGE";
            case "WAIFU" -> "CONSTELLATION";
            default -> "COSMIC";
        };
    }

    public static boolean mixedMode() { return "MIXED".equals(state.mode); }
    public static boolean companionMode() { return mixedMode() || "WAIFU".equals(state.mode); }

    public static boolean pokemonMode() {
        return mixedMode() || "COBBLEMON".equals(state.mode);
    }

    public static void newDraft(){draft=WishKind27.GACHA;BackgroundClient39.newDraft();}
    public static void detail(String raw){String id=new String(Base64.getUrlDecoder().decode(raw.split("\\|",-1)[0]),java.nio.charset.StandardCharsets.UTF_8);draft=WishKind27.parse(state.banners.getOrDefault(id,"GACHA"));BackgroundClient39.detail(raw);}
    public static boolean regularOnly(){return state.progress!=null&&state.progress.settings.regularWishOnly;}
    public static String action(String raw){String decorated=BackgroundClient39.action(raw);if(regularOnly())return decorated;return raw.startsWith("CREATEFULL|")||raw.startsWith("SAVEFULL|")?decorated+"|WISHTYPE="+draft.name():decorated;}
    private static int[] box(int w,int h){try{Method m=BannerEditorHooks.class.getDeclaredMethod("builderBox",int.class,int.class);m.setAccessible(true);return (int[])m.invoke(null,w,h);}catch(Exception e){throw new IllegalStateException(e);}}
    public static void builder(Object gui,int w,int h){
        if(!"BUILDER".equals(field(BannerEditorHooks.class,"mode")))return;
        int[] b=box(w,h);var g=(net.minecraft.client.gui.GuiGraphics)gui;
        g.drawString(net.minecraft.client.Minecraft.getInstance().font,"WISH TYPE",b[0]+24,b[1]+BannerBuilderSkin41.wishRow()+8,0xff94aabb);
        BannerBuilderSkin41.button(gui,b[0]+158,b[1]+BannerBuilderSkin41.wishRow(),276,24,(regularOnly()?"Gacha Wish":draft.label),0xff2e4763,0xff000000|draft.color);
        g.renderItem(new net.minecraft.world.item.ItemStack(WishTypes27.item(regularOnly()?WishKind27.GACHA:draft)),b[0]+135,b[1]+BannerBuilderSkin41.wishRow()+4);g.flush();
        BackgroundClient39.builder(gui,w,h);
        BannerBuilderSkin41.preview(gui,w,h);
        if("ITEM".equals(field(BannerEditorHooks.class,"builderTab")) && b[2]>=880){
            BannerBuilderSkin41.button(gui,b[0]+755,b[1]+b[3]-66,108,24,"+ CUSTOM ITEM",0xff244b48,0xffacdccc);
        }
    }
    public static boolean builderClick(double x,double y,int w,int h){
        if(BackgroundClient39.builderClick(x,y,w,h))return true;
        if(BannerBuilderSkin41.previewClick(x,y,w,h))return true;
        if(!"BUILDER".equals(field(BannerEditorHooks.class,"mode")))return false;
        if(field(com.cobbleserverutils.banner.PokemonEntrySettingsHooks.class,"openSpecies")!=null)return false;
        int[] b=box(w,h);
        if("ITEM".equals(field(BannerEditorHooks.class,"builderTab")) && b[2]>=880 &&
                x>=b[0]+755 && x<b[0]+863 && y>=b[1]+b[3]-66 && y<b[1]+b[3]-42){
            BannerItemEditor.openNew();
            return true;
        }
        int bx=b[0]+158,by=b[1]+BannerBuilderSkin41.wishRow();
        if(x<bx||x>=bx+276||y<by||y>=by+24)return false;
        if(!regularOnly())draft=WishKind27.values()[(draft.ordinal()+1)%4];return true;
    }
}
