package com.cobbleserverutils.machine.client;

import com.cobbleserverutils.client.NeonSkin;
import java.util.HashMap;
import java.util.Map;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;

/** Server administration hub: an even 5 x 2 grid of tool tiles, each fully clickable. */
public final class AdminHubScreen extends AdminScreenBase {
    private static final int COLUMNS = 5, TILE_W = 172, TILE_H = 184, GAP = 12, LEFT = 26, TOP = 78;
    /** Icons live at textures/gui/admin_hub/<key>.png; a missing one leaves its slot empty instead of drawing a missing texture. */
    private static final Map<String, Boolean> ICON_PRESENT = new HashMap<>();

    private record Tool(String key, String group, String name, String description, NeonSkin.Tone tone, Runnable open) {}

    public AdminHubScreen(Screen parent) { super("Server administration", parent); }

    public static void open() { var mc = Minecraft.getInstance(); mc.setScreen(new AdminHubScreen(mc.screen)); }

    @Override protected String subtitle() { return "Choose a tool. Each one checks your permissions when it opens."; }

    @Override protected void layout() {
        Tool[] tools = {
            new Tool("banner_editor", "Banners", "Banner editor", "Make banners and change their rewards, rates and look.", NeonSkin.Tone.VIOLET, () -> {
                onClose();
                com.cobbleserverutils.banner.BannerEditorHooks.acceptControl("@CBEDITOR|OPEN");
            }),
            new Tool("default_banners", "Banners", "Default banners", "Choose which of the mod's own banner sets this server uses.", NeonSkin.Tone.MINT, BannerSetsScreen::open),
            new Tool("banner_schedule", "Banners", "Banner schedule", "Arrange banners on a timeline and save rotation presets.", NeonSkin.Tone.GOLD, ScheduleScreen::open),
            new Tool("server_events", "Events", "Server events", "Apply temporary settings for an event, then restore them after.", NeonSkin.Tone.ICE, EventScreen::open),
            new Tool("test_banner_odds", "Testing", "Test banner odds", "Simulate pulls on saved banners. No wishes or rewards are used.", NeonSkin.Tone.VIOLET, SimulationScreen::open),
            new Tool("banks_and_rankings", "Economy", "Banks & rankings", "Review player wish balances and rankings. Changes need a reason.", NeonSkin.Tone.MINT, () -> com.cobbleserverutils.client.BankScreen52.open(true)),
            new Tool("machine_directory", "Machines", "Machine directory", "Find placed machines by owner or location, then pause or visit them.", NeonSkin.Tone.ICE, MachineScreen::openManager),
            new Tool("gacha_setup", "Setup", "Gacha setup", "Choose the reward mode: Item, Cobblemon, Waifu or Mixed.", NeonSkin.Tone.VIOLET, GachaProfileScreen::open),
            new Tool("server_settings", "Server", "Server settings", "Announcements, pull cooldown, spam limit, history and backups.", NeonSkin.Tone.MINT, ServerSettingsScreen::openSettings),
            new Tool("activity_log", "Records", "Activity log", "See who pulled, bought, claimed or changed what, and when.", NeonSkin.Tone.GOLD, ServerSettingsScreen::openLog),
        };
        for (int i = 0; i < tools.length; i++) {
            Tool tool = tools[i];
            int x = LEFT + (i % COLUMNS) * (TILE_W + GAP), y = TOP + (i / COLUMNS) * (TILE_H + GAP);
            addRenderableWidget(new Button(x, y, TILE_W, TILE_H, Component.literal(tool.name()), b -> { if (!waiting) tool.open().run(); }, s -> s.get()) {
                @Override protected void renderWidget(GuiGraphics g, int mx, int my, float dt) { tile(g, tool, getX(), getY(), isHovered()); }
            });
        }
        addRenderableWidget(new Button(824, 484, 110, 26, Component.literal("Back"), b -> onClose(), s -> s.get()) {
            @Override protected void renderWidget(GuiGraphics g, int mx, int my, float dt) {
                NeonSkin.button(g, getX(), getY(), getWidth(), getHeight(), "Back", true, isHovered());
            }
        });
    }

    @Override protected void draw(GuiGraphics g) {}

    private void tile(GuiGraphics g, Tool tool, int x, int y, boolean hover) {
        NeonSkin.card(g, x, y, TILE_W, TILE_H, tool.tone());
        NeonSkin.heading(g, tool.group(), x + 18, y + 14, tool.tone().color);

        // 24 x 24 pixel sprite (art/server-administration-icons), drawn centred in the slot.
        NeonSkin.well(g, x + 16, y + 31, 38, 38, "idle");
        ResourceLocation icon = ResourceLocation.fromNamespaceAndPath("cobbleserverutils", "textures/gui/admin_hub/" + tool.key() + ".png");
        if (ICON_PRESENT.computeIfAbsent(tool.key(), k -> minecraft.getResourceManager().getResource(icon).isPresent())) {
            com.mojang.blaze3d.systems.RenderSystem.enableBlend();
            g.blit(icon, x + 19, y + 34, 32, 32, 0f, 0f, 24, 24, 24, 24);
            com.mojang.blaze3d.systems.RenderSystem.disableBlend();
        } else {
            // An item stands in until the tool has its own sprite.
            var item = switch (tool.key()) {
                case "banner_editor" -> net.minecraft.world.item.Items.PAINTING;
                case "default_banners" -> net.minecraft.world.item.Items.BOOKSHELF;
                case "activity_log" -> net.minecraft.world.item.Items.WRITABLE_BOOK;
                default -> net.minecraft.world.item.Items.COMPARATOR;
            };
            g.pose().pushPose();
            g.pose().translate(x + 21, y + 36, 0);
            g.pose().scale(1.75f, 1.75f, 1);
            g.renderItem(new net.minecraft.world.item.ItemStack(item), 0, 0);
            g.pose().popPose();
        }

        NeonSkin.bigHeading(g, tool.name(), x + 62, y + 43, Math.min(1.4f, (TILE_W - 74) / (float) Math.max(1, NeonSkin.headingWidth(tool.name()))));
        NeonSkin.rule(g, x + 18, y + 82, TILE_W - 36);
        int line = 0;
        for (var row : font.split(Component.literal(tool.description()), TILE_W - 36)) {
            if (line == 3) break;
            g.drawString(font, row, x + 18, y + 93 + line++ * 13, NeonSkin.LABEL, false);
        }
        NeonSkin.button(g, x + 18, y + TILE_H - 40, TILE_W - 36, 24, "Open", tool.tone(), !waiting, hover);
    }
}
