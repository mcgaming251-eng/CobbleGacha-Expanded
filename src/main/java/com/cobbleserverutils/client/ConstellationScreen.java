package com.cobbleserverutils.client;

import com.cobbleserverutils.machine.Constellations;
import com.cobbleserverutils.machine.MachineWire;
import com.cobbleserverutils.machine.StarItem;
import com.cobbleserverutils.machine.StarRules;
import com.cobbleserverutils.machine.client.MachineScreen;
import com.cobbleserverutils.mode.CompanionRewards;
import com.cobbleserverutils.mode.GachaProfiles;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import net.minecraft.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;

/** A player's companions, the stars they have lit, and what the next one gives. */
public final class ConstellationScreen extends Screen {
    private static final int LEFT = 46, RIGHT = 914, LIST = 226, ROWS = 8, ROW = 44, TOP = 102;
    private static final int MAP_X = 288, MAP_Y = 68, MAP_W = 354, MAP_H = 426, SIDE = 660;
    private static final int GOLD = 0xffffd27a, DIM = 0xff5f7ea6, BLUE = 0xff9fe4ff;
    /** Where the six stars stand around her, from the bottom left over the top to the bottom right. */
    private static final float[][] STARS = {{48, 330}, {40, 206}, {88, 84}, {266, 84}, {314, 206}, {306, 330}};
    private static final Map<String, ItemStack> TOKENS = new HashMap<>();

    private record Hit(int x, int y, int w, int h, Runnable run) {}
    private final Screen parent;
    private final List<Hit> hits = new ArrayList<>();
    private WishHud30.Layout layout = WishHud30.Layout.of(960, 540);
    private Constellations.Page page;
    private List<Constellations.Entry> shown = List.of();
    /** Places in the list, kept while the page is open so that lighting a star does not move her. */
    private final Map<String, Integer> order = new HashMap<>();
    private String chosen, message = "";
    private int offset, star = -1;
    private long sent, asked, lit;
    private final long openedAt = Util.getMillis();
    private EditBox search;

    private ConstellationScreen(Screen parent) {
        super(Component.literal("Constellations"));
        this.parent = parent;
    }

    public static void open() {
        var client = Minecraft.getInstance();
        client.setScreen(new ConstellationScreen(client.screen));
        ((ConstellationScreen) client.screen).send("STARS_OPEN", "");
    }

    /** Also opens the page when a star item was used. */
    public static void accept(MachineWire.View view) {
        var client = Minecraft.getInstance();
        if (view.stars == null || client.screen != null && !(client.screen instanceof ConstellationScreen)) return;
        if (view.stars.choosing) {
            client.setScreen(null);
            return;
        }
        if (client.screen == null) client.setScreen(new ConstellationScreen(null));
        ((ConstellationScreen) client.screen).update(view);
    }

    private void send(String action, String companion) { send(action, companion, 1); }
    private void send(String action, String companion, int amount) {
        if (waiting()) return;
        var request = new MachineWire.Request();
        request.action = action;
        request.value = companion;
        request.amount = amount;
        sent = Util.getMillis();
        MachineScreen.sender.accept(request);
    }
    private boolean waiting() { return sent != 0 && Util.getMillis() - sent < 8000; }

    private void update(MachineWire.View view) {
        sent = 0;
        message = view.message;
        var before = entry();
        int had = before == null ? 0 : before.stars;
        page = view.stars;
        if (!page.focus.isEmpty()) chosen = page.focus;
        filter();
        if (entry() == null && !shown.isEmpty()) chosen = shown.getFirst().id;
        var now = entry();
        if (before != null && now != null && now.id.equals(before.id) && now.stars > had) {
            lit = NeonSkin.still() ? 0 : Util.getMillis();
            star = -1;
            AstralAudio.play("rare", .58f);
        }
        else if (before == null || now == null || !now.id.equals(before.id)) lit = 0;
        int at = shown.indexOf(now);
        if (at >= 0) offset = at / ROWS;
    }

