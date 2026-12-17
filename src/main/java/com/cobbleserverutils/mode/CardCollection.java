package com.cobbleserverutils.mode;

import com.cobbleserverutils.PlayerDataStore;
import com.cobbleserverutils.ServerUtils;
import com.cobbleserverutils.banner.BannerItemStacks;
import com.cobbleserverutils.banner.BannerTestRuntime;
import com.cobbleserverutils.banner.PokemonVariantCatalog24;
import com.cobbleserverutils.economy.Economy67;
import com.cobbleserverutils.economy.ModPermissions;
import com.cobbleserverutils.economy.ShopModel67;
import com.cobbleserverutils.economy.WishKind27;
import com.cobbleserverutils.economy.WishTypes27;
import com.cobbleserverutils.machine.ActivityLog;
import com.cobbleserverutils.machine.BannerTierRules;
import com.cobbleserverutils.machine.BannerTuning;
import com.cobbleserverutils.machine.Constellations;
import com.cobbleserverutils.machine.MachineWire;
import com.cobbleserverutils.machine.ServerSettings;
import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Properties;
import java.util.Set;
import java.util.TreeSet;
import java.util.UUID;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.storage.LevelResource;

/**
 * Which cards of the gallery a player has, and the rewards for filling it. A card is written as in the gallery: p: and the
 * species, or c: and the companion's entity. What can be collected follows the gacha mode and the banners of the server.
 */
public final class CardCollection {
    public static final String FOLDER = "cobblegacha-collection", SECTION = "COLLECTION";
    private static final Path FILE = Path.of("config", "cobblegacha", "collection.json");
    private static final Gson JSON = new Gson();
    /** How many companions each supported mod has, for those that are not installed. */
    private static final Map<String, Integer> COMPANIONS = Map.of("gachawaifus", 168, "touhou_little_maid", 1, "waifucraft", 92, CompanionRewards.EVO, 15);
    /** Long enough for the wish to be over, as the message would otherwise give away what it brought. */
    private static final int HOLD = 20 * 15;

    /** What one player has. */
    private static final class Album {
        Set<String> cards = new TreeSet<>();
        /** What was won before the collection existed has been looked up. */
        boolean caughtUp;
        transient boolean broken;
    }

    /** What the gallery shows. The admin page also gets the settings. */
    public static final class Page {
        public boolean locked, rewards, admin;
        public List<String> owned = new ArrayList<>();
        /** Cards that nothing on this server gives at the moment. */
        public List<String> beyond = new ArrayList<>();
        public List<Goal> goals = new ArrayList<>();
        /** The cards of each special group, such as the starters, by the group's label in Cobblemon. */
        public Map<String, List<String>> groups = new LinkedHashMap<>();
        public CollectionRules.Data settings;
    }
    public static final class Goal {
        public String id = "", name = "", wish = "";
        public int have, cards, pulls;
        public List<Prize> prizes = new ArrayList<>();

        public boolean ready(Prize prize) { return !prize.claimed && (prize.card.isEmpty() ? have >= prize.need : prize.has && !prize.empty()); }
    }
    public static final class Prize {
        public int step, percent, need, pulls, light, prism, count;
        public String item = "";
        public boolean claimed;
        /** The card that gives this reward by itself, and whether the player has it. Empty when a number of cards is needed. */
        public String card = "";
        public boolean has;

        public boolean empty() { return pulls == 0 && light == 0 && prism == 0 && item.isEmpty(); }
    }

    /** All cards of this server, and those of them that can be had. */
    private record Cards(Map<String, Integer> pokemon, Set<String> legendaries, Set<String> companions, Set<String> within) {}

    /** The collection whose cards each have a reward of their own. */
    public static final String LEGENDARIES = "LEGENDARIES";
    /** Cobblemon's labels for special species, and what players know them as. */
    public static final Map<String, String> GROUPS = new LinkedHashMap<>();
    static {
        GROUPS.put("legendary", "Legendaries");
        GROUPS.put("mythical", "Mythicals");
        GROUPS.put("ultra_beast", "Ultra Beasts");
        GROUPS.put("paradox", "Paradox");
        GROUPS.put("powerhouse", "Powerhouses");
        GROUPS.put("starter", "Starters");
        GROUPS.put("fossil", "Fossils");
        GROUPS.put("baby", "Babies");
    }

