package com.cobbleserverutils.client;

import static com.cobbleserverutils.client.ResonanceKit.*;

import com.cobbleserverutils.economy.WishKind27;
import com.cobbleserverutils.machine.MachineWire;
import com.cobbleserverutils.machine.client.CollectionScreen;
import com.cobbleserverutils.machine.client.MachineScreen;
import com.cobbleserverutils.mode.CardCollection;
import com.cobbleserverutils.mode.CompanionRewards;
import com.cobbleserverutils.mode.GachaProfiles;
import com.mojang.blaze3d.systems.RenderSystem;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.function.IntConsumer;
import net.minecraft.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import org.lwjgl.glfw.GLFW;

/**
 * GPT's card gallery: every species as a foil card with its live model, the 171 designs, the companions that can be won,
 * and the player's favourites. Where the server has the collection switched on, cards are grey until the player has them,
 * and one more page hands out the rewards.
 */
public final class CardGallery extends Screen {
    private enum Tab { POKEMON("Pokémon", "line_cards"), COMPANIONS("Companions", "line_heart"), DESIGNS("Designs", "line_frame"), FAVORITES("Favorites", "line_star"), REWARDS("Rewards", "rewards");
        final String label, icon;
        Tab(String label, String icon) { this.label = label; this.icon = icon; }
    }
    private enum Sort { FEATURED("Featured"), NUMBER("Number"), NAME("Name A-Z"), POWER("Base stat total");
        final String label;
        Sort(String label) { this.label = label; }
    }
    private enum Show { ALL("All cards"), OWNED("Collected"), MISSING("Missing");
        final String label;
        Show(String label) { this.label = label; }
    }
    private enum Open { NONE, TYPES, GENERATION, SORT, SHOW, CARD }

    /** One card. stats, types and generation are only known for Pokemon, and from is the mod of a companion. */
    private static final class Card {
        final String key, name, design, from;
        final int number, generation, place;
        final List<String> types;
        final int[] stats;
        private final ItemStack companion;
        private final String species;
        private PrismCard art;
        private Object portrait;

        Card(String key, String name, String design, String from, int number, int generation, List<String> types, int[] stats, ItemStack companion, String species) {
            this.key = key;
            this.name = name;
            this.design = design;
            this.from = from;
            this.number = number;
            this.generation = generation;
            this.types = types;
            this.stats = stats;
            this.companion = companion;
            this.species = species;
            place = PrismArt.fronts().indexOf(design);
        }

        boolean pokemon() { return species != null; }
        boolean companion() { return companion != null; }
        String finish() { return DESIGNS.get(place)[0]; }
        String scene() { return DESIGNS.get(place)[1]; }
        int total() { return stats == null ? 0 : Arrays.stream(stats).sum(); }
        String serial() { return companion() ? "#" + pad(number, 3) : pokemon() ? "#" + pad(number, 4) : pad(number, 3) + " / " + PrismArt.fronts().size(); }

        /** The Pokemon itself, for small pictures. */
        Object portrait() {
            if (portrait == null && pokemon()) portrait = CardDex.stack(species);
            return portrait;
        }

        PrismCard art() {
            if (art != null) return art;
            if (companion()) return art = new PrismCard(companion, design, new PrismCard.Print(serial(), from.toUpperCase(Locale.ROOT), null, scene(), finish()));
            Object stack = pokemon() ? CardDex.stack(species) : null;
            String label = pokemon() ? generation == 0 ? "PRISM" : "GEN " + ROMAN[generation] : "PRISM";
            return art = new PrismCard(name, design, types.stream().mapToInt(PackTable.TYPES::indexOf).toArray(), stack, new PrismCard.Print(serial(), label, stats, scene(), finish()));
        }
    }

    /** A card as a picture. Those in the rows are painted once and then only while they are pointed at. */
    private static final class Face {
        final CardFace picture = new CardFace();
        final long born = Util.getMillis();
        int size, paints;
        /** When the picture was first ready; it then fades in. */
        long ready;
        float lean;
        boolean stale;
    }

    private static final String[] ROMAN = {"", "I", "II", "III", "IV", "V", "VI", "VII", "VIII", "IX"};
    /** GPT's order for the first page: Eevee, Charizard, Greninja, Gengar, Sprigatito and so on. */
    private static final List<Integer> FEATURED = List.of(133, 6, 658, 94, 906, 144, 25, 448, 282, 384, 700, 151, 9, 248, 149, 1, 393, 197, 196, 150);
    private static final List<String> BY_NAME = PackTable.TYPES.stream().sorted().toList();
    /** The finish and the landscape of each design, in the order of their numbers. */
    private static List<String[]> DESIGNS = List.of();
    private static final String BACKDROP = "gallery.jpg";
    private static final float TOP = 108, FOOT = 828;
    private static final int FIELD = 0xffc9dbee;

    /** Kept while the game runs, as the place in a long list is easily lost. */
    private static Tab tab;
    private static Sort sort = Sort.FEATURED;
    private static Show show = Show.ALL;
    /** The label of the special group that is shown, or nothing. */
    private static String group = "";
    /** What the server last said about this player's collection. */
    private static CardCollection.Page book;
    private static Set<String> owned = Set.of(), beyond = Set.of();
    private static String goal = "";
    /** The shown page of the rewards that each have a card, and how many pages there are. */
    private static int leaf, leaves = 1;
    private static java.lang.ref.WeakReference<Object> server = new java.lang.ref.WeakReference<>(null);
    private static boolean dense;
    private static Set<String> favourites;

    private final Screen parent;
    private final List<WishHud30.Hit> hits = new ArrayList<>();
    private final Map<Tab, List<Card>> cards = new HashMap<>();
    private final Map<String, Face> faces = new HashMap<>();
    private final List<String> chosenTypes = new ArrayList<>();
    private List<Card> found = List.of();
    private Page layout = Page.of(1600, 900);
    private int focus, page, generation;
    private Open open = Open.NONE;
    private EditBox search;
    private boolean typing, asked;
    private String said = "";
    private long claiming;
    private Face hero;
    /** The large card chosen before, shown until the new one is painted. */
    private Face leaving;
    private Card shown, pointed;
    private Set<String> wanted = Set.of();
    /** The species by their key, looked up once for the rewards. */
    private Map<String, Card> dexed;
    private long opened = Util.getMillis(), changed = opened, popped;
    private float gridX, gridY, cardW, cardH, gapX, gapY;

    private CardGallery(Screen parent) {
        super(Component.literal("Card Gallery"));
        this.parent = parent;
    }

    /** Items have no cards here, so a server with nothing but items has no gallery. */
    static boolean available() { return WishClient27.pokemonMode() || WishClient27.companionMode(); }

    static void open() {
        var client = Minecraft.getInstance();
        client.setScreen(new CardGallery(client.screen));
    }

    // ------------------------------------------------------------------ the collection

    private static void ask(String action, String id) {
        var request = new MachineWire.Request();
        request.action = action;
        request.id = id;
        MachineScreen.sender.accept(request);
    }

    /** The server's answer, also after the settings were changed. */
    public static void accept(MachineWire.View view) {
        follow();
        if (view.collection != null) {
            book = view.collection;
            book.goals.forEach(CardCollection.Goal::unpack);
            owned = new HashSet<>(book.owned);
            beyond = new HashSet<>(book.beyond);
        }
        if (!(Minecraft.getInstance().screen instanceof CardGallery gallery)) return;
        gallery.said = view.message;
        gallery.claiming = 0;
        for (Face face : gallery.faces.values()) face.stale = true;
        gallery.filter(false);
        if (tab == Tab.REWARDS && !gallery.tabs().contains(tab)) gallery.go(gallery.tabs().getFirst());
    }

    /** Forgets the collection of a server that was left. */
    private static void follow() {
        Object connection = Minecraft.getInstance().getConnection();
        if (server.get() == connection) return;
        server = new java.lang.ref.WeakReference<>(connection);
        book = null;
        owned = beyond = Set.of();
    }

    private static boolean collecting() { return book != null && book.locked; }
    private static boolean locked(Card card) { return collecting() && (card.pokemon() || card.companion()) && !owned.contains(card.key); }
    private static int ready(CardCollection.Goal goal) { return (int) goal.prizes.stream().filter(goal::ready).count(); }

    private static String pad(int number, int digits) { return String.format(Locale.ROOT, "%0" + digits + "d", number); }

    // ------------------------------------------------------------------ the cards

    private List<Tab> tabs() {
        var tabs = new ArrayList<Tab>();
        if (WishClient27.pokemonMode()) tabs.add(Tab.POKEMON);
        if (WishClient27.companionMode()) tabs.add(Tab.COMPANIONS);
        if (WishClient27.pokemonMode()) tabs.add(Tab.DESIGNS);
        tabs.add(Tab.FAVORITES);
        if (book != null && book.rewards && !book.goals.isEmpty()) tabs.add(Tab.REWARDS);
        return tabs;
    }

