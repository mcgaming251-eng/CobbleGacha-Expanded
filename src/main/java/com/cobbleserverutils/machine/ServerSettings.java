package com.cobbleserverutils.machine;

import com.cobbleserverutils.GachaPools;
import com.cobbleserverutils.GachaTier;
import com.cobbleserverutils.ServerUtils;
import com.cobbleserverutils.economy.ModPermissions;
import com.cobbleserverutils.economy.Pity28;
import com.google.gson.GsonBuilder;
import java.nio.file.*;
import java.util.*;
import java.util.stream.Collectors;
import net.minecraft.server.level.ServerPlayer;

/** Announcements, limits and storage for this server, edited in Server administration. */
public final class ServerSettings {
    public static final String NODE = "settings.manage";
    public static final int MIN_PACKETS = 5, MAX_PACKETS = 200, MAX_COOLDOWN = 600_000, MAX_HISTORY = 5000, MAX_BACKUPS = 100, MAX_LOG_DAYS = 365;

    public static final class Data {
        public boolean announceEpic = true, announceUltra = true, announceLegendary = true, announceMega = true, announceShiny = true;
        public int cooldownMs = 5000, packetsPerSecond = 12, historyEntries = 500, backupsKept = 10, logDays = 30;
        public StarRules stars = new StarRules();
    }

    private static final Path FILE = Path.of("config", "cobblegacha", "server-settings.json");
    private static volatile Data data;

    private ServerSettings() {}

    public static Data get() {
        Data now = data;
        return now != null ? now : load();
    }

    private static synchronized Data load() {
        if (data != null) return data;
        Data loaded = null;
        try {
            if (Files.exists(FILE)) {
                loaded = MachineWire.JSON.fromJson(Files.readString(FILE), Data.class);
                validate(loaded);
            }
        } catch (Exception broken) {
            loaded = null;
            log("Cannot read " + FILE + "; the defaults are used until it is repaired or saved again", broken);
        }
        if (loaded == null) {
            // What the older settings file says, so that updating changes nothing.
            loaded = new Data();
            var old = ServerUtils.INSTANCE.getConfig();
            loaded.cooldownMs = Math.clamp(old.getGachaCooldownSeconds() * 1000L, 0, MAX_COOLDOWN);
            int kept = old.getGachaHistorySize();
            // 20 was the old default, which hid everything before the last two ten-pulls.
            loaded.historyEntries = kept == 20 ? 500 : Math.clamp(kept, 1, MAX_HISTORY);
        }
        return data = loaded;
    }

    /** Reads the file again when a server starts, as it may have been edited in between. */
    static synchronized void reload() { data = null; Constellations.configure(load().stars); }

    static void validate(Data d) {
        if (d == null) throw new IllegalArgumentException("The settings are missing.");
        range("Pull cooldown", d.cooldownMs, 0, MAX_COOLDOWN);
        range("Max packets per second", d.packetsPerSecond, MIN_PACKETS, MAX_PACKETS);
        range("History entries per player", d.historyEntries, 1, MAX_HISTORY);
        range("Backups to keep", d.backupsKept, 1, MAX_BACKUPS);
        range("Days of log to keep", d.logDays, 1, MAX_LOG_DAYS);
        StarRules.validate(d.stars);
    }

    private static void range(String name, int value, int min, int max) {
        if (value < min || value > max) throw new IllegalArgumentException(name + " must be between " + min + " and " + max + ".");
    }

    private static synchronized void save(Data next) throws Exception {
        validate(next);
        Files.createDirectories(FILE.getParent());
        Path pending = Files.createTempFile(FILE.getParent(), "server-settings-", ".tmp");
        try {
            Files.writeString(pending, new GsonBuilder().setPrettyPrinting().create().toJson(next));
            Files.move(pending, FILE, StandardCopyOption.REPLACE_EXISTING);
        } finally {
            Files.deleteIfExists(pending);
        }
        data = next;
        Constellations.configure(next.stars);
    }

    /** Whether the chat hears about this reward. One matching kind is enough. */
    public static boolean announces(GachaTier tier, String reward) {
        Data d = get();
        return tier == GachaTier.EPICO && d.announceEpic || tier == GachaTier.ULTRA && d.announceUltra
                || tier == GachaTier.LENDARIO && d.announceLegendary
                || d.announceShiny && Pity28.shiny(reward) || d.announceMega && mega(reward);
    }

    private static boolean mega(String reward) {
        if (reward == null || !ServerUtils.hasCobblemon()) return false;
        try {
            return Pools.names().contains(reward.replaceFirst("^\\d+x ", ""));
        } catch (RuntimeException | LinkageError unavailable) {
            return false;
        }
    }