    private static volatile CollectionRules.Data rules;
    private static final Map<UUID, Album> ALBUMS = new HashMap<>();
    private static final Map<UUID, Integer> WAITING = new HashMap<>();
    private static final Map<UUID, Set<String>> TOLD = new HashMap<>();
    private static Cards cards;
    private static Properties seen;
    private static GachaProfiles.Mode seenMode;
    private static MinecraftServer running;

    private CardCollection() {}

    // ------------------------------------------------------------------ settings

    public static CollectionRules.Data rules() {
        var now = rules;
        return now != null ? now : load();
    }

    private static synchronized CollectionRules.Data load() {
        if (rules != null) return rules;
        CollectionRules.Data loaded = null;
        try {
            if (Files.exists(FILE)) {
                loaded = JSON.fromJson(Files.readString(FILE), CollectionRules.Data.class);
                CollectionRules.validate(loaded);
            }
        } catch (IOException | RuntimeException broken) {
            loaded = null;
            ServerUtils.INSTANCE.getLOGGER().error("Cannot read {}; the usual collection settings are used until it is repaired or saved again", FILE, broken);
        }
        if (loaded == null) CollectionRules.validate(loaded = new CollectionRules.Data());
        return rules = loaded;
    }

    private static synchronized void save(CollectionRules.Data next) throws IOException {
        CollectionRules.validate(next);
        for (var track : List.of(next.companions, next.pokemon, next.generations)) for (var step : track.steps) if (step.percent > 0 && !step.item.isEmpty()) {
            try {
                Economy67.prepareQuestReward(offer(step.item, step.count));
            } catch (IllegalArgumentException wrong) {
                throw new IllegalArgumentException("\"" + step.item + "\" at " + step.percent + "% cannot be given: " + wrong.getMessage() + ".");
            }
        }
        if (!next.legendary.item.isEmpty()) try {
            Economy67.prepareQuestReward(offer(next.legendary.item, next.legendary.count));
        } catch (IllegalArgumentException wrong) {
            throw new IllegalArgumentException("\"" + next.legendary.item + "\" for legendaries cannot be given: " + wrong.getMessage() + ".");
        }
        Files.createDirectories(FILE.getParent());
        Path pending = Files.createTempFile(FILE.getParent(), "collection-", ".tmp");
        try {
            Files.writeString(pending, new GsonBuilder().setPrettyPrinting().create().toJson(next));
            Files.move(pending, FILE, StandardCopyOption.REPLACE_EXISTING);
        } finally {
            Files.deleteIfExists(pending);
        }
        rules = next;
        cards = null;
    }

    private static ShopModel67.Offer offer(String item, int count) {
        var offer = new ShopModel67.Offer();
        offer.id = "collection";
        offer.name = "Collection reward";
        offer.value = item;
        offer.quantity = count;
        return offer;
    }

    // ------------------------------------------------------------------ the records

    private static Path file(MinecraftServer server, UUID player) { return server.getWorldPath(LevelResource.ROOT).resolve("data").resolve(FOLDER).resolve(player + ".json"); }

    private static void follow(MinecraftServer server) {
        if (running == server) return;
        running = server;
        ALBUMS.clear();
        WAITING.clear();
        TOLD.clear();
        rules = null;
        cards = null;
    }

    private static Album album(ServerPlayer player) {
        follow(player.server);
        var known = ALBUMS.get(player.getUUID());
        if (known != null) return known;
        var album = new Album();
        Path file = file(player.server, player.getUUID());
        try {
            if (Files.exists(file)) {
                album = JSON.fromJson(Files.readString(file), Album.class);
                if (album == null || album.cards == null) throw new IOException("The file is incomplete");
            }
        } catch (IOException | RuntimeException failure) {
            album = new Album();
            album.broken = true;
            ServerUtils.INSTANCE.getLOGGER().error("Cannot read {}; this player's card collection is off until it is repaired and the server restarted", file, failure);
        }
        ALBUMS.put(player.getUUID(), album);
        if (!album.caughtUp && !album.broken) {
            catchUp(player, album);
            album.caughtUp = true;
            keep(player, album);
        }
        return album;
    }

