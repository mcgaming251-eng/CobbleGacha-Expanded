package com.cobbleserverutils.machine.client;

import com.cobbleserverutils.client.NeonSkin;
import com.cobbleserverutils.economy.WishKind27;
import com.cobbleserverutils.machine.MachineWire;
import com.cobbleserverutils.mode.CardCollection;
import com.cobbleserverutils.mode.CollectionRules;
import java.util.List;
import java.util.function.BiConsumer;
import java.util.function.ObjIntConsumer;
import java.util.function.Predicate;
import java.util.function.ToIntFunction;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;

/** The card collection's settings: what counts, and what collecting gives. */
public final class CollectionScreen extends AdminScreenBase {
    private static final int SWITCH_Y = 76, SWITCH_W = 300, SWITCH_H = 40, TRACK_Y = 182, BOX = 210, TABLE = 294, ROW = 28;
    private static final int[] COLUMN = {112, 206, 290, 374, 458, 842};

    private record Switch(String name, String about, Predicate<CollectionRules.Data> get, BiConsumer<CollectionRules.Data, Boolean> set) {}
    private record Part(String name, String about, java.util.function.Function<CollectionRules.Data, CollectionRules.Track> get) {}
    private record Cell(String name, String about, int min, int max, ToIntFunction<CollectionRules.Step> get, ObjIntConsumer<CollectionRules.Step> set) {}

    private static final List<Switch> SWITCHES = List.of(
            new Switch("Locked cards", "Cards stay grey until the player has them.", d -> d.locked, (d, v) -> d.locked = v),
            new Switch("Collection rewards", "Players claim pulls for filling their gallery.", d -> d.rewards, (d, v) -> d.rewards = v),
            new Switch("Scale with cards", "Fewer mods or cards give fewer pulls.", d -> d.scale, (d, v) -> d.scale = v),
            new Switch("Count other Pokémon", "Caught, hatched and evolved ones count too.", d -> d.outsidePokemon, (d, v) -> d.outsidePokemon = v),
            new Switch("Count other companions", "Tamed and crafted ones count too.", d -> d.outsideCompanions, (d, v) -> d.outsideCompanions = v),
            new Switch("Tell players", "A chat message when a reward is ready.", d -> d.notify, (d, v) -> d.notify = v));
    private static final List<Part> PARTS = List.of(
            new Part("Companions", "All companions of the installed mods.", d -> d.companions),
            new Part("Whole Pokédex", "Every species, also those of add-ons.", d -> d.pokemon),
            new Part("Legendaries", "Legendary and mythical Pokémon, each with a reward of its own.", d -> null),
            new Part("Regions", "Every Pokémon from Kanto to Paldea, each with a reward of its own.", d -> null));
    private static final List<Cell> CELLS = List.of(
            new Cell("Cards in %", "How much of this collection a player needs for the reward. 0 switches the row off.", 0, 100, s -> s.percent, (s, v) -> s.percent = v),
            new Cell("Pulls", "How many pulls the reward gives.", 0, CollectionRules.MOST_PULLS, s -> s.pulls, (s, v) -> s.pulls = v),
            new Cell("Wishlight", "Extra Wishlight.", 0, CollectionRules.MOST_EXTRA, s -> s.light, (s, v) -> s.light = v),
            new Cell("Wishprism", "Extra Wishprism.", 0, CollectionRules.MOST_EXTRA, s -> s.prism, (s, v) -> s.prism = v));

    /** From here on, every card has a reward of its own: first the legendaries, then the regions. */
    private static final int SINGLES = 2;

    private CollectionRules.Data saved, draft;
    private int part;
    /** The pulls of each reward and of all of them; changing one changes the other. */
    private final EditBox[] pulls = new EditBox[CollectionRules.STEPS];
    private EditBox all;
    private boolean following;

    private CollectionScreen(Screen parent) { super("Card collection", parent); }

    public static void open() {
        var mc = Minecraft.getInstance();
        var screen = new CollectionScreen(mc.screen);
        mc.setScreen(screen);
        screen.send("COLLECTION_SETTINGS");
    }

    @Override protected String subtitle() { return "What fills a player's gallery, and what they get for it."; }

    private void send(String action) {
        var request = new MachineWire.Request();
        request.action = action;
        if (action.equals("COLLECTION_SAVE")) request.collection = draft;
        waiting = true;
        sent = System.currentTimeMillis();
        MachineScreen.sender.accept(request);
    }