    /** Kept apart because the pools need Cobblemon to load. */
    private static final class Pools {
        static Set<String> names() {
            return GachaPools.INSTANCE.getMegaStones().stream().map(item -> new net.minecraft.world.item.ItemStack(item).getHoverName().getString()).collect(Collectors.toSet());
        }
    }

    public static boolean handle(ServerPlayer player, MachineWire.Request request) {
        if (request == null || !request.action.startsWith("SETTINGS_")) return false;
        var view = new MachineWire.View();
        view.section = "SERVER_SETTINGS";
        view.session = "settings";
        try {
            ModPermissions.require(player, NODE);
            switch (request.action) {
                case "SETTINGS_OPEN" -> {}
                case "SETTINGS_SAVE" -> {
                    Data before = get();
                    save(request.settings);
                    String changes = changes(before, request.settings);
                    view.message = changes.isEmpty() ? "Nothing to save; the settings are the same." : "Settings saved.";
                    if (!changes.isEmpty()) ActivityLog.add(player.server, "ADMIN", ActivityLog.name(player), "Change server settings", changes, -1);
                }
                case "SETTINGS_BACKUP" -> {
                    ServerBackups.create(player.server, ActivityLog.name(player), result -> {
                        var done = new MachineWire.View();
                        done.section = "SERVER_SETTINGS";
                        done.session = "settings";
                        done.message = result;
                        done.settings = get();
                        done.backups = ServerBackups.list();
                        MachineWire.reply.accept(player, done);
                    });
                    return true;
                }
                default -> throw new IllegalArgumentException("Unknown settings action");
            }
            view.settings = get();
            view.backups = ServerBackups.list();
        } catch (Exception refused) {
            view.message = refused instanceof IllegalArgumentException || refused instanceof SecurityException ? refused.getMessage() : "The settings could not be saved. See the server log.";
            if (!(refused instanceof IllegalArgumentException) && !(refused instanceof SecurityException)) log("Settings action failed", refused);
        }
        MachineWire.reply.accept(player, view);
        return true;
    }

    static String changes(Data a, Data b) {
        var out = new ArrayList<String>();
        toggled(out, "Epic announcements", a.announceEpic, b.announceEpic);
        toggled(out, "Ultra announcements", a.announceUltra, b.announceUltra);
        toggled(out, "Legendary announcements", a.announceLegendary, b.announceLegendary);
        toggled(out, "Mega announcements", a.announceMega, b.announceMega);
        toggled(out, "Shiny announcements", a.announceShiny, b.announceShiny);
        changed(out, "Pull cooldown (ms)", a.cooldownMs, b.cooldownMs);
        changed(out, "Max packets per second", a.packetsPerSecond, b.packetsPerSecond);
        changed(out, "History entries", a.historyEntries, b.historyEntries);
        changed(out, "Backups to keep", a.backupsKept, b.backupsKept);
        changed(out, "Days of log", a.logDays, b.logDays);
        toggled(out, "Constellations", a.stars.enabled, b.stars.enabled);
        toggled(out, "Copies become fragments", a.stars.duplicates, b.stars.duplicates);
        toggled(out, "Star damage against players", a.stars.players, b.stars.players);
        toggled(out, "Star healing and rescue", a.stars.perks, b.stars.perks);
        changed(out, "Wishlight for extra copies", a.stars.refund, b.stars.refund);
        toggled(out, "Companion revival", a.stars.revive, b.stars.revive);
        changed(out, "Revival price", a.stars.price, b.stars.price);
        changed(out, "Refund for the fallen", a.stars.payback, b.stars.payback);
        if (!a.stars.currency.equals(b.stars.currency)) out.add("Revival currency " + StarRules.currencyName(a.stars.currency) + " to " + StarRules.currencyName(b.stars.currency));
        for (int i = 0; i < StarRules.STARS; i++) for (int k = 0; k < StarRules.MOST.length; k++)
            changed(out, "C" + (i + 1) + " " + StarRules.NAMES.get(k), a.stars.stars.get(i)[k], b.stars.stars.get(i)[k]);
        return String.join(", ", out);
    }
    private static void toggled(List<String> out, String name, boolean a, boolean b) { if (a != b) out.add(name + (b ? " on" : " off")); }
    private static void changed(List<String> out, String name, int a, int b) { if (a != b) out.add(name + " " + a + " to " + b); }

    static void log(String message, Throwable cause) { System.getLogger("CobbleGacha/Server").log(System.Logger.Level.ERROR, message, cause); }
}
