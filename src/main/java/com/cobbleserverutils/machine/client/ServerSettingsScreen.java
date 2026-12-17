package com.cobbleserverutils.machine.client;

import com.cobbleserverutils.client.NeonSkin;
import com.cobbleserverutils.machine.ActivityLog;
import com.cobbleserverutils.machine.MachineWire;
import com.cobbleserverutils.machine.ServerSettings;
import java.time.Instant;
import java.time.ZoneId;
import java.time.ZoneOffset;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.function.*;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;

/** Announcements, limits and storage on one tab, the activity log on the other. */
public final class ServerSettingsScreen extends AdminScreenBase {
    private static final int TOP = 112, ROW = 62, HEADER = 34, LOG_TOP = 170, LOG_ROW = 24;
    private static final ResourceLocation ON = ResourceLocation.fromNamespaceAndPath("cobbleserverutils", "textures/gui/switch/quick_switch_on.png"),
            OFF = ResourceLocation.fromNamespaceAndPath("cobbleserverutils", "textures/gui/switch/quick_switch_off.png");
    private static final DateTimeFormatter WHEN = DateTimeFormatter.ofPattern("dd MMM HH:mm:ss", Locale.ROOT).withZone(ZoneId.systemDefault());
    private static final int[] RARITY = {0xffb1c9e2, 0xff62e4ff, 0xffcf9eff, 0xffffce76, 0xffff869f};

    private record Switch(String name, String about, Predicate<ServerSettings.Data> get, BiConsumer<ServerSettings.Data, Boolean> set) {}
    private record Number(String name, String about, int min, int max, int step, ToIntFunction<ServerSettings.Data> get, ObjIntConsumer<ServerSettings.Data> set) {}

    private static final List<Switch> SWITCHES = List.of(
            new Switch("Announce Legendary", "Tell the server chat when someone pulls a Legendary.", d -> d.announceLegendary, (d, v) -> d.announceLegendary = v),
            new Switch("Announce Ultra", "Tell the server chat when someone pulls an Ultra.", d -> d.announceUltra, (d, v) -> d.announceUltra = v),
            new Switch("Announce Epic", "Tell the server chat when someone pulls an Epic.", d -> d.announceEpic, (d, v) -> d.announceEpic = v),
            new Switch("Announce Mega", "Tell the server chat when someone pulls a Mega Stone.", d -> d.announceMega, (d, v) -> d.announceMega = v),
            new Switch("Announce shiny", "Tell the server chat when someone pulls a shiny.", d -> d.announceShiny, (d, v) -> d.announceShiny = v));
    private static final List<Number> NUMBERS = List.of(
            new Number("Pull cooldown (ms)", "Minimum wait between two pulls of one player.", 0, ServerSettings.MAX_COOLDOWN, 100, d -> d.cooldownMs, (d, v) -> d.cooldownMs = v),
            new Number("Max packets per second", "Anti-spam: most packets one player may send.", ServerSettings.MIN_PACKETS, ServerSettings.MAX_PACKETS, 1, d -> d.packetsPerSecond, (d, v) -> d.packetsPerSecond = v),
            new Number("History entries per player", "How many past pulls are kept for each player.", 1, ServerSettings.MAX_HISTORY, 10, d -> d.historyEntries, (d, v) -> d.historyEntries = v),
            new Number("Backups to keep", "Older automatic backups are deleted.", 1, ServerSettings.MAX_BACKUPS, 1, d -> d.backupsKept, (d, v) -> d.backupsKept = v),
            new Number("Days of log to keep", "Older days of the activity log are deleted.", 1, ServerSettings.MAX_LOG_DAYS, 1, d -> d.logDays, (d, v) -> d.logDays = v));

    private boolean logTab;
    private ServerSettings.Data saved, draft;
    private List<String> backups = List.of();
    private final List<EditBox> boxes = new ArrayList<>();
    private final String[] typed = new String[NUMBERS.size()];

    private List<ActivityLog.Entry> entries = List.of();
    private int page, pages = 1, total;
    private String kind = "ALL", search = "", asked = "";
    private EditBox searchBox;
    private int idle = -1;

    private ServerSettingsScreen(Screen parent, boolean log) {
        super("Server settings", parent);
        logTab = log;
    }

    public static void openSettings() { open(false); }
    public static void openLog() { open(true); }

    private static void open(boolean log) {
        var mc = Minecraft.getInstance();
        var screen = new ServerSettingsScreen(mc.screen, log);
        mc.setScreen(screen);
        screen.load();
    }

    @Override protected String subtitle() { return logTab ? "What players and administrators did with the gacha. Hover over a line to read all of it." : "These settings apply to this server only."; }

    // ------------------------------------------------------------------ talking to the server

