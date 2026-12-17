package com.cobbleserverutils.client;

import com.cobbleserverutils.GachaTier;
import com.cobbleserverutils.PullResultS2C;
import com.cobbleserverutils.mode.CompanionRewards;
import com.mojang.math.Axis;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.stream.IntStream;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.item.ItemStack;

/**
 * The whole card opening in one go: the printed pack drops, tears and bursts, the cards fly out face down and turn over,
 * and stay until the player is done with them. It only shows what the server has already granted.
 */
final class PackStage {
    /** Seconds the menu takes to make way, and the moment the film waits at until the rewards are known. */
    private static final double INTRO = .34, HOLD = 2.4, CARDS = 235 / 60d;

    static final class Session {
        final Object owner;
        final boolean preview;
        final long start;
        /** Added to the time since the start: waiting takes some away, skipping adds some. */
        double shift;
        List<PrismCard> cards = List.of();
        int best, page;
        String wrapper;
        PackTable table;
        /** The film time at which this page's cards come out, less the usual one. */
        double base;
        CardFace[] faces = {};
        boolean[] told = {};
        int[] shown = {};
        final double[] lean = new double[PackTable.MOST];
        int cues, inspect = -1;
        long inspectAt, veilAt;
        boolean skip;
        double scale = 1, ox, oy;
        final List<Object> sounds = new ArrayList<>();

        Session(Object owner, boolean preview, long start) {
            this.owner = owner;
            this.preview = preview;
            this.start = start;
        }

        boolean ready() { return !cards.isEmpty(); }

        double time() { return (System.nanoTime() - start) / 1e9 + shift; }

        double now(double time) { return (time - base) * 60; }

        int left() { return Math.max(0, cards.size() - (page + 1) * PackTable.MOST); }
    }

    private static Session current;
    private static boolean underlay, warned;

    private PackStage() {}

    // ------------------------------------------------------------------ life

    /** Called every tick with the screen that is open. */
    static void tick(Object screen) { if (current != null && current.owner != screen) close(); }

    static void close() {
        if (current == null) return;
        for (Object sound : current.sounds) WishAudio63.stop(sound);
        for (CardFace face : current.faces) face.close();
        current = null;
        PrismArt.keep(java.util.Set.of());
    }

    private static void open(Session s) {
        close();
        current = s;
        PrismArt.get("mask_back.png");
        PrismArt.get("mask_front.png");
    }

    private static void deal(Session s, List<PrismCard> cards) {
        s.cards = cards;
        PrismCard best = cards.getFirst();
        for (PrismCard card : cards) if (card.rarity > best.rarity) best = card;
        s.best = best.rarity;
        String category = best.category, rarity = PackTable.RARITIES[best.rarity];
        var prints = PrismArt.wrappers().stream().filter(wrapper -> wrapper.category().equals(category) && wrapper.rarity().equals(rarity)).toList();
        if (!prints.isEmpty()) s.wrapper = "wrapper/" + prints.get((int) ((s.start >>> 12) % prints.size())).id() + ".jpg";
        page(s, 0);
    }

    private static void page(Session s, int page) {
        s.page = page;
        s.inspect = -1;
        int from = page * PackTable.MOST, count = Math.min(PackTable.MOST, s.cards.size() - from);
        int[] order = PackTable.order(IntStream.range(from, from + count).map(i -> s.cards.get(i).rarity).toArray());
        s.shown = IntStream.of(order).map(i -> from + i).toArray();
        s.table = new PackTable(count);
        s.told = new boolean[count];
        for (CardFace face : s.faces) face.close();
        s.faces = new CardFace[count];
        for (int i = 0; i < count; i++) s.faces[i] = new CardFace();
        var wanted = new HashSet<>(List.of("mask_back.png", "mask_front.png"));
        if (page == 0 && s.wrapper != null) wanted.add(s.wrapper);
        for (int i : s.shown) wanted.addAll(s.cards.get(i).pictures());
        PrismArt.keep(wanted);
        wanted.forEach(PrismArt::get);
    }