    private List<Card> all(Tab of) {
        var known = cards.get(of);
        if (known != null) return known;
        List<Card> all;
        try {
            all = switch (of) {
                case POKEMON -> species();
                case COMPANIONS -> companions();
                case DESIGNS -> designs();
                case REWARDS -> List.of();
                case FAVORITES -> {
                    var every = new ArrayList<Card>();
                    for (Tab other : tabs()) if (other != Tab.FAVORITES) every.addAll(all(other));
                    yield every;
                }
            };
        } catch (RuntimeException | LinkageError failure) {
            System.err.println("[CobbleGacha] The gallery could not list its " + of.label + ": " + failure);
            all = List.of();
        }
        cards.put(of, all);
        return all;
    }

    private static List<Card> species() {
        var all = new ArrayList<Card>();
        for (var mon : CardDex.all()) {
            String design = PackTable.key(mon.types());
            // A type that an addon made up has no design.
            if (design != null && PrismArt.fronts().contains(design)) all.add(new Card("p:" + mon.id(), mon.name(), design, "", mon.number(), mon.generation(), mon.types(), mon.stats(), null, mon.id()));
        }
        return all;
    }

    private static List<Card> designs() {
        var all = new ArrayList<Card>();
        for (String design : PrismArt.fronts()) {
            var types = new ArrayList<>(List.of(design.split("_")));
            types.sort(Comparator.comparing(PackTable.TYPES::indexOf));
            all.add(new Card("d:" + design, String.join(" / ", types.stream().map(CardGallery::capital).toList()), design, "", all.size() + 1, 0, types, null, null, null));
        }
        return all;
    }

    private static List<Card> companions() {
        var all = new ArrayList<Card>();
        var seen = new HashSet<String>();
        for (var item : GachaProfiles.companionRewards()) {
            var stack = new ItemStack(BuiltInRegistries.ITEM.get(item));
            var id = CompanionRewards.entityId(stack);
            if (id == null || !seen.add(id.toString())) continue;
            String mod = switch (id.getNamespace()) {
                case "gachawaifus" -> "Gacha Waifus";
                case "touhou_little_maid" -> "Touhou Maid";
                case "waifucraft" -> "WaifuCraft";
                default -> "Evo Waifu";
            };
            all.add(new Card("c:" + id, CompanionRewards.name(stack).getString(), PrismCard.companionDesign(id.toString()), mod, all.size() + 1, 0, List.of(), null, stack, null));
        }
        return all;
    }

    private static String capital(String word) { return word.isEmpty() ? word : word.substring(0, 1).toUpperCase(Locale.ROOT) + word.substring(1); }

    private static Set<String> favourites() {
        if (favourites == null) {
            favourites = new LinkedHashSet<>(List.of(UiStyle36.value("favouriteCards", "").split(",")));
            favourites.remove("");
        }
        return favourites;
    }

    private static boolean foil() { return !"off".equals(UiStyle36.value("cardFoil", "on")); }

    private void favour(Card card) {
        if (card == null) return;
        if (!favourites().remove(card.key)) favourites().add(card.key);
        UiStyle36.put("favouriteCards", String.join(",", favourites()));
        UiStyle36.write();
        if (tab == Tab.FAVORITES && open != Open.CARD) filter(false);
    }

    private static boolean loved(Card card) { return favourites().contains(card.key); }
    private long lovedHere() { return all(Tab.FAVORITES).stream().filter(CardGallery::loved).count(); }

    private int rank(Card card) {
        if (!card.pokemon()) return 1_000_000 + card.number;
        int at = card.key.startsWith("p:cobblemon:") ? FEATURED.indexOf(card.number) : -1;
        return at >= 0 ? at : card.number + 50;
    }

    private void filter(boolean first) {
        String[] words = search == null ? new String[0] : search.getValue().toLowerCase(Locale.ROOT).replaceAll("^\\s*#", "").strip().split("\\s+");
        Comparator<Card> order = switch (sort) {
            case FEATURED -> Comparator.comparingInt(this::rank);
            case NUMBER -> Comparator.comparingInt(card -> card.number);
            case NAME -> Comparator.comparing(card -> card.name, String.CASE_INSENSITIVE_ORDER);
            case POWER -> Comparator.comparingInt(card -> -card.total());
        };
        found = all(tab).stream().filter(card -> {
            if (!group.isEmpty() && grouping() && !book.groups.get(group).contains(card.key)) return false;
            if (filtering() && show != Show.ALL && locked(card) != (show == Show.MISSING)) return false;
            if (tab == Tab.FAVORITES && !loved(card) || generation != 0 && card.generation != generation || !card.types.containsAll(chosenTypes)) return false;
            String text = (card.name + " " + String.join(" ", card.types) + " " + card.scene() + " " + card.finish() + " " + card.from).toLowerCase(Locale.ROOT);
            for (String word : words) if (word.matches("\\d{1,6}") ? card.number != Integer.parseInt(word) : !text.contains(word)) return false;
            return true;
        }).sorted(order).toList();
        if (first) focus = 0;
        focus = Math.clamp(focus, 0, Math.max(0, found.size() - 1));
        turn(focus / per());
    }

    /** Whether the list can be narrowed down to what the player has or lacks. */
    /** Whether cards can be picked by their special group; one that this server lacks is forgotten. */
    private static boolean grouping() {
        if (tab != Tab.POKEMON || book == null || book.groups == null || book.groups.isEmpty()) return false;
        if (!book.groups.containsKey(group)) group = "";
        return true;
    }

    private static boolean filtering() { return collecting() && (tab == Tab.POKEMON || tab == Tab.COMPANIONS); }

    private void go(Tab to) {
        tab = to;
        show = Show.ALL;
        group = "";
        said = "";
        chosenTypes.clear();
        generation = 0;
        if (to != Tab.POKEMON && sort != Sort.NAME || sort == Sort.POWER) sort = to == Tab.POKEMON ? Sort.FEATURED : Sort.NUMBER;
        if (search != null) search.setValue("");
        filter(true);
    }

    private static int columns() { return dense ? 7 : 5; }
    private static int per() { return dense ? 21 : 10; }
    private int pages() { return Math.max(1, (found.size() + per() - 1) / per()); }
    private Card focused() { return focus < found.size() ? found.get(focus) : null; }
    private List<Card> onPage() { return found.subList(Math.min(found.size(), page * per()), Math.min(found.size(), (page + 1) * per())); }

    /** Shows a page and forgets the pictures of the cards that are not on it. */
    private void turn(int to) {
        page = Math.clamp(to, 0, pages() - 1);
        var keep = new HashSet<String>();
        for (Card card : onPage()) keep.add(card.key);
        faces.entrySet().removeIf(entry -> {
            if (keep.contains(entry.getKey())) return false;
            entry.getValue().picture.close();
            return true;
        });
    }

    private void select(int at) {
        if (at < 0 || at >= found.size()) return;
        focus = at;
        if (at / per() != page) turn(at / per());
    }

    private void flip(int by) {
        if (tab == Tab.REWARDS) {
            leaf = Math.clamp(leaf + by, 0, leaves - 1);
            return;
        }
        int to = page + by;
        if (to < 0 || to >= pages()) return;
        turn(to);
        focus = to * per();
    }

    private void inspect() { if (focused() != null) pop(Open.CARD); }

    private void pop(Open what) {
        open = open == what ? Open.NONE : what;
        popped = Util.getMillis();
        typing = false;
        if (open == Open.NONE && tab == Tab.FAVORITES) filter(false);
    }

    // ------------------------------------------------------------------ the window

    @Override protected void init() {
        String typed = search == null ? "" : search.getValue();
        search = new EditBox(font, 0, 0, 200, 20, Component.literal("Search the gallery"));
        search.setMaxLength(40);
        search.setValue(typed);
        search.setResponder(text -> filter(true));
        if (DESIGNS.isEmpty()) DESIGNS = PrismArt.lines("designs.txt").stream().map(line -> line.split("\\|", 2)).toList();
        follow();
        if (!tabs().contains(tab)) go(tabs().getFirst());
        else filter(false);
        for (Face face : faces.values()) face.stale = true;
        if (!asked) ask("COLLECTION_OPEN", "");
        asked = true;
    }

    @Override public boolean isPauseScreen() { return false; }
    @Override public void renderBackground(GuiGraphics graphics, int mouseX, int mouseY, float dt) {} // The page paints its own.
    @Override public void onClose() { minecraft.setScreen(parent); }

    @Override public void removed() {
        faces.values().forEach(face -> face.picture.close());
        faces.clear();
        if (hero != null) hero.picture.close();
        if (leaving != null) leaving.picture.close();
        hero = leaving = null;
        shown = null;
        wanted = Set.of();
        PrismArt.keep(Set.of());
    }

    @Override public void render(GuiGraphics graphics, int mouseX, int mouseY, float dt) {
        layout = Page.of(width, height);
        hits.clear();
        MenuMusic.tick();
        begin(graphics, hits, (mouseX - layout.x()) / layout.scale(), (mouseY - layout.y()) / layout.scale());
        place();
        paint(graphics);
        backdrop(graphics);
        var pose = graphics.pose();
        pose.pushPose();
        try {
            pose.translate((float) layout.x(), (float) layout.y(), 0);
            pose.scale((float) layout.scale(), (float) layout.scale(), 1);
            float px = mx, py = my;
            // What lies below an open list or card is not under the pointer.
            if (open != Open.NONE) mx = my = -9999;
            header();
            if (tab == Tab.REWARDS) unfold(opened, 1, this::rewards);
            else {
                unfold(opened, 1, this::stage);
                unfold(opened, 2, this::album);
            }
            footer();
            mx = px;
            my = py;
            popup();
        } finally {
            ResonanceArt.fade = 1;
            graphics.flush();
            pose.popPose();
        }
    }

