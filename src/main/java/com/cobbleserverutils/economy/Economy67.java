package com.cobbleserverutils.economy;
import com.cobbleserverutils.mode.GachaProfiles;

import com.cobbleserverutils.*;
import com.cobblemon.mod.common.Cobblemon;
import com.cobblemon.mod.common.api.pokemon.PokemonProperties;
import com.cobblemon.mod.common.pokemon.Pokemon;
import com.google.gson.*;
import com.cobbleserverutils.platform.loader.ModInitializer;
import com.cobbleserverutils.platform.event.player.UseItemCallback;
import com.cobbleserverutils.platform.networking.v1.*;
import com.cobbleserverutils.platform.event.lifecycle.v1.ServerLifecycleEvents;
import com.cobbleserverutils.platform.loader.PlatformLoader;
import net.minecraft.*;
import java.nio.file.*;
import java.util.*;
import static com.cobbleserverutils.economy.ShopModel67.*;

public final class Economy67 implements ModInitializer {
    public static final Gson JSON=new GsonBuilder().setPrettyPrinting().create();
    public static net.minecraft.world.item.Item WISHLIGHT,WISHPRISM,IV_PRISM;
    private static final Map<UUID,Wallet> wallets=new HashMap<>();
    private static final Map<UUID,String> tickets=new HashMap<>();
    private static List<Offer> offers=new ArrayList<>();
    private static Path directory,shopFile,autoShopFile,prismSettingsFile;
    private static net.minecraft.world.item.Item item(String id){return net.minecraft.core.registries.BuiltInRegistries.ITEM.get(com.cobbleserverutils.neoforge.NativeItems.id(id));}
    public void onInitialize(){
        WishTypes27.register();
        WISHLIGHT=item("wishlight");WISHPRISM=item("wishprism");IV_PRISM=item("iv_prism");
        PayloadTypeRegistry.playC2S().register(ShopRequest67.TYPE,ShopRequest67.CODEC);
        PayloadTypeRegistry.playS2C().register(ShopState67.TYPE,ShopState67.CODEC);
        ServerPlayNetworking.registerGlobalReceiver(ShopRequest67.TYPE,(packet,context)->context.server().execute(()->request(context.player(),packet.json())));
        ServerLifecycleEvents.SERVER_STARTED.register(server->{
            Path bank=server.getWorldPath(net.minecraft.world.level.storage.LevelResource.ROOT).resolve("data/cobblegacha-bank");
            if(server instanceof net.minecraft.server.dedicated.DedicatedServer)BankStore67.start(bank, PlatformLoader.getInstance().getConfigDir().resolve("cobblegacha"));
            directory=bank;
            shopFile=com.cobbleserverutils.ConfigFiles56.relocate(PlatformLoader.getInstance().getConfigDir().resolve("cobblegacha-shop.json"));
            autoShopFile=com.cobbleserverutils.ConfigFiles56.relocate(PlatformLoader.getInstance().getConfigDir().resolve("cobblegacha-auto-shop.json"));
            prismSettingsFile=com.cobbleserverutils.ConfigFiles56.relocate(PlatformLoader.getInstance().getConfigDir().resolve("cobblegacha-potential-prism.json"));
            wallets.clear();tickets.clear();loadAutoShop();loadPrismSettings();loadShop();
            NetworkSettings.attach(server);
            Rankings58.load();
            if(server instanceof net.minecraft.server.dedicated.DedicatedServer)SettingsSync.start(
                server::execute,
                ()->BankServer52.broadcastRankings(server));
        });
        ServerLifecycleEvents.SERVER_STOPPED.register(server->{SettingsSync.stop();BankStore67.stop();wallets.clear();tickets.clear();directory=null;shopFile=null;autoShopFile=null;prismSettingsFile=null;});
        UseItemCallback.EVENT.register((player,world,hand)->{
            net.minecraft.world.item.ItemStack stack=player.getItemInHand(hand);
            if(WishTypes27.kind(stack)==null&&!stack.is(WISHLIGHT)&&!stack.is(WISHPRISM)&&!(GachaProfiles.usesPokemon()&&stack.is(IV_PRISM)))return net.minecraft.world.InteractionResultHolder.pass(stack);
            if(player instanceof net.minecraft.server.level.ServerPlayer p){
                try{if(stack.is(IV_PRISM)){PotentialPrismSettings cfg=PotentialPrismRules25.settings();send(p,"IV",cfg.enabled?"":"Potential Prism use is disabled on this server.");}else deposit(p,stack,p.isShiftKeyDown()?stack.getCount():1);}
                catch(Exception e){message(p,"Could not bank this item. Nothing was consumed.");ServerUtils.INSTANCE.getLOGGER().error("Wish bank failure",e);}
            }
            return net.minecraft.world.InteractionResultHolder.success(stack);
        });
    }
    private static void atomic(Path path,String json)throws Exception {
        BankStore67.atomic(path,json);
    }
    private static Wallet wallet(net.minecraft.server.level.ServerPlayer p){
        if(directory==null)throw new IllegalStateException("Bank is not loaded");
        if(BankStore67.shared())try{return BankStore67.read(directory.resolve(p.getUUID()+".json"));}catch(Exception e){throw new IllegalStateException("Shared wallet unavailable",e);}
        return wallets.computeIfAbsent(p.getUUID(),id->{try{Path f=directory.resolve(id+".json");Wallet w=BankStore67.read(f);return w;}catch(Exception e){throw new IllegalStateException("Cannot read wallet; refusing to reset it",e);}});
    }
    public static Map<UUID,Wallet> bankSnapshot52(){Map<UUID,Wallet> copy=new HashMap<>();wallets.forEach((id,w)->copy.put(id,JSON.fromJson(JSON.toJson(w),Wallet.class)));return copy;}
    /** Called on the server thread; saves a detached candidate before publishing it. */
    public static long adminBank53(UUID id,String currency,String action,long amount,long expected,String token,String actor,String reason){
        if(directory==null)throw new IllegalStateException("Bank unavailable");
        Path file=directory.resolve(id+".json");Wallet original=BankStore67.shared()?null:wallets.get(id);
        try{if(original==null){original=BankStore67.read(file);if(BankStore67.shared()?original.databaseRevision==0:!Files.isRegularFile(file))throw new IllegalArgumentException("No bank record for this player");}
            Wallet candidate=BankAdmin53.apply(file,directory.resolve("admin-audit53"),original,currency,action,amount,expected,token,actor,reason);
            if(!BankStore67.shared())wallets.put(id,candidate);return BankAdmin53.value(candidate,currency);
        }catch(RuntimeException ex){throw ex;}catch(Exception ex){throw new IllegalStateException("Bank change could not be saved",ex);}
    }
    public static Wallet bankOnly52(net.minecraft.server.level.ServerPlayer player){return JSON.fromJson(JSON.toJson(wallet(player)),Wallet.class);}
    private static void save(net.minecraft.server.level.ServerPlayer p,Wallet w){try{BankStore67.write(directory.resolve(p.getUUID()+".json"),w);}catch(Exception e){throw new IllegalStateException("Cannot save wallet",e);}}
    private static long get(Wallet w,String currency){return switch(currency){case "WISHSTONE"->w.wishstone;case "SOLAR"->w.solarWishes;case "LUNAR"->w.lunarWishes;case "VERDANT"->w.verdantWishes;case "WISH"->w.wishes;case "WISHLIGHT"->w.wishlight;case "WISHPRISM"->w.wishprism;default->throw new IllegalArgumentException();};}
    private static void set(Wallet w,String c,long v){if(v<0||v>1_000_000_000L)throw new IllegalArgumentException("Balance limit reached");switch(c){case "WISHSTONE"->w.wishstone=v;case "SOLAR"->w.solarWishes=v;case "LUNAR"->w.lunarWishes=v;case "VERDANT"->w.verdantWishes=v;case "WISH"->w.wishes=v;case "WISHLIGHT"->w.wishlight=v;case "WISHPRISM"->w.wishprism=v;default->throw new IllegalArgumentException();}}
    private static net.minecraft.world.item.Item currencyItem(String c){return switch(c){case "SOLAR","LUNAR","VERDANT"->WishTypes27.item(WishKind27.parse(c));case "WISH"->ModItems.INSTANCE.getARCEUS_WISH();case "WISHLIGHT"->WISHLIGHT;case "WISHPRISM"->WISHPRISM;default->throw new IllegalArgumentException();};}
    private static int carried(net.minecraft.server.level.ServerPlayer p,net.minecraft.world.item.Item item){int total=0;for(int i=0;i<p.getInventory().getContainerSize();i++){net.minecraft.world.item.ItemStack s=p.getInventory().getItem(i);if(s.is(item))total+=s.getCount();}return total;}
    private static void consume(net.minecraft.server.level.ServerPlayer p,net.minecraft.world.item.Item item,int amount){for(int i=0;i<p.getInventory().getContainerSize()&&amount>0;i++){net.minecraft.world.item.ItemStack s=p.getInventory().getItem(i);if(s.is(item)){int n=Math.min(amount,s.getCount());s.shrink(n);amount-=n;}}if(amount!=0)throw new IllegalStateException("Inventory changed");}
    public static long balance(net.minecraft.server.level.ServerPlayer p,String c){return get(wallet(p),c)+(c.equals("WISHSTONE")?0:carried(p,currencyItem(c)));}
    public static long wishBalance(net.minecraft.server.level.ServerPlayer p,WishKind27 kind){return balance(p,kind.currency);}
    public static int countWishes(net.minecraft.server.level.ServerPlayer p){return (int)Math.min(Integer.MAX_VALUE,balance(p,"WISH"));}
    public static boolean removeWishes(net.minecraft.server.level.ServerPlayer p,int amount){Pity28.settings();return pay(p,WishTypes27.selected().currency,amount);}
    public static synchronized boolean questClaimed(net.minecraft.server.level.ServerPlayer player,String receipt) {
        Wallet w=wallet(player);return w.questReceipts!=null&&w.questReceipts.contains(receipt);
    }
    /** Operator/admin utility: atomically grant bank-only Wishstone to an online player. */
    public static synchronized long giveWishstone(net.minecraft.server.level.ServerPlayer player,long amount) {
        if(player==null)throw new IllegalArgumentException("Player is required");
        if(amount<1||amount>1_000_000_000L)throw new IllegalArgumentException("Wishstone amount must be 1-1,000,000,000");
        Wallet w=wallet(player);long before=w.wishstone;
        if(before>1_000_000_000L-amount)throw new IllegalArgumentException("Wishstone balance limit reached");
        w.wishstone=before+amount;
        try{save(player,w);return w.wishstone;}
        catch(RuntimeException ex){w.wishstone=before;throw ex;}
    }
    /** Reward and receipt are committed in the same atomic wallet write. */
    public static synchronized boolean claimQuest(net.minecraft.server.level.ServerPlayer player,String receipt,int wishes,int light,int prism) {
        return com.cobbleserverutils.quest.QuestRewards12.claim(wallet(player),receipt,wishes,light,prism,w->save(player,w));
    }
    public static void prepareQuestReward(Offer reward){
        validateReward(reward);
        if(reward.kind.equals("POKEMON")&&reward.statMode.equals("EXACT"))ShopPokemon69.exact(reward,ShopPokemon69.create(reward));
    }
    public static synchronized boolean claimQuest(net.minecraft.server.level.ServerPlayer player,String receipt,int wishes,int light,int prism,Offer reward){return claimQuest(player,receipt,wishes,light,prism,0,reward);}
    public static synchronized boolean claimQuest(net.minecraft.server.level.ServerPlayer player,String receipt,int wishes,int light,int prism,int stone,Offer reward){return claimQuestTyped52(player,receipt,wishes,light,prism,stone,reward,WishKind27.GACHA);}
    public static synchronized boolean claimQuestTyped52(net.minecraft.server.level.ServerPlayer player,String receipt,int wishes,int light,int prism,int stone,Offer reward,WishKind27 kind){
        if(questClaimed(player,receipt))return false;
        Pokemon pokemon=null;net.minecraft.world.item.Item item=null;
        if(reward!=null){
            validateReward(reward);
            if(reward.kind.equals("POKEMON")){
                pokemon=ShopPokemon69.create(reward);
                if(Cobblemon.INSTANCE.getStorage().getParty(player).getFirstAvailablePosition()==null)throw new IllegalArgumentException("Make one space in your party, then claim again.");
            }else{
                item=net.minecraft.core.registries.BuiltInRegistries.ITEM.get(net.minecraft.resources.ResourceLocation.parse(reward.value));
                int required=(reward.quantity+new net.minecraft.world.item.ItemStack(item).getMaxStackSize()-1)/new net.minecraft.world.item.ItemStack(item).getMaxStackSize(),empty=0;
                for(int slot=0;slot<36;slot++)if(player.getInventory().getItem(slot).isEmpty())empty++;
                if(empty<required)throw new IllegalArgumentException("Make "+required+" empty inventory slot(s), then claim again.");
            }
        }
        if(!com.cobbleserverutils.quest.QuestWish52.commit(wallet(player),receipt,wishes,light,prism,stone,kind,w->save(player,w)))return false;
        // Receipt is durable before external delivery: retries must never duplicate items/Pokemon.
        try{
            if(pokemon!=null){if(!Cobblemon.INSTANCE.getStorage().getParty(player).add(pokemon))throw new IllegalStateException("Party delivery rejected");}
            else if(item!=null)give(player,item,reward.quantity);
        }catch(Exception ex){ServerUtils.INSTANCE.getLOGGER().error("Quest reward delivery interrupted. Player="+player.getUUID()+" receipt="+receipt+" reward="+JSON.toJson(reward),ex);throw new IllegalArgumentException("Claim recorded; delivery needs an administrator to check the server log.");}
        return true;
    }
    private static boolean pay(net.minecraft.server.level.ServerPlayer p,String c,int amount){
        Wallet w=wallet(p);long old=get(w,c);long[] plan=debit(old,carried(p,currencyItem(c)),amount);if(plan==null)return false;
        set(w,c,plan[0]);try{save(p,w);}catch(RuntimeException e){set(w,c,old);throw e;}
        consume(p,currencyItem(c),(int)plan[1]);return true;
    }
    private static boolean payOffer(net.minecraft.server.level.ServerPlayer p,Offer o){
        long now=System.currentTimeMillis();Wallet w=wallet(p);ShopDefaults86.normalizeWeek(w,now);
        if(!ShopDefaults86.canBuy(w,o,now))throw new IllegalArgumentException("Purchase limit reached for this cycle.");
        long oldBalance=get(w,o.currency);
        long[] plan=debit(oldBalance,carried(p,currencyItem(o.currency)),o.price);if(plan==null)return false;
        set(w,o.currency,plan[0]);ShopDefaults86.increment(w,o,now);
        try {
            BankStore67.writePurchase(directory.resolve(p.getUUID()+".json"), w);
        } catch (Exception e) {
            set(w,o.currency,oldBalance);
            ShopDefaults86.decrement(w,o,now);
            if (e instanceof IllegalArgumentException rejected) throw rejected;
            throw new IllegalStateException("Cannot save shop purchase", e);
        }
        try{consume(p,currencyItem(o.currency),(int)plan[1]);}
        catch(RuntimeException e){set(w,o.currency,oldBalance);ShopDefaults86.decrement(w,o,now);try{save(p,w);}catch(Exception ignored){}throw e;}
        return true;
    }
    private static void rollbackOfferLimit(net.minecraft.server.level.ServerPlayer p,Offer o){if(o.weeklyLimit<=0)return;Wallet w=wallet(p);ShopDefaults86.decrement(w,o,System.currentTimeMillis());save(p,w);}
    private static void deposit(net.minecraft.server.level.ServerPlayer p,net.minecraft.world.item.ItemStack stack,int amount){
        String c=WishTypes27.kind(stack)!=null?WishTypes27.kind(stack).currency:stack.is(WISHLIGHT)?"WISHLIGHT":"WISHPRISM";
        Wallet w=wallet(p);long old=get(w,c);set(w,c,Math.addExact(old,amount));try{save(p,w);}catch(RuntimeException e){set(w,c,old);throw e;}
        stack.shrink(amount);WishTypes27.sync(p);message(p,"Banked "+amount+" "+c.toLowerCase()+". Stored: "+get(w,c));
    }
    private static void give(net.minecraft.server.level.ServerPlayer p,net.minecraft.world.item.Item item,int count){while(count>0){int n=Math.min(new net.minecraft.world.item.ItemStack(item).getMaxStackSize(),count);net.minecraft.world.item.ItemStack stack=new net.minecraft.world.item.ItemStack(item,n);if(!p.getInventory().add(stack))p.drop(stack,false);count-=n;}}
    private static void creditReward(net.minecraft.server.level.ServerPlayer p,String currency,int amount,net.minecraft.world.item.Item fallbackItem){
        try{Wallet w=wallet(p);long old=get(w,currency);set(w,currency,Math.addExact(old,amount));try{save(p,w);}catch(RuntimeException e){set(w,currency,old);throw e;}}catch(Exception e){ServerUtils.INSTANCE.getLOGGER().error("Could not store pull reward in wish bank; falling back to item delivery",e);give(p,fallbackItem,amount);}
    }
    public static String reward(String description,net.minecraft.server.level.ServerPlayer p,GachaTier tier){creditReward(p,"WISHLIGHT",5,WISHLIGHT);int premium=premium(tier.name());if(premium>0)creditReward(p,"WISHPRISM",premium,WISHPRISM);return description;}
    private static void message(net.minecraft.server.level.ServerPlayer p,String text){p.displayClientMessage(net.minecraft.network.chat.Component.literal(text),false);}
    private static void loadAutoShop(){
        try{
            AutoShopSettings cfg=new AutoShopSettings();
            if(autoShopFile!=null&&Files.exists(autoShopFile)){
                AutoShopSettings loaded=JSON.fromJson(Files.readString(autoShopFile),AutoShopSettings.class);
                if(loaded!=null)cfg=ShopDefaults86.copySettings(loaded);
            }
            ShopDefaults86.configure(cfg);
            if(autoShopFile!=null)atomic(autoShopFile,JSON.toJson(cfg));
        }catch(Exception e){ShopDefaults86.configure(new AutoShopSettings());ServerUtils.INSTANCE.getLOGGER().error("Auto shop config invalid; defaults restored",e);}
    }
    static String autoShopSettingsJson() {
        return JSON.toJson(ShopDefaults86.settings());
    }

