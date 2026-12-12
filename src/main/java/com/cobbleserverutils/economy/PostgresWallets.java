package com.cobbleserverutils.economy;

import java.net.URL;
import java.net.URLClassLoader;
import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.Connection;
import java.sql.Driver;
import java.sql.SQLException;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Properties;
import java.util.UUID;

/** Shared wallet persistence. Each write checks the revision read by its caller. */
final class PostgresWallets implements AutoCloseable {
    record Row(String json, long revision) {}

    private final URLClassLoader driverLoader;
    private final Driver driver;
    private final String url;
    private final String network;
    private final Properties credentials = new Properties();
    private Connection connection;
    private boolean closed;

    PostgresWallets(Path config, NetworkConfig settings, Path legacyDirectory) throws Exception {
        url = settings.jdbcUrl();
        network = settings.network;
        String password = System.getenv("COBBLEGACHA_POSTGRES_PASSWORD");
        if (password == null || password.isBlank()) {
            throw new IllegalArgumentException("Set COBBLEGACHA_POSTGRES_PASSWORD in the server environment");
        }
        credentials.setProperty("user", settings.username);
        credentials.setProperty("password", password);
        credentials.setProperty("sslmode", settings.tlsMode);
        credentials.setProperty("connectTimeout", "3");
        credentials.setProperty("socketTimeout", "5");
        credentials.setProperty("options", "-c lock_timeout=2000 -c statement_timeout=4000");
        Path jar = config.resolve("postgresql-jdbc.jar");
        if (!Files.isRegularFile(jar)) throw new IllegalArgumentException("Missing cobblegacha/postgresql-jdbc.jar");
        driverLoader = new URLClassLoader(new URL[]{jar.toUri().toURL()}, ClassLoader.getPlatformClassLoader());
        try {
            driver = (Driver) Class.forName("org.postgresql.Driver", true, driverLoader)
                .getDeclaredConstructor().newInstance();
            initialize(legacyDirectory, settings.importLegacyWallets);
        } catch (Exception | LinkageError e) {
            close();
            throw e;
        }
    }

    private Connection connect() throws SQLException {
        if (closed) throw new SQLException("Shared wallet storage closed");
        if (connection == null || connection.isClosed()) connection = driver.connect(url, credentials);
        return connection;
    }

    Connection openNetworkConnection() throws SQLException {
        if (closed) throw new SQLException("Shared storage closed");
        return driver.connect(url, credentials);
    }

    String networkName() { return network; }

    private void initialize(Path legacyDirectory, boolean importLegacy) throws Exception {
        Connection db = connect();
        db.setAutoCommit(false);
        try {
            try (var stmt = db.createStatement()) {
                stmt.execute("SELECT pg_advisory_xact_lock(187431891, 1)");
                stmt.execute("""
                    CREATE TABLE IF NOT EXISTS cobblegacha_wallet (
                        network varchar(64) NOT NULL, player uuid NOT NULL,
                        data jsonb NOT NULL, revision bigint NOT NULL,
                        PRIMARY KEY (network, player)
                    )
                    """);
                stmt.execute("""
                    CREATE TABLE IF NOT EXISTS cobblegacha_wallet_audit (
                        network varchar(64) NOT NULL, token uuid NOT NULL, data jsonb NOT NULL,
                        PRIMARY KEY (network, token)
                    )
                    """);
                stmt.execute("""
                    CREATE TABLE IF NOT EXISTS cobblegacha_wallet_network (
                        network varchar(64) PRIMARY KEY
                    )
                    """);
            }
            try (var stmt = db.prepareStatement("INSERT INTO cobblegacha_wallet_network VALUES (?) ON CONFLICT DO NOTHING")) {
                stmt.setString(1, network);
                if (stmt.executeUpdate() == 1) {
                    List<Path> legacy = BankStore67.localPaths(legacyDirectory);
                    if (!legacy.isEmpty() && !importLegacy) {
                        throw new IllegalStateException("Choose an authoritative wallet directory and enable importLegacyWallets for its first startup");
                    }
                    for (Path path : legacy) {
                        String json = Files.readString(path);
                        BankStore67.decode(json);
                        writeRow(db, BankStore67.id(path), json, 0);
                    }
                }
            }
            db.commit();
            db.setAutoCommit(true);
        } catch (Exception e) {
            try { db.rollback(); } catch (SQLException rollback) { e.addSuppressed(rollback); }
            throw e;
        }
    }

