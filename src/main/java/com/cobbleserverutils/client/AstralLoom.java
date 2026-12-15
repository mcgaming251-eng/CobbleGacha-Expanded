package com.cobbleserverutils.client;

import com.cobbleserverutils.animation.PokemonCardSupport;
import com.cobbleserverutils.compat.FittedPokemonPreview;
import com.mojang.blaze3d.platform.InputConstants;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.math.Axis;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.WeakHashMap;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import org.lwjgl.glfw.GLFW;

/**
 * GPT's Astral Loom ten-pull showcase, remade one to one from its page (showcase.js, live-model.js, live-deck.js,
 * cosmic-stage.js, sound.js and the finish styles). The Wishstone opening plays once for the batch; each reward then
 * forms on GPT's live deck in pull order, browsed with the holo arrows, the rail, 2x Auto and Skip to results.
 * Presentation only: it reads the rewards the server already granted and never rolls again.
 *
 * Cosmic Capture shares all of this (rail, arrows, label, results, controls) with its own opening and scenery: GPT's
 * Meteorfall flight, then a crater the rewards stand in. See CosmicStage.
 */
public final class AstralLoom {
    static final String NS = "cobblegacha_astral";
    static final String ID = "ASTRAL", COSMIC = "COSMIC";
    static final String[] TIERS = {"common", "rare", "epic", "ultra", "legendary"};
    static final String[] LABELS = {"COMMON", "RARE", "EPIC", "ULTRA", "LEGENDARY"};
    /** GPT's rarity colours: Common, Rare, Epic, Ultra, Legendary. */
    static final int[] RGB = {0xb0b0b0, 0x4fd0e0, 0xd070f0, 0xffc93c, 0xff5566};
    /** First-reveal assembly for the special rarities, in milliseconds (showcase.js specialDuration). */
    private static final int[] SPECIAL = {0, 0, 780, 1020, 1380};
    private static final float[] CUE = {.41f, .49f, .59f, .65f, .72f};
    private static final double[] CLARITY = {.33, .48, .57, .67, .83};
    /** Opening timeline in seconds (showcase.js). */
    static final double SHATTER = 3.21, GATHER = 3.27, ORB = 3.50, STAGE = 3.72, FORMED = 3.88, REWARD = 4.50;
    static final double END = AstralScene.FRAMES_OPENING / (double) AstralScene.FPS;
    /** Cosmic Capture's timeline in seconds (pulls.js): the sky and sound clock's lead-in, the impact, browsing. */
    static final double LEAD = 1.6, LANDED = CosmicMeteor.IMPACT + .5;
    /** The Blender scene's own crimson, used by the opening's rarity-coloured parts. */
    private static final int SCENE_RED = 0xff6248;
    private static final float CSS = 1120f / 960f;
    private static final ResourceLocation FONT = ResourceLocation.fromNamespaceAndPath(NS, "display");
    private static final Map<Object, Session> SESSIONS = new WeakHashMap<>();

    private AstralLoom() {}

    static ResourceLocation tex(String path) { return ResourceLocation.fromNamespaceAndPath(NS, "textures/gui/" + path + ".png"); }

    // ------------------------------------------------------------------ state

    static final class Reward {
        Object tierObject; int tier; String description, name; PokemonCardSupport.Parsed parsed; ItemStack stack;
        boolean pokemon, seen;
    }

    static final class Hit {
        final float x, y, w, h; final Runnable run;
        Hit(float x, float y, float w, float h, Runnable run) { this.x = x; this.y = y; this.w = w; this.h = h; this.run = run; }
        boolean has(double px, double py) { return px >= x && px < x + w && py >= y && py < y + h; }
    }

    enum Mode { PLAYING, BROWSE, SUMMARY }

    static final class Session {
        Object owner, results;
        final List<Reward> rewards = new ArrayList<>();
        boolean preview, sound = true;
        /** Cosmic Capture instead of the Astral Loom, with its meteor's colours and the moment its flash began. */
        boolean cosmic; CosmicMeteor.Cast cast; boolean castReady; long flashAt;
        Mode mode = Mode.PLAYING;
        double clock; long last;
        int speed = 1;
        int current = -1;
        // View.
        double angle, pitch, zoom = 1, entranceTurn;
        long turnStart; int turnDir; double turnRate = 1;
        boolean dragging, upright; double dragX, dragY, dragAngle, dragPitch;
        final AstralDeck.View view = new AstralDeck.View();
        // Formation on the deck.
        long formStart; int assembly; double rate = 1;
        long departStart; double departMs, departFrom; boolean departing;
        int pending = -1; long transferAt;
        float[] tintFrom = rgb(RGB[4]), tintTo = rgb(RGB[4]); long tintStart;
        // Label, sweep and celebration.
        long labelStart; int labelDir = 1; double labelMs = 360; long labelOutStart; double labelOutMs; int labelOutDir;
        long sweepStart; int sweepDir = 1; double sweepMs = 520; int sweepTier;
        int sweepTile = -1; long sweepTileAt;
        long celebrateStart; int celebrateLevel; double celebrateMs;
        // Opening.
        final AstralFx.Orb orb = new AstralFx.Orb();
        boolean openingDeck;
        double deckAlpha;
        double handoffTime; long handoffStart;
        long autoAt;
        long browseAt, summaryAt, slotAt;
        // Sound.
        AstralAudio.Music music;
        Object charge, shatter, cue;
        int cueTier = -1;
        boolean chargeStarted, shattered, browsingAudio;
        long lastReveal;
        // Input.
        final List<Hit> hits = new ArrayList<>();
        double mx = -1, my = -1;
        final Map<Integer, Boolean> keys = new HashMap<>();
    }

    // ------------------------------------------------------------------ hooks from the gacha screen

    /** Whether the owner's selected banner uses this showcase: the Astral Loom, or Cosmic Capture. */
    public static boolean astral(Object owner) {
        String animation = animation(owner);
        return ID.equals(animation) || COSMIC.equals(animation) && !CosmicStage.unavailable;
    }

    private static String animation(Object owner) {
        try {
            int index = (Integer) WishHud30.get(owner, "cobbleBannerTest$selectedBanner");
            var settings = WishClient27.state.backgroundIndices.get(index);
            return settings == null ? null : settings.animation;
        } catch (RuntimeException ignored) {
            return null;
        }
    }

    private static String phase(Object owner) { return String.valueOf(WishHud30.get(owner, "phase")); }

    /** Draws the whole pull while the Astral Loom is running. Returns false when idle so the normal screen shows. */
    public static boolean render(Object owner, GuiGraphics g, int mx, int my) {
        Session old = SESSIONS.get(owner);
        if (!astral(owner) || "IDLE".equals(phase(owner))) {
            if (old != null) end(old);
            return false;
        }
        Session s = old;
        if (s == null) {
            s = new Session();
            s.owner = owner;
            s.last = System.nanoTime();
            s.cosmic = COSMIC.equals(animation(owner));
            if (GachaOptions.Switch.AUTO_PLAY.on()) s.speed = 2;
            SESSIONS.put(owner, s);
            prepare(s);
        }
        // The gacha screen only moves a pull from charging to reveal inside its own drawing code, which the
        // Astral Loom replaces, so it asks the screen to advance here. Without this the rewards never arrive.
        try {
            WishHud30.invoke(owner, "advance");
        } catch (RuntimeException ignored) {
            // Older screens advance on their own.
        }
        load(s);
        if (s.mode == Mode.PLAYING && ready(s) && GachaOptions.Switch.SKIP_OPENING.on()) showSummary(s, System.nanoTime());
        var screen = (net.minecraft.client.gui.screens.Screen) owner;
        try {
            input(s, screen);
            frame(g, s, 0, 0, screen.width, screen.height, mx, my);
        } catch (RuntimeException error) {
            System.err.println("[CobbleGacha] " + (s.cosmic ? "Cosmic Capture" : "Astral Loom") + " unavailable: " + error);
            error.printStackTrace();
            if (s.cosmic) CosmicStage.unavailable = true;
            finish(s);
        }
        return true;
    }

    private static void prepare(Session s) {
        if (s.cosmic) CosmicStage.warm();
        else AstralFrames.prepare();
    }

    public static boolean click(Object owner, double x, double y, int button) {
        Session s = SESSIONS.get(owner);
        if (s == null || !astral(owner) || "IDLE".equals(phase(owner))) return false;
        if (button != 0) return true;
        var screen = (net.minecraft.client.gui.screens.Screen) owner;
        double[] p = toCanvas(screen.width, screen.height, x, y);
        for (Hit hit : List.copyOf(s.hits)) if (hit.has(p[0], p[1])) { hit.run.run(); return true; }
        // Anywhere else on the stage picks up the reward to turn and tilt it.
        if (s.current >= 0 && s.mode != Mode.SUMMARY) {
            s.dragging = true;
            s.dragX = p[0]; s.dragY = p[1];
            s.dragAngle = s.angle; s.dragPitch = s.pitch;
            s.turnStart = 0;
            s.entranceTurn = 0;
        }
        return true;
    }

    /** Mouse wheel zoom, from the scroll mixin. Returns true when the Astral Loom used it. */
    public static boolean scroll(double vertical) {
        var screen = Minecraft.getInstance().screen;
        Session s = screen == null ? null : SESSIONS.get(screen);
        if (s == null || s.preview || s.current < 0 || s.mode == Mode.SUMMARY || vertical == 0) return false;
        setZoom(s, s.zoom * Math.exp(vertical * .13));
        return true;
    }

