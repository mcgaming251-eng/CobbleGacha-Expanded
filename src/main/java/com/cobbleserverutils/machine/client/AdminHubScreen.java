package com.cobbleserverutils.machine.client;

import com.cobbleserverutils.client.ScheduleSkin;
import java.util.HashMap;
import java.util.Map;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;

/** Server administration hub: an even 3 x 2 grid of tool tiles, each fully clickable. */
public final class AdminHubScreen extends AdminScreenBase {
    private static final int TILE_W = 292, TILE_H = 177, GAP = 16, LEFT = 26, TOP = 78;
    private static final int TILE = 0xff0f2030, TILE_HOVER = 0xff132a3b, BORDER = 0xff22404f, RULE = 0xff213d4d;
    private static final int NAME = 0xfff2f4ee, BODY = 0xffa4c1d1, SLOT = 0xff0a1622;
    /** Icons live at textures/gui/admin_hub/<key>.png; a missing one leaves its slot empty instead of drawing a missing texture. */
    private static final Map<String, Boolean> ICON_PRESENT = new HashMap<>();

    private record Tool(String key, String group, String name, String description, int accent, Runnable open) {}

    public AdminHubScreen(Screen parent) { super("SERVER ADMINISTRATION", parent); }

    public static void open() { var mc = Minecraft.getInstance(); mc.setScreen(new AdminHubScreen(mc.screen)); }

    @Override protected String subtitle() { return "Choose a tool. Each one checks your permissions when it opens."; }

    @Override protected void layout() {
        Tool[] tools = {
            new Tool("banner_schedule", "BANNERS", "Banner schedule", "Arrange banners on a timeline and save rotation presets.", 0xffe2c886, ScheduleScreen::open),
            new Tool("server_events", "EVENTS", "Server events", "Apply temporary settings for an event, then restore them after.", 0xff85d6dd, EventScreen::open),
            new Tool("test_banner_odds", "TESTING", "Test banner odds", "Simulate pulls on saved banners. No wishes or rewards are used.", 0xffc3a3f2, SimulationScreen::open),
            new Tool("banks_and_rankings", "ECONOMY", "Banks & rankings", "Review player wish balances and rankings. Changes need a reason.", 0xff92dfb0, () -> com.cobbleserverutils.client.BankScreen52.open(true)),
            new Tool("machine_directory", "MACHINES", "Machine directory", "Find placed machines by owner or location, then pause or visit them.", 0xff8ab8f0, MachineScreen::openManager),
            new Tool("gacha_setup", "SETUP", "Gacha setup", "Choose the reward mode: Item, Cobblemon, Waifu or Mixed.", 0xffefa184, GachaProfileScreen::open),
        };
        for (int i = 0; i < tools.length; i++) {
            Tool tool = tools[i];
            int x = LEFT + (i % 3) * (TILE_W + GAP), y = TOP + (i / 3) * (TILE_H + GAP);
            addRenderableWidget(new Button(x, y, TILE_W, TILE_H, Component.literal(tool.name()), b -> { if (!waiting) tool.open().run(); }, s -> s.get()) {
                @Override protected void renderWidget(GuiGraphics g, int mx, int my, float dt) { tile(g, tool, getX(), getY(), isHovered()); }
            });
        }
        addRenderableWidget(new Button(824, 484, 110, 26, Component.literal("Back"), b -> onClose(), s -> s.get()) {
            @Override protected void renderWidget(GuiGraphics g, int mx, int my, float dt) {
                ScheduleSkin.button(g, getX(), getY(), getWidth(), getHeight(), "Back", ScheduleSkin.Tone.NORMAL, true, isHovered());
            }
        });
    }

    @Override protected void draw(GuiGraphics g) {}

    private void tile(GuiGraphics g, Tool tool, int x, int y, boolean hover) {
        int accent = tool.accent(), dim = blend(accent, 0xff0f2030, .45f);
        g.fill(x, y, x + TILE_W, y + TILE_H, hover ? TILE_HOVER : TILE);
        outline(g, x, y, TILE_W, TILE_H, hover ? accent : BORDER);
        g.fill(x, y, x + 3, y + TILE_H, hover ? accent : dim);
        text(g, tool.group(), x + 18, y + 15, accent, TILE_W - 36);

        // 24 x 24 pixel sprite (art/server-administration-icons), drawn centred in the slot.
        g.fill(x + 16, y + 31, x + 54, y + 69, SLOT);
        outline(g, x + 16, y + 31, 38, 38, dim);
        ResourceLocation icon = ResourceLocation.fromNamespaceAndPath("cobbleserverutils", "textures/gui/admin_hub/" + tool.key() + ".png");
        if (ICON_PRESENT.computeIfAbsent(tool.key(), k -> minecraft.getResourceManager().getResource(icon).isPresent())) {
            com.mojang.blaze3d.systems.RenderSystem.enableBlend();
            g.blit(icon, x + 19, y + 34, 32, 32, 0f, 0f, 24, 24, 24, 24);
            com.mojang.blaze3d.systems.RenderSystem.disableBlend();
        }

        var pose = g.pose();
        pose.pushPose();
        pose.translate(x + 66, y + 43, 0);
        pose.scale(1.5f, 1.5f, 1);
        g.drawString(font, font.plainSubstrByWidth(tool.name(), (int) ((TILE_W - 84) / 1.5f)), 0, 0, NAME, true);
        pose.popPose();

        g.fill(x + 18, y + 82, x + TILE_W - 18, y + 83, RULE);
        int line = 0;
        for (var row : font.split(Component.literal(tool.description()), TILE_W - 36)) {
            if (line == 2) break;
            g.drawString(font, row, x + 18, y + 93 + line++ * 13, BODY, false);
        }
        ScheduleSkin.button(g, x + 18, y + TILE_H - 40, TILE_W - 36, 24, "Open", hover ? ScheduleSkin.Tone.PRIMARY : ScheduleSkin.Tone.NORMAL, !waiting, hover);
    }

    private static void outline(GuiGraphics g, int x, int y, int w, int h, int color) {
        g.fill(x, y, x + w, y + 1, color);
        g.fill(x, y + h - 1, x + w, y + h, color);
        g.fill(x, y, x + 1, y + h, color);
        g.fill(x + w - 1, y, x + w, y + h, color);
    }

    private static int blend(int color, int base, float amount) {
        int r = (int) (((color >> 16) & 255) * amount + ((base >> 16) & 255) * (1 - amount));
        int gr = (int) (((color >> 8) & 255) * amount + ((base >> 8) & 255) * (1 - amount));
        int b = (int) ((color & 255) * amount + (base & 255) * (1 - amount));
        return 0xff000000 | r << 16 | gr << 8 | b;
    }
}
