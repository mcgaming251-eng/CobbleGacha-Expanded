package com.cobbleserverutils.mode;

import com.cobbleserverutils.ServerUtils;
import com.cobbleserverutils.banner.BannerItemStacks;
import com.cobbleserverutils.banner.BannerPoolServerNet;
import com.cobbleserverutils.banner.BannerTestRuntime;
import com.cobbleserverutils.banner.PokemonVariantCatalog24;
import com.cobbleserverutils.economy.ModPermissions;
import com.cobbleserverutils.economy.NetworkFiles;
import com.cobbleserverutils.economy.SettingsSync;
import com.cobbleserverutils.economy.WishTypes27;
import com.cobbleserverutils.machine.EventManager;
import com.cobbleserverutils.machine.MachineWire;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Properties;
import java.util.Set;
import java.util.regex.Pattern;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;

/**
 * The banners that come with the mod, in one set for each supported mod. A server picks the sets whose mods it has by
 * itself, until an administrator chooses them.
 */
public final class BannerSets {
    private static final Path FOLDER = Path.of("config", "cobblegacha"), BANNERS = FOLDER.resolve("cobbleserverutils-banners.properties"),
            NOTES = FOLDER.resolve("banner-sets.properties"), BACKUP = FOLDER.resolve("cobbleserverutils-banners.before-sets.properties");
    private static final String AUTO = "automatic", CHOSEN = "chosen";
    private static MinecraftServer ready;

    private BannerSets() {}

    // ------------------------------------------------------------------ installing

    /** Called every tick; the sets are brought up to date once, when everything else of the server has started. */
    public static void tick(MinecraftServer server) {
        if (ready == server) return;
        ready = server;
        try {
            if (SettingsSync.shared("banners")) {
                // Servers that share their banners can have different mods, so nothing changes without being asked.
                ServerUtils.INSTANCE.getLOGGER().info("Default banners: shared with other servers, so they only change on the Default banners page.");
                return;
            }
            if (EventManager.pausesBanners()) {
                ServerUtils.INSTANCE.getLOGGER().info("Default banners: a server event is using the banners; they are checked at the next start.");
                return;
            }
            var report = update(server, null);
            ServerUtils.INSTANCE.getLOGGER().info("Default banners: {} added, {} updated, {} removed, {} given another animation.", report.added.size(), report.updated.size(), report.removed.size(), report.animated);
        } catch (Exception failure) {
            ServerUtils.INSTANCE.getLOGGER().error("The default banners could not be updated", failure);
        }
    }

    public static boolean available(BannerSetFile.Set set) {
        return set.mod().equals("minecraft") || com.cobbleserverutils.platform.loader.PlatformLoader.getInstance().isModLoaded(set.mod());
    }

    private static boolean wanted(Properties notes, BannerSetFile.Set set) {
        return available(set) && (automatic(notes) || chosen(notes).contains(set.id()));
    }

    private static boolean automatic(Properties notes) { return !"false".equals(notes.getProperty(AUTO)); }
    private static Set<String> chosen(Properties notes) { return new LinkedHashSet<>(List.of(notes.getProperty(CHOSEN, "").split(","))); }

    private static synchronized BannerSetPlan.Report update(MinecraftServer server, BannerSetFile.Set restore) throws IOException {
        return update(server, notes(), restore);
    }

    private static synchronized BannerSetPlan.Report update(MinecraftServer server, Properties notes, BannerSetFile.Set restore) throws IOException {
        // Reading them first writes the starting file on a new server.
        BannerTestRuntime.allBanners();
        boolean first = !Files.exists(NOTES);
        var file = new ArrayList<>(Files.readAllLines(BANNERS, StandardCharsets.UTF_8));
        var plan = plan(server.registryAccess(), file, notes);
        if (first) plan.remember(BannerSetFile.all());
        if (restore != null) plan.restore(restore);
        else plan.run(BannerSetFile.all(), set -> wanted(notes, set));
        if (plan.report.changed()) {
            if (first && !Files.exists(BACKUP) && BannerTestRuntime.allBanners().size() > 1) Files.copy(BANNERS, BACKUP);
            write(BANNERS, file);
            BannerTestRuntime.reload();
        }
        var lines = new ArrayList<String>();
        lines.add("# Which default banners this server uses. Change them on the Default banners page in Server administration.");
        lines.add(AUTO + "=" + automatic(notes));
        lines.add(CHOSEN + "=" + notes.getProperty(CHOSEN, ""));
        if (notes.containsKey(BannerSetPlan.MIXED)) lines.add(BannerSetPlan.MIXED + "=true");
        notes.stringPropertyNames().stream().filter(key -> key.startsWith(BannerSetPlan.GIVEN)).sorted().forEach(key -> lines.add(key + "=" + notes.getProperty(key)));
        write(NOTES, lines);
        return plan.report;
    }

