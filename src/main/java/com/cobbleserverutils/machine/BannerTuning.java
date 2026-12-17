package com.cobbleserverutils.machine;

import com.cobbleserverutils.banner.BannerItemStacks;
import com.cobbleserverutils.banner.BannerTestRuntime;
import net.minecraft.server.level.ServerPlayer;
import java.nio.file.*;
import java.nio.charset.StandardCharsets;
import java.util.*;

/** Optional per-banner overrides live alongside the banner so existing network sync includes them. */
public final class BannerTuning {
    public static final String[] TIERS={"common","rare","epic","ultra","legendary"};
    public static final class Settings {
        public String banner="",revision="";
        public boolean custom;
        public boolean[] enabled={true,true,true,true,true};
        public double[] weights={72.3,20,5,1.8,.9};
        public double[] defaultWeights={72.3,20,5,1.8,.9};
        public int[] tierPrices={0,0,0,0,0};
        public Map<String,Integer> prices=new LinkedHashMap<>();
        public List<String> pokemon=new ArrayList<>();
    }
    private static Properties cached=new Properties();
    private static long stamp=Long.MIN_VALUE;
    private static Path cachedPath;
    private static Path path(){try{var f=BannerTestRuntime.class.getDeclaredField("CONFIG_FILE");f.setAccessible(true);return (Path)f.get(null);}catch(Exception e){throw new IllegalStateException(e);}}
    private static final Object FILE=new Object();
    public static Properties properties(){
        synchronized(FILE){try{Path file=path();long modified=Files.exists(file)?Files.getLastModifiedTime(file).to(java.util.concurrent.TimeUnit.NANOSECONDS)+Files.size(file):-1;
            if(!file.equals(cachedPath)||stamp!=modified){var next=new Properties();if(Files.exists(file))try(var reader=Files.newBufferedReader(file)){next.load(reader);}cached=next;stamp=modified;cachedPath=file;}return cached;
        }catch(Exception e){throw new IllegalStateException("Cannot read banner overrides",e);}}
    }
    public static Settings read(String id){
        if(BannerTestRuntime.byId(id)==null)throw new IllegalArgumentException("Save or select an existing banner first.");
        var p=properties();var out=new Settings();out.banner=id;String prefix="banner."+id+".";
        out.custom=Boolean.parseBoolean(p.getProperty(prefix+"rarityWeights.enabled","false"));
        // Match the server's current defaults when first enabling overrides.
        try{var type=Class.forName("com.cobbleserverutils.ServerUtils");var cfg=type.getMethod("getConfig").invoke(type.getField("INSTANCE").get(null));double epic=((Number)cfg.getClass().getMethod("getChanceEpicPercent").invoke(cfg)).doubleValue(),rare=((Number)cfg.getClass().getMethod("getChanceRarePercent").invoke(cfg)).doubleValue();out.weights=new double[]{Math.max(0,100-2.7-epic-rare),rare,epic,1.8,.9};}catch(Exception ignored){}
        out.defaultWeights=out.weights.clone();
        for(int i=0;i<5;i++){out.enabled[i]=Boolean.parseBoolean(p.getProperty(prefix+"rarityEnabled."+TIERS[i],"true"));out.weights[i]=Double.parseDouble(p.getProperty(prefix+"rarityWeights."+TIERS[i],""+out.weights[i]));out.tierPrices[i]=Integer.parseInt(p.getProperty(prefix+"shopPrice."+TIERS[i],"0"));}
        String json=p.getProperty(prefix+"shopPrice.pokemon","{}");var map=MachineWire.JSON.fromJson(json,com.google.gson.JsonObject.class);map.entrySet().forEach(e->out.prices.put(e.getKey(),e.getValue().getAsInt()));
        out.prices=BannerBalance.normalizedPrices(out.prices);
        out.pokemon=new ArrayList<>(BannerBalance.shopPokemon(BannerTestRuntime.byId(id).rateUpIds));
        validate(out);out.revision=revision(out);return out;
    }
    /** The settings as pulls use them: rarities that hold only characters of another gacha mode count as switched off. */
    public static Settings live(String id){var out=read(id);out.enabled=com.cobbleserverutils.mode.ModeRules.live(properties(),id,out.enabled,out.custom?out.weights:out.defaultWeights);return out;}
    private static String revision(Settings s){return Integer.toHexString(Objects.hash(s.custom,Arrays.hashCode(s.enabled),Arrays.hashCode(s.weights),Arrays.hashCode(s.tierPrices),s.prices,s.pokemon));}
    public static void validate(Settings s){BannerBalance.validate(s);}
    public static double[] percentages(double[] weights){return BannerBalance.percentages(weights);}
    private static Settings current(){try{var f=BannerTestRuntime.class.getDeclaredField("SERVER_BANNER");f.setAccessible(true);Object index=((ThreadLocal<?>)f.get(null)).get();var b=BannerTestRuntime.byIndex(((Number)index).intValue());return b==null?new Settings():live(b.id);}catch(Exception e){throw new IllegalStateException("Banner rarity overrides are invalid",e);}}
    public static boolean[] currentEnabled(){return current().enabled.clone();}
    public static double[] effectiveWeights(Settings s){
        double[] values=s.custom?s.weights:s.defaultWeights;
        return BannerTierRules.percentages(values,s.enabled);
    }
    public static double[] currentWeights(){var s=current();return !s.custom&&BannerTierRules.allEnabled(s.enabled)?null:effectiveWeights(s);}
    public static double poolChance(Object banner,int tier,double fallback){
        try{String id=(String)banner.getClass().getField("id").get(banner);var s=live(id);if(!s.custom&&BannerTierRules.allEnabled(s.enabled))return fallback;int index=switch(tier){case 'C'->0;case 'R'->1;case 'E'->2;case 'U'->3;case 'L'->4;default->throw new IllegalArgumentException("Unknown tier");};return effectiveWeights(s)[index];}catch(ReflectiveOperationException e){throw new IllegalStateException(e);}
    }
    public static double[] poolTier(Object banner,int tier,double portion,double total){double next=poolChance(banner,tier,total);return new double[]{total>0?portion*next/total:next,next};}
    public static int price(String banner,String species,int fallback){
        var p=properties();String prefix="banner."+banner+".";String json=p.getProperty(prefix+"shopPrice.pokemon","{}");var prices=MachineWire.JSON.fromJson(json,com.google.gson.JsonObject.class);
        for(String key:new String[]{species,species.replace("cobblemon:","")})if(prices.has(key))return Math.clamp(prices.get(key).getAsInt(),1,1_000_000);
        boolean hasTierPrice=false;for(String tier:TIERS)if(Integer.parseInt(p.getProperty(prefix+"shopPrice."+tier,"0"))>0)hasTierPrice=true;if(!hasTierPrice)return fallback;
        if(Boolean.parseBoolean(p.getProperty(prefix+"customPools","false"))){
            for(int i=4;i>=0;i--){String tier=TIERS[i];if(Arrays.stream(p.getProperty(prefix+"pokemon."+tier,"").split(",")).anyMatch(id->canonical(id).equals(canonical(species))))return tierPrice(p,prefix,tier,fallback);}
        }else{
            // Unedited default banners inherit their Pokemon tiers from the global pools.
            try{Class<?> type=Class.forName("com.cobbleserverutils.GachaPools");Object pools=type.getField("INSTANCE").get(null);String[] getters={"getRare","getEpic","getUltra","getLegendary"};
                for(int i=3;i>=0;i--)for(Object mon:(Iterable<?>)type.getMethod(getters[i]).invoke(pools))if(canonical(mon.getClass().getMethod("getResourceIdentifier").invoke(mon).toString()).equals(canonical(species)))return tierPrice(p,prefix,TIERS[i+1],fallback);
            }catch(ReflectiveOperationException e){throw new IllegalStateException("Cannot resolve automatic Pokemon rarity",e);}
        }
        return fallback;
    }
    private static int tierPrice(Properties p,String prefix,String tier,int fallback){int value=Integer.parseInt(p.getProperty(prefix+"shopPrice."+tier,"0"));return value>0?Math.clamp(value,1,1_000_000):fallback;}
    private static String canonical(String s){return s.trim().contains(":")?s.trim():"cobblemon:"+s.trim();}
    private static synchronized void save(Settings value)throws Exception{
        validate(value);var old=read(value.banner);value.defaultWeights=old.defaultWeights.clone();effectiveWeights(value);if(!old.revision.equals(value.revision))throw new IllegalStateException("Banner overrides changed. Refresh before saving.");
        Path file=path();String prefix="banner."+value.banner+".";var lines=new ArrayList<>(Files.readAllLines(file));lines.removeIf(line->{String key=line.stripLeading();return key.startsWith(prefix+"rarityEnabled.")||key.startsWith(prefix+"rarityWeights.")||key.startsWith(prefix+"shopPrice.");});
        lines.add("");lines.add("# Optional rarity weights / Wishprism overrides. Pity guarantees still apply.");lines.add(prefix+"rarityWeights.enabled="+value.custom);
        for(int i=0;i<5;i++){lines.add(prefix+"rarityEnabled."+TIERS[i]+"="+value.enabled[i]);lines.add(prefix+"rarityWeights."+TIERS[i]+"="+value.weights[i]);lines.add(prefix+"shopPrice."+TIERS[i]+"="+value.tierPrices[i]);}
        lines.add(prefix+"shopPrice.pokemon="+MachineWire.JSON.toJson(value.prices));Path tmp=Files.createTempFile(file.getParent(),"banner-tuning-",".tmp");try{Files.write(tmp,lines,StandardCharsets.UTF_8);com.cobbleserverutils.economy.NetworkFiles.move(tmp,file,StandardCopyOption.REPLACE_EXISTING,StandardCopyOption.ATOMIC_MOVE);}finally{Files.deleteIfExists(tmp);}stamp=Long.MIN_VALUE;
    }
    public static boolean handle(ServerPlayer p,MachineWire.Request r){
        if(r==null||!r.action.startsWith("BANNER_"))return false;
        if (BannerCheck.handle(p, r)) return true;
        if (r.action.equals("BANNER_FEATURED")) {
            if (com.cobbleserverutils.economy.ModPermissions.has(p, "banners.view")) sendFeatured(p, r.id);
            return true;
        }
        boolean allowed=r.action.equals("BANNER_HELD")?(com.cobbleserverutils.economy.ModPermissions.has(p,"banners.edit")||com.cobbleserverutils.economy.ModPermissions.has(p,"banners.create")):com.cobbleserverutils.economy.ModPermissions.has(p,"banners.balance");
        if(!allowed){p.sendSystemMessage(net.minecraft.network.chat.Component.literal("You do not have permission to use this banner tool."));return true;}
        var view=new MachineWire.View();view.session="banner-settings";view.section="BANNER_SETTINGS";view.op=true;view.pokemonAvailable=com.cobbleserverutils.mode.GachaProfiles.usesPokemon();
        try{
            if(r.action.equals("BANNER_HELD")){
                var stack=r.group?p.getOffhandItem():p.getMainHandItem();if(stack.isEmpty())throw new IllegalArgumentException("Hold the custom item in that hand first.");
                // Serialize directly from the authoritative server stack. Some mods do not sync all components to clients.
                String data=stack.copyWithCount(1).save(p.registryAccess()).toString();byte[] bytes=data.getBytes(StandardCharsets.UTF_8);if(bytes.length>4096)throw new IllegalArgumentException("Item component data exceeds 4096 bytes.");
                var row=new MachineWire.Row();row.id="cobblegacha:stack/s"+HexFormat.of().formatHex(bytes);row.label=com.cobbleserverutils.mode.CompanionRewards.title(stack);view.rows.add(row);view.section="BANNER_ITEM";view.message="Copied full server item data.";
            }else{
                if(r.action.equals("BANNER_SAVE")){if(r.tuning==null||!r.id.equals(r.tuning.banner))throw new IllegalArgumentException("Select a banner.");save(r.tuning);view.message="Banner rates and Wishprism prices saved.";}
                else if(!r.action.equals("BANNER_OPEN"))throw new IllegalArgumentException("Unknown banner operation");view.tuning=read(r.id);if(r.action.equals("BANNER_SAVE")){for(var method:Class.forName("com.cobbleserverutils.banner.BannerPoolServerNet").getMethods())if(method.getName().equals("send")&&method.getParameterCount()==1){method.invoke(null,p);break;}}
            }
        }catch(Exception e){view.message=e.getMessage();if(r.action.equals("BANNER_HELD"))view.section="BANNER_ITEM";}
        MachineWire.reply.accept(p,view);return true;
    }

