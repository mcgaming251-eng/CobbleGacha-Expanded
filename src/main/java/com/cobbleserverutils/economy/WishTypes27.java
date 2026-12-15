package com.cobbleserverutils.economy;
import com.cobbleserverutils.*;
import com.cobbleserverutils.banner.*;
import net.minecraft.*;
import com.cobbleserverutils.platform.networking.v1.*;
import java.nio.file.*;
import java.util.*;
import java.lang.reflect.*;
import com.cobbleserverutils.mode.GachaProfiles;

public final class WishTypes27 {
    public static final Map<WishKind27,net.minecraft.world.item.Item> ITEMS=new EnumMap<>(WishKind27.class);
    public static final class Snapshot {public Map<String,String> banners=new HashMap<>();public Map<Integer,String> indices=new HashMap<>();public Map<String,Backgrounds39.Settings> backgrounds=new HashMap<>();public Map<Integer,Backgrounds39.Settings> backgroundIndices=new HashMap<>();public Map<String,Long> balances=new HashMap<>();public Map<String,Long> currencies=new HashMap<>();public boolean admin;public String mode="COBBLEMON";public boolean needsSetup;public boolean rankingsEnabled=true;public long rankingsRevision=-1;public Pity28.View progress;}
    public static void register(){
        for(var k:WishKind27.values())if(k!=WishKind27.GACHA)ITEMS.put(k,com.cobbleserverutils.neoforge.NativeItems.WISHES.get(k).get());
        PayloadTypeRegistry.playS2C().register(WishSync27.TYPE,WishSync27.CODEC);
        Pity28.register();
        BankServer52.register();com.cobbleserverutils.banner.BannerPoolRepair54.register();
        BackgroundServer39.register();com.cobbleserverutils.loot.ChestLootServer55.register();
    }
    public static net.minecraft.world.item.Item item(WishKind27 k){return com.cobbleserverutils.neoforge.NativeItems.WISHES.get(k).get();}
    public static void creative(net.minecraft.world.item.CreativeModeTab.Output entries){for(var k:WishKind27.values())if(k!=WishKind27.GACHA)entries.accept(item(k));}
    public static WishKind27 kind(net.minecraft.world.item.ItemStack stack){for(var k:WishKind27.values())if(stack.is(item(k)))return k;return null;}
    public static Properties properties(){
        try{Field f=BannerTestRuntime.class.getDeclaredField("CONFIG_FILE");f.setAccessible(true);Properties p=new Properties();try(var r=Files.newBufferedReader((Path)f.get(null))){p.load(r);}return p;}
        catch(Exception e){throw new IllegalStateException("Cannot read banner wish types",e);}
    }
    public static WishKind27 banner(String id){return Pity28.effective(Pity28.settings(),WishKind27.parse(properties().getProperty("banner."+id+".wishType","GACHA")));}
    public static WishKind27 selected(){
        try{Field f=BannerTestRuntime.class.getDeclaredField("SERVER_BANNER");f.setAccessible(true);int n=(Integer)((ThreadLocal<?>)f.get(null)).get();return banner(BannerTestRuntime.byIndex(n).id);}
        catch(ReflectiveOperationException e){throw new IllegalStateException(e);}
    }
    public static void sync(net.minecraft.server.level.ServerPlayer p){
        try {
        Snapshot s=new Snapshot();s.mode=GachaProfiles.current().name();s.needsSetup=p.hasPermissions(2)&&!GachaProfiles.configured();Properties cfg=properties();
        for(var b:BannerTestRuntime.allBanners()){String kind=Pity28.effective(Pity28.settings(),WishKind27.parse(cfg.getProperty("banner."+b.id+".wishType","GACHA"))).name();s.banners.put(b.id,kind);s.indices.put(b.index,kind);var background=Backgrounds39.read(cfg,b.id);background.animation=GachaProfiles.animation(background.animation);s.backgrounds.put(b.id,background);s.backgroundIndices.put(b.index,background);}
        for(var k:WishKind27.values())s.balances.put(k.name(),Economy67.wishBalance(p,k));
        for(String c:List.of("WISHSTONE","WISHLIGHT","WISHPRISM"))s.currencies.put(c,Economy67.balance(p,c));s.admin=p.hasPermissions(2);s.rankingsEnabled=Rankings58.enabled();s.rankingsRevision=Rankings58.revision();
        s.progress=Pity28.view(PlayerDataStore.INSTANCE.get(p),p.getUUID());
        ServerPlayNetworking.send(p,new WishSync27(Economy67.JSON.toJson(s)));
        } catch(Exception e) {
            // A display update must not turn an already committed deposit into a reported failure.
            System.err.println("[CobbleGacha] Wish balance sync failed: "+e);
        }
    }
    /** Add the typed field to the same atomic banner config transaction. */
    public static void saveLines(List<String> lines,String[] payload){
        BackgroundServer39.validateAssets(payload);
        Backgrounds39.saveLines(lines,payload);
        String type=null;for(String part:payload)if(part.startsWith("WISHTYPE="))type=WishKind27.parse(part.substring(9)).name();
        if(type==null)return; // Old editor payloads preserve the existing value.
        String id=payload[1];
        if(payload[0].equals("CREATEFULL")){
            // The creator appends the unique new banner name immediately before its other properties.
            for(String line:lines)if(line.startsWith("banner.")&&line.contains(".name="))id=line.substring(7,line.indexOf(".name="));
        }
        if(id==null||!id.matches("[a-z0-9_-]+"))throw new IllegalArgumentException("Invalid banner identifier");
        String key="banner."+id+".wishType=";lines.removeIf(line->line.startsWith(key));lines.add(key+type);
    }
}

