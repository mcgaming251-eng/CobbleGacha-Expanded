package com.cobbleserverutils.client;

import com.cobblemon.mod.common.api.pokemon.PokemonSpecies;
import com.cobblemon.mod.common.api.pokemon.stats.Stats;
import com.cobbleserverutils.banner.PreviewCompatHooks;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/** The species that the installed Cobblemon and its addons have a model for. Only loaded when Cobblemon is installed. */
final class CardDex {
    private static final Stats[] ORDER = {Stats.HP, Stats.ATTACK, Stats.DEFENCE, Stats.SPECIAL_ATTACK, Stats.SPECIAL_DEFENCE, Stats.SPEED};
    /** The last number of each generation. */
    private static final int[] LAST = {151, 251, 386, 493, 649, 721, 809, 905, 1025};

    record Mon(String id, int number, String name, int generation, List<String> types, int[] stats) {}

    private CardDex() {}

    static List<Mon> all() {
        var all = new ArrayList<Mon>();
        for (var species : PokemonSpecies.getImplemented()) {
            var types = new ArrayList<String>();
            for (var type : species.getTypes()) types.add(type.getName().toLowerCase(Locale.ROOT));
            int[] stats = new int[6];
            for (int i = 0; i < 6; i++) stats[i] = species.getBaseStats().getOrDefault(ORDER[i], 0);
            int number = species.getNationalPokedexNumber(), generation = 0;
            if (number > 0) while (generation < LAST.length && number > LAST[generation]) generation++;
            all.add(new Mon(species.getResourceIdentifier().toString(), number, species.getTranslatedName().getString(), number > 0 && generation < LAST.length ? generation + 1 : 0, types, stats));
        }
        return all;
    }

    static Object stack(String id) { return PreviewCompatHooks.createPokemonStackFromId(id); }
}
