package com.cobbleserverutils.client;

import com.cobbleserverutils.animation.PokemonCardSupport;
import com.cobbleserverutils.compat.FittedPokemonPreview;
import com.cobbleserverutils.mode.CompanionRewards;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.math.Axis;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.regex.Pattern;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import org.lwjgl.opengl.GL11;

/** What is printed on one reward's card: GPT's foil front with the live Pokemon or companion, and the back with its moving shine. */
final class PrismCard {
    private static final int[] TYPE_GLOW = {0xffb962, 0xff8a4d, 0x62b4ff, 0x79ffc6, 0xffe066, 0x9cceff, 0xff8f7a, 0xd08bff, 0xe9bd7d, 0xa9c8ff, 0xff8fc8, 0xc8f06a, 0xdcc48f, 0xa98cff, 0x8f9bff, 0x9c8fb5, 0xb9d3e6, 0xffb3e2};
    private static final int[] TINT = {0xc6d4df, 0x70edff, 0xd6a0ff, 0xffc866, 0xffab78}, SHADOW = {0x8596aa, 0x2e9bb5, 0x9963d8, 0xd1822a, 0xfa4957};
    private static final int[] INK = {0xff4d5973, 0xff0a1021, 0xff263049, 0xff060a17};
    private static final int[] SHIMMER = {0xffffdb86, 0xfffffdce, 0xffaef9fe, 0xffbdabff, 0xffff9788, 0xfffffddd, 0xfffdb756, 0xffffdb86};
    private static final Pattern LEVEL = Pattern.compile("(?i)Lv\\.?\\s*(\\d+)");
    private static final Pattern SHINY = Pattern.compile("(?i)[✦★]?\\s*\\bshiny\\b");
    private static final ResourceLocation ICONS = ResourceLocation.fromNamespaceAndPath("cobblemon", "textures/gui/types.png");
    private static final double TAU = 2 * Math.PI;
    /** Which of the foil designs a companion gets for each rarity. */
    private static final String[] COMPANION = {"steel", "ice", "ghost", "electric", "fairy"};

    final String description, category, name, level;
    final PokemonCardSupport.Parsed parsed;
    final int rarity;
    /** The key of its foil design, or null for rewards that keep the older fronts. */
    final String design;
    final boolean shiny;
    /** The summoning item, when the reward is a companion whose model and stats can be shown. */
    private final ItemStack companion;
    private final int number;
    private final int[] types;
    private static boolean warned;

    /**
     * What a card of the gallery says where a won card has its number, its rarity and the IVs. stats are a species' own
     * six, or null, which leaves the chart to a companion or to the name of the landscape and the finish.
     */
    record Print(String serial, String label, int[] stats, String scene, String finish) {}
    private final Print print;

    /** A card of the gallery: a Pokemon when there is a stack of one, and an empty design otherwise. */
    PrismCard(String name, String design, int[] types, Object pokemon, Print print) {
        rarity = 0;
        description = name;
        parsed = new PokemonCardSupport.Parsed(name, name, null, pokemon != null, pokemon, null, 1);
        companion = ItemStack.EMPTY;
        this.name = name.toUpperCase(Locale.ROOT);
        this.design = design;
        this.types = types;
        this.print = print;
        number = PrismArt.fronts().indexOf(design);
        level = "";
        shiny = false;
        category = "pokemon";
    }

    /** A card of the gallery with the companion that an item summons. */
    PrismCard(ItemStack companion, String design, Print print) {
        rarity = Math.max(0, Arrays.asList(COMPANION).indexOf(design));
        description = name = companionName(companion);
        parsed = new PokemonCardSupport.Parsed(name, name, null, false, null, companion, 1);
        this.companion = RewardModelPreview.entity(companion) == null ? ItemStack.EMPTY : companion;
        this.design = design;
        types = new int[0];
        this.print = print;
        number = PrismArt.fronts().indexOf(design);
        level = "";
        shiny = false;
        category = "waifu";
    }

    /** The design of a companion that has no rarity, always the same one for her. */
    static String companionDesign(String id) { return COMPANION[Math.floorMod(id.hashCode(), COMPANION.length)]; }

    PrismCard(int rarity, String description) { this(rarity, description, ItemStack.EMPTY); }

