package com.cobbleserverutils.machine;

import com.cobbleserverutils.banner.*;
import com.cobbleserverutils.economy.ModPermissions;
import net.minecraft.server.level.ServerPlayer;
import java.util.*;

/**
 * Looks a banner over and says in plain words what stops it from working and how to repair it. The editor supplies the
 * rewards, so changes that are not saved yet are checked too; the server supplies everything else.
 */
public final class BannerCheck {
    public enum Level { ERROR, WARNING, TIP }
    public record Finding(Level level, String title, String fix) {}
    /** A reward as it stands in the editor. Problem is empty when it can be given. */
    public record Reward(int tier, String name, boolean pokemon, boolean featured, String problem) {}
    public record Draft(String name, boolean fifty, List<Reward> rewards) {}

    /** What only the server knows about a banner. */
    public static final class Facts {
        public String id = "", name = "", mode = "DRAFT", fault = "";
        public boolean saved, permanent, custom = true, wrongMode, running, planned, automatic, ownWeights, pokemon = true;
        public int slots = 3, taken, fiftyTier = 4;
        public boolean[] enabled = {true, true, true, true, true};
        public double[] weights = {72.3, 20, 5, 1.8, .9};
        /** How many rewards the saved banner can really give in each rarity. */
        public int[] rewards = new int[5];
    }

    private BannerCheck() {}

    // ------------------------------------------------------------------ the check

    /** Without a draft the saved banner is judged, from the numbers the server sent. */
    public static List<Finding> run(Draft draft, Facts facts) {
        var found = new ArrayList<Finding>();
        if (facts.wrongMode) found.add(new Finding(Level.ERROR, "This banner belongs to another gacha mode, so players cannot use it.",
                "Its Pokemon or companions need another gacha mode. Change the mode in Setup, or make a banner with rewards for the mode you use now."));
        if (!facts.fault.isEmpty()) found.add(new Finding(Level.ERROR, "The rarity settings of this banner are damaged: " + facts.fault,
                "Open \"Rarity weights\", correct the values there and click Save changes."));
        rewards(draft, facts, found);
        if (!facts.wrongMode) tiers(draft, facts, found);
        availability(draft, facts, found);
        found.sort(Comparator.comparing(Finding::level));
        return found;
    }

    public static boolean broken(List<Finding> found) { return found.stream().anyMatch(f -> f.level == Level.ERROR); }

    private static void rewards(Draft draft, Facts facts, List<Finding> found) {
        if (draft == null) return;
        var lost = draft.rewards.stream().filter(r -> !r.problem.isEmpty()).toList();
        var species = lost.stream().filter(Reward::pokemon).toList();
        if (!species.isEmpty() && facts.pokemon) {
            String them = species.size() == 1 ? "it" : "them";
            found.add(new Finding(Level.ERROR, "The server does not know " + names(species) + ", which stops every pull.",
                    "Remove " + them + " with the X, or install the mod or data pack that adds " + them + "."));
        }
        var items = lost.stream().filter(r -> !r.pokemon).toList();
        if (!items.isEmpty()) found.add(new Finding(Level.WARNING, names(items) + " cannot be given and will be skipped.",
                "Its mod is missing or its item data is damaged. Remove it with the X, or install that mod on the server."));
    }