    private void send(MachineWire.Request request) {
        waiting = true;
        sent = System.currentTimeMillis();
        MachineScreen.sender.accept(request);
    }

    private void load() {
        if (logTab) ask(page);
        else if (saved == null) settings("SETTINGS_OPEN");
    }

    private void settings(String action) {
        var request = new MachineWire.Request();
        request.action = action;
        if (action.equals("SETTINGS_SAVE")) request.settings = draft;
        send(request);
    }

    private void ask(int wanted) {
        var request = new MachineWire.Request();
        request.action = "LOG_OPEN";
        request.value = kind;
        request.query = asked = search;
        request.page = Math.max(0, wanted);
        idle = -1;
        send(request);
    }

    void update(MachineWire.View view) {
        waiting = false;
        message = view.message;
        if (view.section.equals("ACTIVITY_LOG")) {
            entries = view.log;
            page = view.page;
            pages = Math.max(1, view.pages);
            total = view.logTotal;
        } else {
            backups = view.backups;
            if (view.settings != null) {
                boolean first = saved == null, stored = message.equals("Settings saved.") || message.startsWith("Nothing to save");
                saved = view.settings;
                // A backup finishing must not undo what is being edited.
                if (first || stored) {
                    draft = MachineWire.JSON.fromJson(MachineWire.JSON.toJson(saved), ServerSettings.Data.class);
                    for (int i = 0; i < typed.length; i++) typed[i] = null;
                }
            }
        }
        rebuild();
    }

    /** Lays the page out again without losing the box being typed in. */
    private void rebuild() {
        boolean searching = searchBox != null && searchBox.isFocused();
        int box = -1;
        for (int i = 0; i < boxes.size(); i++) if (boxes.get(i).isFocused()) box = i;
        init();
        EditBox again = searching ? searchBox : box >= 0 && box < boxes.size() ? boxes.get(box) : null;
        if (again != null) {
            setFocused(again);
            again.moveCursorToEnd(false);
        }
    }

    @Override public void tick() {
        super.tick();
        if (!logTab || waiting) return;
        if (idle > 0) idle--;
        if (idle == 0) {
            idle = -1;
            if (!search.equals(asked)) ask(0);
        }
    }

    // ------------------------------------------------------------------ layout

    @Override protected void layout() {
        boxes.clear();
        searchBox = null;
        button(26, 76, 150, (logTab ? "" : "> ") + "Settings", "Announcements, limits and storage.", () -> show(false));
        button(184, 76, 150, (logTab ? "> " : "") + "Activity log", "Pulls, purchases, rewards and changes made by administrators.", () -> show(true));
        button(342, 76, 150, "Card collection", "Whether gallery cards are locked until players have them, and the rewards for collecting them.", CollectionScreen::open);
        button(812, 20, 120, "Back", this::onClose);
        if (logTab) logLayout();
        else if (draft != null) {
            settingsLayout();
            saveButtons();
        }
    }

    private void show(boolean log) {
        if (logTab == log) return;
        logTab = log;
        message = "";
        init();
        load();
    }

    static void toggle(GuiGraphics g, boolean on, int x, int y) {
        g.flush();
        com.mojang.blaze3d.systems.RenderSystem.enableBlend();
        g.blit(on ? ON : OFF, x, y, 30, 18, 1f, 7f, 30, 18, 32, 32);
        g.flush();
    }

    private void switches(List<Switch> options, int width, String more) {
        for (int i = 0; i < options.size(); i++) {
            var option = options.get(i);
            var row = addRenderableWidget(new Button(34, TOP + HEADER + i * ROW, width, ROW - 4, Component.literal(option.name), b -> {
                if (!waiting) option.set.accept(draft, !option.get.test(draft));
            }, s -> s.get()) {
                @Override protected void renderWidget(GuiGraphics g, int mx, int my, float dt) {
                    boolean on = option.get.test(draft);
                    if (isHoveredOrFocused()) NeonSkin.row(g, getX(), getY() + 2, getWidth(), getHeight() - 2, NeonSkin.Tone.MINT, true);
                    labels(g, option.name, option.about, getX() + 12, getY(), getWidth() - 70);
                    toggle(g, on, getX() + getWidth() - 46, getY() + 20);
                }
            });
            help.add(row, option.name, option.about + more);
        }
    }

