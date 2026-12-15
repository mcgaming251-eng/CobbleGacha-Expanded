package com.cobbleserverutils.machine;

import com.cobbleserverutils.banner.BannerTestRuntime;
import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.StringArgumentType;
import java.io.Reader;
import java.io.Writer;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.*;
import net.minecraft.ChatFormatting;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;

/**
 * "Remind me when live" for upcoming banners. A player's reminders are kept per UUID; once a
 * reminded banner is live and the player is online, they get a chat message and the reminder ends.
 * Offline players are told the next time they are online while the banner is still live.
 */
public final class BannerReminders {
    private static final Path FILE = com.cobbleserverutils.ConfigFiles56.relocate(Path.of("config", "cobbleserverutils-banner-reminders.properties"));
    private static final Map<UUID, Set<String>> REMINDERS = new HashMap<>();
    private static boolean loaded;
    private static long nextCheck;

    private BannerReminders() {}

    public static void register(CommandDispatcher<CommandSourceStack> dispatcher) {
        dispatcher.register(Commands.literal("gacharemind")
            .then(Commands.literal("all").executes(c -> all(c.getSource())))
            .then(Commands.literal("toggle").then(Commands.argument("banner", StringArgumentType.greedyString())
                .executes(c -> toggle(c.getSource(), StringArgumentType.getString(c, "banner").trim())))));
    }

    private static int toggle(CommandSourceStack source, String id) {
        ServerPlayer player = source.getPlayer();
        if (player == null) return 0;
        var banner = upcoming().get(id.toLowerCase(Locale.ROOT));
        if (banner == null) {
            source.sendFailure(Component.literal("That banner is not scheduled any more."));
            return 0;
        }
        boolean on;
        synchronized (REMINDERS) {
            load();
            Set<String> set = REMINDERS.computeIfAbsent(player.getUUID(), k -> new LinkedHashSet<>());
            on = set.add(banner.id.toLowerCase(Locale.ROOT));
            if (!on) set.remove(banner.id.toLowerCase(Locale.ROOT));
            if (set.isEmpty()) REMINDERS.remove(player.getUUID());
            save();
        }
        source.sendSuccess(() -> prefix().append(Component.literal(on
            ? "We'll tell you when " + banner.name + " goes live."
            : "Reminder for " + banner.name + " removed.").withStyle(ChatFormatting.GRAY)), false);
        return 1;
    }

    private static int all(CommandSourceStack source) {
        ServerPlayer player = source.getPlayer();
        if (player == null) return 0;
        var list = upcoming();
        synchronized (REMINDERS) {
            load();
            Set<String> set = REMINDERS.computeIfAbsent(player.getUUID(), k -> new LinkedHashSet<>());
            set.addAll(list.keySet());
            if (set.isEmpty()) REMINDERS.remove(player.getUUID());
            save();
        }
        int count = list.size();
        source.sendSuccess(() -> prefix().append(Component.literal(count == 0
            ? "No banners are scheduled right now."
            : "We'll tell you when each of the " + count + " upcoming banners goes live.").withStyle(ChatFormatting.GRAY)), false);
        return 1;
    }

    /** Called every server tick; checks every five seconds. */
    public static void tick(MinecraftServer server) {
        long now = System.currentTimeMillis();
        if (now < nextCheck) return;
        nextCheck = now + 5000;
        try {
            Map<String, BannerTestRuntime.BannerDef> live = new HashMap<>();
            boolean any;
            synchronized (REMINDERS) { load(); any = !REMINDERS.isEmpty(); }
            if (!any) return;
            for (var banner : BannerTestRuntime.visibleBanners()) live.put(banner.id.toLowerCase(Locale.ROOT), banner);
            boolean changed = false;
            for (ServerPlayer player : server.getPlayerList().getPlayers()) {
                List<BannerTestRuntime.BannerDef> due = new ArrayList<>();
                synchronized (REMINDERS) {
                    Set<String> set = REMINDERS.get(player.getUUID());
                    if (set == null) continue;
                    for (Iterator<String> it = set.iterator(); it.hasNext(); ) {
                        var banner = live.get(it.next());
                        if (banner != null) { due.add(banner); it.remove(); changed = true; }
                    }
                    if (set.isEmpty()) REMINDERS.remove(player.getUUID());
                }
                for (var banner : due) {
                    player.sendSystemMessage(prefix()
                        .append(Component.literal(banner.name).withStyle(s -> s.withColor(banner.accent & 0xffffff).withBold(true)))
                        .append(Component.literal(" is now live! Open the Wish Center to pull.").withStyle(ChatFormatting.WHITE)));
                    player.playNotifySound(net.minecraft.sounds.SoundEvents.PLAYER_LEVELUP, net.minecraft.sounds.SoundSource.PLAYERS, .6f, 1.3f);
                }
            }
            if (changed) synchronized (REMINDERS) { save(); }
        } catch (Exception | LinkageError e) {
            nextCheck = now + 60000;
            System.err.println("[CobbleGacha] Banner reminders skipped: " + e);
        }
    }

    private static Map<String, BannerTestRuntime.BannerDef> upcoming() {
        Map<String, BannerTestRuntime.BannerDef> out = new LinkedHashMap<>();
        Set<String> live = new HashSet<>();
        for (var banner : BannerTestRuntime.visibleBanners()) live.add(banner.id.toLowerCase(Locale.ROOT));
        for (var next : BannerTestRuntime.upcomingBanners()) {
            String id = next.banner.id.toLowerCase(Locale.ROOT);
            if (!live.contains(id)) out.putIfAbsent(id, next.banner);
        }
        return out;
    }

    private static net.minecraft.network.chat.MutableComponent prefix() {
        return Component.literal("[Wish Center] ").withStyle(ChatFormatting.GOLD);
    }

    private static void load() {
        if (loaded) return;
        loaded = true;
        try {
            if (!Files.exists(FILE)) return;
            Properties p = new Properties();
            try (Reader r = Files.newBufferedReader(FILE)) { p.load(r); }
            for (String key : p.stringPropertyNames()) {
                try {
                    Set<String> set = new LinkedHashSet<>();
                    for (String id : p.getProperty(key, "").split(",")) if (!id.isBlank()) set.add(id.trim().toLowerCase(Locale.ROOT));
                    if (!set.isEmpty()) REMINDERS.put(UUID.fromString(key), set);
                } catch (IllegalArgumentException ignored) {}
            }
        } catch (Exception e) {
            System.err.println("[CobbleGacha] Could not read banner reminders: " + e);
        }
    }

    private static void save() {
        try {
            Properties p = new Properties();
            REMINDERS.forEach((id, set) -> p.setProperty(id.toString(), String.join(",", set)));
            Files.createDirectories(FILE.getParent());
            Path tmp = FILE.resolveSibling(FILE.getFileName() + ".tmp");
            try (Writer w = Files.newBufferedWriter(tmp)) { p.store(w, "CobbleGacha banner reminders (player UUID = banner ids)"); }
            Files.move(tmp, FILE, java.nio.file.StandardCopyOption.REPLACE_EXISTING, java.nio.file.StandardCopyOption.ATOMIC_MOVE);
        } catch (Exception e) {
            System.err.println("[CobbleGacha] Could not save banner reminders: " + e);
        }
    }
}