    private static void tiers(Draft draft, Facts facts, List<Finding> found) {
        int[] count = new int[5], listed = new int[5];
        boolean[] featured = new boolean[5];
        if (draft == null) count = facts.rewards.clone();
        else for (var reward : draft.rewards) {
            if (reward.pokemon && !facts.pokemon) continue;
            listed[reward.tier]++;
            if (!reward.problem.isEmpty()) continue;
            count[reward.tier]++;
            featured[reward.tier] |= reward.featured;
        }
        var empty = new ArrayList<Integer>();
        for (int i = 0; i < 5; i++) if (facts.enabled[i] && count[i] == 0) empty.add(i);
        boolean any = Arrays.stream(count).sum() > 0;
        String disable = (facts.saved ? "open" : "save the banner first, then open") + " \"Rarity weights\" and set it to Disabled";
        if (facts.saved && !facts.custom) {
            if (draft != null && !empty.isEmpty()) found.add(new Finding(Level.WARNING, "This banner still uses the server's built-in rewards. Saving it here replaces them.",
                    "It works as it is. Before you press Save banner, add rewards for " + join(empty.stream().map(BannerCheck::name).toList()) + ", because only the rewards listed here will count."));
        } else if (!any) found.add(new Finding(Level.ERROR, "This banner has no rewards, so nobody can pull on it.",
                "Add rewards on the right side of the editor. Every rarity that is Available needs at least one."));
        else for (int tier : empty) found.add(new Finding(Level.ERROR, name(tier) + " has no " + (listed[tier] > 0 ? "working rewards" : "rewards") + ", which stops every pull on this banner.",
                "Add a reward and click its rarity until it says " + name(tier) + ". If you do not want " + name(tier) + " rewards, " + disable + "."));

        boolean chance = false;
        for (int i = 0; i < 5; i++) chance |= facts.enabled[i] && facts.weights[i] > 0;
        if (!chance) found.add(new Finding(Level.ERROR, "No rarity has a chance above zero.", "Open \"Rarity weights\", set at least one rarity to Available and give it a weight above 0."));
        for (int i = 0; i < 5; i++) {
            if (!facts.enabled[i] && count[i] > 0) found.add(new Finding(Level.WARNING, name(i) + " is Disabled, so its " + (count[i] == 1 ? "reward" : count[i] + " rewards") + " can never be won.",
                    "Open \"Rarity weights\" and set " + name(i) + " to Available, or move what it holds to another rarity."));
            if (chance && facts.enabled[i] && facts.ownWeights && facts.weights[i] == 0 && count[i] > 0) found.add(new Finding(Level.WARNING,
                    name(i) + " has a weight of 0, so " + (i >= 2 ? "only pity gives it." : "normal pulls never give it."),
                    "Open \"Rarity weights\" and give " + name(i) + " a weight above 0 if it should come up by chance."));
        }
        if (draft == null || !draft.fifty) return;
        int tier = facts.fiftyTier;
        if (!facts.enabled[tier]) found.add(new Finding(Level.WARNING, "50/50 is on, but it works on " + name(tier) + " rewards and " + name(tier) + " is Disabled.",
                "Turn 50/50 off, or set " + name(tier) + " to Available in \"Rarity weights\"."));
        else if (count[tier] > 0 && !featured[tier]) found.add(new Finding(Level.WARNING, "50/50 is on, but no " + name(tier) + " reward is marked Rate-up, so it does nothing.",
                "Click Normal next to a " + name(tier) + " reward to make it Rate-up, or turn 50/50 off."));
    }

    private static void availability(Draft draft, Facts facts, List<Finding> found) {
        if (draft != null && Set.of("", "NEW BANNER").contains(draft.name.trim().toUpperCase(Locale.ROOT)))
            found.add(new Finding(Level.TIP, "The banner still has its placeholder name.", "Click the name field at the top and type the name players should see."));
        if (facts.permanent) return;
        if (facts.mode.equals("DRAFT")) {
            found.add(new Finding(Level.WARNING, "This banner is a draft: players cannot see it and it cannot be started.",
                    "When it is ready, edit it, click the Draft button next to Check banner until it says Scheduled or Automatic, and save."));
            return;
        }
        if (facts.running) return;
        if (facts.mode.equals("AUTO") && !facts.automatic) found.add(new Finding(Level.WARNING, "This banner waits for automatic rotation, which is turned off on this server.",
                "Turn on automatic rotation in Banner schedule, or start the banner yourself with Start."));
        if (facts.mode.equals("MANUAL") && !facts.planned) found.add(new Finding(Level.TIP, "No start time is planned, so this banner waits until you start it.",
                "Press Start on its page, or open Banner schedule and place it on the board."));
        if (facts.taken >= facts.slots) found.add(new Finding(Level.WARNING, "All " + facts.slots + " banner places are taken by banners you started yourself.",
                "Stop one of them, or allow more banners at once in Banner schedule."));
    }

    public static String name(int tier) { String id = BannerTierRules.TIERS[tier]; return Character.toUpperCase(id.charAt(0)) + id.substring(1); }
    public static int tier(String id) { return Math.max(0, List.of(BannerTierRules.TIERS).indexOf(id.toLowerCase(Locale.ROOT))); }
    public static String modeName(String mode) { return switch (mode) { case "AUTO" -> "Automatic"; case "MANUAL" -> "Scheduled"; case "DRAFT" -> "Draft"; default -> "..."; }; }
    private static String names(List<Reward> rewards) {
        var names = new ArrayList<>(rewards.stream().map(Reward::name).limit(3).toList());
        if (rewards.size() > names.size()) names.add((rewards.size() - names.size()) + " more");
        return join(names);
    }
    private static String join(List<String> names) {
        return names.size() < 2 ? String.join("", names) : String.join(", ", names.subList(0, names.size() - 1)) + " and " + names.getLast();
    }