    /** Called with each pull phase; ends the showcase when the screen goes idle. */
    public static void phase(Object owner, String phase) {
        if (phase.equals("IDLE")) {
            Session s = SESSIONS.get(owner);
            if (s != null) end(s);
        }
    }

    /** Reads the granted rewards once the server has sent them. */
    private static void load(Session s) {
        // The screen keeps the previous pull's rewards until this pull's arrive; those must not colour the opening.
        if ("SHAKING".equals(phase(s.owner))) return;
        Object results = WishHud30.get(s.owner, "revealResults");
        if (results == s.results || !(results instanceof List<?> list) || list.isEmpty()) return;
        s.results = results;
        s.castReady = false;
        s.rewards.clear();
        for (Object pair : list) {
            Reward r = new Reward();
            r.tierObject = WishHud30.invoke(pair, "getFirst");
            r.tier = Math.max(0, Math.min(4, ((Enum<?>) r.tierObject).ordinal()));
            r.description = String.valueOf(WishHud30.invoke(pair, "getSecond"));
            fill(r);
            s.rewards.add(r);
        }
    }

    static void fill(Reward r) {
        r.parsed = PokemonCardSupport.parse(r.description);
        r.pokemon = r.parsed != null && r.parsed.pokemon();
        String raw = r.parsed == null ? r.description : r.parsed.displayName();
        r.name = PackCard47.name(raw == null ? r.description : raw);
        if (!r.pokemon) {
            Object item = r.parsed == null ? null : r.parsed.itemStack();
            if (item == null) item = RewardItems48.resolve(r.name);
            if (item instanceof ItemStack stack && !stack.isEmpty()) {
                r.stack = stack;
                if (r.name.isBlank()) r.name = stack.getHoverName().getString();
            }
        }
    }

    private static boolean ready(Session s) { return !s.rewards.isEmpty(); }

    // ------------------------------------------------------------------ canvas

    /** The 960 x 540 stage, fitted inside the target and centred. */
    static double[] fit(int w, int h) {
        double scale = Math.min(w / 960d, h / 540d);
        return new double[] {(w - 960 * scale) / 2, (h - 540 * scale) / 2, scale};
    }

    private static double[] toCanvas(int w, int h, double x, double y) {
        double[] f = fit(w, h);
        return new double[] {(x - f[0]) / f[2], (y - f[1]) / f[2]};
    }

    /** Draws one frame of the Astral Loom into the given screen rectangle. */
    static void frame(GuiGraphics g, Session s, int x, int y, int w, int h, int mx, int my) {
        long now = System.nanoTime();
        double dt = Math.min(.1, (now - s.last) / 1e9);
        s.last = now;
        AstralAudio.tick();
        if (s.mode == Mode.PLAYING) {
            s.clock += dt * s.speed;
            // Hold the opening until the rewards arrive: the charge loops its last second, the meteor waits its turn.
            if (!ready(s)) {
                if (s.cosmic) s.clock = Math.min(s.clock, 3.4);
                else if (s.clock > 2.9) s.clock -= 1;
            }
            advanceOpening(s, now);
        }
        if (s.pending >= 0 && now >= s.transferAt) {
            int selected = s.pending;
            clearTransfer(s);
            reveal(s, selected, false, now);
        }
        if (s.autoAt != 0 && now >= s.autoAt) {
            s.autoAt = 0;
            goNext(s, now);
        }
        if (s.turnStart != 0) {
            double phase = Math.min(1, (now - s.turnStart) / 1e6 * s.turnRate / 420);
            s.entranceTurn = s.turnDir * 19 * (1 - phase) * (1 - phase);
            if (phase >= 1) s.turnStart = 0;
        }

        double[] f = fit(w, h);
        var pose = g.pose();
        pose.pushPose();
        try {
            pose.translate(x + f[0], y + f[1], 0);
            pose.scale((float) f[2], (float) f[2], 1);
            AstralModelFx.canvas(x + f[0], y + f[1], f[2]);
            s.mx = (mx - x - f[0]) / f[2];
            s.my = (my - y - f[1]) / f[2];
            s.hits.clear();
            float vx0 = (float) (-f[0] / f[2]), vy0 = (float) (-f[1] / f[2]);
            float vx1 = (float) ((w - f[0]) / f[2]), vy1 = (float) ((h - f[1]) / f[2]);
            stage(g, s, now, vx0, vy0, vx1, vy1);
            if (s.mode == Mode.SUMMARY) results(g, s, now);
            controls(g, s, now);
        } finally {
            g.flush();
            pose.popPose();
            RenderSystem.setShaderColor(1, 1, 1, 1);
            RenderSystem.defaultBlendFunc();
        }
    }

    // ------------------------------------------------------------------ opening

    private static void advanceOpening(Session s, long now) {
        double t = s.clock;
        sync(s, t);
        if (s.cosmic) {
            if (s.current < 0 && t >= CosmicMeteor.IMPACT && ready(s)) {
                s.flashAt = now;
                if (s.sound) s.shatter = AstralAudio.play("impact", .72f);
                reveal(s, 0, true, now);
            }
            if (t >= LANDED && ready(s)) finishOpening(s, now);
            return;
        }
        if (s.current < 0) {
            if (t >= GATHER) AstralFx.orbAt(s.orb, t);
            // The orb takes the colour of the best reward in the pull.
            if (best(s) >= 0 && s.orb.dissolveAt == 0) s.orb.color = RGB[best(s)];
            if (t >= ORB) {
                if (!s.openingDeck) {
                    s.openingDeck = true;
                    s.assembly = 0;
                    s.departing = false;
                    setTint(s, RGB[4], false, now);
                    s.formStart = now;
                }
                s.deckAlpha = AstralFx.smooth((t - ORB) / .34);
            }
            if (t >= REWARD && ready(s)) {
                s.deckAlpha = 1;
                reveal(s, 0, true, now);
                clearOrb(s, true, now);
            }
        }
        if (t >= END && ready(s)) finishOpening(s, now);
    }

    /** The highest rarity in the pull, or -1 before the rewards arrive. */
    private static int best(Session s) {
        int top = -1;
        for (Reward r : s.rewards) top = Math.max(top, r.tier);
        return top;
    }

    private static void clearOrb(Session s, boolean morph, long now) {
        if (!morph || !s.orb.visible) {
            s.orb.visible = false;
            s.orb.dissolveAt = 0;
            return;
        }
        s.orb.color = RGB[Math.max(0, best(s))];
        s.orb.dissolveAt = now;
        s.orb.dissolveMs = 600.0 / s.speed;
    }

    private static void closeOpening(Session s, long now) {
        // The impact rings out over the first reward; skipping before it lands leaves nothing to stop.
        if (!s.cosmic) skipAudio(s);
        s.handoffTime = s.cosmic ? Math.max(0, s.clock - LEAD) : s.clock;
        s.handoffStart = now;
        clearOrb(s, false, now);
        s.deckAlpha = 1;
    }

    private static void finishOpening(Session s, long now) {
        if (s.mode != Mode.PLAYING) return;
        closeOpening(s, now);
        if (s.current < 0) displayPull(s, 0, now);
        else {
            setMode(s, Mode.BROWSE, now);
            schedulePull(s, 620, now);
        }
    }

    private static void setMode(Session s, Mode mode, long now) {
        if (mode == Mode.BROWSE && s.mode != Mode.BROWSE) s.browseAt = now;
        s.mode = mode;
    }

    // ------------------------------------------------------------------ pulls

    private static void schedulePull(Session s, double delayMs, long now) {
        s.autoAt = 0;
        if (s.speed != 2 || s.mode != Mode.BROWSE || s.pending >= 0) return;
        s.autoAt = now + (long) (delayMs * 1e6);
    }

    private static void setSpeed(Session s, int rate, long now) {
        s.speed = rate;
        schedulePull(s, 800, now);
    }

    private static void setTint(Session s, int color, boolean blend, long now) {
        float[] from = tintAt(s, now);
        s.tintStart = now;
        s.tintTo = rgb(color);
        s.tintFrom = blend ? from : s.tintTo;
    }

    private static float[] tintAt(Session s, long now) {
        double mix = 1 - Math.pow(Math.max(0, 1 - (now - s.tintStart) / 1e6 / 270), 2);
        float[] out = new float[3];
        for (int c = 0; c < 3; c++) out[c] = (float) (s.tintFrom[c] + (s.tintTo[c] - s.tintFrom[c]) * mix);
        return out;
    }

    private static void clearTransfer(Session s) {
        s.pending = -1;
        s.labelOutStart = 0;
    }

    /** Moves to a pull: while browsing, the current reward dissolves into the deck first (230 ms). */
    static void displayPull(Session s, int index, long now) {
        if (index < 0 || index >= s.rewards.size()) return;
        if (s.mode == Mode.BROWSE && index == s.current) return;
        s.autoAt = 0;
        if (s.mode != Mode.BROWSE) {
            reveal(s, index, false, now);
            return;
        }
        boolean transferring = s.pending >= 0;
        s.pending = index;
        if (transferring) return;
        switchAudio(s);
        s.celebrateLevel = 0;
        s.turnStart = 0;
        // The next reward arrives upright.
        s.upright = true;
        int direction = index < s.current ? -1 : 1;
        double duration = 230.0 / s.speed;
        s.departFrom = formationAt(s, now);
        s.departStart = now;
        s.departMs = duration;
        s.departing = true;
        s.labelOutStart = now;
        s.labelOutMs = duration;
        s.labelOutDir = direction;
        s.transferAt = now + (long) (duration * 1e6);
    }

