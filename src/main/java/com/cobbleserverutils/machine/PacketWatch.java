package com.cobbleserverutils.machine;

import com.cobbleserverutils.*;
import com.cobbleserverutils.banner.*;
import com.cobbleserverutils.economy.*;
import com.cobbleserverutils.loot.*;
import com.cobbleserverutils.quest.*;
import com.google.gson.*;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;

/**
 * Sees every CobbleGacha packet from a player before its own handler: it drops floods, and remembers requests that change
 * something so that the server's answer can be logged next to them.
 */
public final class PacketWatch {
    private record Asked(String kind, String text, String answer, long at) {}
    private static final class Counter { long second, warned; int count; }

    /** Machine panel requests that only look at something. */
    private static final Set<String> LOOKS = Set.of("REFRESH", "CLOSE", "SECTION", "PAGE", "SEARCH", "PICKER_GROUPS", "EXPAND_GROUP", "UNLOCK", "OP_UNLOCK",
            "PREVIEW_POKEMON", "POKEMON_OPTIONS", "MANAGER_LIST", "EVENT_LIST", "EVENT_PREVIEW", "SCHEDULE_OPEN", "SCHEDULE_CAPTURE", "SCHEDULE_PRESET_LOAD",
            "SCHEDULE_PRESET_PREVIEW", "BANNER_OPEN", "BANNER_HELD", "BANNER_FEATURED", "BANNER_STATUS", "REWARD_STATS", "GACHA_PROFILE_OPEN",
            "GOGGLES_LOOK", "STARS_OPEN", "BANNER_SETS_OPEN", "COLLECTION_OPEN", "COLLECTION_SETTINGS");
    private static final Map<UUID, Counter> COUNTERS = new ConcurrentHashMap<>();
    private static final Map<UUID, Map<String, Asked>> WAITING = new ConcurrentHashMap<>();

    private static final String BUY = "Buy from the shop";

    private PacketWatch() {}

    private static boolean ours(CustomPacketPayload payload) { return payload.type().id().getNamespace().equals("cobbleserverutils"); }

    /** Called from the network thread. False drops the packet. */
    public static boolean receive(ServerPlayer player, CustomPacketPayload payload) {
        if (player == null || !ours(payload)) return true;
        try {
            // Background pictures arrive in many pieces and have their own limits.
            if (payload.type().id().getPath().equals("background_request39")) return true;
            if (!allow(player)) return false;
            var asked = describe(player, payload);
            if (asked != null) WAITING.computeIfAbsent(player.getUUID(), id -> new ConcurrentHashMap<>()).put(asked.answer, asked);
        } catch (RuntimeException failure) {
            ServerSettings.log("A CobbleGacha packet could not be looked at", failure);
        }
        return true;
    }

    private static boolean allow(ServerPlayer player) {
        var counter = COUNTERS.computeIfAbsent(player.getUUID(), id -> new Counter());
        long now = System.currentTimeMillis();
        int most = ServerSettings.get().packetsPerSecond;
        synchronized (counter) {
            if (now / 1000 != counter.second) {
                counter.second = now / 1000;
                counter.count = 0;
            }
            if (++counter.count <= most) return true;
            if (now - counter.warned > 10_000) {
                counter.warned = now;
                ActivityLog.add(player.server, "SYSTEM", ActivityLog.name(player), "Too many packets", "More than " + most + " in one second; the rest were ignored.", -1);
            }
            return false;
        }
    }

    /** Called for everything sent to a player. */
    public static void answer(ServerPlayer player, CustomPacketPayload payload) {
        if (player == null || !ours(payload)) return;
        var waiting = WAITING.get(player.getUUID());
        if (waiting == null || waiting.isEmpty()) return;
        String path = payload.type().id().getPath();
        var asked = waiting.get(path);
        if (asked == null) return;
        try {
            String result = result(payload);
            if (result == null && System.currentTimeMillis() - asked.at < 120_000) return;
            waiting.remove(path, asked);
            if (result == null) return;
            ActivityLog.add(player.server, asked.kind, ActivityLog.name(player), asked.text, result, -1);
            if (payload instanceof DailyResultS2C daily && daily.getSuccess()) com.cobbleserverutils.quest.QuestGoals.countLater(player, "DAILY_REWARD", Map.of(), 1);
            if (asked.text.equals(BUY) && result.startsWith("Purchased ")) com.cobbleserverutils.quest.QuestGoals.countLater(player, "BUY_OFFER", Map.of(), 1);
        } catch (RuntimeException failure) {
            waiting.remove(path, asked);
            ServerSettings.log("A CobbleGacha answer could not be logged", failure);
        }
    }