    private static void sendFeatured(ServerPlayer player, String bannerId) {
        var banner = BannerTestRuntime.byId(bannerId);
        if (banner == null) return;
        var view = new MachineWire.View();
        view.section = "BANNER_FEATURED";
        view.session = banner.id;
        var seen = new LinkedHashSet<String>();
        var config = properties();
        for (int tier = TIERS.length - 1; tier >= 0 && view.rows.size() < 6; tier--) {
            for (String item : com.cobbleserverutils.mode.ModeRules.items(
                    config.getProperty("banner." + banner.id + ".items." + TIERS[tier], ""))) {
                if (!seen.add(item) || !com.cobbleserverutils.banner.BannerItemStacks.featured(player, item)) continue;
                var row = new MachineWire.Row();
                row.id = item;
                view.rows.add(row);
                if (view.rows.size() == 6) break;
            }
        }
        if (com.cobbleserverutils.mode.GachaProfiles.usesPokemon()) {
            for (String pokemon : banner.rateUpIds) {
                if (view.rows.size() == 6) break;
                var row = new MachineWire.Row();
                row.id = pokemon;
                row.pokemon = true;
                view.rows.add(row);
            }
        }
        if (view.rows.isEmpty()) {
            view.rewardPreview = true;
            addPreviewRewards(player, config, banner.id, view.rows);
        }
        MachineWire.reply.accept(player, view);
    }

