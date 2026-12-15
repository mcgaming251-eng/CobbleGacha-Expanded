package com.cobbleserverutils.economy;

import com.google.gson.*;
import java.lang.reflect.*;
import java.io.IOException;
import java.nio.file.*;
import java.util.*;

/** Loader-neutral bridges around existing gameplay entry points. */
public final class NetworkHooks {
    private static final Gson JSON = new Gson();
    private static final Set<String> PULL_FIELDS = Set.of(
        "gachaLastUseMillis", "pitySinceEpic", "pitySinceUltra", "pitySinceLegendary",
        "totalPulls", "totalCommon", "totalRare", "totalEpic", "totalUltra", "totalLegendary",
        "history", "wishPity28", "wishHistory28", "wishPulls28", "wishTally28");
    private record Loaded(String category, String id, NetworkData.Document document) {}
    private static final Map<Object, Loaded> LOADED = Collections.synchronizedMap(new WeakHashMap<>());
    private static final ThreadLocal<Map<String, Object>> WORKING = new ThreadLocal<>();
    private static final Map<Object, Long> EDITORS = Collections.synchronizedMap(new WeakHashMap<>());
    private static final Map<String, String> OBSERVED_NAMES = new java.util.concurrent.ConcurrentHashMap<>();
    private static long lastRotationCheck;

    public static Object invoke(Class<?> owner, Object instance, String method, Object[] args) {
        try { return route(owner, instance, method, args); }
        catch (InvocationTargetException e) { return propagate(owner, e.getCause()); }
        catch (Throwable e) { return propagate(owner, e); }
    }