    private float wide() { return layout.width(); }
    private float albumX() { return .36f * wide() + 16; }
    private float albumEnd() { return wide() - 48; }

    /** Works out the rows of cards, as large as both the width and the height allow. */
    private void place() {
        int columns = columns(), rows = dense ? 3 : 2;
        float all = albumEnd() - albumX(), high = 569;
        gapX = 16;
        gapY = dense ? 17 : 24;
        cardW = Math.min((all - gapX * (columns - 1)) / columns, (high - 22 - gapY * (rows - 1)) / rows * .7f);
        cardH = cardW / .7f;
        // Wide windows spread the cards instead of leaving a gap at the side.
        gapX = (all - cardW * columns) / (columns - 1);
        gridX = albumX();
        gridY = 187 + (high - cardH * rows - gapY * (rows - 1)) / 2;
    }

    private float cardX(int slot) { return gridX + slot % columns() * (cardW + gapX); }
    private float cardY(int slot) { return gridY + slot / columns() * (cardH + gapY); }

    // ------------------------------------------------------------------ painting the cards

    private int pixels(float high) { return (int) Math.clamp(high * layout.scale() * minecraft.getWindow().getGuiScale() * 1.25, 240, 1440) / 24 * 24; }

    private static float heroWidth() { return 387; }

    private void paint(GuiGraphics graphics) {
        boolean still = NeonSkin.still() || !foil();
        Card card = focused();
        if (card != shown) {
            if (hero != null && hero.picture.painted()) {
                if (leaving != null) leaving.picture.close();
                leaving = hero;
            } else if (hero != null) hero.picture.close();
            hero = card == null ? null : new Face();
            shown = card;
            changed = Util.getMillis();
        }
        var here = onPage();
        Card under = null;
        for (int slot = 0; slot < here.size() && open == Open.NONE; slot++) if (over(cardX(slot), cardY(slot), cardW, cardH)) under = here.get(slot);
        if (pointed != null && pointed != under && faces.get(pointed.key) instanceof Face left) left.stale = true;
        pointed = under;

        var need = new LinkedHashSet<>(List.of(BACKDROP, "mask_front.png"));
        if (card != null) need.addAll(card.art().fronts());
        if (under != null) need.addAll(under.art().fronts());
        // A few at a time: all the pictures of a full page would take a quarter of a gigabyte.
        int waiting = 0;
        for (Card other : here) {
            Face face = faces.computeIfAbsent(other.key, key -> new Face());
            if ((face.paints < 2 || face.stale || face.size != pixels(cardH)) && waiting++ < 6) need.addAll(other.art().fronts());
        }
        if (!need.equals(wanted)) {
            wanted = need;
            PrismArt.keep(need);
            need.forEach(PrismArt::get);
        }

        if (card != null) {
            float w = open == Open.CARD ? 330 : heroWidth(), x = open == Open.CARD ? wide() / 2 - 378 : .18f * wide() - w / 2, y = open == Open.CARD ? 215 : 140;
            draw(graphics, card, hero, w / .7f, over(x, y, w, w / .7f) ? (mx - x) / w - .5f : 0, still || locked(card));
        }
        if (leaving != null && (hero == null || hero.picture.painted())) {
            leaving.picture.close();
            leaving = null;
        }
        int painted = 0;
        for (Card other : here) {
            Face face = faces.get(other.key);
            boolean moving = other == under && !still && !locked(other), due = face.paints < 2 || face.stale || face.size != pixels(cardH);
            if (!moving && (!due || painted >= 2)) continue;
            int slot = here.indexOf(other), before = face.paints;
            draw(graphics, other, face, cardH, moving ? (mx - cardX(slot)) / cardW - .5f : 0, !moving);
            if (!moving && face.paints > before) {
                face.stale = false;
                painted++;
            }
        }
    }

    private void draw(GuiGraphics graphics, Card card, Face face, float high, float across, boolean still) {
        PrismCard art = card.art();
        for (String name : art.fronts()) if (PrismArt.get(name) == 0) return;
        if (PrismArt.get("mask_front.png") == 0) return;
        face.lean = still ? 0 : face.lean + (across - face.lean) * (1 - (float) Math.exp(-step * 11));
        face.size = pixels(high);
        face.picture.grey = locked(card);
        art.measure(graphics);
        double age = still ? 4 : (Util.getMillis() - face.born) / 1000d + (face == hero ? 0 : 3);
        face.picture.paint(graphics, face.size, "mask_front.png", () -> art.paintFront(graphics, face.size / 240f, age, face.lean, still, (face == hero ? 5000 : 6000) + Math.floorMod(card.key.hashCode(), 900)));
        if (face.paints++ == 0) face.ready = Util.getMillis();
    }

    /** A painted card around the middle of the given space, turned a little towards the pointer. */
    private void card(Face face, float x, float y, float w, float turn, double alpha) {
        float h = w / .7f;
        var pose = g.pose();
        shapes(false);
        shade(x + 4, y + 10, w - 8, h - 4, .45 * alpha);
        shapesEnd();
        if (face == hero && !face.picture.painted() && leaving != null) face = leaving;
        // A card of the rows comes up softly once its picture is there, instead of popping in.
        double come = !face.picture.painted() ? 0 : face == hero || face == leaving || NeonSkin.still() ? 1 : Math.clamp((Util.getMillis() - face.ready) / 180d, 0, 1);
        if (come < 1) rect(x, y, w, h, 0x0c1b34, .7 * (1 - come));
        if (come == 0) return;
        alpha *= come;
        double lean = face.lean * .55 + turn;
        pose.pushPose();
        pose.translate(x + w / 2, y + h / 2, 0);
        face.picture.show(g, w * Math.cos(lean), h, Math.sin(lean) * .33, alpha * ResonanceArt.fade);
        if (!NeonSkin.still()) {
            // One beam for the whole page, from its upper left to its lower right corner, and then a rest.
            double trip = Math.min(1, Util.getMillis() % 5200 / 2600d), from = -CardFace.BEAM, to = wide() + 900 * CardFace.SLANT + CardFace.BEAM;
            face.picture.shine(g, w * Math.cos(lean), h, Math.sin(lean) * .33, x + w / 2, y + h / 2, from + (to - from) * trip, alpha);
        }
        pose.popPose();
    }

    /** A soft shadow. */
    private static void shade(float x, float y, float w, float h, double strength) {
        for (int i = 0; i < 5; i++) AstralGfx.rect(x - i * 2, y - i * 2, x + w + i * 2, y + h + i * 2, alpha(0x010511, strength / 5));
    }

    // ------------------------------------------------------------------ the page

    private void backdrop(GuiGraphics graphics) {
        graphics.fill(0, 0, width, height, 0xff050c1e);
        int picture = PrismArt.get(BACKDROP);
        if (picture != 0) {
            double scale = Math.max(width / 2560d, height / 1440d), w = 2560 * scale, h = 1440 * scale;
            AstralGfx.textureRaw(graphics, picture, (float) (width - w) / 2, (float) (height - h) / 2, (float) w, (float) h, false);
        }
        shapes(false);
        AstralGfx.hgrad(0, 0, width * .44f, height, 0x38050c1e, 0x84040b1c);
        AstralGfx.hgrad(width * .44f, 0, width, height, 0x84040b1c, 0xbd050e22);
        int seed = 335;
        for (int i = 0, n = 560; i < n; i++) {
            float[] r = new float[4];
            for (int k = 0; k < 4; k++) r[k] = (seed = (int) (seed * 16807L % 2147483647L)) / 2147483647f;
            float x = r[0] * width, y = r[1] * height, unit = height / 900f, seen = .06f + r[2] * .38f;
            if (!still()) seen *= .7f + .3f * (float) Math.sin(time * (.6 + r[3]) + i);
            if (i % 13 != 0) AstralGfx.disc(x, y, (.3f + r[3] * .85f) * unit, AstralGfx.argb(0xb5d3ff, seen), 6);
            else spark(x, y, (r[3] * 2.4f + .8f) * unit, AstralGfx.argb(0xfbe5ba, Math.min(1, seen * 1.5f)));
        }
        shapesEnd();
    }

    private static void spark(float x, float y, float r, int color) {
        float in = r * (r > 4 ? .3f : .16f);
        AstralGfx.quad(x, y - r * 1.3f, color, x + in, y, color, x, y + r * 1.3f, color, x - in, y, color);
        AstralGfx.quad(x - r, y, color, x, y - in, color, x + r, y, color, x, y + in, color);
    }

    /** A line that is brightest and golden in its middle. */
    private void rule(float y) {
        float a = .02f * wide(), b = wide() / 2, c = wide() - a, q = (a + b) / 2, r = (b + c) / 2;
        shapes(false);
        int clear = alpha(0x9dbcdc, 0), blue = alpha(0x9dbcdc, .53), gold = alpha(0xffe1a8, 1);
        AstralGfx.hgrad(a, y, q, y + 1.2f, clear, blue);
        AstralGfx.hgrad(q, y, b, y + 1.2f, blue, gold);
        AstralGfx.hgrad(b, y, r, y + 1.2f, gold, blue);
        AstralGfx.hgrad(r, y, c, y + 1.2f, blue, clear);
        shapesEnd();
    }