    private static void reveal(Session s, int index, boolean duringIntro, long now) {
        if (index < 0 || index >= s.rewards.size()) return;
        Reward r = s.rewards.get(index);
        int direction = index < s.current ? -1 : 1;
        boolean first = !r.seen;
        // Cosmic Capture's impact stands in for the first reward's own chime.
        revealAudio(s, r.tier, first && !(s.cosmic && duringIntro), now);
        int revealTime = SPECIAL[r.tier] != 0 ? SPECIAL[r.tier] : duringIntro ? 660 : 520;
        int assembly = first ? revealTime : 380;
        s.current = index;
        r.seen = true;
        if (first) announce(s, r);
        s.dragging = false;
        if (!duringIntro) setMode(s, Mode.BROWSE, now);
        s.slotAt = now;
        s.rate = s.speed;
        s.assembly = assembly;
        s.formStart = now;
        s.departing = false;
        s.openingDeck = true;
        setTint(s, RGB[r.tier], assembly > 0, now);
        // animateEntrance
        double duration = assembly / s.rate;
        schedulePull(s, Math.max(760, duration + 480), now);
        if (SPECIAL[r.tier] == assembly && assembly > 0) {
            s.celebrateLevel = r.tier - 1;
            s.celebrateStart = now;
            s.celebrateMs = duration;
        } else s.celebrateLevel = 0;
        s.entranceTurn = 0;
        if (s.upright) {
            s.pitch = camera(s);
            s.dragging = s.upright = false;
        }
        s.turnStart = now;
        s.turnDir = direction;
        s.turnRate = s.rate;
        s.labelStart = now;
        s.labelDir = direction;
        s.labelMs = 360 / s.rate;
        s.labelOutStart = 0;
        s.sweepStart = now;
        s.sweepDir = direction;
        s.sweepMs = 520 / s.rate;
        s.sweepTier = r.tier;
    }

    private static void announce(Session s, Reward r) {
        if (s.preview) return;
        try {
            RevealExperience63.revealed(s.owner, r.description, String.valueOf(WishHud30.invoke(r.tierObject, "getDisplayKey")));
        } catch (RuntimeException ignored) {
            // Announcements are optional; the reward itself was already granted.
        }
    }

    static void goNext(Session s, long now) {
        if (s.mode != Mode.BROWSE) return;
        if (s.current == s.rewards.size() - 1) showSummary(s, now);
        else displayPull(s, s.current + 1, now);
    }

    static void goPrevious(Session s, long now) {
        if (s.mode == Mode.SUMMARY) displayPull(s, s.current, now);
        else if (s.mode == Mode.BROWSE && s.current > 0) displayPull(s, s.current - 1, now);
    }

    private static void manualStep(Session s, boolean forward, long now) {
        if (s.mode != Mode.BROWSE || s.pending >= 0) return;
        if (s.speed == 2) setSpeed(s, 1, now);
        if (forward) goNext(s, now);
        else goPrevious(s, now);
    }

    static void showSummary(Session s, long now) {
        if (!ready(s)) return;
        if (s.mode == Mode.PLAYING) closeOpening(s, now);
        setSpeed(s, 1, now);
        s.autoAt = 0;
        s.current = s.rewards.size() - 1;
        for (Reward r : s.rewards) if (!r.seen) { r.seen = true; announce(s, r); }
        summaryAudio(s);
        s.celebrateLevel = 0;
        clearTransfer(s);
        s.departing = false;
        s.openingDeck = true;
        s.deckAlpha = 1;
        s.mode = Mode.SUMMARY;
        s.summaryAt = now;
    }

    private static void setZoom(Session s, double value) {
        s.zoom = Math.min(1.38, Math.max(.66, value));
    }

    private static double formationAt(Session s, long now) {
        if (s.assembly == 0) return 1;
        int hold = s.assembly == 1380 ? 270 : 0;
        return AstralFx.clamp(((now - s.formStart) / 1e6 * s.rate - hold) / (s.assembly - hold));
    }

    // ------------------------------------------------------------------ input

    private static void input(Session s, net.minecraft.client.gui.screens.Screen screen) {
        var mc = Minecraft.getInstance();
        if (mc.screen != screen) return;
        long window = mc.getWindow().getWindow();
        long now = System.nanoTime();
        if (s.dragging) {
            if (GLFW.glfwGetMouseButton(window, GLFW.GLFW_MOUSE_BUTTON_LEFT) != GLFW.GLFW_PRESS || s.current < 0) s.dragging = false;
            else {
                double gx = mc.mouseHandler.xpos() * screen.width / mc.getWindow().getScreenWidth();
                double gy = mc.mouseHandler.ypos() * screen.height / mc.getWindow().getScreenHeight();
                double[] p = toCanvas(screen.width, screen.height, gx, gy);
                s.angle = (s.dragAngle + (p[0] - s.dragX) * CSS * .64) % 360;
                s.pitch = s.dragPitch + (p[1] - s.dragY) * CSS * .5;
            }
        }
        if (pressed(s, window, GLFW.GLFW_KEY_RIGHT)) {
            if (s.mode == Mode.BROWSE || s.mode == Mode.SUMMARY) goNext(s, now);
        }
        if (pressed(s, window, GLFW.GLFW_KEY_LEFT)) {
            if (s.mode == Mode.BROWSE || s.mode == Mode.SUMMARY) goPrevious(s, now);
        }
        boolean viewing = s.current >= 0 && s.mode != Mode.SUMMARY;
        if (pressed(s, window, GLFW.GLFW_KEY_UP) && viewing) s.pitch += 10;
        if (pressed(s, window, GLFW.GLFW_KEY_DOWN) && viewing) s.pitch -= 10;
        if ((pressed(s, window, GLFW.GLFW_KEY_EQUAL) | pressed(s, window, GLFW.GLFW_KEY_KP_ADD)) && viewing) setZoom(s, s.zoom * 1.13);
        if ((pressed(s, window, GLFW.GLFW_KEY_MINUS) | pressed(s, window, GLFW.GLFW_KEY_KP_SUBTRACT)) && viewing) setZoom(s, s.zoom / 1.13);
        if (pressed(s, window, GLFW.GLFW_KEY_0) && viewing) {
            s.turnStart = 0;
            s.angle = s.pitch = s.entranceTurn = 0;
            setZoom(s, 1);
        }
    }

    /** Keeps the camera within what each scene was built to show: the deck from anywhere, the crater from above. */
    private static double camera(Session s) {
        return s.cosmic ? Math.max(-7, Math.min(22, s.pitch)) : Math.max(-80, Math.min(70, s.pitch));
    }

    /** Turning further than the camera goes tips the reward itself, all the way round. */
    private static double tip(Session s) { return s.pitch - camera(s); }

    /** Tips a standing reward about its middle, which is the given height above the pose origin. */
    static void tip(com.mojang.blaze3d.vertex.PoseStack pose, double tip, float middle) {
        if (tip == 0) return;
        pose.translate(0, -middle, 0);
        pose.mulPose(Axis.XP.rotationDegrees((float) (-tip % 360)));
        pose.translate(0, middle, 0);
    }

    /** True once when a key goes down. */
    private static boolean pressed(Session s, long window, int key) {
        boolean down = InputConstants.isKeyDown(window, key);
        Boolean was = s.keys.put(key, down);
        return down && was != null && !was;
    }

    // ------------------------------------------------------------------ the stage

    /** Cosmic Capture: the sky, the crater with its reward, and the meteor's flight over both until it lands. */
    private static void crater(GuiGraphics g, Session s, long now, float vx0, float vy0, float vx1, float vy1) {
        boolean playing = s.mode == Mode.PLAYING, still = CosmicStage.calm();
        double flash = s.flashAt == 0 ? 0 : AstralFx.clamp((now - s.flashAt) / 1e6 / 230);
        // Nothing shows behind the valley, so the sky waits until the meteor is down or still far out.
        CosmicCrater.Sky sky = new CosmicCrater.Sky();
        sky.ambient = still ? 1.7 : now / 1e9 % 100_000;
        sky.time = playing ? Math.max(0, s.clock - LEAD) : s.handoffTime;
        sky.finish = playing ? 0 : still ? 1 : AstralFx.smooth((now - s.handoffStart) / 1e6 / 360);
        sky.yaw = Math.toRadians(s.angle);
        sky.pitch = camera(s);
        sky.rain = !playing || s.clock >= CosmicMeteor.IMPACT - .04;
        sky.wrap = !playing;
        if (!playing || s.clock < CosmicMeteor.SPLIT + .8 || sky.rain) CosmicStage.sky(g, sky, vx0, vy0, vx1, vy1);

        boolean summary = s.mode == Mode.SUMMARY;
        AstralFx.vignette(g, vx0, vy0, vx1, vy1, summary);
        if (summary) return;
        Reward r = s.current >= 0 && s.current < s.rewards.size() ? s.rewards.get(s.current) : null;
        if (r != null) {
            int accent = RGB[r.tier];
            if (s.sweepStart != 0) AstralFx.sweep(g, RGB[s.sweepTier], CLARITY[s.sweepTier], s.sweepDir, (now - s.sweepStart) / 1e6 / s.sweepMs);
            if (s.celebrateLevel > 0) AstralFx.celebrate(g, s.celebrateLevel, accent, (now - s.celebrateStart) / 1e6 / s.celebrateMs);
            AstralFx.rarityLight(g, 480.5f, 398.2f, accent, 1);

            CosmicCrater.View view = new CosmicCrater.View();
            view.yaw = s.angle;
            view.pitch = camera(s);
            view.tip = tip(s);
            view.zoom = s.zoom;
            view.time = still ? 0 : now / 1e9 % 10_000;
            view.tint = tintAt(s, now);
            AstralDeck.State deck = deckState(s, now, view.tint, 1);
            view.transfer = deck.surge;
            view.formation = still ? 1 : s.departing ? s.departFrom * (1 - AstralFx.clamp((now - s.departStart) / 1e6 / s.departMs)) : formationAt(s, now);
            CosmicStage.crater(g, r, view, vx0, vy0, vx1, vy1);
        }
        if (playing && flash < 1) {
            if (s.cast == null || !s.castReady && ready(s)) cast(s);
            CosmicStage.flight(g, s.cast, s.flashAt != 0 ? CosmicMeteor.IMPACT : s.clock, 1 - flash, vx0, vy0, vx1, vy1);
        }
    }