    private static Object route(Class<?> owner, Object instance, String method, Object[] args) throws Exception {
        String name = owner.getSimpleName();
        if((name.equals("AutoRotationHooks")&&method.equals("tick")||name.equals("BannerTestRuntime")&&method.equals("maintenance"))&&(boolean)Class.forName("com.cobbleserverutils.machine.EventManager").getMethod("pausesBanners").invoke(null))return null;
        if(name.equals("BannerEditorServerNet")&&method.equals("process")&&!ModPermissions.banner(args[0],String.valueOf(args[1]))){
            call(owner,null,"result",args[0],false,"Missing permission: cobblegacha."+ModPermissions.bannerPermission(String.valueOf(args[1]).split("\\|",2)[0]),null);
            return null;
        }
        if (name.equals("GachaLogic") && method.equals("attemptPull")) {
            Object rejected = Class.forName("com.cobbleserverutils.machine.RewardSafety")
                .getMethod("reject", Object.class, int.class).invoke(null, args[0], ((Number)args[2]).intValue());
            if (rejected != null) return rejected;
        }
        if (name.equals("AutoRotationHooks") && method.equals("tick") && SettingsSync.shared("banners")) {
            if (System.currentTimeMillis() - lastRotationCheck < 1000) return null;
            lastRotationCheck = System.currentTimeMillis();
            try (var lease = NetworkData.lock("banners", "scheduler")) {
                SettingsSync.refresh("banners");
                return original(owner, instance, method, args);
            } catch (IllegalArgumentException busy) {
                return null;
            } catch (IllegalStateException unavailable) {
                if (unavailable.getCause() instanceof java.sql.SQLException) return null;
                throw unavailable;
            }
        }
        if (name.equals("Pity28") && method.equals("settings") && NetworkData.enabled("pity-history")) {
            Object settings = original(owner, instance, method, args);
            var field = settings.getClass().getField("networkRevision");
            field.setLong(settings, SettingsSync.revision("pity-history"));
            return settings;
        }
        if (name.equals("GachaLogic") && method.equals("attemptPull") && NetworkData.enabled("pity-history")) {
            return action(owner, instance, method, args, "pity-history", uuid(args[0]));
        }
        if (name.equals("QuestTestService67") && NetworkData.enabled("quest-progress")) {
            if (method.equals("record") || method.equals("claim")) {
                if (args[0] == null) return original(owner, instance, method, args);
                return action(owner, instance, method, args, "quest-progress", uuid(args[0]));
            }
            if (method.equals("progress")) {
                String id = uuid(args[0]);
                Object local = original(owner, instance, method, args);
                return document("quest-progress", id, local, false);
            }
            if (method.equals("save")) save(args[1], false);
        }
        if (name.equals("PlayerDataStore") && NetworkData.enabled("pity-history")) {
            if (method.equals("get")) {
                Object local = original(owner, instance, method, args);
                return document("pity-history", uuid(args[0]), local, true);
            }
            if (method.equals("save")) {
                @SuppressWarnings("unchecked")
                Map<UUID, Object> cache = (Map<UUID, Object>) field(owner, "cache");
                Object local = cache.get(UUID.fromString(uuid(args[0])));
                if (local != null) save(local, true);
            }
        }
        if (name.equals("BannerTestRuntime") && Set.of("isGuaranteed","setGuaranteed").contains(method) && NetworkData.enabled("pity-history")) {
            String id = args[0] == null ? null : String.valueOf(call(owner, null, "playerKey", args[0]));
            if (id != null && !id.equals("null") && args[1] != null) {
                String group = String.valueOf(field(args[1], "guaranteeGroup"));
                String key = "guarantee." + id + "." + group;
                call(owner, null, "ensureGuarantees");
                var local = (Properties) field(owner, "guaranteeState");
                if (method.equals("isGuaranteed")) {
                    if (!(boolean) field(args[1], "fiftyFifty")) return false;
                    JsonObject seed = new JsonObject();
                    String prefix = "guarantee." + id + ".";
                    for (String property : local.stringPropertyNames()) {
                        if (property.startsWith(prefix)) seed.addProperty(property.substring(prefix.length()),
                            Boolean.parseBoolean(local.getProperty(property)));
                    }
                    seed.addProperty(group, Boolean.parseBoolean(local.getProperty(key, "false")));
                    var doc = NetworkData.read("guarantees", id, seed.toString());
                    var values = JsonParser.parseString(doc.json()).getAsJsonObject();
                    return values.has(group) && values.get(group).getAsBoolean();
                }
                if (method.equals("setGuaranteed")) {
                    Object result = original(owner, instance, method, args);
                    NetworkData.edit("guarantees", id, "{}", value -> {
                        value.addProperty(group, (boolean) args[2]);
                        return value;
                    });
                    return result;
                }
            }
        }
        if (name.equals("LuckStats53") && NetworkData.enabled("player-stats")) {
            if (method.equals("complete")) {
                String id = args[0].toString();
                var all = (Map<?, ?>) field(owner, "all");
                JsonObject before = object(all.get(id));
                Object result = original(owner, instance, method, args);
                JsonObject after = object(all.get(id));
                NetworkData.edit("luck", id, before.toString(), shared -> {
                    for (String wish : after.keySet()) {
                        JsonObject next = shared.has(wish) ? shared.getAsJsonObject(wish) : new JsonObject();
                        for (String stat : List.of("wins", "trials", "early", "legends")) {
                            long delta = number(after, wish, stat) - number(before, wish, stat);
                            long old = next.has(stat) ? next.get(stat).getAsLong() : 0;
                            next.addProperty(stat, Math.addExact(old, delta));
                        }
                        shared.add(wish, next);
                    }
                    return shared;
                });
                return result;
            }
            if (method.equals("snapshot")) {
                @SuppressWarnings("unchecked")
                Map<String, Map<String, LuckStats53.Stats>> local =
                    (Map<String, Map<String, LuckStats53.Stats>>) original(owner, instance, method, args);
                var shared = NetworkData.all("luck");
                local.forEach((id, stats) -> {
                    if (!shared.containsKey(id)) shared.put(id, NetworkData.read("luck", id, JSON.toJson(stats)).json());
                });
                var result = new HashMap<String, Map<String, LuckStats53.Stats>>();
                shared.forEach((id, json) -> {
                    var stats = new HashMap<String, LuckStats53.Stats>();
                    JsonParser.parseString(json).getAsJsonObject().entrySet()
                        .forEach(entry -> stats.put(entry.getKey(), JSON.fromJson(entry.getValue(), LuckStats53.Stats.class)));
                    result.put(id, stats);
                });
                return result;
            }
        }
        if (name.equals("WishTypes27") && method.equals("sync") && NetworkData.enabled("player-stats")) {
            Object profile = call(args[0].getClass(), args[0], "getGameProfile", "method_7334");
            Object playerName = call(profile.getClass(), profile, "getName");
            observe(uuid(args[0]), String.valueOf(playerName));
        }
        if (name.equals("BankServer52") && method.equals("knownNames") && NetworkData.enabled("player-stats")) {
            Object result = original(owner, instance, method, args);
            @SuppressWarnings("unchecked")
            Map<String, String> names = (Map<String, String>) field(owner, "names");
            var shared = NetworkData.all("profiles");
            names.forEach((id, value) -> {
                if (shared.containsKey(id)) return;
                JsonObject seed = new JsonObject();
                seed.addProperty("name", value);
                shared.put(id, NetworkData.read("profiles", id, seed.toString()).json());
            });
            shared.forEach((id, json) ->
                names.put(id, JsonParser.parseString(json).getAsJsonObject().get("name").getAsString()));
            return result;
        }
        if (name.equals("BannerEditorServerNet") && NetworkData.enabled("banners")) {
            if (method.equals("sendDetail") || method.equals("sendAutoConfig")) {
                EDITORS.put(args[0], SettingsSync.revision("banners"));
            }
            if (method.equals("process")) {
                String operation = args[1].toString().split("\\|", 2)[0];
                if (Set.of("SAVE", "SAVEFULL", "CREATEFULL", "AUTOSAVE", "DELETE", "DUPLICATE", "START", "STOP", "SCHEDULE", "CREATE")
                        .contains(operation)) {
                    Long expected = EDITORS.get(args[0]);
                    if (expected != null && expected != SettingsSync.revision("banners")) {
                        call(owner, null, "result", args[0], false, "Network banners changed. Reopen the banner editor.", null);
                        return null;
                    }
                }
            }
        }
        if (name.equals("BackgroundStore39") && NetworkData.enabled("backgrounds")) {
            if (method.equals("catalog")) {
                List<?> local = (List<?>) original(owner, instance, method, args);
                for (Object image : local) {
                    String id = String.valueOf(call(image.getClass(), image, "id"));
                    if (!NetworkData.assets().containsKey(id)) {
                        byte[] bytes = (byte[]) original(owner, instance, "bytes", new Object[]{id});
                        NetworkData.asset(id, JSON.toJson(image), bytes);
                    }
                }
                Class<?> type = Class.forName("com.cobbleserverutils.banner.Backgrounds39$Image", true, owner.getClassLoader());
                List<Object> images = new ArrayList<>();
                NetworkData.assets().values().forEach(json -> images.add(JSON.fromJson(json, type)));
                return List.copyOf(images);
            }
            if (method.equals("contains")) return NetworkData.assets().containsKey(args[0].toString());
            if (method.equals("bytes")) return NetworkData.assetBytes(args[0].toString());
            if (method.equals("add")) {
                Object image = original(owner, instance, method, args);
                String id = String.valueOf(call(image.getClass(), image, "id"));
                var root = (Path) field(instance, "root");
                NetworkData.asset(id, JSON.toJson(image), Files.readAllBytes(root.resolve("images/" + id + ".png")));
                return image;
            }
        }
        return original(owner, instance, method, args);
    }