    /** offered is the banner's own item, which knows how a companion was set up; empty when there is none. */
    PrismCard(int rarity, String description, ItemStack offered) {
        this.rarity = Math.clamp(rarity, 0, 4);
        this.description = description;
        print = null;
        parsed = PokemonCardSupport.parse(description);
        types = parsed.pokemon() ? types(parsed) : new int[0];
        ItemStack item = parsed.pokemon() ? ItemStack.EMPTY : offered.isEmpty() ? item(parsed) : offered;
        boolean waifu = CompanionRewards.kind(item) != null;
        companion = waifu && RewardModelPreview.entity(item) != null ? item : ItemStack.EMPTY;
        String key = !companion.isEmpty() ? COMPANION[this.rarity] : PackTable.key(Arrays.stream(types).mapToObj(PackTable.TYPES::get).toList());
        number = key == null ? -1 : PrismArt.fronts().indexOf(key);
        design = number < 0 ? null : key;
        name = companion.isEmpty() ? SHINY.matcher(PackCard47.name(parsed.displayName())).replaceAll("").strip() : companionName(companion);
        var found = LEVEL.matcher(description);
        level = found.find() ? found.group(1) : "";
        shiny = parsed.pokemon() && SHINY.matcher(description).find();
        category = parsed.pokemon() ? "pokemon" : waifu ? "waifu" : "item";
    }

    private static ItemStack item(PokemonCardSupport.Parsed parsed) {
        Object item = parsed.itemStack();
        if (item == null) item = RewardItems48.resolve(PackCard47.name(parsed.displayName()));
        return item instanceof ItemStack stack ? stack : ItemStack.EMPTY;
    }

    /** The name it was given, or else its own. */
    private static String companionName(ItemStack stack) {
        var settings = CompanionRewards.settings(stack);
        String given = settings.getString("Name").isBlank() ? "" : CompanionRewards.customName(settings).getString().strip();
        return given.isEmpty() ? CompanionRewards.name(stack).getString() : given;
    }

    private static Object call(Object on, String name, Object... values) throws ReflectiveOperationException {
        for (var method : on.getClass().getMethods()) {
            if (!method.getName().equals(name) || method.getParameterCount() != values.length) continue;
            boolean fits = true;
            for (int i = 0; i < values.length; i++) fits &= method.getParameterTypes()[i].isInstance(values[i]);
            if (fits) return method.invoke(on, values);
        }
        throw new NoSuchMethodException(on.getClass().getName() + "." + name);
    }

    private static int type(Object type) throws ReflectiveOperationException { return PackTable.TYPES.indexOf(String.valueOf(call(type, "getName")).toLowerCase(Locale.ROOT)); }

    /** The places of its types in the list above, the main one first; empty when one of them is not known. */
    private static int[] types(PokemonCardSupport.Parsed parsed) {
        try {
            Object species = call(((ItemStack) parsed.stack()).getItem(), "getSpeciesAndAspects", parsed.stack());
            Object form = call(call(species, "getFirst"), "getForm", call(species, "getSecond")), second = call(form, "getSecondaryType");
            int first = type(call(form, "getPrimaryType")), other = second == null ? first : type(second);
            return first < 0 || other < 0 ? new int[0] : first == other ? new int[] {first} : new int[] {first, other};
        } catch (ReflectiveOperationException | RuntimeException failure) {
            if (!warned) System.err.println("[CobbleGacha] A Pokemon's types could not be read: " + failure);
            warned = true;
            return new int[0];
        }
    }

    int glow() { return types.length == 0 || design == null ? TINT[rarity] : TYPE_GLOW[types[0]]; }

    String back() { return "back/" + category + "_" + PackTable.RARITIES[rarity] + ".jpg"; }

    List<String> pictures() {
        return design == null ? List.of(back()) : List.of(back(), "front/" + design + "_a.jpg", "front/" + design + "_b.jpg", "front/" + design + "_s.jpg");
    }

    /** The pictures of the front alone. */
    List<String> fronts() { return List.of("front/" + design + "_a.jpg", "front/" + design + "_b.jpg", "front/" + design + "_s.jpg"); }