    private void filter() {
        if (page == null) return;
        String wanted = search == null ? "" : search.getValue().toLowerCase(Locale.ROOT).strip();
        page.companions.stream().sorted(Comparator.comparing((Constellations.Entry entry) -> entry.fragments == 0 || entry.stars >= StarRules.STARS)
                .thenComparing(entry -> -entry.stars).thenComparing(entry -> name(entry.id))).forEach(entry -> order.putIfAbsent(entry.id, order.size()));
        shown = page.companions.stream().filter(entry -> name(entry.id).toLowerCase(Locale.ROOT).contains(wanted))
                .sorted(Comparator.comparing(entry -> order.get(entry.id))).toList();
        offset = 0;
    }

    private Constellations.Entry entry() {
        if (page == null || chosen == null) return null;
        for (var entry : page.companions) if (entry.id.equals(chosen)) return entry;
        return null;
    }
    private static String name(String id) { return StarItem.nameOf(id).getString(); }

    /** The summon item that shows a companion, as the previews are made for those. */
    private static ItemStack token(String id) {
        if (TOKENS.isEmpty()) for (var item : GachaProfiles.companionRewards()) {
            var stack = new ItemStack(BuiltInRegistries.ITEM.get(item));
            var companion = CompanionRewards.entityId(stack);
            if (companion != null) TOKENS.putIfAbsent(companion.toString(), stack);
        }
        return TOKENS.getOrDefault(id, ItemStack.EMPTY);
    }

    @Override protected void init() {
        layout = WishHud30.Layout.of(width, height);
        String typed = search == null ? "" : search.getValue();
        search = CelestialKit.search(font, LEFT, 68, LIST, 26, Component.literal("Search"));
        search.setMaxLength(40);
        search.setHint(Component.literal("Search companions").withColor(CelestialKit.OFF & 0xffffff));
        search.setValue(typed);
        search.setResponder(text -> filter());
    }
    @Override public boolean isPauseScreen() { return false; }
    @Override public void renderBackground(GuiGraphics g, int mx, int my, float dt) {} // The page paints its own.
    @Override public void onClose() { minecraft.setScreen(parent); }

    // ------------------------------------------------------------------ drawing

    @Override public void render(GuiGraphics g, int mouseX, int mouseY, float dt) {
        CelestialKit.backdrop(g, width, height);
        hits.clear();
        MenuMusic.tick();
        int mx = (int) ((mouseX - layout.x()) / layout.scale()), my = (int) ((mouseY - layout.y()) / layout.scale());
        var pose = g.pose();
        pose.pushPose();
        try {
            pose.translate((float) layout.x(), (float) layout.y(), 0);
            pose.scale((float) layout.scale(), (float) layout.scale(), 1);
            CelestialKit.window(g, 14, 6, 932, 528);
            CelestialKit.title(g, "Constellations", LEFT, 28);
            button(g, RIGHT - 70, 24, 70, "CLOSE", CelestialKit.Tone.ICE, true, mx, my, this::onClose);
            if (page == null) CelestialKit.labelCentred(g, waiting() ? "Loading your companions..." : "The server did not answer. Close this page and try again.", 480, 260, 1.2f, CelestialKit.MUTED);
            else {
                String amount = String.valueOf(page.universal);
                int wide = CelestialKit.walletWidth("Universal Stars", amount);
                CelestialKit.wallet(g, RIGHT - 82 - wide, 24, wide, 26, "Universal Stars", amount, CelestialKit.Tone.GOLD);
                if (StarItem.universal != null) g.renderItem(new ItemStack(StarItem.universal), RIGHT - 82 - wide + 8, 29);
                g.flush();
                list(g, mx, my, dt);
                var entry = entry();
                if (entry == null) CelestialKit.labelCentred(g, "Companions you win or summon appear here.", (MAP_X + RIGHT) / 2f, 260, 1.2f, CelestialKit.MUTED);
                else {
                    map(g, entry, mx, my);
                    side(g, entry, mx, my);
                    resonance(g, entry.stars);
                }
            }
            String line = page != null && !page.rules.enabled ? "Constellations are turned off on this server. Your stars are kept." : message;
            if (!line.isEmpty()) g.drawString(font, NeonSkin.fit(font, line, MAP_W), MAP_X + (MAP_W - font.width(NeonSkin.fit(font, line, MAP_W))) / 2, 504, GOLD, false);
        } finally {
            g.flush();
            pose.popPose();
        }
    }

