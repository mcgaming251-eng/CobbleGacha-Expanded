package com.cobbleserverutils.economy;

import com.google.gson.GsonBuilder;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.net.URI;
import java.net.URISyntaxException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.Properties;

/** Dedicated server settings. Credentials remain in the process environment. */
final class NetworkConfig {
    static final String FILE = "network-sync.json";
    static final List<String> CATEGORIES = List.of("shop", "auto-shop", "quests", "quest-progress",
        "pity-history", "banners", "backgrounds", "prism", "chest-loot", "player-stats", "rankings");
    boolean postgresqlEnabled = false;
    String host = "127.0.0.1";
    int port = 5432;
    String database = "cobblegacha";
    String username = "cobblegacha";
    String network = "main";
    String tlsMode = "verify-full";
    boolean importLegacyWallets = false;
    boolean seedSettings = false;
    List<String> settingsToSync = List.of();

    static NetworkConfig load(Path directory, Properties legacy) throws Exception {
        var json = new GsonBuilder().setPrettyPrinting().create();
        Path file = directory.resolve(FILE);
        if (Files.exists(file)) {
            if (Files.size(file) > 65536) throw new IllegalArgumentException(FILE + " is too large");
            var document = JsonParser.parseString(Files.readString(file)).getAsJsonObject();
            var config = json.fromJson(document, NetworkConfig.class);
            if (config == null) throw new IllegalArgumentException(FILE + " is empty");
            config.validate();
            // Keep the administrator's actual values and any extra fields when adding documentation.
            if (!instructions().equals(document.get("_help"))) {
                BankStore67.atomic(file, json.toJson(documented(document)) + "\n");
            }
            return config;
        }
        var config = migrate(legacy).validate();
        BankStore67.atomic(file, json.toJson(documented(json.toJsonTree(config).getAsJsonObject())) + "\n");
        return config;
    }

    static JsonObject documented(JsonObject settings) {
        var result = new JsonObject();
        result.add("_help", instructions());
        settings.entrySet().stream().filter(e -> !e.getKey().equals("_help"))
            .forEach(e -> result.add(e.getKey(), e.getValue()));
        return result;
    }

    static JsonObject instructions() {
        var help = new JsonObject();
        help.addProperty("readFirst", "This _help block is reference text only. Edit the real settings BELOW it, then restart the server. JSON needs double quotes, commas between entries, and no trailing comma or // comments.");
        help.addProperty("postgresqlEnabled", "true uses PostgreSQL for bank balances and purchase/claim records. false keeps local file storage. settingsToSync only works with PostgreSQL enabled.");
        help.addProperty("connection", "host is the DATABASE address, not the Minecraft address. port is the DATABASE port (normally 5432). database and username must already exist. Put the password in the COBBLEGACHA_POSTGRES_PASSWORD environment variable; do not add it here. Install postgresql-jdbc.jar in config/cobblegacha/.");
        help.addProperty("network", "Servers with the SAME database and network name share records. Different network names keep separate records. Keep player UUIDs consistent across servers; Velocity is optional.");
        help.addProperty("tlsMode", "Use verify-full with a trusted PostgreSQL certificate for remote production databases. disable is for a trusted local test database.");
        help.addProperty("importLegacyWallets", "ONE-TIME: true on the chosen primary server imports its local wallets. Back up first; do not import divergent wallets from every server. Set false after a successful import.");
        help.addProperty("seedSettings", "FIRST SETUP: start the chosen primary server with true to seed missing shared settings and player records; other servers use false. Set the primary back to false after success. Existing network records are kept.");
        help.addProperty("settingsToSync", "Copy exact category names from availableCategories into the real settingsToSync array below. [] shares only SQL wallets/purchase records. Use the same progress categories on every participating server. quest-progress requires quests. Uploaded banner art needs backgrounds.");
        var categories = new JsonObject();
        categories.addProperty("shop", "Custom shop offers.");
        categories.addProperty("auto-shop", "Automatic offers, wish prices, purchase caps, shared budgets and refresh cycles.");
        categories.addProperty("quests", "Quest definitions, schedules, reward budgets and reset epochs.");
        categories.addProperty("quest-progress", "Player objective progress; also enable quests.");
        categories.addProperty("pity-history", "Global/Wish Type pity, thresholds, guarantees, wish mode and retained pull history.");
        categories.addProperty("banners", "Banner reward pools, schedules, rotation, wish types, animation and art framing.");
        categories.addProperty("backgrounds", "Uploaded background images and their catalog.");
        categories.addProperty("prism", "Potential Prism prices, stock, IV settings and usage rules.");
        categories.addProperty("chest-loot", "Loot rules; each server uses its own installed loot tables/mods.");
        categories.addProperty("player-stats", "Known player names and observed luck statistics.");
        categories.addProperty("rankings", "Public leaderboard enabled/disabled setting.");
        help.add("availableCategories", categories);
        var examples = new JsonObject();
        var json = new GsonBuilder().create();
        examples.add("walletsOnly", json.toJsonTree(List.of()));
        examples.add("questsAndProgress", json.toJsonTree(List.of("quests", "quest-progress")));
        examples.add("everything", json.toJsonTree(CATEGORIES));
        help.add("settingsToSyncExamples", examples);
        help.addProperty("check", "Open Banner Editor > Sync Status or the web admin Sync status button. Each selected category should say Up to date. Clients/servers need matching mod versions.");
        help.addProperty("scope", "Inventories, worlds and unrelated player data are not synced. Before switching back to local files or changing network names, export/reconcile shared data. Back up the database and worlds.");
        return help;
    }

