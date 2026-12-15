package com.cobbleserverutils.machine;

import com.cobbleserverutils.ServerUtils;
import com.cobbleserverutils.banner.BannerTestRuntime;
import com.cobbleserverutils.banner.PokemonEntrySettingsHooks;
import com.cobbleserverutils.banner.PokemonVariantCatalog24;
import com.cobbleserverutils.economy.WishTypes27;
import com.cobbleserverutils.mode.GachaProfiles;
import net.minecraft.server.level.ServerPlayer;
import java.util.*;

/** Tells a player how a Pokemon on a visible banner is handed out: its level, shiny chance, IVs and held item. */
public final class RewardStats {
    public static final String SECTION = "REWARD_STATS";
    private static final String[] IVS = {"HP", "ATK", "DEF", "SPA", "SPD", "SPE"};
    private static final String[] FORMS = {"", "alola", "galar", "hisui", "paldea"}, GENDERS = {"", "Male", "Female", "Genderless"};

    private RewardStats() {}

    public static boolean handle(ServerPlayer player, MachineWire.Request request) {
        if (!SECTION.equals(request.action)) return false;
        var view = new MachineWire.View();
        view.section = SECTION;
        view.session = "reward-stats";
        var row = new MachineWire.Row();
        row.id = request.id == null ? "" : request.id;
        row.group = String.valueOf(request.value);
        row.count = request.amount;
        view.rows.add(row);
        try {
            fill(row);
        } catch (Exception failure) {
            view.message = "The server could not read this reward's settings.";
            ServerUtils.INSTANCE.getLOGGER().warn("[CobbleGacha] Could not read reward stats for {}: {}", row.id, failure.toString());
        }
        MachineWire.reply.accept(player, view);
        return true;
    }

    private static void fill(MachineWire.Row row) throws Exception {
        var banner = visible(row.count);
        String tier = row.group.toLowerCase(Locale.ROOT), id = row.id.trim().toLowerCase(Locale.ROOT);
        if (banner == null || !List.of("common", "rare", "epic", "ultra", "legendary").contains(tier) || !GachaProfiles.usesPokemon())
            throw new IllegalArgumentException("not on a visible banner");
        var properties = WishTypes27.properties();
        String prefix = "banner." + banner.id + ".";
        if (!GachaProfiles.usesBanner(properties, banner.id)) throw new IllegalArgumentException("banner not in this mode");
        // Banners on the shared pools ignore the per-Pokemon settings, exactly as the pull does.
        boolean custom = Boolean.parseBoolean(properties.getProperty(prefix + "customPools", "false")), legendary = tier.equals("legendary");
        var config = ServerUtils.INSTANCE.getConfig();
        Object settings = custom ? settings(banner.id, id) : null;

        int level = settings == null ? 0 : number(settings, "level").intValue();
        if (level <= 0) level = legendary ? config.getLegendaryPokemonLevel() : config.getGachaPokemonLevel();
        row.stats.put("level", level);

        double shiny = legendary ? Math.clamp(config.getLegendaryShinyChancePercent(), 0, 100) : tier.equals("ultra") ? 100 : 0;
        int shinyMode = settings == null ? 0 : number(settings, "shinyMode").intValue();
        if (shinyMode != 0) shiny = shinyMode == 2 ? 100 : shinyMode == 3 ? number(settings, "shinyChance").doubleValue() : 0;
        row.ranges.put("shiny", shiny <= 0 ? "Never" : shiny >= 100 ? "Always" : String.format(Locale.ROOT, shiny == Math.rint(shiny) ? "%.0f%%" : "%.1f%%", shiny));

        int min = legendary ? 3 : 0, max = legendary ? 6 : 0;
        String low = custom ? properties.getProperty(prefix + "iv." + tier + ".min") : null, high = custom ? properties.getProperty(prefix + "iv." + tier + ".max") : null;
        if (low != null || high != null) {
            min = iv(low, min);
            max = Math.max(min, iv(high, max));
        }
        row.ranges.put("perfect", max == 0 ? "None guaranteed" : min == max ? min + " guaranteed" : min + " to " + max + " guaranteed");
        if (settings != null && Boolean.TRUE.equals(field(settings, "ivOverride"))) {
            int[] fixed = (int[]) field(settings, "iv");
            for (int i = 0; i < 6; i++) if (fixed[i] >= 0) row.stats.put(IVS[i], fixed[i]);
        }

        String form = PokemonVariantCatalog24.form(id);
        if (settings != null) {
            if (form.isBlank()) form = FORMS[Math.clamp(number(settings, "formIndex").intValue(), 0, FORMS.length - 1)];
            row.ranges.put("nature", String.valueOf(field(settings, "nature")).trim());
            row.ranges.put("ability", String.valueOf(field(settings, "ability")).trim());
            row.ranges.put("gender", GENDERS[Math.clamp(number(settings, "gender").intValue(), 0, GENDERS.length - 1)]);
            row.icon = String.valueOf(field(settings, "heldItem")).trim().toLowerCase(Locale.ROOT);
        }
        row.ranges.put("form", form);
        row.pokemon = true;
    }

    private static BannerTestRuntime.BannerDef visible(int index) {
        for (var banner : BannerTestRuntime.visibleBanners()) if (banner.index == index) return banner;
        for (var upcoming : BannerTestRuntime.upcomingBanners()) if (upcoming.banner.index == index) return upcoming.banner;
        return null;
    }

    private static Object settings(String banner, String id) throws Exception {
        var load = PokemonEntrySettingsHooks.class.getDeclaredMethod("loadForBanner", String.class);
        load.setAccessible(true);
        return ((Map<?, ?>) load.invoke(null, banner)).get(id);
    }

    private static int iv(String text, int fallback) {
        try {
            return Math.clamp(Integer.parseInt(text.trim()), 0, 6);
        } catch (RuntimeException unset) {
            return fallback;
        }
    }

    private static Number number(Object owner, String name) throws Exception { return (Number) field(owner, name); }

    private static Object field(Object owner, String name) throws Exception {
        var field = owner.getClass().getDeclaredField(name);
        field.setAccessible(true);
        return field.get(owner);
    }
}