    private static void picture(GuiGraphics g, String name, double x, double y, double w, double h, double strength) {
        int id = PrismArt.get(name);
        if (id == 0) return;
        ResonanceArt.begin(g, id);
        ResonanceArt.corner((float) x, (float) y, 0, 0, 0xffffff, (float) strength, false);
        ResonanceArt.corner((float) x, (float) (y + h), 0, 1, 0xffffff, (float) strength, false);
        ResonanceArt.corner((float) (x + w), (float) (y + h), 1, 1, 0xffffff, (float) strength, false);
        ResonanceArt.corner((float) (x + w), (float) y, 1, 0, 0xffffff, (float) strength, false);
        ResonanceArt.end();
    }

    // ------------------------------------------------------------------ back

    /** x and y say where the pointer is over the card, from -1 to 1. */
    void paintBack(GuiGraphics g, float pixels, double t, double x, double y, boolean still) {
        picture(g, back(), 0, 0, 168, 240, 1);
        if (still) return;
        int tint = TINT[rarity], shade = SHADOW[rarity];
        var pose = g.pose();
        pose.pushPose();
        pose.translate(84, 120, 0);
        pose.scale(.4f, .4f, 1);
        double phase = t % 5.6, m = phase * 290 - 420 + x * 112 + y * 40, turn = .42 + x * .15, cos = Math.cos(turn), sin = Math.sin(turn);
        PrismPen.begin(g, pixels * .4f, true);
        PrismPen.alpha = .84f + .04f * rarity;
        PrismPen.band((m - 115) * cos, (m - 115) * sin, (m + 115) * cos, (m + 115) * sin, new double[] {0, .16, .32, .45, .52, .61, .76, .9, 1},
                shade, shade | 0x03000000, shade | 0x0e000000, tint | 0x19000000, tint | 0x1c000000, tint | 0x18000000, shade | 0x09000000, shade | 0x02000000, shade);
        PrismPen.alpha = 1;
        if (x != 0 || y != 0) light(x * 168, y * 242, 213, .23, tint);
        for (int j = 0; j < 2; j++) {
            // Two lights chasing each other around the emblem.
            double a = t * .84 + x * .7 + j * Math.PI, strength = j == 0 ? .93 : .55;
            for (int i = 0; i < 24; i++) {
                double p = a - .72 + .03 * i, q = p + .03;
                PrismPen.line(126 * Math.cos(p), 126 * Math.sin(p), 126 * Math.cos(q), 126 * Math.sin(q), 1.8,
                        PrismPen.fade(PrismPen.mix(tint, 0xffffffff, i / 24d), strength), PrismPen.fade(PrismPen.mix(tint, 0xffffffff, (i + 1) / 24d), strength));
            }
            light(126 * Math.cos(a), 126 * Math.sin(a), 17, j == 0 ? .58 : .32, tint);
        }
        for (int j = 0; j <= rarity; j++) twinkle((j - rarity / 2d) * 32, 236, Math.exp(-Math.pow((phase - 2.68 - j * .17) / .19, 2)), tint);
        double pulse = Math.pow(.5 + .5 * Math.cos(TAU * (t - 1.3) / 3.4), 7);
        if (category.equals("pokemon")) {
            light(0, 0, 40, .15 + .38 * pulse, tint);
            twinkle(-63, -69, pulse, tint);
        } else if (category.equals("waifu")) {
            twinkle(62, -57, pulse, tint);
            twinkle(0, 16, Math.pow(.5 + .5 * Math.cos(TAU * (t - 1.85) / 3.4), 10) * .8, tint);
        } else {
            twinkle(-69, -43, pulse, tint);
            for (int i = 0; i < 3; i++) {
                // Bubbles rising in the potion.
                double p = (t * .48 + i / 3d) % 1, u = Math.sin(p * Math.PI), bx = 11 * Math.sin(p * 5 + i * 4), by = 19 - p * 63;
                double px = bx * Math.cos(.314) - by * Math.sin(.314), py = bx * Math.sin(.314) + by * Math.cos(.314);
                PrismPen.path(PrismPen.oval(px, py, 1 + u * 3, 1 + u * 3, 18), true, 1.4, PrismPen.fade(0xff000000 | tint, u * .88));
            }
        }
        PrismPen.end();
        pose.popPose();
    }

    private static void light(double x, double y, double r, double strength, int tint) { PrismPen.glow(x, y, r, r, PrismPen.fade(0xff000000 | tint, strength)); }

