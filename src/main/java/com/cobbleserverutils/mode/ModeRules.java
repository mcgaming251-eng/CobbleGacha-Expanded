package com.cobbleserverutils.mode;

import com.cobbleserverutils.banner.BannerItemStacks;
import com.cobbleserverutils.banner.BannerTestRuntime;
import com.cobbleserverutils.machine.BannerTierRules;
import com.cobbleserverutils.machine.BannerTuning;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Base64;
import java.util.HashMap;
import java.util.HexFormat;
import java.util.List;
import java.util.Map;
import java.util.Properties;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.TagParser;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;

/**
 * Which rewards and banners belong to the gacha mode the server runs. Pokemon need Cobblemon or Mixed mode, companions
 * need Waifu or Mixed mode, and plain items fit everywhere.
 */
public final class ModeRules {
    private static final String ENCODED = "cobblegacha:stack/";
    /** The supported companion mods. */
    static final Set<String> PROVIDERS = Set.of("gachawaifus", "touhou_little_maid", "waifucraft", CompanionRewards.EVO);
    private static final Set<String> POKEMON_ITEMS = Set.of("cobbleserverutils:iv_prism", "cobbleserverutils:poke_vial");
    private static final Set<String> STAR_ITEMS = Set.of("cobbleserverutils:star_fragment", "cobbleserverutils:universal_star");
    private static final Map<String, Boolean> COMPANIONS = new ConcurrentHashMap<>();

    /** The kinds of character a banner can give. */
    public record Kinds(boolean pokemon, boolean companions) {
        boolean none() { return !pokemon && !companions; }
        boolean fits(boolean usesPokemon, boolean usesCompanions) { return pokemon && usesPokemon || companions && usesCompanions; }
    }

    private static Properties seen;
    private static GachaProfiles.Mode seenMode;
    private static Map<String, Boolean> fitting = new HashMap<>();

    private ModeRules() {}

    // ------------------------------------------------------------------ rewards

    /** Whether a banner reward, as written in the banner file, is a companion of one of the supported mods. */
    public static boolean companion(String spec) {
        if (spec == null || spec.isBlank()) return false;
        if (COMPANIONS.size() > 4096) COMPANIONS.clear();
        return COMPANIONS.computeIfAbsent(spec, text -> {
            try {
                return companionItem(itemId(text));
            } catch (Exception damaged) {
                return false;
            }
        });
    }

    /** The same for an item saved with its data, as the gacha machines keep them. */
    public static boolean companionData(String data) {
        if (data == null || PROVIDERS.stream().noneMatch(data::contains)) return false;
        return companion(ENCODED + 's' + HexFormat.of().formatHex(data.getBytes(StandardCharsets.UTF_8)));
    }

    /** The plain item id inside a reward text. */
    static String itemId(String spec) throws Exception {
        String text = spec.strip();
        if (text.startsWith(ENCODED)) {
            String data = new String(HexFormat.of().parseHex(text.substring(ENCODED.length() + 1)), StandardCharsets.UTF_8);
            if (text.charAt(ENCODED.length()) == 's') return TagParser.parseTag(data).getString("id");
            text = data.strip();
        }
        int end = text.length();
        for (char mark : new char[]{'[', '{'}) if (text.indexOf(mark) >= 0) end = Math.min(end, text.indexOf(mark));
        return text.substring(0, end).strip();
    }

    private static boolean companionItem(String id) {
        var key = ResourceLocation.tryParse(id);
        if (key == null || !PROVIDERS.contains(key.getNamespace())) return false;
        // Without its mod nobody can tell what it was, and it could not be given either.
        return !BuiltInRegistries.ITEM.containsKey(key) || CompanionRewards.kind(new ItemStack(BuiltInRegistries.ITEM.get(key))) != null;
    }

    /** The item rewards of one rarity that this mode gives. */
    public static List<String> items(String raw) {
        var items = BannerItemStacks.splitItems(raw);
        return GachaProfiles.usesCompanions() ? items : items.stream().filter(item -> !companion(item)).toList();
    }