    void update(MachineWire.View view) {
        waiting = false;
        message = view.message;
        if (view.collection != null && view.collection.settings != null) {
            saved = view.collection.settings;
            draft = copy(saved);
            goals = view.collection.goals;
        }
        init();
    }

    private List<CardCollection.Goal> goals = List.of();

    /** Tells an administrator why players may see smaller numbers than the ones on this page. */
    private String here() {
        String[] ids = {"COMPANIONS", "POKEMON", "LEGENDARIES", "GEN"};
        var shown = goals.stream().filter(goal -> goal.id.startsWith(ids[part])).toList();
        if (part >= SINGLES) return shown.isEmpty() ? "" : "Saved settings: " + shown.stream().mapToInt(goal -> goal.cards).sum() + " of them can be had on this server, for " + shown.stream().mapToInt(goal -> goal.pulls).sum() + " pulls together.";
        if (!draft.scale || shown.isEmpty()) return "";
        int least = shown.stream().mapToInt(goal -> goal.pulls).min().orElse(0), most = shown.stream().mapToInt(goal -> goal.pulls).max().orElse(0);
        if (least >= PARTS.get(part).get.apply(saved).pulls) return "";
        return "Saved settings give " + (least == most ? "" + most : least + " to " + most) + " pulls on this server, because it does not have every card. See \"Scale with cards\".";
    }

    private CollectionRules.Each each() { return part == SINGLES ? draft.legendary : draft.species; }
    private static CollectionRules.Data copy(CollectionRules.Data data) { return MachineWire.JSON.fromJson(MachineWire.JSON.toJson(data), CollectionRules.Data.class); }
    private CollectionRules.Track track() { return PARTS.get(part).get.apply(draft); }

    // ------------------------------------------------------------------ the controls

    @Override protected void layout() {
        button(812, 20, 120, "Back", this::onClose);
        if (draft == null) return;
        for (int i = 0; i < SWITCHES.size(); i++) {
            var option = SWITCHES.get(i);
            var row = addRenderableWidget(new Button(26 + i % 3 * (SWITCH_W + 3), SWITCH_Y + i / 3 * (SWITCH_H + 4), SWITCH_W, SWITCH_H, Component.literal(option.name), b -> {
                if (!waiting) option.set.accept(draft, !option.get.test(draft));
            }, s -> s.get()) {
                @Override protected void renderWidget(GuiGraphics g, int mx, int my, float dt) {
                    boolean on = option.get.test(draft);
                    NeonSkin.row(g, getX(), getY(), getWidth(), getHeight(), on ? NeonSkin.Tone.MINT : NeonSkin.Tone.ICE, isHoveredOrFocused());
                    g.drawString(font, option.name, getX() + 14, getY() + 8, NeonSkin.BODY, false);
                    g.drawString(font, NeonSkin.fit(font, option.about, getWidth() - 66), getX() + 14, getY() + 23, NeonSkin.LABEL, false);
                    ServerSettingsScreen.toggle(g, on, getX() + getWidth() - 42, getY() + 11);
                }
            });
            help.add(row, option.name, option.about + more(i));
        }
        for (int i = 0; i < PARTS.size(); i++) {
            int at = i;
            button(26 + i * 152, TRACK_Y, 146, (i == part ? "> " : "") + PARTS.get(i).name, PARTS.get(i).about, () -> {
                part = at;
                init();
            });
        }
        if (part >= SINGLES) {
            singles();
            foot();
            return;
        }
        var track = track();
        button(306, BOX + 9, 124, track.on ? "Rewards: on" : "Rewards: off", "Whether this collection gives rewards at all.", () -> {
            track.on = !track.on;
            init();
        });
        button(438, BOX + 9, 190, "Pays: " + WishKind27.parse(track.wish).label, "The kind of wish the pulls are paid in. Click for the next kind.", () -> {
            track.wish = CollectionRules.WISHES.get((CollectionRules.WISHES.indexOf(track.wish) + 1) % CollectionRules.WISHES.size());
            init();
        });
        all = number(842, BOX + 9, 72, "Pulls in all", "What all rewards below give together. A new number is spread over them.", 0, CollectionRules.MOST_PULLS, track.pulls, value -> {
            if (following) return;
            CollectionRules.spread(track, value);
            follow(() -> {
                for (int i = 0; i < pulls.length; i++) pulls[i].setValue(String.valueOf(track.steps.get(i).pulls));
            });
        });
        for (int i = 0; i < CollectionRules.STEPS; i++) {
            var step = track.steps.get(i);
            int y = TABLE + i * ROW;
            for (int c = 0; c < CELLS.size(); c++) {
                var cell = CELLS.get(c);
                var box = number(COLUMN[c], y, 76, cell.name, cell.about, cell.min, cell.max, cell.get.applyAsInt(step), value -> {
                    if (following) return;
                    cell.set.accept(step, value);
                    sum();
                });
                if (c == 1) pulls[i] = box;
            }
            var item = addRenderableWidget(NeonSkin.field(font, COLUMN[4] + 26, y, 346, 23, Component.literal("Item")));
            item.setMaxLength(120);
            item.setHint(Component.literal("No item, or an id such as minecraft:diamond").withColor(NeonSkin.OFF & 0xffffff));
            item.setValue(step.item);
            item.setResponder(text -> step.item = text.strip());
            help.add(item, "Item", "An item that comes with the reward. Leave it empty for none.");
            number(COLUMN[5], y, 72, "Amount", "How many of the item.", 1, CollectionRules.MOST_ITEMS, step.count, value -> step.count = value);
        }
        foot();
    }