    private static void tinted(String name, float cx, float cy, float size, int color) { ResonanceArt.draw(g, name, cx - size / 2, cy - size / 2, size, size, color & 0xffffff, (color >>> 24) / 255f); }

    private void header() {
        ResonanceMenu.wish(WishKind27.GACHA, 80, 55, 66);
        title("Card Gallery", 128, 73, 50, 0xfffff1d3);
        var tabs = tabs();
        // Between the title and the foil switch, as wide as they fit.
        float gap = 12, begin = 128 + titleWidth("Card Gallery", 50) + 28, end = wide() - 48 - ResonanceKit.width("Foil effects", 18) - 34 - 28;
        float w = Math.min(192, (end - begin + gap) / tabs.size() - gap), all = tabs.size() * (w + gap) - gap, x = Math.clamp(.6f * wide() - all / 2, begin, Math.max(begin, end - all));
        int waiting = book == null ? 0 : book.goals.stream().mapToInt(CardGallery::ready).sum();
        long loved = lovedHere();
        for (Tab one : tabs) {
            plate("gallery" + one, "tab", "tab_gold", x, 26, w, 57, one.icon, one == Tab.FAVORITES && loved > 0 ? one.label + "  " + loved : one == Tab.REWARDS && waiting > 0 ? one.label + "  " + waiting : one.label, one == tab ? GOLD : INK, one == tab, true, () -> {
                go(one);
                changed = Util.getMillis();
            });
            x += w + gap;
        }
        boolean on = foil();
        String label = "Foil effects";
        float wide = ResonanceKit.width(label, 18) + 34, left = wide() - 48 - wide;
        float heat = eased("galleryFoil", over(left - 10, 34, wide + 20, 42) ? 1 : 0, .18f);
        int color = StatRadar.mix(on ? 0xffffe0a3 : 0xff8fa9c8, 0xffffffff, heat * .6f);
        tinted(on ? "line_spark_on" : "line_spark", left + 12, 55, 24, color);
        text(label, left + 32, 61, 18, color);
        hit(left - 10, 34, wide + 20, 42, () -> {
            UiStyle36.put("cardFoil", on ? "off" : "on");
            UiStyle36.write();
        });
        rule(TOP);
    }

    private void stage() {
        float cx = .18f * wide(), cy = 403, r = 252;
        shapes(false);
        AstralGfx.radial(cx, cy, 330, 330, 0x6ac3ff, .27f * ResonanceArt.fade, new float[] {0, 1, .5f, .5f, 1, 0}, 48);
        double spin = still() ? 0 : time * Math.PI * 2 / 95;
        ring(cx, cy, r, 1.2f, alpha(0xffd699, .44));
        ring(cx, cy, r * .96f, 1.1f, alpha(0xffda8e, .47));
        for (int i = 0; i < 120; i++) {
            // Small strokes all around, like the scale of an instrument.
            double a = spin + i * Math.PI / 60;
            float c = (float) Math.cos(a), s = (float) Math.sin(a), in = r * 1.04f, out = r * 1.08f;
            AstralGfx.segment(cx + c * in, cy + s * in, cx + c * out, cy + s * out, 1.8f, alpha(0xffdd9e, .5));
        }
        for (int i = 0; i < 4; i++) {
            double a = spin + i * Math.PI / 2;
            float x = cx + (float) Math.cos(a) * r * .96f, y = cy + (float) Math.sin(a) * r * .96f;
            AstralGfx.radial(x, y, 14, 14, 0xffd374, .8f * ResonanceArt.fade, new float[] {0, 1, .4f, .4f, 1, 0}, 20);
            AstralGfx.disc(x, y, 3.2f, alpha(0xfff9dd, 1), 16);
        }
        shapesEnd();
        Card card = focused();
        if (card == null || hero == null) return;
        float in = entered(changed, 0, 320), w = heroWidth(), x = cx - w / 2, y = 140 + 9 * (1 - in);
        if (open != Open.CARD) card(hero, x, y, w, -.24f * (1 - in), .5 + .5 * in);
        hit(x, 140, w, w / .7f, this::inspect);
        String tag = (card.companion() ? card.from : (card.pokemon() ? "No. " + pad(card.number, 4) : "Design " + pad(card.number, 3))).toUpperCase(Locale.ROOT), finish = locked(card) ? beyond.contains(card.key) ? "ON NO BANNER NOW" : "NOT COLLECTED" : card.finish().toUpperCase(Locale.ROOT);
        float size = 14, space = size * .18f, left = ResonanceText.width(ResonanceText.Face.BOLD, size, tag, space), wide = left + 30 + ResonanceText.width(ResonanceText.Face.BOLD, size, finish, space), at = cx - wide / 2;
        ResonanceText.draw(g, ResonanceText.Face.BOLD, tag, at, 722, size, 0xffe6cf9d, space);
        shapes(false);
        spark(at + left + 13, 717, 6, alpha(0xffe0a3, 1));
        shapesEnd();
        ResonanceText.draw(g, ResonanceText.Face.BOLD, finish, at + left + 30, 722, size, 0xffe6cf9d, space);
        String name = titleFit(card.name, 42, .34f * wide());
        title(name, cx - titleWidth(name, 42) / 2, 768, 42, 0xffffffff);
        types(card, cx, 800, true);
    }

    private static void ring(float cx, float cy, float r, float width, int color) {
        for (int i = 0; i < 96; i++) {
            double a = i * Math.PI / 48, b = (i + 1) * Math.PI / 48;
            AstralGfx.segment(cx + (float) Math.cos(a) * r, cy + (float) Math.sin(a) * r, cx + (float) Math.cos(b) * r, cy + (float) Math.sin(b) * r, width * 2, color);
        }
    }

    /** The types' icons with their names, around x or from there on. */
    private static void types(Card card, float x, float cy, boolean middle) {
        float all = -20;
        for (String type : card.types) all += 50 + width(capital(type), 17);
        if (middle) x -= all / 2;
        for (String type : card.types) {
            badge(type, x + 12, cy, 25);
            text(capital(type), x + 31, cy + 6, 17, INK);
            x += 50 + width(capital(type), 17);
        }
    }

    private static void badge(String type, float cx, float cy, float size) { PrismCard.icon(g, PackTable.TYPES.indexOf(type), cx - size / 2, cy - size / 2, size); }

    private void album() {
        shapes(false);
        int clear = alpha(0x08152c, 0), dark = alpha(0x0a1833, .42);
        AstralGfx.hgrad(.36f * wide(), TOP + 1, .42f * wide(), FOOT, clear, dark);
        AstralGfx.hgrad(.42f * wide(), TOP + 1, wide(), FOOT, dark, dark);
        shapesEnd();
        controls();
        var here = onPage();
        for (int slot = 0; slot < here.size(); slot++) slot(here.get(slot), slot);
        if (found.isEmpty()) {
            float cx = (albumX() + albumEnd()) / 2;
            boolean none = tab == Tab.FAVORITES && lovedHere() == 0;
            centred(none ? "Star a card or design to keep it here." : "No cards match these filters.", cx, 440, 19, 0xffaec6e2);
            plate("galleryClear", "tab", "tab_gold", cx - 96, 466, 192, 52, null, none ? "Browse cards" : "Clear filters", GOLD, true, true, () -> go(none ? tabs().getFirst() : tab));
            return;
        }
        String kind = tab == Tab.POKEMON ? "species" : tab == Tab.COMPANIONS ? "companions" : tab == Tab.DESIGNS ? "designs" : "saved";
        String count = number(found.size()) + " " + kind;
        if (filtering()) {
            long have = all(tab).stream().filter(card -> !locked(card)).count();
            count = number(have) + " of " + number(all(tab).size()) + " collected";
        }
        text(count, albumX(), 798, 18, 0xffc3d6ed);
        right(page * per() + 1 + " – " + Math.min(found.size(), (page + 1) * per()), albumEnd(), 798, 18, 0xffffe0a3);
        float cx = (albumX() + albumEnd()) / 2;
        centred("Page " + (page + 1) + " of " + pages(), cx, 798, 18, 0xffc3d6ed);
        box("galleryPrev", cx - 128, 772, 40, "line_left", page > 0, () -> flip(-1));
        box("galleryNext", cx + 88, 772, 40, "line_right", page + 1 < pages(), () -> flip(1));
    }

