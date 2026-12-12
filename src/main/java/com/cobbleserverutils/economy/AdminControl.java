package com.cobbleserverutils.economy;

import com.google.gson.*;
import com.cobbleserverutils.quest.*;
import com.cobbleserverutils.loot.*;
import java.lang.reflect.*;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.security.MessageDigest;
import java.util.*;

/** Fixed, validated admin operations. Never accepts file paths or console commands. */
final class AdminControl {
    private static final Gson JSON = new GsonBuilder().serializeNulls().create();
    private static final Set<String> EDITABLE = Set.of("shop", "auto-shop", "quests", "pity-history", "prism", "chest-loot", "network");
    record Request(String action, String category, String expected, JsonElement data, String reason) {}
    record Snapshot(String category, String revision, String scope, JsonElement data, Map<String,JsonElement> templates, Map<String,Object> choices, String message) {}

    static Object run(Request request) throws Exception {
        if (request == null || request.action == null) throw new IllegalArgumentException("Choose an admin action.");
        if (request.action.equals("OVERVIEW")) return Map.of("sync", SettingsSync.status(), "banners", AdminBanners.run(new AdminBanners.Request("LIST", null, null)),
            "quests", QuestFrameworkConfig.get().quests.size(), "offers", JsonParser.parseString(Economy67.shopSettingsJson()).getAsJsonArray().size(),
            "at", System.currentTimeMillis(), "activity", activity());
        if (request.action.equals("AUDIT")) return activity();
        if (!EDITABLE.contains(request.category)) throw new IllegalArgumentException("Unknown settings section.");
        if (SettingsSync.shared(request.category)) SettingsSync.refresh(request.category);
        var before = snapshot(request.category, "");
        if (request.action.equals("GET")) return before;
        if (!Set.of("SAVE", "RESET_PROGRESS", "RESET_CLAIMS", "RESET_SHOP", "RESET_PRISM").contains(request.action)) throw new IllegalArgumentException("Unknown settings action.");
        if (!Objects.equals(request.expected, before.revision)) throw new IllegalArgumentException("These settings changed since you opened them. Reload this section and review again.");
        if (request.reason == null || request.reason.isBlank() || request.reason.length() > 160) throw new IllegalArgumentException("Enter an activity reason (1–160 characters).");
        String message = "Settings saved.";
        if (request.action.equals("SAVE")) {
            if (request.data == null || request.data.isJsonNull()) throw new IllegalArgumentException("Missing settings.");
            save(request.category, request.data);
            if (request.category.equals("network")) message = "Configuration saved. Restart this server to apply connection and category changes.";
        } else if (request.category.equals("quests") && Set.of("RESET_PROGRESS","RESET_CLAIMS").contains(request.action)) {
            var config = JSON.fromJson(before.data, QuestFrameworkConfig.class);
            long now = System.currentTimeMillis();
            if (request.action.equals("RESET_PROGRESS")) config.progressEpoch = Math.max(now, config.progressEpoch + 1);
            else config.claimEpoch = Math.max(now, config.claimEpoch + 1);
            QuestFrameworkConfig.save(config);
            message = request.action.equals("RESET_PROGRESS") ? "Quest progress resets when each player next accesses quests. Claimed rewards remain claimed." : "Quest claims reset. Players can earn rewards again; balances are retained.";
        } else if (request.category.equals("auto-shop") && request.action.equals("RESET_SHOP")) {
            economy("resetAllPurchaseLimits", new Class<?>[]{boolean.class}, false);
            message = "Player purchase limits reset. Players can buy stock again.";
        } else if (request.category.equals("prism") && request.action.equals("RESET_PRISM")) {
            economy("resetAllPrismUses", new Class<?>[0]);
            message = "Player Potential Prism usage limits reset.";
        } else throw new IllegalArgumentException("That reset does not belong to this section.");
        log(request, before.scope);
        return snapshot(request.category, message);
    }