    private void settingsLayout() {
        switches(SWITCHES, 428, " A reward is announced when any of its kinds is on: a shiny Legendary needs only one of the two.");
        for (int i = 0; i < NUMBERS.size(); i++) {
            int index = i, y = TOP + HEADER + i * ROW + 17;
            var option = NUMBERS.get(i);
            button(752, y, 26, "-", "Lower by " + option.step + ". Hold Shift for ten times as much.", () -> step(index, -1));
            button(890, y, 26, "+", "Raise by " + option.step + ". Hold Shift for ten times as much.", () -> step(index, 1));
            var box = addRenderableWidget(NeonSkin.number(font, 784, y, 100, 23, Component.literal(option.name), option.min, option.max));
            box.setMaxLength(6);
            box.setFilter(text -> text.matches("\\d*"));
            box.setValue(typed[i] != null ? typed[i] : String.valueOf(option.get.applyAsInt(draft)));
            box.setResponder(text -> typed[index] = text);
            help.add(box, option.name, option.about + " From " + option.min + " to " + option.max + "." + more(i));
            boxes.add(box);
        }
        button(26, 490, 150, "Back up now", "Saves the gacha's settings and player data as a zip in config/cobblegacha/backups. This also happens when the server starts and once a day.", () -> settings("SETTINGS_BACKUP"));
    }

    private void saveButtons() {
        button(660, 490, 124, "Undo changes", "Go back to what is saved on the server.", () -> {
            draft = MachineWire.JSON.fromJson(MachineWire.JSON.toJson(saved), ServerSettings.Data.class);
            for (int i = 0; i < typed.length; i++) typed[i] = null;
            message = "";
            init();
        });
        button(792, 490, 140, "Save settings", "Apply these settings to the server now.", () -> { if (capture()) settings("SETTINGS_SAVE"); });
    }

    private static String more(int i) {
        return switch (i) {
            case 0 -> " 1000 is one second; 0 removes the wait.";
            case 1 -> " Extra packets in the same second are ignored and noted in the activity log.";
            case 2 -> " Lowering this removes a player's oldest entries at their next pull.";
            default -> "";
        };
    }

    private void step(int index, int way) {
        var option = NUMBERS.get(index);
        int now;
        try {
            now = Integer.parseInt(boxes.get(index).getValue());
        } catch (NumberFormatException empty) {
            now = option.get.applyAsInt(draft);
        }
        boxes.get(index).setValue(String.valueOf(Math.clamp(now + (long) way * option.step * (hasShiftDown() ? 10 : 1), option.min, option.max)));
    }

    private boolean capture() {
        for (int i = 0; i < NUMBERS.size(); i++) {
            var option = NUMBERS.get(i);
            int value;
            try {
                value = typed[i] == null ? option.get.applyAsInt(draft) : Integer.parseInt(typed[i]);
            } catch (NumberFormatException empty) {
                value = option.min - 1;
            }
            if (value < option.min || value > option.max) {
                message = option.name + " must be between " + option.min + " and " + option.max + ".";
                return false;
            }
            option.set.accept(draft, value);
        }
        return true;
    }

    private static String kindName(String kind) {
        return switch (kind) {
            case "ALL" -> "All";
            case "PULL" -> "Pulls";
            case "SHOP" -> "Shop";
            case "REWARD" -> "Rewards";
            case "ADMIN" -> "Admin";
            default -> "System";
        };
    }

    private static NeonSkin.Tone tone(String kind) {
        return switch (kind) {
            case "PULL" -> NeonSkin.Tone.VIOLET;
            case "SHOP" -> NeonSkin.Tone.GOLD;
            case "REWARD" -> NeonSkin.Tone.MINT;
            case "ADMIN" -> NeonSkin.Tone.RED;
            default -> NeonSkin.Tone.ICE;
        };
    }

    private void logLayout() {
        for (int i = 0; i < ActivityLog.KINDS.size(); i++) {
            String value = ActivityLog.KINDS.get(i);
            button(26 + i * 94, 112, 88, (value.equals(kind) ? "> " : "") + kindName(value), "Show only these lines.", () -> {
                kind = value;
                message = "";
                init();
                ask(0);
            });
        }
        searchBox = addRenderableWidget(NeonSkin.field(font, 602, 112, 330, 23, Component.literal("Search")));
        searchBox.setMaxLength(64);
        searchBox.setHint(Component.literal("Player, banner or reward").withColor(NeonSkin.OFF & 0xffffff));
        searchBox.setValue(search);
        searchBox.setResponder(text -> { search = text; idle = 8; });
        button(26, 490, 100, "Previous", () -> ask(page - 1)).active = page > 0;
        button(134, 490, 100, "Next", () -> ask(page + 1)).active = page + 1 < pages;
        button(832, 490, 100, "Refresh", "Load the newest lines.", () -> ask(page));
        for (int i = 0; i < entries.size(); i++) {
            var entry = entries.get(i);
            help.add(26, LOG_TOP + i * LOG_ROW, 906, LOG_ROW - 2, (entry.player.isEmpty() ? "Server" : entry.player) + ": " + entry.text,
                    WHEN.format(Instant.ofEpochMilli(entry.time)) + (entry.result.isEmpty() ? "" : "\n" + entry.result));
        }
    }