    private void slot(Card card, int slot) {
        Face face = faces.get(card.key);
        float x = cardX(slot), y = cardY(slot);
        int at = page * per() + slot;
        boolean on = at == focus;
        float heat = eased("gallerySlot" + slot, over(x, y, cardW, cardH) ? 1 : 0, .14f);
        if (face == null) return;
        y -= 3 * heat;
        if (on) {
            shapes(false);
            for (int i = 4; i >= 1; i--) AstralGfx.rect(x - 5 - i * 3, y - 5 - i * 3, x + cardW + 5 + i * 3, y + cardH + 5 + i * 3, alpha(0xffdb7b, .055));
            shapesEnd();
        }
        card(face, x, y, cardW, 0, 1);
        if (locked(card) && face.picture.painted()) {
            float r = dense ? 15 : 20, cx = x + cardW / 2, cy = y + cardH / 2;
            shapes(false);
            AstralGfx.disc(cx, cy, r, alpha(0x081327, .82), 32);
            ring(cx, cy, r, .7f, alpha(0x8caace, .7));
            shapesEnd();
            ResonanceArt.draw(g, "locked", cx - r * .6f, cy - r * .6f, r * 1.2f, r * 1.2f, 0xc9dbee, .9f);
        }
        if (on) {
            shapes(false);
            outline(x - 5, y - 5, cardW + 10, cardH + 10, 10, 2.2f, alpha(0xffe4a5, 1));
            float d = 8, cx = x + cardW / 2;
            AstralGfx.radial(cx, y - 5, 20, 20, 0xffc27e, .7f * ResonanceArt.fade, new float[] {0, 1, 1, 0}, 20);
            int c = alpha(0xfff5c5, 1);
            AstralGfx.quad(cx, y - 5 - d, c, cx - d, y - 5, c, cx, y - 5 + d, c, cx + d, y - 5, c);
            shapesEnd();
        }
        boolean loved = loved(card);
        float seen = Math.max(loved ? 1 : 0, heat), r = dense ? 12 : 15, cx = x + cardW - r - 4, cy = y + cardH - r - 4;
        if (seen > .02f) {
            boolean near = over(cx - r, cy - r, 2 * r, 2 * r);
            shapes(false);
            AstralGfx.disc(cx, cy, r, alpha(0x081327, .93 * seen), 28);
            shapesEnd();
            tinted(loved ? "line_star_on" : "line_star", cx, cy, r * 1.25f, (int) (seen * 255) << 24 | (loved || near ? 0xffe0a3 : 0xd6e4f4));
            hit(cx - r, cy - r, 2 * r, 2 * r, () -> favour(card));
        }
        hit(x, y, cardW, cardH, () -> {
            if (on) inspect();
            else select(at);
        });
    }

    private static void outline(float x, float y, float w, float h, float r, float line, int color) {
        float[][] turns = {{x + w - r, y + r, -90}, {x + w - r, y + h - r, 0}, {x + r, y + h - r, 90}, {x + r, y + r, 180}};
        float lastX = x + r, lastY = y;
        for (float[] corner : turns) for (int i = 0; i <= 6; i++) {
            double a = Math.toRadians(corner[2] + i * 15);
            float px = corner[0] + (float) Math.cos(a) * r, py = corner[1] + (float) Math.sin(a) * r;
            AstralGfx.segment(lastX, lastY, px, py, line * 2, color);
            lastX = px;
            lastY = py;
        }
    }

    /** A square button with one of the line icons. */
    private static void box(String id, float x, float y, float size, String icon, boolean enabled, Runnable run) {
        float heat = eased(id, enabled && over(x, y, size, size) ? 1 : 0, .16f), before = ResonanceArt.fade;
        if (!enabled) ResonanceArt.fade = before * .4f;
        rect(x, y, size, size, 0x0e1d36, .95);
        shapes(false);
        edge(x, y, size, size, 1.2f, alpha(0x8caace, .46 + .5 * heat));
        shapesEnd();
        tinted(icon, x + size / 2, y + size / 2, size * .56f, StatRadar.mix(0xffffe0a3, 0xffffffff, heat));
        ResonanceArt.fade = before;
        if (enabled) hit(x, y, size, size, run);
    }

    private static void edge(float x, float y, float w, float h, float line, int color) {
        AstralGfx.rect(x, y, x + w, y + line, color);
        AstralGfx.rect(x, y + h - line, x + w, y + h, color);
        AstralGfx.rect(x, y + line, x + line, y + h - line, color);
        AstralGfx.rect(x + w - line, y + line, x + w, y + h - line, color);
    }

    // ------------------------------------------------------------------ search and filters

    private static final float FY = 127, FH = 42;
    private float typesX, generationX, sortX, showX;
    private static final float TYPES = 134, GENERATION = 172, SORT = 168, SHOW = 206;

    private static void field(float x, float w, boolean lit) {
        rect(x, FY, w, FH, 0x0a1a33, .67);
        rect(x, FY + FH - 1.2f, w, 1.2f, lit ? 0xffd78a : 0x8eaecc, lit ? 1 : .57);
    }

    private void select(String id, float x, float w, String label, Open what) {
        float heat = eased(id, over(x, FY, w, FH) ? 1 : 0, .16f);
        field(x, w, open == what);
        int color = StatRadar.mix(0xffe1edff, GOLD, heat);
        if (what == Open.TYPES && !chosenTypes.isEmpty()) {
            float at = x + 22;
            for (String type : chosenTypes) {
                badge(type, at, FY + FH / 2, 28);
                at += 32;
            }
            if (chosenTypes.size() == 1) text(fit(capital(chosenTypes.getFirst()), 16, w - 72), at - 11, FY + 27, 16, color);
        } else text(fit(label, 16.5f, w - 40), x + 13, FY + 27, 16.5f, color);
        tinted("line_down", x + w - 18, FY + FH / 2, 14, color);
        hit(x, FY, w, FH, () -> pop(what));
    }

    private void controls() {
        float at = albumEnd() - 92;
        field(at, 92, false);
        for (int i = 0; i < 2; i++) {
            boolean small = i == 1;
            float x = at + 6 + i * 40;
            float heat = eased("galleryDense" + i, over(x, FY, 40, FH) ? 1 : 0, .16f);
            tinted(small ? "line_small" : "line_large", x + 20, FY + FH / 2, 22, small == dense ? 0xffffe0a3 : StatRadar.mix(0xffb8cbe2, 0xffffffff, heat));
            hit(x, FY, 40, FH, () -> {
                dense = small;
                faces.values().forEach(face -> face.stale = true);
                turn(focus / per());
            });
        }
        at -= 10 + SORT;
        sortX = at;
        select("gallerySort", at, SORT, sort == Sort.NUMBER && tab == Tab.POKEMON ? "Pokédex order" : sort.label, Open.SORT);
        if (filtering() || grouping()) {
            at -= 10 + SHOW;
            showX = at;
            String special = grouping() && !group.isEmpty() ? CardCollection.GROUPS.getOrDefault(group, "") : "", which = filtering() ? show.label : Show.ALL.label;
            select("galleryShow", at, SHOW, special.isEmpty() ? which : !filtering() || show == Show.ALL ? special : which + " " + special, Open.SHOW);
        }
        if (tab == Tab.POKEMON) {
            at -= 10 + GENERATION;
            generationX = at;
            select("galleryGeneration", at, GENERATION, generation == 0 ? "All generations" : "Generation " + ROMAN[generation], Open.GENERATION);
        }
        if (tab != Tab.COMPANIONS && WishClient27.pokemonMode()) {
            at -= 10 + TYPES;
            typesX = at;
            select("galleryTypes", at, TYPES, "All types", Open.TYPES);
        }
        float x = albumX(), w = at - 10 - x;
        field(x, w, typing);
        tinted("line_search", x + 23, FY + FH / 2, 21, FIELD);
        String value = search.getValue();
        float size = 16.5f, room = w - 92;
        if (value.isEmpty() && !typing) text(w < 270 ? "Search" : fit(tab == Tab.POKEMON ? "Search name or number" : tab == Tab.COMPANIONS ? "Search companions" : tab == Tab.DESIGNS ? "Search designs" : "Search favorites", size, room), x + 44, FY + 27, size, 0xffaec3df);
        else {
            // The part around the caret, when it is longer than the field.
            int cursor = Math.min(search.getCursorPosition(), value.length()), from = 0;
            while (from < cursor && width(value.substring(from, cursor), size) > room) from++;
            String part = value.substring(from);
            while (!part.isEmpty() && width(part, size) > room) part = part.substring(0, part.length() - 1);
            if (typing && !search.getHighlighted().isEmpty()) rect(x + 43, FY + 10, width(part, size) + 2, 22, 0x3f7fb8, .6);
            text(part, x + 44, FY + 27, size, INK);
            if (typing && Util.getMillis() / 500 % 2 == 0) rect(x + 44 + width(value.substring(from, cursor), size), FY + 11, 1.4f, 20, 0xffe0a3, 1);
        }
        if (!value.isEmpty()) {
            float cx = x + w - 22;
            tinted("line_close", cx, FY + FH / 2, 14, over(cx - 16, FY, 32, FH) ? 0xffffe0a3 : FIELD);
            hit(cx - 16, FY, 32, FH, () -> search.setValue(""));
        }
        hit(x, FY, w, FH, () -> typing = true);
    }

    // ------------------------------------------------------------------ below

    private float key(String cap, float x, String label, Runnable run, boolean enabled) {
        float before = ResonanceArt.fade, w = cap.isEmpty() ? 60 : Math.max(27, width(cap, 14) + 14), all = w + 10 + width(label, 18), left = x - all;
        if (!enabled) ResonanceArt.fade = before * .4f;
        float heat = eased("galleryKey" + label, enabled && over(left - 6, 840, all + 12, 48) ? 1 : 0, .16f);
        if (cap.isEmpty()) {
            cap(left, 27, "");
            tinted("line_left", left + 13.5f, 864, 13, INK);
            cap(left + 33, 27, "");
            tinted("line_right", left + 46.5f, 864, 13, INK);
        } else cap(left, w, cap);
        text(label, left + w + 10, 870, 18, StatRadar.mix(INK, GOLD, heat));
        ResonanceArt.fade = before;
        if (enabled) hit(left - 6, 840, all + 12, 48, run);
        return left - 34;
    }