    /** The highest rarity, earliest on a tie, becomes the meteor's core; every other pull flies beside it. */
    private static void cast(Session s) {
        s.castReady = ready(s);
        int[] colors = new int[Math.max(1, s.rewards.size())];
        colors[0] = RGB[4];
        int leader = 0;
        for (int i = 0; i < s.rewards.size(); i++) {
            colors[i] = RGB[s.rewards.get(i).tier];
            if (s.rewards.get(i).tier > s.rewards.get(leader).tier) leader = i;
        }
        s.cast = new CosmicMeteor.Cast(colors, leader);
    }

    private static void stage(GuiGraphics g, Session s, long now, float vx0, float vy0, float vx1, float vy1) {
        if (s.cosmic) {
            crater(g, s, now, vx0, vy0, vx1, vy1);
            return;
        }
        boolean playing = s.mode == Mode.PLAYING;
        double ambient = (now / 1e9) % 100_000;
        double time = playing ? s.clock : s.handoffTime;
        double finish = playing ? 0 : AstralFx.smooth((now - s.handoffStart) / 1e6 / 360);
        AstralFx.cosmos(g, ambient, time, finish, vx0, vy0, vx1, vy1, 1);

        // The Wishstone opening (GPT's video layer): fades out over 230 ms from 3.72 s.
        if (playing) {
            double released = AstralFx.clamp((s.clock - STAGE) / (.23 * s.speed));
            if (released < 1) {
                double frame = 1 + s.clock * AstralScene.FPS;
                AstralScene scene = AstralScene.get();
                // The crystal, its shatter and the ring lights take the best reward's rarity; legendary is GPT's red.
                int top = best(s);
                AstralFrames.variant(top < 0 || top == 4 ? "" : TIERS[top]);
                if (scene != null) scene.draw(g, Math.min(frame, AstralScene.FRAMES_OPENING), top < 0 || top == 4 ? SCENE_RED : RGB[top], 0, false, 1);
                // GPT's Wishstone, then the glow effects as light over the stage, streamed at 48 fps.
                double frame48 = AstralFrames.frameAt(s.clock);
                AstralFrames.GEM.draw(g, frame48);
                AstralFrames.FX.draw(g, frame48);
                if (released > 0) AstralFx.cosmos(g, ambient, time, finish, vx0, vy0, vx1, vy1, (float) released);
            }
        }

        boolean summary = s.mode == Mode.SUMMARY;
        Reward r = s.current >= 0 && s.current < s.rewards.size() ? s.rewards.get(s.current) : null;
        float[] tint = tintAt(s, now);
        int accent = r == null ? RGB[4] : RGB[r.tier];

        if (summary) {
            // The page shows the still deck under the dark results veil.
            AstralDeck.State st = deckState(s, now, tint, 1);
            s.view.set(0, 0, 1);
            AstralDeck.draw(g, s.view, st);
            AstralFx.vignette(g, vx0, vy0, vx1, vy1, true);
            return;
        }
        AstralFx.vignette(g, vx0, vy0, vx1, vy1, false);

        if (r != null) {
            if (s.sweepStart != 0) AstralFx.sweep(g, RGB[s.sweepTier], CLARITY[s.sweepTier], s.sweepDir, (now - s.sweepStart) / 1e6 / s.sweepMs);
            if (s.celebrateLevel > 0) AstralFx.celebrate(g, s.celebrateLevel, accent, (now - s.celebrateStart) / 1e6 / s.celebrateMs);
        }
        float alpha = (float) (s.current >= 0 ? 1 : s.deckAlpha);
        if (!s.openingDeck || alpha <= 0) {
            AstralFx.orb(g, s.orb, now);
            return;
        }
        s.view.set(s.angle + s.entranceTurn, camera(s), s.zoom);
        float[] ground = new float[3];
        s.view.project(0, 0, 0, ground);
        if (r != null) AstralFx.rarityLight(g, ground[0], ground[1], accent, 1);

        // GPT's live model canvas: deck, sparks behind, the reward, sparks in front.
        AstralDeck.State st = deckState(s, now, tint, alpha);
        double effect = now / 1e9 % 10_000;
        if (Math.sin(s.view.elevation) < 0) {
            // Seen from under the deck: everything stands above the floor, so the deck hides it.
            AstralDeck.sparks(g, s.view, st, effect, true);
            if (r != null && s.current >= 0) model(g, s, r, now, ground, st);
            AstralDeck.sparks(g, s.view, st, effect, false);
            AstralDeck.draw(g, s.view, st);
        } else {
            AstralDeck.draw(g, s.view, st);
            AstralDeck.sparks(g, s.view, st, effect, false);
            if (r != null && s.current >= 0) model(g, s, r, now, ground, st);
            AstralDeck.sparks(g, s.view, st, effect, true);
        }
        AstralFx.orb(g, s.orb, now);
    }

    private static AstralDeck.State deckState(Session s, long now, float[] tint, float alpha) {
        AstralDeck.State st = new AstralDeck.State();
        st.tint = tint;
        st.alpha = alpha;
        double incoming = formationAt(s, now);
        double outgoing = s.departing ? AstralFx.clamp((now - s.departStart) / 1e6 / s.departMs) : 0;
        double charge = Math.sin(Math.PI * outgoing), surge = Math.sin(Math.PI * incoming);
        st.surge = (float) (s.departing ? -charge : surge);
        st.waveRadius = (float) (s.departing ? 1.4 * (1 - outgoing) : 1.57 * incoming);
        st.echoRadius = (float) (!s.departing && s.assembly >= 780 ? incoming * 3.25 - 1.18 : -2);
        return st;
    }

    /** The reward standing on the deck, forming upward from below the floor, lit by GPT's reward shader. */
    private static void model(GuiGraphics g, Session s, Reward r, long now, float[] ground, AstralDeck.State st) {
        double formation = s.departing ? s.departFrom * (1 - AstralFx.clamp((now - s.departStart) / 1e6 / s.departMs)) : formationAt(s, now);
        if (formation <= 0) return;
        float zoom = (float) s.zoom;
        float lift = (float) (AstralDeck.UNIT * zoom * Math.cos(s.view.elevation));
        if (AstralModelFx.begin(g)) {
            try {
                stand(g, r, ground[0], ground[1], zoom, s.angle + s.entranceTurn, 20 + camera(s), tip(s), 279, 232, 170, 32);
            } finally {
                AstralModelFx.end(g);
            }
            AstralModelFx.Look look = new AstralModelFx.Look();
            look.groundX = ground[0];
            look.groundY = ground[1];
            look.unit = (float) (AstralDeck.UNIT * zoom);
            look.lift = lift;
            look.formation = (float) formation;
            look.tint = st.tint;
            look.time = now / 1e9 % 10_000;
            AstralModelFx.composite(g, look);
            return;
        }
        // Without the offscreen pass: a plain cut at the forming front.
        float front = (float) (-.34 + 3.44 * formation);
        float edge = ground[1] - front * lift;
        boolean forming = formation < .999;
        if (forming) BackgroundClip43.begin(g, -2000, (int) Math.floor(edge), 5000, 4000);
        try {
            stand(g, r, ground[0], ground[1], zoom, s.angle + s.entranceTurn, 20 + camera(s), tip(s), 279, 232, 170, 32);
        } finally {
            if (forming) g.disableScissor();
        }
    }

    /**
     * Draws a reward with its feet at (x, y): Pokemon through the live Cobblemon renderer, companions as their entity,
     * items as their model. yaw and pitch in degrees, as GPT's camera turn and elevation.
     */
    static void stand(GuiGraphics g, Reward r, float x, float y, float scale, double yaw, double pitch, float maxW, float maxH,
                      float itemSize, float itemLift) {
        stand(g, r, x, y, scale, yaw, pitch, 0, maxW, maxH, itemSize, itemLift);
    }

    private static void stand(GuiGraphics g, Reward r, float x, float y, float scale, double yaw, double pitch, double tip, float maxW, float maxH,
                      float itemSize, float itemLift) {
        var pose = g.pose();
        pose.pushPose();
        try {
            pose.translate(x, y, 300);
            pose.scale(scale, scale, scale);
            pose.mulPose(Axis.XP.rotationDegrees((float) -pitch));
            tip(pose, tip, r.pokemon || WishClient27.companionMode() ? maxH / 2 : itemLift + itemSize / 2);
            if (r.pokemon) {
                pose.mulPose(Axis.YP.rotationDegrees((float) yaw));
                if (FittedPokemonPreview.drawGrounded(g, r.parsed, (int) (maxW / .84f + 8), (int) (maxH / .84f + 8), r.description.hashCode(), 0, 0, .5, CosmicStage.hover(26))) return;
            } else if (r.stack != null) {
                pose.mulPose(Axis.YP.rotationDegrees((float) (yaw - 11.2)));
                if (!WishClient27.companionMode()) pose.translate(0, -itemLift, 0);
                RewardModelPreview.drawGrounded(g, r.stack, maxW, maxH, itemSize);
                return;
            }
        } finally {
            g.flush();
            pose.popPose();
        }
        // Nothing to draw: a marker in the rarity colour.
        label(g, "?", x, y - 40 * scale, 3 * scale, 0xff000000 | RGB[r.tier], true);
    }

