package com.cobbleserverutils.neoforge;
import java.nio.file.Path;
import java.util.UUID;
/** Loader-independent world-relative wallet location, identical on both loaders. */
public final class BankPaths {
    public static Path wallet(Path world, UUID uuid) { return world.resolve("data/cobblegacha-bank").resolve(uuid + ".json"); }
    private BankPaths() {}
}