    synchronized Row read(UUID player) throws SQLException {
        try (var stmt = connect().prepareStatement(
                "SELECT data, revision FROM cobblegacha_wallet WHERE network = ? AND player = ?")) {
            stmt.setString(1, network);
            stmt.setObject(2, player);
            try (var rows = stmt.executeQuery()) {
                return rows.next() ? new Row(rows.getString(1), rows.getLong(2)) : null;
            }
        }
    }

    synchronized Map<String, Row> settings() throws SQLException {
        var result = new LinkedHashMap<String, Row>();
        try (var stmt = connect().prepareStatement(
                "SELECT category, data, revision FROM cobblegacha_settings WHERE network = ?")) {
            stmt.setString(1, network);
            try (var rows = stmt.executeQuery()) {
                while (rows.next()) result.put(rows.getString(1), new Row(rows.getString(2), rows.getLong(3)));
            }
        }
        return result;
    }

    synchronized void prepareSettings(Map<String, String> seeds, boolean seed) throws SQLException {
        transaction(db -> {
            try (var stmt = db.createStatement()) {
                stmt.execute("SELECT pg_advisory_xact_lock(187431891, 2)");
                stmt.execute("""
                    CREATE TABLE IF NOT EXISTS cobblegacha_settings (
                        network varchar(64) NOT NULL, category varchar(32) NOT NULL,
                        data jsonb NOT NULL, revision bigint NOT NULL,
                        PRIMARY KEY (network, category)
                    )
                    """);
            }
            if (seed) try (var stmt = db.prepareStatement(
                    "INSERT INTO cobblegacha_settings VALUES (?, ?, CAST(? AS jsonb), 1) ON CONFLICT DO NOTHING")) {
                for (var entry : seeds.entrySet()) {
                    stmt.setString(1, network);
                    stmt.setString(2, entry.getKey());
                    stmt.setString(3, entry.getValue());
                    stmt.addBatch();
                }
                stmt.executeBatch();
            }
            if (!settings().keySet().containsAll(seeds.keySet())) {
                throw new IllegalStateException("Shared settings missing. Start the authoritative server with seedSettings enabled first.");
            }
        });
    }

    synchronized long saveSetting(String category, String json, long expected) throws SQLException {
        try (var stmt = connect().prepareStatement("""
                UPDATE cobblegacha_settings SET data = CAST(? AS jsonb), revision = revision + 1
                WHERE network = ? AND category = ? AND revision = ? RETURNING revision
                """)) {
            stmt.setString(1, json);
            stmt.setString(2, network);
            stmt.setString(3, category);
            stmt.setLong(4, expected);
            try (var rows = stmt.executeQuery()) {
                if (!rows.next()) throw new IllegalArgumentException("Network settings changed. Reopen the editor and try again.");
                return rows.getLong(1);
            }
        }
    }

    private Map<UUID, Row> rows(Connection db, boolean lock) throws SQLException {
        Map<UUID, Row> result = new LinkedHashMap<>();
        String sql = "SELECT player, data, revision FROM cobblegacha_wallet WHERE network = ? ORDER BY player";
        try (var stmt = db.prepareStatement(lock ? sql + " FOR UPDATE" : sql)) {
            stmt.setString(1, network);
            try (var rows = stmt.executeQuery()) {
                while (rows.next()) result.put(rows.getObject(1, UUID.class), new Row(rows.getString(2), rows.getLong(3)));
            }
        }
        return result;
    }

