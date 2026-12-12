package com.cobbleserverutils.economy;

import com.google.gson.*;
import com.cobbleserverutils.banner.BannerTestRuntime;
import com.cobbleserverutils.banner.AutoSchedulerSettings;
import com.cobbleserverutils.loot.*;
import java.lang.reflect.*;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.util.*;
import java.util.concurrent.*;

/** Shared server settings keep each server's local configuration available for opt-out. */
public final class NetworkSettings {
    private static final Gson JSON = new Gson();
    private static final Path DIRECTORY = Path.of("config", "cobblegacha");
    private static final Path BACKUP = DIRECTORY.resolve("local-before-sync");
    private static final Map<String, String> FILES = Map.of(
        "cobbleserverutils-banners.properties", "banners",
        "cobbleserverutils-auto-rotation.properties", "banners",
        "wish-pity28.json", "pity-history");
    private static final ThreadLocal<Boolean> APPLYING = ThreadLocal.withInitial(() -> false);
    private static final ThreadLocal<Boolean> WRITING = ThreadLocal.withInitial(() -> false);
    private static Object server;
    private static final Map<String, String> SHARED_FILES = new LinkedHashMap<>();
    private static final Map<String, String> DOCUMENTS = new ConcurrentHashMap<>();
    private static final Map<String, byte[]> LOCAL_FILES = new LinkedHashMap<>();
    private static boolean reloadingLoot;

    public static void attach(Object running) { server = running; }

    static void restoreDisabled() throws Exception {
        var config = BankStore67.networkConfig();
        for (var entry : FILES.entrySet()) {
            if (!config.postgresqlEnabled || !config.settingsToSync.contains(entry.getValue())) restoreFile(entry.getKey());
        }
    }

    static String seed(String category) {
        try {
            if (category.equals("banners")) {
                BannerTestRuntime.reload();
                AutoSchedulerSettings.reload();
                var properties = new LinkedHashMap<String, String>();
                for (var entry : FILES.entrySet()) if (entry.getValue().equals(category)) {
                    Path path = DIRECTORY.resolve(entry.getKey());
                    properties.put(entry.getKey(), Files.exists(path) ? Files.readString(path) : "");
                }
                return JSON.toJson(properties);
            }
            if (category.equals("pity-history")) {
                var settings = Pity28.settings();
                settings.thresholds.putIfAbsent("GLOBAL", Pity28.fallback());
                return JSON.toJson(settings);
            }
            if (category.equals("prism")) return JSON.toJson(PotentialPrismRules25.settings());
            if (category.equals("chest-loot")) return ChestLoot55.JSON.toJson(ChestLootServer55.nativeConfig());
            return "{}";
        } catch (Exception e) { throw NetworkData.failure(e); }
    }

    static void apply(String category, String json) {
        try {
            if (category.equals("prism")) {
                var settings = JSON.fromJson(json, ShopModel67.PotentialPrismSettings.class);
                PotentialPrismRules25.validate(settings);
                PotentialPrismRules25.configure(settings);
            } else if (category.equals("chest-loot")) {
                var settings = ChestLoot55.validate(ChestLoot55.JSON.fromJson(json, ChestLoot55.Config.class),
                    value -> true, value -> true);
                DOCUMENTS.put(category, json);
                ChestLootServer55.applyNetwork(settings);
                reloadLoot();
            } else if (category.equals("banners")) {
                var object = JsonParser.parseString(json).getAsJsonObject();
                if (object.size() != 2) throw new IllegalArgumentException("Invalid shared banner configuration");
                for (var entry : FILES.entrySet()) if (entry.getValue().equals(category)) {
                    if (!object.has(entry.getKey()) || !object.get(entry.getKey()).isJsonPrimitive()) {
                        throw new IllegalArgumentException("Missing shared banner configuration");
                    }
                }
                for (var entry : FILES.entrySet()) if (entry.getValue().equals(category)) {
                    materialize(entry.getKey(), object.get(entry.getKey()).getAsString());
                }
                if (!WRITING.get()) reloadBanners();
            } else if (category.equals("pity-history")) {
                Pity28.validate(JSON.fromJson(json, Pity28.Settings.class));
                materialize("wish-pity28.json", json);
            }
            DOCUMENTS.put(category, json);
        } catch (Exception e) { throw NetworkData.failure(e); }
    }

    private static void materialize(String name, String text) throws Exception {
        Path file = DIRECTORY.resolve(name);
        if (!LOCAL_FILES.containsKey(name)) {
            Path saved = BACKUP.resolve(name);
            Path missing = BACKUP.resolve(name + ".missing");
            if (!Files.exists(saved) && !Files.exists(missing)) {
                Files.createDirectories(BACKUP);
                if (Files.exists(file)) com.cobbleserverutils.banner.BackgroundStore39.atomic(saved, Files.readAllBytes(file));
                else Files.writeString(missing, "");
            }
            LOCAL_FILES.put(name, Files.exists(saved) ? Files.readAllBytes(saved) : null);
        }
        BankStore67.atomic(file, text);
        SHARED_FILES.put(name, text);
    }

    private static void reloadBanners() {
        boolean old = APPLYING.get();
        APPLYING.set(true);
        try {
            BannerTestRuntime.reload();
            AutoSchedulerSettings.reload();
            var state = Class.forName("com.cobbleserverutils.banner.AutoRotationHooks").getDeclaredField("stateLoaded");
            state.setAccessible(true);
            state.setBoolean(null, false);
            notifyPlayers();
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException("Could not refresh the shared banner scheduler", e);
        } finally { APPLYING.set(old); }
    }