    static void clear() {
        COUNTERS.clear();
        WAITING.clear();
    }

    // ------------------------------------------------------------------ requests

    private static Asked describe(ServerPlayer player, CustomPacketPayload payload) {
        return switch (payload) {
            case BannerEditorC2S p -> banner(p.getData());
            case ShopRequest67 p -> shop(json(p.json()));
            case BankRequest52 p -> bank(player, json(p.json()));
            case LootRequest55 p -> string(json(p.json()), "action").equals("SAVE") ? admin("Change chest loot rules", "loot_reply55") : null;
            case QuestRequest67 p -> quest(p.action());
            case MachineWire.Action p -> machine(json(p.json()));
            case ClaimDailyC2S p -> new Asked("REWARD", "Claim daily reward", DailyResultS2C.Companion.getTYPE().id().getPath(), System.currentTimeMillis());
            case PityRequest28 p -> {
                // Answered in chat, so there is no reply to wait for.
                if (player.hasPermissions(2)) ActivityLog.add(player.server, "ADMIN", ActivityLog.name(player), "Change pity settings", "", -1);
                yield null;
            }
            default -> null;
        };
    }

    private static Asked admin(String text, String answer) { return new Asked("ADMIN", text, answer, System.currentTimeMillis()); }

    private static Asked banner(String data) {
        if (data == null || !data.startsWith("@CBEDITOR_ACTION|")) return null;
        String[] parts = data.split("\\|", 4);
        String id = parts.length > 2 ? parts[2] : "", text = switch (parts.length > 1 ? parts[1].toUpperCase(Locale.ROOT) : "") {
            case "START" -> "Start banner " + id;
            case "STOP" -> "Stop banner " + id;
            case "SCHEDULE" -> "Schedule banner " + id;
            case "SAVE", "SAVEFULL" -> "Edit banner " + id;
            case "CREATE", "CREATEFULL" -> "Create banner";
            case "DUPLICATE" -> "Duplicate banner " + id;
            case "DELETE" -> "Delete banner " + id;
            case "AUTOSAVE" -> "Change automatic rotation";
            case "PITYSAVE" -> "Change pity settings";
            case "DAILYSAVE" -> "Change daily rewards";
            default -> null;
        };
        return text == null ? null : admin(text, "banner_pool_sync");
    }

    private static Asked shop(JsonObject r) {
        String action = string(r, "action"), kind = "SHOP", text = switch (action) {
            case "BUY" -> BUY;
            case "CONVERT" -> "Convert Wishstone";
            case "IV" -> "Use a Potential Prism";
            case "SAVE" -> "Save shop offer " + (r.get("offer") instanceof JsonObject offer ? string(offer, "name") : "");
            case "DELETE" -> "Delete shop offer " + string(r, "id");
            case "AUTO_SAVE" -> "Change automatic shop rules";
            case "RESET_LIMITS" -> "Reset everyone's purchase limits";
            case "PRISM_SAVE" -> "Change Potential Prism settings";
            case "PRISM_RESET_USES" -> "Reset everyone's Potential Prism uses";
            default -> null;
        };
        if (text == null) return null;
        if (!Set.of("BUY", "CONVERT", "IV").contains(action)) kind = "ADMIN";
        return new Asked(kind, text, "shop_state67", System.currentTimeMillis());
    }

    private static Asked bank(ServerPlayer player, JsonObject r) {
        String action = string(r, "action");
        if (!Set.of("SET", "ADD", "REMOVE", "LEADERBOARD").contains(action)) return null;
        if (action.equals("LEADERBOARD")) return admin("Change ranking settings", "bank_reply52");
        String target = string(r, "target"), reason = string(r, "reason");
        try {
            var online = player.server.getPlayerList().getPlayer(UUID.fromString(target));
            if (online != null) target = ActivityLog.name(online);
        } catch (IllegalArgumentException notAnId) {
            // Shown as it was sent; the server refuses it.
        }
        String verb = switch (action) { case "SET" -> "Set balance to "; case "ADD" -> "Add "; default -> "Remove "; };
        return admin(verb + string(r, "amount") + " " + string(r, "currency") + " for " + target + (reason.isBlank() ? "" : " (" + reason + ")"), "bank_reply52");
    }

    private static Asked quest(String action) {
        if (action == null) return null;
        if (action.equals("CLAIM_ALL")) return new Asked("REWARD", "Claim all finished quests", "quest_state67", System.currentTimeMillis());
        if (action.startsWith("CLAIM:")) return new Asked("REWARD", "Claim quest " + action.substring(6), "quest_state67", System.currentTimeMillis());
        if (action.startsWith("SAVE_EDITOR:")) return admin("Edit quests", "quest_state67");
        if (action.startsWith("RESET_ALL:")) return admin("Reset all quests", "quest_state67");
        return action.startsWith("RESET_CLAIMS:") ? admin("Reset quest claims", "quest_state67") : null;
    }