    /** Cards from wishes made before there was a collection: the companions on record, and the Pokemon in the wish history. */
    private static void catchUp(ServerPlayer player, Album album) {
        try {
            for (String companion : Constellations.owned(player)) album.cards.add("c:" + companion);
            if (!ServerUtils.hasCobblemon()) return;
            var names = Dex.names();
            for (var entry : PlayerDataStore.INSTANCE.get(player).getHistory()) {
                int end = entry.getDesc().indexOf(" (Lv. ");
                String id = end < 0 ? null : names.get(entry.getDesc().substring(0, end).toLowerCase(Locale.ROOT));
                if (id != null) album.cards.add("p:" + id);
            }
        } catch (RuntimeException | LinkageError failure) {
            ServerUtils.INSTANCE.getLOGGER().warn("[CobbleGacha] Earlier wishes of {} could not be added to the card collection", player.getGameProfile().getName(), failure);
        }
    }

    private static void keep(ServerPlayer player, Album album) {
        if (album.broken) return;
        Path file = file(player.server, player.getUUID());
        try {
            Files.createDirectories(file.getParent());
            Path pending = file.resolveSibling(player.getUUID() + ".tmp");
            Files.writeString(pending, JSON.toJson(album));
            Files.move(pending, file, StandardCopyOption.REPLACE_EXISTING);
        } catch (IOException failure) {
            ServerUtils.INSTANCE.getLOGGER().error("Cannot save {}", file, failure);
        }
    }

    private static void add(ServerPlayer player, String card) {
        try {
            var album = album(player);
            if (album.broken || !album.cards.add(card)) return;
            keep(player, album);
            WAITING.put(player.getUUID(), player.server.getTickCount() + HOLD);
        } catch (RuntimeException | LinkageError failure) {
            // Whatever the player just won matters more than its card.
            ServerUtils.INSTANCE.getLOGGER().warn("[CobbleGacha] The card {} could not be added", card, failure);
        }
    }

    /** A companion from a banner, or one that the player owns in the world. */
    public static void companion(ServerPlayer player, String id, boolean wished) {
        if (wished || rules().outsideCompanions && GachaProfiles.usesCompanions()) add(player, "c:" + id);
    }

    public static void pokemon(ServerPlayer player, String species, boolean wished) {
        if (species != null && (wished || rules().outsidePokemon && GachaProfiles.usesPokemon())) add(player, "p:" + species);
    }

    /** A Pokemon the player caught, hatched, revived or evolved. The argument is Cobblemon's. */
    public static void raised(ServerPlayer player, Object pokemon) {
        if (player != null && pokemon != null && rules().outsidePokemon && GachaProfiles.usesPokemon()) pokemon(player, Dex.id(pokemon), false);
    }

    // ------------------------------------------------------------------ what there is

    /** Kept apart because it needs Cobblemon to load. */
    private static final class Dex {
        private static final Set<String> TYPES = Set.of("normal", "fire", "water", "grass", "electric", "ice", "fighting", "poison", "ground", "flying",
                "psychic", "bug", "rock", "ghost", "dragon", "dark", "steel", "fairy");
        private static final int[] LAST = {151, 251, 386, 493, 649, 721, 809, 905, 1025};

        /** Every species with a model and its generation, 0 for those of addons. The gallery has a card for each of them. */
        static Map<String, Integer> all() {
            var all = new LinkedHashMap<String, Integer>();
            for (var species : com.cobblemon.mod.common.api.pokemon.PokemonSpecies.getImplemented()) {
                boolean fits = true;
                for (var type : species.getTypes()) fits &= TYPES.contains(type.getName().toLowerCase(Locale.ROOT));
                if (!fits) continue;
                int number = species.getNationalPokedexNumber(), generation = 0;
                if (number > 0) while (generation < LAST.length && number > LAST[generation]) generation++;
                all.put("p:" + species.getResourceIdentifier(), number > 0 && generation < LAST.length ? generation + 1 : 0);
            }
            return all;
        }

