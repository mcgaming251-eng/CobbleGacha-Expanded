package com.cobbleserverutils.machine.client;

import com.cobbleserverutils.client.NeonSkin;
import com.cobbleserverutils.economy.Economy67;
import com.cobbleserverutils.economy.PotentialPrismRules25;
import com.cobbleserverutils.economy.ShopModel67;
import com.cobbleserverutils.economy.ShopScreen67;
import com.cobbleserverutils.machine.MachineWire;
import com.cobbleserverutils.machine.ServerSettings;
import com.cobbleserverutils.machine.StarItem;
import com.cobbleserverutils.machine.StarRules;
import java.util.ArrayList;
import java.util.List;
import java.util.function.BooleanSupplier;
import java.util.function.IntConsumer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

/** The mod's configurable items, one tab each: the Potential Prism, and the Star Fragment with the constellations behind it. */
public final class ItemEditorScreen extends AdminScreenBase {
    private static final int TOP = 116, ROW = 61, HEADER = 34, HEIGHT = HEADER + ROW * 5 + 4;
    private static final ResourceLocation ON = ResourceLocation.fromNamespaceAndPath("cobbleserverutils", "textures/gui/switch/quick_switch_on.png"),
            OFF = ResourceLocation.fromNamespaceAndPath("cobbleserverutils", "textures/gui/switch/quick_switch_off.png");

    private enum Tab {
        PRISM("Potential Prism", NeonSkin.Tone.VIOLET), STARS("Star Fragment", NeonSkin.Tone.GOLD), REVIVE("Companion revival", NeonSkin.Tone.MINT);
        final String label;
        final NeonSkin.Tone tone;
        Tab(String label, NeonSkin.Tone tone) { this.label = label; this.tone = tone; }
        /** Whether the server's gacha mode uses it. */
        boolean offered() { return this == PRISM ? com.cobbleserverutils.client.WishClient27.pokemonMode() : com.cobbleserverutils.client.WishClient27.companionMode(); }
        static Tab first() { return PRISM.offered() ? PRISM : STARS; }
        Item item() { return this == PRISM ? Economy67.IV_PRISM : this == STARS ? StarItem.fragment : net.minecraft.world.item.Items.TOTEM_OF_UNDYING; }
    }
    private record Label(int x, int y, int width, String name, String about) {}

    /** The tab used last, kept while the game runs. */
    private static Tab tab = Tab.PRISM;
    private final List<Label> labels = new ArrayList<>();
    private final List<EditBox> boxes = new ArrayList<>();
    private String nonce;
    private ShopModel67.PotentialPrismSettings prism, savedPrism;
    private ServerSettings.Data settings;
    private StarRules stars;
    private boolean confirmReset;

    private ItemEditorScreen(Screen parent) { super("Item editor", parent); }

    public static void open() {
        if (!tab.offered()) tab = Tab.first();
        if (!tab.offered()) return;
        var client = Minecraft.getInstance();
        var screen = new ItemEditorScreen(client.screen);
        client.setScreen(screen);
        screen.load();
    }

    /** The Prism settings arrive with the shop's answers, which put up a shop screen first. */
    public static void accept(ShopModel67.State state, Screen previous) {
        var client = Minecraft.getInstance();
        var screen = previous instanceof ItemEditorScreen open ? open : new ItemEditorScreen(previous);
        client.setScreen(screen);
        screen.waiting = false;
        screen.nonce = state.nonce;
        screen.message = state.message == null ? "" : state.message;
        boolean stored = screen.message.startsWith("Potential Prism settings saved");
        screen.savedPrism = PotentialPrismRules25.copySettings(state.prismSettings);
        // A refused save keeps what was typed.
        if (screen.prism == null || stored) screen.prism = PotentialPrismRules25.copySettings(state.prismSettings);
        screen.confirmReset = false;
        screen.rebuild();
        // Opened by an older path straight to the Prism; the other tab still needs its own data.
        if (!(previous instanceof ItemEditorScreen)) screen.load();
    }

    void update(MachineWire.View view) {
        waiting = false;
        message = view.message;
        if (view.settings != null) {
            settings = view.settings;
            if (stars == null || message.equals("Settings saved.") || message.startsWith("Nothing to save")) stars = copy(settings.stars);
        }
        rebuild();
    }

