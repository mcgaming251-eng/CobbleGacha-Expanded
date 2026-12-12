package machinetest;

import com.cobbleserverutils.machine.*;
import com.mojang.authlib.GameProfile;
import net.minecraft.core.*;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.level.ClientInformation;
import net.minecraft.server.network.*;
import net.minecraft.network.*;
import net.minecraft.network.protocol.PacketFlow;
import net.minecraft.world.item.*;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.entity.BlockEntity;
import java.util.*;

/** Runs against real loader registries, real inventories and real Cobblemon storage. */
public final class MachineGameplayProbe {
    private static MachineWire.View view;
    private static int checks,responses;
    private static void check(boolean ok,String reason){checks++;if(!ok)throw new AssertionError(reason);}
    private static ServerPlayer player(MinecraftServer server,String name,BlockPos at) {
        var profile=new GameProfile(UUID.randomUUID(),name);
        var p=new ServerPlayer(server,server.overworld(),profile,ClientInformation.createDefault());
        p.connection=new ServerGamePacketListenerImpl(server,new Connection(PacketFlow.SERVERBOUND),p,CommonListenerCookie.createInitial(profile,false));
        p.setPos(at.getX()+1,at.getY(),at.getZ()+1);return p;
    }
    private static void action(ServerPlayer p,String action,String value,String id,int amount) {
        var r=new MachineWire.Request();r.session=view.session;r.action=action;r.value=value;r.id=id;r.amount=amount;
        MachineService.request(p,MachineWire.JSON.toJson(r));
    }
    public static void run(MinecraftServer server) throws Exception {
        MachineWire.reply=(p,v)->{view=v;responses++;};
        var level=server.overworld();var at=new BlockPos(30,120,30);level.getChunkAt(at);
        var block=(MachineBlock)BuiltInRegistries.BLOCK.get(ResourceLocation.parse("cobbleserverutils:wish_machine_claw_neon"));
        level.setBlock(at,Blocks.AIR.defaultBlockState(),3);level.setBlock(at,block.defaultBlockState(),3);var machine=(MachineEntity)level.getBlockEntity(at);
        var owner=player(server,"MachineOwner",at);var buyer=player(server,"MachineBuyer",at);
        machine.ledger.owner=owner.getUUID();
        MachineService.open(owner,machine,true);action(owner,"SETUP","USER","4832",1);
        check(machine.ledger.mode==MachineLedger.Mode.USER,"user setup");check(view.unlocked,"owner session unlocked");
        owner.getInventory().setItem(0,new ItemStack(Items.EMERALD,4));owner.getInventory().selected=0;
        action(owner,"PAYMENT","","",2);check(machine.ledger.paymentCount==2,"payment setup");
        owner.getInventory().setItem(1,new ItemStack(Items.DIAMOND,6));
        action(owner,"ADD_ITEM","","1",3);check(owner.getInventory().getItem(1).getCount()==3,"stock transfer removes exact amount");
        check(machine.ledger.rewards.getFirst().stock.size()==1,"stock escrow created");
        check(!MachineService.canBreak(owner,machine),"stocked machine protected");
        var update=machine.getUpdateTag(level.registryAccess());check(!update.toString().contains("pinHash")&&!update.contains("MachineLedger"),"public update excludes PIN and stock ledger");
        var loaded=(MachineEntity)BlockEntity.loadStatic(at,machine.getBlockState(),machine.saveWithFullMetadata(level.registryAccess()),level.registryAccess());
        check(loaded.ledger.rewards.getFirst().stock.size()==1,"escrow survives NBT save/load");
        check(loaded.ledger.mayEdit(owner.getUUID(),false,"4832"),"PIN survives NBT save/load");
        buyer.getInventory().setItem(0,new ItemStack(Items.EMERALD,5));MachineService.play(buyer,machine);
        check(buyer.getInventory().getItem(0).getCount()==3,"payment charged once");check(machine.ledger.proceeds==2,"payment proceeds retained");
        check(machine.ledger.rewards.getFirst().stock.isEmpty(),"prize reserved once");
        try{MachineService.play(buyer,machine);throw new AssertionError("busy machine accepted another play");}catch(IllegalStateException expected){}
        check(buyer.getInventory().getItem(0).getCount()==3,"busy click never charges");
        machine.ledger.pending.readyAt=level.getGameTime();
        try{MachineService.collect(owner,machine);throw new AssertionError("other player stole prize");}catch(SecurityException expected){}
        for(int i=0;i<36;i++)buyer.getInventory().setItem(i,new ItemStack(Items.STONE,64));
        try{MachineService.collect(buyer,machine);throw new AssertionError("full inventory collected prize");}catch(IllegalStateException expected){}
        check(machine.ledger.pending!=null,"full inventory retains locked reward");buyer.getInventory().setItem(1,ItemStack.EMPTY);
        MachineService.collect(buyer,machine);check(buyer.getInventory().getItem(1).is(Items.DIAMOND)&&buyer.getInventory().getItem(1).getCount()==3,"exact reward delivered");
        check(machine.ledger.pending==null,"collection unlocks machine");
        MachineService.open(buyer,machine,true);action(buyer,"UNLOCK","4832","",1);check(!view.unlocked,"PIN alone cannot take another owner's machine");
        MachineService.open(owner,machine,true);action(owner,"UNLOCK","4832","",1);check(view.unlocked,"owner reopens with PIN");
        action(owner,"PROCEEDS","","",1);check(machine.ledger.proceeds==0,"owner withdraws payment tokens");
        action(owner,"SAVE_TEMPLATE","probe_user","",1);check(view.message.equals("Machine saved as template."),"authenticated user template save: "+view.message);
        // Transfer an exact PC Pokemon and verify original UUID and IV survive collection.
        var mon=MachinePokemon.create("pikachu level=35");mon.setIV(com.cobblemon.mod.common.api.pokemon.stats.Stats.ATTACK,31);
        var pc=com.cobblemon.mod.common.Cobblemon.INSTANCE.getStorage().getPC(owner);check(pc.add(mon),"PC seeded");var uuid=mon.getUuid();
        action(owner,"ADD_POKEMON","",uuid.toString(),1);check(view.message.equals("Stock transferred into this machine."),"Pokemon import: "+view.message);
        check(MachinePokemon.available(owner).stream().noneMatch(e->e.pokemon().getUuid().equals(uuid)),"Pokemon removed from original storage");
        machine.ledger.rewards.removeIf(e->e.kind==MachineLedger.Kind.ITEM);
        for(int i=0;i<6;i++)com.cobblemon.mod.common.Cobblemon.INSTANCE.getStorage().getParty(buyer).add(MachinePokemon.create("eevee level=5"));
        buyer.getInventory().setItem(0,new ItemStack(Items.EMERALD,3));MachineService.play(buyer,machine);machine.ledger.pending.readyAt=level.getGameTime();MachineService.collect(buyer,machine);
        var delivered=MachinePokemon.available(buyer).stream().filter(e->e.pokemon().getUuid().equals(uuid)).findFirst().orElseThrow();
        check(delivered.store() instanceof com.cobblemon.mod.common.api.storage.pc.PCStore,"full party rewards fall back to PC");
        check(delivered.pokemon().getIvs().get(com.cobblemon.mod.common.api.pokemon.stats.Stats.ATTACK)==31,"Pokemon exact IV preserved");
        check(machine.ledger.pending==null,"Pokemon collection unlocks");
        // No stock can be created by user templates.
        action(owner,"PROCEEDS","","",1);action(owner,"LOAD_TEMPLATE","probe_user","",1);
        check(view.message.isEmpty(),"user template apply: "+view.message);check(machine.ledger.rewards.stream().allMatch(e->e.stock.isEmpty()),"template never clones stock");
        // Two instances of the same model must have independent stock, currency and lock state.
        var at2=at.offset(4,0,0);level.setBlock(at2,Blocks.AIR.defaultBlockState(),3);level.setBlock(at2,block.defaultBlockState(),3);
        var secondMachine=(MachineEntity)level.getBlockEntity(at2);secondMachine.ledger.configure(owner.getUUID(),false,MachineLedger.Mode.USER,"5768");
        action(owner,"ADD_ITEM","","1",1);
        MachineService.open(owner,secondMachine,true);check(!view.unlocked,"new machine requires its own PIN");action(owner,"UNLOCK","5768","",1);
        action(owner,"PAYMENT_ID","minecraft:emerald","",1);check(view.message.equals("Payment item and quantity saved."),"user token ID works without copying an inventory item");
        action(owner,"ADD_ITEM","","1",2);
        action(owner,"SECTION","STOCK","",1);check(view.rows.size()==1 && view.rows.getFirst().quantity==2,"machine stock tab shows only this machine's transferred bundle");
        check(machine.ledger.rewards.stream().filter(e->!e.stock.isEmpty()).count()==1,"first machine retains its separate stocked bundle");
        action(owner,"CLOSE","","",1);MachineService.open(owner,secondMachine,true);check(!view.unlocked,"closing and reopening always relocks user machine");action(owner,"UNLOCK","5768","",1);check(view.unlocked,"correct PIN unlocks again without a needless retry delay");
        server.getPlayerList().op(owner.getGameProfile());MachineService.open(owner,secondMachine,true);check(!view.unlocked,"operator owner still receives normal user-machine PIN prompt");action(owner,"UNLOCK","5768","",1);server.getPlayerList().deop(owner.getGameProfile());
        buyer.getInventory().setItem(0,new ItemStack(Items.EMERALD,10));MachineService.play(buyer,machine);
        check(secondMachine.ledger.pending==null && secondMachine.ledger.proceeds==0,"payment and busy state do not leak to second machine");
        MachineService.play(buyer,secondMachine);check(machine.ledger.proceeds==2 && secondMachine.ledger.proceeds==1,"payments are counted per placed machine");
        check(MachineService.stack(machine.ledger.pending.payload,level.registryAccess()).getCount()==1 && MachineService.stack(secondMachine.ledger.pending.payload,level.registryAccess()).getCount()==2,"each machine awards its own bundle quantity");
        machine.ledger.pending.readyAt=level.getGameTime();secondMachine.ledger.pending.readyAt=level.getGameTime();MachineService.collect(buyer,machine);MachineService.collect(buyer,secondMachine);
        action(owner,"SECTION","PROCEEDS","",1);check(view.rows.size()==1 && MachineService.stack(view.rows.getFirst().icon,level.registryAccess()).is(Items.EMERALD) && view.proceeds==1,"stored payments shows actual token icon and only this machine's proceeds");
        action(owner,"PROCEEDS","","",1);level.removeBlock(at2,false);
        MachineService.open(owner,machine,true);action(owner,"UNLOCK","4832","",1);action(owner,"PROCEEDS","","",1);
        owner.getInventory().setItem(2,new ItemStack(Items.IRON_INGOT,4));owner.getInventory().setItem(3,new ItemStack(block));
        action(owner,"ADD_ITEM","","2",4);var realStock=machine.ledger.rewards.stream().filter(e->!e.stock.isEmpty()).findFirst().orElseThrow();
        var badSupply=new MachineWire.Request();badSupply.session=view.session;badSupply.action="SUPPLY";badSupply.id=realStock.id.toString();badSupply.limit=10;badSupply.value="DAILY";MachineService.request(owner,MachineWire.JSON.toJson(badSupply));check(realStock.limit==-1 && view.message.contains("admin"),"user machines cannot generate automatic stock");
        action(owner,"DUPLICATE","","",1);
        ItemStack userCopy=ItemStack.EMPTY;for(int i=0;i<36;i++)if(MachineCopies.present(owner.getInventory().getItem(i)))userCopy=owner.getInventory().getItem(i);
        check(!userCopy.isEmpty(),"user configuration copy supplied");check(owner.getInventory().getItem(3).isEmpty() || MachineCopies.present(owner.getInventory().getItem(3)),"user copy consumes a blank machine");
        var copiedUser=MachineCopies.restore(userCopy,buyer);check(copiedUser.mode==MachineLedger.Mode.UNCONFIGURED && copiedUser.owner.equals(buyer.getUUID()),"user copy requires new owner setup");
        check(copiedUser.rewards.stream().allMatch(e->e.stock.isEmpty()) && copiedUser.proceeds==0 && copiedUser.pending==null,"user copy contains no real stock payments or pending prize");
        check(!copiedUser.ownerPin(buyer.getUUID(),"4832") && realStock.stock.size()==1,"copy does not share original PIN or consume original prize stock");
        action(owner,"DUPLICATE","","",1);check(view.message.contains("blank machine"),"non-operator cannot generate free machine blocks");action(owner,"WITHDRAW","",realStock.id.toString(),1);
        var admin=player(server,"MachineAdmin",at);server.getPlayerList().op(admin.getGameProfile());
        var adminMachine=new MachineLedger();adminMachine.configure(admin.getUUID(),true,MachineLedger.Mode.ADMIN,"");machine.ledger=adminMachine;
        MachineService.open(admin,machine,true);admin.getInventory().setItem(0,new ItemStack(Items.EMERALD,4));admin.getInventory().selected=0;action(admin,"PAYMENT","","",1);
        admin.getInventory().setItem(1,new ItemStack(Items.GOLD_INGOT,5));action(admin,"ADD_ITEM","","1",2);
        check(admin.getInventory().getItem(1).getCount()==5,"admin item imports are copies");
        check(machine.ledger.preview().getFirst().remaining()==-1,"admin unlimited stock");
        action(admin,"SECTION","REGISTRY","",1);var search=new MachineWire.Request();search.session=view.session;search.action="SEARCH";search.query="minecraft:diamond";MachineService.request(admin,MachineWire.JSON.toJson(search));
        check(view.rows.stream().anyMatch(r->r.id.equals("registry:minecraft:diamond")),"item ID registry search returns namespaced IDs");
        action(admin,"CREATE_ITEM","minecraft:diamond","",4);check(view.message.equals("Reward added to this machine's loot table."),"typed item ID creation button action succeeds");
        var diamonds=machine.ledger.rewards.stream().filter(e->MachineService.stack(e.payload,level.registryAccess()).is(Items.DIAMOND)).findFirst().orElseThrow();
        action(admin,"QUANTITY","",diamonds.id.toString(),7);check(diamonds.quantity==7 && MachineService.stack(diamonds.payload,level.registryAccess()).getCount()==7,"admin loot-table quantity changes actual unlimited prize");
        action(admin,"PAYMENT_ID","minecraft:gold_nugget","",3);check(machine.ledger.paymentCount==3 && MachineService.stack(machine.ledger.payment,level.registryAccess()).is(Items.GOLD_NUGGET),"admin token ID definition works without holding it");
        action(admin,"CREATE_POKEMON","eevee level=10","",1);check(view.message.equals("Reward added to this machine's loot table."),"admin species reward creation: "+view.message);
        // Picker grouping is a real server-side list operation, across the full PC before pagination.
        var laprasA=MachinePokemon.create("lapras level=10 gender=male");var laprasB=MachinePokemon.create("lapras level=10 gender=male");
        laprasA.setIV(com.cobblemon.mod.common.api.pokemon.stats.Stats.ATTACK,29);laprasB.setIV(com.cobblemon.mod.common.api.pokemon.stats.Stats.ATTACK,31);
        var adminPc=com.cobblemon.mod.common.Cobblemon.INSTANCE.getStorage().getPC(admin);adminPc.add(laprasA);adminPc.add(laprasB);
        action(admin,"SECTION","POKEMON","",1);var individualCount=view.rows.size();
        var groupingRequest=new MachineWire.Request();groupingRequest.session=view.session;groupingRequest.action="PICKER_GROUPS";groupingRequest.group=true;MachineService.request(admin,MachineWire.JSON.toJson(groupingRequest));
        check(view.pickerGrouped && view.rows.size()<individualCount,"group identical button actually collapses matching PC rows");
        var laprasGroup=view.rows.stream().filter(row->row.members.contains(laprasA.getUuid().toString())&&row.members.contains(laprasB.getUuid().toString())).findFirst().orElseThrow();
        check(laprasGroup.count==2 && laprasGroup.ranges.get("ATK IV").equals("29-31"),"picker group shows exact member count and IV range");
        action(admin,"EXPAND_GROUP",laprasGroup.group,"",1);check(view.rows.size()==2 && view.rows.stream().allMatch(row->row.members.isEmpty()),"group opens exact individual Pokemon for safe selection");
        check(MachinePokemon.available(admin).stream().filter(e->e.pokemon().getUuid().equals(laprasA.getUuid())||e.pokemon().getUuid().equals(laprasB.getUuid())).count()==2,"grouping never consumes or clones PC resources");
        groupingRequest.group=false;MachineService.request(admin,MachineWire.JSON.toJson(groupingRequest));check(!view.pickerGrouped && view.rows.size()==individualCount,"individual view restores original rows");
        var custom=new MachineWire.Request();custom.session=view.session;custom.action="PREVIEW_POKEMON";custom.pokemon=new MachineWire.PokemonDraft();custom.pokemon.species="cobblemon:lapras";custom.pokemon.level=42;custom.pokemon.shiny=true;custom.pokemon.nature="modest";custom.pokemon.ability="shellarmor";custom.pokemon.heldItem="minecraft:diamond";java.util.Arrays.fill(custom.pokemon.ivs,31);custom.pokemon.evs[0]=252;custom.pokemon.evs[3]=252;custom.pokemon.evs[5]=6;
        int beforeCustom=machine.ledger.rewards.size();MachineService.request(admin,MachineWire.JSON.toJson(custom));check(view.customPreview!=null && machine.ledger.rewards.size()==beforeCustom,"custom editor previews without changing loot or stock");
        custom.action="POKEMON_OPTIONS";custom.value="ABILITY";MachineService.request(admin,MachineWire.JSON.toJson(custom));check(view.options.contains("shellarmor"),"custom editor gets valid species abilities");
        custom.action="CREATE_POKEMON";MachineService.request(admin,MachineWire.JSON.toJson(custom));check(machine.ledger.rewards.size()==beforeCustom+1,"custom editor Add creates a reward");
        var created=MachinePokemon.read(admin,machine.ledger.rewards.getLast().payload,false);
        check(created.getLevel()==42 && created.getShiny() && created.getNature().getName().getPath().equals("modest"),"custom level shiny and nature are saved");
        check(created.getIvs().get(com.cobblemon.mod.common.api.pokemon.stats.Stats.ATTACK)==31 && created.getEvs().get(com.cobblemon.mod.common.api.pokemon.stats.Stats.HP)==252,"custom IVs and EVs are saved");
        custom.pokemon.evs[1]=252;custom.action="CREATE_POKEMON";int goodCount=machine.ledger.rewards.size();MachineService.request(admin,MachineWire.JSON.toJson(custom));check(machine.ledger.rewards.size()==goodCount && view.message.contains("510"),"invalid custom EV totals are rejected without creating loot");
        action(admin,"SAVE_TEMPLATE","probe_shared","",1);check(view.message.equals("Machine saved as template."),"admin template save");
        for(var e:machine.ledger.rewards)e.weight=e==diamonds?1:0;
        var supply=new MachineWire.Request();supply.session=view.session;supply.action="SUPPLY";supply.id=diamonds.id.toString();supply.limit=2;supply.value="DAILY";MachineService.request(admin,MachineWire.JSON.toJson(supply));
        check(diamonds.remaining==2 && diamonds.nextRestock>System.currentTimeMillis(),"admin finite supply and automatic schedule saved");
        buyer.getInventory().setItem(0,new ItemStack(Items.GOLD_NUGGET,20));buyer.getInventory().setItem(2,ItemStack.EMPTY);
        for(int i=0;i<2;i++){MachineService.play(buyer,machine);machine.ledger.pending.readyAt=level.getGameTime();MachineService.collect(buyer,machine);}
        check(diamonds.remaining==0,"finite admin reward stock is decremented per play");int money=buyer.getInventory().getItem(0).getCount();
        try{MachineService.play(buyer,machine);throw new AssertionError("depleted reward played");}catch(IllegalStateException expected){}check(buyer.getInventory().getItem(0).getCount()==money,"depleted admin stock never charges payment");
        action(admin,"RESTOCK","",diamonds.id.toString(),1);check(diamonds.remaining==2,"manual refresh restores configured supply");
        diamonds.remaining=0;diamonds.nextRestock=System.currentTimeMillis()-100;MachineService.open(admin,machine,true);check(diamonds.remaining==2,"overdue automatic restock catches up on access");
        check(block.getTicker(level,machine.getBlockState(),MachineEntity.TYPE)!=null,"loaded machine has an automatic-restock ticker");
        diamonds.remaining=1;action(admin,"DUPLICATE","","",1);
        ItemStack adminCopy=ItemStack.EMPTY;for(int i=0;i<36;i++)if(MachineCopies.present(admin.getInventory().getItem(i)))adminCopy=admin.getInventory().getItem(i);
        check(!adminCopy.isEmpty() && !MachineCopies.mayPlace(adminCopy,buyer),"configured admin copy requires operator placement");
        var copyLedger=MachineCopies.restore(adminCopy,admin);check(copyLedger.mode==MachineLedger.Mode.ADMIN && copyLedger.proceeds==0 && copyLedger.pending==null,"admin copy preserves mode but clears receipts and pending prizes");
        check(copyLedger.rewards.stream().filter(e->e.id.equals(diamonds.id)).findFirst().orElseThrow().remaining==2 && diamonds.remaining==1,"copied limits start fresh without sharing live counters");
        var copyPos=at.offset(0,0,5);for(int i=0;i<12;i++)level.setBlock(copyPos.offset(MachineFootprint.x(i),MachineFootprint.y(i),MachineFootprint.z(i)),Blocks.AIR.defaultBlockState(),3);level.setBlock(copyPos.below(),Blocks.STONE.defaultBlockState(),3);
        var hit=new net.minecraft.world.phys.BlockHitResult(copyPos.below().getCenter().add(0,.5,0),Direction.UP,copyPos.below(),false);
        var place=new net.minecraft.world.item.context.BlockPlaceContext(admin,net.minecraft.world.InteractionHand.MAIN_HAND,adminCopy.copy(),hit);
        check(((net.minecraft.world.item.BlockItem)adminCopy.getItem()).place(place).consumesAction(),"configuration-copy item can actually be placed");
        var placedCopy=(MachineEntity)level.getBlockEntity(copyPos);check(placedCopy.ledger.mode==MachineLedger.Mode.ADMIN && placedCopy.ledger.rewards.size()==machine.ledger.rewards.size(),"placed copy restores full loot settings");
        placedCopy.ledger.rewards.get(1).remaining=0;check(diamonds.remaining==1,"placed duplicate inventory remains independent");level.removeBlock(copyPos,false);
        String oldDetail=diamonds.detail;diamonds.detail="x".repeat(80000);
        var largeSave=machine.saveWithFullMetadata(level.registryAccess());var bytes=new java.io.ByteArrayOutputStream();net.minecraft.nbt.NbtIo.write(largeSave,new java.io.DataOutputStream(bytes));
        var loadedLarge=(MachineEntity)BlockEntity.loadStatic(at,machine.getBlockState(),largeSave,level.registryAccess());check(loadedLarge.ledger.rewards.stream().filter(e->e.id.equals(diamonds.id)).findFirst().orElseThrow().detail.length()==80000,"large machine data saves without NBT string overflow");
        var largeCopy=MachineCopies.create(machine);bytes.reset();net.minecraft.nbt.NbtIo.write((net.minecraft.nbt.CompoundTag)largeCopy.save(level.registryAccess()),new java.io.DataOutputStream(bytes));check(MachineCopies.restore(largeCopy,admin).rewards.size()==machine.ledger.rewards.size(),"large configuration copy serializes and restores safely");diamonds.detail=oldDetail;
        // Directory controls are global admin actions; forged non-OP requests have no effect.
        machine.changed();var manager=new MachineWire.Request();manager.action="MANAGER_LIST";MachineService.request(admin,MachineWire.JSON.toJson(manager));
        var directory=view.machines.stream().filter(e->e.x==at.getX()&&e.y==at.getY()&&e.z==at.getZ()).findFirst().orElseThrow();check(directory.mode.equals("ADMIN"),"directory indexes admin machines and coordinates");
        manager.action="MANAGER_GLOBAL";manager.group=false;MachineService.request(buyer,MachineWire.JSON.toJson(manager));check(MachineAdmin.enabled(machine),"non-operator cannot disable machines globally");
        MachineService.request(admin,MachineWire.JSON.toJson(manager));check(!MachineAdmin.enabled(machine),"global disable applies to existing machines");
        int beforeDisabled=buyer.getInventory().getItem(0).getCount();try{MachineService.play(buyer,machine);throw new AssertionError("disabled play");}catch(IllegalStateException expected){}check(buyer.getInventory().getItem(0).getCount()==beforeDisabled,"global disable never charges a player");
        manager.group=true;MachineService.request(admin,MachineWire.JSON.toJson(manager));check(MachineAdmin.enabled(machine),"global enable restores play");
        manager.action="MANAGER_TOGGLE";manager.id=directory.id;manager.group=true;MachineService.request(admin,MachineWire.JSON.toJson(manager));check(!MachineAdmin.enabled(machine),"individual disable applies");
        var directoryField=MachineAdmin.class.getDeclaredField("STATES");directoryField.setAccessible(true);((java.util.Map<?,?>)directoryField.get(null)).clear();check(!MachineAdmin.enabled(machine),"individual disable survives directory reload");
        manager.action="MANAGER_TP";var safe=at.offset(-3,0,-3);level.setBlock(safe.below(),Blocks.STONE.defaultBlockState(),3);admin.setPos(0,120,0);MachineService.request(admin,MachineWire.JSON.toJson(manager));check(admin.distanceToSqr(safe.getCenter())<2,"operator teleport finds safe standing space beside machine");check(view.message.equals("Teleported beside machine."),"teleport action succeeds through manager request");
        manager.action="MANAGER_TOGGLE";
        manager.group=false;MachineService.request(admin,MachineWire.JSON.toJson(manager));MachineService.play(buyer,machine);machine.ledger.pending.readyAt=level.getGameTime();
        manager.group=true;MachineService.request(admin,MachineWire.JSON.toJson(manager));MachineService.play(buyer,machine);check(machine.ledger.pending==null,"disabled machine still releases already-paid prize");manager.group=false;MachineService.request(admin,MachineWire.JSON.toJson(manager));
        // A former operator who placed an admin machine must not be able to break it.
        var formerOwner=machine.ledger.owner;machine.ledger.owner=buyer.getUUID();long beforeProceeds=machine.ledger.proceeds;machine.ledger.proceeds=0;check(!MachineService.canBreak(buyer,machine),"admin machine cannot be broken by non-operator owner");machine.ledger.owner=formerOwner;machine.ledger.proceeds=beforeProceeds;
        // Capture arbitrary registered mod components from the server and grant the exact encoded stack.
        var customItem=new ItemStack(Items.PRISMARINE_CRYSTALS);customItem.set(net.minecraft.core.component.DataComponents.CUSTOM_MODEL_DATA,new net.minecraft.world.item.component.CustomModelData(10009));customItem.set(ComponentProbe.TYPE,"mega");customItem.set(ComponentProbe.RESOURCE,ResourceLocation.parse("laserdex:coppergolurkite"));
        admin.getInventory().setItem(0,customItem);admin.getInventory().selected=0;var held=new MachineWire.Request();held.action="BANNER_HELD";MachineService.request(admin,MachineWire.JSON.toJson(held));check(view.section.equals("BANNER_ITEM")&&!view.rows.isEmpty(),"server-authoritative banner item capture responds");String encoded=view.rows.getFirst().id;
        var restored=com.cobbleserverutils.banner.BannerItemStacks.parse(encoded,level.registryAccess());check(ItemStack.isSameItemSameComponents(customItem,restored),"captured item preserves custom model and arbitrary modded components");
        check(restored.get(ComponentProbe.TYPE).equals("mega")&&restored.get(ComponentProbe.RESOURCE).toString().equals("laserdex:coppergolurkite"),"both functional mega-stone components round-trip");
        var syntax="minecraft:prismarine_crystals[minecraft:custom_model_data=10009,machinetest:registry_type_component=\"mega\",machinetest:resource_location_component=\"laserdex:coppergolurkite\"]";
        check(ItemStack.isSameItemSameComponents(customItem,com.cobbleserverutils.banner.BannerItemStacks.parse(syntax,level.registryAccess())),"arbitrary modded component bracket syntax parses");
        buyer.getInventory().clearContent();String granted=com.cobbleserverutils.banner.BannerItemStacks.grant(buyer,encoded,1,1);check(granted!=null&&ItemStack.isSameItemSameComponents(customItem,buyer.getInventory().getItem(0)),"actual banner grant retains functional modded components");
        // Full public list is locally scrollable, with limited counts from the same ledger used to roll.
        MachineService.open(buyer,machine,false);check(view.pages==1&&view.rows.size()==MachineGrouping.rows(machine.ledger.rewards.stream().map(e->{var r=new MachineWire.Row();r.id=e.id.toString();return r;}).toList()).size(),"public prizes use one scroll list");
        // Banner settings share the existing banner file and do not mutate defaults for other banners.
        var configField=com.cobbleserverutils.banner.BannerTestRuntime.class.getDeclaredField("CONFIG_FILE");configField.setAccessible(true);var configPath=(java.nio.file.Path)configField.get(null);String configBefore=java.nio.file.Files.readString(configPath);
        try{
            String banner=com.cobbleserverutils.banner.BannerTestRuntime.allBanners().getFirst().id;var tuning=new MachineWire.Request();tuning.action="BANNER_OPEN";tuning.id=banner;MachineService.request(admin,MachineWire.JSON.toJson(tuning));check(view.tuning!=null,"banner editor reads rates and prices");var settings=view.tuning;
            settings.custom=true;settings.weights=new double[]{80,15,4,.999,.001};settings.tierPrices[3]=500;settings.prices.put("cobblemon:lapras",777);tuning.action="BANNER_SAVE";tuning.tuning=settings;MachineService.request(admin,MachineWire.JSON.toJson(tuning));check(view.message.equals("Banner rates and Wishprism prices saved."),"banner rates and prices persist");
            check(BannerTuning.price(banner,"cobblemon:lapras",250)==777,"individual Pokemon price takes priority");
            var threadField=com.cobbleserverutils.banner.BannerTestRuntime.class.getDeclaredField("SERVER_BANNER");threadField.setAccessible(true);@SuppressWarnings("unchecked") var thread=(ThreadLocal<Integer>)threadField.get(null);var oldIndex=thread.get();thread.set(com.cobbleserverutils.banner.BannerTestRuntime.byId(banner).index);
            try{check(Math.abs(com.cobbleserverutils.economy.Pity28.bannerRates()[4]-.001)<.0000001,"live pity selection receives per-banner decimal rarity override");var data=new com.cobbleserverutils.PlayerData();int actualRoll=com.cobbleserverutils.economy.Pity28.advance(data,new com.cobbleserverutils.economy.Pity28.Settings(),"GACHA",new int[]{100000,100000,100000},.0009,5,20);check(actualRoll==4,"actual roll uses the custom legendary boundary");}finally{thread.set(oldIndex);}
            var oddsMethod=com.cobbleserverutils.banner.BannerPoolServerNet.class.getDeclaredMethod("appendCustomTier",StringBuilder.class,com.cobbleserverutils.banner.BannerTestRuntime.BannerDef.class,char.class,String.class,double.class,java.util.Properties.class,Object.class,boolean.class);oddsMethod.setAccessible(true);var odds=new StringBuilder();var poolProps=new java.util.Properties();poolProps.setProperty("banner."+banner+".pokemon.ultra","cobblemon:eevee");oddsMethod.invoke(null,odds,com.cobbleserverutils.banner.BannerTestRuntime.byId(banner),'U',"ultra",1.8,poolProps,buyer,false);check(odds.toString().contains("|0.9990000000|"),"actual viewer payload advertises custom tier probability");
            MachineService.request(admin,MachineWire.JSON.toJson(tuning));check(view.message.contains("changed"),"stale banner tuning save is rejected");
            java.nio.file.Files.writeString(configPath,java.nio.file.Files.readString(configPath)+"\nbanner."+banner+".pokemon.ultra=cobblemon:eevee\nbanner."+banner+".customPools=true\n");
            check(BannerTuning.price(banner,"cobblemon:eevee",250)==500,"rarity Wishprism fallback is applied");check(BannerTuning.price(banner,"cobblemon:lapras",250)==777,"individual price still overrides rarity pricing");
            check(com.cobbleserverutils.economy.ShopDefaults86.bannerPrice(banner,"cobblemon:eevee",250)==500,"live auto-shop price resolver uses banner override");
            java.nio.file.Files.writeString(configPath,java.nio.file.Files.readString(configPath)+"\nbanner."+banner+".customPools=false\nbanner."+banner+".shopPrice.legendary=880\n");if(com.cobbleserverutils.GachaPools.INSTANCE.getLegendary().isEmpty())com.cobbleserverutils.GachaPools.INSTANCE.rebuild();var legendary=com.cobbleserverutils.GachaPools.INSTANCE.getLegendary().getFirst().getResourceIdentifier().toString();check(BannerTuning.price(banner,legendary,250)==880,"unedited banner prices infer rarity from inherited global Pokemon pools");
        }finally{java.nio.file.Files.writeString(configPath,configBefore);}
        machine.ledger.proceeds=0;machine.ledger.rewards.clear();check(MachineService.canBreak(admin,machine),"empty machine removable by operator");
        check(server.getCommands().getDispatcher().getRoot().getChild("gacha")!=null,"existing gacha menu command is registered");
        for(String legacy:java.util.List.of("home","sethome","rtp"))check(server.getCommands().getDispatcher().getRoot().getChild(legacy)==null,"legacy utility command absent: "+legacy);
        for(String current:java.util.List.of("gachamenu","gachabanner","gachabank"))check(server.getCommands().getDispatcher().getRoot().getChild(current)!=null,"CobbleGacha command retained: "+current);
        var isolated=new com.mojang.brigadier.CommandDispatcher<net.minecraft.commands.CommandSourceStack>();com.cobbleserverutils.HomeCommands.INSTANCE.register(isolated);com.cobbleserverutils.RtpCommand.INSTANCE.register(isolated);check(isolated.getRoot().getChildren().isEmpty(),"legacy command registrars remain inert if called directly");

        machine.ledger=new MachineLedger();machine.ledger.configure(admin.getUUID(),true,MachineLedger.Mode.GACHA_UI,"");
        MachineService.play(buyer,machine);check(machine.ledger.pending==null && machine.ledger.proceeds==0,"Gacha UI access opens menu without taking payments");
        MachineService.open(buyer,machine,false);int before=responses;action(buyer,"PLAY","","",1);check(responses==before,"Gacha UI request does not overwrite the opened wish menu with a machine response");
        MachineService.open(buyer,machine,true);check(view.section.equals("GACHA_UI")&&view.rows.isEmpty(),"UI access mode sends status rather than a loot editor");
        action(buyer,"MODE","ADMIN","",1);check(machine.ledger.mode==MachineLedger.Mode.GACHA_UI,"ordinary player cannot switch UI access mode");
        MachineService.open(admin,machine,true);action(admin,"MODE","ADMIN","",1);check(machine.ledger.mode==MachineLedger.Mode.ADMIN,"operator switches UI access to admin mode");
        String paymentBefore=machine.ledger.payment;action(admin,"PAYMENT_ID","minecraft:air","",1);check(machine.ledger.payment.equals(paymentBefore)&&view.message.contains("Air"),"air payment rejected without changing currency");
        machine.ledger=new MachineLedger();machine.ledger.configure(admin.getUUID(),true,MachineLedger.Mode.GACHA_UI,"");
        MachineService.open(admin,machine,true);action(admin,"MODE","USER","bad",1);check(machine.ledger.mode==MachineLedger.Mode.GACHA_UI,"invalid user PIN leaves original mode unchanged");
        action(admin,"MODE","USER","7458",1);check(machine.ledger.ownerPin(admin.getUUID(),"7458"),"operator switches UI access to PIN-protected user mode");
        level.removeBlock(at,false);
        java.nio.file.Files.writeString(java.nio.file.Path.of("machine-gameplay-result.txt"),"PASS: "+checks+" live checks for user/admin setup, owner/PIN access, item stock/payment/collection, full inventory, PC Pokemon escrow and exact stats, NBT reload, templates, unlimited admin imports, protected breaking.\n");
        System.out.println("MACHINE GAMEPLAY PASS: "+checks);
    }
}