    /** The server's answer reaches the screen well before the screen is ready to show it. */
    private static List<PrismCard> granted(Object owner) {
        var cards = new ArrayList<PrismCard>();
        if (WishHud30.get(owner, "pendingResult") instanceof PullResultS2C result) {
            for (var pair : result.getResults()) cards.add(card(owner, ((Number) pair.getFirst()).intValue(), String.valueOf(pair.getSecond())));
        } else if (!"SHAKING".equals(String.valueOf(WishHud30.get(owner, "phase"))) && WishHud30.get(owner, "revealResults") instanceof List<?> list) {
            for (Object pair : list) cards.add(card(owner, ((Enum<?>) WishHud30.invoke(pair, "getFirst")).ordinal(), String.valueOf(WishHud30.invoke(pair, "getSecond"))));
        }
        return cards;
    }

    /** The server only names what was won. A companion's gear and stats come from the banner's own list. */
    private static PrismCard card(Object owner, int rarity, String description) {
        if (WishClient27.companionMode()) try {
            String won = RewardItems48.key(PackCard47.name(description)), tier = PackTable.RARITIES[Math.clamp(rarity, 0, 4)];
            for (Object entry : WishHud30.pool((Integer) WishHud30.get(owner, "cobbleBannerTest$selectedBanner"))) {
                if (Boolean.TRUE.equals(WishHud30.get(entry, "pokemon")) || !tier.equalsIgnoreCase(WishHud30.str(entry, "tier"))) continue;
                if (WishHud30.invoke(entry, "getStack") instanceof ItemStack stack && CompanionRewards.kind(stack) != null
                        && RewardItems48.key(CompanionRewards.title(stack)).equals(won)) return new PrismCard(rarity, description, stack);
            }
        } catch (RuntimeException unknown) {
            // The card then shows the companion as its mod made it.
        }
        return new PrismCard(rarity, description);
    }

    // ------------------------------------------------------------------ the gacha menu

    static boolean render(Object owner, GuiGraphics g, int mx, int my) {
        if (underlay) return false;
        Session s = current != null && current.owner == owner ? current : null;
        try {
            Object scene = ((Map<?, ?>) WishHud30.get(AstralPull65.class, "SCENES")).get(owner);
            if (scene != null && PackOpening45.stickerPack(owner)) {
                // Taking the scene away keeps the older films from starting as well.
                long start = ((Number) WishHud30.get(scene, "start")).longValue();
                ((Map<?, ?>) WishHud30.get(AstralPull65.class, "SCENES")).remove(owner);
                open(s = new Session(owner, false, start));
            }
            if (s == null) return false;
            if (!"REVEAL".equals(phase(owner))) WishHud30.invoke(owner, "advance");
            if ("IDLE".equals(phase(owner))) {
                close();
                return false;
            }
            if (!s.ready()) {
                var cards = granted(owner);
                if (!cards.isEmpty()) deal(s, cards);
            }
            var screen = (Screen) owner;
            s.scale = Math.min(screen.width / 640d, screen.height / 360d);
            s.ox = (screen.width - 640 * s.scale) / 2;
            s.oy = (screen.height - 360 * s.scale) / 2;
            double time = advance(s), real = (System.nanoTime() - s.start) / 1e9;
            prepare(g, s, time, (mx - s.ox) / s.scale, (my - s.oy) / s.scale);
            if (real < INTRO / 2) {
                underlay = true;
                try {
                    Cosmic33.menuUnderlay(owner, g, mx, my);
                } finally {
                    underlay = false;
                }
                veil(g, screen, PackTable.ease(real / INTRO * 2));
                return true;
            }
            g.fill(0, 0, screen.width, screen.height, 0xff050d1b);
            var pose = g.pose();
            pose.pushPose();
            try {
                pose.translate(s.ox, s.oy, 0);
                pose.scale((float) s.scale, (float) s.scale, 1);
                draw(g, s, time, Math.max(screen.width / 640d, screen.height / 360d) / s.scale);
                buttons(g, s, time, (mx - s.ox) / s.scale, (my - s.oy) / s.scale);
            } finally {
                g.flush();
                pose.popPose();
            }
            veil(g, screen, Math.max(1 - PackTable.ease(real / INTRO * 2 - 1), s.veilAt == 0 ? 0 : 1 - PackTable.ease((System.nanoTime() - s.veilAt) / 2.5e8)));
            return true;
        } catch (RuntimeException | LinkageError failure) {
            if (!warned) {
                System.err.println("[CobbleGacha] The card opening failed, showing plain results: " + failure);
                failure.printStackTrace();
            }
            warned = true;
            close();
            return false;
        }
    }