    private static void cap(float x, float w, String label) {
        shapes(false);
        AstralGfx.rect(x, 851, x + w, 877, alpha(0x7096c2, .13));
        edge(x, 851, w, 26, 1.1f, alpha(0xaac4df, .52));
        AstralGfx.rect(x + 1, 877, x + w - 1, 879, alpha(0x768baa, .47));
        shapesEnd();
        centred(label, x + w / 2, 869, 14, 0xffe5f3ff);
    }

    private void footer() {
        rect(0, FOOT, wide(), 72, 0x020817, .6);
        rule(FOOT);
        key("Esc", 48 + width("Esc", 14) + 24 + width("Return", 18), "Return", this::onClose, true);
        if (tab == Tab.REWARDS) return;
        Card card = focused();
        boolean any = card != null;
        plate("galleryInspect", "tab", "tab_gold", wide() - 48 - 192, 838, 192, 54, null, "", GOLD, true, any, this::inspect);
        float before = ResonanceArt.fade, cx = wide() - 48 - 96;
        if (!any) ResonanceArt.fade = before * .4f;
        float all = 58 + 10 + width("Inspect", 19);
        cap(cx - all / 2, 58, "Enter");
        text("Inspect", cx - all / 2 + 68, 871, 19, GOLD);
        ResonanceArt.fade = before;
        float x = key("S", wide() - 48 - 192 - 34, any && loved(card) ? "Unfavorite" : "Favorite", () -> favour(focused()), any);
        key("", x, "Select", () -> select(mx < x - width("Select", 18) - 40 ? focus - 1 : focus + 1), any);
    }

    // ------------------------------------------------------------------ the rewards

    private void rewards() {
        if (book == null || book.goals.isEmpty()) return;
        var goals = book.goals;
        var chosen = goals.stream().filter(one -> one.id.equals(goal)).findFirst().orElse(goals.getFirst());
        float x = 48, w = Math.min(430, .3f * wide()), y = 140, high = Math.min(62, 660f / goals.size());
        for (var one : goals) {
            boolean on = one == chosen;
            float heat = eased("goal" + one.id, over(x, y, w, high - 6) ? 1 : 0, .16f);
            rect(x, y, w, high - 6, on ? 0x5a4326 : StatRadar.mix(0xff0e1d36, 0xff1c3a60, heat), on ? .85 : .8);
            shapes(false);
            edge(x, y, w, high - 6, 1.1f, on ? alpha(0xffdf90, .9) : alpha(0x8caace, .35 + .4 * heat));
            shapesEnd();
            float line = y + (high - 6) / 2;
            text(one.name, x + 16, line - 3, 18, on ? 0xffffedae : INK);
            right(number(one.have) + " / " + number(one.cards), x + w - 16, line - 3, 16, on ? 0xffffe0a3 : 0xffc3d6ed);
            bar(x + 16, line + 9, w - 32, 5, one.have / (float) one.cards);
            int open = ready(one);
            if (open > 0) {
                shapes(false);
                AstralGfx.disc(x + w, y + 2, 11, alpha(0xffc24a, 1), 24);
                shapesEnd();
                centred(String.valueOf(open), x + w, y + 7, 14, 0xff2a1a06);
            }
            hit(x, y, w, high - 6, () -> {
                goal = one.id;
                leaf = 0;
                said = "";
            });
            y += high;
        }
        float left = x + w + 56, end = wide() - 48, wide = end - left;
        title(chosen.name, left, 186, 46, 0xffffffff);
        var kind = WishKind27.parse(chosen.wish);
        right(number(chosen.pulls) + " wishes in all", end, 182, 19, 0xffffe0a3);
        text(chosen.id.equals("COMPANIONS") ? "Cards you win on banners are added by themselves." : chosen.each != null ? "Every " + (chosen.id.equals(CardCollection.LEGENDARIES) ? "legendary and mythical Pokémon" : "Pokémon of " + chosen.name) + " has its own reward. Get its card, then claim it here." : "Species you win on banners are added by themselves.", left, 214, 17, 0xffaec6e2);
        bar(left, 236, wide, 12, chosen.have / (float) chosen.cards);
        shapes(false);
        for (var prize : chosen.prizes) if (prize.card.isEmpty()) {
            float at = left + wide * Math.min(1, prize.need / (float) chosen.cards);
            AstralGfx.rect(at - 1, 232, at + 1, 252, alpha(chosen.have >= prize.need ? 0xfff5c5 : 0x8caace, .9));
        }
        shapesEnd();
        boolean singles = chosen.each != null;
        if (singles) singles(chosen, left, 274, wide, kind);
        else leaves = 1;
        float top = 274, row = 92;
        for (var prize : chosen.prizes) {
            if (singles) break;
            boolean open = chosen.ready(prize);
            rect(left, top, wide, row - 10, open ? 0x3a2d1c : 0x0e1d36, .82);
            shapes(false);
            edge(left, top, wide, row - 10, 1.1f, open ? alpha(0xffdf90, .95) : alpha(0x8caace, prize.claimed ? .2 : .4));
            shapesEnd();
            float before = ResonanceArt.fade, middle = top + (row - 10) / 2;
            if (prize.claimed) ResonanceArt.fade = before * .5f;
            title(prize.percent + "%", left + 22, middle + 11, 32, open ? 0xffffedae : 0xffffffff);
            text(number(prize.need) + (prize.need == 1 ? " card" : " cards"), left + 116, middle + 6, 17, 0xffaec6e2);
            float at = left + 226;
            if (prize.pulls > 0) at = amount(at, middle, prize.pulls, () -> ResonanceMenu.wish(kind, 0, 0, 40));
            if (prize.light > 0) at = amount(at, middle, prize.light, () -> icon("wishlight", 0, 0, 38));
            if (prize.prism > 0) at = amount(at, middle, prize.prism, () -> icon("wishprism", 0, 0, 38));
            var id = prize.item.isEmpty() ? null : net.minecraft.resources.ResourceLocation.tryParse(prize.item);
            if (id != null && BuiltInRegistries.ITEM.containsKey(id)) {
                var stack = new ItemStack(BuiltInRegistries.ITEM.get(id));
                amount(at, middle, prize.count, () -> {
                    g.pose().scale(2.3f, 2.3f, 1);
                    g.renderItem(stack, -8, -8);
                    g.flush();
                });
            }
            ResonanceArt.fade = before;
            if (prize.claimed) right("Claimed", end - 26, middle + 6, 18, 0xff9fe0b8);
            else if (!open) right(number(prize.need - chosen.have) + " more to go", end - 26, middle + 6, 18, 0xffaec6e2);
            else plate("prize" + prize.step, "tab", "tab_gold", end - 176, middle - 25, 156, 50, null, "Claim", GOLD, true, waited(), () -> claim(chosen.id));
            top += row;
        }
        float note = left + (leaves > 1 ? 268 : 0);
        if (!said.isEmpty()) text(fit(said, 18, end - 420 - note), note, 800, 18, 0xffffe0a3);
        float at = end;
        if (goals.stream().mapToInt(CardGallery::ready).sum() > 1) plate("prizeAll", "tab", "tab_gold", at -= 196, 768, 196, 50, null, "Claim everything", GOLD, true, waited(), () -> claim(""));
        if (book.admin) plate("prizeEdit", "tab", "tab_gold", at - 208, 768, 196, 50, null, "Edit rewards", INK, false, true, CollectionScreen::open);
    }