    private static void blitFx(GuiGraphics g, String sheet, int cell, int rgb) {
        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        RenderSystem.setShaderColor(((rgb >> 16) & 255) / 255f, ((rgb >> 8) & 255) / 255f, (rgb & 255) / 255f, 1);
        g.blit(tex(sheet), 0, 0, 960, 540, (cell % 3) * 640f, (cell / 3) * 360f, 640, 360, 1920, 1080);
        g.flush();
        RenderSystem.setShaderColor(1, 1, 1, 1);
    }

    // ------------------------------------------------------------------ controls, label, rail and arrows

    private static void controls(GuiGraphics g, Session s, long now) {
        var pose = g.pose();
        pose.pushPose();
        try {
            pose.translate(0, 0, 400);
            Mode mode = s.mode;
            if (!s.preview && (mode == Mode.PLAYING || mode == Mode.BROWSE)) {
                boolean auto = s.speed == 2;
                chip(g, s, auto ? "running" : "auto", 15, 15, 86.8f, 28, auto ? "Stop auto" : "2× Auto",
                        auto ? 0x73ffd2 : 0x64eeff, auto ? 1 : 0, now, 0, () -> setSpeed(s, s.speed == 2 ? 1 : 2, System.nanoTime()));
                chip(g, s, "skip", 106.7f, 15, 110.6f, 28, "Skip to results", 0xccb0ff, 2, now, 1_100_000_000L,
                        () -> showSummary(s, System.nanoTime()));
            }
            if (s.current >= 0 && mode != Mode.SUMMARY) rewardLabel(g, s, now);
            if (!s.preview && mode == Mode.BROWSE) {
                rail(g, s, now);
                arrows(g, s, now);
            }
            if (!s.preview && mode == Mode.SUMMARY) {
                chip(g, s, "auto", 812, 507, 110, 28, "Done", 0xeccb6a, 3, now, 2_200_000_000L, () -> finish(s));
            }
        } finally {
            pose.popPose();
        }
    }

    /** PULL 01 / 10, the rarity and the name, lower left; slides in with each reward, out while switching. */
    private static void rewardLabel(GuiGraphics g, Session s, long now) {
        Reward r = s.rewards.get(s.current);
        double alpha, shift;
        if (s.labelOutStart != 0) {
            double p = AstralFx.bezier(.42, 0, 1, 1, AstralFx.clamp((now - s.labelOutStart) / 1e6 / s.labelOutMs));
            alpha = 1 - p;
            shift = s.labelOutDir * 9 * p;
        } else {
            double p = AstralFx.easeOut(AstralFx.clamp((now - s.labelStart) / 1e6 / s.labelMs));
            alpha = p;
            shift = -s.labelDir * 9 * (1 - p);
        }
        if (alpha < .03) return;
        int accent = RGB[r.tier];
        float a = (float) alpha;
        float x = (float) (43.2 + shift / CSS);
        String name = r.name.toUpperCase(Locale.ROOT);
        float nameScale = 2.6f;
        if (s.cosmic) {
            // A long single word shrinks to fit its line instead of breaking in the middle.
            for (String word : name.split(" ")) nameScale = Math.min(nameScale, 220f / Math.max(1, WishHud30.font().width(display(word))));
            nameScale = Math.max(1.6f, nameScale);
        }
        List<String> lines = wrap(name, nameScale, 221);
        float nameLine = 10 * nameScale * 1.14f;
        float bottom = 459;
        float nameTop = bottom - lines.size() * nameLine;
        float tierTop = nameTop - 4 - 17.5f;
        float posTop = tierTop - 8 - 15.4f;
        tube(g, String.format(Locale.ROOT, "PULL %02d / %02d", s.current + 1, s.rewards.size()), x, posTop + 2.2f, 1.14f, 0x6cdfff,
                AstralGfx.mix(0x6cdfff, 0xffffff, .68), a);
        tube(g, LABELS[r.tier], x, tierTop + 2.5f, 1.3f, accent, AstralGfx.mix(accent, 0xffffff, .68), a);
        for (int i = 0; i < lines.size(); i++) {
            tube(g, lines.get(i), x, nameTop + i * nameLine + 1.8f, nameScale, accent, AstralGfx.mix(accent, 0xffffff, .26), a);
        }
    }

    private static List<String> wrap(String text, float scale, float width) {
        var font = WishHud30.font();
        List<String> lines = new ArrayList<>();
        String line = "";
        for (String word : text.split(" ")) {
            String next = line.isEmpty() ? word : line + " " + word;
            if (!line.isEmpty() && font.width(display(next)) * scale > width) {
                lines.add(line);
                line = word;
            } else line = next;
        }
        if (!line.isEmpty()) lines.add(line);
        // Break words that are still too long.
        List<String> out = new ArrayList<>();
        for (String l : lines) {
            while (font.width(display(l)) * scale > width && l.length() > 1) {
                int cut = l.length() - 1;
                while (cut > 1 && font.width(display(l.substring(0, cut))) * scale > width) cut--;
                out.add(l.substring(0, cut));
                l = l.substring(cut);
            }
            out.add(l);
        }
        return out.isEmpty() ? List.of("") : out;
    }

    /** Neon-tube text in GPT's Astral Circuit face: a coloured halo under a whitened core. */
    static void tube(GuiGraphics g, String text, float x, float y, float scale, int tubeRgb, int coreRgb, float alpha) {
        if (alpha < .03f) return;
        var font = WishHud30.font();
        Component c = display(text);
        var pose = g.pose();
        pose.pushPose();
        try {
            pose.translate(x, y, 0);
            pose.scale(scale, scale, 1);
            int halo = AstralGfx.argb(tubeRgb, .30f * alpha);
            float[][] offsets = .30f * alpha * 255 < 5 ? new float[0][] : new float[][] {{-.6f, 0}, {.6f, 0}, {0, -.6f}, {0, .6f}};
            for (float[] o : offsets) {
                pose.pushPose();
                pose.translate(o[0], o[1], 0);
                g.drawString(font, c, 0, 0, halo, false);
                pose.popPose();
            }
            g.drawString(font, c, 0, 1, AstralGfx.argb(0x020718, .8f * alpha), false);
            pose.translate(0, 0, 1);
            g.drawString(font, c, 0, 0, AstralGfx.argb(coreRgb, alpha), false);
        } finally {
            pose.popPose();
        }
    }

    /** Auto, Skip and Done chips: GPT's angled frames, an icon, and a shine that sweeps every six seconds. */
    private static void chip(GuiGraphics g, Session s, String texture, float x, float y, float w, float h, String text, int light,
                             int icon, long now, long delay, Runnable run) {
        boolean hover = s.mx >= x && s.mx < x + w && s.my >= y && s.my < y + h;
        float lift = hover ? -.7f : 0;
        sprite(g, texture, x, y + lift, w, h, 1, 0xffffff, hover ? 1.28f : 1);
        if (hover) {
            AstralGfx.begin(g, true);
            AstralGfx.radial(x + w / 2, y + h / 2 + lift, w * .62f, h * .9f, 0x74cfff, .22f, new float[] {0, 1, 1, 0}, 24);
            AstralGfx.end();
        }
        double sweep = ((now - delay) / 1e9 % 6 + 6) % 6 / 2.88;
        if (sweep < 1) {
            BackgroundClip43.begin(g, (int) (x + 3), (int) (y + 3 + lift), (int) (w - 6), (int) (h - 6));
            float cx = (float) (x - w * .6f + (w * 2.2f) * sweep);
            AstralGfx.begin(g, true);
            AstralGfx.hgrad(cx - w * .19f, y, cx - w * .03f, y + h, 0x0060ceff, 0x2860ceff);
            AstralGfx.hgrad(cx - w * .03f, y, cx, y + h, 0x2860ceff, 0x55f4ffff);
            AstralGfx.hgrad(cx, y, cx + w * .03f, y + h, 0x55f4ffff, 0x33c58aff);
            AstralGfx.hgrad(cx + w * .03f, y, cx + w * .19f, y + h, 0x33c58aff, 0x00c58aff);
            AstralGfx.end();
            g.disableScissor();
        }
        var font = WishHud30.font();
        float textScale = .95f;
        float iconW = 10.5f, iconH = 8.4f, gap = 6.3f;
        float textW = font.width(text) * textScale;
        float total = iconW + gap + textW;
        float ix = x + (w - total) / 2, iy = y + (h - iconH) / 2 + lift;
        double nudge = hover ? Math.abs(Math.sin(now / 1e9 * Math.PI / .9)) * 2.1 : 0;
        int iconColor = hover ? AstralGfx.mix(light, 0xffffff, .5 * nudge / 2.1) : light;
        icon(g, icon, ix + (float) nudge, iy, iconW, iconH, iconColor);
        var pose = g.pose();
        pose.pushPose();
        try {
            pose.translate(ix + iconW + gap, y + h / 2 - 3.6f + lift, 0);
            pose.scale(textScale, textScale, 1);
            g.drawString(font, text, 0, 1, 0xa0020922, false);
            g.drawString(font, text, 0, 0, 0xffffffff, false);
        } finally {
            pose.popPose();
        }
        s.hits.add(new Hit(x, y, w, h, run));
    }