    private static String phase(Object owner) { return String.valueOf(WishHud30.get(owner, "phase")); }

    private static void veil(GuiGraphics g, Screen screen, double strength) {
        int alpha = (int) (255 * PackTable.clamp(strength));
        if (alpha > 3) g.fill(0, 0, screen.width, screen.height, alpha << 24 | 0x02040b);
        g.flush();
    }

    /** The film time, with everything done that is due by then. */
    private static double advance(Session s) {
        double time = s.time();
        if (!s.ready() && time > HOLD) {
            s.shift += HOLD - time;
            time = HOLD;
        }
        if (s.skip && s.ready()) {
            s.skip = false;
            if (time < CARDS) {
                s.shift += CARDS - time;
                time = CARDS;
                s.veilAt = System.nanoTime();
            }
        }
        if (!s.preview) sounds(s, time);
        if (s.ready() && !s.preview) for (int slot = 0; slot < s.told.length; slot++) if (!s.told[slot] && s.table.front(slot, s.now(time))) {
            s.told[slot] = true;
            PrismCard card = s.cards.get(s.shown[slot]);
            RevealExperience63.revealed(s.owner, card.description, GachaTier.values()[card.rarity].getDisplayKey());
        }
        return time;
    }

    static boolean active(Object owner) { return current != null && current.owner == owner && !current.preview; }

    /** Every click belongs to the opening while it runs. */
    static boolean click(Object owner, double px, double py, int button) {
        if (!active(owner)) return false;
        Session s = current;
        if (button != 0) return true;
        double x = (px - s.ox) / s.scale, y = (py - s.oy) / s.scale, time = s.time(), now = s.now(time);
        if (!s.ready() || s.page == 0 && time < CARDS) {
            if (x >= 510 && x < 628 && y >= 326 && y < 351) s.skip = true;
        } else if (!s.table.done(now)) s.table.hurry(now);
        else if (s.inspect >= 0) {
            s.inspectAt = System.nanoTime();
            s.inspect = -2 - s.inspect;
        } else if (x >= 245 && x < 395 && y >= 332 && y < 354) {
            GachaOptions.click();
            if (s.left() > 0) {
                s.base = time - PackTable.ENTER / 60d;
                s.cues &= 63;
                page(s, s.page + 1);
            } else finish(s);
        } else for (int slot = s.table.count - 1; slot >= 0; slot--) if (over(s, slot, x, y)) {
            s.inspect = slot;
            s.inspectAt = System.nanoTime();
            WishAudio63.flip();
            break;
        }
        return true;
    }

    private static boolean over(Session s, int slot, double x, double y) {
        var place = PackTable.place(s.table.count, slot);
        return Math.abs(x - place.x()) < place.height() * .35 && Math.abs(y - place.y()) < place.height() / 2;
    }

    @SuppressWarnings({"unchecked", "rawtypes"})
    private static void finish(Session s) {
        Object owner = s.owner, phase = WishHud30.get(owner, "phase");
        WishHud30.set(owner, "phase", Enum.valueOf((Class) phase.getClass(), "IDLE"));
        close();
        PackOpening45.phase(owner, "IDLE");
        WishHud30.invoke(RevealExperience63.class, "finish", true);
    }

    // ------------------------------------------------------------------ the editor's preview

    /** Draws the cards' faces; must come before anything limits where may be drawn. */
    static void prepare(GuiGraphics g, Object owner, long start, int tier, boolean sound, double scale) {
        Session s = current;
        if (s == null || s.owner != owner || s.start != start) {
            open(s = new Session(owner, true, start));
            deal(s, samples(tier));
        }
        s.scale = scale;
        double time = s.time();
        if (sound) sounds(s, time);
        prepare(g, s, time, -1, -1);
    }

