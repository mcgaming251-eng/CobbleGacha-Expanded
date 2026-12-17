package com.cobbleserverutils.machine;

import com.cobbleserverutils.economy.ModPermissions;
import java.nio.file.*;
import java.time.*;
import java.util.*;
import java.util.concurrent.*;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.storage.LevelResource;

/** What players and administrators did with the gacha: one file a day in the world, read and written away from the game thread. */
public final class ActivityLog {
    public static final List<String> KINDS = List.of("ALL", "PULL", "SHOP", "REWARD", "ADMIN", "SYSTEM");
    public static final int PAGE = 12;
    private static final int MOST = 50_000, TEXT = 600;
    private static final com.google.gson.Gson JSON = new com.google.gson.Gson();

    public static final class Entry {
        public long time;
        public String kind = "", player = "", text = "", result = "";
        /** The best rarity of a pull, 0 to 4, or -1. */
        public int tier = -1;
    }

    public record Page(List<Entry> entries, int page, int pages, int total) {}

    private static final ExecutorService FILES = Executors.newSingleThreadExecutor(task -> {
        var thread = new Thread(task, "CobbleGacha activity log");
        thread.setDaemon(true);
        return thread;
    });
    private static volatile boolean warned;

    private ActivityLog() {}

    private static Path folder(MinecraftServer server) { return server.getWorldPath(LevelResource.ROOT).resolve("data").resolve("cobblegacha-log"); }

    static String name(ServerPlayer player) { return player.getGameProfile().getName(); }

    public static void add(MinecraftServer server, String kind, String player, String text, String result, int tier) {
        if (server == null) return;
        var entry = new Entry();
        entry.time = System.currentTimeMillis();
        entry.kind = kind;
        entry.player = player;
        entry.text = cut(text);
        entry.result = cut(result);
        entry.tier = tier;
        Path folder = folder(server);
        FILES.execute(() -> {
            try {
                append(folder, entry);
            } catch (Exception failure) {
                if (!warned) ServerSettings.log("Activity could not be written to " + folder, failure);
                warned = true;
            }
        });
    }

    private static String cut(String text) {
        if (text == null) return "";
        String line = text.replaceAll("[\\r\\n]+", " ").strip();
        return line.length() <= TEXT ? line : line.substring(0, TEXT - 3) + "...";
    }

    /** A wish, with its rewards from the best down. */
    public static void pull(ServerPlayer player, List<? extends com.cobbleserverutils.ResultEntry> results) {
        if (results.isEmpty()) return;
        String banner = "a banner";
        try {
            var field = com.cobbleserverutils.banner.BannerTestRuntime.class.getDeclaredField("SERVER_BANNER");
            field.setAccessible(true);
            var chosen = com.cobbleserverutils.banner.BannerTestRuntime.byIndex(((Number) ((ThreadLocal<?>) field.get(null)).get()).intValue());
            if (chosen != null) banner = chosen.id;
        } catch (ReflectiveOperationException | RuntimeException unknown) {
            // The rewards matter more than the name of their banner.
        }
        var sorted = new ArrayList<com.cobbleserverutils.ResultEntry>(results);
        sorted.sort(Comparator.comparingInt((com.cobbleserverutils.ResultEntry r) -> r.getTier().ordinal()).reversed());
        var out = new StringJoiner(", ");
        String[] names = {"Common", "Rare", "Epic", "Ultra", "Legendary"};
        for (var r : sorted) out.add(r.getDescription() + " [" + names[r.getTier().ordinal()] + "]");
        com.cobbleserverutils.quest.QuestGoals.pulled(player, results, banner);
        add(player.server, "PULL", name(player), "Wish x" + results.size() + " on " + banner, out.toString(), sorted.getFirst().getTier().ordinal());
    }

    static void append(Path folder, Entry entry) throws Exception {
        Files.createDirectories(folder);
        Files.writeString(folder.resolve(LocalDate.ofInstant(Instant.ofEpochMilli(entry.time), ZoneOffset.UTC) + ".jsonl"),
                JSON.toJson(entry) + "\n", StandardOpenOption.CREATE, StandardOpenOption.APPEND);
    }