    private void list(GuiGraphics g, int mx, int my, float dt) {
        search.render(g, mx, my, dt);
        int pages = Math.max(1, (shown.size() + ROWS - 1) / ROWS);
        offset = Math.clamp(offset, 0, pages - 1);
        for (int i = 0; i < ROWS && offset * ROWS + i < shown.size(); i++) {
            var entry = shown.get(offset * ROWS + i);
            int y = TOP + i * ROW;
            boolean on = entry.id.equals(chosen), hover = inside(mx, my, LEFT, y, LIST, ROW - 4);
            tile(g, on ? "row_gold" : hover ? "row_hover" : "row_ice", LEFT, y, LIST, ROW - 4);
            g.renderItem(token(entry.id), LEFT + 12, y + 12);
            g.flush();
            boolean ready = entry.fragments > 0 && entry.stars < StarRules.STARS;
            g.drawString(font, NeonSkin.fit(font, name(entry.id), ready ? 134 : 176), LEFT + 36, y + 9, on ? CelestialKit.TITLE : CelestialKit.BODY, false);
            if (ready) {
                String text = "+" + entry.fragments;
                g.drawString(font, text, LEFT + LIST - 14 - font.width(text), y + 9, CelestialKit.Tone.MINT.color, false);
            }
            for (int s = 0; s < StarRules.STARS; s++)
                star(g, s < entry.stars ? "lit" : "locked", LEFT + 34 + s * 15, y + 20, 15);
            hits.add(new Hit(LEFT, y, LIST, ROW - 4, () -> { chosen = entry.id; star = -1; message = ""; lit = asked = fated = 0; }));
        }
        if (shown.isEmpty() && !page.companions.isEmpty()) g.drawString(font, "Nobody by that name.", LEFT + 12, TOP + 12, CelestialKit.MUTED, false);
        button(g, LEFT, 468, 40, "<", CelestialKit.Tone.ICE, offset > 0, mx, my, () -> offset--);
        button(g, LEFT + LIST - 40, 468, 40, ">", CelestialKit.Tone.ICE, offset + 1 < pages, mx, my, () -> offset++);
        String at = (offset + 1) + " / " + pages;
        g.drawString(font, at, LEFT + (LIST - font.width(at)) / 2, 477, CelestialKit.MUTED, false);
    }

    private static final Map<String, net.minecraft.resources.ResourceLocation> ART = new HashMap<>();
    private static net.minecraft.resources.ResourceLocation art(String name) {
        return ART.computeIfAbsent(name, n -> net.minecraft.resources.ResourceLocation.fromNamespaceAndPath(
                "cobbleserverutils", "textures/gui/constellations/" + n + ".png"));
    }
    /** A star as it stands on the map: "lit", "next" or "locked". Also used by the goggles and the item editor. */
    public static void star(GuiGraphics g, String name, float x, float y, float size) {
        // These are far smaller than the picture, so the smoothed copies of it are used.
        g.flush();
        ResonanceArt.draw(g, "star_" + name, x, y, size, size);
    }
    private static void tile(GuiGraphics g, String name, float x, float y, float w, float h) {
        NeonSkin.whole(g, art(name), x, y, w, h, 0, 0, 1, 1);
    }