    static void preview(GuiGraphics g) { if (current != null && current.preview) draw(g, current, current.time(), 1); }

    private static List<PrismCard> samples(int tier) {
        int lower = Math.max(0, tier - 1);
        var companions = WishClient27.companionMode() ? BuiltInRegistries.ITEM.stream().map(ItemStack::new)
                .filter(stack -> CompanionRewards.entityId(stack) != null).limit(3).toList() : List.<ItemStack>of();
        if (WishClient27.companionMode() && !WishClient27.mixedMode()) return List.of(new PrismCard(0, "16x Bread"), sample(0, companions, 1, "4x Emerald"),
                sample(lower, companions, 2, "2x Amethyst Shard"), new PrismCard(lower, "1x Golden Apple"), sample(tier, companions, 0, "1x Nether Star"));
        return List.of(new PrismCard(0, "Eevee (Lv. 5) | IVs: 24/31/15/27/19/30"), new PrismCard(0, "3x Golden Apple"), new PrismCard(lower, "Sprigatito (Lv. 5) | IVs: 22/28/21/20/24/31"),
                sample(lower, companions, 0, "Lanturn (Lv. 32) | IVs: 31/16/27/31/29/26"), new PrismCard(tier, "Articuno (Lv. 70) | IVs: 31/23/28/29/31/19"));
    }

    private static PrismCard sample(int rarity, List<ItemStack> companions, int at, String otherwise) {
        return at < companions.size() ? new PrismCard(rarity, "1x " + CompanionRewards.title(companions.get(at)), companions.get(at)) : new PrismCard(rarity, otherwise);
    }

    // ------------------------------------------------------------------ sound

    private static void cue(Session s, int bit, double time, double at, String name, float volume) {
        if (time < at || (s.cues & 1 << bit) != 0) return;
        s.cues |= 1 << bit;
        // What was skipped stays silent.
        if (time - at < .3) s.sounds.add(WishAudio63.play("pack_pop_" + name, false, volume));
    }

    private static void sounds(Session s, double time) {
        if (s.sounds.size() > 64) s.sounds.subList(0, 32).clear();
        if (s.preview && s.sounds.isEmpty() && time < .25) s.sounds.add(WishAudio63.packMusic());
        if (s.page == 0) {
            cue(s, 0, time, .42, "drop", .73f);
            cue(s, 1, time, 1.45, "rattle0", .46f);
            cue(s, 2, time, 2.03, "rattle1", .49f);
        }
        if (!s.ready()) return;
        if (s.page == 0) {
            cue(s, 3, time, 2.46, "wind", .43f);
            cue(s, 4, time, 2.76, "rip", .49f);
            cue(s, 5, time, 3.3, "burst", .79f);
        }
        double now = s.now(time);
        int count = s.table.count;
        for (int slot = 0; slot < count; slot++) {
            cue(s, 6 + slot, now / 60, (201 + slot * 9) / 60d, "pop" + slot % 3, .45f);
            double face = now - s.table.turned(slot, now) + PackTable.TURNING / 2d;
            boolean last = slot == count - 1;
            cue(s, 12 + slot, now / 60, face / 60, last ? "chord" + PackOpening45.variant(s.cards.get(s.shown[slot]).rarity) : slot % 2 == 0 ? "pop3" : "pop4", last ? .6f : .56f);
        }
    }

    // ------------------------------------------------------------------ picture

    private static double zoom(Session s, int slot) {
        if (s.inspectAt == 0) return 0;
        double p = PackTable.ease((System.nanoTime() - s.inspectAt) / 2.6e8);
        return s.inspect == slot ? p : s.inspect == -2 - slot ? 1 - p : 0;
    }

