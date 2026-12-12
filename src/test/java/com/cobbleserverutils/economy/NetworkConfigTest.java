package com.cobbleserverutils.economy;

import com.google.gson.JsonParser;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import java.nio.file.*;
import java.util.Properties;
import static org.junit.jupiter.api.Assertions.*;

class NetworkConfigTest {
    @TempDir Path directory;

    @Test void generatedConfigShowsAllChoicesWithoutEnablingThem() throws Exception {
        var config = NetworkConfig.load(directory, new Properties());
        var document = JsonParser.parseString(Files.readString(directory.resolve(NetworkConfig.FILE))).getAsJsonObject();
        assertFalse(config.postgresqlEnabled);
        assertTrue(config.settingsToSync.isEmpty());
        assertEquals(11, document.getAsJsonObject("_help").getAsJsonObject("availableCategories").size());
        assertEquals(11, document.getAsJsonObject("_help").getAsJsonObject("settingsToSyncExamples").getAsJsonArray("everything").size());
        assertEquals(0, document.getAsJsonArray("settingsToSync").size());
    }

    @Test void existingValuesAndExtraFieldsSurviveHelpUpgrade() throws Exception {
        var file = directory.resolve(NetworkConfig.FILE);
        Files.writeString(file, "{\"postgresqlEnabled\":false,\"host\":\"db.example.test\",\"port\":5544,\"network\":\"my-network\",\"settingsToSync\":[\"quests\",\"quest-progress\"],\"operatorNote\":\"keep this\"}");
        var config = NetworkConfig.load(directory, new Properties());
        assertEquals("db.example.test", config.host);
        assertEquals(5544, config.port);
        var after = Files.readString(file);
        assertEquals("keep this", JsonParser.parseString(after).getAsJsonObject().get("operatorNote").getAsString());
        NetworkConfig.load(directory, new Properties());
        assertEquals(after, Files.readString(file));
    }

    @Test void invalidCategoryIsRejectedWithoutRewritingFile() throws Exception {
        var file = directory.resolve(NetworkConfig.FILE);
        var original = "{\"settingsToSync\":[\"not-a-category\"]}";
        Files.writeString(file, original);
        var error = assertThrows(IllegalArgumentException.class, () -> NetworkConfig.load(directory, new Properties()));
        assertTrue(error.getMessage().contains("quest-progress"));
        assertEquals(original, Files.readString(file));
    }
}
