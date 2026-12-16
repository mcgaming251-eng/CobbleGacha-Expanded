package com.cobbleserverutils.machine.client;

import com.cobbleserverutils.client.NeonSkin;
import com.cobbleserverutils.machine.MachineWire;
import com.cobbleserverutils.mode.CompatibleMods;
import java.util.List;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

public final class GachaProfileScreen extends AdminScreenBase {
    private static final List<Option> MODES = List.of(
        new Option("ITEM", "Item Gacha", Items.AMETHYST_SHARD, 0xffe4aa67,
            "Build banners with loot from Minecraft and your installed mods.",
            "Card Opening and Wish Forge", ""),
        new Option("COBBLEMON", "Cobblemon Gacha", Items.COMPASS, 0xff86d4c5,
            "Mix Pokémon and item rewards, then feature Pokémon with rate boosts.",
            "Card Opening and Cosmic Capture", "Requires Cobblemon on the server"),
        new Option("WAIFU", "Waifu Gacha", Items.NETHER_STAR, 0xffc9a3ee,
            "Build companion banners with summon rewards from your installed providers.",
            "Card Opening and Companion Constellation", "Requires a supported companion mod"),
        new Option("MIXED", "Mixed Gacha", Items.ENDER_EYE, 0xffebd392,
            "Use items, Pokémon, and companions together. A banner can include any combination of rewards.",
            "All four pull animations", "Requires Cobblemon and a companion mod")
    );

    private record Option(String id, String name, Item icon, int accent,
                          String description, String reveals, String requirement) {
        NeonSkin.Tone tone() {
            return switch (id) {
                case "ITEM" -> NeonSkin.Tone.GOLD;
                case "COBBLEMON" -> NeonSkin.Tone.ICE;
                case "WAIFU" -> NeonSkin.Tone.VIOLET;
                default -> NeonSkin.Tone.MINT;
            };
        }
    }

    private final boolean firstSetup;
    private MachineWire.View profile;
    private Option selected;

    GachaProfileScreen(Screen parent, MachineWire.View initial) {
        super(initial.firstSetup ? "Set up CobbleGacha" : "Gacha setup", parent);
        profile = initial;
        firstSetup = initial.firstSetup;
        selectCurrent();
    }

    public static void open() {
        var request = new MachineWire.Request();
        request.action = "GACHA_PROFILE_OPEN";
        MachineScreen.sender.accept(request);
    }

    private void selectCurrent() {
        selected = MODES.stream()
                .filter(mode -> mode.id.equals(profile.mode) && profile.options.contains(mode.id))
                .findFirst().orElse(MODES.getFirst());
    }

    void update(MachineWire.View view) {
        profile = view;
        message = view.message;
        waiting = false;
        if ("Gacha mode saved.".equals(message)) {
            selectCurrent();
            if (firstSetup) {
                onClose();
                return;
            }
        } else if (!profile.options.contains(selected.id)) {
            selectCurrent();
        }
        init();
    }

    private static final int LEFT = 323, TOP = 114, WIDTH = 595, HEIGHT = 346, ICON = 30, STEP = 35, PER_ROW = 15, CHIP_W = 177;

    private boolean shows(boolean companion) {
        return selected.id.equals("MIXED") || selected.id.equals(companion ? "WAIFU" : "COBBLEMON");
    }
    private List<CompatibleMods.Info> supported() { return CompatibleMods.ALL.stream().filter(mod -> shows(mod.companion())).toList(); }
    private List<MachineWire.Mod> detected() { return profile.mods.stream().filter(mod -> shows(mod.companion)).toList(); }
    private boolean installed(String id) { return profile.mods.stream().anyMatch(mod -> mod.id.equals(id)); }
    /** Where the detected list starts, under one or two rows of logos. */
    private int detectedTop() { return TOP + 130 + (supported().size() + PER_ROW - 1) / PER_ROW * STEP; }
    private int chipRows() { return (TOP + HEIGHT - 8 - detectedTop() - 26) / 26; }

    private void logo(GuiGraphics graphics, String id, String name, int x, int y, int size) {
        var texture = net.minecraft.resources.ResourceLocation.fromNamespaceAndPath("cobblegacha_astral", "textures/mods/" + id + ".png");
        // Evo Waifu Companions brings its own logo along.
        if (id.equals(com.cobbleserverutils.mode.CompanionRewards.EVO)) texture = net.minecraft.resources.ResourceLocation.fromNamespaceAndPath(id, "textures/item/evowaifu_logo.png");
        if (minecraft.getResourceManager().getResource(texture).isPresent()) {
            NeonSkin.picture(graphics, texture, x, y, size);
            return;
        }
        NeonSkin.well(graphics, x, y, size, size, "idle");
        String letter = name.isEmpty() ? "?" : name.substring(0, 1);
        graphics.drawString(font, letter, x + (size - font.width(letter)) / 2 + 1, y + (size - 7) / 2, NeonSkin.BODY, false);
    }

    private void helpForMods() {
        if (selected.id.equals("ITEM")) return;
        var supported = supported();
        for (int i = 0; i < supported.size(); i++) {
            var mod = supported.get(i);
            help.add(LEFT + 26 + i % PER_ROW * STEP, TOP + 124 + i / PER_ROW * STEP, ICON, ICON, mod.name(),
                    mod.adds() + (installed(mod.id()) ? " Installed on this server." : " Not installed on this server."));
        }
        var detected = detected();
        int places = chipRows() * 3;
        if (detected.size() > places) {
            var rest = detected.subList(places - 1, detected.size());
            int last = places - 1;
            help.add(LEFT + 26 + last % 3 * (CHIP_W + 6), detectedTop() + 26 + last / 3 * 26, CHIP_W, 23, "Also detected",
                    String.join(", ", rest.stream().map(mod -> mod.name).toList()));
        }
    }