    private static void prepare(GuiGraphics g, Session s, double time, double mx, double my) {
        if (!s.ready()) return;
        boolean still = NeonSkin.still();
        double now = s.now(time), pixels = s.scale * Minecraft.getInstance().getWindow().getGuiScale();
        for (int slot = 0; slot < s.table.count; slot++) {
            double age = s.table.age(slot, now);
            if (age < -20) continue;
            var place = PackTable.place(s.table.count, slot);
            PrismCard card = s.cards.get(s.shown[slot]);
            double zoom = zoom(s, slot), height = zoom > 0 ? 326 : place.height() * 1.1;
            boolean near = s.inspect >= 0 ? s.inspect == slot : s.table.done(now) && over(s, slot, mx, my);
            double middle = zoom > 0 ? 320 : place.x(), across = near && !still ? Math.clamp((mx - middle) / (height * .7), -.5, .5) : 0;
            s.lean[slot] += (across - s.lean[slot]) * .18;
            double lean = s.lean[slot];
            // A quarter more than the screen shows keeps fine lines smooth.
            int size = (int) Math.clamp(height * pixels * 1.25, 360, 1440) / 24 * 24;
            float dots = size / 240f;
            boolean front = s.table.front(slot, now);
            int index = s.shown[slot];
            card.measure(g);
            double up = (s.table.turned(slot, now) - PackTable.TURNING / 2d) / 60;
            s.faces[slot].paint(g, size, front ? "mask_front.png" : "mask_back.png", () -> {
                if (front) card.paintFront(g, dots, up, lean, still, index);
                else card.paintBack(g, dots, Math.max(0, age) / 36 + .44, lean * 2, 0, still);
            });
        }
    }

    private static void draw(GuiGraphics g, Session s, double time, double cover) {
        boolean still = NeonSkin.still(), ready = s.ready();
        int variant = PackOpening45.variant(s.best), print = s.wrapper == null ? 0 : PrismArt.get(s.wrapper);
        PackShow.render((name, x, y, w, h, opacity, tint, angle) -> {
            if (name.equals(PackShow.POUCH)) PouchRenderer.draw(g, print, x, y, w, h, angle, opacity, time, still);
            else PackOpening45.sprite(g, name, x, y, w, h, opacity, tint, angle);
        }, time, variant, ready, still, cover);
        if (!ready) return;
        double now = s.now(time);
        if (!still) ring(g, s, now);
        int raised = -1;
        for (int slot = 0; slot < s.table.count; slot++) {
            if (zoom(s, slot) > 0) raised = slot;
            else card(g, s, slot, now, 0, still);
        }
        if (raised < 0) return;
        double zoom = zoom(s, raised);
        g.fill(-400, -300, 1040, 660, (int) (zoom * 176) << 24 | 0x040817);
        card(g, s, raised, now, zoom, still);
    }

    /** The last and best card lands with a ring of light behind the table. */
    private static void ring(GuiGraphics g, Session s, double now) {
        int slot = s.table.count - 1;
        double ring = (s.table.turned(slot, now) - 12) / 48;
        if (ring <= 0 || ring >= 1) return;
        var place = PackTable.place(s.table.count, slot);
        double h = place.height();
        PackOpening45.sprite(g, "pop_streak", place.x(), place.y(), h * (1.15 + .45 * ring), h * (1.25 + .35 * ring), Math.sin(Math.PI * ring) * .9, s.cards.get(s.shown[slot]).glow(), 0);
        PackOpening45.sprite(g, "pop_orbit", place.x(), place.y(), h * (.8 + .7 * ring), h * (.8 + .7 * ring), 1 - ring, 0xffffff, ring * .21);
    }