    private static StarRules copy(StarRules rules) { return MachineWire.JSON.fromJson(MachineWire.JSON.toJson(rules), StarRules.class); }

    private void rebuild() {
        int focused = -1;
        for (int i = 0; i < boxes.size(); i++) if (boxes.get(i).isFocused()) focused = i;
        init();
        if (focused >= 0 && focused < boxes.size()) {
            setFocused(boxes.get(focused));
            boxes.get(focused).moveCursorToEnd(false);
        }
    }

    @Override protected String subtitle() {
        return tab == Tab.PRISM ? "What the Potential Prism does, how often it may be used, and what it costs." : tab == Tab.REVIVE ? "Whether fallen companions can come back, and what that costs." : "What companions gain from each star. Universal Stars light the same stars.";
    }

    // ------------------------------------------------------------------ talking to the server

    private void load() {
        if (tab == Tab.PRISM ? prism != null : stars != null) return;
        begin();
        if (tab == Tab.PRISM) ShopScreen67.prism("PRISM_ADMIN", null, null);
        else {
            var request = new MachineWire.Request();
            request.action = "SETTINGS_OPEN";
            MachineScreen.sender.accept(request);
        }
    }

    private void begin() {
        waiting = true;
        sent = System.currentTimeMillis();
    }

    private void save() {
        if (tab == Tab.PRISM) {
            try {
                PotentialPrismRules25.validate(prism);
            } catch (IllegalArgumentException refused) {
                message = refused.getMessage();
                return;
            }
            begin();
            ShopScreen67.prism("PRISM_SAVE", nonce, prism);
            return;
        }
        begin();
        var request = new MachineWire.Request();
        request.action = "SETTINGS_SAVE";
        request.settings = MachineWire.JSON.fromJson(MachineWire.JSON.toJson(settings), ServerSettings.Data.class);
        request.settings.stars = stars;
        MachineScreen.sender.accept(request);
    }

    private boolean edited() {
        if (tab == Tab.PRISM) return prism != null && !MachineWire.JSON.toJson(prism).equals(MachineWire.JSON.toJson(savedPrism));
        return stars != null && !MachineWire.JSON.toJson(stars).equals(MachineWire.JSON.toJson(settings.stars));
    }

    // ------------------------------------------------------------------ layout

    @Override protected void layout() {
        labels.clear();
        boxes.clear();
        int place = 0;
        for (Tab each : Tab.values()) {
            if (!each.offered()) continue;
            var button = addRenderableWidget(new Button(26 + place++ * 200, 72, 190, 32, Component.literal(each.label), b -> {
                if (waiting || tab == each) return;
                tab = each;
                message = "";
                confirmReset = false;
                init();
                load();
            }, s -> s.get()) {
                @Override protected void renderWidget(GuiGraphics g, int mx, int my, float dt) { tab(g, each, getX(), getY(), getWidth(), getHeight(), isHoveredOrFocused()); }
            });
            help.add(button, each.label, each == Tab.PRISM ? "Raises the IVs of a Pokemon." : each == Tab.REVIVE ? "Bring fallen companions back for a price, or refund them." : "Extra copies of a companion, the stars they light, and what each star gives.");
        }
        button(812, 20, 120, "Back", this::onClose);
        if (tab == Tab.PRISM ? prism == null : stars == null) return;
        if (tab == Tab.PRISM) prismLayout();
        else if (tab == Tab.STARS) starLayout();
        else reviveLayout();
        button(660, 490, 124, "Undo changes", "Go back to what is saved on the server.", () -> {
            if (tab == Tab.PRISM) prism = PotentialPrismRules25.copySettings(savedPrism);
            else stars = copy(settings.stars);
            message = "";
            init();
        });
        button(792, 490, 140, "Save settings", "Apply this tab's settings to the server now.", this::save);
    }

    private void tab(GuiGraphics g, Tab each, int x, int y, int w, int h, boolean hover) {
        boolean chosen = each == tab;
        NeonSkin.frame(g, x, y, w, h, each.tone, !waiting || chosen, hover, chosen);
        if (each.item() != null) g.renderItem(new ItemStack(each.item()), x + 14, y + (h - 16) / 2);
        g.flush();
        NeonSkin.heading(g, each.label, x + 38, y + (h - 8) / 2f, NeonSkin.BODY);
        if (chosen) g.fill(x + 12, y + h - 2, x + w - 12, y + h - 1, each.tone.color);
    }