    static void applySharedAutoShop(String json) {
        AutoShopSettings settings = JSON.fromJson(json, AutoShopSettings.class);
        if (settings == null) throw new IllegalArgumentException("Missing shared auto shop settings");
        ShopDefaults86.configure(settings);
    }

    private static void saveAutoShop(AutoShopSettings incoming)throws Exception{
        AutoShopSettings cfg=ShopDefaults86.copySettings(incoming);
        if(cfg.weeklyResetDay<1||cfg.weeklyResetDay>7)throw new IllegalArgumentException("Refresh day must be Monday through Sunday.");
        if(cfg.bannerPokemonPrice<1||cfg.bannerPokemonPrice>1_000_000)throw new IllegalArgumentException("Automatic banner Pokemon price must be 1-1,000,000 Wishprism.");
        AutoShopSettings old=ShopDefaults86.settings();boolean dayChanged=old.weeklyResetDay!=cfg.weeklyResetDay;
        if (SettingsSync.shared("auto-shop")) {
            SettingsSync.save("auto-shop", JSON.toJson(cfg));
            return;
        }
        if(autoShopFile==null)throw new IllegalStateException("Auto shop config is not loaded");
        atomic(autoShopFile,JSON.toJson(cfg));ShopDefaults86.configure(cfg);
        if(dayChanged)resetAllPurchaseLimits(true);
    }
    private static void loadPrismSettings(){
        try{
            PotentialPrismSettings cfg=new PotentialPrismSettings();
            if(prismSettingsFile!=null&&Files.exists(prismSettingsFile)){
                PotentialPrismSettings loaded=JSON.fromJson(Files.readString(prismSettingsFile),PotentialPrismSettings.class);
                if(loaded!=null){PotentialPrismRules25.validate(loaded);cfg=PotentialPrismRules25.copySettings(loaded);}
            }
            PotentialPrismRules25.configure(cfg);
            if(prismSettingsFile!=null)atomic(prismSettingsFile,JSON.toJson(cfg));
        }catch(Exception e){PotentialPrismRules25.configure(new PotentialPrismSettings());ServerUtils.INSTANCE.getLOGGER().error("Potential Prism config invalid; defaults restored",e);}
    }
    private static void savePrismSettings(PotentialPrismSettings incoming)throws Exception{
        PotentialPrismRules25.validate(incoming);PotentialPrismSettings cfg=PotentialPrismRules25.copySettings(incoming);
        if (SettingsSync.shared("prism")) {
            SettingsSync.save("prism", JSON.toJson(cfg));
            return;
        }
        if(prismSettingsFile==null)throw new IllegalStateException("Potential Prism config is not loaded");
        atomic(prismSettingsFile,JSON.toJson(cfg));PotentialPrismRules25.configure(cfg);
    }
    private static void resetAllPrismUses()throws Exception{
        if(directory==null)throw new IllegalStateException("Shop bank is not loaded");
        long now=System.currentTimeMillis();
        if(BankStore67.shared()){BankStore67.updateAll(w->PotentialPrismRules25.resetUse(w,now));return;}
        Set<UUID> cached=new HashSet<>();
        for(var e:wallets.entrySet()){Wallet w=e.getValue();PotentialPrismRules25.resetUse(w,now);BankStore67.write(directory.resolve(e.getKey()+".json"),w);cached.add(e.getKey());}
        if(Files.exists(directory))try(var stream=Files.list(directory)){
            for(Path file:stream.filter(f->f.getFileName().toString().endsWith(".json")).toList()){
                String name=file.getFileName().toString();String raw=name.substring(0,name.length()-5);UUID id;
                try{id=UUID.fromString(raw);}catch(Exception ignored){continue;}if(cached.contains(id))continue;
                Wallet w=BankStore67.read(file);PotentialPrismRules25.resetUse(w,now);BankStore67.write(file,w);
            }
        }
    }
    private static void resetAllPurchaseLimits(boolean rebase)throws Exception{
        if(directory==null)throw new IllegalStateException("Shop bank is not loaded");
        long now=System.currentTimeMillis();long start=ShopDefaults86.weekStart(now);
        if(BankStore67.shared()){BankStore67.updateAll(w->{WishShopLimits.migrate(w,now);w.weeklyPurchases=new HashMap<>();if(!rebase)w.wishPurchases.clear();if(rebase)w.purchaseWeekStart=start;});return;}
        Set<UUID> cached=new HashSet<>();
        for(var e:wallets.entrySet()){
            Wallet w=e.getValue();if(w.weeklyPurchases==null)w.weeklyPurchases=new HashMap<>();WishShopLimits.migrate(w,now);w.weeklyPurchases.clear();if(!rebase)w.wishPurchases.clear();if(rebase)w.purchaseWeekStart=start;
            BankStore67.write(directory.resolve(e.getKey()+".json"),w);cached.add(e.getKey());
        }
        if(Files.exists(directory))try(var stream=Files.list(directory)){
            for(Path file:stream.filter(f->f.getFileName().toString().endsWith(".json")).toList()){
                String name=file.getFileName().toString();String raw=name.substring(0,name.length()-5);UUID id;
                try{id=UUID.fromString(raw);}catch(Exception ignored){continue;}if(cached.contains(id))continue;
                Wallet w=BankStore67.read(file);if(w.weeklyPurchases==null)w.weeklyPurchases=new HashMap<>();WishShopLimits.migrate(w,now);w.weeklyPurchases.clear();if(!rebase)w.wishPurchases.clear();if(rebase)w.purchaseWeekStart=start;BankStore67.write(file,w);
            }
        }
    }
    private static void loadShop(){try{
        offers=new ArrayList<>();
        if(Files.exists(shopFile)){
            offers=decodeShop(Files.readString(shopFile));
        }
        atomic(shopFile,JSON.toJson(offers));
    }catch(Exception e){offers=new ArrayList<>();ServerUtils.INSTANCE.getLOGGER().error("Shop config invalid; custom shop offers disabled until corrected",e);}}