    private static void twinkle(double x, double y, double p, int tint) {
        if (p < .015) return;
        light(x, y, 23 + p * 10, p * .56, tint);
        PrismPen.glint(x, y, p * 10, p * 13, PrismPen.fade(0xffffffff, p));
    }

    // ------------------------------------------------------------------ front

    /** Measures a companion's model. Call it before drawing the card, while the window is being drawn to. */
    void measure(GuiGraphics g) {
        if (!companion.isEmpty() && design != null) RewardModelPreview.measure(g, companion);
    }

    /** a is how long the front has been up in seconds, and m where the pointer is across it, from -0.5 to 0.5. */
    void paintFront(GuiGraphics g, float pixels, double a, double m, boolean still, int index) {
        if (design == null) {
            PackCard47.draw(g, parsed, description, rarity, true, index);
            return;
        }
        double foil = still ? 0 : a;
        picture(g, "front/" + design + "_a.jpg", 0, 0, 168, 240, 1);
        double tilt = Math.sin(foil * 1.44 + number * .52) * .38 + m * .96;
        picture(g, "front/" + design + "_b.jpg", 0, 0, 168, 240, Math.clamp(.48 + tilt, 0, 1));
        if (!companion.isEmpty()) {
            // GPT's designs have POKEMON printed on their ribbon.
            PrismPen.begin(g, pixels, false);
            PrismPen.across(12.5, 6.6, 40, 6.4, 0xff15172e, 0xff15172e);
            PrismPen.end();
            PrismType.draw(g, "WAIFU", 14.5, 12, 5.9, .75, -.2, 1, 0xffffffff, 0xff000000 | PrismPen.mix(0xff000000 | TINT[rarity], 0xffffffff, .35));
        }
        PrismPen.begin(g, pixels, false);
        double offset = tilt * 230 + 75, beam = 84 + Math.sin(foil * 1.12 + number * .35) * 124 + m * 180;
        PrismPen.band(offset - 99, 0, offset + 8, 40, null, 0x00ffffff, 0x2c25396a, 0x33ffffff, 0xbbffffff, 0x22ffffff, 0x292b2455, 0x00ffffff);
        PrismPen.band(beam - 28, 0, beam + 26, 13, null, 0x00ffffff, 0x3260edf9, 0x77ffffff, 0x5affc6ec, 0x00ffffff);
        double[] edges = {2.6, 30.9, 32.5, 137, 139, 146, 147, 208, 215, 237};
        for (int k = 0; k < edges.length; k++) PrismPen.across(65 + 70 * Math.sin(foil * 1.42 + k * .73 + m * 3), edges[k], 38, .52, 0x00ffffff, 0xffffffff, 0x00ffffff);
        PrismPen.end();

        picture(g, "front/" + design + "_s.jpg", 14, 35, 140, 100, 1);
        if (parsed.pokemon() || !companion.isEmpty()) model(g, pixels, index, foil);
        if (shiny) shiny(g, pixels, foil);

        print(g, name, 11.6, 26.6, 12.2 * Math.min(1, (!companion.isEmpty() ? 142 : print == null ? 105 : types.length == 2 ? 112 : 125) / PrismType.width(name, 12.2, -.24)), -.24, -.075, false);
        if (!level.isEmpty()) print(g, "LV. " + level, 115, 13.2, 7.5, .12, -.075, true);
        PrismPen.begin(g, pixels, false);
        for (int j = 0; j < types.length; j++) {
            double x = 149 - (types.length - 1 - j) * 19.5;
            double[][] ring = PrismPen.oval(x, 18, 9.3, 9.3, 48);
            int[] metal = new int[48];
            for (int i = 0; i < 48; i++) metal[i] = PrismPen.at((ring[i][1] - 8) / 20, 0xffffffff, 0xff536884, 0xffebffff);
            PrismPen.dot(x, 18, 9.65, 0xff1e1c35);
            PrismPen.shape(x, 18, 0xff536884, ring, metal);
        }
        PrismPen.end();
        for (int j = 0; j < types.length; j++) icon(g, types[j], 149 - (types.length - 1 - j) * 19.5 - 8.8, 9.2, 17.6);

        var pose = g.pose();
        pose.pushPose();
        pose.translate(12, 148, 0);
        if (print != null && print.stats != null) PrismRadar.base(g, pixels, print.stats, still ? 4 : a, still);
        else if (print != null && companion.isEmpty()) {
            PrismRadar.plain(g, pixels);
            PrismType.draw(g, print.scene, 72 - PrismType.width(print.scene, 9, 0) / 2, 27, 9, 0, 0, 1, 0xfffff0c8, 0xfffff0c8);
            PrismType.draw(g, print.finish, 72 - PrismType.width(print.finish, 6.6, 0) / 2, 41, 6.6, 0, 0, 1, 0xffa7c2e8, 0xffa7c2e8);
        } else if (companion.isEmpty()) PrismRadar.draw(g, pixels, parsed.ivs(), still ? 4 : a, still);
        else if (RewardModelPreview.entity(companion) instanceof LivingEntity entity) PrismRadar.draw(g, pixels, entity, still ? 4 : a, still);
        pose.popPose();
        seal(g, pixels, foil * .9 + m);
        print(g, print != null ? print.serial : companion.isEmpty() ? String.format(Locale.ROOT, "%03d / %03d", number + 1, PrismArt.fronts().size()) : "x " + parsed.itemCount(), 36, 226.9, 6.4, .22, 0, false);
        String label = print == null ? PackClient46.rarity(rarity) : print.label;
        print(g, label, 143, 227.1, 6.9 * Math.min(1, 66 / PrismType.width(label, 6.9, .64)), .64, -.11, true);
    }