    private static int row(int index) { return TOP + HEADER + index * ROW; }

    private void prismLayout() {
        toggle(34, 428, 0, "Prisms can be used", "Off keeps the item, but it does nothing.", () -> prism.enabled, () -> prism.enabled = !prism.enabled);
        toggle(34, 428, 1, "Weakest stats first", "Off picks the stats at random.", () -> prism.statSelection.equals("LOWEST"), () -> prism.statSelection = prism.statSelection.equals("LOWEST") ? "RANDOM" : "LOWEST");
        number(46, 338, 2, "Raises IVs to", "Every stat it changes ends at this IV.", prism.targetIv, 1, 31, value -> prism.targetIv = value);
        number(46, 338, 3, "Stats per use", "How many stats one use changes.", prism.statsPerUse, 1, 6, value -> prism.statsPerUse = value);
        number(46, 338, 4, "Prisms per use", "How many Prisms one use takes.", prism.prismsPerUse, 1, 64, value -> prism.prismsPerUse = value);

        label(506, 0, 270, "Use limit", prism.useLimitPeriod.equals("NONE") ? "Players may use it as often as they like." : prism.useLimitPeriod.equals("WEEKLY") ? "Resets with the weekly shop." : "Resets on the 1st of the month (UTC).");
        button(806, row(0) + 17, 110, prism.useLimitPeriod.equals("NONE") ? "No limit" : prism.useLimitPeriod.equals("WEEKLY") ? "Weekly" : "Monthly", "Click to change between no limit, weekly and monthly.", () -> {
            prism.useLimitPeriod = switch (prism.useLimitPeriod) { case "NONE" -> "WEEKLY"; case "WEEKLY" -> "MONTHLY"; default -> "NONE"; };
            prism.useLimit = prism.useLimitPeriod.equals("NONE") ? 0 : Math.max(1, prism.useLimit);
            init();
        });
        boolean limited = !prism.useLimitPeriod.equals("NONE");
        label(506, 1, 270, "Uses per player", limited ? "In each " + (prism.useLimitPeriod.equals("WEEKLY") ? "week." : "month.") : "Choose weekly or monthly above first.");
        if (limited) box(846, row(1) + 17, 70, "Uses per player", "From 1 to 100000.", prism.useLimit, 1, 100_000, value -> prism.useLimit = value);
        listing(2, "Sell for Wishlight", () -> prism.wishlightShopEnabled, () -> prism.wishlightShopEnabled = !prism.wishlightShopEnabled,
                prism.wishlightPrice, value -> prism.wishlightPrice = value, prism.wishlightWeeklyStock, value -> prism.wishlightWeeklyStock = value);
        listing(3, "Sell for Wishprism", () -> prism.wishprismShopEnabled, () -> prism.wishprismShopEnabled = !prism.wishprismShopEnabled,
                prism.wishprismPrice, value -> prism.wishprismPrice = value, prism.wishprismWeeklyStock, value -> prism.wishprismWeeklyStock = value);
        label(506, 4, 250, "Reset use counts", "Lets everyone use it again right away.");
        button(786, row(4) + 17, 130, confirmReset ? "Click to confirm" : "Reset everyone", "Sets the use count of every player back to zero. This cannot be undone.", () -> {
            if (!confirmReset) {
                confirmReset = true;
                init();
                return;
            }
            begin();
            ShopScreen67.prism("PRISM_RESET_USES", nonce, prism);
        });
    }

    /** A shop offer: its switch, price and weekly stock. */
    private void listing(int index, String name, BooleanSupplier on, Runnable flip, int price, IntConsumer setPrice, int stock, IntConsumer setStock) {
        label(506, index, 200, name, "Price, then stock per week.");
        box(704, row(index) + 17, 76, name + ": price", "From 1 to 1000000.", price, 1, 1_000_000, setPrice);
        box(786, row(index) + 17, 70, name + ": weekly stock", "How many each player may buy in a week. 0 means no limit.", stock, 0, 100_000, setStock);
        var button = addRenderableWidget(new Button(872, row(index) + 15, 46, 27, Component.literal(name), b -> { if (!waiting) flip.run(); }, s -> s.get()) {
            @Override protected void renderWidget(GuiGraphics g, int mx, int my, float dt) { picture(g, on.getAsBoolean(), getX() + 8, getY() + 5); }
        });
        help.add(button, name, "Off removes this offer from the shop. The item itself keeps working.");
    }