    static String revision(JsonElement value, long networkRevision) {
        try { return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest((value.toString()+":"+networkRevision).getBytes(StandardCharsets.UTF_8))); }
        catch (Exception e) { throw new IllegalStateException(e); }
    }

    private static Snapshot snapshot(String category, String message) throws Exception {
        JsonElement data = switch (category) {
            case "shop" -> JsonParser.parseString(Economy67.shopSettingsJson());
            case "auto-shop" -> {
                var settings = ShopDefaults86.settings();
                for (var currency : List.of("WISHLIGHT", "WISHPRISM")) for (var kind : WishKind27.values())
                    settings.wishOffers.putIfAbsent(WishShopLimits.id(currency, kind), WishShopLimits.setting(settings, currency, kind));
                yield JSON.toJsonTree(settings);
            }
            case "quests" -> JsonParser.parseString(QuestFrameworkConfig.settingsJson());
            case "prism" -> JSON.toJsonTree(PotentialPrismRules25.settings());
            case "pity-history" -> {
                var settings = Pity28.settings();
                settings.thresholds.putIfAbsent("GLOBAL", Pity28.fallback());
                yield JSON.toJsonTree(settings);
            }
            case "chest-loot" -> JSON.toJsonTree(ChestLootStore55.read(config().resolve("chest-loot55.json")));
            case "network" -> {
                var object = JsonParser.parseString(Files.readString(config().resolve(NetworkConfig.FILE))).getAsJsonObject();
                object.remove("_help"); yield object;
            }
            default -> throw new IllegalArgumentException("Unknown settings section.");
        };
        var templates = new LinkedHashMap<String,JsonElement>();
        templates.put("quests", JSON.toJsonTree(new QuestDefinition67()));
        templates.put("shop", JSON.toJsonTree(new ShopModel67.Offer()));
        templates.put("rules", JSON.toJsonTree(new ChestLoot55.Rule()));
        templates.put("conditions", JSON.toJsonTree(new QuestDefinition67.Condition()));
        var choices = new LinkedHashMap<String,Object>();
        choices.put("categories", NetworkConfig.CATEGORIES);
        choices.put("questTypes", QuestCatalog12.TYPES.stream().sorted().toList());
        choices.put("currencies", List.of("WISHLIGHT", "WISHPRISM"));
        choices.put("wishTypes", List.of("GACHA", "SOLAR", "LUNAR", "VERDANT"));
        choices.put("sharedWallets", BankStore67.shared());
        choices.put("lootTables", ChestLoot55.detectedChests.stream().sorted().toList());
        boolean shared = SettingsSync.shared(category);
        return new Snapshot(category, revision(data, shared ? SettingsSync.revision(category) : 0),
            category.equals("network") ? "This server · restart required" : shared ? "Shared network" : "This server", data, templates, choices, message);
    }

    private static void save(String category, JsonElement data) throws Exception {
        switch(category) {
            case "shop" -> {
                var decoded = economy("decodeShop", new Class<?>[]{String.class}, data.toString());
                economy("saveShop", new Class<?>[]{List.class}, decoded);
            }
            case "auto-shop" -> economy("saveAutoShop", new Class<?>[]{ShopModel67.AutoShopSettings.class}, JSON.fromJson(data, ShopModel67.AutoShopSettings.class));
            case "prism" -> economy("savePrismSettings", new Class<?>[]{ShopModel67.PotentialPrismSettings.class}, JSON.fromJson(data, ShopModel67.PotentialPrismSettings.class));
            case "quests" -> {
                var candidate = JSON.fromJson(data, QuestFrameworkConfig.class);
                var current = QuestFrameworkConfig.get();
                // Resets are explicit actions, never a side effect of saving an editor draft.
                candidate.progressEpoch=current.progressEpoch;candidate.claimEpoch=current.claimEpoch;
                if(candidate.quests == null || candidate.quests.size() > 256) throw new IllegalArgumentException("Maximum 256 quest definitions.");
                QuestFrameworkConfig.save(candidate);
            }
            case "pity-history" -> {
                var settings=JSON.fromJson(data,Pity28.Settings.class);Pity28.validate(settings);
                if(SettingsSync.shared(category)) SettingsSync.save(category,JSON.toJson(settings));
                else BankStore67.atomic(config().resolve("wish-pity28.json"), JSON.toJson(settings));
            }
            case "chest-loot" -> {
                var settings=ChestLoot55.validate(JSON.fromJson(data,ChestLoot55.Config.class), value->itemExists(value), value->ChestLoot55.detectedChests.contains(value));
                var file=config().resolve("chest-loot55.json");
                var old=ChestLootStore55.read(file);
                ChestLootStore55.write(file,settings,ChestLoot55.revision(old));
                if(!SettingsSync.shared(category)){ChestLootServer55.applyNetwork(settings);NetworkSettings.reloadLoot();}
            }
            case "network" -> {
                var candidate=JSON.fromJson(data,NetworkConfig.class);candidate.validate();
                BankStore67.atomic(config().resolve(NetworkConfig.FILE),new GsonBuilder().setPrettyPrinting().create().toJson(NetworkConfig.documented(JSON.toJsonTree(candidate).getAsJsonObject()))+"\n");
            }
            default -> throw new IllegalArgumentException("Unknown settings section.");
        }
    }

    private static boolean itemExists(String id) {
        try { economy("validateReward", new Class<?>[]{ShopModel67.Offer.class}, itemOffer(id));return true; }
        catch(Exception invalid){return false;}
    }
    private static ShopModel67.Offer itemOffer(String id){var offer=new ShopModel67.Offer();offer.id="loot_check";offer.name="Loot check";offer.value=id;return offer;}
    private static Object economy(String method, Class<?>[] signature, Object... args) throws Exception {
        var target=Economy67.class.getDeclaredMethod(method, signature);target.setAccessible(true);
        try{return target.invoke(null,args);}catch(InvocationTargetException error){if(error.getCause() instanceof Exception e)throw e;throw error;}
    }
    private static Path config(){return Path.of("config","cobblegacha");}
    private static void log(Request request,String scope){
        try{
            Path file=config().resolve("web-admin-activity.jsonl");
            if(Files.exists(file)&&Files.size(file)>2_000_000) Files.move(file,file.resolveSibling("web-admin-activity.previous.jsonl"),StandardCopyOption.REPLACE_EXISTING);
            Files.writeString(file,JSON.toJson(Map.of("at",System.currentTimeMillis(),"category",request.category,"action",request.action,"scope",scope,"reason",request.reason.strip()))+"\n",StandardOpenOption.CREATE,StandardOpenOption.APPEND);
        }catch(Exception e){System.getLogger("CobbleGacha/Admin").log(System.Logger.Level.WARNING,"Admin change saved, but activity log could not be written",e);}
    }
    private static List<JsonElement> activity() throws Exception {
        Path file=config().resolve("web-admin-activity.jsonl");if(!Files.exists(file))return List.of();
        var lines=Files.readAllLines(file);var output=new ArrayList<JsonElement>();
        for(int i=lines.size()-1;i>=Math.max(0,lines.size()-100);i--)try{output.add(JsonParser.parseString(lines.get(i)));}catch(JsonParseException ignored){}
        return output;
    }
}