    /** One reward for every card, so there is one row of boxes instead of a table. */
    private void singles() {
        var each = each();
        boolean region = part > SINGLES;
        String one = region ? "Pokémon" : "legendary";
        button(306, BOX + 9, 124, each.on ? "Rewards: on" : "Rewards: off", "Whether " + (region ? "the Pokémon of the regions" : "legendaries") + " give rewards at all.", () -> {
            each.on = !each.on;
            init();
        });
        button(438, BOX + 9, 190, "Pays: " + WishKind27.parse(each.wish).label, "The kind of wish the pulls are paid in. Click for the next kind.", () -> {
            each.wish = CollectionRules.WISHES.get((CollectionRules.WISHES.indexOf(each.wish) + 1) % CollectionRules.WISHES.size());
            init();
        });
        number(842, BOX + 9, 72, region ? "Pulls at most for a region" : "Pulls at most", "Once a player has claimed this many" + (region ? " in a region, its remaining Pokémon" : ", the remaining legendaries") + " give no more pulls.", 0, CollectionRules.MOST_PULLS, each.most, value -> each.most = value);
        number(COLUMN[1], TABLE, 76, "Pulls", "How many pulls each " + one + " gives.", 0, CollectionRules.MOST_PULLS, each.pulls, value -> each.pulls = value);
        number(COLUMN[2], TABLE, 76, "Wishlight", "Extra Wishlight for each " + one + ".", 0, CollectionRules.MOST_EXTRA, each.light, value -> each.light = value);
        number(COLUMN[3], TABLE, 76, "Wishprism", "Extra Wishprism for each " + one + ".", 0, CollectionRules.MOST_EXTRA, each.prism, value -> each.prism = value);
        var item = addRenderableWidget(NeonSkin.field(font, COLUMN[4] + 26, TABLE, 346, 23, Component.literal("Item")));
        item.setMaxLength(120);
        item.setHint(Component.literal("No item, or an id such as minecraft:diamond").withColor(NeonSkin.OFF & 0xffffff));
        item.setValue(each.item);
        item.setResponder(text -> each.item = text.strip());
        help.add(item, "Item", "An item that comes with every " + one + ". Leave it empty for none.");
        number(COLUMN[5], TABLE, 72, "Amount", "How many of the item.", 1, CollectionRules.MOST_ITEMS, each.count, value -> each.count = value);
    }

    private void foot() {
        button(26, 490, 150, "Usual settings", "Fills in the settings the mod comes with. Nothing changes until you save.", () -> {
            draft = new CollectionRules.Data();
            CollectionRules.validate(draft);
            init();
        });
        button(660, 490, 124, "Undo changes", "Go back to what is saved on the server.", () -> {
            draft = copy(saved);
            message = "";
            init();
        });
        button(792, 490, 140, "Save settings", "Apply these settings to the server now.", () -> {
            try {
                CollectionRules.validate(draft);
                send("COLLECTION_SAVE");
            } catch (IllegalArgumentException wrong) {
                message = wrong.getMessage();
            }
        });
    }

    private void follow(Runnable change) {
        following = true;
        try {
            change.run();
        } finally {
            following = false;
        }
    }

    private void sum() {
        var track = track();
        track.pulls = track.steps.stream().filter(step -> step.percent > 0).mapToInt(step -> step.pulls).sum();
        follow(() -> all.setValue(String.valueOf(track.pulls)));
    }

