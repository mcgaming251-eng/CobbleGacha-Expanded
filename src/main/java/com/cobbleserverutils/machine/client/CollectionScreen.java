package com.cobbleserverutils.machine.client;

import com.cobbleserverutils.client.NeonSkin;
import com.cobbleserverutils.economy.WishKind27;
import com.cobbleserverutils.machine.MachineWire;
import com.cobbleserverutils.mode.CollectionRules;
import java.util.ArrayList;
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
    private static final int SWITCH_Y = 76, SWITCH_W = 300, SWITCH_H = 48, TRACK_Y = 192, TABLE = 278, ROW = 34;
    private static final int[] COLUMN = {92, 182, 272, 362, 452, 860};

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
            new Part("Each generation", "The same rewards for each of the nine generations.", d -> d.generations));
    private static final List<Cell> CELLS = List.of(
            new Cell("Cards %", "The share of the cards a player needs. 0 switches the step off.", 0, 100, s -> s.percent, (s, v) -> s.percent = v),
            new Cell("Pulls %", "The share of this collection's pulls that the step gives. All steps together can give 100.", 0, 100, s -> s.share, (s, v) -> s.share = v),
            new Cell("Wishlight", "Extra Wishlight.", 0, CollectionRules.MOST_EXTRA, s -> s.light, (s, v) -> s.light = v),
            new Cell("Wishprism", "Extra Wishprism.", 0, CollectionRules.MOST_EXTRA, s -> s.prism, (s, v) -> s.prism = v));

    private CollectionRules.Data saved, draft;
    private int part;
    private String sentFor = "";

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
        request.action = sentFor = action;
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
        }
        init();
    }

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
                    g.drawString(font, option.name, getX() + 14, getY() + 11, NeonSkin.BODY, false);
                    g.drawString(font, NeonSkin.fit(font, option.about, getWidth() - 66), getX() + 14, getY() + 27, NeonSkin.LABEL, false);
                    ServerSettingsScreen.toggle(g, on, getX() + getWidth() - 42, getY() + 15);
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
        var track = track();
        button(492, TRACK_Y, 130, track.on ? "In use" : "Not in use", "Whether this collection gives rewards.", () -> {
            track.on = !track.on;
            init();
        });
        button(628, TRACK_Y, 146, WishKind27.parse(track.wish).label, "The kind of wish the pulls are paid in. Click for the next kind.", () -> {
            track.wish = CollectionRules.WISHES.get((CollectionRules.WISHES.indexOf(track.wish) + 1) % CollectionRules.WISHES.size());
            init();
        });
        number(862, TRACK_Y, 70, "Pulls", "The most pulls this collection gives, with every card collected.", 0, CollectionRules.MOST_PULLS, track.pulls, value -> track.pulls = value);
        for (int i = 0; i < CollectionRules.STEPS; i++) {
            var step = track.steps.get(i);
            int y = TABLE + i * ROW;
            for (int c = 0; c < CELLS.size(); c++) {
                var cell = CELLS.get(c);
                number(COLUMN[c], y, 76, cell.name, cell.about, cell.min, cell.max, cell.get.applyAsInt(step), value -> cell.set.accept(step, value));
            }
            var item = addRenderableWidget(NeonSkin.field(font, COLUMN[4] + 26, y, 372, 23, Component.literal("Item")));
            item.setMaxLength(120);
            item.setHint(Component.literal("No item, or an id such as minecraft:diamond").withColor(NeonSkin.OFF & 0xffffff));
            item.setValue(step.item);
            item.setResponder(text -> step.item = text.strip());
            help.add(item, "Item", "An item that comes with the step. Leave it empty for none.");
            number(COLUMN[5], y, 72, "Amount", "How many of the item.", 1, CollectionRules.MOST_ITEMS, step.count, value -> step.count = value);
        }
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

    private static String more(int i) {
        return switch (i) {
            case 0 -> " Switched off, everyone sees every card in colour and there are no rewards.";
            case 2 -> " All companions of every supported mod together give the full amount. Cards that no banner gives are left out.";
            case 3 -> " Traded Pokémon do not count. Pokémon a player already has are added when they open the gallery.";
            case 4 -> " A companion counts once she belongs to the player in the world.";
            default -> "";
        };
    }

    private void number(int x, int y, int width, String name, String about, int min, int max, int value, java.util.function.IntConsumer set) {
        EditBox box = addRenderableWidget(NeonSkin.number(font, x, y, width, 23, Component.literal(name), min, max));
        box.setMaxLength(5);
        box.setFilter(text -> text.matches("\\d*"));
        box.setValue(String.valueOf(value));
        // An empty box counts as the lowest number until something is typed.
        box.setResponder(text -> set.accept(text.isEmpty() ? min : Integer.parseInt(text)));
        help.add(box, name, about + " From " + min + " to " + max + ".");
    }

    // ------------------------------------------------------------------ drawing

    @Override protected void draw(GuiGraphics g) {
        if (draft == null) return;
        NeonSkin.card(g, 26, 222, 906, 244, NeonSkin.Tone.GOLD);
        g.drawString(font, "Pulls in all", 786, TRACK_Y + 8, NeonSkin.LABEL, false);
        String[] heads = {"Step", "Cards %", "Pulls %", "Wishlight", "Wishprism", "Item", "Amount"};
        int[] at = {44, COLUMN[0], COLUMN[1], COLUMN[2], COLUMN[3], COLUMN[4] + 26, COLUMN[5]};
        for (int i = 0; i < heads.length; i++) g.drawString(font, heads[i], at[i], TABLE - 18, NeonSkin.LABEL, false);
        NeonSkin.heading(g, PARTS.get(part).name, 44, 234, NeonSkin.Tone.GOLD.color);
        var track = track();
        for (int i = 0; i < CollectionRules.STEPS; i++) {
            var step = track.steps.get(i);
            int y = TABLE + i * ROW;
            g.drawString(font, String.valueOf(i + 1), 50, y + 8, step.percent > 0 ? NeonSkin.BODY : NeonSkin.OFF, false);
            var id = step.item.isEmpty() ? null : ResourceLocation.tryParse(step.item);
            if (id != null && BuiltInRegistries.ITEM.containsKey(id)) g.renderItem(new ItemStack(BuiltInRegistries.ITEM.get(id)), COLUMN[4] + 4, y + 3);
        }
        var parts = new ArrayList<String>();
        int share = 0;
        for (int i = 0; i < CollectionRules.STEPS; i++) if (track.steps.get(i).percent > 0) {
            share += track.steps.get(i).share;
            parts.add(track.steps.get(i).percent + "% gives " + CollectionRules.pulls(track, i, track.pulls));
        }
        String sum = parts.isEmpty() ? "No step is in use." : "With every card: " + String.join(", ", parts) + " pulls.";
        if (share != 100 && !parts.isEmpty()) sum = "The steps give " + share + "% of the pulls. " + sum;
        g.drawString(font, NeonSkin.fit(font, sum, 870), 44, TABLE + CollectionRules.STEPS * ROW + 2, share > 100 ? NeonSkin.Tone.RED.color : NeonSkin.BODY, false);
    }
}