        /** Those of the cards whose species is marked as legendary or mythical, also by addons, in the order of the Pokedex. */
        static Set<String> legendaries(Set<String> cards) {
            var found = new java.util.LinkedHashSet<String>();
            com.cobblemon.mod.common.api.pokemon.PokemonSpecies.getImplemented().stream().filter(Dex::legendary)
                    .sorted(java.util.Comparator.comparingInt(species -> species.getNationalPokedexNumber() > 0 ? species.getNationalPokedexNumber() : Integer.MAX_VALUE))
                    .map(species -> "p:" + species.getResourceIdentifier()).filter(cards::contains).forEach(found::add);
            return found;
        }

        /** Only groups that this server has cards of. */
        static Map<String, List<String>> groups(Set<String> cards) {
            var groups = new LinkedHashMap<String, List<String>>();
            for (String label : GROUPS.keySet()) {
                var of = com.cobblemon.mod.common.api.pokemon.PokemonSpecies.getImplemented().stream().filter(species -> species.getLabels().contains(label))
                        .map(species -> "p:" + species.getResourceIdentifier()).filter(cards::contains).toList();
                if (!of.isEmpty()) groups.put(label, of);
            }
            return groups;
        }

        static String name(String card) {
            var species = com.cobblemon.mod.common.api.pokemon.PokemonSpecies.getByIdentifier(ResourceLocation.parse(card.substring(2)));
            return species == null ? card.substring(2) : species.getName();
        }

        private static boolean legendary(com.cobblemon.mod.common.pokemon.Species species) { return species.getLabels().contains("legendary") || species.getLabels().contains("mythical"); }

        static Map<String, String> names() {
            var names = new HashMap<String, String>();
            for (var species : com.cobblemon.mod.common.api.pokemon.PokemonSpecies.getImplemented())
                names.putIfAbsent(species.getName().toLowerCase(Locale.ROOT), species.getResourceIdentifier().toString());
            return names;
        }

        /** What banners without a list of their own give. */
        static void shared(Set<String> into) {
            var pools = com.cobbleserverutils.GachaPools.INSTANCE;
            for (var pool : List.of(pools.getRare(), pools.getEpic(), pools.getUltra(), pools.getLegendary()))
                for (var species : pool) into.add("p:" + species.getResourceIdentifier());
        }

        static String id(Object pokemon) { return ((com.cobblemon.mod.common.pokemon.Pokemon) pokemon).getSpecies().getResourceIdentifier().toString(); }

        /** The Pokemon this player had first. Traded ones belong to somebody else's collection. */
        static Set<String> raised(ServerPlayer player) {
            var found = new HashSet<String>();
            var storage = com.cobblemon.mod.common.Cobblemon.INSTANCE.getStorage();
            String self = player.getUUID().toString();
            for (var pokemon : storage.getParty(player)) if (pokemon != null && self.equals(pokemon.getOriginalTrainer())) found.add("p:" + id(pokemon));
            for (var pokemon : storage.getPC(player)) if (pokemon != null && self.equals(pokemon.getOriginalTrainer())) found.add("p:" + id(pokemon));
            return found;
        }
    }

    private static Set<String> companions() {
        var all = new HashSet<String>();
        for (var item : GachaProfiles.companionRewards()) {
            var id = CompanionRewards.entityId(new ItemStack(BuiltInRegistries.ITEM.get(item)));
            if (id != null) all.add("c:" + id);
        }
        return all;
    }