    private static BannerSetPlan plan(HolderLookup.Provider registries, List<String> file, Properties notes) throws IOException {
        var saved = new Properties();
        saved.load(new java.io.StringReader(String.join("\n", file)));
        return new BannerSetPlan(file, notes, new Server(registries), id -> {
            var banner = BannerTestRuntime.byId(id);
            return banner != null && BannerTestRuntime.isActive(banner);
        }, id -> {
            String start = saved.getProperty("schedule." + id + ".startEpochMs", "0").strip();
            return !start.equals("0") && !start.equals(saved.getProperty("schedule." + id + ".consumedStartEpochMs", "0").strip());
        });
    }

    private static Properties notes() throws IOException {
        var notes = new Properties();
        if (Files.exists(NOTES)) try (var reader = Files.newBufferedReader(NOTES)) { notes.load(reader); }
        return notes;
    }

    private static void write(Path target, List<String> lines) throws IOException {
        Files.createDirectories(FOLDER);
        Path pending = Files.createTempFile(FOLDER, "sets-", ".tmp");
        try {
            Files.write(pending, lines, StandardCharsets.UTF_8);
            NetworkFiles.move(pending, target, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
        } finally {
            Files.deleteIfExists(pending);
        }
    }

    /** The items and Pokemon this server really has. */
    private static final class Server implements BannerSetFile.Stock {
        private final HolderLookup.Provider registries;
        private final Map<String, List<String>> items = new HashMap<>();

        Server(HolderLookup.Provider registries) { this.registries = registries; }

        @Override public List<String> items(String id, boolean featured) { return items.computeIfAbsent((featured ? "!" : "") + id, key -> find(id, featured)); }

        private List<String> find(String id, boolean featured) {
            if (id.contains("*")) {
                var fits = Pattern.compile("\\Q" + id.replace("*", "\\E.*\\Q") + "\\E").asMatchPredicate();
                var found = new ArrayList<String>();
                BuiltInRegistries.ITEM.keySet().stream().map(ResourceLocation::toString).filter(fits).sorted().forEach(name -> found.addAll(find(name, featured)));
                return found;
            }
            int data = id.indexOf('[');
            var key = ResourceLocation.tryParse(data < 0 ? id : id.substring(0, data));
            if (key == null || !BuiltInRegistries.ITEM.containsKey(key)) return List.of();
            if (data < 0 && !featured) return List.of(id);
            try {
                var stack = BannerItemStacks.parse(id, registries);
                BannerItemStacks.setFeatured(stack, featured);
                return List.of(BannerItemStacks.fromStack(stack, registries));
            } catch (Exception unusable) {
                ServerUtils.INSTANCE.getLOGGER().warn("Default banners: {} cannot be used here ({})", id, unusable.getMessage());
                return List.of();
            }
        }

        @Override public boolean pokemon(String id) {
            if (!ServerUtils.hasCobblemon()) return false;
            if (PokemonVariantCatalog24.entry(id) == null) return false;
            var species = PokemonVariantCatalog24.findSpecies(id);
            return species != null && species.getImplemented();
        }
    }

    // ------------------------------------------------------------------ the settings page

    public static boolean handle(ServerPlayer player, MachineWire.Request request) {
        if (!request.action.startsWith("BANNER_SETS_")) return false;
        if (!player.hasPermissions(2)) return true;
        String message = "";
        if (!request.action.equals("BANNER_SETS_OPEN")) {
            try {
                for (String node : List.of("banners.create", "banners.edit", "banners.delete")) ModPermissions.require(player, node);
                if (EventManager.pausesBanners()) throw new IllegalArgumentException("A server event is using the banners. Try again when it has ended.");
                message = request.action.equals("BANNER_SETS_RESTORE") ? restore(player.server, request.value) : save(player.server, request.value);
                for (ServerPlayer member : player.server.getPlayerList().getPlayers()) {
                    WishTypes27.sync(member);
                    BannerPoolServerNet.send(member);
                }
            } catch (IllegalArgumentException | SecurityException refused) {
                message = refused.getMessage();
            } catch (Exception failure) {
                ServerUtils.INSTANCE.getLOGGER().error("The default banners could not be changed", failure);
                message = "The banners could not be saved. The server log has the reason.";
            }
        }
        try {
            MachineWire.reply.accept(player, view(player.server, message));
        } catch (IOException failure) {
            ServerUtils.INSTANCE.getLOGGER().error("The default banners could not be read", failure);
        }
        return true;
    }

    private static String save(MinecraftServer server, String choice) throws IOException {
        var notes = notes();
        if (choice.equals("AUTO")) {
            notes.setProperty(AUTO, "true");
        } else {
            var ids = BannerSetFile.all().stream().map(BannerSetFile.Set::id).toList();
            var chosen = new ArrayList<String>();
            for (String id : choice.split(",")) if (!id.isBlank()) {
                if (!ids.contains(id)) throw new IllegalArgumentException("This server does not know the banner set " + id + ".");
                chosen.add(id);
            }
            // What was chosen while its mod is away comes back with it.
            for (String id : chosen(notes)) if (ids.contains(id) && !chosen.contains(id) && !available(set(id))) chosen.add(id);
            notes.setProperty(AUTO, "false");
            notes.setProperty(CHOSEN, String.join(",", chosen));
        }
        return "Default banners saved. " + told(update(server, notes, null));
    }

    private static String restore(MinecraftServer server, String id) throws IOException {
        var set = set(id);
        if (set == null || !available(set)) throw new IllegalArgumentException("The mod for that set is not on this server.");
        if (!wanted(notes(), set)) throw new IllegalArgumentException("Turn the set on first.");
        return set.title() + " restored. " + told(update(server, set));
    }

    private static String told(BannerSetPlan.Report report) {
        var parts = new ArrayList<String>();
        if (!report.added.isEmpty()) parts.add(report.added.size() + " added");
        if (!report.updated.isEmpty()) parts.add(report.updated.size() + " updated");
        if (!report.removed.isEmpty()) parts.add(report.removed.size() + " removed");
        String text = parts.isEmpty() ? "No banner had to change." : String.join(", ", parts) + ".";
        if (!report.running.isEmpty()) text += " Left as they are because they are running or planned: " + names(report.running) + ".";
        if (!report.kept.isEmpty()) text += " Kept because you changed them: " + names(report.kept) + ".";
        return text;
    }

    private static String names(List<String> names) {
        return names.size() <= 4 ? String.join(", ", names) : String.join(", ", names.subList(0, 3)) + " and " + (names.size() - 3) + " more";
    }

    private static BannerSetFile.Set set(String id) { return BannerSetFile.all().stream().filter(set -> set.id().equals(id)).findFirst().orElse(null); }

    private static synchronized MachineWire.View view(MinecraftServer server, String message) throws IOException {
        var notes = notes();
        var file = Files.exists(BANNERS) ? Files.readAllLines(BANNERS, StandardCharsets.UTF_8) : List.<String>of();
        var plan = plan(server.registryAccess(), new ArrayList<>(file), notes);
        var stock = new Server(server.registryAccess());
        var order = BannerSetFile.order(file);
        var view = new MachineWire.View();
        view.section = "BANNER_SETS";
        view.mode = GachaProfiles.current().name();
        view.message = message;
        view.automatic = automatic(notes);
        view.shared = SettingsSync.shared("banners");
        for (var set : BannerSetFile.all()) {
            var row = new MachineWire.BannerSet();
            row.id = set.id();
            row.available = available(set);
            row.on = wanted(notes, set);
            boolean pokemon = false, companions = false;
            for (var banner : set.banners()) {
                boolean here = order.contains(banner.id());
                // While its mod is away nothing can be said about a set's banners.
                String state = here ? plan.untouched(banner.id()) ? "HERE" : "CHANGED"
                        : !row.available ? "" : BannerSetFile.write(set, banner, stock) == null ? "WAITING"
                        : notes.containsKey(BannerSetPlan.GIVEN + banner.id()) ? "DELETED" : "";
                row.states.add(state);
                for (var tier : banner.rewards().values()) for (var reward : tier) {
                    pokemon |= reward.pokemon();
                    companions |= !reward.pokemon() && ModeRules.PROVIDERS.contains(reward.id().substring(0, reward.id().indexOf(':'))) && ModeRules.companion(reward.id());
                }
            }
            row.fits = !pokemon && !companions || pokemon && GachaProfiles.usesPokemon() || companions && GachaProfiles.usesCompanions();
            view.sets.add(row);
        }
        return view;
    }
}
