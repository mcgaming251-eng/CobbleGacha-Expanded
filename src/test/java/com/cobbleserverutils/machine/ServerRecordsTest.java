package com.cobbleserverutils.machine;

import static org.junit.jupiter.api.Assertions.*;

import java.nio.file.*;
import java.time.*;
import java.util.zip.ZipFile;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class ServerRecordsTest {
    @TempDir Path folder;

    private void line(Instant at, String kind, String player, String text) throws Exception {
        var e = new ActivityLog.Entry();
        e.time = at.toEpochMilli();
        e.kind = kind;
        e.player = player;
        e.text = text;
        ActivityLog.append(folder, e);
    }

    @Test void logIsNewestFirstFilteredAndPaged() throws Exception {
        var start = Instant.parse("2026-12-14T23:50:00Z");
        for (int i = 0; i < 30; i++) line(start.plusSeconds(i * 60L), i % 3 == 0 ? "ADMIN" : "PULL", i % 2 == 0 ? "Alex" : "Sam", "line " + i);
        Files.writeString(folder.resolve("2026-12-15.jsonl"), "{\"time\":12,\"ki", StandardOpenOption.APPEND);
        var first = ActivityLog.read(folder, "ALL", "", 0);
        assertEquals(30, first.total());
        assertEquals(3, first.pages());
        assertEquals("line 29", first.entries().getFirst().text);
        assertEquals("line 0", ActivityLog.read(folder, "ALL", "", 99).entries().getLast().text);
        assertEquals(10, ActivityLog.read(folder, "ADMIN", "", 0).total());
        assertEquals(5, ActivityLog.read(folder, "ADMIN", "aLeX", 0).total());
        assertEquals(0, ActivityLog.read(folder.resolve("missing"), "ALL", "", 0).total());
    }

    @Test void pruningKeepsTheLastDaysAndOtherFiles() throws Exception {
        for (String day : new String[] {"2026-12-12", "2026-12-13", "2026-12-14", "2026-12-15"}) line(Instant.parse(day + "T12:00:00Z"), "PULL", "Alex", day);
        Files.writeString(folder.resolve("notes.txt"), "mine");
        ActivityLog.prune(folder, 2, LocalDate.parse("2026-12-15"));
        assertEquals(2, ActivityLog.read(folder, "ALL", "", 0).total());
        assertTrue(Files.exists(folder.resolve("notes.txt")));
    }

    @Test void backupsHoldSettingsAndPlayersAndDropOnlyTheirOwnOldest() throws Exception {
        Path config = folder.resolve("cobblegacha"), data = folder.resolve("data"), out = config.resolve("backups");
        Files.createDirectories(config.resolve("legacy-conflicts"));
        Files.createDirectories(data.resolve("cobblegacha-bank"));
        Files.writeString(config.resolve("shop.json"), "{}");
        Files.writeString(config.resolve("legacy-conflicts/old.json"), "{}");
        Files.writeString(data.resolve("cobblegacha-bank/a.json"), "{\"wishes\":3}");
        Files.writeString(data.resolve("raids.dat"), "another mod's");
        assertEquals(2, ServerBackups.write(out, "backup-20261210-000000.zip", config, data));
        // The second one must not contain the first.
        assertEquals(2, ServerBackups.write(out, "backup-20261211-000000.zip", config, data));
        try (var zip = new ZipFile(out.resolve("backup-20261211-000000.zip").toFile())) {
            assertNotNull(zip.getEntry("config/cobblegacha/shop.json"));
            assertNotNull(zip.getEntry("world/data/cobblegacha-bank/a.json"));
            assertEquals(2, zip.size());
        }
        Files.writeString(out.resolve("my-own-copy.zip"), "keep");
        ServerBackups.prune(out, 1);
        assertEquals(java.util.List.of("backup-20261211-000000.zip"), ServerBackups.list(out));
        assertTrue(Files.exists(out.resolve("my-own-copy.zip")));
        assertEquals(Instant.parse("2026-12-11T00:00:00Z").toEpochMilli(), ServerBackups.time("backup-20261211-000000.zip"));
    }

    @Test void settingsOutsideTheirRangeAreRefused() {
        var d = new ServerSettings.Data();
        ServerSettings.validate(d);
        d.packetsPerSecond = 1;
        assertThrows(IllegalArgumentException.class, () -> ServerSettings.validate(d));
        d.packetsPerSecond = 12;
        d.backupsKept = 0;
        assertThrows(IllegalArgumentException.class, () -> ServerSettings.validate(d));
        var next = new ServerSettings.Data();
        next.announceMega = false;
        next.cooldownMs = 800;
        assertEquals("Mega announcements off, Pull cooldown (ms) 5000 to 800", ServerSettings.changes(new ServerSettings.Data(), next));
    }
}