    /** One reward for each card: what can be claimed first, then what is missing, then what was claimed. */
    private void singles(CardCollection.Goal of, float left, float top, float wide, WishKind27 kind) {
        int across = Math.max(2, (int) ((wide + 10) / 250)), rows = 5, each = across * rows;
        float gap = 10, w = (wide - gap * (across - 1)) / across, h = 86;
        var order = new ArrayList<>(of.prizes);
        order.sort(Comparator.comparingInt(prize -> of.ready(prize) ? 0 : prize.claimed ? 2 : 1));
        leaves = Math.max(1, (order.size() + each - 1) / each);
        leaf = Math.clamp(leaf, 0, leaves - 1);
        if (dexed == null) {
            dexed = new HashMap<>();
            for (Card card : all(Tab.POKEMON)) dexed.put(card.key, card);
        }
        for (int i = leaf * each; i < Math.min(order.size(), (leaf + 1) * each); i++) {
            var prize = order.get(i);
            float x = left + i % each % across * (w + gap), y = top + i % each / across * (h + gap);
            boolean open = of.ready(prize), can = open && waited();
            float heat = eased("single" + i % each, can && over(x, y, w, h) ? 1 : 0, .16f);
            rect(x, y, w, h, open ? StatRadar.mix(0xff3a2d1c, 0xff5a4326, heat) : 0x0e1d36, .85);
            shapes(false);
            edge(x, y, w, h, 1.1f, open ? alpha(0xffdf90, .95) : alpha(0x8caace, prize.claimed ? .2 : .4));
            shapesEnd();
            Card card = dexed.get(prize.card);
            // Those still missing stand there as a shadow.
            portrait(card, x + 6, y + 7, h - 14, prize.has, prize.claimed ? .5f : 1, i);
            float before = ResonanceArt.fade, at = x + h + 4;
            if (prize.claimed) ResonanceArt.fade = before * .55f;
            String name = card != null ? card.name : capital(prize.card.substring(prize.card.indexOf(':', 2) + 1));
            text(fit(name, 18, x + w - 10 - at), at, y + 30, 18, open ? 0xffffedae : prize.has ? INK : 0xffaec6e2);
            float next = at - 6;
            if (prize.pulls > 0) next = small(next, y + 56, prize.pulls, () -> ResonanceMenu.wish(kind, 0, 0, 28));
            if (prize.light > 0) next = small(next, y + 56, prize.light, () -> icon("wishlight", 0, 0, 26));
            if (prize.prism > 0) next = small(next, y + 56, prize.prism, () -> icon("wishprism", 0, 0, 26));
            var id = prize.item.isEmpty() ? null : net.minecraft.resources.ResourceLocation.tryParse(prize.item);
            if (id != null && BuiltInRegistries.ITEM.containsKey(id)) {
                var stack = new ItemStack(BuiltInRegistries.ITEM.get(id));
                next = small(next, y + 56, prize.count, () -> {
                    g.pose().scale(1.5f, 1.5f, 1);
                    g.renderItem(stack, -8, -8);
                    g.flush();
                });
            }
            ResonanceArt.fade = before;
            String state = prize.claimed ? "Claimed" : open ? "Claim" : prize.has ? "No pulls left" : "Missing";
            // With several extras there is only room for the word that can be clicked.
            if (next + width(state, 16) < x + w - 8) right(state, x + w - 12, y + 62, 16, prize.claimed ? 0xff9fe0b8 : open ? 0xffffd87a : 0xff8fa8c6);
            if (can) hit(x, y, w, h, () -> claim(of.id + "/" + prize.card));
        }
        if (leaves < 2) return;
        box("singlesPrev", left, 772, 40, "line_left", leaf > 0, () -> flip(-1));
        centred("Page " + (leaf + 1) + " of " + leaves, left + 124, 798, 18, 0xffc3d6ed);
        box("singlesNext", left + 208, 772, 40, "line_right", leaf + 1 < leaves, () -> flip(1));
    }

    /** The species' model as a small picture. */
    private static void portrait(Card card, float x, float y, float size, boolean has, float strength, int seed) {
        if (card == null || !(card.portrait() instanceof Object stack)) return;
        rect(x, y, size, size, 0x081020, .92 * strength);
        shapes(false);
        edge(x, y, size, size, 1, alpha(0x71869a, has ? .8 * strength : .35));
        shapesEnd();
        g.flush();
        g.pose().pushPose();
        try {
            g.pose().translate(x, y, 0);
            RenderSystem.setShaderColor(has ? strength : .24f, has ? strength : .33f, has ? strength : .52f, 1);
            int side = Math.round(size);
            // The box is drawn above, so that only the model is tinted.
            com.cobbleserverutils.compat.FittedPokemonPreview.windowBackground(g, 0, 0, side, side, 0, 0, new WishHud30.Preview(true, stack));
            com.cobbleserverutils.compat.FittedPokemonPreview.draw(g, new WishHud30.Preview(true, stack), side / 2, side / 2, side, has ? Util.getMillis() : 0, 8000 + seed, 0f);
        } catch (RuntimeException unknown) {
            // Its name says which one it is.
        } finally {
            g.flush();
            RenderSystem.setShaderColor(1, 1, 1, 1);
            g.pose().popPose();
        }
    }

    private static float small(float x, float middle, int many, Runnable picture) {
        g.pose().pushPose();
        g.pose().translate(x + 18, middle, 0);
        picture.run();
        g.pose().popPose();
        String label = "×" + number(many);
        text(label, x + 35, middle + 6, 17, INK);
        return x + 35 + width(label, 17) + 6;
    }

    private boolean waited() { return Util.getMillis() - claiming > 4000; }

    private void claim(String id) {
        claiming = Util.getMillis();
        ask("COLLECTION_CLAIM", id);
    }

    /** A picture and how many of it, returning where the next one goes. */
    private static float amount(float x, float middle, int many, Runnable picture) {
        g.pose().pushPose();
        g.pose().translate(x + 22, middle, 0);
        picture.run();
        g.pose().popPose();
        String label = "×" + number(many);
        text(label, x + 50, middle + 7, 20, INK);
        return x + 50 + width(label, 20) + 30;
    }

    private static void bar(float x, float y, float w, float h, float share) {
        rect(x, y, w, h, 0x061022, .9);
        if (share <= 0) return;
        shapes(false);
        AstralGfx.hgrad(x, y, x + Math.max(h, w * Math.min(1, share)), y + h, alpha(0x4fb8ff, .95), alpha(share >= 1 ? 0xffd87a : 0x8ff0e0, 1));
        shapesEnd();
    }

    // ------------------------------------------------------------------ what opens over the page

    private void popup() {
        if (open == Open.NONE) return;
        hits.clear();
        float in = entered(popped, 0, open == Open.CARD ? 260 : 160), before = ResonanceArt.fade;
        g.pose().pushPose();
        g.pose().translate(0, 8 * (1 - in), 200);
        ResonanceArt.fade = in;
        try {
            switch (open) {
                case TYPES -> picker();
                case GENERATION -> {
                    var labels = new ArrayList<>(List.of("All generations"));
                    for (int i = 1; i <= 9; i++) labels.add("Generation " + ROMAN[i]);
                    list(generationX, GENERATION, labels, generation, at -> generation = at);
                }
                case SORT -> {
                    var choices = new ArrayList<>(List.of(Sort.NUMBER, Sort.NAME));
                    if (tab == Tab.POKEMON) {
                        choices.addFirst(Sort.FEATURED);
                        choices.add(Sort.POWER);
                    }
                    list(sortX, SORT, choices.stream().map(one -> one == Sort.NUMBER && tab == Tab.POKEMON ? "Pokédex order" : one.label).toList(), choices.indexOf(sort), at -> sort = choices.get(at));
                }
                case SHOW -> shows();
                default -> dialog();
            }
        } finally {
            g.flush();
            ResonanceArt.fade = before;
            g.pose().popPose();
        }
    }

    /** GPT's panel: deep blue, lighter at the top, with a thin second line inside its edge. */
    private static void panel(float x, float y, float w, float h, int border) {
        shapes(false);
        shade(x, y + 8, w, h, .6);
        int top = alpha(0x1a3454, 1), low = alpha(0x081426, 1);
        AstralGfx.quad(x, y, top, x + w, y, top, x + w, y + h, low, x, y + h, low);
        edge(x, y, w, h, 1.2f, alpha(border, 1));
        edge(x + 5, y + 5, w - 10, h - 10, 1, alpha(0x8ab8d9, .3));
        shapesEnd();
    }

    /** What the player has or lacks on top and the special groups below; one of each can be chosen together. */
    private void shows() {
        int states = filtering() ? Show.values().length : 1;
        var labels = grouping() ? new ArrayList<>(book.groups.keySet()) : new ArrayList<String>();
        float x = showX, y = FY + FH + 6, row = 36, gap = labels.isEmpty() ? 0 : 14, h = (states + labels.size()) * row + 16 + gap;
        panel(x, y, SHOW, h, 0x90b8d7);
        for (int i = 0; i < states + labels.size(); i++) {
            Show state = i < states ? Show.values()[i] : null;
            String label = state != null ? "" : labels.get(i - states);
            boolean on = state == Show.ALL ? group.isEmpty() && (show == Show.ALL || !filtering()) : state != null ? show == state : group.equals(label);
            float top = y + 8 + i * row + (state == null ? gap : 0);
            boolean hover = over(x + 8, top, SHOW - 16, row);
            if (hover || on) rect(x + 8, top, SHOW - 16, row, on ? 0x78512d : 0x3a5f8c, on ? .75 : .5);
            text(state != null ? state.label : CardCollection.GROUPS.getOrDefault(label, label), x + 20, top + 24, 16.5f, on ? 0xffffedae : hover ? 0xffffffff : 0xffdcebfb);
            hit(x + 8, top, SHOW - 16, row, () -> {
                if (state != null) show = show == state ? Show.ALL : state;
                else group = group.equals(label) ? "" : label;
                if (state == Show.ALL) group = "";
                open = Open.NONE;
                filter(true);
            });
        }
        if (gap > 0) rect(x + 18, y + 8 + states * row + gap / 2, SHOW - 36, 1, 0x90b8d7, .4);
    }

    private void list(float x, float w, List<String> labels, int chosen, IntConsumer choose) {
        float y = FY + FH + 6, row = 36, h = labels.size() * row + 16;
        panel(x, y, w, h, 0x90b8d7);
        for (int i = 0; i < labels.size(); i++) {
            int at = i;
            float top = y + 8 + i * row;
            boolean hover = over(x + 8, top, w - 16, row);
            if (hover || i == chosen) rect(x + 8, top, w - 16, row, i == chosen ? 0x78512d : 0x3a5f8c, i == chosen ? .75 : .5);
            text(labels.get(i), x + 20, top + 24, 16.5f, i == chosen ? 0xffffedae : hover ? 0xffffffff : 0xffdcebfb);
            hit(x + 8, top, w - 16, row, () -> {
                choose.accept(at);
                open = Open.NONE;
                filter(true);
            });
        }
        hit(x, y, w, h, () -> {});
    }

