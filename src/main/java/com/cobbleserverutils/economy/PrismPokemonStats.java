package com.cobbleserverutils.economy;

import com.cobblemon.mod.common.api.pokemon.stats.Stats;
import com.cobblemon.mod.common.pokemon.Pokemon;

final class PrismPokemonStats {
    private static final Stats[] STATS = {
        Stats.HP, Stats.ATTACK, Stats.DEFENCE, Stats.SPECIAL_ATTACK, Stats.SPECIAL_DEFENCE, Stats.SPEED
    };

    static int get(Pokemon pokemon, int index) {
        return pokemon.getIvs().get(STATS[index]);
    }

    static void set(Pokemon pokemon, int index, int value) {
        pokemon.setIV(STATS[index], value);
    }

    static String name(int index) {
        return STATS[index].name();
    }

    private PrismPokemonStats() {}
}