    private static Object action(Class<?> owner, Object instance, String method, Object[] args, String category, String id)
            throws Exception {
        try (var lease = NetworkData.lock(category, id)) {
            Map<String, Object> previous = WORKING.get();
            WORKING.set(previous == null ? new HashMap<>() : previous);
            try { return original(owner, instance, method, args); }
            finally { if (previous == null) WORKING.remove(); }
        }
    }

    private static Object document(String category, String id, Object local, boolean partial) throws Exception {
        String key = category + "/" + id;
        var working = WORKING.get();
        if (working != null && working.containsKey(key)) return working.get(key);
        JsonObject seed = object(local);
        if (partial) seed.keySet().removeIf(field -> !PULL_FIELDS.contains(field));
        var row = NetworkData.read(category, id, seed.toString());
        Object result;
        if (partial) {
            var values = JsonParser.parseString(row.json()).getAsJsonObject();
            for (String name : PULL_FIELDS) if (values.has(name)) {
                var field = local.getClass().getDeclaredField(name);
                field.setAccessible(true);
                field.set(local, JSON.fromJson(values.get(name), field.getGenericType()));
            }
            result = local;
        } else result = JSON.fromJson(row.json(), local.getClass());
        LOADED.put(result, new Loaded(category, id, row));
        if (working != null) working.put(key, result);
        return result;
    }