    static String shopSettingsJson(){return JSON.toJson(offers);}
    static void applySharedShop(String json){offers=decodeShop(json);}

    private static List<Offer> decodeShop(String json){
            List<Offer> result=new ArrayList<>();
            Offer[] loaded=JSON.fromJson(json,Offer[].class);if(loaded==null||loaded.length>64)throw new IllegalArgumentException("Invalid shop");
            Set<String> builtinIds=new HashSet<>();for(Offer b:ShopDefaults86.builtins())builtinIds.add(b.id);
            Set<String> ids=new HashSet<>();
            for(Offer o:loaded){
                if(o==null)continue;
                // 3.7.86 migrates the old one-off Potential Prism into the new built-in catalogue.
                if(o.id.equals("iv_prism")||o.id.startsWith("builtin_")||builtinIds.contains(o.id)||o.id.startsWith("limited_"))continue;
                o.builtin=false;o.wishOffer=false;o.rotatingLimited=false;o.endsAtEpochMs=0;o.bannerName="";o.remaining=-1;
                validate(o);if(o.kind.equals("POKEMON")&&o.statMode.equals("EXACT")){Pokemon resolved=ShopPokemon69.create(o);ShopPokemon69.validatePokemon(o,resolved);ShopPokemon69.exact(o,resolved);}if(!ids.add(o.id))throw new IllegalArgumentException("Duplicate offer ID");result.add(o);
            }
            return result;
    }
    private static void saveShop(List<Offer> updated)throws Exception{
        String json=JSON.toJson(updated);
        if(SettingsSync.shared("shop"))SettingsSync.save("shop",json);
        else{atomic(shopFile,json);offers=updated;}
    }
    private static void validateReward(Offer o){validate(o);if(o.kind.equals("ITEM")){net.minecraft.resources.ResourceLocation id=net.minecraft.resources.ResourceLocation.parse(o.value);if(!net.minecraft.core.registries.BuiltInRegistries.ITEM.containsKey(id)||net.minecraft.core.registries.BuiltInRegistries.ITEM.get(id)==net.minecraft.world.item.Items.AIR)throw new IllegalArgumentException("Unknown item ID");}else{if(!GachaProfiles.usesPokemon())throw new IllegalArgumentException("Pokemon offers require Cobblemon.");Pokemon test=ShopPokemon69.create(o);ShopPokemon69.validatePokemon(o,test);}}
    private static void usePotentialPrism(net.minecraft.server.level.ServerPlayer p,String pokemonId){
        PotentialPrismSettings cfg=PotentialPrismRules25.settings();if(!cfg.enabled)throw new IllegalArgumentException("Potential Prism use is disabled on this server.");
        long now=System.currentTimeMillis();Wallet w=wallet(p);PotentialPrismRules25.normalizeUse(w,now);
        if(!PotentialPrismRules25.canUse(w,now)){String period=cfg.useLimitPeriod.equals("MONTHLY")?"monthly":"weekly";throw new IllegalArgumentException("Potential Prism "+period+" use limit reached.");}
        Pokemon chosen=null;for(Pokemon pokemon:Cobblemon.INSTANCE.getStorage().getParty(p))if(pokemon.getUuid().toString().equals(pokemonId))chosen=pokemon;
        if(chosen==null)throw new IllegalArgumentException("Pokemon must be in your party.");
        if(carried(p,IV_PRISM)<cfg.prismsPerUse)throw new IllegalArgumentException("You need "+cfg.prismsPerUse+" Potential Prism"+(cfg.prismsPerUse==1?"":"s")+".");
        int[] before=ivs(chosen);List<Integer> stats=PotentialPrismRules25.chooseStats(before);
        if(stats.isEmpty())throw new IllegalArgumentException("This Pokemon has no IV below the server target of "+cfg.targetIv+". No prism consumed.");
        String oldKind=w.prismUsePeriod;long oldStart=w.prismUsePeriodStart;int oldUses=w.prismUseCount;boolean consumed=false;
        try{
            consume(p,IV_PRISM,cfg.prismsPerUse);consumed=true;
            StringJoiner changed=new StringJoiner(", ");
            for(int stat:stats){int old=before[stat];PrismPokemonStats.set(chosen, stat, cfg.targetIv);changed.add(PrismPokemonStats.name(stat)+": "+old+" -> "+cfg.targetIv);}
            PotentialPrismRules25.incrementUse(w,now);save(p,w);
            int remaining=PotentialPrismRules25.remainingUses(w,now);String suffix=remaining<0?"":(" | Uses remaining this "+(cfg.useLimitPeriod.equals("MONTHLY")?"month":"week")+": "+remaining);
            send(p,"IV",changed+suffix);
        }catch(RuntimeException ex){
            for(int stat:stats)try{PrismPokemonStats.set(chosen, stat, before[stat]);}catch(Exception ignored){}
            w.prismUsePeriod=oldKind;w.prismUsePeriodStart=oldStart;w.prismUseCount=oldUses;
            if(consumed)try{give(p,IV_PRISM,cfg.prismsPerUse);}catch(Exception ignored){}
            try{save(p,w);}catch(Exception ignored){}
            throw ex;
        }
    }
    private static void request(net.minecraft.server.level.ServerPlayer p,String json){
        String mode="SHOP";
        try{
            if(json.length()>4096)return;Request r=JSON.fromJson(json,Request.class);if(r==null||r.action==null)return;
            mode=Set.of("EDIT","SAVE","DELETE","AUTO_SAVE","RESET_LIMITS").contains(r.action)?"EDIT":Set.of("PRISM_ADMIN","PRISM_SAVE","PRISM_RESET_USES").contains(r.action)?"PRISM_ADMIN":r.action.equals("IV")?"IV":"SHOP";
            if(Set.of("CONVERT","BUY","SAVE","DELETE","IV","AUTO_SAVE","RESET_LIMITS","PRISM_SAVE","PRISM_RESET_USES").contains(r.action)){
                if(r.nonce==null||!r.nonce.equals(tickets.remove(p.getUUID())))throw new IllegalArgumentException("This request expired. Please try again.");
            }
            if((mode.equals("EDIT")||mode.equals("PRISM_ADMIN"))&&!p.hasPermissions(2))throw new IllegalArgumentException("Only server operators can change these settings.");
            if(Set.of("SAVE","DELETE","BUY","AUTO_SAVE","RESET_LIMITS","PRISM_SAVE","IV").contains(r.action)
                    &&!r.nonce.startsWith(SettingsSync.shopRevisionPrefix())){
                throw new IllegalArgumentException("Network shop changed. Reopen the shop and review the latest offers.");
            }
            switch(r.action){
                case "CONVERT" -> {if(!Pity28.enabled(Pity28.settings(),WishKind27.parse(r.wishType)))throw new IllegalArgumentException("Extra wish types are disabled.");WishKind27.parse(r.wishType).convert(wallet(p),r.amount,w->save(p,w));WishTypes27.sync(p);send(p,"SHOP","Converted "+((long)r.amount*Wishstone17.RATE)+" Wishstone into "+r.amount+" banked "+WishKind27.parse(r.wishType).label+"(es).");return;}
                case "BUY" -> {long now=System.currentTimeMillis();Offer o=ShopDefaults86.playerOffers(offers,wallet(p),now).stream().filter(x->x.id.equals(r.id)&&Pity28.offerEnabled(Pity28.settings(),x)&&(GachaProfiles.usesPokemon()||x.kind.equals("ITEM"))).findFirst().orElseThrow(()->new IllegalArgumentException("Offer unavailable or expired"));
                    if(o.rotatingLimited&&o.endsAtEpochMs<=now)throw new IllegalArgumentException("That limited banner has ended.");validateReward(o);
                    Pokemon pokemon=null;if(o.kind.equals("POKEMON")){pokemon=ShopPokemon69.create(o);}
                    if(!payOffer(p,o))throw new IllegalArgumentException("Not enough "+o.currency.toLowerCase()+".");
                    if(pokemon!=null){if(!Cobblemon.INSTANCE.getStorage().getParty(p).add(pokemon)){give(p,currencyItem(o.currency),o.price);rollbackOfferLimit(p,o);throw new IllegalArgumentException("Pokemon storage is full. Price refunded.");}}
                    else give(p,net.minecraft.core.registries.BuiltInRegistries.ITEM.get(net.minecraft.resources.ResourceLocation.parse(o.value)),o.quantity);
                    send(p,"SHOP","Purchased "+o.name,pokemon==null?null:ShopPokemon69.receipt(o,pokemon));return;
                }
                case "SAVE" -> {if(r.offer==null||r.offer.id.startsWith("builtin_")||r.offer.id.startsWith("limited_"))throw new IllegalArgumentException("That ID is reserved by the built-in exchange.");r.offer.builtin=false;r.offer.wishOffer=false;r.offer.rotatingLimited=false;r.offer.endsAtEpochMs=0;r.offer.bannerName="";r.offer.remaining=-1;validateReward(r.offer);if(r.offer.kind.equals("POKEMON")&&r.offer.statMode.equals("EXACT"))ShopPokemon69.exact(r.offer,ShopPokemon69.create(r.offer));List<Offer> updated=new ArrayList<>(offers);updated.removeIf(x->x.id.equals(r.offer.id));updated.add(r.offer);if(updated.size()>64)throw new IllegalArgumentException("Maximum 64 custom offers");saveShop(updated);send(p,"EDIT","Offer saved");return;}
                case "DELETE" -> {List<Offer> updated=new ArrayList<>(offers);updated.removeIf(x->x.id.equals(r.id));saveShop(updated);send(p,"EDIT","Offer deleted: "+SettingsSync.scope("shop"));return;}
                case "AUTO_SAVE" -> {if(r.autoShop==null)throw new IllegalArgumentException("Missing auto shop settings.");AutoShopSettings before=ShopDefaults86.settings();saveAutoShop(r.autoShop);String msg=SettingsSync.shared("auto-shop")?"Auto shop settings saved for the network.":before.weeklyResetDay==ShopDefaults86.settings().weeklyResetDay?"Auto shop settings saved.":"Auto shop settings saved. Other weekly shop limits restarted. Wish purchases are recalculated for the new cycle.";send(p,"EDIT",msg);return;}
                case "RESET_LIMITS" -> {resetAllPurchaseLimits(false);send(p,"EDIT","Everyone's shop purchase limits were reset. The refresh timer was not changed.");return;}
                case "PRISM_SAVE" -> {if(r.prismSettings==null)throw new IllegalArgumentException("Missing Potential Prism settings.");savePrismSettings(r.prismSettings);send(p,"PRISM_ADMIN","Potential Prism settings saved.");return;}
                case "PRISM_RESET_USES" -> {resetAllPrismUses();send(p,"PRISM_ADMIN","Everyone's Potential Prism use counts were reset.");return;}
                case "IV" -> {if(!GachaProfiles.usesPokemon())throw new IllegalArgumentException("Potential Prisms require Cobblemon.");usePotentialPrism(p,r.id);return;}
                case "OPEN","EDIT","PRISM_ADMIN" -> {}
                default -> throw new IllegalArgumentException("Unknown shop action");
            }
            send(p,mode,"");
        }catch(Exception e){send(p,p.hasPermissions(2)?mode:mode.equals("IV")?"IV":"SHOP",e instanceof IllegalArgumentException?e.getMessage():"Operation failed. See server log.");if(!(e instanceof IllegalArgumentException))ServerUtils.INSTANCE.getLOGGER().error("Shop action failed",e);}
    }
    private static int[] ivs(Pokemon pokemon){int[] result=new int[6];for(int i=0;i<6;i++)result[i]=PrismPokemonStats.get(pokemon, i);return result;}
    private static void send(net.minecraft.server.level.ServerPlayer p,String mode,String message){send(p,mode,message,null);}
    private static void send(net.minecraft.server.level.ServerPlayer p,String mode,String message,Purchase purchase){State s=new State();s.pokemonAvailable=GachaProfiles.usesPokemon();long now=System.currentTimeMillis();Wallet w=wallet(p);if(PotentialPrismRules25.normalizeUse(w,now))try{save(p,w);}catch(Exception e){ServerUtils.INSTANCE.getLOGGER().error("Could not persist Potential Prism period rollover",e);}
        s.regularWishOnly=Pity28.settings().regularWishOnly;s.purchase=purchase;s.mode=mode;s.message=mode.equals("EDIT")&&message.isEmpty()?"Shop offers: "+SettingsSync.scope("shop")+" / Auto shop: "+SettingsSync.scope("auto-shop"):message;s.admin=p.hasPermissions(2);s.nonce=SettingsSync.shopRevisionPrefix()+UUID.randomUUID();tickets.put(p.getUUID(),s.nonce);s.wishes=countWishes(p);s.bankedWishes=w.wishes;for(var kind:WishKind27.values())s.wishBanks.put(kind.name(),kind.balance(w));WishTypes27.sync(p);s.wishstone=w.wishstone;s.wishlight=balance(p,"WISHLIGHT");s.wishprism=balance(p,"WISHPRISM");s.serverEpochMs=now;s.weeklyResetAtEpochMs=ShopDefaults86.nextReset(now);s.autoShop=ShopDefaults86.settings();s.wishResetAtEpochMs=WishShopLimits.nextReset(s.autoShop,now);s.prismSettings=PotentialPrismRules25.settings();s.prismUsesThisPeriod=w.prismUseCount;s.prismUsesRemaining=PotentialPrismRules25.remainingUses(w,now);s.prismUseResetAtEpochMs=PotentialPrismRules25.nextUseReset(now);s.offers=(mode.equals("EDIT")?new ArrayList<>(offers):ShopDefaults86.playerOffers(offers,w,now)).stream().filter(o->Pity28.offerEnabled(Pity28.settings(),o)).filter(o->GachaProfiles.usesPokemon() || o.kind.equals("ITEM")).toList();
        if(mode.equals("IV") && GachaProfiles.usesPokemon())for(Pokemon pokemon:Cobblemon.INSTANCE.getStorage().getParty(p)){PartyEntry e=new PartyEntry();e.uuid=pokemon.getUuid().toString();e.name=pokemon.getSpecies().getName();e.ivs=ivs(pokemon);s.party.add(e);}
        ServerPlayNetworking.send(p,new ShopState67(JSON.toJson(s)));
    }
}