    // ------------------------------------------------------------------ on the server

    /** BANNER_STATUS asks for the facts; BANNER_MODE also changes who decides when the banner runs. */
    static boolean handle(ServerPlayer player, MachineWire.Request request) {
        if (!Set.of("BANNER_STATUS", "BANNER_MODE").contains(request.action)) return false;
        var view = new MachineWire.View();
        view.section = "BANNER_CHECK";
        view.session = request.query;
        try {
            if (!ModPermissions.has(player, "banners.view") && !ModPermissions.has(player, "banners.edit") && !ModPermissions.has(player, "banners.create"))
                throw new IllegalArgumentException("You do not have permission to check banners.");
            if (request.action.equals("BANNER_MODE")) {
                ModPermissions.require(player, "banners.rotation");
                BannerSchedule.mode(request.id, request.value);
                for (var member : player.server.getPlayerList().getPlayers()) try {
                    com.cobbleserverutils.economy.WishTypes27.sync(member);
                    BannerPoolServerNet.send(member);
                } catch (Exception ignored) {}
            }
            view.banner = facts(player, request.id);
        } catch (Exception error) {
            view.message = error.getMessage() == null ? "The server could not check this banner." : error.getMessage();
        }
        MachineWire.reply.accept(player, view);
        return true;
    }

    private static Facts facts(ServerPlayer player, String id) {
        var facts = new Facts();
        facts.pokemon = com.cobbleserverutils.mode.GachaProfiles.usesPokemon();
        facts.automatic = AutoSchedulerSettings.isEnabled();
        facts.slots = AutoSchedulerSettings.getActiveSlots();
        var banner = id == null || id.isBlank() ? null : BannerTestRuntime.byId(id);
        if (banner == null && id != null && !id.isBlank()) throw new IllegalArgumentException("This banner is not saved on the server any more.");
        synchronized (SchedulePolicy.lock()) {
            long now = System.currentTimeMillis();
            for (var active : SchedulePolicy.map("activeEnds").entrySet())
                if (active.getValue() > now && !(banner != null && active.getKey().equals(banner.id)) && !SchedulePolicy.auto().contains(active.getKey())) facts.taken++;
            if (banner == null) return facts;
            facts.running = banner.permanent || SchedulePolicy.map("activeEnds").getOrDefault(banner.id, 0L) > now;
            Long start = SchedulePolicy.map("scheduleStarts").get(banner.id);
            facts.planned = start != null && start > now && !start.equals(SchedulePolicy.map("scheduleConsumed").get(banner.id));
        }
        facts.saved = true;
        facts.id = banner.id;
        facts.name = banner.name;
        facts.permanent = banner.permanent;
        facts.mode = SchedulePolicy.mode(banner.id);
        facts.fiftyTier = switch (banner.fiftyFiftyTier.toLowerCase(Locale.ROOT)) {
            case "c", "common" -> 0;
            case "r", "rare", "raro" -> 1;
            case "e", "epic", "épico" -> 2;
            case "u", "ultra" -> 3;
            default -> 4;
        };
        var config = BannerTuning.properties();
        String prefix = "banner." + facts.id + ".";
        facts.wrongMode = !com.cobbleserverutils.mode.GachaProfiles.usesBanner(config, facts.id);
        facts.custom = Boolean.parseBoolean(config.getProperty(prefix + "customPools", "false"));
        try {
            var tuning = BannerTuning.live(facts.id);
            facts.enabled = tuning.enabled;
            facts.ownWeights = tuning.custom;
            facts.weights = tuning.custom ? tuning.weights : tuning.defaultWeights;
        } catch (RuntimeException damaged) {
            facts.fault = damaged.getMessage() == null ? "a value is not a number." : damaged.getMessage();
        }
        for (int i = 0; i < 5; i++) {
            String tier = BannerTierRules.TIERS[i];
            facts.rewards[i] = BannerCustomRewardHooks.available(player, com.cobbleserverutils.mode.ModeRules.items(config.getProperty(prefix + "items." + tier, ""))).size();
            if (facts.pokemon) for (String mon : config.getProperty(prefix + "pokemon." + tier, "").split(",")) if (!mon.isBlank()) facts.rewards[i]++;
        }
        return facts;
    }
}
