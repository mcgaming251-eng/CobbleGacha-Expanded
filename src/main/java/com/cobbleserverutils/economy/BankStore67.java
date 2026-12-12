package com.cobbleserverutils.economy;

import com.cobbleserverutils.economy.ShopModel67.Wallet;
import com.google.gson.Gson;
import java.nio.file.*;
import java.util.List;
import java.util.Properties;
import java.util.UUID;

public final class BankStore67 {
    private static final Gson JSON = new Gson();
    private static volatile PostgresWallets postgres;
    private static volatile Path bankDirectory;
    private static NetworkConfig networkConfig = new NetworkConfig();

    public static Properties settings(Path config) throws Exception {
        Properties settings = new Properties();
        Path file = config.resolve("server-admin.properties");
        if (Files.exists(file)) try (var reader = Files.newBufferedReader(file)) { settings.load(reader); }
        return settings;
    }

    static void start(Path bank, Path config) {
        try {
            networkConfig = NetworkConfig.load(config, settings(config));
            NetworkSettings.restoreDisabled();
            if (networkConfig.postgresqlEnabled) postgres = new PostgresWallets(config, networkConfig, bank);
            bankDirectory = bank;
        } catch (Exception | LinkageError e) {
            throw new IllegalStateException("CobbleGacha wallet storage failed to initialize", e);
        }
    }

    static void stop() {
        var sql = postgres;
        if (sql != null) sql.close();
        postgres = null;
        bankDirectory = null;
        networkConfig = new NetworkConfig();
    }

    static boolean shared() { return postgres != null; }
    static PostgresWallets database() { return postgres; }
    static NetworkConfig networkConfig() { return networkConfig; }
    static Path directory() { return bankDirectory; }

    private static PostgresWallets backend(Path path) {
        return path.getParent().equals(bankDirectory) ? postgres : null;
    }

    static UUID id(Path path) {
        return UUID.fromString(path.getFileName().toString().substring(0, 36));
    }

    static List<Path> localPaths(Path directory) throws Exception {
        if (!Files.exists(directory)) return List.of();
        try (var paths = Files.list(directory)) {
            return paths.filter(p -> p.getFileName().toString().matches(
                "[0-9a-fA-F]{8}(-[0-9a-fA-F]{4}){3}-[0-9a-fA-F]{12}\\.json")).toList();
        }
    }

    static java.util.Map<UUID, PostgresWallets.Row> snapshot(Path directory) throws Exception {
        var sql = postgres;
        return sql != null && directory.equals(bankDirectory) ? sql.snapshot() : null;
    }

    static void updateAll(java.util.function.Consumer<Wallet> edit) throws Exception {
        var sql = postgres;
        if (sql == null) throw new IllegalStateException("Shared bank unavailable");
        sql.updateAll(edit);
    }

    public static Wallet read(Path path) throws Exception {
        var sql = backend(path);
        if (sql != null) {
            var row = sql.read(id(path));
            Wallet wallet = row == null ? new Wallet() : decode(row.json());
            wallet.databaseRevision = row == null ? 0 : row.revision();
            return wallet;
        }
        return Files.exists(path) ? decode(Files.readString(path)) : new Wallet();
    }

    static Wallet decode(String json) {
        Wallet wallet = JSON.fromJson(json, Wallet.class);
        if (wallet == null) throw new IllegalArgumentException("Invalid bank data");
        for (long balance : new long[]{wallet.wishes, wallet.wishstone, wallet.wishlight, wallet.wishprism}) {
            if (balance < 0 || balance > 1_000_000_000L) throw new IllegalArgumentException("Invalid bank data");
        }
        WishKind27.validate(wallet);
        return wallet;
    }

    public static void write(Path path, Wallet wallet) throws Exception {
        var sql = backend(path);
        if (sql == null) {
            atomic(path, JSON.toJson(wallet));
        } else {
            sql.write(id(path), JSON.toJson(wallet), wallet.databaseRevision);
            wallet.databaseRevision++;
        }
    }

    static void writePurchase(Path path, Wallet wallet) throws Exception {
        var revisions = SettingsSync.shopRevisions();
        if (revisions.isEmpty()) {
            write(path, wallet);
            return;
        }
        backend(path).writePurchase(id(path), JSON.toJson(wallet), wallet.databaseRevision, revisions);
        wallet.databaseRevision++;
    }

    static void writeAudited(Path path, Wallet wallet, UUID token, String audit) throws Exception {
        var sql = backend(path);
        if (sql == null) throw new IllegalStateException("Shared bank unavailable");
        sql.writeAudited(id(path), JSON.toJson(wallet), wallet.databaseRevision, token, audit);
        wallet.databaseRevision++;
    }

    public static void atomic(Path path, String json) throws Exception {
        Files.createDirectories(path.getParent());
        Path temp = Files.createTempFile(path.getParent(), "bank-", ".tmp");
        try {
            Files.writeString(temp, json);
            try {
                Files.move(temp, path, StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING);
            } catch (AtomicMoveNotSupportedException e) {
                Files.move(temp, path, StandardCopyOption.REPLACE_EXISTING);
            }
        } finally {
            Files.deleteIfExists(temp);
        }
    }
}
