package com.cobbleserverutils.client;

import com.cobblemon.mod.common.api.abilities.Abilities;
import com.cobblemon.mod.common.api.pokemon.Natures;
import com.cobblemon.mod.common.api.pokemon.stats.Stats;
import com.cobblemon.mod.common.item.PokemonItem;
import com.cobblemon.mod.common.pokemon.FormData;
import java.util.*;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;

/** What Cobblemon knows about a species. Only loaded when Cobblemon is installed. */
final class RewardStatsMon {
    private static final Stats[] ORDER = {Stats.HP, Stats.ATTACK, Stats.DEFENCE, Stats.SPECIAL_ATTACK, Stats.SPECIAL_DEFENCE, Stats.SPEED};
    record Type(String name, int color) {}
    record Info(List<Type> types, int[] base, String size, List<String> abilities) {}

    private RewardStatsMon() {}

    static Info read(ItemStack stack) {
        if (!(stack.getItem() instanceof PokemonItem item)) return null;
        var renderable = item.asRenderablePokemon(stack);
        if (renderable == null) return null;
        FormData form = renderable.getForm();
        var types = new ArrayList<Type>();
        for (var type : form.getTypes()) types.add(new Type(type.getDisplayName().getString(), 0xff000000 | type.getPrimaryColor()));
        int[] base = new int[6];
        for (int i = 0; i < 6; i++) base[i] = form.getBaseStats().getOrDefault(ORDER[i], 0);
        var abilities = new LinkedHashSet<String>();
        for (var ability : form.getAbilities()) abilities.add(Component.translatable(ability.getTemplate().getDisplayName()).getString());
        // Cobblemon stores decimetres and hectograms.
        return new Info(types, base, String.format(Locale.ROOT, "%.1f m  /  %.1f kg", form.getHeight() / 10, form.getWeight() / 10), List.copyOf(abilities));
    }

    static String nature(String id) {
        var nature = Natures.getNature(id.substring(id.indexOf(':') + 1));
        return nature == null ? RewardStatsPage.pretty(id) : Component.translatable(nature.getDisplayName()).getString();
    }

    static String ability(String id) {
        var ability = Abilities.get(id.substring(id.indexOf(':') + 1).replace("_", ""));
        return ability == null ? RewardStatsPage.pretty(id) : Component.translatable(ability.getDisplayName()).getString();
    }
}
