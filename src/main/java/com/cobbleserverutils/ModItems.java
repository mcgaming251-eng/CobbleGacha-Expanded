package com.cobbleserverutils;
import com.cobbleserverutils.neoforge.NativeItems;import com.cobbleserverutils.economy.WishKind27;import net.minecraft.resources.ResourceLocation;import net.minecraft.world.item.Item;import net.minecraft.world.item.crafting.RecipeSerializer;
/** Retained accessors backed by native deferred registries. */
public final class ModItems {public static final ModItems INSTANCE=new ModItems();public Item getARCEUS_WISH(){return NativeItems.WISHES.get(WishKind27.GACHA).get();}public Item getPOKE_VIAL(){return NativeItems.POKE_VIAL.get();}public RecipeSerializer<?> getPOKE_VIAL_REPAIR_SERIALIZER(){return NativeItems.VIAL_REPAIR.get();}public ResourceLocation id(String name){return NativeItems.id(name);}public void register(){}}
