package machinetest;

import com.cobbleserverutils.machine.*;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.*;
import net.minecraft.world.item.crafting.*;
import net.minecraft.world.level.Level;
import java.util.*;

/** Exercise the actual datapack recipe manager with both loaders' registered items and serializer. */
public final class MachineCraftProbe {
    private static int checks;
    private static void check(boolean result,String detail){checks++;if(!result)throw new AssertionError(detail);}
    private static Item item(String id){return BuiltInRegistries.ITEM.get(ResourceLocation.parse("cobbleserverutils:"+id));}
    private static ItemStack craft(Level level,int w,int h,ItemStack... stacks){
        var input=CraftingInput.of(w,h,List.of(stacks));
        var recipe=level.getRecipeManager().getRecipeFor(RecipeType.CRAFTING,input,level).orElseThrow(()->new AssertionError("No recipe for "+List.of(stacks)));
        return recipe.value().assemble(input,level.registryAccess());
    }
    private static ItemStack stack(Item item){return new ItemStack(item);}
    public static void run(net.minecraft.server.MinecraftServer server)throws Exception{
        checks=0;var level=server.overworld();Item board=item("raspberry_pi_pico_board");check(board!=Items.AIR,"Pico board registered");
        var made=craft(level,3,3,stack(Items.GLASS),stack(Items.GLASS),stack(Items.GLASS),stack(Items.GOLD_INGOT),stack(Items.QUARTZ),stack(Items.GOLD_INGOT),stack(Items.REDSTONE),stack(Items.REDSTONE),stack(Items.REDSTONE));
        check(made.is(board)&&made.getCount()==1,"exact board recipe produces one board");
        made=craft(level,3,3,stack(Items.IRON_BARS),stack(Items.REDSTONE_LAMP),stack(Items.IRON_BARS),stack(Items.GLASS),stack(board),stack(Items.GLASS),stack(Items.IRON_BLOCK),stack(Items.IRON_BLOCK),stack(Items.IRON_BLOCK));
        check(made.is(item("wish_machine"))&&made.getCount()==1,"exact machine recipe produces one classic machine");
        var marker=new net.minecraft.nbt.CompoundTag();marker.putString("test_configuration","preserved");
        for(var variant:MachineVariants.ALL){
            for(DyeColor color:DyeColor.values()){
                var source=new ItemStack(item(variant.id()),3);source.set(net.minecraft.core.component.DataComponents.CUSTOM_DATA,net.minecraft.world.item.component.CustomData.of(marker));
                var grid=new ItemStack[9];Arrays.fill(grid,new ItemStack(DyeItem.byColor(color)));grid[4]=source;
                var output=craft(level,3,3,grid);String model=MachineCrafting.dyeModel(color),expected="wish_machine"+(variant.claw()?"_claw":"")+(model.equals("classic")?"":"_"+model);
                check(output.is(item(expected))&&output.getCount()==1,"dye result "+variant.id()+" / "+color);
                check(output.getComponentsPatch().equals(source.getComponentsPatch())&&source.getCount()==3,"dyeing preserves configuration without mutating input");
            }
            if(!variant.claw()){
                var source=new ItemStack(item(variant.id()));source.set(net.minecraft.core.component.DataComponents.CUSTOM_DATA,net.minecraft.world.item.component.CustomData.of(marker));
                var output=craft(level,2,1,source,stack(Items.TRIPWIRE_HOOK));
                String expected="wish_machine_claw"+(variant.model().equals("classic")?"":"_"+variant.model());check(output.is(item(expected))&&output.getComponentsPatch().equals(source.getComponentsPatch()),"claw conversion preserves model theme and data");
            }
        }
        var custom=new MachineCrafting(CraftingBookCategory.REDSTONE);var bad=new ItemStack[9];Arrays.fill(bad,stack(Items.RED_DYE));bad[4]=stack(item("wish_machine"));bad[0]=stack(Items.BLUE_DYE);
        check(!custom.matches(CraftingInput.of(3,3,List.of(bad)),level),"mixed dyes rejected");bad[0]=ItemStack.EMPTY;check(!custom.matches(CraftingInput.of(3,3,List.of(bad)),level),"partial dye ring rejected");
        check(!custom.matches(CraftingInput.of(2,1,List.of(stack(item("wish_machine_claw")),stack(Items.TRIPWIRE_HOOK))),level),"claw cannot be upgraded repeatedly");
        for(String event:MachineSounds.EVENTS)check(BuiltInRegistries.SOUND_EVENT.containsKey(ResourceLocation.parse("cobbleserverutils:"+event)),"registered sound "+event);
        check(MachineSounds.eventAt(false,10).equals("machine.motor")&&MachineSounds.eventAt(true,55).equals("machine.motor"),"normal and claw motor timings");
        check(MachineSounds.eventAt(false,120).equals("machine.ready")&&MachineSounds.eventAt(true,121).isEmpty(),"ready cue matches collectible tick and stops");
        check(BuiltInRegistries.CREATIVE_MODE_TAB.stream().anyMatch(tab->tab.getDisplayItems().stream().anyMatch(s->s.is(board))),"board available in creative");
        java.nio.file.Files.writeString(java.nio.file.Path.of("machine-crafting-result.txt"),"PASS: "+checks+" crafting/audio checks: exact core and machine recipes; all 20 machines x 16 dyes; config preservation; claw conversions; invalid dye layouts; registered sound cues and timing; creative board.\n");
    }
}
