package com.cobbleserverutils.machine;

import com.cobbleserverutils.*;
import com.cobbleserverutils.banner.*;
import com.cobbleserverutils.economy.*;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import java.util.*;
import java.util.concurrent.*;

/** Captures a configuration model on the server thread; draws run off-thread without gameplay calls. */
public final class BannerSimulation {
    private static final ExecutorService WORKER=new ThreadPoolExecutor(1,1,0,TimeUnit.SECONDS,new ArrayBlockingQueue<>(1),r->{Thread t=new Thread(r,"CobbleGacha banner simulator");t.setDaemon(true);return t;});
    private static final Map<UUID,Long> LAST=new WeakHashMap<>();
    private BannerSimulation(){}
    public static PullSimulation.Model model(String id,HolderLookup.Provider registries)throws Exception{
        var b=BannerTestRuntime.byId(id);if(b==null)throw new IllegalArgumentException("Select a saved banner");var m=new PullSimulation.Model();m.banner=id;
        var tuning=BannerTuning.live(id);m.enabled=tuning.enabled.clone();m.weights=BannerTuning.effectiveWeights(tuning);var cfg=ServerUtils.INSTANCE.getConfig();m.multiRare=cfg.getMultiPullGuaranteeRare();
        var pity=Pity28.settings();m.limits=Pity28.limits(pity,pity.mode.equals("GLOBAL")?"GLOBAL":WishTypes27.banner(id).name(),Pity28.fallback());
        if(b.fiftyFifty)m.fiftyTier=switch(b.fiftyFiftyTier.toLowerCase(Locale.ROOT)){case "r","rare","raro"->1;case "e","epic","epico"->2;case "u","ultra"->3;default->4;};
        var properties=WishTypes27.properties();String prefix="banner."+id+".";
        Map<?,?> overrides=Map.of();try{var method=PokemonEntrySettingsHooks.class.getDeclaredMethod("loadForBanner",String.class);method.setAccessible(true);overrides=(Map<?,?>)method.invoke(null,id);}catch(Exception e){throw new IllegalStateException("Cannot read per-Pokemon settings",e);}
        boolean custom=Boolean.parseBoolean(properties.getProperty(prefix+"customPools","false"));
        m.fiftyExcludesItems=false;
        m.customPools=custom;
        for(int tier=0;tier<5;tier++)if(m.enabled[tier]){
            var pool=m.pools.get(tier);String name=BannerTuning.TIERS[tier];
            if(custom){
                if(com.cobbleserverutils.mode.GachaProfiles.usesPokemon())
                    for(String mon:new LinkedHashSet<>(Arrays.stream(properties.getProperty(prefix+"pokemon."+name,"").split(",")).map(String::trim).filter(s->!s.isBlank()).toList()))addMon(m,pool,mon,tier,b,overrides);
                var amounts=BannerCustomRewardHooks.class.getDeclaredMethod("parseAmountMap",String.class);amounts.setAccessible(true);var counts=(Map<?,?>)amounts.invoke(null,properties.getProperty(prefix+"itemAmounts."+name,""));
                for(String item:com.cobbleserverutils.mode.ModeRules.items(properties.getProperty(prefix+"items."+name,""))){var count=(int[])counts.get(item);addItem(m,pool,item,count==null?1:count[0],count==null?1:count[1],Math.max(1,b.rateUpMultiplier),registries);}
            }else if(tier==0){for(var reward:cfg.getCommonRewards())addItem(m,pool,reward.getItem(),reward.getMin(),reward.getMax(),1,registries);if(pool.isEmpty())addItem(m,pool,"minecraft:iron_ingot",3,3,1,registries);}
            else{
                List<?> base=switch(tier){case 1->GachaPools.INSTANCE.getRare();case 2->GachaPools.INSTANCE.getEpic();case 3->GachaPools.INSTANCE.getUltra();default->GachaPools.INSTANCE.getLegendary();};
                for(Object obj:BannerHighTiers52.viewer(base,b.index))if(obj instanceof com.cobblemon.mod.common.pokemon.Species species)addMon(m,pool,species.getResourceIdentifier().toString(),tier,b,overrides);
                if(tier==2){double mega=GachaPools.INSTANCE.getMegaStones().isEmpty()?0:Math.clamp(cfg.getEpicMegaStoneChancePercent(),0,100),materials=cfg.getEpicMaterials().isEmpty()?0:Math.clamp(cfg.getEpicMaterialChancePercent(),0,100-mega);
                    double pokemon=Math.max(0,100-mega-materials);double total=pool.stream().mapToDouble(c->c.weight).sum();for(var c:pool)c.weight=total>0?c.weight*pokemon/total:0;
                    for(var item:GachaPools.INSTANCE.getMegaStones())addItem(m,pool,BuiltInRegistries.ITEM.getKey(item).toString(),1,1,mega/GachaPools.INSTANCE.getMegaStones().size(),registries);
                    for(var item:cfg.getEpicMaterials())addItem(m,pool,item.getItem(),item.getMin(),item.getMax(),materials/cfg.getEpicMaterials().size(),registries);
                }
                if(pool.isEmpty())m.warnings.add("Inherited "+name+" pool is empty; configure an explicit reward pool before testing. Runtime fallbacks are not estimated.");
            }
        }
        return m;
    }
    private static Object field(Object o,String name)throws Exception{var f=o.getClass().getDeclaredField(name);f.setAccessible(true);return f.get(o);}
    private static void addMon(PullSimulation.Model m,List<PullSimulation.Choice> pool,String id,int tier,BannerTestRuntime.BannerDef b,Map<?,?> overrides)throws Exception{
        String base=PokemonVariantCatalog24.baseId(id).replace("cobblemon:","");var species=com.cobblemon.mod.common.api.pokemon.PokemonSpecies.getByName(base);
        if(species==null){m.warnings.add("Unavailable Pokemon: "+id);return;}
        var c=new PullSimulation.Choice();c.id=id;c.label=species.getName();c.pokemon=true;c.featured=BannerTestRuntime.isRateUp(b,id);c.weight=c.featured?Math.max(1,b.rateUpMultiplier):1;
        c.shiny=tier==4?Math.clamp(ServerUtils.INSTANCE.getConfig().getLegendaryShinyChancePercent(),0,100):tier==3?100:0;
        Object settings=overrides.get(id);if(settings==null)settings=overrides.get(base);if(settings==null)settings=overrides.get("cobblemon:"+base);
        if(settings!=null){int mode=((Number)field(settings,"shinyMode")).intValue();if(mode!=0)c.shiny=mode==2?100:mode==3?((Number)field(settings,"shinyChance")).doubleValue():0;}
        pool.add(c);
    }
    private static void addItem(PullSimulation.Model m,List<PullSimulation.Choice> pool,String id,int min,int max,double weight,HolderLookup.Provider registries){
        if(weight<=0)return;try{var stack=BannerItemStacks.parse(id,registries);if(stack.isEmpty()||min<1||max<min||max>1_000_000)throw new IllegalArgumentException();var c=new PullSimulation.Choice();c.id=id.length()>160?"custom-stack/"+Integer.toHexString(id.hashCode()):id;c.label=com.cobbleserverutils.mode.CompanionRewards.title(stack);c.min=min;c.max=max;
            c.featured=BannerItemStacks.featured(stack);c.weight=m.customPools&&!c.featured?1:weight;pool.add(c);}catch(Exception e){m.warnings.add("Invalid item or quantity: "+(id.length()>100?id.substring(0,100)+"...":id));}}
    public static CompletableFuture<PullSimulation.Report> submit(PullSimulation.Model model,int count,int batch,long seed){try{return CompletableFuture.supplyAsync(()->PullSimulation.run(model,count,batch,seed),WORKER);}catch(RejectedExecutionException ex){return CompletableFuture.failedFuture(new IllegalStateException("Simulator is busy. Try again after the current test finishes."));}}
    public static CompletableFuture<?> web(String json,String identity)throws Exception{
        var o=com.google.gson.JsonParser.parseString(json).getAsJsonObject();String action=o.get("action").getAsString();
        if(action.equals("SIM_OPEN"))return CompletableFuture.completedFuture(Map.of("banners",BannerTestRuntime.allBanners().stream().map(b->b.id).toList()));
        if(!action.equals("SIM_RUN"))throw new IllegalArgumentException("Unknown simulator action");
        var model=model(o.get("id").getAsString(),EventManager.running().registryAccess());if(o.has("counters")){int[] values=MachineWire.JSON.fromJson(o.get("counters"),int[].class);if(values==null||values.length!=3||Arrays.stream(values).anyMatch(v->v<0||v>100_000))throw new IllegalArgumentException("Starting pity must be 0-100,000");model.counters=values;}
        model.guaranteed=o.has("guaranteed")&&o.get("guaranteed").getAsBoolean();long seed=o.has("seed")&&!o.get("seed").getAsString().isBlank()?Long.parseLong(o.get("seed").getAsString()):new Random().nextLong();return submit(model,o.get("count").getAsInt(),o.get("batch").getAsInt(),seed);
    }
    public static boolean handle(ServerPlayer p,MachineWire.Request r){
        if(r==null||!r.action.startsWith("SIM_"))return false;var reply=new MachineWire.View();reply.section="BANNER_SIMULATION";reply.session="simulation";
        try{
            ModPermissions.require(p,"banners.simulate");reply.options=BannerTestRuntime.allBanners().stream().map(b->b.id).toList();
            if(r.action.equals("SIM_RUN")){
                long now=System.currentTimeMillis();if(now-LAST.getOrDefault(p.getUUID(),0L)<2000)throw new IllegalStateException("Wait two seconds before another simulation");LAST.put(p.getUUID(),now);
                var model=model(r.id,p.registryAccess());if(r.counters!=null){if(r.counters.length!=3||Arrays.stream(r.counters).anyMatch(n->n<0||n>100_000))throw new IllegalArgumentException("Starting pity must be 0-100,000");model.counters=r.counters.clone();}model.guaranteed=r.group;
                long seed=r.query.isBlank()?new Random().nextLong():Long.parseLong(r.query);submit(model,r.amount,r.limit,seed).whenComplete((report,error)->p.server.execute(()->{if(!ModPermissions.has(p,"banners.simulate"))return;reply.simulation=report;reply.message=error==null?report.message:error.getCause()==null?error.getMessage():error.getCause().getMessage();MachineWire.reply.accept(p,reply);}));return true;
            }
            if(!r.action.equals("SIM_OPEN"))throw new IllegalArgumentException("Unknown simulator action");
        }catch(Exception e){reply.message=e.getMessage();}
        MachineWire.reply.accept(p,reply);return true;
    }
}