    synchronized Map<UUID, Row> snapshot() throws SQLException {
        return rows(connect(), false);
    }

    synchronized void updateAll(java.util.function.Consumer<ShopModel67.Wallet> edit) throws Exception {
        transaction(db -> {
            for (var entry : rows(db, true).entrySet()) {
                var wallet = BankStore67.decode(entry.getValue().json());
                edit.accept(wallet);
                writeRow(db, entry.getKey(), new com.google.gson.Gson().toJson(wallet), entry.getValue().revision());
            }
        });
    }

    synchronized void write(UUID player, String json, long revision) throws SQLException {
        writeRow(connect(), player, json, revision);
    }

    synchronized void writePurchase(UUID player, String json, long revision, Map<String, Long> settings)
            throws SQLException {
        transaction(db -> {
            try (var stmt = db.prepareStatement(
                    "SELECT revision FROM cobblegacha_settings WHERE network = ? AND category = ? FOR SHARE")) {
                stmt.setString(1, network);
                for (var entry : settings.entrySet()) {
                    stmt.setString(2, entry.getKey());
                    try (var row = stmt.executeQuery()) {
                        if (!row.next() || row.getLong(1) != entry.getValue()) {
                            throw new IllegalArgumentException("Network shop changed. Reopen the shop and review the latest offers.");
                        }
                    }
                }
            }
            writeRow(db, player, json, revision);
        });
    }

    synchronized void writeAudited(UUID player, String json, long revision, UUID token, String audit)
            throws SQLException {
        transaction(db -> {
            try (var stmt = db.prepareStatement(
                    "INSERT INTO cobblegacha_wallet_audit VALUES (?, ?, CAST(? AS jsonb)) ON CONFLICT DO NOTHING")) {
                stmt.setString(1, network);
                stmt.setObject(2, token);
                stmt.setString(3, audit);
                if (stmt.executeUpdate() != 1) throw new IllegalArgumentException("This action was already submitted");
            }
            writeRow(db, player, json, revision);
        });
    }

    private interface SqlAction { void run(Connection db) throws SQLException; }

    private void transaction(SqlAction action) throws SQLException {
        Connection db = connect();
        db.setAutoCommit(false);
        try {
            action.run(db);
            db.commit();
        } catch (SQLException | RuntimeException e) {
            try { db.rollback(); } catch (SQLException rollback) { e.addSuppressed(rollback); disconnect(); }
            throw e;
        } finally {
            try { if (!db.isClosed()) db.setAutoCommit(true); }
            catch (SQLException cleanup) { disconnect(); }
        }
    }

    private void writeRow(Connection db, UUID player, String json, long revision) throws SQLException {
        String sql = revision == 0
            ? "INSERT INTO cobblegacha_wallet VALUES (?, ?, CAST(? AS jsonb), 1) ON CONFLICT DO NOTHING"
            : "UPDATE cobblegacha_wallet SET data = CAST(? AS jsonb), revision = revision + 1 WHERE network = ? AND player = ? AND revision = ?";
        try (var stmt = db.prepareStatement(sql)) {
            if (revision == 0) {
                stmt.setString(1, network);
                stmt.setObject(2, player);
                stmt.setString(3, json);
            } else {
                stmt.setString(1, json);
                stmt.setString(2, network);
                stmt.setObject(3, player);
                stmt.setLong(4, revision);
            }
            if (stmt.executeUpdate() != 1) throw new IllegalArgumentException("Wallet changed on another server. Refresh and try again.");
        }
    }

    private void disconnect() {
        if (connection != null) try { connection.close(); } catch (SQLException ignored) {}
        connection = null;
    }

    @Override public synchronized void close() {
        closed = true;
        disconnect();
        try { driverLoader.close(); } catch (java.io.IOException ignored) {}
    }
}