    private void starLayout() {
        toggle(34, 308, 0, "Constellations", "Off removes every bonus. Lit stars are kept.", () -> stars.enabled, () -> stars.enabled = !stars.enabled);
        toggle(34, 308, 1, "Copies become fragments", "Off gives players every extra copy.", () -> stars.duplicates, () -> stars.duplicates = !stars.duplicates);
        toggle(34, 308, 2, "Healing and rescue", "Star 4 heals. Star 6 survives a fatal hit.", () -> stars.perks, () -> stars.perks = !stars.perks);
        toggle(34, 308, 3, "Bonus damage in PvP", "Also against players and their pets.", () -> stars.players, () -> stars.players = !stars.players);
        label(46, 4, 200, "Wishlight for extras", "Once all six are lit.");
        box(264, row(4) + 17, 70, "Wishlight for extra copies", "Paid for another copy of a companion whose six stars are all lit. 0 gives a Star Fragment instead.", stars.refund, 0, StarRules.MAX_REFUND, value -> stars.refund = value);
        for (int i = 0; i < StarRules.STARS; i++) for (int k = 0; k < StarRules.MOST.length; k++) {
            int[] star = stars.stars.get(i);
            int kind = k;
            box(448 + k * 94, TOP + 66 + i * 42, 78, "Star " + (i + 1) + ": " + StarRules.NAMES.get(k), "From 0 to " + StarRules.MOST[k] + ". It adds to what the stars before it give.", star[k], 0, StarRules.MOST[k], value -> star[kind] = value);
        }
    }

    private void reviveLayout() {
        toggle(34, 428, 0, "Companions can be revived", "Off shows a Refund button instead of Revive.", () -> stars.revive, () -> { stars.revive = !stars.revive; init(); });
        label(46, 1, 308, "Price of a revival", "What a player pays each time. 0 makes it free.");
        box(364, row(1) + 17, 90, "Price of a revival", "From 0 to " + StarRules.MOST_PRICE + ". 0 makes it free.", stars.price, 0, StarRules.MOST_PRICE, value -> stars.price = value);
        label(46, 2, 308, "Currency", "Used for the price and for refunds.");
        button(344, row(2) + 17, 110, StarRules.currencyName(stars.currency), "Click to change between Wishlight, Wishprism and Wishstone.", () -> {
            stars.currency = StarRules.CURRENCIES.get((StarRules.CURRENCIES.indexOf(stars.currency) + 1) % StarRules.CURRENCIES.size());
            init();
        });
        label(46, 3, 308, "Refund", "Paid for a fallen companion while reviving is off.");
        box(364, row(3) + 17, 90, "Refund", "From 0 to " + StarRules.MOST_PRICE + ". 0 gives no refund.", stars.payback, 0, StarRules.MOST_PRICE, value -> stars.payback = value);
    }

    private static final String[][] FACTS = {
            {"Which companions", "Those whose own mod cannot bring them back. Gacha Waifus, Touhou maids and WaifuCraft totems keep their own way."},
            {"What comes back", "The same companion with name, stats, affection and gear. While reviving is on, nothing drops when one falls."},
            {"Who is refunded", "Only companions won from the gacha, once for each one won. Eggs from elsewhere or bought with a Universal Star are not."},
            {"The stars", "Each player has one companion of a kind with the stars. The Constellations page lets the player give them to another."}};

    // ------------------------------------------------------------------ rows

    private void label(int x, int index, int width, String name, String about) { labels.add(new Label(x, row(index), width, name, about)); }

    private void toggle(int x, int width, int index, String name, String about, BooleanSupplier on, Runnable flip) {
        var button = addRenderableWidget(new Button(x, row(index), width, ROW - 3, Component.literal(name), b -> { if (!waiting) flip.run(); }, s -> s.get()) {
            @Override protected void renderWidget(GuiGraphics g, int mx, int my, float dt) {
                if (isHoveredOrFocused()) NeonSkin.row(g, getX(), getY() + 2, getWidth(), getHeight() - 2, tab.tone, true);
                labels(g, new Label(getX() + 12, getY(), getWidth() - 70, name, about));
                picture(g, on.getAsBoolean(), getX() + getWidth() - 46, getY() + 20);
            }
        });
        help.add(button, name, about);
    }

