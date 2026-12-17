package com.cobbleserverutils.machine.fabric;

import com.cobbleserverutils.machine.*;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.itemgroup.v1.FabricItemGroup;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.*;
import net.minecraft.world.level.block.entity.BlockEntityType;

/** Compiled with Mojang names, remapped with the shared machine code for Fabric. */
public final class FabricMachines implements ModInitializer {
    private static ResourceLocation id(String path) { return ResourceLocation.fromNamespaceAndPath("cobbleserverutils",path); }
    @Override public void onInitialize() {
        com.cobbleserverutils.economy.ModPermissions.init();
        net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents.SERVER_STARTED.register(EventManager::attach);
        net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents.SERVER_STOPPED.register(s->EventManager.detach());
        net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents.END_SERVER_TICK.register(EventManager::tick);
        net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback.EVENT.register((dispatcher,access,environment)->PermissionCommands.register(dispatcher));
        net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry.playC2S().register(MachineWire.Action.TYPE,MachineWire.Action.CODEC);
        net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry.playS2C().register(MachineWire.Reply.TYPE,MachineWire.Reply.CODEC);
        net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking.registerGlobalReceiver(MachineWire.Action.TYPE,(packet,context)->context.server().execute(()->MachineService.request(context.player(),packet.json())));
        MachineWire.reply=(p,v)->net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking.send(p,new MachineWire.Reply(MachineWire.JSON.toJson(v)));
        net.fabricmc.fabric.api.event.player.PlayerBlockBreakEvents.BEFORE.register((world,player,pos,state,entity)->{
            if(state.getBlock() instanceof MachineBlock && world.getBlockEntity(MachineBlock.anchor(pos,state)) instanceof MachineEntity machine && !MachineService.canBreak(player,machine)){
                player.displayClientMessage(Component.literal("Withdraw stock, collect the prize and empty payments before removing this machine."),true);return false;
            }return true;
        });
        for(String name:MachineSounds.EVENTS)Registry.register(BuiltInRegistries.SOUND_EVENT,id(name),net.minecraft.sounds.SoundEvent.createVariableRangeEvent(id(name)));
        MachineCrafting.SERIALIZER=Registry.register(BuiltInRegistries.RECIPE_SERIALIZER,id("machine_crafting"),new net.minecraft.world.item.crafting.SimpleCraftingRecipeSerializer<>(MachineCrafting::new));
        java.util.List<MachineBlock> blocks = new java.util.ArrayList<>();
        java.util.List<Item> items = new java.util.ArrayList<>();
        for (MachineVariants.Variant v : MachineVariants.ALL) {
            MachineBlock block = Registry.register(BuiltInRegistries.BLOCK,id(v.id()),new MachineBlock(MachineBlock.machineProperties()));
            blocks.add(block);
            items.add(Registry.register(BuiltInRegistries.ITEM,id(v.id()),new MachineItem(block,new Item.Properties())));
        }
        items.add(Registry.register(BuiltInRegistries.ITEM,id("raspberry_pi_pico_board"),new Item(new Item.Properties().rarity(Rarity.UNCOMMON))));
        Registry.register(BuiltInRegistries.ITEM,id("star_fragment"),StarItem.makeFragment());
        items.add(Registry.register(BuiltInRegistries.ITEM,id("universal_star"),StarItem.makeUniversal()));
        items.add(Registry.register(BuiltInRegistries.ITEM,id("star_goggles"),Goggles.make()));
        MachineEntity.TYPE = Registry.register(BuiltInRegistries.BLOCK_ENTITY_TYPE,id("wish_machine"),
            net.fabricmc.fabric.api.object.builder.v1.block.entity.FabricBlockEntityTypeBuilder.create(MachineEntity::new,blocks.toArray(MachineBlock[]::new)).build());
        Registry.register(BuiltInRegistries.CREATIVE_MODE_TAB,id("machines"),FabricItemGroup.builder()
            .title(Component.literal("CobbleGacha Machines")).icon(() -> new ItemStack(items.getFirst()))
            .displayItems((parameters,output) -> items.stream().filter(item -> item != StarItem.universal && !(item instanceof Goggles) || com.cobbleserverutils.client.WishClient27.companionMode()).forEach(output::accept)).build());
    }
}