    private void drawMods(GuiGraphics graphics) {
        var supported = supported();
        NeonSkin.heading(graphics, "Supported mods", LEFT + 26, TOP + 108);
        for (int i = 0; i < supported.size(); i++) {
            var mod = supported.get(i);
            int x = LEFT + 26 + i % PER_ROW * STEP, y = TOP + 124 + i / PER_ROW * STEP;
            logo(graphics, mod.id(), mod.name(), x, y, ICON);
            if (!installed(mod.id())) graphics.fill(x, y, x + ICON, y + ICON, 0xb00a162b);
        }
        int top = detectedTop(), places = chipRows() * 3;
        NeonSkin.rule(graphics, LEFT + 26, top, WIDTH - 52);
        NeonSkin.heading(graphics, "Detected compatible mods:", LEFT + 26, top + 10);
        var detected = detected();
        if (detected.isEmpty()) text(graphics, "None found on this server yet.", LEFT + 26, top + 30, NeonSkin.LABEL, WIDTH - 52);
        for (int i = 0; i < Math.min(detected.size(), places); i++) {
            int x = LEFT + 26 + i % 3 * (CHIP_W + 6), y = top + 26 + i / 3 * 26;
            NeonSkin.row(graphics, x, y, CHIP_W, 23, NeonSkin.Tone.MINT, false);
            if (i == places - 1 && detected.size() > places) {
                graphics.drawString(font, "+" + (detected.size() - i) + " more", x + 28, y + 8, NeonSkin.LABEL, false);
                continue;
            }
            var mod = detected.get(i);
            logo(graphics, mod.id, mod.name, x + 6, y + 3, 17);
            graphics.drawString(font, NeonSkin.fit(font, mod.name, CHIP_W - 36), x + 28, y + 8, NeonSkin.BODY, false);
        }
    }

    @Override protected void layout() {
        helpForMods();
        for (int index = 0; index < MODES.size(); index++) {
            Option mode = MODES.get(index);
            boolean available = profile.options.contains(mode.id);
            var control = button(42, 119 + index * 65, 252,
                    (mode.equals(selected) ? "> " : "") + mode.name,
                    available ? mode.description : mode.requirement,
                    () -> {
                        selected = mode;
                        init();
                    });
            control.active = available;
        }
        button(649, 482, 123, firstSetup ? "Set up later" : "Back", this::onClose);
        button(786, 482, 132, firstSetup ? "Save and start" : "Save mode", () -> {
            var request = new MachineWire.Request();
            request.action = "GACHA_PROFILE_SAVE";
            request.value = selected.id;
            waiting = true;
            sent = System.currentTimeMillis();
            MachineScreen.sender.accept(request);
        });
    }

    @Override protected void draw(GuiGraphics graphics) {
        text(graphics, "Choose the rewards players can pull from your banners.", 42, 82, 0xffb4c9dc, 850);
        for (int index = 0; index < MODES.size(); index++) {
            Option mode = MODES.get(index);
            int y = 119 + index * 65;
            boolean available = profile.options.contains(mode.id);
            String note = available ? (mode.id.equals(profile.mode) && !firstSetup ? "Current server mode" : "") : mode.requirement;
            if (!note.isEmpty()) text(graphics, note, 51, y + 31, available ? mode.accent : 0xffd9ad96, 242);
        }

        NeonSkin.card(graphics, LEFT, TOP, WIDTH, HEIGHT, selected.tone());
        NeonSkin.well(graphics, LEFT + 26, TOP + 18, 52, 52, "idle");
        var sprite = net.minecraft.resources.ResourceLocation.fromNamespaceAndPath("cobbleserverutils",
            "textures/gui/gacha_modes/" + selected.id.toLowerCase(java.util.Locale.ROOT) + "_gacha.png");
        if (minecraft.getResourceManager().getResource(sprite).isPresent()) {
            // 32 x 32 pixel sprite from art/gacha-mode-icons, drawn 1:1 so it stays crisp at any GUI scale.
            graphics.blit(sprite, LEFT + 36, TOP + 28, 0, 0f, 0f, 32, 32, 32, 32);
        } else {
            graphics.renderItem(new ItemStack(selected.icon), LEFT + 44, TOP + 36);
        }
        NeonSkin.bigHeading(graphics, selected.name, LEFT + 94, TOP + 22, 1.6f);
        int y = TOP + 45;
        for (var line : font.split(Component.literal(selected.description), WIDTH - 120)) {
            graphics.drawString(font, line, LEFT + 94, y, NeonSkin.BODY, false);
            y += 12;
        }
        String animations = "Pull animations:";
        text(graphics, animations, LEFT + 26, TOP + 82, 0xffeddaa3, WIDTH - 52);
        text(graphics, selected.reveals, LEFT + 34 + font.width(animations), TOP + 82, selected.accent, WIDTH - 60 - font.width(animations));
        NeonSkin.rule(graphics, LEFT + 26, TOP + 98, WIDTH - 52);
        if (selected.id.equals("ITEM")) {
            NeonSkin.heading(graphics, "Supported mods", LEFT + 26, TOP + 108);
            text(graphics, "Items and blocks from every mod on your server can be used as rewards.", LEFT + 26, TOP + 128, NeonSkin.LABEL, WIDTH - 52);
        } else {
            drawMods(graphics);
        }
        y = 392;
        for (var line : font.split(Component.literal("Every mode includes Wish Exchange, quests and banner scheduling."), 250)) {
            graphics.drawString(font, line, 42, y, NeonSkin.LABEL, false);
            y += 13;
        }
    }
}