    private static NetworkConfig migrate(Properties legacy) {
        var config = new NetworkConfig();
        String storage = legacy.getProperty("wallet.storage", "file");
        if (!List.of("file", "postgres").contains(storage)) throw new IllegalArgumentException("Invalid legacy wallet.storage");
        config.postgresqlEnabled = storage.equals("postgres");
        String url = legacy.getProperty("postgres.url", "").strip();
        if (config.postgresqlEnabled || !url.isEmpty()) {
            if (!url.startsWith("jdbc:postgresql://")) throw new IllegalArgumentException("Invalid legacy postgres.url");
            URI parsed = URI.create(url.substring("jdbc:".length()));
            String path = parsed.getPath();
            if (parsed.getHost() == null || parsed.getUserInfo() != null || parsed.getQuery() != null
                    || parsed.getFragment() != null || path == null || path.length() < 2) {
                throw new IllegalArgumentException("Legacy postgres.url must contain only host, port and database");
            }
            config.host = parsed.getHost();
            config.port = parsed.getPort() == -1 ? 5432 : parsed.getPort();
            config.database = path.substring(1);
        }
        config.username = legacy.getProperty("postgres.user", config.username);
        config.network = legacy.getProperty("postgres.network", config.network);
        config.tlsMode = legacy.getProperty("postgres.sslMode", config.tlsMode);
        config.importLegacyWallets = Boolean.parseBoolean(legacy.getProperty("postgres.importLegacy", "false"));
        config.seedSettings = Boolean.parseBoolean(legacy.getProperty("settings.seed", "false"));
        config.settingsToSync = Arrays.stream(legacy.getProperty("settings.sync", "").split(","))
            .map(String::strip).filter(name -> !name.isEmpty()).toList();
        return config;
    }

    NetworkConfig validate() {
        if (settingsToSync == null || settingsToSync.stream().anyMatch(Objects::isNull)) {
            throw new IllegalArgumentException("settingsToSync must be a list of category names");
        }
        settingsToSync = settingsToSync.stream().map(s -> s.strip().toLowerCase(Locale.ROOT)).distinct().toList();
        if (!CATEGORIES.containsAll(settingsToSync)) {
            throw new IllegalArgumentException("Unknown settingsToSync category. Choose from " + CATEGORIES + ". See _help in " + FILE);
        }
        if (settingsToSync.contains("quest-progress") && !settingsToSync.contains("quests")) {
            throw new IllegalArgumentException("quest-progress requires quests so objectives and resets match");
        }
        if (postgresqlEnabled) {
            if (username == null || username.isBlank() || network == null || !network.matches("[a-zA-Z0-9_-]{1,64}")) {
                throw new IllegalArgumentException("Set username and a network name in " + FILE);
            }
            if (!"verify-full".equals(tlsMode) && !"disable".equals(tlsMode)) {
                throw new IllegalArgumentException("tlsMode must be verify-full or disable");
            }
            jdbcUrl();
        }
        return this;
    }

    String jdbcUrl() {
        if (host == null || host.isBlank() || port < 1 || port > 65535 || database == null
                || !database.matches("[a-zA-Z0-9_.-]{1,63}")) {
            throw new IllegalArgumentException("Set a valid host, port and database in " + FILE);
        }
        try {
            return "jdbc:" + new URI("postgresql", null, host, port, "/" + database, null, null).toASCIIString();
        } catch (URISyntaxException e) {
            throw new IllegalArgumentException("Invalid PostgreSQL host in " + FILE, e);
        }
    }
}

