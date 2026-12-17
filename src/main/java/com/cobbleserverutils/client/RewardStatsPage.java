package com.cobbleserverutils.client;

import com.cobbleserverutils.banner.PokemonVariantCatalog24;
import com.cobbleserverutils.banner.PreviewCompatHooks;
import com.cobbleserverutils.compat.FittedPokemonPreview;
import com.cobbleserverutils.economy.ShopModel67;
import com.cobbleserverutils.machine.MachineWire;
import com.cobbleserverutils.machine.client.MachineScreen;
import com.cobbleserverutils.mode.CompanionRewards;
import java.util.*;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;

/** The page a right click on a banner reward opens: a Pokemon's, a companion's or an item's stats and what it carries. */
public final class RewardStatsPage {
    static final String PAGE = "STATS";
    private static final int INK = WishHud30.INK, MUTED = WishHud30.MUTED, GOLD = WishHud30.GOLD, CYAN = WishHud30.CYAN, GREEN = 0xff8fe0a0;
    /** The right column, beside the model. */
    private static final int R = 544, RW = 384, HALF = RW / 2 - 6, R2 = R + RW / 2 + 6;
    static final String[] STAT = {"HP", "Attack", "Defence", "Sp. Atk", "Sp. Def", "Speed"}, IV = {"HP", "ATK", "DEF", "SPA", "SPD", "SPE"};
    /** Bright enough to glow on the dark chart, one per corner. */
    static final int[] STAT_COLOR = {0xff5ef08a, 0xffff6b4a, 0xffffc23d, 0xff3fd0ff, 0xffb57bff, 0xffff6fc0};
    /** The order the games go round their chart, from the top: HP, Attack, Defence, Speed, Sp. Def, Sp. Atk. */
    static final int[] AROUND = {0, 1, 2, 5, 4, 3};
    /** The chart, and the column of tiles to its right. */
    private static final int CX = 651, CY = 231, RADIUS = 66, TX = 766, TW = R + RW - TX;

    static Object entry;
    /** The shop offer being shown instead of a banner reward, how far its model is turned, and where the page sits in the shop. */
    private static ShopModel67.Offer offer;
    private static final float[] TURN = new float[2];
    private static float offerX, offerY, offerScale = 1;
    static boolean mon;
    static int accent;
    static int banner;
    static String back = "WISH", id = "", tier = "", message = "";
    static long asked;
    static MachineWire.Row row;
    static ItemStack stack = ItemStack.EMPTY;
    static RewardStatsMon.Info info;
    /** The stack under the pointer, whose own tooltip is drawn once the scaled page is finished. */
    private static ItemStack hovered = ItemStack.EMPTY;
    /** Or the lines that explain the stat under it. */
    private static List<Component> explained = List.of();
    /** When the page opened and when the server's answer came, which start the two sets of entrances. */
    static long opened, answered;
    /** How lit each corner of the chart and each tile is, following the pointer. */
    private static final float[] CORNERS = new float[6], TILES = new float[16];
    private static long frame;
    private static int tile;

    private RewardStatsPage() {}

    static void open(WishHud30.Ui u, Object reward, int onBanner) {
        if (!(WishHud30.invoke(reward, "getStack") instanceof ItemStack shown) || shown.isEmpty()) return;
        if (!u.page.equals(PAGE)) back = u.page;
        entry = reward;
        offer = null;
        mon = Boolean.TRUE.equals(WishHud30.get(reward, "pokemon"));
        banner = onBanner;
        stack = shown;
        id = WishHud30.str(reward, "itemId");
        tier = WishHud30.str(reward, "tier");
        accent = Gallery32.tierColor(tier);
        row = null;
        info = null;
        message = "";
        u.page = PAGE;
        begin();
        if (!mon) return;
        readSpecies();
        var request = new MachineWire.Request();
        request.action = "REWARD_STATS";
        request.id = id;
        request.value = tier;
        request.amount = number(onBanner);
        asked = net.minecraft.Util.getMillis();
        MachineScreen.sender.accept(request);
    }

    private static void begin() {
        opened = answered = net.minecraft.Util.getMillis();
        Arrays.fill(CORNERS, 0);
        Arrays.fill(TILES, 0);
    }

    static void close(WishHud30.Ui u) { u.page = back; }

    /** Upcoming banners keep their pools under -1 minus the banner's number. */
    private static int number(int key) { return key < 0 ? -1 - key : key; }