    /** Worked out again when the mode, the banners or the settings change. */
    private static Cards cards() {
        var properties = BannerTuning.properties();
        var mode = GachaProfiles.current();
        if (cards != null && properties == seen && mode == seenMode) return cards;
        var rules = rules();
        Map<String, Integer> pokemon = GachaProfiles.usesPokemon() ? Dex.all() : Map.of();
        Set<String> companions = GachaProfiles.usesCompanions() ? companions() : Set.of(), within = new HashSet<>();
        if (rules.outsidePokemon) within.addAll(pokemon.keySet());
        if (rules.outsideCompanions) within.addAll(companions);
        boolean shared = false;
        for (var banner : BannerTestRuntime.allBanners()) {
            if (!ModeRules.fits(banner.id)) continue;
            String key = "banner." + banner.id + ".";
            if (!Boolean.parseBoolean(properties.getProperty(key + "customPools", "false"))) {
                shared = true;
                continue;
            }
            for (String tier : BannerTierRules.TIERS) {
                if (!Boolean.parseBoolean(properties.getProperty(key + "rarityEnabled." + tier, "true"))) continue;
                for (String one : properties.getProperty(key + "pokemon." + tier, "").split(",")) {
                    String id = PokemonVariantCatalog24.baseId(one);
                    if (!id.isEmpty()) within.add("p:" + (id.indexOf(':') < 0 ? "cobblemon:" + id : id));
                }
                if (!companions.isEmpty()) for (String item : BannerItemStacks.splitItems(properties.getProperty(key + "items." + tier, "")))
                    if (ModeRules.companion(item)) within.add("c:" + entity(item));
            }
        }
        if (shared && !pokemon.isEmpty()) Dex.shared(within);
        within.removeIf(card -> !pokemon.containsKey(card) && !companions.contains(card));
        seen = properties;
        seenMode = mode;
        return cards = new Cards(pokemon, pokemon.isEmpty() ? Set.of() : Dex.legendaries(pokemon.keySet()), companions, within);
    }

    private static String entity(String item) {
        try {
            return String.valueOf(CompanionRewards.entityId(new ItemStack(BuiltInRegistries.ITEM.get(ResourceLocation.parse(ModeRules.itemId(item))))));
        } catch (Exception damaged) {
            return "";
        }
    }

    // ------------------------------------------------------------------ the rewards

    private static CollectionRules.Track track(String goal) { return goal.equals("COMPANIONS") ? rules().companions : goal.equals("POKEMON") ? rules().pokemon : rules().generations; }

    private static List<Goal> goals(ServerPlayer player, Album album) {
        var goals = new ArrayList<Goal>();
        if (!rules().locked || !rules().rewards || album.broken) return goals;
        var all = cards();
        if (!all.companions.isEmpty()) {
            int full = all.companions.size();
            for (var mod : COMPANIONS.entrySet()) if (all.companions.stream().noneMatch(card -> card.startsWith("c:" + mod.getKey() + ":"))) full += mod.getValue();
            goal(goals, player, album, "COMPANIONS", "All companions", all.companions, full);
        }
        if (!all.pokemon.isEmpty()) {
            goal(goals, player, album, "POKEMON", "Whole Pokédex", all.pokemon.keySet(), all.pokemon.size());
            legendaries(goals, player, album, all.legendaries);
            String[] places = {"Kanto", "Johto", "Hoenn", "Sinnoh", "Unova", "Kalos", "Alola", "Galar", "Paldea"};
            for (int i = 1; i <= 9; i++) {
                var of = new HashSet<String>();
                for (var one : all.pokemon.entrySet()) if (one.getValue() == i) of.add(one.getKey());
                goal(goals, player, album, "GEN" + i, places[i - 1], of, of.size());
            }
        }
        return goals;
    }

    private static void goal(List<Goal> goals, ServerPlayer player, Album album, String id, String name, Set<String> of, int full) {
        var track = track(id);
        var goal = new Goal();
        for (String card : of) {
            boolean has = album.cards.contains(card);
            if (has) goal.have++;
            if (has || cards().within.contains(card)) goal.cards++;
        }
        if (!track.on || goal.cards == 0) return;
        goal.id = id;
        goal.name = name;
        goal.wish = track.wish;
        goal.pulls = CollectionRules.total(rules(), track, goal.cards, full);
        for (int i = 0; i < track.steps.size(); i++) {
            var step = track.steps.get(i);
            if (step.percent == 0) continue;
            var prize = new Prize();
            prize.step = i;
            prize.percent = step.percent;
            prize.need = CollectionRules.need(step.percent, goal.cards);
            prize.pulls = CollectionRules.pulls(track, i, goal.pulls);
            prize.light = step.light;
            prize.prism = step.prism;
            prize.item = step.item;
            prize.count = step.count;
            prize.claimed = Economy67.questClaimed(player, receipt(id, prize));
            goal.prizes.add(prize);
        }
        goals.add(goal);
    }