    private static final int[] SKY = {0x477bb9, 0x357df2, 0x24b4d4, 0x7866f0, 0xbd57ed, 0xf0698b, 0xffb548};
    private static final float[] FADE = {0, .9f, .55f, .33f, 1, 0};
    private static final float[] WAVE = {0, 0, .72f, .03f, .94f, .85f, 1, 0};
    private static final float CX = MAP_X + MAP_W / 2f, CY = MAP_Y + 219;
    private static float unit(float v) { return Math.clamp(v, 0f, 1f); }

    // The header traces the current tier, then the pulse runs down both panel edges.
    private void resonance(GuiGraphics g, int level) {
        float phase = lit == 0 || NeonSkin.still() ? 1 : unit((Util.getMillis()-lit-500)/1000f);
        float pulse = (float)Math.sin(phase*Math.PI);
        AstralGfx.begin(g, true);
        for (int side : new int[]{-1,1}) {
            float start = 480 + side*9, end = 480 + side*134;
            AstralGfx.segment(start, 37, end, 37, 1.4f, AstralGfx.argb(SKY[level], .6f));
            for (int i = 0; i < 3; i++) {
                int index = side < 0 ? 2-i : 3+i;
                spark(start+side*(28+i*48), 37, index < level ? 4.5f : 2.5f, index < level ? GOLD : DIM);
            }
            if (pulse > .001f) {
                float edge = side < 0 ? LEFT+LIST+7 : SIDE-7;
                float y = 65+phase*423;
                AstralGfx.radial(edge,y,22,91,SKY[level],pulse*.48f,FADE,32);
                spark(edge,y,5*pulse,GOLD);
            }
        }
        spark(480,37,6+3*pulse,level==6 ? GOLD : BLUE);
        AstralGfx.end();
    }

    private void chart(GuiGraphics g, int level, double time, float phase) {
        int tint = SKY[level];
        float travel = unit(phase * 3), burst = unit((phase - 1f / 3) * 1.5f);
        float flare = (float) Math.sin(Math.PI * burst);
        AstralGfx.begin(g, true);
        AstralGfx.radial(CX, CY, 207, 223, tint, .19f + level * .042f + flare * .31f, FADE, 64);
        AstralGfx.radial(CX, CY + 169, 104, 13, tint, .23f + level * .05f, FADE, 48);
        for (int i = 0; i < 32 + level * 11; i++) {
            double angle = i * 2.39996 + time * (.042 + i % 4 * .018);
            float radius = 64 + i * 73 % 111;
            float x = CX + radius * (float)Math.cos(angle), y = CY + radius * (float)Math.sin(angle);
            float alpha = .4f + .32f * (float)Math.sin(time * 1.4 + i);
            spark(x, y, i % 7 == 0 ? 2.2f : .86f, AstralGfx.argb(i % 3 == 0 ? tint : 0xffefcd, alpha));
        }
        for (int i = 1; i < STARS.length; i++) {
            boolean done = i < level;
            AstralGfx.segment(x(i-1), y(i-1), x(i), y(i), 1.25f, 0xaa5582bd);
            if (!done) continue;
            float t = i == level - 1 ? travel : 1;
            float dx = x(i) - x(i-1), dy = y(i) - y(i-1);
            AstralGfx.glowLine(new float[]{x(i-1), x(i-1)+dx*t}, new float[]{y(i-1), y(i-1)+dy*t}, 2, 1, 5, 0xffc361, .88f);
            float f = t < 1 ? t : (float)((time * .44 + i * .23) % 1);
            spark(x(i-1)+dx*f, y(i-1)+dy*f, t < 1 ? 5 : 2.6f, 0xfffff6df);
        }
        if (level == 6) {
            // Route the final connection below the companion and both labels.
            float px = x(5), py = y(5);
            for (int j = 1; j <= 60; j++) {
                float f = j / 60f;
                float nx = x(5) + (x(0)-x(5))*f, ny = y(5) + 70*4*f*(1-f);
                if (f <= unit(burst*2)) {
                    AstralGfx.segment(px,py,nx,ny,3,0x47ff972e);
                    AstralGfx.segment(px,py,nx,ny,1,0xffffe5a0);
                }
                px=nx; py=ny;
            }
        }
        if (phase < 1 && level > 0) {
            float nx=x(level-1), ny=y(level-1);
            if (travel < 1 && level == 1) spark(CX+(nx-CX)*travel,CY+(ny-CY)*travel,6,0xffffe7a5);
            if (burst > 0) {
                float r=12+(level==6?143:84)*burst;
                AstralGfx.radial(nx,ny,r,r,0xffe19c,1-burst,WAVE,64);
                AstralGfx.radial(CX,CY,192*burst,192*burst,tint,flare*.63f,WAVE,80);
                for(int j=0;j<(level==6?52:26);j++){
                    double a=j*2.4;
                    float d=(12+j%7*9)*(1-(1-burst)*(1-burst));
                    spark(nx+d*(float)Math.cos(a),ny+d*(float)Math.sin(a)+18*burst*burst,
                            (1-burst)*3.6f,AstralGfx.argb(0xffdd83,1-burst));
                }
            }
        }
        AstralGfx.end();
        var pose = g.pose();
        pose.pushPose();
        pose.translate(CX,CY,0);
        pose.mulPose(com.mojang.math.Axis.ZP.rotationDegrees((float)(time*1.8+burst*60)));
        AstralGfx.texture(g,art("dial"),-172,-172,344,344,level==6?0xffcf74:0xcadfff,.12f+level*.045f+flare*.22f,true);
        pose.popPose();
    }