    /** One card, following GPT's film: it flies out spinning slightly, settles, and turns over with a flash. */
    private static void card(GuiGraphics g, Session s, int slot, double now, double zoom, boolean still) {
        double age = s.table.age(slot, now);
        if (age < 0) return;
        var place = PackTable.place(s.table.count, slot);
        PrismCard card = s.cards.get(s.shown[slot]);
        double u = PackTable.clamp(age / PackTable.LANDED), fly = still ? 1 : 1 - Math.pow(1 - u, 3), lift = still ? 0 : Math.sin(u * Math.PI);
        double t = s.table.turned(slot, now), turn = s.table.turn(slot, now), arc = Math.sin(Math.PI * turn), side = place.side();
        double x = 320 + (place.x() - 320) * fly, y = place.y() - 38 * lift - 10 * arc;
        double h = place.height() * (still ? 1 : .16 + .84 * fly) * (1 + .10 * arc), flash = Math.exp(-Math.pow((t - 21) / 8, 2));
        double roll = still ? 0 : side * (.044 + .32 * lift) + .009 * Math.sin(now * .044 + slot);
        x += (320 - x) * zoom;
        y += (178 - y) * zoom;
        h += (326 - h) * zoom;
        roll *= 1 - zoom;
        double w = h * .7, size = h / 268, opacity = PackTable.clamp(age / 7);
        int glow = card.glow();
        PrismPen.begin(g, 1, false);
        if (zoom < 1) PrismPen.glow(x, place.y() + place.height() / 2 + 9, 105 * size, 12 * size, PrismPen.fade(0xff010317, .68 * fly * opacity * (1 - zoom)));
        PrismPen.glow(x, y, 145 * size, 215 * size, PrismPen.fade(0xff000000 | glow, (.17 + .6 * flash) * opacity));
        PrismPen.end();
        var pose = g.pose();
        pose.pushPose();
        pose.translate(x, y, 0);
        pose.mulPose(Axis.ZP.rotation((float) roll));
        boolean front = s.table.front(slot, now);
        double angle = still ? 0 : Math.PI * turn, cos = Math.abs(Math.cos(angle)), sin = Math.sin(angle);
        double depth = sin * w / 1350 * (side > .9 ? -1 : 1) * (front ? -1 : 1);
        if (sin > .02) {
            // The thin edge of the card.
            PrismPen.begin(g, (float) s.scale * 2, false);
            double edge = (depth > 0 ? -1 : 1) * w * cos / 2, half = h / 2 * (1 + Math.abs(depth) / 2);
            PrismPen.line(edge, -half, edge, half, 2.2 * sin, 0xffffe9ac, 0xffffe9ac);
            PrismPen.end();
        }
        double lean = still ? 0 : s.lean[slot] * .55;
        if (cos > .008) s.faces[slot].show(g, w * cos * Math.cos(lean), h, depth + Math.sin(lean) * w / 700, opacity);
        if (!still && flash > .005) {
            PrismPen.begin(g, 1, false);
            PrismPen.glow(0, 0, (9 + cos * 92) * size, h * .66, PrismPen.fade(0xffffffff, flash * .86));
            PrismPen.end();
        }
        if (!still && t > 18 && t < 90) {
            double p = (t - 18) / 72;
            for (int i = 0; i < 24; i++) {
                double a = i * 2.4, r = .48 + .25 * Math.sqrt(p) + .09 * Math.sin(i * 17), star = Math.pow(1 - p, 2) * (i % 4 == 0 ? 5 : 2) * 2;
                PackOpening45.sprite(g, "star_04", Math.cos(a) * w * r, Math.sin(a) * h * r, star, star, 1 - p, 0xffffff, 0);
            }
        }
        pose.popPose();
    }

    private static void buttons(GuiGraphics g, Session s, double time, double mx, double my) {
        double now = s.now(time);
        if (!s.ready() || s.page == 0 && time < CARDS) button(g, 510, 326, 118, 25, s.skip ? "Waiting for result" : "Skip to cards", mx, my);
        else if (s.table.waiting(now)) button(g, 510, 326, 118, 25, "Reveal all", mx, my);
        else if (s.table.done(now) && s.inspect < 0) button(g, 245, 332, 150, 22, s.left() > 0 ? "Next cards (" + s.left() + " left)" : "Continue", mx, my);
    }

    private static void button(GuiGraphics g, int x, int y, int w, int h, String text, double mx, double my) {
        NeonSkin.button(g, x, y, w, h, text, NeonSkin.Tone.ICE, true, mx >= x && mx < x + w && my >= y && my < y + h);
        g.flush();
    }
}
