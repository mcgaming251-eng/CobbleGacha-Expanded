package com.cobbleserverutils.machine;

import com.google.gson.JsonParser;
import java.io.IOException;
import java.nio.file.*;
import java.time.*;
import java.time.format.DateTimeFormatter;
import java.util.*;
import java.util.concurrent.*;
import java.util.function.Consumer;
import java.util.zip.*;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.level.storage.LevelResource;

/** Zips the gacha's settings and player data when the server starts and once a day, and drops the oldest beyond the limit. */
public final class ServerBackups {
    private static final Path CONFIG = Path.of("config", "cobblegacha"), FOLDER = CONFIG.resolve("backups");
    private static final DateTimeFormatter STAMP = DateTimeFormatter.ofPattern("yyyyMMdd-HHmmss").withZone(ZoneOffset.UTC);
    private static final String OURS = "backup-\\d{8}-\\d{6}\\.zip";
    private static final List<String> WORLD = List.of("cobbleserverutils", "cobblegacha-bank", "cobblegacha-quests", Constellations.FOLDER, "cobblegacha-machines.json");
    private static final long HOUR = 3_600_000L, DAY = 24 * HOUR;
    private static final ExecutorService WORK = Executors.newSingleThreadExecutor(task -> {
        var thread = new Thread(task, "CobbleGacha backups");
        thread.setDaemon(true);
        return thread;
    });
    private static long next;

    private ServerBackups() {}

    /** Newest first. */
    static List<String> list() { return list(FOLDER); }

    static List<String> list(Path folder) {
        if (!Files.isDirectory(folder)) return new ArrayList<>();
        try (var files = Files.list(folder)) {
            return new ArrayList<>(files.map(f -> f.getFileName().toString()).filter(n -> n.matches(OURS)).sorted(Comparator.reverseOrder()).toList());
        } catch (IOException unreadable) {
            return new ArrayList<>();
        }
    }

    static void start(MinecraftServer server) {
        long now = System.currentTimeMillis();
        next = now + DAY;
        var made = list();
        // Several restarts in a row must not push out older backups.
        if (!made.isEmpty() && now - time(made.getFirst()) < HOUR) return;
        create(server, "", result -> {});
    }

    static void tick(MinecraftServer server) {
        long now = System.currentTimeMillis();
        if (next == 0 || now < next) return;
        next = now + DAY;
        ActivityLog.tidy(server);
        create(server, "", result -> {});
    }

    static long time(String name) {
        return LocalDateTime.parse(name.substring(7, 22), DateTimeFormatter.ofPattern("yyyyMMdd-HHmmss")).toInstant(ZoneOffset.UTC).toEpochMilli();
    }

    /** by is the administrator who asked, or empty for an automatic one. The result arrives on the server thread. */
    static void create(MinecraftServer server, String by, Consumer<String> result) {
        Path data = server.getWorldPath(LevelResource.ROOT).resolve("data");
        int kept = ServerSettings.get().backupsKept;
        WORK.execute(() -> {
            String message;
            boolean made = false;
            try {
                String name = "backup-" + STAMP.format(Instant.now()) + ".zip";
                int files = write(FOLDER, name, CONFIG, data);
                prune(FOLDER, kept);
                message = "Backup saved: " + name + " (" + files + " files).";
                made = true;
            } catch (Exception failure) {
                message = "The backup could not be made. See the server log.";
                ServerSettings.log("Backup failed", failure);
            }
            String said = message;
            boolean good = made;
            ActivityLog.add(server, by.isEmpty() ? "SYSTEM" : "ADMIN", by, by.isEmpty() ? "Automatic backup" : "Back up now", said, -1);
            server.execute(() -> result.accept(good ? said : "The backup could not be made. See the server log."));
        });
    }

    static int write(Path folder, String name, Path config, Path data) throws IOException {
        Files.createDirectories(folder);
        Path pending = Files.createTempFile(folder, "backup-", ".tmp");
        int files = 0;
        try {
            try (var zip = new ZipOutputStream(Files.newOutputStream(pending))) {
                for (Path file : tree(config)) {
                    Path inside = config.relativize(file);
                    String first = inside.getName(0).toString();
                    if (first.equals("backups") || first.equals("legacy-conflicts") || file.toString().endsWith(".tmp")) continue;
                    files += put(zip, "config/cobblegacha/" + inside.toString().replace('\\', '/'), file);
                }
                for (String part : WORLD) {
                    Path from = data.resolve(part);
                    for (Path file : tree(from))
                        files += put(zip, "world/data/" + data.relativize(file).toString().replace('\\', '/'), file);
                }
            }
            Files.move(pending, folder.resolve(name), StandardCopyOption.REPLACE_EXISTING);
        } finally {
            Files.deleteIfExists(pending);
        }
        return files;
    }

    private static List<Path> tree(Path from) throws IOException {
        if (!Files.exists(from)) return List.of();
        try (var files = Files.walk(from)) {
            return files.filter(f -> Files.isRegularFile(f, LinkOption.NOFOLLOW_LINKS)).sorted().toList();
        }
    }

    private static int put(ZipOutputStream zip, String name, Path file) throws IOException {
        byte[] bytes;
        try {
            bytes = settled(file);
        } catch (NoSuchFileException gone) {
            return 0; // Replaced or removed while the backup ran.
        }
        zip.putNextEntry(new ZipEntry(name));
        zip.write(bytes);
        zip.closeEntry();
        return 1;
    }

    /** The server may be halfway through saving a JSON file, so one that does not parse is read again. */
    private static byte[] settled(Path file) throws IOException {
        byte[] bytes = Files.readAllBytes(file);
        if (!file.toString().endsWith(".json")) return bytes;
        for (int tries = 0; tries < 5; tries++) {
            try {
                JsonParser.parseString(new String(bytes, java.nio.charset.StandardCharsets.UTF_8));
                if (bytes.length > 0) return bytes;
            } catch (com.google.gson.JsonParseException halfway) {
                // Read it again below.
            }
            try {
                Thread.sleep(40);
            } catch (InterruptedException stopped) {
                Thread.currentThread().interrupt();
                return bytes;
            }
            bytes = Files.readAllBytes(file);
        }
        return bytes;
    }

    static void prune(Path folder, int kept) throws IOException {
        var made = list(folder);
        for (int i = kept; i < made.size(); i++) Files.deleteIfExists(folder.resolve(made.get(i)));
    }
}
