package com.cobbleserverutils.neoforge;

import com.cobbleserverutils.machine.*;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.neoforged.neoforge.registries.*;

public final class NativeMachines {
    public static final DeferredRegister<Block> BLOCKS = DeferredRegister.create(Registries.BLOCK, CobbleGachaNeoForge.ID);
    public static final DeferredRegister<BlockEntityType<?>> ENTITIES = DeferredRegister.create(Registries.BLOCK_ENTITY_TYPE, CobbleGachaNeoForge.ID);
    public static final java.util.List<DeferredHolder<Block,MachineBlock>> MACHINES = new java.util.ArrayList<>();
    public static final java.util.List<DeferredItem<MachineItem>> ITEMS = new java.util.ArrayList<>();
    static {
        for (MachineVariants.Variant v : MachineVariants.ALL) {
            var block = BLOCKS.register(v.id(), () -> new MachineBlock(properties()));
            MACHINES.add(block);
            ITEMS.add(NativeItems.ITEMS.register(v.id(), () -> new MachineItem(block.get(),new Item.Properties())));
        }
    }
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<MachineEntity>> TYPE = ENTITIES.register("wish_machine", () -> {
        MachineEntity.TYPE = BlockEntityType.Builder.of(MachineEntity::new, MACHINES.stream().map(h -> (Block)h.get()).toArray(Block[]::new)).build(null);
        return MachineEntity.TYPE;
    });
    public static BlockBehaviour.Properties properties() {
        return MachineBlock.machineProperties();
    }
    private NativeMachines() {}
}