    private static Asked machine(JsonObject r) {
        String action = string(r, "action"), id = string(r, "id"), value = string(r, "value");
        // The settings and the log write their own lines, and test pulls cost nothing.
        if (action.isEmpty() || LOOKS.contains(action) || action.startsWith("SIM_") || action.startsWith("SETTINGS_") || action.startsWith("LOG_")) return null;
        if (action.equals("PLAY")) return new Asked("PULL", "Play a wish machine", "machine_view", System.currentTimeMillis());
        if (action.equals("COLLECT")) return new Asked("PULL", "Collect a wish machine prize", "machine_view", System.currentTimeMillis());
        if (action.startsWith("STARS_")) {
            String text = switch (action) {
                case "STARS_TOKEN" -> "Trade for a summon item";
                case "STARS_REVIVE" -> "Revive a companion";
                case "STARS_REFUND" -> "Refund a fallen companion";
                // Lighting and moving stars write their own lines.
                default -> null;
            };
            return text == null ? null : new Asked("REWARD", text, "machine_view", System.currentTimeMillis());
        }
        return admin(switch (action) {
            case "GACHA_PROFILE_SAVE" -> "Change gacha mode to " + value;
            case "BANNER_SETS_SAVE" -> "Choose default banners" + (value.equals("AUTO") ? ": automatic" : "");
            case "COLLECTION_SAVE" -> "Change card collection settings";
            case "BANNER_SETS_RESTORE" -> "Restore default banners: " + value;
            case "SCHEDULE_STOP" -> "Stop banner " + string(r, "query");
            case "SCHEDULE_APPLY" -> "Change the banner schedule";
            case "SCHEDULE_PRESET_SAVE" -> "Save schedule preset " + string(r, "query");
            case "SCHEDULE_PRESET_DELETE" -> "Delete schedule preset " + string(r, "query");
            case "BANNER_SAVE" -> "Change rates of banner " + id;
            case "BANNER_MODE" -> "Set banner " + id + " to " + BannerCheck.modeName(value);
            case "MANAGER_GLOBAL" -> "Switch all wish machines on or off";
            case "MANAGER_TOGGLE" -> "Switch a wish machine on or off";
            case "MANAGER_TP" -> "Teleport to a wish machine";
            default -> action.startsWith("EVENT_") ? "Event " + action.substring(6).toLowerCase(Locale.ROOT) + " " + (id.isEmpty() && r.get("event") instanceof JsonObject event ? string(event, "id") : id)
                    : "Wish machine: " + action.toLowerCase(Locale.ROOT).replace('_', ' ');
        }, "machine_view");
    }

    // ------------------------------------------------------------------ answers

    /** What the server said, or null when this packet is not the answer yet. */
    private static String result(CustomPacketPayload payload) {
        return switch (payload) {
            case BannerPoolS2C p -> {
                String[] parts = p.getData().split("\\|", 5);
                yield parts.length > 3 && parts[0].equals("@CBEDITOR") && parts[1].equals("RESULT") ? (parts[2].equals("OK") ? "" : "Failed: ") + parts[3] : null;
            }
            case ShopState67 p -> string(json(p.json()), "message");
            case BankReply52 p -> string(json(p.json()), "message");
            case LootReply55 p -> {
                var reply = json(p.json());
                yield string(reply, "busy").equals("true") ? null : string(reply, "message");
            }
            case QuestState67 p -> {
                String said = string(json(p.json()), "editorMessage");
                yield said.isBlank() ? null : said.charAt(0) + said.substring(1).toLowerCase(Locale.ROOT);
            }
            case DailyResultS2C p -> p.getSuccess() ? (p.getRewardText() + (p.getBonusText().isBlank() ? "" : " + " + p.getBonusText()) + " (day " + p.getStreak() + ")") : "Not ready yet";
            case MachineWire.Reply p -> string(json(p.json()), "message");
            default -> null;
        };
    }

    private static JsonObject json(String text) {
        try {
            return text != null && text.length() <= 1_048_576 && JsonParser.parseString(text) instanceof JsonObject object ? object : new JsonObject();
        } catch (JsonParseException broken) {
            return new JsonObject();
        }
    }

    private static String string(JsonObject object, String name) {
        return object.get(name) instanceof JsonPrimitive value ? value.getAsString() : "";
    }
}
