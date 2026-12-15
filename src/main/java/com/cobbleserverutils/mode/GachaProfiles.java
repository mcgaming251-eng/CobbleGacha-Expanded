package com.cobbleserverutils.mode;

import com.cobbleserverutils.ServerUtils;
import com.cobbleserverutils.banner.BannerTestRuntime;
import com.cobbleserverutils.banner.BannerPoolServerNet;
import com.cobbleserverutils.economy.WishTypes27;
import com.cobbleserverutils.machine.MachineWire;
import net.minecraft.server.level.ServerPlayer;
import com.cobbleserverutils.economy.NetworkFiles;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.List;
import java.util.Properties;
import java.util.Locale;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;

public final class GachaProfiles {
    public enum Mode { ITEM, COBBLEMON, WAIFU, MIXED }

    private static final Path SETTINGS = Path.of("config", "cobblegacha", "mode.txt");
    private static Mode selected;

    private GachaProfiles() {}

    public static synchronized Mode current() {
        if (selected == null) {
            if (!Files.exists(SETTINGS)) return ServerUtils.hasCobblemon() ? Mode.COBBLEMON : Mode.ITEM;
            try {
                selected = Mode.valueOf(Files.readString(SETTINGS, StandardCharsets.UTF_8).strip());
            } catch (IOException | IllegalArgumentException e) {
                throw new IllegalStateException("Cannot read CobbleGacha mode from " + SETTINGS, e);
            }
        }
        return selected;
    }

    public static boolean usesPokemon() {
        return (current() == Mode.COBBLEMON || current() == Mode.MIXED) && ServerUtils.hasCobblemon();
    }

    public static boolean usesCompanions() {
        return current() == Mode.WAIFU || current() == Mode.MIXED;
    }

    public static String animation(String requested) {
        // The Astral Loom shows any reward type, so every mode may use it.
        if ("ASTRAL".equals(requested)) return requested;
        return switch (current()) {
            case COBBLEMON -> usesPokemon() && "COSMIC".equals(requested) ? "COSMIC" : "PACK";
            case ITEM -> "FORGE".equals(requested) ? "FORGE" : "PACK";
            case WAIFU -> "CONSTELLATION".equals(requested) ? "CONSTELLATION" : "PACK";
            case MIXED -> ("COSMIC".equals(requested) && usesPokemon()) || "FORGE".equals(requested)
                    || "CONSTELLATION".equals(requested) ? requested : "PACK";
        };
    }

    public static boolean usesBanner(Properties properties, String bannerId) {
        String key = "banner." + bannerId + ".";
        String required = properties.getProperty(key + "mode", "");
        if (!required.isBlank() && !required.equalsIgnoreCase(current().name())
                && !(current() == Mode.MIXED && (required.equalsIgnoreCase("ITEM")
                        || required.equalsIgnoreCase("COBBLEMON") || required.equalsIgnoreCase("WAIFU")))) return false;
        if (usesPokemon()) return true;
        if (!Boolean.parseBoolean(properties.getProperty(key + "customPools", "false"))) return false;
        for (String tier : List.of("common", "rare", "epic", "ultra", "legendary")) {
            if (!properties.getProperty(key + "items." + tier, "").isBlank()) return true;
        }
        return false;
    }

    public static boolean configured() {
        return Files.isRegularFile(SETTINGS);
    }

    public static List<ResourceLocation> companionRewards() {
        return BuiltInRegistries.ITEM.keySet().stream()
                .filter(id -> switch (id.getNamespace()) {
                    case "gachawaifus", "touhou_little_maid", "waifucraft" -> CompanionRewards.kind(
                            new net.minecraft.world.item.ItemStack(BuiltInRegistries.ITEM.get(id))) != null;
                    default -> false;
                }).sorted().toList();
    }

