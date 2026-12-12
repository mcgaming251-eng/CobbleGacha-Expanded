package machinetest;
import com.cobbleserverutils.*;
import com.cobbleserverutils.banner.*;
import com.cobbleserverutils.machine.*;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.*;
import net.minecraft.server.network.*;
import net.minecraft.network.*;
import net.minecraft.network.protocol.PacketFlow;
import net.minecraft.world.item.*;
import java.nio.file.*;
import java.util.*;
public final class HotfixProbe {
    private static void check(boolean value,String message){if(!value)throw new AssertionError(message);}
    public static void run(MinecraftServer server)throws Exception {
        var profile=new com.mojang.authlib.GameProfile(UUID.randomUUID(),"HotfixBuyer");
        var p=new ServerPlayer(server,server.overworld(),profile,ClientInformation.createDefault());
        p.connection=new ServerGamePacketListenerImpl(server,new Connection(PacketFlow.SERVERBOUND),p,CommonListenerCookie.createInitial(profile,false));
        p.getInventory().setItem(0,new ItemStack(net.minecraft.core.registries.BuiltInRegistries.ITEM.get(net.minecraft.resources.ResourceLocation.parse("cobbleserverutils:desejo_de_arceus")),20));
        var f=BannerTestRuntime.class.getDeclaredField("CONFIG_FILE");f.setAccessible(true);var file=(Path)f.get(null);String before=Files.readString(file);
        String id=BannerTestRuntime.byIndex(0).id,prefix="banner."+id+".";
        var data=PlayerDataStore.INSTANCE.get(p);data.setPitySinceUltra(178);data.setPitySinceLegendary(349);data.setPitySinceEpic(49);
        try {
            StringBuilder base=new StringBuilder(before).append('\n').append(prefix).append("customPools=true\n");
            for(String tier:BannerTuning.TIERS){base.append(prefix).append("pokemon.").append(tier).append("=\n");base.append(prefix).append("items.").append(tier).append("=\n");}
            Files.writeString(file,base+prefix+"items.ultra=minecraft:diamond\n");BannerTestRuntime.reload();
            long pulls=data.getTotalPulls();int wishes=GachaLogic.INSTANCE.countWishes(p);
            for(int count:new int[]{1,10}){
                var outcome=GachaLogic.INSTANCE.attemptPull(p,PaymentType.WISH,count);
                check(!outcome.getSuccess(),"incomplete banner rejected");
                check(GachaLogic.INSTANCE.countWishes(p)==wishes,"single/multi payment unchanged");
                check(data.getPitySinceUltra()==178&&data.getPitySinceLegendary()==349&&data.getPitySinceEpic()==49,"all pity counters unchanged");
                check(data.getTotalPulls()==pulls&&data.getGachaLastUseMillis()==0,"no history total or cooldown consumed");
            }
            String complete=base.toString();for(String tier:BannerTuning.TIERS)complete+=prefix+"items."+tier+"=minecraft:diamond\n";
            Files.writeString(file,complete+prefix+"items.legendary=minecraft:air\n");BannerTestRuntime.reload();
            check(!GachaLogic.INSTANCE.attemptPull(p,PaymentType.values()[0],1).getSuccess(),"air reward blocked");
            check(GachaLogic.INSTANCE.countWishes(p)==wishes&&data.getPitySinceLegendary()==349,"air rejection preserves payment and pity");
            Files.writeString(file,complete+prefix+"pokemon.legendary=cobblemon:not_a_species\n");BannerTestRuntime.reload();
            check(!GachaLogic.INSTANCE.attemptPull(p,PaymentType.values()[0],1).getSuccess(),"unavailable species blocked");
            Files.writeString(file,complete+prefix+"pokemon.legendary=cobblemon:lapras\n");BannerTestRuntime.reload();
            check(RewardSafety.reject(p,1)==null,"installed Pokemon passes validation on both loaders");
            Files.writeString(file,complete);BannerTestRuntime.reload();
            check(RewardSafety.reject(p,1)==null,"complete configured banner passes preflight");
            var outcome=GachaLogic.INSTANCE.attemptPull(p,PaymentType.values()[0],1);check(outcome.getSuccess(),"valid paid pull succeeds");
            check(p.getInventory().countItem(Items.DIAMOND)>0,"valid pull delivers actual item");
        }finally{Files.writeString(file,before);BannerTestRuntime.reload();}
        // The actual loader's economy must bind every file to the consolidated folder.
        for(String name:List.of("shopFile","autoShopFile","prismSettingsFile")){
            var field=com.cobbleserverutils.economy.Economy67.class.getDeclaredField(name);field.setAccessible(true);
            check(((Path)field.get(null)).getParent().getFileName().toString().equals("cobblegacha"),"runtime config route: "+name);
        }
        var settings=com.cobbleserverutils.economy.ShopDefaults86.settings();
        check(settings.bannerPokemonPrice==750,"750 price loaded after restart");
        check(settings.wishOffers.get("builtin_wl_wish").limit==10,"10 per cycle limit loaded after restart");
        Files.writeString(Path.of("hotfix-result.txt"),"PASS: empty-tier and invalid reward single/multi pulls preserve wishes, all pity counters, cooldown and totals; valid banner delivers item; all three economy configs use consolidated paths.\n");
        System.out.println("HOTFIX GAMEPLAY PASS");
    }
}