    private void map(GuiGraphics g, Constellations.Entry entry, int mx, int my) {
        CelestialKit.labelCentred(g, name(entry.id), MAP_X + MAP_W / 2f, MAP_Y + 14, 1.5f, CelestialKit.TITLE);
        double time = NeonSkin.still() ? 0 : (Util.getMillis() - openedAt) / 1000.0;
        float glow = (float) (.75 + .25 * Math.sin(time * 2.2));
        float phase = lit == 0 || NeonSkin.still() ? 1 : unit((Util.getMillis() - lit) / 1500f);
        chart(g, entry.stars, time, phase);
        // She stands inside the arc, in front of its lines.
        if (!token(entry.id).isEmpty()) RewardModelPreview.drawCompanion(g, token(entry.id), MAP_X + 74, MAP_Y + 104, MAP_W - 148, 306, null, 0);
        g.flush();
        float age = unit((phase - 1f/3)*1.5f);
        AstralGfx.begin(g, true);
        for (int i = 0; i < STARS.length; i++) {
            boolean on = i < entry.stars, next = i == entry.stars;
            if (on || next) AstralGfx.radial(x(i), y(i), on ? 34 : 26, on ? 34 : 26, on ? 0xffc766 : 0x7fc8ff, on ? .62f : .4f * glow, new float[] {0, .9f, .3f, .4f, 1, 0}, 28);

        }
        AstralGfx.end();
        fate(g, entry, mx, my);
        for (int i = 0; i < STARS.length; i++) {
            boolean on = i < entry.stars, hover = inside(mx, my, (int) x(i) - 22, (int) y(i) - 22, 44, 44);
            boolean arriving = i == entry.stars-1 && phase < 1f/3;
            boolean focused = hover || i == focus(entry);
            float pulse = i == entry.stars-1 ? (float)Math.sin(Math.PI*age)*3 : 0;
            float size = (on ? 19 : 16) + (focused ? 2 : 0) + pulse;
            star(g, arriving || i == entry.stars ? "next" : on ? "lit" : "locked", x(i)-size, y(i)-size, size*2);
            if (focused) tile(g, "focus", x(i)-23, y(i)-23, 46, 46);
            int n = i;
            hits.add(new Hit((int) x(i) - 22, (int) y(i) - 22, 44, 44, () -> star = n));
        }
        for (int i = 0; i < STARS.length; i++) {
            String label = "C" + (i + 1);
            g.drawString(font, label, Math.round(x(i) - font.width(label) / 2f) + (i < 3 ? -20 : 20), Math.round(y(i)) + 19, i < entry.stars ? GOLD : CelestialKit.MUTED, true);
        }
    }
    /** Where she is, and the button that brings a fallen companion back. */
    private void fate(GuiGraphics g, Constellations.Entry entry, int mx, int my) {
        var rules = page.rules;
        String money = StarRules.currencyName(rules.currency);
        if (entry.fallen == 0) {
            if (!entry.place.isEmpty()) CelestialKit.labelCentred(g, entry.place, MAP_X + MAP_W / 2f, MAP_Y + 33, 1, CelestialKit.MUTED);
            return;
        }
        String who = NeonSkin.fit(font, entry.name, 150) + (entry.fallen == 1 ? " has fallen" : " and " + (entry.fallen - 1) + " more have fallen");
        CelestialKit.labelCentred(g, who, MAP_X + MAP_W / 2f, MAP_Y + 33, 1, 0xffff8f9a);
        int w = 224, x = MAP_X + (MAP_W - w) / 2, y = 464;
        boolean sure = Util.getMillis() < fated;
        if (rules.revive) {
            boolean enough = page.balance >= entry.price;
            String label = sure ? "Click again to revive" : "Revive: " + (entry.price == 0 ? "free" : entry.price + " " + money);
            fateButton(g, x, y, w, label, CelestialKit.Tone.MINT, enough, mx, my, "STARS_REVIVE", entry.id, entry.price);
            String have = enough ? "You have " + page.balance + " " + money + "." : "You need " + (entry.price - page.balance) + " more " + money + ".";
            CelestialKit.labelCentred(g, have, MAP_X + MAP_W / 2f, y + 29, 1, enough ? CelestialKit.MUTED : 0xffff8f9a);
        } else {
            boolean worth = entry.payback > 0;
            fateButton(g, x, y, w, !worth ? "No refund" : sure ? "Click again: gone for good" : "Refund: " + entry.payback + " " + money, CelestialKit.Tone.GOLD, worth, mx, my, "STARS_REFUND", entry.id, entry.payback);
            CelestialKit.labelCentred(g, worth ? "Reviving is off on this server." : "Only companions won from the gacha are refunded.", MAP_X + MAP_W / 2f, y + 29, 1, CelestialKit.MUTED);
        }
    }
    private long fated;
    private void fateButton(GuiGraphics g, int x, int y, int w, String label, CelestialKit.Tone tone, boolean enabled, int mx, int my, String action, String id, int amount) {
        button(g, x, y, w, label, tone, enabled && !waiting(), mx, my, () -> {
            if (Util.getMillis() < fated) { fated = 0; send(action, id, amount); }
            else fated = Util.getMillis() + 4000;
        });
    }

