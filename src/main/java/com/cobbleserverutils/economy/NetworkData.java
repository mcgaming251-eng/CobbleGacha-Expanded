package com.cobbleserverutils.economy;

import com.google.gson.*;
import java.sql.*;
import java.nio.file.*;
import java.util.*;
import java.util.function.UnaryOperator;

/** Small revisioned player documents and bounded content-addressed background assets. */
public final class NetworkData {
    public record Document(String json, long revision) {}
    private static final ThreadLocal<Map<String, Lease>> HELD = ThreadLocal.withInitial(HashMap::new);

    public static boolean enabled(String category) {
        return BankStore67.shared() && BankStore67.networkConfig().settingsToSync.contains(category);
    }

    static void initialize() throws SQLException {
        try (var db = database().openNetworkConnection(); var statement = db.createStatement()) {
            statement.execute("""
                CREATE TABLE IF NOT EXISTS cobblegacha_document (
                    network varchar(64) NOT NULL, category varchar(32) NOT NULL,
                    id varchar(128) NOT NULL, data jsonb NOT NULL, revision bigint NOT NULL,
                    PRIMARY KEY (network, category, id))
                """);
            statement.execute("""
                CREATE TABLE IF NOT EXISTS cobblegacha_background (
                    network varchar(64) NOT NULL, id varchar(64) NOT NULL,
                    metadata jsonb NOT NULL, image bytea NOT NULL,
                    PRIMARY KEY (network, id))
                """);
        }
    }

    static void seedLegacy() throws Exception {
        if (!BankStore67.networkConfig().seedSettings) return;
        Path bank = BankStore67.directory();
        if (bank == null) return;
        for (String category : List.of("quest-progress", "pity-history")) {
            if (!enabled(category)) continue;
            Path directory = bank.resolveSibling(category.equals("quest-progress")
                ? "cobblegacha-quests" : "cobbleserverutils");
            for (Path file : BankStore67.localPaths(directory)) {
                if (Files.size(file) > 16L * 1024 * 1024) throw new IllegalArgumentException("Player file too large: " + file);
                JsonObject value = JsonParser.parseString(Files.readString(file)).getAsJsonObject();
                if (category.equals("pity-history")) value = NetworkHooks.pullDocument(value);
                read(category, BankStore67.id(file).toString(), value.toString());
            }
        }
        if (enabled("pity-history")) {
            Path file = Path.of("config/cobblegacha/cobbleserverutils-50-50-state.properties");
            if (Files.exists(file)) {
                var properties = new Properties();
                try (var input = Files.newInputStream(file)) { properties.load(input); }
                var players = new LinkedHashMap<String, JsonObject>();
                for (String key : properties.stringPropertyNames()) {
                    String[] parts = key.split("\\.", 3);
                    if (parts.length != 3 || !parts[0].equals("guarantee")) continue;
                    UUID.fromString(parts[1]);
                    players.computeIfAbsent(parts[1], ignored -> new JsonObject())
                        .addProperty(parts[2], Boolean.parseBoolean(properties.getProperty(key)));
                }
                players.forEach((id, value) -> read("guarantees", id, value.toString()));
            }
        }
        if (enabled("backgrounds")) {
            var library = new com.cobbleserverutils.banner.BackgroundStore39(bank.getParent().getParent());
            library.catalog();
        }
        if (enabled("player-stats")) {
            for (var entry : Map.of("luck", "luck53.json", "profiles", "profiles52.json").entrySet()) {
                Path file = bank.resolve(entry.getValue());
                if (!Files.exists(file)) continue;
                var values = JsonParser.parseString(Files.readString(file)).getAsJsonObject();
                for (var value : values.entrySet()) {
                    UUID.fromString(value.getKey());
                    JsonElement seed = value.getValue();
                    if (entry.getKey().equals("profiles")) {
                        JsonObject profile = new JsonObject();
                        profile.addProperty("name", seed.getAsString());
                        seed = profile;
                    }
                    read(entry.getKey(), value.getKey(), seed.toString());
                }
            }
        }
    }

    private static PostgresWallets database() {
        var db = BankStore67.database();
        if (db == null) throw new IllegalStateException("Network storage is unavailable");
        return db;
    }

    public static final class Lease implements AutoCloseable {
        private final String key;
        private final Connection connection;
        private boolean closed;
        private Lease(String key, Connection connection) { this.key = key; this.connection = connection; }
        public void close() {
            if (closed) return;
            closed = true;
            if (connection == null) return;
            HELD.get().remove(key);
            try { connection.close(); } catch (SQLException e) { throw failure(e); }
        }
    }

    public static Lease lock(String category, String id) {
        String key = database().networkName() + "/" + category + "/" + id;
        if (HELD.get().containsKey(key)) return new Lease(key, null);
        Connection db = null;
        try {
            db = database().openNetworkConnection();
            try (var query = db.prepareStatement("SELECT pg_try_advisory_lock(hashtextextended(?, 837191))")) {
                query.setString(1, key);
                try (var row = query.executeQuery()) {
                    if (!row.next() || !row.getBoolean(1)) {
                        throw new IllegalArgumentException("This player is being updated on another server. Try again in a moment.");
                    }
                }
            }
            var lease = new Lease(key, db);
            HELD.get().put(key, lease);
            return lease;
        } catch (Exception e) {
            if (db != null) try { db.close(); } catch (SQLException close) { e.addSuppressed(close); }
            throw failure(e);
        }
    }

