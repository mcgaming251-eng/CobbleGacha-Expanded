package com.cobbleserverutils.neoforge;

import com.cobbleserverutils.economy.WishKind27;
import java.util.*;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.item.*;
import net.minecraft.world.item.crafting.*;
import net.neoforged.neoforge.registries.*;

public final class NativeItems {
    public static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(CobbleGachaNeoForge.ID);
    public static final DeferredRegister<CreativeModeTab> TABS = DeferredRegister.create(Registries.CREATIVE_MODE_TAB, CobbleGachaNeoForge.ID);
    public static final DeferredRegister<SoundEvent> SOUNDS = DeferredRegister.create(Registries.SOUND_EVENT, CobbleGachaNeoForge.ID);
    public static final DeferredRegister<RecipeSerializer<?>> SERIALIZERS = DeferredRegister.create(Registries.RECIPE_SERIALIZER, CobbleGachaNeoForge.ID);
    public static final Map<WishKind27, DeferredItem<Item>> WISHES = new EnumMap<>(WishKind27.class);
    public static final DeferredItem<Item> WISHLIGHT = ITEMS.registerSimpleItem("wishlight");
    public static final DeferredItem<Item> WISHPRISM = ITEMS.registerSimpleItem("wishprism");
    public static final DeferredItem<Item> POTENTIAL_PRISM = ITEMS.registerSimpleItem("iv_prism");
    public static final DeferredItem<Item> PICO_BOARD = ITEMS.registerSimpleItem("raspberry_pi_pico_board",new Item.Properties().rarity(Rarity.UNCOMMON));
    public static final DeferredItem<Item> STAR_FRAGMENT = ITEMS.register("star_fragment", com.cobbleserverutils.machine.StarItem::makeFragment);
    public static final DeferredItem<Item> STAR_GOGGLES = ITEMS.register("star_goggles", com.cobbleserverutils.machine.Goggles::make);
    public static final DeferredItem<Item> UNIVERSAL_STAR = ITEMS.register("universal_star", com.cobbleserverutils.machine.StarItem::makeUniversal);
    public static final DeferredHolder<RecipeSerializer<?>,SimpleCraftingRecipeSerializer<com.cobbleserverutils.machine.MachineCrafting>> MACHINE_CRAFTING=SERIALIZERS.register("machine_crafting",()->{
        var serializer=new SimpleCraftingRecipeSerializer<com.cobbleserverutils.machine.MachineCrafting>(com.cobbleserverutils.machine.MachineCrafting::new);com.cobbleserverutils.machine.MachineCrafting.SERIALIZER=serializer;return serializer;
    });
    private static NativeVialConfig vialConfig;
    public static NativeVialConfig vialConfig() {
        if (vialConfig == null) vialConfig = NativeVialConfig.read();
        return vialConfig;
    }
    public static final DeferredItem<Item> POKE_VIAL = ITEMS.register("poke_vial", NativeItems::createVial);
    public static final DeferredHolder<RecipeSerializer<?>, SimpleCraftingRecipeSerializer<NativeVialRepair>> VIAL_REPAIR = SERIALIZERS.register("poke_vial_repair", () -> new SimpleCraftingRecipeSerializer<>(NativeVialRepair::new));
    static {
        for (WishKind27 kind : WishKind27.values()) {
            WISHES.put(kind, ITEMS.registerSimpleItem(kind.itemId, new Item.Properties().rarity(Rarity.EPIC)));
        }
        TABS.register("general", () -> CreativeModeTab.builder()
            .title(Component.translatable("itemGroup.cobbleserverutils.general"))
            .icon(() -> new ItemStack(WISHES.get(WishKind27.GACHA).get()))
            .displayItems((parameters, output) -> {
                for (WishKind27 kind : WishKind27.values()) output.accept(WISHES.get(kind).get());
                output.accept(WISHLIGHT.get()); output.accept(WISHPRISM.get());
                output.accept(PICO_BOARD.get());
                // Filled on the player's side, which knows the server's gacha mode from its sync.
                if (com.cobbleserverutils.client.WishClient27.companionMode()) {
                    output.accept(UNIVERSAL_STAR.get());
                    output.accept(STAR_GOGGLES.get());
                }
                if (com.cobbleserverutils.client.WishClient27.pokemonMode()) {
                    output.accept(POTENTIAL_PRISM.get());
                    output.accept(POKE_VIAL.get());
                }
                NativeMachines.ITEMS.forEach(item -> output.accept(item.get()));
            }).build());
        // Sound names are preserved so the animation migration can retain every cue.
        try (var input = NativeItems.class.getResourceAsStream("/assets/cobbleserverutils/sounds.json")) {
            if (input == null) throw new IllegalStateException("Missing sound registry");
            var sounds = com.google.gson.JsonParser.parseReader(new java.io.InputStreamReader(input, java.nio.charset.StandardCharsets.UTF_8)).getAsJsonObject();
            for (String key : sounds.keySet()) SOUNDS.register(key, () -> SoundEvent.createVariableRangeEvent(id(key)));
        } catch (java.io.IOException e) { throw new IllegalStateException("Cannot read sound registry", e); }
    }
    public static ResourceLocation id(String path) { return ResourceLocation.fromNamespaceAndPath(CobbleGachaNeoForge.ID, path); }
    public static WishKind27 kind(ItemStack stack) {
        for (WishKind27 kind : WishKind27.values()) if (stack.is(WISHES.get(kind))) return kind;
        return null;
    }
    private static Item createVial() {
        Item.Properties properties = new Item.Properties().durability(vialConfig().maxCharge()).rarity(Rarity.RARE);
        return com.cobbleserverutils.ServerUtils.hasCobblemon()
                ? new NativePokeVial(properties)
                : new Item(properties);
    }

    private NativeItems() {}
}