    /** A reward for each of them, instead of some for a share of all. */
    private static void legendaries(List<Goal> goals, ServerPlayer player, Album album, Set<String> of) {
        var each = rules().legendary;
        var goal = new Goal();
        int claimed = 0;
        for (String card : of) {
            var prize = new Prize();
            prize.card = card;
            prize.has = album.cards.contains(card);
            if (prize.has) goal.have++;
            else if (!cards().within.contains(card)) continue;
            goal.cards++;
            prize.light = each.light;
            prize.prism = each.prism;
            prize.item = each.item;
            prize.count = each.count;
            prize.claimed = Economy67.questClaimed(player, receipt(LEGENDARIES, prize));
            if (prize.claimed) claimed++;
            goal.prizes.add(prize);
        }
        if (!each.on || goal.cards == 0) return;
        for (var prize : goal.prizes) prize.pulls = prize.claimed ? each.pulls : CollectionRules.next(each, claimed);
        goal.id = LEGENDARIES;
        goal.name = "Legendaries";
        goal.wish = each.wish;
        goal.pulls = (int) Math.min(each.most, (long) goal.cards * each.pulls);
        goals.add(goal);
    }

    private static String receipt(String goal, Prize prize) { return prize.card.isEmpty() ? "collection:" + goal + ":" + prize.step : "collection:LEGENDARY:" + prize.card.substring(2); }

    /** which is empty for everything, a collection, or a collection and one of its cards with a / between them. */
    private static String claim(ServerPlayer player, Album album, String which) {
        int slash = which.indexOf('/');
        String only = slash < 0 ? "" : which.substring(slash + 1);
        if (slash >= 0) which = which.substring(0, slash);
        int given = 0;
        var total = new LinkedHashMap<String, Integer>();
        String stopped = "";
        for (var goal : goals(player, album)) {
            if (!which.isEmpty() && !which.equals(goal.id)) continue;
            int singles = 0, pulls = 0, claimed = (int) goal.prizes.stream().filter(prize -> prize.claimed).count();
            var kind = WishKind27.parse(goal.wish);
            String named = "";
            for (var prize : goal.prizes) {
                if (!prize.card.isEmpty()) prize.pulls = CollectionRules.next(rules().legendary, claimed);
                if (!only.isEmpty() && !only.equals(prize.card) || !goal.ready(prize)) continue;
                try {
                    if (!Economy67.claimQuestTyped52(player, receipt(goal.id, prize), prize.pulls, prize.light, prize.prism, 0,
                            prize.item.isEmpty() ? null : offer(prize.item, prize.count), kind)) continue;
                } catch (IllegalArgumentException refused) {
                    stopped = refused.getMessage();
                    continue;
                }
                given++;
                if (prize.pulls > 0) total.merge(kind.label, prize.pulls, Integer::sum);
                if (prize.light > 0) total.merge("Wishlight", prize.light, Integer::sum);
                if (prize.prism > 0) total.merge("Wishprism", prize.prism, Integer::sum);
                if (!prize.item.isEmpty()) total.merge(new ItemStack(BuiltInRegistries.ITEM.get(ResourceLocation.parse(prize.item))).getHoverName().getString(), prize.count, Integer::sum);
                if (prize.card.isEmpty()) ActivityLog.add(player.server, "REWARD", player.getGameProfile().getName(), "Card collection: " + goal.name + " " + prize.percent + "%", prize.pulls + " " + kind.label, -1);
                else {
                    claimed++;
                    singles++;
                    pulls += prize.pulls;
                    named = Dex.name(prize.card);
                }
            }
            if (singles > 0) ActivityLog.add(player.server, "REWARD", player.getGameProfile().getName(), "Card collection: " + (singles == 1 ? named : singles + " legendaries"), pulls + " " + kind.label, -1);
        }
        if (given == 0) return stopped.isEmpty() ? "There is nothing to claim yet." : stopped;
        WishTypes27.sync(player);
        player.playNotifySound(SoundEvents.PLAYER_LEVELUP, SoundSource.PLAYERS, .7f, 1.2f);
        var text = new ArrayList<String>();
        total.forEach((name, amount) -> text.add(amount + " " + name + (amount != 1 && name.endsWith("Wish") ? "es" : "")));
        return "Claimed" + (text.isEmpty() ? "." : ": " + String.join(", ", text) + ".") + (stopped.isEmpty() ? "" : " " + stopped);
    }