    /** The log's own files, newest day first. */
    private static List<Path> days(Path folder) throws Exception {
        if (!Files.isDirectory(folder)) return List.of();
        try (var files = Files.list(folder)) {
            return files.filter(f -> f.getFileName().toString().matches("\\d{4}-\\d{2}-\\d{2}\\.jsonl")).sorted(Comparator.reverseOrder()).toList();
        }
    }

    static Page read(Path folder, String kind, String search, int page) throws Exception {
        String wanted = search == null ? "" : search.strip().toLowerCase(Locale.ROOT);
        boolean all = !KINDS.contains(kind) || kind.equals("ALL");
        var found = new ArrayList<Entry>();
        int seen = 0;
        for (Path day : days(folder)) {
            var lines = Files.readAllLines(day);
            for (int i = lines.size() - 1; i >= 0 && seen < MOST; i--) {
                seen++;
                Entry entry;
                try {
                    entry = JSON.fromJson(lines.get(i), Entry.class);
                } catch (com.google.gson.JsonParseException torn) {
                    continue; // A line cut short by a crash.
                }
                if (entry == null || entry.kind == null || entry.player == null || entry.text == null || entry.result == null) continue;
                if (!all && !entry.kind.equals(kind)) continue;
                if (wanted.isEmpty() || (entry.player + " " + entry.text + " " + entry.result).toLowerCase(Locale.ROOT).contains(wanted)) found.add(entry);
            }
            if (seen >= MOST) break;
        }
        int pages = Math.max(1, (found.size() + PAGE - 1) / PAGE), at = Math.clamp(page, 0, pages - 1);
        return new Page(new ArrayList<>(found.subList(at * PAGE, Math.min(found.size(), (at + 1) * PAGE))), at, pages, found.size());
    }

    static void prune(Path folder, int keptDays, LocalDate today) throws Exception {
        String oldest = today.minusDays(keptDays - 1L) + ".jsonl";
        for (Path day : days(folder)) if (day.getFileName().toString().compareTo(oldest) < 0) Files.deleteIfExists(day);
    }

    static void tidy(MinecraftServer server) {
        Path folder = folder(server);
        int kept = ServerSettings.get().logDays;
        FILES.execute(() -> {
            try {
                prune(folder, kept, LocalDate.now(ZoneOffset.UTC));
            } catch (Exception failure) {
                ServerSettings.log("Old activity could not be removed from " + folder, failure);
            }
        });
    }

    /** Waits for the last lines to reach the disk when the server stops. */
    static void finish() {
        try {
            FILES.submit(() -> {}).get(5, TimeUnit.SECONDS);
        } catch (InterruptedException stopped) {
            Thread.currentThread().interrupt();
        } catch (ExecutionException | TimeoutException slow) {
            ServerSettings.log("The last activity may not have been written", slow);
        }
    }

    public static boolean handle(ServerPlayer player, MachineWire.Request request) {
        if (request == null || !request.action.equals("LOG_OPEN")) return false;
        var view = new MachineWire.View();
        view.section = "ACTIVITY_LOG";
        view.session = "log";
        if (!ModPermissions.has(player, "logs.view")) {
            view.message = "Missing permission: cobblegacha.logs.view";
            MachineWire.reply.accept(player, view);
            return true;
        }
        Path folder = folder(player.server);
        String kind = request.value, search = request.query == null ? "" : request.query.substring(0, Math.min(64, request.query.length()));
        int page = request.page;
        FILES.execute(() -> {
            try {
                var read = read(folder, kind, search, page);
                view.log = read.entries();
                view.page = read.page();
                view.pages = read.pages();
                view.logTotal = read.total();
            } catch (Exception failure) {
                view.message = "The log could not be read. See the server log.";
                ServerSettings.log("Activity could not be read from " + folder, failure);
            }
            player.server.execute(() -> { if (!player.hasDisconnected()) MachineWire.reply.accept(player, view); });
        });
        return true;
    }
}