    public static synchronized void select(Mode mode) throws IOException {
        if ((mode == Mode.COBBLEMON || mode == Mode.MIXED) && !ServerUtils.hasCobblemon()) {
            throw new IllegalArgumentException("Install Cobblemon on the server to select Cobblemon Gacha.");
        }
        if ((mode == Mode.WAIFU || mode == Mode.MIXED) && companionRewards().isEmpty()) {
            throw new IllegalArgumentException("Install a supported companion mod to select Waifu Gacha.");
        }

        if (mode == Mode.MIXED) {
            ensureStarter(Mode.ITEM);
            ensureStarter(Mode.WAIFU);
        } else if (mode != Mode.COBBLEMON) ensureStarter(mode);
        Files.createDirectories(SETTINGS.getParent());
        Path pending = Files.createTempFile(SETTINGS.getParent(), "mode-", ".tmp");
        try {
            Files.writeString(pending, mode.name() + "\n", StandardCharsets.UTF_8);
            NetworkFiles.move(pending, SETTINGS, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
            selected = mode;
        } finally {
            Files.deleteIfExists(pending);
        }
        BannerTestRuntime.reload();
    }

    private static void ensureStarter(Mode mode) throws IOException {
        BannerTestRuntime.allBanners();
        Path config = SETTINGS.resolveSibling("cobbleserverutils-banners.properties");
        var properties = new Properties();
        try (var reader = Files.newBufferedReader(config)) {
            properties.load(reader);
        }
        String order = properties.getProperty("banner.order", "");
        List<String> ids = new ArrayList<>(List.of(order.split("\\s*,\\s*")));
        String id = mode == Mode.WAIFU ? "companion_collection" : "supply_collection";
        if (ids.contains(id) || (mode == Mode.ITEM && ids.contains("miners_cache"))) return;
        ids.removeIf(String::isBlank);
        ids.add(id);
        String key = "banner." + id + ".";
        List<String> lines = new ArrayList<>(Files.readAllLines(config));
        lines.removeIf(line -> line.stripLeading().startsWith("banner.order="));
        lines.add("banner.order=" + String.join(",", ids));
        lines.add(key + "name=" + (mode == Mode.WAIFU ? "Companion Collection" : "Supply Collection"));
        lines.add(key + "permanent=true");
        lines.add(key + "mode=" + mode.name());
        lines.add(key + "customPools=true");
        lines.add(key + "texture=cobbleserverutils:textures/gui/banner_standard.png");
        lines.add(key + "animation=PACK");
        lines.add(key + "items.common=minecraft:bread,minecraft:iron_ingot");
        lines.add(key + "items.rare=minecraft:gold_ingot,minecraft:emerald");
        lines.add(key + "items.epic=minecraft:diamond,minecraft:golden_apple");
        lines.add(key + "items.ultra=minecraft:amethyst_block");
        String legendary = mode == Mode.WAIFU
            ? String.join(",", companionRewards().stream().map(ResourceLocation::toString).toList())
            : "minecraft:netherite_scrap";
        lines.add(key + "items.legendary=" + legendary);
        Path pending = Files.createTempFile(config.getParent(), "mode-banner-", ".tmp");
        try {
            Files.write(pending, lines, StandardCharsets.UTF_8);
            NetworkFiles.move(pending, config, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
        } finally {
            Files.deleteIfExists(pending);
        }
    }

    public static boolean handle(ServerPlayer player, MachineWire.Request request) {
        if (!"GACHA_PROFILE_OPEN".equals(request.action) && !"GACHA_PROFILE_SAVE".equals(request.action)) return false;
        if (!player.hasPermissions(2)) return true;
        var view = new MachineWire.View();
        view.section = "GACHA_PROFILE";
        view.firstSetup = !configured();
        view.mode = current().name();
        view.options.add(Mode.ITEM.name());
        if (ServerUtils.hasCobblemon()) view.options.add(Mode.COBBLEMON.name());
        if (!companionRewards().isEmpty()) view.options.add(Mode.WAIFU.name());
        if (view.options.contains(Mode.COBBLEMON.name()) && view.options.contains(Mode.WAIFU.name())) view.options.add(Mode.MIXED.name());
        view.mods = CompatibleMods.detected();
        if ("GACHA_PROFILE_SAVE".equals(request.action)) {
            try {
                select(parse(request.value));
                view.mode = current().name();
                view.message = "Gacha mode saved.";
                for (ServerPlayer member : player.server.getPlayerList().getPlayers()) {
                    WishTypes27.sync(member);
                    BannerPoolServerNet.send(member);
                }
            } catch (IllegalArgumentException | IOException error) {
                view.message = error.getMessage();
            }
        }
        MachineWire.reply.accept(player, view);
        return true;
    }

    public static Mode parse(String input) {
        if (input == null || input.isBlank()) throw new IllegalArgumentException("Choose a gacha mode.");
        return Mode.valueOf(input.strip().toUpperCase(Locale.ROOT));
    }
}