    /** The server's answer, ignored if another reward was opened meanwhile. */
    public static void accept(MachineWire.View view) {
        if (entry == null || view.rows.isEmpty()) return;
        var answer = view.rows.getFirst();
        if (!answer.id.equals(id) || !answer.group.equals(tier) || answer.count != number(banner)) return;
        message = view.message;
        if (!answer.pokemon) return;
        row = answer;
        answered = net.minecraft.Util.getMillis();
        String form = answer.ranges.getOrDefault("form", "");
        if (!form.isBlank() && PreviewCompatHooks.createPokemonStack(PokemonVariantCatalog24.baseId(id), form) instanceof ItemStack formed && !formed.isEmpty()) {
            stack = formed;
            readSpecies();
        }
    }

    private static void readSpecies() {
        try {
            info = RewardStatsMon.read(stack);
        } catch (RuntimeException | LinkageError unknown) {
            info = null;
            System.err.println("[CobbleGacha] Could not read species stats for " + id + ": " + unknown);
        }
    }

    static String pretty(String id) {
        var out = new StringBuilder();
        for (String word : id.substring(id.indexOf(':') + 1).replace('-', '_').split("_")) {
            if (word.isEmpty()) continue;
            if (!out.isEmpty()) out.append(' ');
            out.append(Character.toUpperCase(word.charAt(0))).append(word.substring(1));
        }
        return out.toString();
    }

    // ------------------------------------------------------------------ shop offers

    /** The page's size without its Back button, in its own pixels. */
    public static final int OFFER_WIDTH = 636, OFFER_HEIGHT = 332;

    /** Forgets the offer, so that opening it again starts afresh. */
    public static void closeOffer() { offer = null; }

    private static void openOffer(ShopModel67.Offer shown, ItemStack item) {
        entry = null;
        offer = shown;
        mon = shown.kind.equals("POKEMON");
        id = shown.value;
        stack = item;
        info = null;
        row = null;
        message = "";
        TURN[0] = TURN[1] = 0;
        begin();
        if (!mon) return;
        readSpecies();
        row = new MachineWire.Row();
        row.stats.put("level", shown.level);
        int best = 0;
        for (int i = 0; i < 6; i++) {
            if (shown.ivs[i] < 0) continue;
            row.stats.put(IV[i], shown.ivs[i]);
            if (shown.ivs[i] == 31) best++;
        }
        row.ranges.put("perfect", best == 0 ? "None guaranteed" : best == 6 ? "All six" : best + " guaranteed");
        row.ranges.put("shiny", shown.shiny ? "Yes" : "No");
        row.ranges.put("nature", shown.nature);
        row.ranges.put("ability", shown.ability);
        row.ranges.put("gender", shown.gender.isBlank() ? "" : pretty(shown.gender.toLowerCase(Locale.ROOT)));
        row.icon = shown.heldItem.trim().toLowerCase(Locale.ROOT);
    }

    /**
     * Draws an offer's page with its top left corner at (x, y), scale times its own size. The pointer is in the same
     * coordinates as x and y. facts are the two lines under the model, each a label and its value.
     */
    public static void offer(GuiGraphics g, ShopModel67.Offer shown, Object preview, int color, List<String> chips, String[][] facts,
                             float x, float y, float scale, double mouseX, double mouseY) {
        hovered = ItemStack.EMPTY;
        explained = List.of();
        tile = 0;
        if (!(preview instanceof ItemStack item) || item.isEmpty()) {
            g.drawCenteredString(WishHud30.font(), "Preview unavailable", (int) (x + OFFER_WIDTH * scale / 2), (int) (y + OFFER_HEIGHT * scale / 2), MUTED);
            return;
        }
        if (offer != shown) openOffer(shown, item);
        accent = color;
        offerX = x;
        offerY = y;
        offerScale = scale;
        int mx = (int) Math.floor((mouseX - x) / scale) + 292, my = (int) Math.floor((mouseY - y) / scale) + 66;
        g.flush();
        g.pose().pushPose();
        try {
            g.pose().translate(x, y, 0);
            g.pose().scale(scale, scale, 1);
            g.pose().translate(-292, -66, 0);
            int cx = 928;
            for (String chip : chips) {
                cx -= ProgressPage71.chipWidth(chip);
                ProgressPage71.chip(g, chip, cx, 70, color, true);
                cx -= 6;
            }
            title(g, shown.name, 296, cx);
            stage(g, color);
            int[] box = model();
            boolean turned = TURN[0] != 0 || TURN[1] != 0;
            if (mon) {
                var parsed = new WishHud30.Preview(true, stack);
                FittedPokemonPreview.windowBackground(g, box[0], box[1], box[0] + box[2], box[1] + box[3], 0, 0, parsed);
                FittedPokemonPreview.draw(g, parsed, 410, 214, Math.min(box[2], box[3]), net.minecraft.Util.getMillis(), 0, TURN[0], TURN[1]);
            } else if (!RewardModelPreview.drawCompanion(g, stack, box[0], box[1], box[2], box[3], turned ? TURN[0] : null, TURN[1]))
                RewardModelPreview.draw(g, stack, box[0], box[1], box[2], box[3], turned ? TURN[0] : null, TURN[1], 1, 0, 0);
            facts(g, facts);
            details(g, mon ? null : RewardModelPreview.entity(stack), mx, my);
            g.flush();
        } finally {
            g.pose().popPose();
        }
    }