    private static void save(Object value, boolean partial) {
        var loaded = LOADED.get(value);
        if (loaded == null) throw new IllegalStateException("Shared player data was not loaded");
        JsonObject next = object(value);
        if (partial) next.keySet().removeIf(field -> !PULL_FIELDS.contains(field));
        if (next.equals(JsonParser.parseString(loaded.document().json()))) return;
        var saved = NetworkData.write(loaded.category(), loaded.id(), next.toString(), loaded.document().revision());
        LOADED.put(value, new Loaded(loaded.category(), loaded.id(), saved));
    }

    private static void observe(String id, String name) {
        String key = BankStore67.networkConfig().network + "/" + id;
        if (name.equals(OBSERVED_NAMES.get(key))) return;
        JsonObject seed = new JsonObject();
        seed.addProperty("name", name);
        var row = NetworkData.read("profiles", id, seed.toString());
        if (!JsonParser.parseString(row.json()).getAsJsonObject().get("name").getAsString().equals(name)) {
            NetworkData.edit("profiles", id, seed.toString(), value -> { value.addProperty("name", name); return value; });
        }
        OBSERVED_NAMES.put(key, name);
    }

    static void reset() {
        LOADED.clear();
        EDITORS.clear();
        OBSERVED_NAMES.clear();
        WORKING.remove();
        lastRotationCheck = 0;
    }

    private static long number(JsonObject value, String wish, String stat) {
        if (!value.has(wish) || !value.getAsJsonObject(wish).has(stat)) return 0;
        return value.getAsJsonObject(wish).get(stat).getAsLong();
    }

    private static JsonObject object(Object value) {
        return value == null ? new JsonObject() : JSON.toJsonTree(value).getAsJsonObject();
    }

    static JsonObject pullDocument(JsonObject player) {
        JsonObject copy = player.deepCopy();
        copy.keySet().removeIf(field -> !PULL_FIELDS.contains(field));
        return copy;
    }

    private static String uuid(Object player) throws Exception {
        return String.valueOf(call(player.getClass(), player, "getUUID", "method_5667"));
    }

    private static Object original(Class<?> owner, Object target, String method, Object[] args) throws Exception {
        return call(owner, target, "$network$" + method, args);
    }

    private static Object call(Class<?> owner, Object target, String name, String fallback) throws Exception {
        try { return call(owner, target, name, new Object[0]); }
        catch (NoSuchMethodException e) { return call(owner, target, fallback, new Object[0]); }
    }

    private static Object call(Class<?> owner, Object target, String name, Object... args) throws Exception {
        for (var type = owner; type != null; type = type.getSuperclass()) {
            for (var method : type.getDeclaredMethods()) {
                if (!method.getName().equals(name) || method.getParameterCount() != args.length) continue;
                method.setAccessible(true);
                return method.invoke(target, args);
            }
        }
        throw new NoSuchMethodException(owner.getName() + "." + name);
    }

    private static Object field(Object owner, String name) throws Exception {
        Class<?> type = owner instanceof Class<?> c ? c : owner.getClass();
        var field = type.getDeclaredField(name);
        field.setAccessible(true);
        return field.get(owner instanceof Class<?> ? null : owner);
    }

    @SuppressWarnings("unchecked")
    private static <T, E extends Throwable> T rethrow(Throwable error) throws E { throw (E) error; }

    private static Object propagate(Class<?> owner, Throwable error) {
        if (owner.getSimpleName().equals("BackgroundStore39") && error instanceof RuntimeException) {
            return rethrow(new IOException(error.getMessage(), error));
        }
        return rethrow(error);
    }
}