    private static void notifyPlayers() throws ReflectiveOperationException {
        Object currentServer = server;
        if (currentServer == null) return;
        try {
            Object players = invoke(currentServer, "getPlayerList", "method_3760");
            var list = (Iterable<?>) invoke(players, "getPlayers", "method_14571");
            Class<?> wishes = Class.forName("com.cobbleserverutils.economy.WishTypes27");
            Method sync = Arrays.stream(wishes.getDeclaredMethods()).filter(method -> method.getName().equals("sync"))
                .findFirst().orElseThrow();
            Class<?> backgrounds = Class.forName("com.cobbleserverutils.banner.BackgroundServer39");
            Method catalog = Arrays.stream(backgrounds.getDeclaredMethods()).filter(method -> method.getName().equals("catalog"))
                .findFirst().orElseThrow();
            catalog.setAccessible(true);
            for (Object player : list) {
                try { catalog.invoke(null, player); sync.invoke(null, player); }
                catch (Exception e) { System.getLogger("CobbleGacha/Settings").log(System.Logger.Level.WARNING,
                    "Shared banners applied but a client refresh failed", e); }
            }
        } catch (ReflectiveOperationException e) { throw e; }
        catch (Exception e) { throw new ReflectiveOperationException(e); }
    }

    static void stop() {
        boolean old = APPLYING.get();
        APPLYING.set(true);
        try {
            for (var entry : LOCAL_FILES.entrySet()) {
                restoreFile(entry.getKey());
            }
        } catch (Exception e) {
            System.getLogger("CobbleGacha/Settings").log(System.Logger.Level.ERROR, "Could not restore local settings", e);
        } finally {
            LOCAL_FILES.clear();
            SHARED_FILES.clear();
            DOCUMENTS.clear();
            server = null;
            APPLYING.set(old);
        }
    }

    private static void restoreFile(String name) throws Exception {
        Path saved = BACKUP.resolve(name);
        Path missing = BACKUP.resolve(name + ".missing");
        if (Files.exists(saved)) {
            com.cobbleserverutils.banner.BackgroundStore39.atomic(DIRECTORY.resolve(name), Files.readAllBytes(saved));
            Files.delete(saved);
        } else if (Files.exists(missing)) {
            Files.deleteIfExists(DIRECTORY.resolve(name));
            Files.delete(missing);
        }
    }

    public static String current(String category) { return DOCUMENTS.get(category); }

    static boolean managed(Path file) {
        return !APPLYING.get() && file.toAbsolutePath().normalize().getParent().equals(DIRECTORY.toAbsolutePath().normalize())
            && SettingsSync.shared(FILES.getOrDefault(file.getFileName().toString(), ""));
    }

    static void write(Path file, byte[] bytes) throws Exception {
        String category = FILES.get(file.getFileName().toString());
        String text = new String(bytes, StandardCharsets.UTF_8);
        String json;
        if (category.equals("banners")) {
            var state = new LinkedHashMap<String, String>();
            for (var entry : FILES.entrySet()) if (entry.getValue().equals(category)) {
                state.put(entry.getKey(), SHARED_FILES.get(entry.getKey()));
            }
            state.put(file.getFileName().toString(), text);
            json = JSON.toJson(state);
        } else {
            var draft = JSON.fromJson(text, Pity28.Settings.class);
            if (draft.networkRevision >= 0 && draft.networkRevision != SettingsSync.revision(category)) {
                throw new IllegalArgumentException("Network pity settings changed. Reopen the editor.");
            }
            json = text;
        }
        boolean previousWrite = WRITING.get();
        WRITING.set(true);
        try { SettingsSync.save(category, json); }
        catch (Exception e) {
            for (var entry : SHARED_FILES.entrySet()) {
                BankStore67.atomic(DIRECTORY.resolve(entry.getKey()), entry.getValue());
            }
            if (category.equals("banners")) reloadBanners();
            throw e;
        } finally { WRITING.set(previousWrite); }
    }

    static void reloadLoot() throws Exception {
        if (server == null || reloadingLoot) return;
        Object currentServer = server;
        Object repository = invoke(currentServer, "getPackRepository", "method_3836");
        @SuppressWarnings("unchecked")
        Collection<String> selected = (Collection<String>) invoke(repository, "getSelectedIds", "method_29210");
        Method reload = Arrays.stream(currentServer.getClass().getMethods())
            .filter(method -> Set.of("reloadResources", "method_29439").contains(method.getName()))
            .findFirst().orElseThrow();
        reloadingLoot = true;
        CompletableFuture<?> result;
        try { result = (CompletableFuture<?>) reload.invoke(currentServer, new ArrayList<>(selected)); }
        catch (Exception e) { reloadingLoot = false; throw e; }
        result.whenComplete((value, error) -> ((Executor) currentServer).execute(() -> {
            if (server != currentServer) return;
            reloadingLoot = false;
            if (error != null) SettingsSync.failed("chest-loot", new IllegalStateException("Chest loot reload failed", error));
        }));
    }

    private static Object invoke(Object target, String named, String intermediary) throws Exception {
        for (Method method : target.getClass().getMethods()) {
            if (method.getParameterCount() == 0 && Set.of(named, intermediary).contains(method.getName())) {
                return method.invoke(target);
            }
        }
        throw new NoSuchMethodException(named);
    }
}