    private static void addPreviewRewards(ServerPlayer player, Properties config, String bannerId, List<MachineWire.Row> rows) {
        String prefix = "banner." + bannerId + ".";
        Set<String> seen = new HashSet<>();
        var registries = player.registryAccess();
        boolean pokemonAvailable = com.cobbleserverutils.mode.GachaProfiles.usesPokemon();
        for (int tier = TIERS.length - 1; tier >= 0; tier--) {
            String rarity = TIERS[tier];
            if (!Boolean.parseBoolean(config.getProperty(prefix + "rarityEnabled." + rarity, "true"))) continue;
            for (String item : com.cobbleserverutils.mode.ModeRules.items(config.getProperty(prefix + "items." + rarity, ""))) {
                if (!seen.add(item)) continue;
                try {
                    BannerItemStacks.parse(item, registries);
                } catch (Exception unavailable) {
                    continue;
                }
                addPreviewRow(rows, item, rarity, false);
                if (rows.size() == 6) return;
            }
            if (!pokemonAvailable) continue;
            for (String raw : config.getProperty(prefix + "pokemon." + rarity, "").split(",")) {
                String pokemon = raw.strip();
                if (pokemon.isEmpty() || !seen.add(pokemon)) continue;
                addPreviewRow(rows, pokemon, rarity, true);
                if (rows.size() == 6) return;
            }
        }
    }

    private static void addPreviewRow(List<MachineWire.Row> rows, String id, String rarity, boolean pokemon) {
        var row = new MachineWire.Row();
        row.id = id;
        row.pokemon = pokemon;
        row.detail = Character.toUpperCase(rarity.charAt(0)) + rarity.substring(1);
        rows.add(row);
    }
}