    private void picker() {
        float w = 492, h = 452, x = Math.clamp(typesX + TYPES / 2 - w / 2, 12, wide() - w - 12), y = FY + FH + 8;
        panel(x, y, w, h, 0x90b8d7);
        title("Types", x + 24, y + 46, 28, 0xffffe0a3);
        text(chosenTypes.size() + " / 2", x + 24 + titleWidth("Types", 28) + 16, y + 45, 17, 0xffffe0a3);
        float before = ResonanceArt.fade, clear = x + w - 24 - width("Clear", 17);
        if (chosenTypes.isEmpty()) ResonanceArt.fade = before * .4f;
        text("Clear", clear, y + 45, 17, 0xffffe0a3);
        ResonanceArt.fade = before;
        if (!chosenTypes.isEmpty()) hit(clear - 10, y + 22, 70, 34, () -> {
            chosenTypes.clear();
            filter(true);
        });
        for (int i = 0; i < BY_NAME.size(); i++) {
            String type = BY_NAME.get(i);
            boolean on = chosenTypes.contains(type), can = on || chosenTypes.size() < 2;
            float bw = 146, bh = 47, bx = x + 20 + i % 3 * (bw + 7), by = y + 66 + i / 3 * (bh + 6), cut = 7;
            float heat = eased("galleryType" + type, can && over(bx, by, bw, bh) ? 1 : 0, .14f);
            if (!can) ResonanceArt.fade = before * .4f;
            shapes(false);
            for (int pass = 0; pass < 2; pass++) {
                float in = pass * 1.2f, l = bx + in, t = by + in, r = bx + bw - in, b = by + bh - in;
                int left = pass == 0 ? alpha(on ? 0xffdf90 : StatRadar.mix(0xff446186, 0xff9fc4ea, heat), 1) : alpha(on ? 0x78512d : 0x112744, 1);
                int right = pass == 0 ? left : alpha(on ? 0x342938 : StatRadar.mix(0xff112744, 0xff1d3d66, heat), 1);
                // Cut at the top left and the bottom right.
                AstralGfx.hgrad(l + cut, t, r - cut, b, left, right);
                AstralGfx.quad(l, t + cut, left, l + cut, t, left, l + cut, b, left, l, b, left);
                AstralGfx.quad(r - cut, t, right, r, t, right, r, b - cut, right, r - cut, b, right);
            }
            shapesEnd();
            badge(type, bx + 24, by + bh / 2, 29);
            text(capital(type), bx + 46, by + 29, 17, on ? 0xffffedae : INK);
            ResonanceArt.fade = before;
            if (can) hit(bx, by, bw, bh, () -> {
                if (!chosenTypes.remove(type)) chosenTypes.add(type);
                filter(true);
            });
        }
        plate("galleryTypesDone", "tab", "tab_gold", x + w / 2 - 120, y + h - 64, 240, 46, null, "Done · " + found.size() + (found.size() == 1 ? " match" : " matches"), GOLD, true, true, () -> pop(Open.NONE));
        hit(x, y, w, h, () -> {});
    }

    private void dialog() {
        float off = (float) (layout.x() / layout.scale()), above = (float) (layout.y() / layout.scale());
        rect(-off, -above, wide() + 2 * off, 900 + 2 * above, 0x020613, .86);
        Card card = focused();
        if (card == null || hero == null) {
            open = Open.NONE;
            return;
        }
        float w = 844, h = 560, x = (wide() - w) / 2, y = 170;
        panel(x, y, w, h, 0xdcc192);
        card(hero, x + 44, y + 45, 330, 0, 1);
        float left = x + 424, right = x + w - 44, at = y + 108;
        String number = (card.companion() ? "Companion " + pad(card.number, 3) : card.pokemon() ? "Pokédex #" + pad(card.number, 4) : "Design #" + pad(card.number, 3));
        ResonanceText.draw(g, ResonanceText.Face.BOLD, number, left, at, 14, 0xffffe0a3, 2);
        float size = 44, name = titleWidth(card.name, size);
        if (name > right - left) size = Math.max(26, size * (right - left) / name);
        title(titleFit(card.name, size, right - left), left, at + 48, size, 0xffffffff);
        if (card.companion()) text(card.from, left, at + 92, 17, INK);
        else types(card, left, at + 86, false);
        var rows = new ArrayList<String[]>(List.of(new String[] {"Finish", card.finish()}, new String[] {"Landscape", card.scene()}));
        if (card.pokemon()) {
            if (card.generation > 0) rows.add(new String[] {"Generation", ROMAN[card.generation]});
            rows.add(new String[] {"Base stat total", String.valueOf(card.total())});
        }
        if (collecting() && (card.pokemon() || card.companion())) rows.add(new String[] {"Collection", !locked(card) ? "Collected" : beyond.contains(card.key) ? "On no banner now" : "Not collected yet"});
        if (!card.pokemon() && !card.companion()) rows.add(new String[] {"Matching species", String.valueOf(all(Tab.POKEMON).stream().filter(one -> one.design.equals(card.design)).count())});
        float line = at + 148;
        for (String[] row : rows) {
            text(row[0], left, line, 17.5f, 0xffa5b7d5);
            right(row[1], right, line, 17.5f, INK);
            rect(left, line + 14, right - left, 1, 0x32405b, 1);
            line += 42;
        }
        float below = y + h - 88;
        boolean loved = loved(card);
        String label = loved ? "Saved" : "Favorite";
        float wide = 62 + width(label, 18), heat = eased("galleryLove", over(left, below, wide, 42) ? 1 : 0, .16f);
        rect(left, below, wide, 42, 0x0e1d36, .9);
        shapes(false);
        edge(left, below, wide, 42, 1.2f, alpha(0x8caace, .5 + .5 * heat));
        shapesEnd();
        int color = loved ? 0xffffe0a3 : StatRadar.mix(INK, GOLD, heat);
        tinted(loved ? "line_star_on" : "line_star", left + 23, below + 21, 22, color);
        text(label, left + 43, below + 27, 18, color);
        hit(left, below, wide, 42, () -> favour(card));
        box("galleryBack", right - 92, below, 42, "line_left", focus > 0, () -> select(focus - 1));
        box("galleryForward", right - 42, below, 42, "line_right", focus + 1 < found.size(), () -> select(focus + 1));
        box("galleryClose", x + w - 54, y + 14, 40, "line_close", true, () -> pop(Open.NONE));
        hit(x, y, w, h, () -> {});
    }

    // ------------------------------------------------------------------ input

    @Override public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (button != 0) return true;
        double x = (mouseX - layout.x()) / layout.scale(), down = (mouseY - layout.y()) / layout.scale();
        press(x, down);
        typing = false;
        for (var hit : List.copyOf(hits)) if (hit.has(x, down)) {
            hit.action().run();
            GachaOptions.click();
            return true;
        }
        // Beside an open list or card: that closes it.
        if (open != Open.NONE) pop(Open.NONE);
        return true;
    }

    @Override public boolean mouseScrolled(double mouseX, double mouseY, double across, double down) {
        if (down == 0 || open != Open.NONE) return true;
        flip(down > 0 ? -1 : 1);
        return true;
    }

    @Override public boolean charTyped(char letter, int modifiers) {
        if (!typing) return true;
        search.setFocused(true);
        return search.charTyped(letter, modifiers);
    }

    @Override public boolean keyPressed(int key, int scan, int modifiers) {
        if (key == GLFW.GLFW_KEY_ESCAPE) {
            if (open != Open.NONE) pop(Open.NONE);
            else if (typing) typing = false;
            else onClose();
            return true;
        }
        if (typing) {
            if (key == GLFW.GLFW_KEY_ENTER || key == GLFW.GLFW_KEY_KP_ENTER) typing = false;
            else {
                search.setFocused(true);
                search.keyPressed(key, scan, modifiers);
            }
            return true;
        }
        switch (key) {
            case GLFW.GLFW_KEY_LEFT -> step(-1);
            case GLFW.GLFW_KEY_RIGHT -> step(1);
            case GLFW.GLFW_KEY_UP -> { if (open == Open.NONE) step(-columns()); }
            case GLFW.GLFW_KEY_DOWN -> { if (open == Open.NONE) step(columns()); }
            case GLFW.GLFW_KEY_PAGE_UP -> { if (open == Open.NONE) flip(-1); }
            case GLFW.GLFW_KEY_PAGE_DOWN -> { if (open == Open.NONE) flip(1); }
            case GLFW.GLFW_KEY_ENTER, GLFW.GLFW_KEY_KP_ENTER -> { if (open == Open.NONE) inspect(); }
            case GLFW.GLFW_KEY_S -> favour(focused());
            case GLFW.GLFW_KEY_SLASH -> { if (open == Open.NONE) typing = true; }
            default -> { return super.keyPressed(key, scan, modifiers); }
        }
        return true;
    }

    private void step(int by) { if (open == Open.NONE || open == Open.CARD) select(focus + by); }
}