    /** Whether an item should be offered by the shop, quests, daily rewards and chests in this mode. */
    public static boolean item(String id) {
        if (id == null) return true;
        if (POKEMON_ITEMS.contains(id)) return GachaProfiles.usesPokemon();
        if (STAR_ITEMS.contains(id)) return GachaProfiles.usesCompanions();
        int colon = id.indexOf(':');
        return colon < 0 || !PROVIDERS.contains(id.substring(0, colon)) || GachaProfiles.usesCompanions() || !companion(id);
    }

    public static List<?> daily(List<?> rewards) {
        return rewards.stream().filter(next -> !(next instanceof com.cobbleserverutils.banner.DailyRewardSettings21.Reward reward) || item(reward.item)).toList();
    }

    // ------------------------------------------------------------------ banners

    /** The characters in the rarities that are switched on. Banners without their own rewards use the server's Pokemon. */
    public static Kinds kinds(Properties properties, String id) {
        String key = "banner." + id + ".";
        if (!Boolean.parseBoolean(properties.getProperty(key + "customPools", "false"))) return new Kinds(true, false);
        boolean pokemon = false, companions = false;
        for (String tier : BannerTierRules.TIERS) {
            if (!Boolean.parseBoolean(properties.getProperty(key + "rarityEnabled." + tier, "true"))) continue;
            pokemon |= filled(properties.getProperty(key + "pokemon." + tier, ""));
            String items = properties.getProperty(key + "items." + tier, "");
            if (!companions && filled(items)) companions = BannerItemStacks.splitItems(items).stream().anyMatch(ModeRules::companion);
        }
        return new Kinds(pokemon, companions);
    }

    /** A list of only commas and spaces holds nothing. */
    private static boolean filled(String list) { return !list.replace(',', ' ').isBlank(); }

    public static boolean fits(Properties properties, String id) {
        var kinds = kinds(properties, id);
        if (!kinds.none()) return kinds.fits(GachaProfiles.usesPokemon(), GachaProfiles.usesCompanions());
        if (GachaProfiles.usesPokemon()) return true;
        for (String tier : BannerTierRules.TIERS) if (filled(properties.getProperty("banner." + id + ".items." + tier, ""))) return true;
        return false;
    }

    /** Whether players can use a saved banner in the current mode. */
    public static synchronized boolean fits(String id) {
        if (id == null) return true;
        try {
            var properties = BannerTuning.properties();
            var mode = GachaProfiles.current();
            if (properties != seen || mode != seenMode) {
                seen = properties;
                seenMode = mode;
                fitting = new HashMap<>();
            }
            return fitting.computeIfAbsent(id, banner -> fits(properties, banner));
        } catch (RuntimeException unreadable) {
            return true;
        }
    }

    /** The rarities players can win: one that holds only characters of another mode counts as switched off. */
    public static boolean[] live(Properties properties, String id, boolean[] enabled, double[] weights) {
        String key = "banner." + id + ".";
        if (!Boolean.parseBoolean(properties.getProperty(key + "customPools", "false"))) return enabled;
        boolean[] live = enabled.clone();
        double total = 0;
        for (int i = 0; i < live.length; i++) {
            String tier = BannerTierRules.TIERS[i], items = properties.getProperty(key + "items." + tier, "");
            boolean pokemon = filled(properties.getProperty(key + "pokemon." + tier, ""));
            if (live[i] && (pokemon || filled(items)) && !(pokemon && GachaProfiles.usesPokemon()) && items(items).isEmpty()) live[i] = false;
            if (live[i]) total += weights[i];
        }
        return total > 0 ? live : enabled;
    }

    /** The banner editor's list with one more entry, which names the banners of other modes and what they hold. */
    public static String catalog(String list) {
        try {
            var properties = BannerTuning.properties();
            var other = new ArrayList<String>();
            for (var banner : BannerTestRuntime.allBanners()) {
                if (fits(banner.id)) continue;
                var kinds = kinds(properties, banner.id);
                other.add(banner.id + "=" + (kinds.pokemon() ? "P" : "") + (kinds.companions() ? "E" : ""));
            }
            return other.isEmpty() ? list : list + ";OTHER," + Base64.getUrlEncoder().withoutPadding().encodeToString(String.join(",", other).getBytes(StandardCharsets.UTF_8));
        } catch (RuntimeException unreadable) {
            return list;
        }
    }
}