    /** Tells players about rewards that became ready, once their wish is over. */
    public static void tick(MinecraftServer server) {
        follow(server);
        if (WAITING.isEmpty()) return;
        int now = server.getTickCount();
        for (var entry : List.copyOf(WAITING.entrySet())) {
            if (entry.getValue() > now) continue;
            WAITING.remove(entry.getKey());
            var player = server.getPlayerList().getPlayer(entry.getKey());
            if (player == null || !rules().notify) continue;
            try {
                var told = TOLD.computeIfAbsent(player.getUUID(), id -> new HashSet<>());
                for (var goal : goals(player, album(player))) {
                    var fresh = goal.prizes.stream().filter(prize -> goal.ready(prize) && told.add(receipt(goal.id, prize))).toList();
                    for (var prize : fresh) if (prize.card.isEmpty())
                        player.sendSystemMessage(Component.literal("Card collection: " + prize.percent + "% of " + goal.name + ". Claim your reward in the Card Gallery."));
                    if (!fresh.isEmpty() && !fresh.getFirst().card.isEmpty()) player.sendSystemMessage(Component.literal(fresh.size() == 1
                            ? "Card collection: " + Dex.name(fresh.getFirst().card) + ". Claim your reward in the Card Gallery."
                            : "Card collection: " + fresh.size() + " legendary rewards are ready. Claim them in the Card Gallery."));
                }
            } catch (RuntimeException failure) {
                ServerUtils.INSTANCE.getLOGGER().warn("[CobbleGacha] Collection rewards could not be checked", failure);
            }
        }
    }

    // ------------------------------------------------------------------ talking to the game

    public static boolean handle(ServerPlayer player, MachineWire.Request request) {
        if (!request.action.startsWith("COLLECTION_")) return false;
        var view = new MachineWire.View();
        view.section = SECTION;
        view.session = "collection";
        boolean settings = request.action.equals("COLLECTION_SETTINGS") || request.action.equals("COLLECTION_SAVE");
        try {
            follow(player.server);
            if (settings) {
                ModPermissions.require(player, ServerSettings.NODE);
                if (request.action.equals("COLLECTION_SAVE")) {
                    save(request.collection);
                    view.message = "Collection settings saved.";
                }
            }
            var album = album(player);
            if (rules().outsidePokemon && GachaProfiles.usesPokemon() && !album.broken && album.cards.addAll(Dex.raised(player))) keep(player, album);
            if (album.broken) view.message = "Your collection could not be read. Tell an administrator.";
            if (request.action.equals("COLLECTION_CLAIM")) view.message = claim(player, album, request.id == null ? "" : request.id);
            view.collection = page(player, album, settings);
        } catch (IllegalArgumentException | SecurityException refused) {
            view.message = refused.getMessage();
        } catch (Exception failure) {
            view.message = "That did not work. See the server log.";
            ServerUtils.INSTANCE.getLOGGER().error("Card collection request failed", failure);
        }
        MachineWire.reply.accept(player, view);
        return true;
    }

    private static Page page(ServerPlayer player, Album album, boolean settings) {
        var page = new Page();
        page.locked = rules().locked && !album.broken;
        page.rewards = page.locked && rules().rewards;
        page.admin = ModPermissions.has(player, ServerSettings.NODE);
        if (settings) page.settings = rules();
        if (page.locked) {
            var all = cards();
            for (var of : List.of(all.pokemon.keySet(), all.companions)) for (String card : of) {
                if (album.cards.contains(card)) page.owned.add(card);
                else if (!all.within.contains(card)) page.beyond.add(card);
            }
        }
        page.goals = goals(player, album);
        if (GachaProfiles.usesPokemon()) page.groups = Dex.groups(cards().pokemon.keySet());
        return page;
    }
}