    private static float x(int star) { return MAP_X + STARS[star][0]; }
    private static float y(int star) { return MAP_Y + STARS[star][1]; }

    /** A four-pointed star. */
    private static void spark(float x, float y, float r, int color) {
        float in = r * .34f;
        for (int i = 0; i < 4; i++) {
            float ax = i == 0 ? 0 : i == 1 ? r : i == 2 ? 0 : -r, ay = i == 0 ? -r : i == 1 ? 0 : i == 2 ? r : 0;
            float bx = i < 2 ? in : -in, by = i == 0 || i == 3 ? -in : in, cx = i == 0 || i == 3 ? -in : in, cy = i < 1 || i == 1 ? -in : in;
            AstralGfx.tri(x, y, color, x + ax, y + ay, color, x + bx, y + by, color);
            AstralGfx.tri(x, y, color, x + ax, y + ay, color, x + cx, y + cy, color);
        }
    }

    /** The star being read about: the one clicked, else the next one. */
    private int focus(Constellations.Entry entry) { return star >= 0 ? star : Math.min(entry.stars, StarRules.STARS - 1); }

    private void side(GuiGraphics g, Constellations.Entry entry, int mx, int my) {
        int wide = RIGHT - SIDE, at = focus(entry);
        boolean on = at < entry.stars, full = entry.stars >= StarRules.STARS;
        var rules = page.rules;
        tile(g, on ? "info_gold" : "info_ice", SIDE, 68, wide, 152);
        CelestialKit.label(g, "Star " + (at + 1), SIDE + 20, 84, 1.3f, on ? GOLD : CelestialKit.BODY);
        String state = on ? "Lit" : at == entry.stars ? "Next" : "Locked";
        g.drawString(font, state, RIGHT - 20 - font.width(state), 87, on ? GOLD : CelestialKit.MUTED, false);
        int y = 108;
        for (String gift : gifts(rules, at)) {
            for (var part : font.split(Component.literal(gift), wide - 40)) {
                g.drawString(font, part, SIDE + 20, y, CelestialKit.BODY, false);
                y += 11;
            }
            y += 4;
        }

        tile(g, "bonuses", SIDE, 228, wide, 138);
        CelestialKit.label(g, full ? "All bonuses" : "Bonuses", SIDE + 20, 242, 1.1f, CelestialKit.BODY);
        if (!full) g.drawString(font, "with the next star", RIGHT - 20 - font.width("with the next star"), 244, CelestialKit.MUTED, false);
        int[] now = rules.total(entry.stars), then = rules.total(entry.stars + 1);
        String[] names = {"Health", "Damage", "Armor", "Knockback resistance", "Speed"};
        for (int i = 0; i < names.length; i++) {
            int ty = 264 + i * 19;
            CelestialKit.rule(g, SIDE + 20, ty - 5, wide - 40);
            g.drawString(font, names[i], SIDE + 20, ty, CelestialKit.MUTED, false);
            boolean more = !full && then[i] > now[i];
            String after = amount(i, then[i]), value = amount(i, now[i]);
            int x = RIGHT - 20;
            if (more) {
                g.drawString(font, after, x - font.width(after), ty, CelestialKit.Tone.MINT.color, false);
                x -= font.width(after) + 6;
                g.drawString(font, ">", x - font.width(">"), ty, CelestialKit.OFF, false);
                x -= font.width(">") + 6;
            }
            g.drawString(font, value, x - font.width(value), ty, now[i] > 0 ? CelestialKit.BODY : CelestialKit.OFF, false);
        }

        boolean usable = rules.enabled && !waiting();
        int top = entry.nearby ? 370 : 376, step = entry.nearby ? 29 : 32;
        button(g, SIDE, top, wide, full ? "EVERY STAR IS LIT" : "USE STAR FRAGMENT  (" + entry.fragments + ")", CelestialKit.Tone.MINT, usable && !full && entry.fragments > 0, mx, my, () -> send("STARS_FRAGMENT", entry.id));
        button(g, SIDE, top + step, wide, "USE UNIVERSAL STAR  (" + page.universal + ")", CelestialKit.Tone.GOLD, usable && !full && page.universal > 0, mx, my, () -> send("STARS_UNIVERSAL", entry.id));
        boolean asking = Util.getMillis() < asked;
        boolean fragment = entry.fragments > 0, star = !fragment && page.universal > 0;
        button(g, SIDE, top + step * 2, wide, asking ? "CLICK AGAIN TO CONFIRM" : star ? "TRADE UNIVERSAL STAR FOR SUMMON ITEM" : "TRADE FRAGMENT FOR SUMMON ITEM", CelestialKit.Tone.VIOLET, !waiting() && (fragment || star), mx, my, () -> {
            if (Util.getMillis() < asked) { asked = 0; send("STARS_TOKEN", entry.id); }
            else asked = Util.getMillis() + 4000;
        });
        if (entry.nearby) button(g, SIDE, top + step * 3, wide, "CHOOSE WHO HAS THE STARS", CelestialKit.Tone.ICE, usable, mx, my, () -> send("STARS_BIND", entry.id));
        String hint = entry.nearby ? "Only one " + name(entry.id) + " has the stars." : !rules.enabled || !rules.duplicates ? "The summon item replaces a lost companion." : full && rules.refund > 0 ? "Another copy becomes " + rules.refund + " Wishlight." : "Another copy becomes a Star Fragment.";
        g.drawString(font, NeonSkin.fit(font, hint, wide), SIDE + 4, entry.nearby ? 490 : 474, CelestialKit.MUTED, false);
    }