    /** Whether a press lands on the offer's model, which then follows the mouse. */
    public static boolean onOffer(double x, double y) {
        double a = (x - offerX) / offerScale + 292, b = (y - offerY) / offerScale + 66;
        return offer != null && a >= 292 && a < 528 && b >= 98 && b < 344;
    }

    public static void turnOffer(double across, double down) { WishHud30.turn(TURN, across / offerScale, down / offerScale); }

    // ------------------------------------------------------------------ what both share

    private static void title(GuiGraphics g, String name, int x, int end) {
        double in = enter(opened, 0, 380);
        ProgressPage71.scaled(g, ProgressPage71.fit(name, (int) ((end - 10 - x) / 1.5)), x + (int) ((1 - in) * 26), 71, 1.5f, StatRadar.mix(StatRadar.alpha(INK, 30), INK, in));
    }

    /** Where the model goes: it swells into place as the page opens. */
    private static int[] model() {
        double size = .6 + .4 * (CosmicStage.still() ? 1 : StatRadar.spring((net.minecraft.Util.getMillis() - opened) / 520.0));
        int w = (int) Math.min(220, 220 * size), h = (int) Math.min(216, 216 * size);
        return new int[] {410 - w / 2, 214 - h / 2, w, h};
    }

    private static void facts(GuiGraphics g, String[][] facts) {
        String turn = "Drag any way to rotate";
        text(g, turn, 410 - width(turn) / 2, 328, MUTED);
        ProgressPage71.panel(g, WishFrames.Family.COMPACT, 292, 350, 236, 46, 0xf0142739, accent, .4f);
        for (int i = 0; i < 2; i++) {
            text(g, facts[i][0], 304, 358 + i * 18, MUTED);
            right(g, ProgressPage71.fit(facts[i][1], 202 - width(facts[i][0])), 516, 358 + i * 18, i == 0 ? accent : INK);
        }
    }

    private static void details(GuiGraphics g, LivingEntity entity, int mx, int my) {
        if (mon) pokemon(g, mx, my);
        else if (entity != null) entity(g, entity, mx, my);
        else item(g, mx, my);
    }

    /** The lit platform the model stands over, in its rarity's colour. */
    private static void stage(GuiGraphics g, int color) {
        boolean still = CosmicStage.still();
        double t = CelestialSkin31.clock(), pulse = still ? .5 : .5 + .5 * Math.sin(t * 1.9), in = enter(opened, 60, 500);
        ProgressPage71.panel(g, WishFrames.Family.CARD, 292, 98, 236, 246, 0xa5101c28, color, (float) (.45 + .4 * pulse));
        int tint = color & 0xffffff;
        CelestialSkin31.texture(g, "light_01", 310, 110, 200, 200, (float) (in * (.2 + .1 * pulse)), tint, still ? 0 : (float) (t * .1));
        CelestialSkin31.texture(g, "light_01", 330, 272, 160, 56, (float) (in * (.3 + .12 * pulse)), tint, 0);
        StatRadar.platform(g, 410, 302, (float) (92 * in), (float) (15 * in), color, t * .5, 1);
        StatRadar.platform(g, 410, 302, (float) (70 * in), (float) (10.5 * in), INK, -t * .8, .55);
        g.flush();
        if (still) return;
        for (int i = 0; i < 16; i++) {
            double phase = (t * (.13 + i % 4 * .02) + i * .618) % 1;
            float x = 318 + (i * 47) % 184 + (float) (Math.sin(t * .8 + i * 2.4) * 7), y = (float) (314 - phase * 196), size = i % 3 == 0 ? 9 : 4.5f;
            CelestialSkin31.texture(g, i % 3 == 0 ? "star_04" : "light_01", x, y, size, size, (float) (in * Math.sin(phase * Math.PI) * .75), i % 2 == 0 ? tint : 0xffffff, (float) (t * .4 + i));
        }
    }