    private static void icon(GuiGraphics g, int kind, float x, float y, float w, float h, int rgb) {
        int c = 0xff000000 | rgb;
        AstralGfx.begin(g, false);
        switch (kind) {
            case 0 -> { // two chevrons
                for (float o : new float[] {0, .46f}) {
                    AstralGfx.quad(x + w * o, y, c, x + w * (o + .24f), y, c, x + w * (o + .54f), y + h * .5f, c, x + w * (o + .30f), y + h * .5f, c);
                    AstralGfx.quad(x + w * (o + .30f), y + h * .5f, c, x + w * (o + .54f), y + h * .5f, c, x + w * (o + .24f), y + h, c, x + w * o, y + h, c);
                }
            }
            case 1 -> { // pause bars
                AstralGfx.rect(x + w * .13f, y, x + w * .39f, y + h, c);
                AstralGfx.rect(x + w * .61f, y, x + w * .87f, y + h, c);
            }
            case 2 -> { // play to end
                AstralGfx.tri(x + w * .08f, y, c, x + w * .70f, y + h * .5f, c, x + w * .08f, y + h, c);
                AstralGfx.rect(x + w * .78f, y, x + w * .95f, y + h, c);
            }
            default -> { // tick
                AstralGfx.segment(x + w * .1f, y + h * .55f, x + w * .4f, y + h * .9f, 2.2f, c);
                AstralGfx.segment(x + w * .4f, y + h * .9f, x + w * .95f, y + h * .1f, 2.2f, c);
            }
        }
        AstralGfx.end();
    }

    /** Holo arrows: float, scan, brighten and lean outward on hover; Previous dims on the first pull. */
    private static void arrows(GuiGraphics g, Session s, long now) {
        double seconds = now / 1e9;
        double bob = -Math.cos(seconds / 3.6 * Math.PI * 2) * .04 * 80.6;
        double scanP = (seconds % 4.6) / 4.6;
        for (int side : new int[] {-1, 1}) {
            boolean enabled = side > 0 || s.current > 0;
            float bx = side < 0 ? 28.8f : 864f, by = 200.4f, bw = 67.2f, bh = 96;
            boolean hover = enabled && s.mx >= bx && s.mx < bx + bw && s.my >= by && s.my < by + bh;
            float size = hover ? 1.12f : 1, shift = (hover ? 4 : 0) * side;
            float aw = 56.4f, ah = 73.3f;
            float cx = bx + bw / 2 + shift, cy = by + bh / 2 + (float) (enabled ? bob : 0);
            float u0 = side < 0 ? 1 : 0, u1 = side < 0 ? 0 : 1;
            int light = hover ? 0x83fffd : 0x22cdff;
            var pose = g.pose();
            pose.pushPose();
            try {
                pose.translate(cx, cy, 0);
                pose.scale(size, size, 1);
                float x = -aw / 2, y = -ah / 2;
                if (enabled) {
                    AstralGfx.texture(g, tex("arrow"), x - aw * .09f, y - ah * .09f, aw * 1.18f, ah * 1.18f, u0, 0, u1, 1, 0x397fff, .35f, true);
                    AstralGfx.texture(g, tex("arrow"), x - aw * .03f, y - ah * .03f, aw * 1.06f, ah * 1.06f, u0, 0, u1, 1, light, .45f, true);
                    AstralGfx.texture(g, tex("arrow"), x, y, aw, ah, u0, 0, u1, 1, 0xffffff, 1, false);
                    if (scanP < .42) {
                        double q = scanP / .42;
                        double op = scanP < .08 ? .9 * scanP / .08 : scanP < .34 ? .9 : .9 * (.42 - scanP) / .08;
                        float top = (float) (-.15 + 1.15 * q), bottom = (float) (1.14 * q);
                        float artTop = -bh * .42f;
                        float artH = bh * .84f;
                        BackgroundClip43.begin(g, (int) (-bw), (int) (artTop + artH * top), (int) (bw * 2), (int) Math.max(1, artH * (bottom - top)));
                        AstralGfx.texture(g, tex("arrow"), x, y, aw, ah, u0, 0, u1, 1, 0xffffff, (float) op, true);
                        g.disableScissor();
                    }
                } else {
                    AstralGfx.texture(g, tex("arrow"), x, y, aw, ah, u0, 0, u1, 1, 0x8f9aa6, .22f, false);
                }
            } finally {
                pose.popPose();
            }
            if (enabled) s.hits.add(new Hit(bx, by, bw, bh, () -> manualStep(s, side > 0, System.nanoTime())));
        }
    }

    /** The rail: ten slots, sealed until revealed; the current slot lifts with a luminous notch. */
    private static void rail(GuiGraphics g, Session s, long now) {
        int n = s.rewards.size();
        if (n == 0) return;
        double dock = AstralFx.easeOut(AstralFx.clamp((now - s.browseAt) / 1e6 / 450));
        float railX = 134.4f, railW = 691.2f, railH = 46.44f;
        float railY = 540 - 8.64f - railH + (float) ((1 - dock) * railH * .2);
        float a = (float) dock;
        // Drop shadow under the rail.
        AstralGfx.begin(g, false);
        AstralGfx.radial(480, railY + railH * .75f, railW * .52f, railH * .7f, 0x020615, .55f * a, new float[] {0, 1, 1, 0}, 32);
        AstralGfx.end();
        sprite(g, "rail", railX, railY, railW, railH, a, 0xffffff, 1);
        float padX = 11.04f, padY = 4.99f, gap = 3.07f;
        int cols = 10;
        float slotW = (railW - padX * 2 - gap * (cols - 1)) / cols, slotH = railH - padY * 2;
        for (int i = 0; i < n && i < cols; i++) {
            Reward r = s.rewards.get(i);
            boolean current = i == s.current;
            float sx = railX + padX + i * (slotW + gap);
            boolean hover = r.seen && s.mx >= sx && s.mx < sx + slotW && s.my >= railY + padY && s.my < railY + padY + slotH;
            float sy = railY + padY - (current ? slotH * .05f : hover ? slotH * .03f : 0);
            float bright = current ? 1.28f : hover ? 1.3f : 1;
            int slotColor = RGB[r.tier];
            if (current) {
                // GPT's drop-shadow(0 0 4px slot colour): the slot's own shape, blurred outward in its rarity colour.
                dropGlow(g, tex(r.seen ? "slot_" + TIERS[r.tier] : "slot_sealed"), sx, sy, slotW, slotH, slotColor, a);
            }
            sprite(g, r.seen ? "slot_" + TIERS[r.tier] : "slot_sealed", sx, sy, slotW, slotH, a, 0xffffff, bright);
            if (r.seen) {
                double mini = current ? AstralFx.easeOut(AstralFx.clamp((now - s.slotAt) / 1e6 / 320)) : 1;
                float miniH = slotH * .9f, top = sy + slotH * .025f;
                float mx = sx + (slotW * .07f + slotW) / 2, feet = top + miniH * .85f + (float) ((1 - mini) * miniH * .2);
                if (mini > .05) {
                    BackgroundClip43.begin(g, (int) (sx + 1), (int) (sy + 1), (int) (slotW - 2), (int) (slotH - 2));
                    try {
                        stand(g, r, mx, feet, 1, 0, 20, miniH * .6f, miniH * .64f, miniH * .47f, miniH * .16f);
                    } finally {
                        g.disableScissor();
                    }
                }
                var pose = g.pose();
                pose.pushPose();
                try {
                    pose.translate(0, 0, 200);
                    tube(g, String.format(Locale.ROOT, "%02d", i + 1), sx + slotW * .08f, sy + slotH * .15f, .98f, slotColor,
                            AstralGfx.mix(slotColor, 0xffffff, .68), a);
                } finally {
                    pose.popPose();
                }
                final int index = i;
                s.hits.add(new Hit(sx, railY + padY, slotW, slotH, () -> displayPull(s, index, System.nanoTime())));
            } else {
                String number = String.format(Locale.ROOT, "%02d", i + 1);
                float width = WishHud30.font().width(display(number)) * 1.23f;
                tube(g, number, sx + (slotW - width) / 2, sy + slotH / 2 - 4.5f, 1.23f, 0x6cdfff, AstralGfx.mix(0x6cdfff, 0xffffff, .68), a * .9f);
            }
            if (current) {
                // The notch: a bar with a point, slot colour to white to slot colour.
                float nx0 = sx + slotW * .2f, nx1 = sx + slotW * .8f, nh = slotH * .12f;
                float ny0 = sy + slotH * 1.03f - nh;
                int edge = AstralGfx.argb(slotColor, a), mid = AstralGfx.argb(0xffffff, a);
                float midX = (nx0 + nx1) / 2, bar = nh * .39f;
                // The tab sits inside the slot's glow too: one faint, fully feathered light, no visible edge.
                AstralGfx.begin(g, true);
                AstralGfx.radial(midX, ny0 + bar, (nx1 - nx0) * .62f, nh * 1.5f, slotColor, .20f * a, new float[] {0, 1, .5f, .4f, 1, 0}, 40);
                AstralGfx.end();
                AstralGfx.begin(g, false);
                AstralGfx.quad(nx0, ny0, edge, midX, ny0, mid, midX, ny0 + bar, mid, nx0 + (nx1 - nx0) * .06f, ny0 + bar, edge);
                AstralGfx.quad(midX, ny0, mid, nx1, ny0, edge, nx1 - (nx1 - nx0) * .06f, ny0 + bar, edge, midX, ny0 + bar, mid);
                AstralGfx.tri(midX - (nx1 - nx0) * .10f, ny0 + bar, mid, midX + (nx1 - nx0) * .10f, ny0 + bar, mid, midX, ny0 + nh, mid);
                AstralGfx.end();
            }
        }
    }