    private static String more(int i) {
        return switch (i) {
            case 0 -> " Switched off, everyone sees every card in colour and there are no rewards.";
            case 2 -> " All companions of every supported mod together give the full amount. Cards that no banner gives are left out.";
            case 3 -> " Traded Pokémon do not count. Pokémon a player already has are added when they open the gallery.";
            case 4 -> " A companion counts once she belongs to the player in the world.";
            default -> "";
        };
    }

    private EditBox number(int x, int y, int width, String name, String about, int min, int max, int value, java.util.function.IntConsumer set) {
        EditBox box = addRenderableWidget(NeonSkin.number(font, x, y, width, 23, Component.literal(name), min, max));
        box.setMaxLength(5);
        box.setFilter(text -> text.matches("\\d*"));
        box.setValue(String.valueOf(value));
        // An empty box counts as the lowest number until something is typed.
        box.setResponder(text -> set.accept(text.isEmpty() ? min : Integer.parseInt(text)));
        help.add(box, name, about + " From " + min + " to " + max + ".");
        return box;
    }

    // ------------------------------------------------------------------ drawing

    @Override protected void draw(GuiGraphics g) {
        if (draft == null) return;
        g.drawString(font, "Choose which rewards to edit", 26, TRACK_Y - 12, NeonSkin.Tone.GOLD.color, false);
        NeonSkin.card(g, 26, BOX, 906, 252, NeonSkin.Tone.GOLD);
        NeonSkin.heading(g, "Rewards: " + PARTS.get(part).name, 44, BOX + 15, NeonSkin.Tone.GOLD.color);
        boolean singles = part >= SINGLES;
        String sum = part > SINGLES ? "Pulls at most per region" : singles ? "Pulls at most" : "Pulls in all";
        g.drawString(font, sum, 834 - font.width(sum), BOX + 17, NeonSkin.LABEL, false);
        g.drawString(font, NeonSkin.fit(font, PARTS.get(part).about + (singles ? "" : " Each row below is one reward that a player can claim."), 870), 44, BOX + 39, NeonSkin.LABEL, false);
        // What a player needs stands apart from what the player gets for it.
        if (!singles) group(g, "Player needs", COLUMN[0], COLUMN[0] + 76, NeonSkin.Tone.ICE.color);
        group(g, singles ? part > SINGLES ? "Player gets for each Pokémon" : "Player gets for each legendary" : "Player gets", COLUMN[1], 914, NeonSkin.Tone.MINT.color);
        String[] heads = {"Cards in %", "Pulls", "Wishlight", "Wishprism", "Item", "Amount"};
        for (int i = singles ? 1 : 0; i < heads.length; i++) g.drawString(font, heads[i], COLUMN[i] + (i == 4 ? 26 : 0), TABLE - 11, NeonSkin.LABEL, false);
        if (singles) {
            g.drawString(font, part > SINGLES ? "Each one" : "Each legendary", 44, TABLE + 8, NeonSkin.BODY, false);
            item(g, each().item, TABLE);
            g.drawString(font, NeonSkin.fit(font, here(), 870), 44, TABLE + ROW + 8, NeonSkin.Tone.GOLD.color, false);
            return;
        }
        var track = track();
        for (int i = 0; i < CollectionRules.STEPS; i++) {
            var step = track.steps.get(i);
            int y = TABLE + i * ROW;
            g.drawString(font, step.percent > 0 ? "Reward " + (i + 1) : "Not used", 44, y + 8, step.percent > 0 ? NeonSkin.BODY : NeonSkin.OFF, false);
            item(g, step.item, y);
        }
        g.drawString(font, NeonSkin.fit(font, here(), 870), 44, TABLE + CollectionRules.STEPS * ROW + 4, NeonSkin.Tone.GOLD.color, false);
    }

    private static void item(GuiGraphics g, String name, int y) {
        var id = name.isEmpty() ? null : ResourceLocation.tryParse(name);
        if (id != null && BuiltInRegistries.ITEM.containsKey(id)) g.renderItem(new ItemStack(BuiltInRegistries.ITEM.get(id)), COLUMN[4] + 4, y + 3);
    }

    private void group(GuiGraphics g, String name, int from, int to, int color) {
        g.drawString(font, name, from, TABLE - 26, color, false);
        g.fill(from, TABLE - 15, to, TABLE - 14, color & 0xffffff | 0x80000000);
    }
}