    /** 0 to 1 over the given time, starting a little after an event. */
    private static double enter(long from, int after, int length) {
        return CosmicStage.still() ? 1 : StatRadar.ease((net.minecraft.Util.getMillis() - from - after) / (double) length);
    }

    /** Item tooltips, drawn over the page in screen coordinates so they stay readable and on screen. */
    public static void tooltip(GuiGraphics g, int mouseX, int mouseY) {
        if (!hovered.isEmpty()) g.renderTooltip(WishHud30.font(), hovered, mouseX, mouseY);
        else if (!explained.isEmpty()) g.renderComponentTooltip(WishHud30.font(), explained, mouseX, mouseY);
        else return;
        g.flush();
        hovered = ItemStack.EMPTY;
    }

    private static void pokemon(GuiGraphics g, int mx, int my) {
        int edge = CYAN;
        if (info != null) {
            int x = R;
            for (var type : info.types()) {
                if (x == R) edge = type.color();
                ProgressPage71.chip(g, type.name(), x, 98, type.color(), true);
                x += ProgressPage71.chipWidth(type.name()) + 6;
            }
            right(g, info.size(), R + RW, 102, MUTED);
        }
        int level = row == null ? 0 : row.stats.getOrDefault("level", 1), total = info == null ? 0 : Arrays.stream(info.base()).sum();
        String sum = info == null ? "" : "Total " + (int) (total * enter(opened, 150, 900));
        ProgressPage71.heading(g, "BASE STATS", R, 122, TX - 14 - R - width(sum) - 6, CYAN);
        right(g, sum, TX - 14, 121, INK);
        var axes = new StatRadar.Axis[6];
        for (int i = 0; i < 6; i++) {
            int stat = AROUND[i], base = info == null ? 0 : info.base()[stat];
            Integer fixed = row == null ? null : row.stats.get(IV[stat]);
            axes[i] = new StatRadar.Axis(STAT[stat], info == null ? "-" : Integer.toString((int) Math.round(base * enter(opened, 250 + i * 70, 600))),
                    fixed == null ? "" : "IV" + fixed, STAT_COLOR[stat], base / 180.0, base / 180.0);
        }
        int corner = chart(g, axes, edge, mx, my);
        if (corner >= 0 && info != null) {
            int stat = AROUND[corner], base = info.base()[stat];
            Integer fixed = row == null ? null : row.stats.get(IV[stat]);
            var lines = new ArrayList<Component>();
            lines.add(line(STAT[stat] + "  " + base, STAT_COLOR[stat]));
            lines.add(line(base >= 130 ? "Outstanding" : base >= 100 ? "Great" : base >= 80 ? "Good" : base >= 55 ? "Average" : "Low", GOLD));
            lines.add(line(fixed == null ? "IV: random, 0 to 31" : "IV: always " + fixed, INK));
            if (offer != null && offer.statMode.equals("EXACT") && offer.previewStats != null) lines.add(line("Yours will have: " + offer.previewStats[stat], GREEN));
            else if (level > 0) {
                int low = stat(stat, base, fixed == null ? 0 : fixed, level), high = stat(stat, base, fixed == null ? 31 : fixed, level);
                lines.add(line("At level " + level + ": " + (low == high ? low : low + " to " + high), GREEN));
                if (stat != 0) lines.add(line("Before its nature", MUTED));
            }
            explained = lines;
        }

        ProgressPage71.heading(g, offer != null ? "WHAT YOU GET" : "HOW IT IS GIVEN", TX, 122, TW, CYAN);
        if (row == null) {
            boolean late = net.minecraft.Util.getMillis() - asked > 6000;
            String wait = !message.isBlank() ? message : late ? "The server did not answer. Go back and try again." : "Asking the server...";
            int y = 140;
            for (var part : WishHud30.font().split(Component.literal(wait), TW)) {
                g.drawString(WishHud30.font(), part, TX, y, MUTED);
                y += 11;
            }
        } else {
            String nature = row.ranges.getOrDefault("nature", ""), gender = row.ranges.getOrDefault("gender", ""), ability = row.ranges.getOrDefault("ability", "");
            String perfect = row.ranges.getOrDefault("perfect", "None guaranteed").replace(" guaranteed", "");
            String abilities = !ability.isBlank() ? RewardStatsMon.ability(ability) : info == null || info.abilities().isEmpty() ? "Random" : String.join(" or ", info.abilities());
            String shiny = row.ranges.getOrDefault("shiny", "Never");
            tile(g, "Level", Integer.toString((int) Math.round(level * enter(answered, 100, 700))), CYAN, mx, my, "The level it joins you at.");
            if (offer != null) tile(g, "Shiny", shiny, 0xffffd75e, mx, my, offer.shiny ? "This one is shiny." : "This one has its usual colours.");
            else tile(g, "Shiny", shiny, 0xffffd75e, mx, my, "The chance that this Pokemon is shiny", "when you pull it.");
            tile(g, "Nature", nature.isBlank() ? "Random" : RewardStatsMon.nature(nature), 0xffff6fc0, mx, my, "A nature raises one stat by a tenth", "and lowers another.");
            tile(g, "Gender", gender.isBlank() ? "Random" : gender, 0xffb57bff, mx, my, gender.isBlank() ? "Picked the way the species allows." : "Always " + gender.toLowerCase(Locale.ROOT) + ".");
            tile(g, "Perfect IVs", perfect, GREEN, mx, my, "How many of its stats are guaranteed", "the best possible IV of 31.");
            tile(g, "Ability", abilities, 0xffff9a5a, mx, my, ability.isBlank() ? "One of: " + abilities : "Always " + abilities + ".");
        }

        ProgressPage71.heading(g, "HELD ITEM", R, 336, RW, CYAN);
        var held = row == null ? ItemStack.EMPTY : held(row.icon);
        if (!held.isEmpty()) slot(g, held, held.getHoverName().getString(), "Point at it to see what it does.", R, 349, RW, 46, mx, my);
        else if (row == null) slot(g, held, "...", "", R, 349, RW, 46, mx, my);
        else if (row.icon.isBlank()) slot(g, held, "Nothing", "This Pokemon comes without an item.", R, 349, RW, 46, mx, my);
        else slot(g, held, pretty(row.icon), "Your game does not have this item.", R, 349, RW, 46, mx, my);
    }

