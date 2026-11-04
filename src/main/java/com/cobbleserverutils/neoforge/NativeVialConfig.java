package com.cobbleserverutils.neoforge;

import com.google.gson.*;
import java.nio.file.*;
import net.neoforged.fml.loading.FMLPaths;

/** Reads the retained settings without rewriting or dropping other Alpha59 config fields. */
public record NativeVialConfig(int maxCharge, int useCost, int redstoneRestore) {
    public static NativeVialConfig read() {
        Path file = FMLPaths.CONFIGDIR.get().resolve("cobblegacha/cobbleserverutils.json");
        if (!Files.exists(file)) return new NativeVialConfig(100, 20, 20);
        try {
            JsonObject object = JsonParser.parseString(Files.readString(file)).getAsJsonObject();
            return new NativeVialConfig(value(object, "pokeVialMaxCharge", 100), value(object, "pokeVialUseCost", 20), value(object, "pokeVialRedstoneRestore", 20));
        } catch (Exception e) { throw new IllegalStateException("Cannot read existing vial config; file was preserved: " + file, e); }
    }
    private static int value(JsonObject object, String key, int fallback) {
        if (!object.has(key)) return fallback;
        int value = object.get(key).getAsInt();
        if (value < 1 || value > 1_000_000) throw new IllegalArgumentException("Invalid " + key);
        return value;
    }
}