    /** A CSS drop-shadow(0 0 4px): the shape drawn in one colour at growing offsets all around, fading outward. */
    private static void dropGlow(GuiGraphics g, ResourceLocation texture, float x, float y, float w, float h, int rgb, float alpha) {
        for (int ring = 1; ring <= 4; ring++) {
            float strength = alpha * .085f * (5 - ring) / 4f;
            for (int i = 0; i < 8; i++) {
                double angle = i * Math.PI / 4 + ring * .4;
                AstralGfx.silhouette(g, texture, x + (float) Math.cos(angle) * ring, y + (float) Math.sin(angle) * ring, w, h, rgb, strength);
            }
        }
    }

    // ------------------------------------------------------------------ results

    private static void results(GuiGraphics g, Session s, long now) {
        var pose = g.pose();
        pose.pushPose();
        try {
            pose.translate(0, 0, 200);
            int n = s.rewards.size();
            // Title with gold arrow rules either side.
            var font = WishHud30.font();
            String title = "WISH RESULTS";
            float titleScale = 2.16f, spacing = 3f;
            float titleW = spaced(title, font, titleScale, spacing);
            float ruleW = 159, gapW = 21.6f, cy = 32.4f;
            float left = 480 - (ruleW * 2 + gapW * 2 + titleW) / 2;
            rule(g, left, cy, ruleW, false);
            rule(g, left + ruleW + gapW * 2 + titleW, cy, ruleW, true);
            AstralGfx.begin(g, true);
            AstralGfx.radial(480, cy, titleW * .7f, 22, 0xffd883, .22f, new float[] {0, 1, 1, 0}, 32);
            AstralGfx.end();
            drawSpaced(g, title, left + ruleW + gapW, cy - 3.6f * titleScale, titleScale, spacing, 0xfffff3d8, true);

            float gx = 38.4f, gw = 883.2f, gy = 64.8f, gh = 437.4f, gap = 9.6f;
            int cols = 5, rows = Math.max(1, (n + cols - 1) / cols);
            float w = (gw - gap * (cols - 1)) / cols, h = (gh - gap * (rows - 1)) / rows;
            if (rows == 1) { h = Math.min(h, 213.9f); gy = gy + (gh - h) / 2; }
            for (int i = 0; i < n; i++) {
                Reward r = s.rewards.get(i);
                int column = i % cols - 2, row = i / cols;
                float x = gx + (i % cols) * (w + gap), y = gy + row * (h + gap);
                double delay = Math.abs(column) * 42 + row * 46;
                double p = ((now - s.summaryAt) / 1e6 - delay) / 340;
                if (p <= 0) continue;
                double e = AstralFx.bezier(.19, .8, .3, 1, AstralFx.clamp(p));
                boolean hover = e >= 1 && s.mx >= x && s.mx < x + w && s.my >= y && s.my < y + h;
                float lift = hover ? -3 : 0;
                float tx = (float) ((1 - e) * -column * .48 * w), ty = (float) ((1 - e) * (row > 0 ? -.45 : .45) * h);
                float scale = (float) (.32 + .68 * e);
                float bright = (float) (2 - e) * (hover ? 1.15f : 1);
                pose.pushPose();
                try {
                    pose.translate(x + w / 2 + tx, y + h / 2 + ty + lift, 0);
                    pose.scale(scale, scale, 1);
                    float lx = -w / 2, ly = -h / 2;
                    if (hover) {
                        AstralGfx.begin(g, true);
                        AstralGfx.radial(0, 0, w * .62f, h * .62f, RGB[r.tier], .28f, new float[] {.6f, 1, 1, 0}, 32);
                        AstralGfx.end();
                    }
                    sprite(g, "card_" + TIERS[r.tier], lx, ly, w, h, (float) e, 0xffffff, bright);
                    // The portrait: the reward standing on the card's light ring.
                    float zoomUp = hover ? 1.055f : 1, up = hover ? -h * .68f * .03f : 0;
                    BackgroundClip43.begin(g, (int) (lx + 3), (int) (ly + 3), (int) (w - 6), (int) (h * .72f));
                    try {
                        float feet = ly + h * (.03f + .68f * .85f) + up;
                        // A soft drop shadow under the portrait, as GPT's filter.
                        AstralGfx.begin(g, false);
                        AstralGfx.radial(0, feet + 2, w * .3f, h * .035f, 0x02071a, .5f * (float) e, new float[] {0, 1, 1, 0}, 24);
                        AstralGfx.end();
                        stand(g, r, 0, feet, zoomUp, hover ? Math.sin(now / 6e8) * 25 : 0, 20,
                                w * .56f, h * .41f, h * .32f, h * .16f);
                    } finally {
                        g.disableScissor();
                    }
                    if (hover) {
                        if (s.sweepTile != i) { s.sweepTile = i; s.sweepTileAt = now; }
                        tileSweep(g, lx, ly, w, h, (now - s.sweepTileAt) / 1e6 / 2600);
                    } else if (s.sweepTile == i) s.sweepTile = -1;
                    if (e > .05) pose.pushPose();
                    if (e > .05) try {
                        pose.translate(0, 0, 300);
                        // Measured in bold, as it is drawn; a long name shrinks a little before it is cut short.
                        float room = w * .86f;
                        float nameScale = Math.max(1.05f, Math.min(1.4f, room / Math.max(1, font.width(bold(r.name)))));
                        String name = r.name;
                        while (name.length() > 2 && font.width(bold(name)) * nameScale > room) {
                            name = name.substring(0, name.length() - (name.endsWith("…") ? 2 : 1)).stripTrailing() + "…";
                        }
                        float nameW = font.width(bold(name)) * nameScale;
                        float rarityY = ly + h - w * .06f - 9.6f * 1.1f;
                        float nameY = rarityY - w * .01f - 14 * 1.25f + 2;
                        var p2 = g.pose();
                        p2.pushPose();
                        p2.translate(-nameW / 2, nameY + (1.4f - nameScale) * 4, 0);
                        p2.scale(nameScale, nameScale, 1);
                        g.drawString(font, bold(name), 0, 0, AstralGfx.argb(0xe2edf8, (float) e), true);
                        p2.popPose();
                        int rc = AstralGfx.mix(RGB[r.tier], 0xffffff, .82);
                        float rw = spaced(LABELS[r.tier], font, .96f, 1.44f);
                        drawSpaced(g, LABELS[r.tier], -rw / 2, rarityY, .96f, 1.44f, AstralGfx.argb(rc, (float) e), false);
                    } finally {
                        pose.popPose();
                    }
                } finally {
                    pose.popPose();
                }
                final int index = i;
                if (e >= 1) s.hits.add(new Hit(x, y, w, h, () -> displayPull(s, index, System.nanoTime())));
            }
            String hint = "Select a reward to inspect it";
            float hw = spaced(hint, font, 1.15f, .58f);
            drawSpaced(g, hint, 480 - hw / 2, 521 - 4, 1.15f, .58f, 0xffafc6de, false);
        } finally {
            pose.popPose();
        }
    }

    /** The light band that crosses a result tile when it is hovered (menu.css finishSweep). */
    private static void tileSweep(GuiGraphics g, float x, float y, float w, float h, double t) {
        if (t >= 1) return;
        double eased = 1 - Math.pow(1 - AstralFx.clamp(t / .48), 3);
        float p = (float) (1 - eased);
        float centre = x + 4 + (w - 8) * (1.6f - 2.2f * p);
        float big = 3.2f * (w - 8), slope = .364f;
        float[] at = {.41f, .47f, .50f, .53f, .59f};
        int[] rgb = {0x60ceff, 0x60ceff, 0xf4ffff, 0xc58aff, 0xc58aff};
        float[] alpha = {0, .16f, .33f, .20f, 0};
        float top = y + 4, bottom = y + h - 4, half = (bottom - top) * slope / 2;
        BackgroundClip43.begin(g, (int) (x + 4), (int) top, (int) (w - 8), (int) (bottom - top));
        try {
            AstralGfx.begin(g, true);
            for (int i = 0; i < at.length - 1; i++) {
                float x0 = centre + (at[i] - .5f) * big, x1 = centre + (at[i + 1] - .5f) * big;
                int c0 = AstralGfx.argb(rgb[i], alpha[i]), c1 = AstralGfx.argb(rgb[i + 1], alpha[i + 1]);
                AstralGfx.quad(x0 + half, top, c0, x1 + half, top, c1, x1 - half, bottom, c1, x0 - half, bottom, c0);
            }
            AstralGfx.end();
        } finally {
            g.disableScissor();
        }
    }

