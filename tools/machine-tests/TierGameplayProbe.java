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
public final class TierGameplayProbe {
    private static void check(boolean value,String message){if(!value)throw new AssertionError(message);}
    private static String config(String original,String prefix,boolean[] enabled){
        var out=new StringBuilder(original).append('\n').append(prefix).append("customPools=true\n");
        for(int i=0;i<5;i++)out.append(prefix).append("rarityEnabled.").append(BannerTuning.TIERS[i]).append('=').append(enabled[i]).append('\n')
            .append(prefix).append("items.").append(BannerTuning.TIERS[i]).append('=').append(enabled[i]?"minecraft:diamond":"minecraft:air").append('\n')
            .append(prefix).append("pokemon.").append(BannerTuning.TIERS[i]).append('=').append(enabled[i]?"":"cobblemon:not_a_species").append('\n');
        return out.toString();
    }
    private static void counters(PlayerData data){data.setGachaLastUseMillis(0);data.setPitySinceEpic(49);data.setPitySinceUltra(178);data.setPitySinceLegendary(349);}
    public static void run(MinecraftServer server)throws Exception {
        var profile=new com.mojang.authlib.GameProfile(UUID.randomUUID(),"TierBuyer");
        var p=new ServerPlayer(server,server.overworld(),profile,ClientInformation.createDefault());
        p.connection=new ServerGamePacketListenerImpl(server,new Connection(PacketFlow.SERVERBOUND),p,CommonListenerCookie.createInitial(profile,false));
        p.getInventory().setItem(0,new ItemStack(net.minecraft.core.registries.BuiltInRegistries.ITEM.get(net.minecraft.resources.ResourceLocation.parse("cobbleserverutils:desejo_de_arceus")),64));
        var f=BannerTestRuntime.class.getDeclaredField("CONFIG_FILE");f.setAccessible(true);var file=(Path)f.get(null);String original=Files.readString(file);
        var pity=file.resolveSibling("wish-pity28.json");String oldPity=Files.exists(pity)?Files.readString(pity):null;
        String id=BannerTestRuntime.byIndex(0).id,prefix="banner."+id+".";var data=PlayerDataStore.INSTANCE.get(p);
        var cfg=ServerUtils.INSTANCE.getConfig();boolean oldMulti=cfg.getMultiPullGuaranteeRare();cfg.setMultiPullGuaranteeRare(true);
        try{
            Files.writeString(pity,"{\"mode\":\"GLOBAL\",\"thresholds\":{\"GLOBAL\":[50,180,350]}}");
            boolean[] ultra={false,false,false,true,false};Files.writeString(file,config(original,prefix,ultra));BannerTestRuntime.reload();
            check(RewardSafety.reject(p,10)==null,"invalid prizes in disabled tiers do not block an Ultra-only banner");
            server.getPlayerList().op(profile);var request=new MachineWire.Request();request.action="BANNER_SAVE";request.id=id;request.tuning=BannerTuning.read(id);
            var replies=new java.util.concurrent.atomic.AtomicReference<MachineWire.View>();MachineWire.reply=(player,view)->replies.set(view);
            MachineService.request(p,MachineWire.JSON.toJson(request));check(replies.get().message.equals("Banner rates and Wishprism prices saved."),"tier switches save through real admin protocol");
            check(Arrays.equals(ultra,BannerTuning.read(id).enabled),"tier switches persist after reload");
            check(Arrays.equals(new double[]{0,0,0,100,0},BannerTuning.currentWeights()),"player odds expose Ultra-only normalized rates");
            counters(data);var result=GachaLogic.INSTANCE.attemptPull(p,PaymentType.WISH,10);
            check(result.getSuccess()&&result.getResults().stream().allMatch(r->r.getTier()==GachaTier.ULTRA),"Ultra-only paid multi always delivers Ultra");
            check(data.getPitySinceEpic()==49&&data.getPitySinceLegendary()==349&&data.getPitySinceUltra()==0,"Ultra-only pauses other pity and resets delivered Ultra");
            boolean[] common={true,false,false,false,false};Files.writeString(file,config(original,prefix,common));BannerTestRuntime.reload();counters(data);
            result=GachaLogic.INSTANCE.attemptPull(p,PaymentType.WISH,10);
            check(result.getSuccess()&&result.getResults().stream().allMatch(r->r.getTier()==GachaTier.COMUM),"Common-only multi cannot force disabled Rare");
            check(data.getPitySinceEpic()==49&&data.getPitySinceUltra()==178&&data.getPitySinceLegendary()==349,"Common-only pauses every pity bucket");
            boolean[] mixed={true,false,false,true,false};Files.writeString(file,config(original,prefix,mixed));BannerTestRuntime.reload();counters(data);data.setPitySinceUltra(179);
            result=GachaLogic.INSTANCE.attemptPull(p,PaymentType.WISH,1);check(result.getSuccess()&&result.getResults().getFirst().getTier()==GachaTier.ULTRA,"mixed banner retains enabled Ultra guarantee");
            check(data.getPitySinceLegendary()==349&&data.getPitySinceEpic()==49,"mixed banner preserves disabled higher and lower pity");
            mixed[4]=true;Files.writeString(file,config(original,prefix,mixed));BannerTestRuntime.reload();data.setGachaLastUseMillis(0);
            result=GachaLogic.INSTANCE.attemptPull(p,PaymentType.WISH,1);check(result.getSuccess()&&result.getResults().getFirst().getTier()==GachaTier.LENDARIO,"reenabling Legendary resumes saved pity");
            Files.writeString(pity,"{\"mode\":\"WISH_TYPE\",\"thresholds\":{\"GLOBAL\":[50,180,350]}}");
            Files.writeString(file,config(original,prefix,ultra));BannerTestRuntime.reload();counters(data);data.wishPity28.put("GACHA",new int[]{49,178,349});
            result=GachaLogic.INSTANCE.attemptPull(p,PaymentType.WISH,1);check(result.getSuccess(),"Wish Type pity supports Ultra-only banner");
            check(Arrays.equals(new int[]{49,0,349},data.wishPity28.get("GACHA")),"Wish Type counters freeze independently");
            check(data.getPitySinceEpic()==49&&data.getPitySinceUltra()==178&&data.getPitySinceLegendary()==349,"Wish Type rolls do not touch global counters");
            Files.writeString(file,config(original,prefix,ultra)+prefix+"items.ultra=\n");BannerTestRuntime.reload();data.setGachaLastUseMillis(0);
            int wishes=GachaLogic.INSTANCE.countWishes(p);var state=data.wishPity28.get("GACHA").clone();result=GachaLogic.INSTANCE.attemptPull(p,PaymentType.WISH,1);
            check(!result.getSuccess()&&GachaLogic.INSTANCE.countWishes(p)==wishes&&Arrays.equals(state,data.wishPity28.get("GACHA")),"enabled empty tier still refuses payment and pity");
            Files.writeString(Path.of("tier-rules-result.txt"),"PASS: persisted tier switches; Ultra-only and Common-only paid multi-pulls; enabled pity; paused/resumed disabled pity; Wish Type buckets; invalid disabled prizes ignored; enabled empty prizes block without spending.\n");
            System.out.println("TIER RULES GAMEPLAY PASS");
        }finally{cfg.setMultiPullGuaranteeRare(oldMulti);Files.writeString(file,original);if(oldPity==null)Files.deleteIfExists(pity);else Files.writeString(pity,oldPity);BannerTestRuntime.reload();}
    }
}
