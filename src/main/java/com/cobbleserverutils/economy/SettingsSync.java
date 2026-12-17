package com.cobbleserverutils.economy;

import com.cobbleserverutils.quest.QuestFrameworkConfig;
import com.cobbleserverutils.quest.QuestView67;
import java.io.IOException;
import java.util.*;
import java.util.concurrent.*;
import java.util.function.Consumer;

/** One revisioned JSON document per enabled category in the wallet's PostgreSQL network. */
public final class SettingsSync {
    public record CategoryStatus(String state, long revision, long lastSuccessEpochMs) {}
    public record Status(boolean postgresqlEnabled, boolean syncEnabled, List<String> categories, String state,
                         Map<String, CategoryStatus> health) {}
    private record Binding(String local, Consumer<PostgresWallets.Row> apply) {}
    private static final System.Logger LOG = System.getLogger("CobbleGacha/Settings");
    private static volatile SettingsSync active;
    private final PostgresWallets db;
    private final Map<String, Binding> bindings;
    private final Map<String, Long> revisions = new HashMap<>();
    private final Map<String, CategoryStatus> health = new LinkedHashMap<>();
    private final ScheduledExecutorService polling = Executors.newSingleThreadScheduledExecutor(task -> {
        Thread worker = new Thread(task, "CobbleGacha settings sync");
        worker.setDaemon(true);
        return worker;
    });
    private boolean warned;

    private SettingsSync(PostgresWallets db, Map<String, Binding> bindings) {
        this.db = db;
        this.bindings = bindings;
    }

    static void start(Executor server, Runnable notifyRankings) {
        SettingsSync sync = null;
        try {
            var config = BankStore67.networkConfig();
            List<String> categories = config.settingsToSync;
            if (!config.postgresqlEnabled || categories.isEmpty()) return;
            var db = BankStore67.database();
            if (db == null) throw new IllegalArgumentException("Settings sync requires PostgreSQL");
            NetworkData.initialize();
            NetworkData.seedLegacy();
            Map<String, Binding> bindings = new LinkedHashMap<>();
            for (String category : categories) {
                Binding binding = switch (category) {
                    case "shop" -> new Binding(Economy67.shopSettingsJson(), row -> Economy67.applySharedShop(row.json()));
                    case "auto-shop" -> new Binding(Economy67.autoShopSettingsJson(), row -> Economy67.applySharedAutoShop(row.json()));
                    case "quests" -> new Binding(QuestFrameworkConfig.settingsJson(), row -> QuestFrameworkConfig.applyShared(row.json()));
                    case "rankings" -> new Binding(Rankings58.settingsJson(), row -> {
                        Rankings58.applyShared(row.json(), row.revision());
                        notifyRankings.run();
                    });
                    case "quest-progress", "player-stats", "backgrounds", "pity-history", "banners", "prism", "chest-loot" ->
                        new Binding(NetworkSettings.seed(category), row -> NetworkSettings.apply(category, row.json()));
                    default -> throw new IllegalArgumentException("Unknown shared settings category: " + category);
                };
                bindings.put(category, binding);
            }
            sync = new SettingsSync(db, bindings);
            var seeds = new LinkedHashMap<String, String>();
            bindings.forEach((category, binding) -> seeds.put(category, binding.local()));
            db.prepareSettings(seeds, config.seedSettings);
            sync.apply(db.settings());
            active = sync;
            SettingsSync running = sync;
            sync.polling.scheduleWithFixedDelay(() -> running.poll(server), 3, 3, TimeUnit.SECONDS);
            LOG.log(System.Logger.Level.INFO, "Sharing settings for " + bindings.keySet());
        } catch (Exception e) {
            if (sync != null) sync.polling.shutdownNow();
            throw new IllegalStateException("CobbleGacha shared settings could not start", e);
        }
    }

    static void stop() {
        var previous = active;
        active = null;
        if (previous != null) {
            previous.polling.shutdownNow();
            NetworkSettings.stop();
            NetworkHooks.reset();
            if (previous.bindings.containsKey("quests")) QuestFrameworkConfig.loadOrCreate();
        }
    }

