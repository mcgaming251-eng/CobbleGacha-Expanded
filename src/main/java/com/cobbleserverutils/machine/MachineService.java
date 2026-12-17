package com.cobbleserverutils.machine;

import net.minecraft.core.*;
import net.minecraft.nbt.*;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.*;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.network.chat.Component;
import java.util.*;
import java.nio.file.Path;

/** All edits, transfers, rolls and collections run on the server thread. */
public final class MachineService {
    private static final Map<ServerPlayer,Session> SESSIONS=new WeakHashMap<>();
    private static final Map<UUID,Long> PIN_NEXT=new HashMap<>();
    private static final Set<String> POKEMON_SECTIONS = Set.of("POKEMON","POKEMON_MEMBERS","SPECIES");
    private static final Set<String> POKEMON_ACTIONS = Set.of("PICKER_GROUPS","EXPAND_GROUP","ADD_POKEMON",
        "CREATE_POKEMON","PREVIEW_POKEMON","POKEMON_OPTIONS","GROUP");
    private static final class Session {
        final String nonce=UUID.randomUUID().toString();final MachineEntity machine;final boolean rear;
        boolean unlocked,pickerGrouped;String pokemonFocus="",section="MAIN",query="";
        MachineWire.Row customPreview;List<String> options=new ArrayList<>();int page;long expires;
        Session(MachineEntity m,boolean rear){machine=m;this.rear=rear;}
    }
    public static void open(ServerPlayer p,MachineEntity machine,boolean rear) {
        if(machine.brokenData){p.sendSystemMessage(Component.literal("Machine data could not be loaded. Ask an operator to recover it."));return;}
        Session s=new Session(machine,rear);s.unlocked=rear && com.cobbleserverutils.economy.ModPermissions.has(p,"machines.manage") && machine.ledger.mode!=MachineLedger.Mode.USER;
        SESSIONS.put(p,s);send(p,s,"");
    }
    public static String stack(ItemStack item,HolderLookup.Provider registries) {return item.save(registries).toString();}
    static {
        MachineLedger.inMode=r->r.kind==MachineLedger.Kind.POKEMON?com.cobbleserverutils.mode.GachaProfiles.usesPokemon()
            :com.cobbleserverutils.mode.GachaProfiles.usesCompanions()||!com.cobbleserverutils.mode.ModeRules.companionData(r.payload);
    }
    public static ItemStack stack(String data,HolderLookup.Provider registries) {
        try{return ItemStack.parse(registries,TagParser.parseTag(data)).orElseThrow();}
        catch(Exception ex){throw new IllegalArgumentException("Stored item data is invalid",ex);}
    }
    private static MachineTemplates templates(ServerPlayer p) {return new MachineTemplates(p.server.getServerDirectory().resolve("config/cobblegacha"));}
    private static boolean valid(ServerPlayer p,Session s) {
        var m=s.machine;
        return p.isAlive() && m.getLevel()==p.level() && !m.isRemoved() && p.distanceToSqr(m.getBlockPos().getCenter())<=64 && p.level().getBlockEntity(m.getBlockPos())==m;
    }
    public static void request(ServerPlayer p,String json) {
        MachineWire.Request global;try{global=MachineWire.JSON.fromJson(json,MachineWire.Request.class);}catch(Exception ex){return;}
        if(global==null||global.action==null)return;
        if(RewardStats.handle(p,global)||ServerSettings.handle(p,global)||Constellations.handle(p,global)||Goggles.handle(p,global)||ActivityLog.handle(p,global)||com.cobbleserverutils.mode.GachaProfiles.handle(p,global)||com.cobbleserverutils.mode.CardCollection.handle(p,global)||com.cobbleserverutils.mode.BannerSets.handle(p,global)||BannerSchedule.handle(p,global)||EventManager.handle(p,global)||BannerSimulation.handle(p,global)||MachineAdmin.handle(p,global)||BannerTuning.handle(p,global))return;
        Session s=SESSIONS.get(p);if(s==null)return;
        try {
            MachineWire.Request r=MachineWire.JSON.fromJson(json,MachineWire.Request.class);
            if(r!=null && "CLOSE".equals(r.action)){if(s.nonce.equals(r.session))SESSIONS.remove(p);return;}
            if(r==null || !s.nonce.equals(r.session) || !valid(p,s) || p.serverLevel().getGameTime()>s.expires)throw new SecurityException("Machine session expired. Open the panel again.");
            var m=s.machine;var l=m.ledger;
            if (!com.cobbleserverutils.mode.GachaProfiles.usesPokemon() &&
                (POKEMON_ACTIONS.contains(r.action) || ("SECTION".equals(r.action) && POKEMON_SECTIONS.contains(r.value)))) {
                throw new IllegalStateException("Pokemon controls require Cobblemon.");
            }
            if(r.action.equals("CLOSE")){SESSIONS.remove(p);return;}
            if(r.action.equals("SECTION")){s.section=Set.of("MAIN","STOCK","ITEMS","REGISTRY","TOKENS","PROCEEDS","POKEMON","POKEMON_MEMBERS","SPECIES","TEMPLATES","PAYMENT","LOOT").contains(r.value)?r.value:"MAIN";s.query=r.query;s.page=0;if(r.value.equals("POKEMON"))s.pokemonFocus="";}
            else if(r.action.equals("PAGE")){s.page=Math.max(0,Math.min(10000,r.page));}
            else if(r.action.equals("SEARCH")){s.query=r.query;s.page=0;}
            else if(r.action.equals("PICKER_GROUPS")){editor(p,s);s.pickerGrouped=r.group;s.section="POKEMON";s.pokemonFocus="";s.page=0;}
            else if(r.action.equals("EXPAND_GROUP")){editor(p,s);s.pokemonFocus=r.value;s.section="POKEMON_MEMBERS";s.page=0;}
            else if(r.action.equals("SETUP")) {
                if(!s.rear)throw new SecurityException("Use the rear service vent");
                if(l.owner!=null && !l.owner.equals(p.getUUID()) && !com.cobbleserverutils.economy.ModPermissions.has(p,"machines.manage"))throw new SecurityException("Only the player who placed this machine may set it up");
                l.configure(p.getUUID(),com.cobbleserverutils.economy.ModPermissions.has(p,"machines.manage"),MachineLedger.Mode.valueOf(r.value),r.id);s.unlocked=true;
            } else if(r.action.equals("UNLOCK")) {
                if(!s.rear)throw new SecurityException("Use the rear service vent");
                long now=System.currentTimeMillis();if(PIN_NEXT.getOrDefault(p.getUUID(),0L)>now)throw new IllegalArgumentException("Wait before trying another PIN");
                if(!(l.mode==MachineLedger.Mode.USER?l.ownerPin(p.getUUID(),r.value):l.mayEdit(p.getUUID(),com.cobbleserverutils.economy.ModPermissions.has(p,"machines.manage"),r.value))){PIN_NEXT.put(p.getUUID(),now+2000);throw new SecurityException("Incorrect PIN or machine owner");}PIN_NEXT.remove(p.getUUID());s.unlocked=true;
            } else if(r.action.equals("OP_UNLOCK")){if(!s.rear||!com.cobbleserverutils.economy.ModPermissions.has(p,"machines.manage"))throw new SecurityException("Operator permission required");s.unlocked=true;
            } else if(r.action.equals("PLAY")) {play(p,m);if(l.mode==MachineLedger.Mode.GACHA_UI){SESSIONS.remove(p);return;}}
            else if(r.action.equals("MODE")) {
                editor(p,s);l.changeMode(p.getUUID(),com.cobbleserverutils.economy.ModPermissions.has(p,"machines.manage"),MachineLedger.Mode.valueOf(r.value),r.id);
                s.section="MAIN";s.query="";s.page=0;
            }
            else if(r.action.equals("COLLECT")){collect(p,m);}
            else if(!r.action.equals("REFRESH")) {
                editor(p,s);
                if(l.pending!=null)throw new IllegalStateException("Collect the pending reward before editing");
                switch(r.action) {
                    case "PAYMENT", "PAYMENT_ID" -> {
                        ItemStack token=r.action.equals("PAYMENT_ID")?parseItem(p,r.value,1):p.getMainHandItem();
                        if(token.isEmpty())throw new IllegalArgumentException("Choose a payment item or hold it in your main hand");
                        if(l.proceeds!=0 && !ItemStack.isSameItemSameComponents(token,stack(l.payment,p.registryAccess())))throw new IllegalStateException("Withdraw stored payments before changing the token item");
                        l.payment=stack(token.copyWithCount(1),p.registryAccess());l.paymentCount=Math.clamp(r.amount,1,4096);
                        s.section="PAYMENT";s.query="";s.page=0;
                    }
                    case "PIN" -> {if(l.mode!=MachineLedger.Mode.USER)throw new IllegalStateException("PINs are for user machines");l.changePin(p.getUUID(),com.cobbleserverutils.economy.ModPermissions.has(p,"machines.manage"),r.id,r.value);}
                    case "ADD_ITEM" -> addItem(p,m,r);
                    case "ADD_POKEMON" -> addPokemon(p,m,r);
                    case "CREATE_ITEM" -> {
                        if(l.mode!=MachineLedger.Mode.ADMIN)throw new SecurityException("Admin mode required");
                        ItemStack item=parseItem(p,r.value,Math.clamp(r.amount,1,64));
                        if(item.getCount()>item.getMaxStackSize())throw new IllegalArgumentException("Prize quantity exceeds this item stack limit");
                        addReward(m,item,null,Math.clamp(r.weight,.000001,1000000),false,p);s.section="LOOT";s.query="";s.page=0;
                    }
                    case "CREATE_POKEMON" -> {
                        if(l.mode!=MachineLedger.Mode.ADMIN)throw new SecurityException("Admin mode required");
                        var mon=r.pokemon==null?MachinePokemon.create(r.value):MachinePokemon.create(r.pokemon);addReward(m,null,mon,Math.clamp(r.weight,.000001,1000000),r.group,p);s.section="LOOT";s.query="";s.page=0;
                    }
                    case "PREVIEW_POKEMON", "POKEMON_OPTIONS" -> {
                        if(l.mode!=MachineLedger.Mode.ADMIN)throw new SecurityException("Only admin machines can generate Pokemon");
                        if(r.action.equals("POKEMON_OPTIONS"))s.options=MachinePokemon.options(r.pokemon,r.value);
                        else {var mon=MachinePokemon.create(r.pokemon);var row=new MachineWire.Row();row.label=mon.getSpecies().getName();row.pokemon=true;row.icon=stack(MachinePokemon.icon(mon),p.registryAccess());row.stats=MachinePokemon.stats(mon);row.detail=MachinePokemon.details(mon);s.customPreview=row;}
                    }
                    case "SUPPLY" -> l.setSupply(entry(l,r.id),r.limit,r.value,System.currentTimeMillis());
                    case "RESTOCK" -> l.restock(entry(l,r.id),System.currentTimeMillis());
                    case "DUPLICATE" -> duplicate(p,m);
                    case "QUANTITY" -> {
                        if(l.mode!=MachineLedger.Mode.ADMIN)throw new SecurityException("Only unlimited admin prizes can change quantity");
                        var e=entry(l,r.id);if(e.kind!=MachineLedger.Kind.ITEM)throw new IllegalArgumentException("Pokemon prizes are awarded individually");
                        var item=stack(e.payload,p.registryAccess());if(r.amount<1||r.amount>item.getMaxStackSize())throw new IllegalArgumentException("Quantity must be between 1 and "+item.getMaxStackSize());
                        item.setCount(r.amount);e.quantity=r.amount;e.payload=stack(item,p.registryAccess());e.icon=e.payload;
                    }
                    case "WEIGHT" -> {var entry=entry(l,r.id);if(!Double.isFinite(r.weight)||r.weight<0||r.weight>1000000)throw new IllegalArgumentException("Weight must be between 0 and 1000000");entry.weight=r.weight;}
                    case "GROUP" -> {var selected=entry(l,r.id);if(selected.kind!=MachineLedger.Kind.POKEMON)throw new IllegalArgumentException("Select a Pokemon reward");String identity=pokemonGroup(p,selected);for(var e:l.rewards)if(e.kind==MachineLedger.Kind.POKEMON && pokemonGroup(p,e).equals(identity))e.grouping=r.group?identity:"";}
                    case "REMOVE" -> {var e=entry(l,r.id);if(!e.stock.isEmpty())throw new IllegalStateException("Withdraw every stocked reward before removing its row");l.rewards.remove(e);}
                    case "WITHDRAW" -> withdraw(p,m,entry(l,r.id));
                    case "PROCEEDS" -> withdrawProceeds(p,m);
                    case "SAVE_TEMPLATE" -> templates(p).saveAuthorized(p.getUUID(),com.cobbleserverutils.economy.ModPermissions.has(p,"machines.manage"),l,r.value,r.group);
                    case "LOAD_TEMPLATE" -> {
                        var t=templates(p).load(p.getUUID(),com.cobbleserverutils.economy.ModPermissions.has(p,"machines.manage"),r.value,r.group);
                        // Authorization was checked against the live session; template application still refuses stocked tables.
                        apply(l,t);
                    }
                    case "DELETE_TEMPLATE" -> templates(p).delete(p.getUUID(),com.cobbleserverutils.economy.ModPermissions.has(p,"machines.manage"),r.value,r.group);
                    default -> throw new IllegalArgumentException("Unknown machine action");
                }
            }
            m.changed();send(p,s,switch(r.action){
                case "CREATE_ITEM","CREATE_POKEMON" -> "Reward added to this machine's loot table.";
                case "ADD_ITEM","ADD_POKEMON" -> l.mode==MachineLedger.Mode.ADMIN?"Reward copied into this machine's loot table.":"Stock transferred into this machine.";
                case "PAYMENT","PAYMENT_ID" -> "Payment item and quantity saved.";
                case "QUANTITY" -> "Prize quantity saved.";
                case "SUPPLY" -> "Stock limit and restock schedule saved.";
                case "RESTOCK" -> "Reward stock refreshed.";
                case "SAVE_TEMPLATE" -> "Machine saved as template.";
                case "DUPLICATE" -> "Configuration copy added to your inventory. Deposited resources were not copied.";
                default -> "";
            });
        }catch(Exception ex){send(p,s,ex.getMessage()==null?"Machine operation failed":ex.getMessage());}
    }
    private static ItemStack parseItem(ServerPlayer p,String raw,int count) throws Exception {
        var reader=new com.mojang.brigadier.StringReader(raw.trim());
        var input=net.minecraft.commands.arguments.item.ItemArgument.item(net.minecraft.commands.CommandBuildContext.simple(p.registryAccess(),p.server.getWorldData().enabledFeatures())).parse(reader);
        reader.skipWhitespace();if(reader.canRead())throw new IllegalArgumentException("Use an item ID with optional [components]");
        var result=input.createItemStack(count,false);
        if(result.isEmpty())throw new IllegalArgumentException("Air cannot be a payment or prize");
        return result;
    }
    private static void apply(MachineLedger l,MachineLedger t) {
        if(l.rewards.stream().anyMatch(e->!e.stock.isEmpty()))throw new IllegalStateException("Withdraw all stock before loading a template");
        if(l.proceeds!=0 && !l.payment.equals(t.payment))throw new IllegalStateException("Withdraw payments first");
        l.payment=t.payment;l.paymentCount=t.paymentCount;l.rewards=new ArrayList<>();for(var e:t.rewards){var c=e.copy();c.id=UUID.randomUUID();c.stock.clear();c.remaining=c.limit;c.nextRestock=0;l.rewards.add(c);}
    }
    private static void editor(ServerPlayer p,Session s) {
        if(!s.rear || !s.unlocked)throw new SecurityException("Unlock the rear service panel first");
        var l=s.machine.ledger;
        if(l.mode==MachineLedger.Mode.ADMIN || l.mode==MachineLedger.Mode.GACHA_UI){if(!com.cobbleserverutils.economy.ModPermissions.has(p,"machines.manage"))throw new SecurityException("Operator permission required");}
        else if(l.mode!=MachineLedger.Mode.USER || (!com.cobbleserverutils.economy.ModPermissions.has(p,"machines.manage") && !p.getUUID().equals(l.owner)))throw new SecurityException("Machine owner required");
    }
    private static MachineLedger.Reward entry(MachineLedger l,String id) {return l.rewards.stream().filter(e->e.id.toString().equals(id)).findFirst().orElseThrow(()->new IllegalArgumentException("Reward no longer exists"));}
    private static void addItem(ServerPlayer p,MachineEntity m,MachineWire.Request r) {
        int slot=Integer.parseInt(r.id);if(slot<0||slot>=36)throw new IllegalArgumentException("Invalid inventory slot");
        ItemStack source=p.getInventory().getItem(slot);int amount=Math.clamp(r.amount,1,64);
        if(source.isEmpty()||source.getCount()<amount)throw new IllegalArgumentException("Not enough items in that slot");
        if(amount>source.getMaxStackSize())throw new IllegalArgumentException("Prize quantity exceeds this item stack limit");
        ItemStack prize=source.copyWithCount(amount);if(!Double.isFinite(r.weight)||r.weight<=0||r.weight>1000000)throw new IllegalArgumentException("Choose a positive weight");
        addReward(m,prize,null,r.weight,false,p);
        if(m.ledger.mode==MachineLedger.Mode.USER)source.shrink(amount);
        p.getInventory().setChanged();p.containerMenu.broadcastChanges();
    }
    private static void addPokemon(ServerPlayer p,MachineEntity m,MachineWire.Request r) {
        if(com.cobblemon.mod.common.battles.BattleRegistry.getBattleByParticipatingPlayer(p)!=null)throw new IllegalStateException("Finish your Pokemon battle before transferring stock");
        var chosen=MachinePokemon.available(p).stream().filter(e->e.pokemon().getUuid().toString().equals(r.id)).findFirst().orElseThrow(()->new IllegalArgumentException("Pokemon no longer in your storage"));
        var mon=chosen.pokemon();
        if(!Double.isFinite(r.weight)||r.weight<=0||r.weight>1000000)throw new IllegalArgumentException("Choose a positive reward weight");
        if(mon.getTetheringId()!=null || mon.isBattleClone() || !mon.getState().getClass().getSimpleName().contains("Inactive"))throw new IllegalArgumentException("Recall this Pokemon and finish any battle first");
        if(m.ledger.rewards.size()>=256)throw new IllegalStateException("Machine loot table is full");
        // Serialize before removal, so an unsupported Pokemon cannot disappear during import.
        MachinePokemon.save(p,mon);
        if(m.ledger.mode==MachineLedger.Mode.USER && !chosen.store().remove(mon))throw new IllegalStateException("Pokemon could not be transferred");
        try{addReward(m,null,mon,r.weight,r.group,p);}
        catch(RuntimeException ex){if(m.ledger.mode==MachineLedger.Mode.USER)chosen.store().add(mon);throw ex;}
    }
    private static String pokemonGroup(ServerPlayer p,MachineLedger.Reward e) throws Exception {if(e.kind!=MachineLedger.Kind.POKEMON)return "";return MachinePokemon.identity(MachinePokemon.read(p,e.payload,false));}
    private static void addReward(MachineEntity m,ItemStack item,com.cobblemon.mod.common.pokemon.Pokemon mon,double weight,boolean group,ServerPlayer p) {
        if(!Double.isFinite(weight)||weight<=0||weight>1000000)throw new IllegalArgumentException("Choose a positive finite reward weight");
        if(m.ledger.rewards.size()>=256)throw new IllegalStateException("Maximum 256 reward rows");
        var e=new MachineLedger.Reward();e.weight=weight;
        if(mon!=null){e.kind=MachineLedger.Kind.POKEMON;e.label=mon.getSpecies().getName();e.payload=MachinePokemon.save(p,mon);e.stats=MachinePokemon.stats(mon);e.icon=stack(MachinePokemon.icon(mon),p.registryAccess());e.detail=MachinePokemon.details(mon);e.grouping=group?MachinePokemon.identity(mon):"";}
        else{e.payload=stack(item,p.registryAccess());e.label=item.getHoverName().getString();e.quantity=item.getCount();e.icon=e.payload;}
        if(mon!=null && group)for(var existing:m.ledger.rewards)if(existing.kind==MachineLedger.Kind.POKEMON)try{if(pokemonGroup(p,existing).equals(e.grouping))existing.grouping=e.grouping;}catch(Exception ignored){}
        if(m.ledger.mode==MachineLedger.Mode.USER)e.stock.add(e.payload);
        // Identical item prizes share a row; Pokemon stay independent internally so stats are never lost.
        if(mon==null){var existing=m.ledger.rewards.stream().filter(x->x.kind==e.kind&&x.payload.equals(e.payload)).findFirst();if(existing.isPresent()){existing.get().stock.addAll(e.stock);return;}}
        m.ledger.rewards.add(e);
    }
    public static void play(ServerPlayer p,MachineEntity m) {
        var l=m.ledger;
        if(l.refreshStock(System.currentTimeMillis()))m.changed();
        if(l.pending!=null){collect(p,m);return;}
        if(!MachineAdmin.enabled(m))throw new IllegalStateException("This machine is disabled. Paid prizes can still be collected.");
        if(l.mode==MachineLedger.Mode.GACHA_UI){p.server.getCommands().performPrefixedCommand(p.createCommandSourceStack(),"gacha");return;}
        if(l.pending!=null){collect(p,m);return;}
        if(l.payment.isBlank())throw new IllegalStateException("This machine has no payment token configured yet");
        ItemStack payment=stack(l.payment,p.registryAccess());int count=0;
        for(int i=0;i<36;i++){var s=p.getInventory().getItem(i);if(ItemStack.isSameItemSameComponents(s,payment))count+=s.getCount();}
        if(count<l.paymentCount)throw new IllegalStateException("Requires "+l.paymentCount+" x "+payment.getHoverName().getString());
        if(l.proceeds>Long.MAX_VALUE-l.paymentCount)throw new IllegalStateException("Machine payment storage is full");
        var reserved=l.reserve(p.getUUID(),p.serverLevel().getGameTime(),p.getRandom().nextDouble());
        try {
            if(reserved.kind==MachineLedger.Kind.ITEM){var prize=stack(reserved.payload,p.registryAccess());if(prize.isEmpty()||prize.getCount()>prize.getMaxStackSize())throw new IllegalStateException("Invalid stored item prize");}
            else MachinePokemon.read(p,reserved.payload,false);
        }catch(Exception ex){l.cancel(reserved);m.changed();throw new IllegalStateException("Stored reward cannot be restored; no payment was taken",ex);}
        int left=l.paymentCount;
        for(int i=0;i<36 && left>0;i++){var s=p.getInventory().getItem(i);if(ItemStack.isSameItemSameComponents(s,payment)){int n=Math.min(left,s.getCount());s.shrink(n);left-=n;}}
        l.proceeds+=l.paymentCount;p.getInventory().setChanged();p.containerMenu.broadcastChanges();m.dispense();m.changed();
        // Owners could play their own machine for free.
        if(!p.getUUID().equals(l.owner))p.server.tell(new net.minecraft.server.TickTask(p.server.getTickCount(),()->com.cobbleserverutils.quest.QuestGoals.count(p,"PLAY_MACHINE",java.util.Map.of(),1)));
    }
    public static void collect(ServerPlayer p,MachineEntity m) {
        var l=m.ledger;var reward=l.collectible(p.getUUID(),com.cobbleserverutils.economy.ModPermissions.has(p,"machines.manage"),p.serverLevel().getGameTime());
        try {
            if(reward.kind==MachineLedger.Kind.ITEM){ItemStack prize=stack(reward.payload,p.registryAccess());if(!give(p,prize))throw new IllegalStateException("Make room in your inventory, then collect again");}
            else if(!MachinePokemon.deliver(p,MachinePokemon.read(p,reward.payload,l.mode==MachineLedger.Mode.ADMIN)))throw new IllegalStateException("Your party and PC are full. Make room, then collect again");
        }catch(RuntimeException ex){throw ex;}catch(Exception ex){throw new IllegalStateException("Stored Pokemon could not be restored",ex);}
        l.collected(reward);MachineSounds.play(m,"machine.collect",.6f,1f);m.changed();p.sendSystemMessage(Component.literal("Machine reward collected."));
    }
    private static void duplicate(ServerPlayer p,MachineEntity machine) {
        ItemStack copy=MachineCopies.create(machine);
        if(machine.ledger.mode==MachineLedger.Mode.USER && !com.cobbleserverutils.economy.ModPermissions.has(p,"machines.manage")) {
            int slot=-1;for(int i=0;i<36;i++){var item=p.getInventory().getItem(i);if(item.is(copy.getItem()) && !MachineCopies.present(item)){slot=i;break;}}
            if(slot<0)throw new IllegalStateException("Put a blank machine of this model in your inventory to copy its configuration");
            var original=p.getInventory().getItem(slot).copy();p.getInventory().getItem(slot).shrink(1);
            if(!give(p,copy)){p.getInventory().setItem(slot,original);throw new IllegalStateException("Make room in your inventory for the configured copy");}
            p.getInventory().setChanged();p.containerMenu.broadcastChanges();
        }else if(!give(p,copy))throw new IllegalStateException("Make room in your inventory for the machine copy");
    }
    private static boolean give(ServerPlayer p,ItemStack prize) {
        int capacity=0;for(int i=0;i<36;i++){var s=p.getInventory().getItem(i);if(s.isEmpty())capacity+=prize.getMaxStackSize();else if(ItemStack.isSameItemSameComponents(s,prize))capacity+=Math.max(0,s.getMaxStackSize()-s.getCount());}
        if(capacity<prize.getCount())return false;
        return p.getInventory().add(prize.copy());
    }
    private static void withdraw(ServerPlayer p,MachineEntity m,MachineLedger.Reward e) throws Exception {
        if(e.stock.isEmpty())throw new IllegalStateException("No stock to withdraw");String data=e.stock.getFirst();
        if(e.kind==MachineLedger.Kind.ITEM){if(!give(p,stack(data,p.registryAccess())))throw new IllegalStateException("Inventory is full");}
        else if(!MachinePokemon.deliver(p,MachinePokemon.read(p,data,false)))throw new IllegalStateException("Party and PC are full");
        e.stock.removeFirst();
    }
    private static void withdrawProceeds(ServerPlayer p,MachineEntity m) {
        var l=m.ledger;if(l.proceeds==0)throw new IllegalStateException("No payments to withdraw");
        var token=stack(l.payment,p.registryAccess());int n=(int)Math.min(l.proceeds,token.getMaxStackSize());token.setCount(n);
        if(!give(p,token))throw new IllegalStateException("Inventory is full");l.proceeds-=n;
    }
    public static boolean canBreak(net.minecraft.world.entity.player.Player p,MachineEntity m) {
        var l=m.ledger;
        return (!(l.mode==MachineLedger.Mode.ADMIN||l.mode==MachineLedger.Mode.GACHA_UI)||com.cobbleserverutils.economy.ModPermissions.has(p,"machines.manage")) && !m.brokenData && l.pending==null && l.proceeds==0 && l.rewards.stream().allMatch(e->e.stock.isEmpty()) && (l.owner==null || l.owner.equals(p.getUUID()) || com.cobbleserverutils.economy.ModPermissions.has(p,"machines.manage"));
    }
    private static MachineWire.Row row(ServerPlayer p,MachineLedger.Reward e) {
        var r=new MachineWire.Row();r.id=e.id.toString();r.label=e.label+(e.kind==MachineLedger.Kind.ITEM && e.quantity>1?" x"+e.quantity:"");r.quantity=e.quantity;r.limit=e.limit;r.restock=e.restock;r.nextRestock=e.nextRestock;r.weight=e.weight;r.pokemon=e.kind==MachineLedger.Kind.POKEMON;r.stats=e.stats;r.group=e.grouping;
        try {
            if(r.pokemon){var mon=MachinePokemon.read(p,e.payload,false);r.icon=stack(MachinePokemon.icon(mon),p.registryAccess());r.detail=MachinePokemon.details(mon);}
            else r.icon=e.payload;
        }catch(Exception ex){r.detail="Preview unavailable";}
        return r;
    }
    private static void send(ServerPlayer p,Session s,String message) {
        if(!valid(p,s))return;s.expires=p.serverLevel().getGameTime()+2400;
        var m=s.machine;var l=m.ledger;if(l.refreshStock(System.currentTimeMillis()))m.changed();var v=new MachineWire.View();v.session=s.nonce;v.pokemonAvailable=com.cobbleserverutils.mode.GachaProfiles.usesPokemon();v.mode=l.mode.name();v.editor=s.rear;v.op=com.cobbleserverutils.economy.ModPermissions.has(p,"machines.manage");v.unlocked=s.unlocked;v.owner=Objects.equals(l.owner,p.getUUID());v.message=message;v.section=s.section;v.phase=l.phase(p.serverLevel().getGameTime()).name();v.paymentCount=l.paymentCount;v.disabled=!MachineAdmin.enabled(m);v.pickerGrouped=s.pickerGrouped;v.customPreview=s.customPreview;v.options=s.options;v.machine=m.getBlockPos().getX()+", "+m.getBlockPos().getY()+", "+m.getBlockPos().getZ();
        if(!l.payment.isEmpty())v.payment=l.payment;
        if(s.unlocked)v.proceeds=l.proceeds;
        if(s.rear && l.mode==MachineLedger.Mode.GACHA_UI){v.section="GACHA_UI";MachineWire.reply.accept(p,v);return;}
        List<MachineWire.Row> rows=new ArrayList<>();
        try {
            if(s.section.equals("ITEMS") && s.unlocked) {
                for(int i=0;i<36;i++){var item=p.getInventory().getItem(i);if(item.isEmpty())continue;var r=new MachineWire.Row();r.id=""+i;r.label=item.getHoverName().getString();r.count=item.getCount();r.icon=stack(item.copyWithCount(1),p.registryAccess());r.detail=BuiltInRegistries.ITEM.getKey(item.getItem()).toString();rows.add(r);}
                }else if((s.section.equals("REGISTRY") && l.mode==MachineLedger.Mode.ADMIN || s.section.equals("TOKENS")) && s.unlocked) {
                for(Item item:BuiltInRegistries.ITEM){if(item==Items.AIR)continue;String id=BuiltInRegistries.ITEM.getKey(item).toString();if(!s.query.isBlank() && !(id+" "+item.getDescription().getString()).toLowerCase(Locale.ROOT).contains(s.query.toLowerCase(Locale.ROOT)))continue;var r=new MachineWire.Row();r.id="registry:"+id;r.label=item.getDescription().getString();r.icon=stack(new ItemStack(item),p.registryAccess());r.detail=id;rows.add(r);}
            }else if(s.section.equals("PROCEEDS") && s.unlocked) {
                if(!l.payment.isBlank()){var token=stack(l.payment,p.registryAccess());var row=new MachineWire.Row();row.id="proceeds";row.label=token.getHoverName().getString();row.icon=l.payment;row.count=(int)Math.min(l.proceeds,Integer.MAX_VALUE);row.detail="Stored payments: "+l.proceeds;rows.add(row);}
            }else if(s.section.equals("SPECIES") && s.unlocked && l.mode==MachineLedger.Mode.ADMIN) {
                for(var species:com.cobblemon.mod.common.api.pokemon.PokemonSpecies.getSpecies()) {var row=new MachineWire.Row();row.id=species.getResourceIdentifier().toString();row.label=species.getName();row.detail=row.id;row.pokemon=true;row.icon=stack(com.cobblemon.mod.common.item.PokemonItem.from(species,new String[0]),p.registryAccess());rows.add(row);}
                rows.sort(Comparator.comparing(row->row.label));
            }else if((s.section.equals("POKEMON") || s.section.equals("POKEMON_MEMBERS")) && s.unlocked) {
                for(var stored:MachinePokemon.available(p)){var mon=stored.pokemon();String key=MachinePokemon.identity(mon);if(s.section.equals("POKEMON_MEMBERS") && !key.equals(s.pokemonFocus))continue;var r=new MachineWire.Row();r.id=mon.getUuid().toString();r.label=mon.getSpecies().getName();r.pokemon=true;r.count=1;r.icon=stack(MachinePokemon.icon(mon),p.registryAccess());r.stats=MachinePokemon.stats(mon);r.detail=MachinePokemon.details(mon);if(s.pickerGrouped && s.section.equals("POKEMON"))r.group=key;rows.add(r);}
            }else {
                var views=l.preview();
                for(int i=0;i<l.rewards.size();i++){var e=l.rewards.get(i);if(s.section.equals("STOCK") && l.mode==MachineLedger.Mode.USER && e.stock.isEmpty())continue;var r=row(p,e);r.chance=views.get(i).probability();r.count=views.get(i).remaining();rows.add(r);}
                if(!s.unlocked) rows=MachineGrouping.rows(rows);
            }
            if(s.unlocked && s.section.equals("TEMPLATES")){for(String name:templates(p).list(p.getUUID(),false))v.templates.add("Private: "+name);for(String name:templates(p).list(p.getUUID(),true))v.templates.add("Shared: "+name);}
        }catch(Exception ex){v.message="Could not load machine list: "+ex.getMessage();}
        if(!s.rear){
            // The public list has up to 256 entries. Strip bulky behavior-only component data from icons, never from actual rewards.
            for(var row:rows){if(row.icon.length()>768)try{var original=stack(row.icon,p.registryAccess());var icon=new ItemStack(original.getItem());var model=original.get(net.minecraft.core.component.DataComponents.CUSTOM_MODEL_DATA);if(model!=null)icon.set(net.minecraft.core.component.DataComponents.CUSTOM_MODEL_DATA,model);row.icon=stack(icon,p.registryAccess());}catch(Exception ex){row.icon="";}if(row.detail.length()>300)row.detail=row.detail.substring(0,300);}
            v.rows=rows;v.page=0;v.pages=1;MachineWire.reply.accept(p,v);return;}
        final String query=s.query.toLowerCase(Locale.ROOT);
        rows=rows.stream().filter(r->query.isBlank() || (r.label+" "+r.detail).toLowerCase(Locale.ROOT).contains(query)).toList();
        if(s.section.equals("POKEMON") && s.pickerGrouped)rows=MachineGrouping.rows(rows);
        if(s.section.equals("TEMPLATES") && s.unlocked){
            v.pages=Math.max(1,(v.templates.size()+5)/6);s.page=Math.min(s.page,v.pages-1);v.page=s.page;
            v.templates=new ArrayList<>(v.templates.subList(s.page*6,Math.min(v.templates.size(),s.page*6+6)));
            v.rows.clear();MachineWire.reply.accept(p,v);return;
        }
        int pageSize=Set.of("MAIN","LOOT").contains(s.section)?12:18;v.pages=Math.max(1,(rows.size()+pageSize-1)/pageSize);s.page=Math.min(s.page,v.pages-1);v.page=s.page;v.rows=new ArrayList<>(rows.subList(s.page*pageSize,Math.min(rows.size(),s.page*pageSize+pageSize)));
        MachineWire.reply.accept(p,v);
    }
}