    private static void print(GuiGraphics g, String text, double x, double y, double size, double spacing, double slant, boolean right) {
        if (right) x -= PrismType.width(text, size, spacing);
        PrismType.draw(g, text, x, y + .38, size, spacing, slant, 1, 0x91ffffff);
        PrismType.draw(g, text, x, y, size, spacing, slant, 1, INK);
    }

    static void icon(GuiGraphics g, int type, double x, double y, double size) {
        g.flush();
        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        var pose = g.pose();
        pose.pushPose();
        pose.translate(x, y, 0);
        pose.scale((float) size / 36, (float) size / 36, 1);
        g.blit(ICONS, 0, 0, type * 36, 0, 36, 36, 648, 36);
        g.flush();
        pose.popPose();
    }

    /** The live model standing in the picture, with its shadow. */
    private void model(GuiGraphics g, float pixels, int index, double a) {
        PrismPen.begin(g, pixels, false);
        PrismPen.glow(90, 121, 38, 6, 0x8c0b1222);
        PrismPen.glow(90, 121.8, 24, 2.6, 0xbc0b1222);
        PrismPen.end();
        var pose = g.pose();
        pose.pushPose();
        // Nothing may reach over the picture's frame.
        RenderSystem.enableScissor(Math.round(14 * pixels), Math.round(105 * pixels), Math.round(140 * pixels), Math.round(100 * pixels));
        try {
            pose.translate(90, 122.5, 0);
            RenderSystem.depthMask(true);
            RenderSystem.enableDepthTest();
            if (companion.isEmpty()) FittedPokemonPreview.drawGrounded(g, parsed, 148, 102, index, 0, 13, 0, 7);
            else {
                pose.translate(0, 3, 0);
                pose.mulPose(Axis.YP.rotationDegrees((float) (-10 + 9 * Math.sin(a * .85))));
                RewardModelPreview.drawGrounded(g, companion, 136, 72, 60);
            }
        } finally {
            g.flush();
            RenderSystem.clear(GL11.GL_DEPTH_BUFFER_BIT, Minecraft.ON_OSX);
            RenderSystem.disableScissor();
            pose.popPose();
        }
    }

    private static void shiny(GuiGraphics g, float pixels, double a) {
        double wide = PrismType.width("SHINY", 5.4, .4), pulse = 2.5 + .9 * Math.sin(a * 4);
        PrismPen.begin(g, pixels, false);
        PrismPen.pill(17.4, 38.4, wide + 14.2, 9.2, 0xfffff2c4);
        PrismPen.pill(18, 39, wide + 13, 8, 0xff2a1c0c);
        PrismPen.glint(23.4, 43, pulse, pulse, 0xffffe58a);
        for (int i = 0; i < 9; i++) {
            double u = (a * .31 + i * .618) % 1, s = Math.pow(Math.sin(u * Math.PI), 3) * (2 + i % 3);
            PrismPen.glint(28 + i * 47 % 116, 126 - u * 74, s, s, i % 2 == 0 ? 0xe6ffffff : 0xe6ffe58a);
        }
        PrismPen.end();
        PrismType.draw(g, "SHINY", 28, 45, 5.4, .4, -.11, 1, 0xfffffbe6, 0xffffd367);
    }