    private void poll(Executor server) {
        try {
            var latest = db.settings();
            server.execute(() -> {
                if (active != this) return;
                try {
                    warned = false;
                    bindings.forEach((category, binding) -> {
                        try {
                            apply(category, binding, latest.get(category));
                        } catch (RuntimeException e) {
                            fail(category, "Could not apply shared settings");
                            warn(e);
                        }
                    });
                } catch (RuntimeException e) { warn(e); }
            });
        } catch (Exception e) {
            server.execute(() -> {
                if (active != this) return;
                bindings.keySet().forEach(category -> fail(category, "Database unavailable"));
                warn(e);
            });
        }
    }

    private void warn(Exception e) {
        if (!warned) LOG.log(System.Logger.Level.WARNING, "Could not refresh shared settings. Keeping the last validated state.", e);
        warned = true;
    }

    private void apply(Map<String, PostgresWallets.Row> latest) {
        bindings.forEach((category, binding) -> apply(category, binding, latest.get(category)));
    }

    private void apply(String category, Binding binding, PostgresWallets.Row row) {
        if (row == null) throw new IllegalStateException("Shared settings row missing: " + category);
        if (row.revision() > revisions.getOrDefault(category, 0L)) {
            binding.apply().accept(row);
            revisions.put(category, row.revision());
        }
        health.put(category, new CategoryStatus("Up to date", revisions.get(category), System.currentTimeMillis()));
    }

    private void fail(String category, String reason) {
        var previous = health.get(category);
        health.put(category, new CategoryStatus(reason, previous.revision(), previous.lastSuccessEpochMs()));
    }

    static void failed(String category, Exception error) {
        var sync = active;
        if (sync != null && sync.health.containsKey(category)) {
            sync.fail(category, error.getMessage());
            sync.warn(error);
        }
    }

    public static boolean shared(String category) {
        var sync = active;
        return sync != null && sync.bindings.containsKey(category);
    }

    public static long revision(String category) {
        var sync = active;
        return sync == null ? 0 : sync.revisions.getOrDefault(category, 0L);
    }

    public static void refresh(String category) {
        var sync = active;
        if (sync == null || !sync.bindings.containsKey(category)) return;
        try { sync.apply(category, sync.bindings.get(category), sync.db.settings().get(category)); }
        catch (Exception e) { throw NetworkData.failure(e); }
    }

    public static String scope(String category) {
        return shared(category) ? "Whole network" : "This server";
    }

    static Status status() {
        var sync = active;
        return new Status(BankStore67.shared(), sync != null,
                sync == null ? List.of() : List.copyOf(sync.bindings.keySet()),
                sync == null ? "Off" : sync.warned ? "Refresh failed. Using last saved settings." : "Active",
                sync == null ? Map.of() : Map.copyOf(sync.health));
    }

    static String shopRevisionPrefix() {
        return shared("shop") || shared("auto-shop") || shared("prism")
            ? revision("shop") + ":" + revision("auto-shop") + ":" + revision("prism") + ":" : "";
    }

    static Map<String, Long> shopRevisions() {
        var revisions = new LinkedHashMap<String, Long>();
        for (String category : List.of("auto-shop", "prism", "shop")) {
            if (shared(category)) revisions.put(category, revision(category));
        }
        return revisions;
    }

    public static long save(String category, String json) throws IOException {
        var sync = active;
        if (sync == null || !sync.bindings.containsKey(category)) throw new IllegalStateException("Category is local");
        long revision;
        try {
            revision = sync.db.saveSetting(category, json, revision(category));
        } catch (java.sql.SQLException e) {
            throw new IOException("Could not save network settings", e);
        }
        sync.apply(category, sync.bindings.get(category), new PostgresWallets.Row(json, revision));
        return revision;
    }

    public static void labelQuestEditor(QuestView67.Editor editor) {
        if (shared("quests")) editor.configPath = "Whole network (revision " + revision("quests") + ")";
    }

    public static void checkQuestEditor(QuestView67.Editor editor) {
        if (shared("quests") && (editor == null || !Objects.equals(editor.configPath,
                "Whole network (revision " + revision("quests") + ")"))) {
            throw new IllegalArgumentException("Network quests changed. Reopen the quest editor.");
        }
    }

    public static String questNotice(boolean editor, String message) {
        return editor && message.isBlank() && shared("quests") ? "Quest settings: " + scope("quests") : message;
    }
}