    private void number(int x, int width, int index, String name, String about, int value, int min, int max, IntConsumer set) {
        label(x, index, width - 30, name, about);
        box(384, row(index) + 17, 70, name, about + " From " + min + " to " + max + ".", value, min, max, set);
    }

    private void box(int x, int y, int width, String name, String about, int value, int min, int max, IntConsumer set) {
        var box = addRenderableWidget(NeonSkin.number(font, x, y, width, 23, Component.literal(name), min, max));
        box.setMaxLength(String.valueOf(max).length());
        box.setFilter(text -> text.matches("\\d*"));
        box.setValue(value < 0 ? "" : String.valueOf(value));
        // An empty box is refused when saving.
        box.setResponder(text -> set.accept(text.isEmpty() ? -1 : Integer.parseInt(text)));
        help.add(box, name, about);
        boxes.add(box);
    }

    // ------------------------------------------------------------------ drawing

    private static void picture(GuiGraphics g, boolean on, int x, int y) {
        g.flush();
        com.mojang.blaze3d.systems.RenderSystem.enableBlend();
        g.blit(on ? ON : OFF, x, y, 30, 18, 1f, 7f, 30, 18, 32, 32);
        g.flush();
    }

    private void labels(GuiGraphics g, Label label) {
        NeonSkin.bigHeading(g, label.name, label.x, label.y + 15, 1.1f);
        g.drawString(font, font.plainSubstrByWidth(label.about, label.width), label.x, label.y + 34, NeonSkin.LABEL, false);
    }

    private void panel(GuiGraphics g, int x, int width, String name, NeonSkin.Tone tone, boolean ruled) {
        NeonSkin.card(g, x, TOP, width, HEIGHT, tone);
        NeonSkin.heading(g, name, x + 20, TOP + 14, tone.color);
        if (ruled) for (int i = 0; i < 5; i++) NeonSkin.rule(g, x + 20, row(i), width - 40);
    }

    @Override protected void draw(GuiGraphics g) {
        if (tab == Tab.PRISM ? prism == null : stars == null) return;
        if (tab == Tab.PRISM) {
            panel(g, 26, 444, "What one use does", NeonSkin.Tone.VIOLET, true);
            panel(g, 486, 446, "Limit and shop", NeonSkin.Tone.ICE, true);
        } else if (tab == Tab.REVIVE) {
            panel(g, 26, 444, "Rules", NeonSkin.Tone.MINT, false);
            for (int i = 0; i < 4; i++) NeonSkin.rule(g, 46, row(i), 404);
            panel(g, 486, 446, "How it works", NeonSkin.Tone.ICE, false);
            int y = TOP + 42;
            for (var fact : FACTS) {
                NeonSkin.bigHeading(g, fact[0], 506, y, 1.1f);
                y += 16;
                for (var line : font.split(Component.literal(fact[1]), 406)) {
                    g.drawString(font, line, 506, y, NeonSkin.LABEL, false);
                    y += 11;
                }
                y += 15;
            }
        } else {
            panel(g, 26, 324, "Rules", NeonSkin.Tone.MINT, true);
            panel(g, 366, 566, "What each star gives", NeonSkin.Tone.GOLD, false);
            for (int k = 0; k < StarRules.MOST.length; k++) {
                String name = StarRules.NAMES.get(k);
                g.drawString(font, name, 448 + k * 94 + (78 - font.width(name)) / 2, TOP + 48, NeonSkin.LABEL, false);
            }
            for (int i = 0; i < StarRules.STARS; i++) {
                NeonSkin.bigHeading(g, "C" + (i + 1), 386, TOP + 73 + i * 42, 1.2f);
                com.cobbleserverutils.client.ConstellationScreen.star(g, "lit", 408, TOP + 64 + i * 42, 28);
            }
        }
        for (var label : labels) labels(g, label);
        if (edited()) text(g, "Not saved yet", 566, 498, NeonSkin.Tone.GOLD.color, 90);
    }
}