    /** A stat as the games work it out, before nature and effort values. */
    static int stat(int stat, int base, int iv, int level) {
        int grown = (2 * base + iv) * level / 100;
        return stat != 0 ? grown + 5 : base == 1 ? 1 : grown + level + 10;
    }

    /** Draws the chart and returns the corner under the pointer, or -1. */
    private static int chart(GuiGraphics g, StatRadar.Axis[] axes, int edge, int mx, int my) {
        long now = net.minecraft.Util.getMillis();
        float step = Math.clamp((now - frame) / 130f, 0, 1);
        frame = now;
        int corner = mx < TX - 4 && mx >= R ? StatRadar.at(CX, CY, RADIUS, mx, my) : -1;
        for (int i = 0; i < 6; i++) CORNERS[i] += ((i == corner ? 1 : 0) - CORNERS[i]) * step;
        StatRadar.draw(g, axes, CX, CY, RADIUS, edge, now - opened, CORNERS);
        return corner;
    }

    /** One fact in the right-hand column. They slide in one after another and light up under the pointer. */
    private static void tile(GuiGraphics g, String label, String value, int color, int mx, int my, String... help) {
        int at = tile++, y = 137 + at * 32;
        double in = enter(answered, at * 65, 360);
        if (in < .04) return;
        boolean hover = inside(mx, my, TX, y, TW, 28);
        int x = TX + (int) Math.round((1 - in) * 46);
        float heat = warm(at, hover);
        ProgressPage71.panel(g, WishFrames.Family.COMPACT, x, y, R + RW - x, 28, StatRadar.mix(0xf0122436, StatRadar.alpha(color, 240), .22 * heat), color, .3f + .7f * heat);
        ProgressPage71.fill(g, x + 6, y + 7, 2, 14, color);
        text(g, label, x + 13, y + 10, MUTED);
        right(g, ProgressPage71.fit(value, R + RW - 9 - x - 13 - width(label) - 8), R + RW - 9, y + 10, heat > .5f ? color : INK);
        if (!hover) return;
        var lines = new ArrayList<Component>();
        lines.add(line(label + "  " + value, color));
        for (String part : help) lines.add(line(part, INK));
        explained = lines;
    }