    private static int shimmer(double angle, double spin) { return PrismPen.at(((angle - spin) / TAU % 1 + 1) % 1, SHIMMER); }

    /** The CobbleGacha seal, engraved like a coin, and the rarity's star. */
    private static void seal(GuiGraphics g, float pixels, double spin) {
        double x = 21, y = 224.4;
        PrismPen.begin(g, pixels, false);
        double[][] ring = new double[144][];
        int[] metal = new int[144];
        for (int i = 0; i < 144; i++) {
            double t = TAU * i / 144, r = 1 + .044 * Math.cos(24 * t);
            ring[i] = new double[] {x + 11.3 * r * Math.cos(t), y + 7.55 * r * Math.sin(t)};
            metal[i] = shimmer(t, spin);
        }
        PrismPen.path(ring, true, 1.1, 0xff151624);
        PrismPen.shape(x, y, 0xffe9d9b4, ring, metal);
        PrismPen.shape(x, y, 0xff101428, PrismPen.oval(x, y, 10.6, 6.9, 64), 0xff101428);
        for (int i = 0; i < 32; i++) {
            double turn = i * TAU / 32, cx = x + 4 * Math.cos(turn), cy = y + 2.4 * Math.sin(turn);
            double[] last = null;
            for (int k = 0; k <= 28; k++) {
                double t = TAU * k / 28, ex = 5.8 * Math.cos(t), ey = 3.9 * Math.sin(t);
                double[] p = {cx + ex * Math.cos(turn) - ey * Math.sin(turn), cy + ex * Math.sin(turn) + ey * Math.cos(turn)};
                boolean within = Math.hypot((p[0] - x) / 10.6, (p[1] - y) / 6.9) < 1;
                if (last != null && within) {
                    int color = shimmer(Math.atan2(p[1] - y, p[0] - x), spin);
                    PrismPen.line(last[0], last[1], p[0], p[1], .16, color, color);
                }
                last = within ? p : null;
            }
        }
        double[][] middle = PrismPen.oval(x, y, 7.7, 4.95, 64);
        PrismPen.shape(x, y, 0xff12132c, middle, 0xff12132c);
        PrismPen.path(middle, true, .2, shimmer(2, spin));
        double[][] c = {{-.4, -1.55}, {-1.55, -2.6}, {-4.1, -2.6}, {-5.75, -1}, {-5.75, 1}, {-4.1, 2.6}, {-1.55, 2.6}, {-.4, 1.45}};
        double[][] letter = {{5.6, -1.65}, {4.5, -2.6}, {1.95, -2.6}, {.45, -1.15}, {.45, 1.1}, {1.95, 2.6}, {5.55, 2.6}, {5.55, .15}, {3.05, .15}};
        for (double[][] stroke : List.of(c, letter)) for (int i = 0; i < stroke.length; i++) {
            double ax = stroke[i][0] - .14 * stroke[i][1], ay = stroke[i][1];
            int color = shimmer(Math.atan2(ay, ax), spin);
            if (i > 0 && i < stroke.length - 1) PrismPen.dot(x + ax, y + ay, .6, color);
            if (i + 1 == stroke.length) continue;
            double bx = stroke[i + 1][0] - .14 * stroke[i + 1][1], by = stroke[i + 1][1];
            PrismPen.line(x + ax, y + ay, x + bx, y + by, 1.36, color, shimmer(Math.atan2(by, bx), spin));
        }
        double[][] star = new double[10][];
        for (int i = 0; i < 10; i++) {
            double r = i % 2 == 1 ? 2.66 : 6.2;
            star[i] = new double[] {151.7 + r * Math.sin(i * TAU / 10), 225 - r * Math.cos(i * TAU / 10)};
        }
        PrismPen.shape(151.7, 225, 0xff131527, star, 0xff131527);
        for (int i = 0; i < 10; i += 2) PrismPen.triangle(151.7, 225, 0xff414663, star[i][0], star[i][1], 0xff414663, star[i + 1][0], star[i + 1][1], 0xff414663);
        PrismPen.end();
    }
}