    private static String amount(int kind, int value) { return value == 0 ? "-" : "+" + value + (kind == 2 ? "" : "%"); }

    private static List<String> gifts(StarRules rules, int at) {
        int[] star = rules.stars.get(at);
        var out = new ArrayList<String>();
        if (star[0] > 0) out.add("+" + star[0] + "% health, and at least " + Math.round(star[0] * .4) + " points");
        if (star[1] > 0) out.add("+" + star[1] + "% damage, abilities included");
        if (star[2] > 0) out.add("+" + star[2] + " armor");
        if (star[3] > 0) out.add("+" + star[3] + "% knockback resistance");
        if (star[4] > 0) out.add("+" + star[4] + "% speed");
        if (rules.perks && at + 1 == StarRules.HEAL_STAR) out.add("Heals slowly when not fighting");
        if (rules.perks && at + 1 == StarRules.GUARD_STAR) out.add("Survives a fatal hit once every five minutes, and glitters");
        if (out.isEmpty()) out.add("This server gives nothing for this star.");
        return out;
    }

    private void button(GuiGraphics g, int x, int y, int w, String label, CelestialKit.Tone tone, boolean enabled, int mx, int my, Runnable run) {
        boolean hover = enabled && inside(mx, my, x, y, w, 26);
        if (x == SIDE) {
            String state = hover ? NeonSkin.pressing() ? "pressed" : "hover" : "idle";
            tile(g, enabled ? "action_" + tone.key + "_" + state : "action_disabled", x, y, w, 26);
            NeonSkin.sheen(g, x, y, w, 26, hover);
            String text = NeonSkin.fit(font, ScheduleSkin.display(label), w - 12);
            g.drawString(font, text, x + (w-font.width(text))/2, y+9, enabled ? CelestialKit.BODY : CelestialKit.OFF, enabled);
        } else CelestialKit.button(g, x, y, w, 26, label, tone, enabled, hover);
        if (enabled) hits.add(new Hit(x, y, w, 26, run));
    }