    private static void rule(GuiGraphics g, float x, float cy, float w, boolean mirror) {
        int gold = 0xe0bb7c;
        float h = 10, top = cy - h / 2;
        AstralGfx.begin(g, false);
        float shaftEnd = w * .94f;
        if (!mirror) {
            AstralGfx.hgrad(x, top + h * .43f, x + shaftEnd, top + h * .57f, AstralGfx.argb(gold, 0), AstralGfx.argb(gold, .94f));
            int c = AstralGfx.argb(gold, 1);
            AstralGfx.quad(x + shaftEnd, top + h * .43f, c, x + w * .97f, top, c, x + w, top + h * .5f, c, x + shaftEnd, top + h * .5f, c);
            AstralGfx.quad(x + shaftEnd, top + h * .5f, c, x + w, top + h * .5f, c, x + w * .97f, top + h, c, x + shaftEnd, top + h * .57f, c);
        } else {
            AstralGfx.hgrad(x + w - shaftEnd, top + h * .43f, x + w, top + h * .57f, AstralGfx.argb(gold, .94f), AstralGfx.argb(gold, 0));
            int c = AstralGfx.argb(gold, 1);
            float e = x + w - shaftEnd;
            AstralGfx.quad(e, top + h * .43f, c, x + w * .03f, top, c, x, top + h * .5f, c, e, top + h * .5f, c);
            AstralGfx.quad(e, top + h * .5f, c, x, top + h * .5f, c, x + w * .03f, top + h, c, e, top + h * .57f, c);
        }
        AstralGfx.end();
    }

    private static float spaced(String text, net.minecraft.client.gui.Font font, float scale, float spacing) {
        float w = 0;
        for (int i = 0; i < text.length(); i++) w += font.width(String.valueOf(text.charAt(i))) * scale + (i + 1 < text.length() ? spacing : 0);
        return w;
    }

    private static void drawSpaced(GuiGraphics g, String text, float x, float y, float scale, float spacing, int argb, boolean shadow) {
        var font = WishHud30.font();
        var pose = g.pose();
        float cx = x;
        for (int i = 0; i < text.length(); i++) {
            String ch = String.valueOf(text.charAt(i));
            pose.pushPose();
            try {
                pose.translate(cx, y, 0);
                pose.scale(scale, scale, 1);
                if (shadow) g.drawString(font, ch, 0, 1, 0x90020718, false);
                g.drawString(font, ch, 0, 0, argb, false);
            } finally {
                pose.popPose();
            }
            cx += font.width(ch) * scale + spacing;
        }
    }

    // ------------------------------------------------------------------ sound (sound.js)

    private static void sync(Session s, double time) {
        // An opening that is about to be skipped stays quiet.
        if (!s.sound || !s.preview && GachaOptions.Switch.SKIP_OPENING.on()) return;
        if (s.cosmic) {
            // The score is cut to the flight, so it only ever starts with it. It carries the charge and the split.
            if (s.music == null && time < .3) s.music = AstralAudio.music(s.preview ? Minecraft.getInstance().screen : s.owner, "redshift", .31f, true);
            return;
        }
        if (!s.preview && s.music == null) s.music = AstralAudio.music(s.owner, "space_arp_bass", .31f, false);
        if (time < SHATTER) {
            if (time > .01 && !s.chargeStarted) {
                s.chargeStarted = true;
                s.charge = AstralAudio.play("charge", .71f);
            }
        } else if (!s.shattered) {
            AstralAudio.stop(s.charge);
            s.shattered = true;
            if (time < REWARD) s.shatter = AstralAudio.play("shatter", .81f);
        }
    }

    private static void skipAudio(Session s) {
        AstralAudio.stop(s.charge);
        AstralAudio.stop(s.shatter);
    }

    private static void switchAudio(Session s) {
        AstralAudio.stop(s.cue);
        s.cue = null;
        s.cueTier = -1;
    }

    private static void revealAudio(Session s, int tier, boolean first, long now) {
        if (!s.browsingAudio && s.music != null) s.music.target = .40f;
        s.browsingAudio = true;
        boolean fast = s.lastReveal != 0 && now - s.lastReveal < 950_000_000L;
        s.lastReveal = now;
        if (!s.sound || !first || fast && tier <= 1) return;
        float volume = CUE[tier] * (fast && tier != 4 ? .65f : 1);
        if (s.cueTier == tier && s.cue != null && Minecraft.getInstance().getSoundManager().isActive((net.minecraft.client.resources.sounds.SoundInstance) s.cue)) return;
        s.cue = AstralAudio.play(TIERS[tier], volume);
        s.cueTier = tier;
    }

    private static void summaryAudio(Session s) {
        s.browsingAudio = false;
        AstralAudio.stop(s.cue);
        s.cue = null;
        s.cueTier = -1;
        if (s.music != null) s.music.target = .29f;
    }

    // ------------------------------------------------------------------ ending

    /** Ends the reveal: the screen returns to the banner. The rewards were granted when the pull happened. */
    @SuppressWarnings({"unchecked", "rawtypes"})
    static void finish(Session s) {
        end(s);
        if (s.preview) return;
        try {
            Object phase = WishHud30.get(s.owner, "phase");
            WishHud30.set(s.owner, "phase", Enum.valueOf((Class) phase.getClass(), "IDLE"));
        } catch (RuntimeException ignored) {
            // The next click on the gacha screen closes the reveal instead.
        }
    }

    static void end(Session s) {
        // The effects sheets are only used by the opening; free their graphics memory between pulls.
        if (s.cosmic) CosmicStage.release();
        AstralScene.releaseEffects();
        AstralFrames.release();
        AstralAudio.stop(s.charge);
        AstralAudio.stop(s.shatter);
        AstralAudio.stop(s.cue);
        if (s.music != null) s.music.end();
        s.music = null;
        if (s.owner != null) SESSIONS.remove(s.owner);
    }

    // ------------------------------------------------------------------ picker preview

    private static Session previewSession;

    /** A looping preview for the animation picker: the opening, then a sample reward of the chosen rarity. */
    public static void preview(GuiGraphics g, int x, int y, int w, int h, double t, int tier, boolean sound, ItemStack sample, String animation) {
        if (previewSession == null || previewSession.cosmic != COSMIC.equals(animation) || t < previewSession.clock - .05 && previewSession.mode == Mode.PLAYING
                || previewSession.rewards.get(0).tier != Math.max(0, Math.min(4, tier)) || t < .05 && previewSession.clock > .2) {
            stopPreview();
            Session s = new Session();
            s.preview = true;
            s.cosmic = COSMIC.equals(animation);
            prepare(s);
            s.sound = sound;
            s.last = System.nanoTime();
            Reward r = new Reward();
            r.tier = Math.max(0, Math.min(4, tier));
            r.stack = sample;
            r.name = sample.getHoverName().getString();
            r.description = r.name;
            s.rewards.add(r);
            previewSession = s;
        }
        Session s = previewSession;
        s.sound = sound;
        if (s.mode == Mode.PLAYING) {
            s.clock = Math.max(s.clock, t);
            s.last = System.nanoTime();
        }
        BackgroundClip43.begin(g, x, y, w, h);
        try {
            frame(g, s, x, y, w, h, -1, -1);
        } finally {
            g.disableScissor();
        }
    }

    public static void stopPreview() {
        if (previewSession != null) end(previewSession);
        previewSession = null;
    }

    // ------------------------------------------------------------------ drawing helpers

    private static Component bold(String text) { return Component.literal(text).withStyle(style -> style.withBold(true)); }

    static Component display(String text) {
        return Component.literal(text).withStyle(style -> style.withFont(FONT));
    }

    static void label(GuiGraphics g, String text, float x, float y, float scale, int color) { label(g, text, x, y, scale, color, false); }

    static void label(GuiGraphics g, String text, float x, float y, float scale, int color, boolean centred) {
        var font = WishHud30.font();
        Component c = display(text);
        var pose = g.pose();
        pose.pushPose();
        try {
            pose.translate(x, y, 0);
            pose.scale(scale, scale, 1);
            int dx = centred ? -font.width(c) / 2 : 0;
            g.drawString(font, c, dx + 1, 1, 0xd0020718, false);
            g.drawString(font, c, dx, 0, color, false);
        } finally {
            pose.popPose();
        }
    }

    /** A texture stretched over a box, with a tint and a CSS brightness filter (values above 1 brighten). */
    static void sprite(GuiGraphics g, String name, float x, float y, float w, float h, float alpha, int rgb, float bright) {
        if (alpha <= 0) return;
        var pose = g.pose();
        pose.pushPose();
        try {
            pose.translate(x, y, 0);
            pose.scale(w / 256f, h / 256f, 1);
            RenderSystem.enableBlend();
            RenderSystem.defaultBlendFunc();
            RenderSystem.setShaderColor(((rgb >> 16) & 255) / 255f * bright, ((rgb >> 8) & 255) / 255f * bright, (rgb & 255) / 255f * bright, Math.min(1, alpha));
            g.blit(tex(name), 0, 0, 0, 0f, 0f, 256, 256, 256, 256);
            g.flush();
        } finally {
            RenderSystem.setShaderColor(1, 1, 1, 1);
            pose.popPose();
        }
    }

    static void sprite(GuiGraphics g, String name, float x, float y, float w, float h, float alpha, int rgb) {
        sprite(g, name, x, y, w, h, alpha, rgb, 1);
    }

    static double smooth(double p) { return AstralFx.smooth(p); }

    static float[] rgb(int color) {
        return new float[] {((color >> 16) & 255) / 255f, ((color >> 8) & 255) / 255f, (color & 255) / 255f};
    }

    static int mix(int a, int b, double p) {
        p = Math.max(0, Math.min(1, p));
        int r = (int) (((a >> 16) & 255) * (1 - p) + ((b >> 16) & 255) * p);
        int gr = (int) (((a >> 8) & 255) * (1 - p) + ((b >> 8) & 255) * p);
        int bl = (int) ((a & 255) * (1 - p) + (b & 255) * p);
        return r << 16 | gr << 8 | bl;
    }
}
