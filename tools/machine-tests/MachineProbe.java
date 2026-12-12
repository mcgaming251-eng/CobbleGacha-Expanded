package machinetest;

import com.cobbleserverutils.machine.*;
import net.minecraft.core.*;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.flag.FeatureFlags;
import net.minecraft.world.item.*;
import net.minecraft.world.item.context.DirectionalPlaceContext;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.phys.AABB;
import java.nio.file.*;

/** Temporary test mod only. Never bundled into either deliverable. */
public final class MachineProbe {
    public static void poll(MinecraftServer server){if(Boolean.getBoolean("cg.admin.keepalive")&&Files.exists(Path.of("release41-stop.txt")))try{Files.delete(Path.of("release41-stop.txt"));server.halt(false);}catch(Exception ex){throw new IllegalStateException(ex);}}
    private static void check(boolean pass, String message) { if (!pass) throw new AssertionError(message); }
    public static void run(MinecraftServer server) {
        try {
            if(Boolean.getBoolean("cg.schedule.only")){ScheduleProbe.run(server);return;}
            if(Boolean.getBoolean("cg.permissions.lp")){LuckPermsProbe.run(server);return;}
            var level = server.overworld();
            BlockPos origin = new BlockPos(8, 120, 8);
            level.getChunkAt(origin);
            var box = new AABB(6,118,6,14,126,14);
            CreativeModeTabs.tryRebuildTabContents(FeatureFlags.DEFAULT_FLAGS, true, level.registryAccess());
            int checks = 0;
            for (var variant : MachineVariants.ALL) {
                String id = variant.id();
                var key = ResourceLocation.fromNamespaceAndPath("cobbleserverutils", id);
                var item = BuiltInRegistries.ITEM.get(key);
                var block = BuiltInRegistries.BLOCK.get(key);
                check(item instanceof MachineItem && block instanceof MachineBlock, "Registered block/item: " + id);
                check(BuiltInRegistries.CREATIVE_MODE_TAB.stream().anyMatch(tab -> tab.getDisplayItems().stream().anyMatch(s -> s.is(item))), "Creative tab entry: " + id);
                for (Direction facing : Direction.Plane.HORIZONTAL) {
                    for (int i=0;i<12;i++) level.setBlock(origin.offset(MachineFootprint.x(i),MachineFootprint.y(i),MachineFootprint.z(i)), Blocks.AIR.defaultBlockState(),3);
                    level.getEntitiesOfClass(ItemEntity.class, box).forEach(e -> e.discard());
                    ItemStack stack = new ItemStack(item,3);
                    // A blocked top cell must reject the entire placement and leave the item untouched.
                    BlockPos obstacle = origin.offset(1,2,1);
                    level.setBlock(obstacle,Blocks.STONE.defaultBlockState(),3);
                    var context = new DirectionalPlaceContext(level,origin,facing,stack,Direction.UP);
                    check(((MachineItem)item).place(context) == net.minecraft.world.InteractionResult.FAIL, "Obstructed placement refused");
                    check(stack.getCount()==3 && level.getBlockState(origin).isAir(), "Rejected placement is atomic");
                    level.setBlock(obstacle,Blocks.AIR.defaultBlockState(),3);
                    check(((MachineItem)item).place(context).consumesAction(), "Placement success " + facing);
                    check(stack.getCount()==2,"Exactly one item consumed");
                    for(int i=0;i<12;i++) {
                        var pos=origin.offset(MachineFootprint.x(i),MachineFootprint.y(i),MachineFootprint.z(i));
                        var state=level.getBlockState(pos);
                        check(state.is(block) && state.getValue(MachineBlock.PART)==i,"Part index "+i);
                        check(MachineBlock.anchor(pos,state).equals(origin),"Anchor lookup "+i);
                        check((level.getBlockEntity(pos)!=null)==(i==0),"Only anchor has block entity");
                    }
                    var machine=(MachineEntity)level.getBlockEntity(origin);
                    check(BlockEntity.loadStatic(origin,machine.getBlockState(),machine.saveWithFullMetadata(level.registryAccess()),level.registryAccess()) instanceof MachineEntity,"Block entity survives serialization");
                    machine.dispense();check(machine.opening(level.getGameTime())==0,"Animation starts");
                    check(machine.opening(level.getGameTime()+121)==-1,"Animation finishes");
                    level.destroyBlock(obstacle,true);
                    for(int i=0;i<12;i++) check(level.getBlockState(origin.offset(MachineFootprint.x(i),MachineFootprint.y(i),MachineFootprint.z(i))).isAir(),"Whole cabinet removed");
                    int drops=level.getEntitiesOfClass(ItemEntity.class,box).stream().filter(e->e.getItem().is(item)).mapToInt(e->e.getItem().getCount()).sum();
                    check(drops==1,"Breaking upper part drops exactly one machine, got "+drops);
                    checks++;
                }
            }
            MachineGameplayProbe.run(server);
            MachineCraftProbe.run(server);
            HotfixProbe.run(server);
            TierGameplayProbe.run(server);
            PermissionProbe.run(server);
            EventSimulationProbe.run(server);
            Files.writeString(Path.of("machine-test-result.txt"), "PASS: all twenty creative entries; 80 placements across all variants and all facings; obstructed placement atomicity; twelve cells; one block entity; save/load; animation timing; breaking upper parts removes cabinet and drops exactly one item.\n");
            System.out.println("MACHINE TEST PASS: " + checks + " placement/break cycles");
        } catch (Throwable error) {
            error.printStackTrace();
            try { Files.writeString(Path.of("machine-test-result.txt"), "FAIL: " + error); } catch(Exception ignored) {}
        } finally { if(!Boolean.getBoolean("cg.admin.keepalive"))server.halt(false); }
    }
}

