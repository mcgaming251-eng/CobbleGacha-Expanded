package com.cobbleserverutils.machine.client;

import com.cobbleserverutils.machine.MachineWire;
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
                          String description, String reveals, String requirement) {}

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

    @Override protected void layout() {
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

        int left = 323, top = 114, width = 595;
        graphics.fillGradient(left, top, left + width, top + 265, 0xe22b4356, 0xf00d1d2e);
        graphics.renderOutline(left, top, width, 265, 0xff456779);
        graphics.fill(left, top, left + width, top + 2, selected.accent);
        graphics.fill(left + 25, top + 25, left + 85, top + 85, 0xff112332);
        graphics.renderOutline(left + 25, top + 25, 60, 60, selected.accent);
        var sprite = net.minecraft.resources.ResourceLocation.fromNamespaceAndPath("cobbleserverutils",
            "textures/gui/gacha_modes/" + selected.id.toLowerCase(java.util.Locale.ROOT) + "_gacha.png");
        if (minecraft.getResourceManager().getResource(sprite).isPresent()) {
            // 32 x 32 pixel sprite from art/gacha-mode-icons, drawn 1:1 so it stays crisp at any GUI scale.
            graphics.blit(sprite, left + 39, top + 39, 0, 0f, 0f, 32, 32, 32, 32);
        } else {
            var pose = graphics.pose();
            pose.pushPose();
            try {
                pose.translate(left + 37, top + 37, 0);
                pose.scale(2.25f, 2.25f, 1);
                graphics.renderItem(new ItemStack(selected.icon), 0, 0);
                graphics.flush();
            } finally {
                pose.popPose();
            }
        }
        text(graphics, selected.name, left + 109, top + 43, 0xffffe9bb, 450);
        var description = font.split(Component.literal(selected.description), width - 52);
        int y = top + 112;
        for (var line : description) {
            graphics.drawString(font, line, left + 26, y, 0xffc5d5de, false);
            y += 14;
        }
        text(graphics, "Pull animations", left + 26, top + 169, 0xff9cb8c9, width - 52);
        text(graphics, selected.reveals, left + 26, top + 188, selected.accent, width - 52);
        text(graphics, "Every mode includes Wish Exchange, quests and banner scheduling.", 42, 416, 0xffa9becb, 876);
    }
}