    private static float warm(int at, boolean hover) {
        float step = Math.clamp(Minecraft.getInstance().getTimer().getRealtimeDeltaTicks() / 2.2f, 0, 1);
        return TILES[at] += ((hover ? 1 : 0) - TILES[at]) * step;
    }

    private static Component line(String text, int color) { return Component.literal(text).withStyle(style -> style.withColor(color & 0xffffff)); }

    static ItemStack held(String id) {
        if (id.isBlank()) return ItemStack.EMPTY;
        var key = ResourceLocation.tryParse(id.contains(":") ? id : "cobblemon:" + id);
        return key == null ? ItemStack.EMPTY : BuiltInRegistries.ITEM.getOptional(key).map(ItemStack::new).orElse(ItemStack.EMPTY);
    }

    private static void entity(GuiGraphics g, LivingEntity entity, int mx, int my) {
        var settings = CompanionRewards.settings(stack);
        var registries = entity.registryAccess();
        var tags = new ArrayList<String>();
        var kind = CompanionRewards.kind(stack);
        if (kind != null) tags.add(kind.label);
        if (CompanionRewards.owned(stack, settings) && CompanionRewards.ownershipAvailable(entity)) tags.add("Already yours");
        if (settings.getBoolean("Persistent")) tags.add("Never despawns");
        if (settings.getBoolean("Glow")) tags.add("Glows");
        if (settings.getBoolean("Silent")) tags.add("Silent");
        int x = R;
        for (String tag : tags) {
            int w = ProgressPage71.chipWidth(tag);
            if (x + w > R + RW) break;
            ProgressPage71.chip(g, tag, x, 98, x == R ? GOLD : CYAN, true);
            x += w + 6;
        }
        var gear = new EnumMap<EquipmentSlot, ItemStack>(EquipmentSlot.class);
        for (var slot : CompanionRewards.SLOTS) gear.put(slot, CompanionRewards.equipment(settings, slot, registries));

        ProgressPage71.heading(g, "STATS", R, 122, TX - 14 - R, CYAN);
        var stats = List.of(
                measure("Health", entity, Attributes.MAX_HEALTH, gear, 1, "", 100, STAT_COLOR[0], "How much damage it can take."),
                measure("Attack", entity, Attributes.ATTACK_DAMAGE, gear, 1, "", 20, STAT_COLOR[1], "The damage of each of its hits."),
                measure("Armor", entity, Attributes.ARMOR, gear, 1, "", 30, STAT_COLOR[2], "Softens the hits it takes."),
                measure("Knockback", entity, Attributes.KNOCKBACK_RESISTANCE, gear, 100, "%", 1, STAT_COLOR[3], "How well it stands its ground when hit."),
                measure("Size", entity, Attributes.SCALE, gear, 100, "%", 2, STAT_COLOR[4], "Its size next to the usual one."),
                measure("Speed", entity, Attributes.MOVEMENT_SPEED, gear, 1, "", .5, STAT_COLOR[5], "How fast it moves. Yours is 0.1."));
        int corner = chart(g, stats.stream().map(Measure::axis).toArray(StatRadar.Axis[]::new), accent, mx, my);
        if (corner >= 0) explained = stats.get(corner).lines;

        ProgressPage71.heading(g, "EQUIPMENT", TX, 122, TW, CYAN);
        String[] names = {"Head", "Chest", "Legs", "Feet", "Main hand", "Off hand"};
        for (int i = 0; i < names.length; i++) {
            var slot = CompanionRewards.SLOTS.get(i);
            var worn = gear.get(slot);
            String note = names[i] + (!worn.isEmpty() && CompanionRewards.hiddenArmor(settings, slot) ? " (look hidden)" : "");
            double in = enter(opened, 120 + i * 65, 360);
            if (in < .04) continue;
            int sx = TX + (int) Math.round((1 - in) * 46);
            slot(g, worn, worn.isEmpty() ? "Empty" : worn.getHoverName().getString(), note, sx, 137 + i * 32, R + RW - sx, 29, mx, my);
        }

        var skins = CompanionRewards.awSkins(settings, registries);
        ProgressPage71.heading(g, "SKINS", R, 336, RW, CYAN);
        ProgressPage71.panel(g, WishFrames.Family.COMPACT, R, 349, RW, 46, 0xf0142739, skins.isEmpty() ? 0xffc9d4dc : GOLD, skins.isEmpty() ? .2f : .5f);
        if (skins.isEmpty()) {
            text(g, gear.values().stream().allMatch(ItemStack::isEmpty) ? "This companion comes without equipment or skins." : "This companion wears no skins.", R + 14, 368, MUTED);
            return;
        }
        int shown = Math.min(skins.size(), 11), at = R + 12;
        for (int n = 0; n < shown; n++, at += 32) {
            double in = enter(opened, 350 + n * 55, 420);
            if (in < .04) continue;
            var skin = skins.get(n).stack();
            boolean hover = inside(mx, my, at, 358, 28, 28);
            int bob = CosmicStage.still() ? 0 : (int) Math.round(Math.sin(CelestialSkin31.clock() * 2 + n * .7) * 1.4), size = (int) ((hover ? 28 : 24) * in);
            if (hover) CelestialSkin31.texture(g, "light_01", at - 8, 350, 44, 44, .8f, GOLD & 0xffffff, 0);
            ProgressPage71.item(g, skin, at + 14 - size / 2, 372 - size / 2 + bob, size);
            if (hover) hovered = skin;
        }
        if (skins.size() > shown) text(g, "+" + (skins.size() - shown), at + 2, 368, MUTED);
    }