    // ------------------------------------------------------------------ drawing

    private void labels(GuiGraphics g, String name, String about, int x, int y, int width) {
        NeonSkin.bigHeading(g, name, x, y + 15, 1.1f);
        g.drawString(font, font.plainSubstrByWidth(about, width), x, y + 34, NeonSkin.LABEL, false);
    }

    @Override protected void draw(GuiGraphics g) {
        if (logTab) drawLog(g);
        else drawSettings(g);
    }

    private void drawSettings(GuiGraphics g) {
        if (draft == null) return;
        int height = HEADER + ROW * 5 + 4;
        NeonSkin.card(g, 26, TOP, 444, height, NeonSkin.Tone.MINT);
        NeonSkin.heading(g, "Announcements", 46, TOP + 14, NeonSkin.Tone.MINT.color);
        NeonSkin.card(g, 486, TOP, 446, height, NeonSkin.Tone.ICE);
        NeonSkin.heading(g, "Limits and storage", 506, TOP + 14);
        for (int i = 0; i < 5; i++) {
            int y = TOP + HEADER + i * ROW;
            NeonSkin.rule(g, 46, y, 404);
            NeonSkin.rule(g, 506, y, 410);
            labels(g, NUMBERS.get(i).name, NUMBERS.get(i).about, 506, y, 240);
        }
        String last = "No backup yet";
        if (!backups.isEmpty()) {
            try {
                last = "Last backup " + WHEN.format(LocalDateTime.parse(backups.getFirst().substring(7, 22), DateTimeFormatter.ofPattern("yyyyMMdd-HHmmss")).toInstant(ZoneOffset.UTC)) + ", " + backups.size() + " kept";
            } catch (RuntimeException renamed) {
                last = backups.size() + " backups kept";
            }
        }
        text(g, last, 188, 498, NeonSkin.LABEL, 300);
        if (edited()) text(g, "Not saved yet", 566, 498, NeonSkin.Tone.GOLD.color, 90);
    }

    private boolean edited() {
        for (var option : SWITCHES) if (option.get.test(draft) != option.get.test(saved)) return true;
        for (int i = 0; i < NUMBERS.size(); i++)
            if (typed[i] != null && !typed[i].equals(String.valueOf(NUMBERS.get(i).get.applyAsInt(saved)))) return true;
        return false;
    }

    private void drawLog(GuiGraphics g) {
        int x = 34;
        g.drawString(font, "Time", x, LOG_TOP - 18, NeonSkin.HEADING, false);
        g.drawString(font, "Kind", x + 98, LOG_TOP - 18, NeonSkin.HEADING, false);
        g.drawString(font, "Player", x + 152, LOG_TOP - 18, NeonSkin.HEADING, false);
        g.drawString(font, "Action", x + 256, LOG_TOP - 18, NeonSkin.HEADING, false);
        g.drawString(font, "Result", x + 506, LOG_TOP - 18, NeonSkin.HEADING, false);
        if (entries.isEmpty() && !waiting) {
            String none = search.isBlank() && kind.equals("ALL") ? "Nothing has happened yet. New pulls, purchases and changes appear here." : "Nothing matches.";
            g.drawCenteredString(font, none, 480, LOG_TOP + 120, NeonSkin.LABEL);
        }
        for (int i = 0; i < entries.size(); i++) {
            var entry = entries.get(i);
            int y = LOG_TOP + i * LOG_ROW, ty = y + 8;
            var tone = tone(entry.kind);
            g.fill(26, y, 932, y + LOG_ROW - 2, i % 2 == 0 ? 0x38203a5c : 0x1c203a5c);
            g.fill(26, y, 28, y + LOG_ROW - 2, tone.color);
            g.drawString(font, WHEN.format(Instant.ofEpochMilli(entry.time)), x, ty, NeonSkin.LABEL, false);
            g.drawString(font, kindName(entry.kind), x + 98, ty, tone.color, false);
            g.drawString(font, NeonSkin.fit(font, entry.player.isEmpty() ? "Server" : entry.player, 98), x + 152, ty, NeonSkin.BODY, false);
            g.drawString(font, NeonSkin.fit(font, entry.text, 242), x + 256, ty, NeonSkin.BODY, false);
            g.drawString(font, NeonSkin.fit(font, entry.result, 386), x + 506, ty, entry.tier >= 0 && entry.tier < 5 ? RARITY[entry.tier] : NeonSkin.LABEL, false);
        }
        text(g, "Page " + (page + 1) + " of " + pages + "  /  " + total + (total == 1 ? " line" : " lines"), 250, 498, NeonSkin.LABEL, 400);
    }
}