    private static boolean inside(int mx, int my, int x, int y, int w, int h) { return mx >= x && mx < x + w && my >= y && my < y + h; }

    // ------------------------------------------------------------------ input

    @Override public boolean mouseClicked(double mouseX, double mouseY, int button) {
        double x = (mouseX - layout.x()) / layout.scale(), y = (mouseY - layout.y()) / layout.scale();
        boolean typing = page != null && inside((int) x, (int) y, LEFT, 68, LIST, 26);
        search.setFocused(typing);
        if (typing) return search.mouseClicked(x, y, button) || true;
        if (button == 0) for (Hit hit : List.copyOf(hits)) if (inside((int) x, (int) y, hit.x, hit.y, hit.w, hit.h)) {
            hit.run.run();
            GachaOptions.click();
            break;
        }
        return true;
    }
    @Override public boolean mouseScrolled(double mouseX, double mouseY, double across, double down) {
        double x = (mouseX - layout.x()) / layout.scale();
        if (x < MAP_X) offset = Math.max(0, offset - (int) Math.signum(down));
        return true;
    }
    @Override public boolean charTyped(char typed, int modifiers) { return search.isFocused() ? search.charTyped(typed, modifiers) : super.charTyped(typed, modifiers); }
    @Override public boolean keyPressed(int key, int scan, int modifiers) {
        if (key != 256 && search.isFocused()) {
            search.keyPressed(key, scan, modifiers);
            return true;
        }
        return super.keyPressed(key, scan, modifiers);
    }
}