    record Measure(StatRadar.Axis axis, List<Component> lines) {}

    /** One attribute for the chart, with what the companion's gear adds to it. most is the value that reaches the rim. */
    static Measure measure(String label, LivingEntity entity, Holder<Attribute> attribute, Map<EquipmentSlot, ItemStack> gear,
                                   double unit, String suffix, double most, int color, String help) {
        var lines = new ArrayList<Component>();
        var instance = entity.getAttribute(attribute);
        if (instance == null) {
            lines.add(line(label, color));
            lines.add(line("This companion has none.", INK));
            return new Measure(new StatRadar.Axis(label, "None", "", color, 0, 0), lines);
        }
        double base = instance.getBaseValue(), added = 0;
        var from = new ArrayList<Component>();
        for (var worn : gear.entrySet()) {
            double[] sum = {0};
            if (!worn.getValue().isEmpty()) worn.getValue().forEachModifier(worn.getKey(), (Holder<Attribute> changed, AttributeModifier modifier) -> {
                if (changed.equals(attribute) && modifier.operation() == AttributeModifier.Operation.ADD_VALUE) sum[0] += modifier.amount();
            });
            if (Math.abs(sum[0]) < .0001) continue;
            added += sum[0];
            from.add(line((sum[0] > 0 ? "+" : "") + decimal(sum[0] * unit) + suffix + "  " + worn.getValue().getHoverName().getString(), GREEN));
        }
        double total = base + added;
        lines.add(line(label + "  " + decimal(total * unit) + suffix, color));
        lines.add(line(help, INK));
        if (!from.isEmpty()) {
            lines.add(line(decimal(base * unit) + suffix + "  on its own", MUTED));
            lines.addAll(from);
        }
        double count = enter(opened, 250, 900);
        String value = decimal(total * unit * count);
        // Counting up in the steps of the final number keeps the digits from flickering.
        if (count < 1 && Math.abs(total * unit) >= 10) value = Long.toString(Math.round(total * unit * count));
        return new Measure(new StatRadar.Axis(label, value + suffix, Math.abs(added) < .0001 ? "" : (added > 0 ? "+" : "") + decimal(added * unit) + suffix, color,
                Math.sqrt(Math.max(0, base) / most), Math.sqrt(Math.max(0, total) / most)), lines);
    }