    public static Document read(String category, String id, String seed) {
        try (var db = database().openNetworkConnection()) {
            if (seed != null) {
                try (var insert = db.prepareStatement("""
                        INSERT INTO cobblegacha_document VALUES (?, ?, ?, CAST(? AS jsonb), 1)
                        ON CONFLICT DO NOTHING
                        """)) {
                    insert.setString(1, database().networkName());
                    insert.setString(2, category);
                    insert.setString(3, id);
                    insert.setString(4, seed);
                    insert.executeUpdate();
                }
            }
            try (var query = db.prepareStatement(
                    "SELECT data, revision FROM cobblegacha_document WHERE network=? AND category=? AND id=?")) {
                query.setString(1, database().networkName());
                query.setString(2, category);
                query.setString(3, id);
                try (var row = query.executeQuery()) {
                    return row.next() ? new Document(row.getString(1), row.getLong(2)) : null;
                }
            }
        } catch (SQLException e) { throw failure(e); }
    }

    public static Document write(String category, String id, String json, long expected) {
        try (var db = database().openNetworkConnection(); var update = db.prepareStatement("""
                UPDATE cobblegacha_document SET data=CAST(? AS jsonb), revision=revision+1
                WHERE network=? AND category=? AND id=? AND revision=? RETURNING revision
                """)) {
            update.setString(1, json);
            update.setString(2, database().networkName());
            update.setString(3, category);
            update.setString(4, id);
            update.setLong(5, expected);
            try (var row = update.executeQuery()) {
                if (!row.next()) throw new IllegalArgumentException("Player data changed on another server. Reopen and try again.");
                return new Document(json, row.getLong(1));
            }
        } catch (SQLException e) { throw failure(e); }
    }

    public static void edit(String category, String id, String seed, UnaryOperator<JsonObject> edit) {
        try (var lease = lock(category, id)) {
            var document = read(category, id, seed);
            var next = edit.apply(JsonParser.parseString(document.json()).getAsJsonObject());
            write(category, id, next.toString(), document.revision());
        }
    }

    public static Map<String, String> all(String category) {
        var result = new LinkedHashMap<String, String>();
        try (var db = database().openNetworkConnection(); var query = db.prepareStatement(
                "SELECT id, data FROM cobblegacha_document WHERE network=? AND category=? ORDER BY id")) {
            query.setString(1, database().networkName());
            query.setString(2, category);
            try (var rows = query.executeQuery()) {
                while (rows.next()) result.put(rows.getString(1), rows.getString(2));
            }
        } catch (SQLException e) { throw failure(e); }
        return result;
    }

    static RuntimeException failure(Exception error) {
        return error instanceof RuntimeException runtime ? runtime : new IllegalStateException("Network storage unavailable", error);
    }

    public static void asset(String id, String metadata, byte[] image) {
        if (!com.cobbleserverutils.banner.BackgroundStore39.validId(id)
                || image.length > 2 * 1024 * 1024
                || !id.equals(com.cobbleserverutils.banner.BackgroundStore39.digest(image))) {
            throw new IllegalArgumentException("Invalid shared background");
        }
        try (var lease = lock("backgrounds", "library");
             var db = database().openNetworkConnection()) {
            try (var totals = db.prepareStatement(
                    "SELECT count(*), COALESCE(sum(octet_length(image)),0) FROM cobblegacha_background WHERE network=? AND id<>?")) {
                totals.setString(1, database().networkName());
                totals.setString(2, id);
                try (var rows = totals.executeQuery()) {
                    rows.next();
                    if (rows.getInt(1) >= 128 || rows.getLong(2) + image.length > 128L * 1024 * 1024) {
                        throw new IllegalArgumentException("The shared background library is full");
                    }
                }
            }
            try (var insert = db.prepareStatement("""
                    INSERT INTO cobblegacha_background VALUES (?, ?, CAST(? AS jsonb), ?)
                    ON CONFLICT DO NOTHING
                    """)) {
                insert.setString(1, database().networkName());
                insert.setString(2, id);
                insert.setString(3, metadata);
                insert.setBytes(4, image);
                insert.executeUpdate();
            }
        } catch (SQLException e) { throw failure(e); }
    }

    public static Map<String, String> assets() {
        var result = new LinkedHashMap<String, String>();
        try (var db = database().openNetworkConnection(); var query = db.prepareStatement(
                "SELECT id, metadata FROM cobblegacha_background WHERE network=? ORDER BY id")) {
            query.setString(1, database().networkName());
            try (var rows = query.executeQuery()) {
                while (rows.next()) result.put(rows.getString(1), rows.getString(2));
            }
        } catch (SQLException e) { throw failure(e); }
        return result;
    }

    public static byte[] assetBytes(String id) {
        try (var db = database().openNetworkConnection(); var query = db.prepareStatement(
                "SELECT image FROM cobblegacha_background WHERE network=? AND id=?")) {
            query.setString(1, database().networkName());
            query.setString(2, id);
            try (var rows = query.executeQuery()) {
                if (!rows.next()) throw new IllegalArgumentException("Shared background does not exist");
                byte[] image = rows.getBytes(1);
                if (!id.equals(com.cobbleserverutils.banner.BackgroundStore39.digest(image))) {
                    throw new IllegalStateException("Shared background failed its integrity check");
                }
                return image;
            }
        } catch (SQLException e) { throw failure(e); }
    }
}
