package com.cobbleserverutils.machine;

import net.minecraft.core.HolderLookup;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.*;
import net.minecraft.world.item.crafting.*;
import net.minecraft.world.level.Level;

/** Full dye surround and claw conversion preserve the configuration carried by copied machines. */
public final class MachineCrafting extends CustomRecipe {
    public static RecipeSerializer<MachineCrafting> SERIALIZER;
    public MachineCrafting(CraftingBookCategory category){super(category);}
    public static String dyeModel(DyeColor color){return switch(color){
        case WHITE->"classic";case CYAN,LIGHT_GRAY->"neon";case YELLOW->"solar";case PURPLE,MAGENTA->"lunar";
        case GREEN,LIME->"verdant";case LIGHT_BLUE,BLUE->"glacial";case PINK->"rose";case RED->"crimson";
        case BLACK,GRAY->"obsidian";case ORANGE,BROWN->"copper";
    };}
    private static MachineVariants.Variant variant(ItemStack stack){
        if(!(stack.getItem() instanceof MachineItem))return null;
        String id=BuiltInRegistries.ITEM.getKey(stack.getItem()).getPath();
        for(var v:MachineVariants.ALL)if(v.id().equals(id))return v;return null;
    }
    private ItemStack result(CraftingInput input){
        int occupied=0;for(int i=0;i<input.size();i++)if(!input.getItem(i).isEmpty())occupied++;
        if(input.width()==3&&input.height()==3&&occupied==9){
            ItemStack source=input.getItem(4);var original=variant(source);if(original==null)return ItemStack.EMPTY;
            DyeColor color=null;
            for(int i=0;i<9;i++)if(i!=4){if(!(input.getItem(i).getItem() instanceof DyeItem dye))return ItemStack.EMPTY;if(color!=null&&color!=dye.getDyeColor())return ItemStack.EMPTY;color=dye.getDyeColor();}
            String model=dyeModel(color);String id="wish_machine"+(original.claw()?"_claw":"")+(model.equals("classic")?"":"_"+model);
            return copy(source,id);
        }
        ItemStack source=ItemStack.EMPTY;boolean hook=false;
        for(int i=0;i<input.size();i++){
            var stack=input.getItem(i);if(stack.isEmpty())continue;
            if(variant(stack)!=null&&source.isEmpty())source=stack;
            else if(stack.is(Items.TRIPWIRE_HOOK)&&!hook)hook=true;else return ItemStack.EMPTY;
        }
        var original=variant(source);if(original==null||!hook||original.claw())return ItemStack.EMPTY;
        String model=original.model();return copy(source,"wish_machine_claw"+(model.equals("classic")?"":"_"+model));
    }
    private static ItemStack copy(ItemStack source,String id){
        var item=BuiltInRegistries.ITEM.get(ResourceLocation.fromNamespaceAndPath("cobbleserverutils",id));
        if(item==Items.AIR)return ItemStack.EMPTY;var result=new ItemStack(item);result.applyComponents(source.getComponentsPatch());return result;
    }
    @Override public boolean matches(CraftingInput input,Level level){return !result(input).isEmpty();}
    @Override public ItemStack assemble(CraftingInput input,HolderLookup.Provider registries){return result(input);}
    @Override public boolean canCraftInDimensions(int w,int h){return w*h>=2;}
    @Override public RecipeSerializer<?> getSerializer(){return SERIALIZER;}
}