    private static void item(GuiGraphics g, int mx, int my) {
        ProgressPage71.heading(g, "ITEM STATS", R, 102, RW, CYAN);
        fact(g, 0, "Stack size", Integer.toString(stack.getMaxStackSize()), CYAN, R, 115, mx, my);
        fact(g, 1, "Durability", stack.isDamageableItem() ? (stack.getMaxDamage() - stack.getDamageValue()) + " / " + stack.getMaxDamage() : "Never wears out", GREEN, R2, 115, mx, my);
        fact(g, 2, "From", pretty(BuiltInRegistries.ITEM.getKey(stack.getItem()).getNamespace()), 0xffb57bff, R, 145, mx, my);
        fact(g, 3, "Rarity", pretty(stack.getRarity().name().toLowerCase(Locale.ROOT)), GOLD, R2, 145, mx, my);

        ProgressPage71.heading(g, "DETAILS", R, 184, RW, CYAN);
        var client = Minecraft.getInstance();
        var lines = new ArrayList<FormattedCharSequence>();
        var details = stack.getTooltipLines(Item.TooltipContext.of(client.level), client.player, TooltipFlag.NORMAL);
        // The first line is the name, which the page already shows.
        for (int i = 1; i < details.size(); i++)
            if (!details.get(i).getString().isBlank()) lines.addAll(WishHud30.font().split(details.get(i), RW - 10));
        int top = 199;
        if (CompanionRewards.kind(stack) == CompanionRewards.Kind.RANDOM) {
            text(g, "Summons a random companion, so its stats are not known yet.", R + 4, top, GOLD);
            top += 14;
        } else if (lines.isEmpty()) text(g, "No enchantments, effects or other details.", R + 4, top, MUTED);
        int room = (396 - top) / 12, shown = lines.size() > room ? room - 1 : lines.size();
        for (int i = 0; i < shown; i++) {
            double in = enter(opened, 160 + i * 40, 300);
            if (in >= .08) g.drawString(WishHud30.font(), lines.get(i), R + 4 + (int) ((1 - in) * 18), top + i * 12, StatRadar.alpha(INK, (int) (255 * in)));
        }
        if (shown == lines.size()) return;
        text(g, "Point at the item to read the other " + (lines.size() - shown) + " lines.", R + 4, top + shown * 12, MUTED);
        if (inside(mx, my, 300, 106, 220, 216)) hovered = stack;
    }

    // ------------------------------------------------------------------ pieces

    private static String decimal(double value) {
        return String.format(Locale.ROOT, "%.2f", value).replaceAll("\\.?0+$", "");
    }

    private static void fact(GuiGraphics g, int at, String label, String value, int color, int x, int y, int mx, int my) {
        double in = enter(opened, 80 + at * 70, 360);
        float heat = warm(at, inside(mx, my, x, y, HALF, 26));
        if (in < .04) return;
        int shift = (int) Math.round((1 - in) * 30);
        ProgressPage71.panel(g, WishFrames.Family.COMPACT, x + shift, y, HALF - shift, 26, StatRadar.mix(0xf0122436, StatRadar.alpha(color, 240), .22 * heat), color, .3f + .7f * heat);
        ProgressPage71.fill(g, x + shift + 6, y + 6, 2, 14, color);
        text(g, label, x + shift + 13, y + 9, MUTED);
        right(g, ProgressPage71.fit(value, HALF - shift - 30 - width(label)), x + HALF - 9, y + 9, heat > .5f ? color : INK);
    }

    private static void slot(GuiGraphics g, ItemStack held, String name, String note, int x, int y, int w, int h, int mx, int my) {
        boolean empty = held.isEmpty(), hover = !empty && inside(mx, my, x, y, w, h);
        double t = CosmicStage.still() ? 0 : CelestialSkin31.clock();
        ProgressPage71.panel(g, WishFrames.Family.COMPACT, x, y, w, h, hover ? 0xf01f3d52 : 0xf0142739, empty ? 0xffc9d4dc : GOLD, empty ? .2f : hover ? 1 : (float) (.55 + .2 * Math.sin(t * 2 + y * .05)));
        int size = h - 12, left = x + 10, tx = left + size + 8, top = y + (h - 19) / 2;
        if (!empty) CelestialSkin31.texture(g, "light_01", left - size * .3f, y + 6 - size * .3f, size * 1.6f, size * 1.6f, hover ? .9f : .45f, GOLD & 0xffffff, (float) (t * .3));
        if (empty) ProgressPage71.fill(g, left, y + 6, size, size, 0x60081016);
        else ProgressPage71.item(g, held, left, y + 6, size);
        text(g, ProgressPage71.fit(name, x + w - 8 - tx), tx, top, empty ? MUTED : INK);
        text(g, ProgressPage71.fit(note, x + w - 8 - tx), tx, top + 11, MUTED);
        if (hover) hovered = held;
    }

    private static boolean inside(int mx, int my, int x, int y, int w, int h) { return mx >= x && mx < x + w && my >= y && my < y + h; }
    private static int width(String text) { return WishHud30.font().width(text); }
    private static void text(GuiGraphics g, String text, int x, int y, int color) { WishHud30.text(g, text, x, y, color); }
    private static void right(GuiGraphics g, String text, int x, int y, int color) { WishHud30.text(g, text, x - width(text), y, color); }
}
