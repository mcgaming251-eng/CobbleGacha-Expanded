package com.cobbleserverutils.client;

import static com.cobbleserverutils.client.ResonanceKit.*;

import com.cobbleserverutils.ClaimDailyC2S;
import com.cobbleserverutils.GachaStateS2C;
import com.cobbleserverutils.banner.BackgroundPlacement43;
import com.cobbleserverutils.banner.Backgrounds39;
import com.cobbleserverutils.banner.BannerDirectHooks;
import com.cobbleserverutils.economy.ShopClient67;
import com.cobbleserverutils.economy.WishKind27;
import com.cobbleserverutils.platform.client.networking.v1.ClientPlayNetworking;
import com.cobbleserverutils.quest.QuestClient67;
import com.mojang.blaze3d.platform.InputConstants;
import com.mojang.blaze3d.systems.RenderSystem;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;

/**
 * GPT's Celestial Resonance menu: banners across the top, the featured rewards standing in the water, the pages on
 * their own panel, and the directory behind the Menu button. WishHud30 keeps the state and the mouse.
 */
final class ResonanceMenu {
    /** What the menu remembers between frames. */
    static final class State {
        boolean hub, left, right;
        float hubness, hue, lookX, lookY;
        long hubAt, pageAt = -10_000, changed = -10_000, dialogAt;
        String page = "";
        /** The banner being shown, the one before it, and the first one on the strip (-1 to bring the chosen one into view). */
        int banner = Integer.MIN_VALUE, before = Integer.MIN_VALUE, first = -1, strip;
        /** Where the strip is on its way to the first one. */
        float slide = -1;
        List<Object> leaving = List.of();
        /** Open over everything else: a multi wish to confirm, or what the daily reward gave. */
        String dialog = "";
        long claimed;
        /** What the server last said before the claim, and what it said the claim gave. */
        Object said;
        String gift = "";
        /** The banner on the strip that the mouse was over in the last frame, which opens to show all its rewards. */
        int pointed = Integer.MIN_VALUE;
        Map<String, Long> owned = Map.of();
        /** Where each featured reward stands, following its place: across, down, size and turn. */
        final Map<Integer, float[]> spots = new HashMap<>();
    }

    /** Everything that must be there before the menu is shown for the first time. */
    private static final String[] PIECES = ("back banner_hover banner_off banner_on check clock close contract daily daily_disabled daily_ready daily_wait details editor fact "
            + "fill_epic fill_legendary fill_ultra folio history legendary epic ultra locked menu multi multi_disabled multi_hover multi_idle multi_pressed navlink next pity power prev rewards rotate "
            + "seal star_lit settings shop quests rankings upcoming single_disabled single_hover single_idle single_pressed tab tab_gold tile track wake wish_orrery_gacha wish_orrery_solar wish_orrery_lunar wish_orrery_verdant wish_cosmic_gacha wish_cosmic_solar wish_cosmic_lunar wish_cosmic_verdant wishstone wishlight wishprism compass wish_icon wish_orrery_large wish_cosmic_large").split(" ");
    /** When the menu was first asked for and first shown, and the landscape in use. */
    private static long waiting, started;
    private static String shown = "";

    private ResonanceMenu() {}

    // ------------------------------------------------------------------ the scene

    /** The landscape behind the whole window, for the menu and its settings. */
    static void scene(GuiGraphics graphics, float hub, float lookX, float lookY, float hue, int banner) {
        var window = Minecraft.getInstance().getWindow();
        var settings = WishClient27.state.backgroundIndices == null ? null : WishClient27.state.backgroundIndices.get(banner);
        scene(graphics, hub, lookX, lookY, hue, settings == null ? null : settings.modern, window.getGuiScaledWidth(), window.getGuiScaledHeight(), null);
    }

    /** Fills the window, or the given part of the screen (see {@link ResonanceStage.View#box}), w by h in size. */
    private static void scene(GuiGraphics graphics, float hub, float lookX, float lookY, float hue, Backgrounds39.View modern, int w, int h, int[] box) {
        String chosen = modern == null ? null : scenery(modern.asset), wanted = chosen == null ? GachaOptions.scene().picture : chosen;
        if (shown.isEmpty()) shown = wanted;
        else if (!shown.equals(wanted) && ResonanceArt.get(wanted) != null) {
            // Only the chosen landscape stays in video memory; each takes as much as dozens of other pictures.
            ResonanceArt.drop(shown);
            shown = wanted;
        }
        var view = new ResonanceStage.View();
        view.box = box;
        view.texture = shown;
        view.dusk = shown.equals("sakura");
        view.hub = hub;
        view.x = lookX;
        view.y = lookY;
        view.header = (float) (136 * Math.min(w / 1600.0, h / 900.0) / h);
        if (shown.equals("lake")) view.hue = hue;
        else view.saturation = .92f;
        if (chosen == null) own(view, modern, w, h);
        if (!ResonanceStage.landscape(graphics, view) && box == null) graphics.fillGradient(0, 0, w, h, 0xff07142a, 0xff030914);
    }

    /** Banners can ask for one of the menu's landscapes. They save its small picture, which the older screens can draw as it is. */
    static final String SCENERY = "cobbleserverutils:resonance/thumb_";

    /** The landscape a background choice names, or null when it is something else. */
    static String scenery(String asset) {
        if (asset == null || !asset.startsWith(SCENERY)) return null;
        for (var scene : GachaOptions.Scene.values()) if (asset.equals(SCENERY + scene.picture + ".png")) return scene.picture;
        return null;
    }

    /** A background the server chose for this banner takes the landscape's place. */
    private static void own(ResonanceStage.View view, Backgrounds39.View modern, int w, int h) {
        var picture = modern == null ? null : picture(modern.asset);
        if (picture == null) return;
        var texture = Minecraft.getInstance().getTextureManager().getTexture(picture.id());
        texture.setFilter(true, false);
        view.own = new ResonanceArt.Tex(texture.getId(), picture.width(), picture.height());
        view.saturation = 1;
        view.hue = 0;
        view.dusk = false;
        view.part = part(modern, picture, w, h);
    }

    /** The part of a picture that fills a window of this size: left, top, width and height from 0 to 1. It never leaves an empty edge. */
    private static float[] part(Backgrounds39.View view, Picture picture, float w, float h) {
        if (view.fit.equals("STRETCH")) return new float[] {0, 0, 1, 1};
        boolean placed = view.fit.equals("COVER");
        float scale = Math.max(w / picture.width(), h / picture.height()) * (placed ? Math.max(100, view.zoom) / 100f : 1);
        float wide = Math.min(1, w / (picture.width() * scale)), tall = Math.min(1, h / (picture.height() * scale));
        // Moving the picture to the right shows more of its left side.
        float left = (1 - wide) / 2 - (placed ? (view.focusX - 50) / 100f * wide : 0), top = (1 - tall) / 2 - (placed ? (view.focusY - 50) / 100f * tall : 0);
        return new float[] {Math.clamp(left, 0, 1 - wide), Math.clamp(top, 0, 1 - tall), wide, tall};
    }

    /** A picture that fills part of the menu, with its size. */
    private record Picture(ResourceLocation id, int width, int height) {}

    /** The picture behind a background choice, or null for a preset and for one that has not been downloaded yet. */
    private static Picture picture(String asset) {
        if (asset == null || asset.isBlank() || Backgrounds39.preset(asset) != null) return null;
        // Fabric keeps its own copy of the background class, so its private parts are asked for by name.
        if (asset.startsWith("upload:")) {
            String id = asset.substring(7);
            if (gone(asset)) return null;
            WishHud30.invoke(BackgroundClient39.class, "ensure", id);
            var texture = (ResourceLocation) ((Map<?, ?>) WishHud30.get(BackgroundClient39.class, "textures")).get(id);
            var size = (int[]) ((Map<?, ?>) WishHud30.get(BackgroundClient39.class, "dimensions")).get(asset);
            return texture == null || size == null ? null : new Picture(texture, size[0], size[1]);
        }
        var id = ResourceLocation.tryParse(asset.indexOf(':') < 0 ? "cobbleserverutils:" + asset : asset);
        if (id == null || Minecraft.getInstance().getResourceManager().getResource(id).isEmpty()) return null;
        var size = (int[]) WishHud30.invoke(BackgroundClient39.class, "resourceSize", id);
        return new Picture(id, size[0], size[1]);
    }

    /** Whether an uploaded picture is not on this server. Asking for it would be refused over and over, and each refusal stops an upload. */
    static boolean gone(String asset) {
        return asset.startsWith("upload:") && !BackgroundClient39.library.containsKey(asset.substring(7)) && !asset.substring(7).equals(BackgroundClient39.localId);
    }

    /** How far the lake's light turns toward a banner's colour, in degrees. */
    private static float hue(Object banner, int id) {
        if (banner == null) return 0;
        var settings = WishClient27.state.backgroundIndices == null ? null : WishClient27.state.backgroundIndices.get(id);
        return hue(banner, settings == null ? null : settings.modern);
    }

    private static float hue(Object banner, Backgrounds39.View modern) {
        var preset = modern == null ? null : Backgrounds39.preset(modern.asset);
        if (banner == null && (preset == null || preset.id().equals("observatory"))) return 0;
        int rgb = preset != null && !preset.id().equals("observatory") ? preset.glow() : (Integer) WishHud30.get(banner, "accent");
        float[] hsb = java.awt.Color.RGBtoHSB(rgb >> 16 & 255, rgb >> 8 & 255, rgb & 255, null);
        if (hsb[1] < .12f) return 0;
        float turn = hsb[0] * 360 - 205;
        if (turn < -180) turn += 360;
        return Math.clamp(turn * .4f, -54, 60);
    }

    /** Follows the mouse's pull on the scene. */
    static float follow(float at, float target) { return still() ? 0 : at + (target - at) * (1 - (float) Math.exp(-step * 3.5)); }

    // ------------------------------------------------------------------ the frame

    static void render(Object owner, WishHud30.Ui u, GuiGraphics graphics, Page p, double mouseX, double mouseY) {
        var s = u.resonance;
        long now = net.minecraft.Util.getMillis();
        begin(graphics, u.hits, mouseX, mouseY);
        int selected = WishHud30.remembered(u, BannerDirectHooks.normalizeSelectedForClient((Integer) WishHud30.get(owner, "cobbleBannerTest$selectedBanner")));
        WishHud30.set(owner, "cobbleBannerTest$selectedBanner", selected);
        Object banner = WishHud30.banners().get(selected);
        if (WishHud30.get(owner, "state") instanceof GachaStateS2C known) multi = known.getMultiPullCount();
        s.hubness = still() ? s.hub ? 1 : 0 : Math.clamp(s.hubness + (s.hub ? 1 : -1) * step / .65f, 0, 1);
        boolean parallax = GachaOptions.Switch.PARALLAX.on();
        s.lookX = follow(s.lookX, parallax ? (.5f - mx / p.width()) * 16 : 0);
        s.lookY = follow(s.lookY, parallax ? (.5f - my / 900) * 10 : 0);
        float hue = hue(banner, selected);
        s.hue = s.banner == Integer.MIN_VALUE || still() ? hue : s.hue + (hue - s.hue) * (1 - (float) Math.exp(-step * 2.5));
        scene(graphics, s.hubness * s.hubness * (3 - 2 * s.hubness), s.lookX, s.lookY, s.hue, selected);
        if (!ready(now)) return;
        var pose = graphics.pose();
        pose.pushPose();
        try {
            pose.translate((float) p.x(), (float) p.y(), 0);
            pose.scale((float) p.scale(), (float) p.scale(), 1);
            ResonanceArt.fade = entered(started, 0, 300);
            motes(p.width());
            change(u, s, selected, now);
            keys(owner, u, s, selected);
            // Nothing behind an open dialog answers the mouse.
            float overX = mx, overY = my;
            if (!s.dialog.isEmpty()) mx = my = -9999;
            var state = (GachaStateS2C) WishHud30.get(owner, "state");
            if (s.hub) hub(owner, u, s, state, p);
            else stage(owner, u, s, state, p, selected, banner, now);
            mx = overX;
            my = overY;
            if (!s.dialog.isEmpty() && state != null) dialog(owner, u, s, state, p);
            ResonanceArt.fade = 1;
            finish(p.width());
        } finally {
            ResonanceArt.fade = 1;
            graphics.flush();
            pose.popPose();
        }
    }

    /** Waits for the pictures, so the menu comes in as a whole, though never for long. */
    private static boolean ready(long now) {
        if (started > 0) return true;
        ResonanceArt.preload(PIECES);
        if (waiting == 0) waiting = now;
        for (String piece : PIECES) if (ResonanceArt.get(piece) == null && now - waiting < 4000) return false;
        started = now;
        return true;
    }

    /** Notices another banner or page, which then make their entrances. */
    private static void change(WishHud30.Ui u, State s, int selected, long now) {
        if (selected != s.banner) {
            s.before = s.banner;
            s.banner = selected;
            s.changed = s.pageAt = now;
            s.spots.clear();
        }
        if (!u.page.equals(s.page)) {
            s.page = u.page;
            s.pageAt = now;
        }
    }

    private static void keys(Object owner, WishHud30.Ui u, State s, int selected) {
        long window = Minecraft.getInstance().getWindow().getWindow();
        boolean left = InputConstants.isKeyDown(window, InputConstants.KEY_LEFT), right = InputConstants.isKeyDown(window, InputConstants.KEY_RIGHT);
        if (!s.hub && s.dialog.isEmpty()) {
            if (left && !s.left) step(owner, u, selected, -1);
            if (right && !s.right) step(owner, u, selected, 1);
        }
        s.left = left;
        s.right = right;
    }

    private static void step(Object owner, WishHud30.Ui u, int selected, int by) {
        var ids = WishHud30.order();
        if (ids.size() < 2) return;
        choose(owner, u, ids.get(Math.floorMod(ids.indexOf(selected) + by, ids.size())));
        u.resonance.first = -1 - Math.max(0, u.resonance.first);
        GachaOptions.click();
    }

    /** The wheel over the strip looks along it without choosing another banner. */
    static boolean scroll(WishHud30.Ui u, double y, double turned) {
        var s = u.resonance;
        if (s.hub || !s.dialog.isEmpty() || s.strip == 0 || turned == 0 || y < 20 || y > 125) return false;
        s.first = Math.clamp(Math.max(0, s.first) - (int) Math.signum(turned), 0, s.strip);
        return true;
    }

    private static void choose(Object owner, WishHud30.Ui u, int id) {
        WishHud30.set(owner, "cobbleBannerTest$selectedBanner", id);
        u.viewedWish = null;
        u.poolPage = 0;
        u.companionRewards = null;
        if (u.page.equals(RewardStatsPage.PAGE) || u.page.equals("UPCOMING")) u.page = "WISH";
    }

    // ------------------------------------------------------------------ the header

    /** A wish's own picture, in its kind and in the look of the gacha mode. */
    static void wish(WishKind27 kind, float cx, float cy, float size) { WishModels.icon(g, kind, cx, cy, size, 0, 1, false); }

    /** The currencies and the close button; returns where they begin. */
    private static float wallet(Object owner, WishHud30.Ui u, Page p, float y) {
        float right = p.width() - p.edge() - 70;
        boolean one = WishClient27.regularOnly();
        var viewed = one ? WishKind27.GACHA : u.viewedWish == null ? WishClient27.selected(owner) : u.viewedWish;
        float closeX = p.width() - p.edge() - 22, heat = eased("close", over(closeX - 22, y - 18, 44, 44) ? 1 : 0, .25f);
        ResonanceArt.turned(g, "close", closeX, y + 4, 32, 32, 90 * heat, 1);
        hit(closeX - 22, y - 18, 44, 44, ((Screen) owner)::onClose);
        String[] keys = {"WISHPRISM", "WISHLIGHT", "WISHSTONE"}, names = {"Wishprism", "Wishlight", "Wishstone"};
        for (int i = 0; i < 4; i++) {
            Long amount = i < 3 ? WishClient27.state.currencies.getOrDefault(keys[i], 0L) : WishClient27.state.balances.get(viewed.name());
            String label = amount == null ? "..." : number(amount);
            float w = boldWidth(label, 18.5f), x = right - w - 38;
            boolean hover = over(x - 4, y - 21, w + 46, 42);
            float warm = eased("wallet" + i, hover ? 1 : 0, .2f);
            if (i < 3) lively(names[i].toLowerCase(Locale.ROOT), x + 16, y, 33, warm);
            else wish(viewed, x + 16, y - 2 * warm, 33 * (1 + .09f * warm));
            bold(label, x + 38, y + 6.5f, 18.5f, StatRadar.mix(INK, GOLD, warm));
            if (hover) {
                var lines = new ArrayList<Component>();
                lines.add(line(i < 3 ? names[i] : viewed.label, i < 3 ? GOLD : 0xff000000 | viewed.color));
                if (i == 3 && !one) lines.add(line("Click to see your other wishes", MUTED));
                tip(lines);
            }
            if (i == 3 && !one) hit(x - 4, y - 21, w + 46, 42, () -> u.viewedWish = WishKind27.values()[(viewed.ordinal() + 1) % WishKind27.values().length]);
            right = x - 17;
        }
        return right;
    }

    private static void header(Object owner, WishHud30.Ui u, State s, Page p, int selected) {
        float wallet = wallet(owner, u, p, 69), edge = p.edge(), nav = edge + (p.fit() ? .12f * p.width() : 165);
        button("menu", edge, 45, 131, 46, "menu", "Menu", false, true, () -> hub(u, true));
        var ids = WishHud30.order();
        if (ids.isEmpty()) return;
        float start = nav + 37;
        int room = Math.max(1, (int) ((wallet - 165 - start) / 142)), at = Math.max(0, ids.indexOf(selected)), last = Math.max(0, ids.size() - room);
        boolean more = ids.size() > room;
        if (s.first < 0) {
            // With one more beside it, so that there is something to see of what comes next.
            int first = -1 - s.first, beside = room > 2 ? 1 : 0;
            s.first = at < first + beside ? at - beside : at >= first + room - beside ? at - room + 1 + beside : first;
        }
        s.first = Math.clamp(s.first, 0, last);
        // The strip glides to its place. From far away it starts closer by instead of racing past everything.
        if (still() || s.slide < 0) s.slide = s.first;
        s.slide = Math.clamp(s.slide, s.first - 3f, s.first + 3f);
        s.slide += (s.first - s.slide) * (1 - (float) Math.exp(-step * 9));
        if (Math.abs(s.first - s.slide) < .004f) s.slide = s.first;
        boolean gliding = s.slide != s.first;
        int from = Math.max(0, (int) Math.floor(s.slide)), to = Math.min(ids.size(), (int) Math.ceil(s.slide) + room);
        float x = start + (from - s.slide) * 142;
        if (gliding) BackgroundClip43.begin(g, Math.round(start), 20, room * 142 + 17, 96);
        int pointed = Integer.MIN_VALUE;
        float pointedAt = 0;
        float before = ResonanceArt.fade;
        for (int i = from; i < to; i++) {
            int id = ids.get(i);
            Object banner = WishHud30.banners().get(id);
            if (banner == null) continue;
            List<Object> featured = GachaOptions.Switch.CARD_MODELS.on() ? Gallery32.featured(WishHud30.pool(id)) : List.of();
            float open = eased("tab" + id, id == s.pointed && featured.size() > 1 ? 1 : 0, .3f), w = 159 + Math.max(0, featured.size() - 1) * 55 * open, down = (my - 27) / 82;
            boolean hover = !gliding && down >= 0 && down < 1 && mx >= x + 17 * (1 - down) && mx < x + w - 17 * down;
            // Those on their way in or out are there only in part.
            float seen = Math.clamp(Math.min(1 - (s.slide - i), s.slide + room - i), 0, 1);
            ResonanceArt.fade = before * seen;
            if (seen > .02f) tab(banner, id, featured, x, w, open, id == selected, hover);
            ResonanceArt.fade = before;
            if (seen > .5f) hit(x + 8, 27, w - 17, 82, () -> choose(owner, u, id));
            if (hover) {
                pointed = id;
                pointedAt = x + w / 2;
            }
            x += w - 17;
        }
        if (gliding) {
            g.flush();
            g.disableScissor();
            x = start + room * 142;
        }
        s.pointed = pointed;
        s.strip = more ? last : 0;
        arrow("prev", nav + 14, ids.size() > 1, () -> step(owner, u, selected, -1));
        arrow("next", x + 42, ids.size() > 1, () -> step(owner, u, selected, 1));
        if (more) centred((at + 1) + " / " + ids.size(), x + 42, 108, 13, MUTED);
        if (pointedAt > 0) {
            String name = ResonanceText.clean(WishHud30.str(WishHud30.banners().get(pointed), "name"));
            float w = titleWidth(name, 19);
            band(pointedAt, 112, w + 90, 30, 0x020919, .85);
            title(name, pointedAt - w / 2, 133, 19, pointed == selected ? GOLD : CREAM);
        }
    }

    private static void arrow(String name, float cx, boolean enabled, Runnable run) {
        boolean hover = enabled && over(cx - 18, 47, 36, 44);
        float heat = eased("arrow" + name, hover ? 1 : 0, .18f);
        icon(name, cx, 73, 28 * (1 + .15f * heat), enabled ? 1 : .3f);
        if (enabled) hit(cx - 18, 47, 36, 44, run);
    }

    /** A picture with the way it was placed. */
    private record Shot(Picture picture, Backgrounds39.View view) {}

    static final String STANDARD = "cobbleserverutils:textures/gui/banner_standard.png";

    /** The picture that stands for a banner: the one chosen for it, or its menu background while it still has the standard art. */
    private static Shot shot(Backgrounds39.Settings settings) {
        if (settings == null) return null;
        boolean standard = settings.legacy == null || STANDARD.equals(settings.legacy.asset) || Backgrounds39.preset(settings.legacy.asset) != null;
        for (var view : standard ? new Backgrounds39.View[] {settings.modern, settings.legacy} : new Backgrounds39.View[] {settings.legacy, settings.modern}) {
            var picture = view == null ? null : picture(view.asset);
            if (picture != null) return new Shot(picture, view);
        }
        return null;
    }

    private static Shot shot(Object banner) {
        var saved = shot(WishClient27.state.backgrounds == null ? null : WishClient27.state.backgrounds.get(WishHud30.str(banner, "id")));
        String texture = WishHud30.str(banner, "texture");
        if (saved != null && !(STANDARD.equals(saved.view().asset) && !texture.startsWith(Backgrounds39.TOKEN))) return saved;
        try {
            var view = new Backgrounds39.View();
            if (texture.startsWith(Backgrounds39.TOKEN)) view = Backgrounds39.fromToken(texture);
            else view.asset = texture;
            var picture = picture(view.asset);
            return picture == null ? saved : new Shot(picture, view);
        } catch (RuntimeException unreadable) {
            return null;
        }
    }

    /** A banner's picture in a slanted or straight window, or its colour when it has none. */
    static void art(Object banner, float x, float y, float w, float h, float slant) { art(shot(banner), (Integer) WishHud30.get(banner, "accent"), x, y, w, h, slant); }

    private static void art(Shot shot, int rgb, float x, float y, float w, float h, float slant) {
        if (shot != null) {
            ResonanceArt.slanted(g, shot.picture().id(), part(shot.view(), shot.picture(), w, h), x, y, w, h, slant, 0xffffff);
            return;
        }
        int accent = 0xff000000 | rgb;
        shapes(false);
        int top = alpha(StatRadar.mix(0xff0b1a38, accent, .35), 1), low = alpha(StatRadar.mix(0xff081126, accent, .7), 1);
        AstralGfx.quad(x + slant, y, top, x, y + h, low, x + w - slant, y + h, low, x + w, y, top);
        shapesEnd();
    }

    /** One banner of the strip. */
    private static void tab(Object banner, int id, List<Object> featured, float x, float w, float open, boolean on, boolean hover) {
        float y = 27, h = 82, slant = 17;
        art(banner, x + 1, y + 1, w - 2, h - 2, slant);
        tabOver(id, featured, x, w, open, on, hover);
    }

    /** What lies over the picture of a tab: its shade, the featured rewards and the frame. */
    private static void tabOver(int id, List<Object> featured, float x, float w, float open, boolean on, boolean hover) {
        float y = 27, h = 82, slant = 17;
        shapes(false);
        int top = alpha(0x030817, .38), middle = alpha(0x0c1535, .12), low = alpha(0x04122b, .6);
        float part = h * .6f, lean = slant * .4f;
        AstralGfx.quad(x + slant, y + 1, top, x + lean, y + part, middle, x + w - slant + lean, y + part, middle, x + w, y + 1, top);
        AstralGfx.quad(x + lean, y + part, middle, x, y + h - 1, low, x + w - slant, y + h - 1, low, x + w - slant + lean, y + part, middle);
        shapesEnd();
        int count = featured.size(), lead = count > 1 ? 1 : 0;
        for (int i = count - 1; i >= 0; i--) {
            // The middle one leads and stays in the centre; the others slide out from behind it.
            if (i > 0 && open < .25f) continue;
            int n = i == 0 ? lead : i <= lead ? i - 1 : i;
            float away = count == 3 ? i == 0 ? 0 : i == 1 ? -74 : 74 : count == 2 ? i == 0 ? 38 : -38 : 0;
            float size = i == 0 ? 72 : 72 * (.6f + .4f * open), cx = x + w / 2 + away * open;
            WishHud30.preview(g, featured.get(n), Math.round(cx - size / 2), Math.round(y + 41 - size / 2), Math.round(size), Math.round(size), id * 4 + n);
        }
        float heat = eased("glow" + id, hover ? 1 : 0, .2f);
        if (on) ResonanceArt.spread(g, "banner_on", x, y, w, h, new float[] {0, 60, 62, 222, 224, 318}, .5f, 1);
        else {
            ResonanceArt.ends(g, "banner_off", x, y, w, h, 40, 80, 1 - heat);
            ResonanceArt.ends(g, "banner_hover", x, y, w, h, 40, 80, heat);
        }
    }

    // ------------------------------------------------------------------ previews for the banner editor

    /** How many wishes the larger button makes with most animations. */
    private static int multi = 10;

    /** The menu as players will see it with these pictures, in a 16 by 9 box. banner is its number, or -1 for a new one. */
    static void preview(GuiGraphics graphics, Backgrounds39.Settings settings, String name, int banner, int x, int y, int w, int h) {
        var window = Minecraft.getInstance().getWindow();
        Object known = WishHud30.banners().get(banner);
        var corner = graphics.pose().last().pose().transformPosition(new org.joml.Vector3f(x, y, 0));
        var end = graphics.pose().last().pose().transformPosition(new org.joml.Vector3f(x + w, y + h, 0));
        double real = window.getWidth() / (double) Math.max(1, window.getGuiScaledWidth());
        int[] box = {(int) Math.round(corner.x * real), window.getHeight() - (int) Math.round(end.y * real), (int) Math.round((end.x - corner.x) * real), (int) Math.round((end.y - corner.y) * real)};
        if (box[2] < 2 || box[3] < 2) return;
        graphics.fill(x, y, x + w, y + h, 0xff07142a);
        begin(graphics, new ArrayList<>(), -9999, -9999);
        ResonanceArt.fade = 1;
        scene(graphics, 0, 0, 0, hue(known, settings.modern), settings.modern, 1600, 900, box);
        BackgroundClip43.begin(graphics, x, y, w, h);
        var pose = graphics.pose();
        pose.pushPose();
        try {
            pose.translate(x, y, 0);
            pose.scale(w / 1600f, h / 900f, 1);
            motes(1600);
            var featured = known == null ? List.of() : Gallery32.featured(WishHud30.pool(banner));
            for (int at = Math.min(3, featured.size()) - 1; at >= 0; at--) {
                float[] place = place(at, featured.size());
                int n = featured.size() == 3 ? at == 0 ? 1 : at == 1 ? 0 : 2 : at, size = Math.round(place[2] * .74f);
                WishHud30.preview(g, featured.get(n), Math.round(place[0] - size / 2f), Math.round(place[1] - size), size, size, 900 + n);
            }
            tabs(settings, known, banner, List.copyOf(featured), 650, 300, true);
            icon("seal", 86, 231, 25);
            heading(known != null && (Boolean) WishHud30.get(known, "permanent") ? "Standard wish" : "Featured wish", 113, 236, 14, GOLD);
            String clean = ResonanceText.clean(name);
            float size = clean.length() > 15 ? 64 : 86, room = 504, line = 254;
            var lines = names(clean, size, room);
            while (size > 36 && (lines.size() * size > 200 || widest(lines, size) > room)) lines = names(clean, size -= 4, room);
            for (String part : lines) {
                title(part, 73, line + size * .83f, size, 0xfffff7e7);
                line += size * .99f;
            }
            shapes(false);
            AstralGfx.hgrad(78, line + 41, 423, line + 42.4f, alpha(0xfadca0, 1), alpha(0xfadca0, 0));
            shapesEnd();
            diamond(78, line + 41.7f, 5.5f, GOLD);
            for (int i = 0; i < 2; i++) {
                float at = i == 0 ? 958 : 1250, wide = i == 0 ? 264 : 294;
                ResonanceArt.draw(g, i == 0 ? "single_idle" : "multi_idle", at, 794, wide, 78);
                String label = "Wish ×" + (i == 0 ? 1 : settings.animation.equals(AstralLoom.ID) || settings.animation.equals(AstralLoom.COSMIC) ? multi : 5);
                title(label, at + (wide - titleWidth(label, 24)) / 2, 842, 24, i == 0 ? CREAM : 0xff3a2408);
            }
        } finally {
            graphics.flush();
            graphics.disableScissor();
            pose.popPose();
        }
    }

    private static void tabs(Backgrounds39.Settings settings, Object known, int banner, List<Object> featured, float x, float w, boolean on) {
        art(shot(settings), known == null ? 0x8ddadf : (Integer) WishHud30.get(known, "accent"), x + 1, 28, w - 2, 80, 17);
        tabOver(900 + banner, featured.subList(0, Math.min(3, featured.size())), x, w, on ? 1 : 0, on, false);
    }

    /** The banner's tab, chosen and not chosen. The pose's units are the menu's own. */
    static void previewTabs(GuiGraphics graphics, Backgrounds39.Settings settings, int banner) {
        begin(graphics, new ArrayList<>(), -9999, -9999);
        ResonanceArt.fade = 1;
        Object known = WishHud30.banners().get(banner);
        List<Object> featured = known == null ? List.of() : List.copyOf(Gallery32.featured(WishHud30.pool(banner)));
        tabs(settings, known, banner, featured, 0, 300, true);
        tabs(settings, known, banner, featured, 330, 200, false);
    }

    // ------------------------------------------------------------------ the stage

    private static void stage(Object owner, WishHud30.Ui u, State s, GachaStateS2C state, Page p, int selected, Object banner, long now) {
        var kind = WishClient27.selected(owner);
        if (banner == null || state == null) waiting(p);
        else if (u.page.equals("WISH")) {
            models(u, s, p, selected, now);
            titles(u, p, banner, kind, now - s.changed);
        } else {
            ResonancePages.panel(p);
            page(owner, u, s, selected, banner, kind, p.edge() + 25, p.width() - p.edge() - 25);
        }
        header(owner, u, s, p, selected);
        if (state != null) {
            links(owner, u, s, state, p);
            footer(owner, u, state, p, kind);
        }
        Object message = WishHud30.get(owner, "message");
        if (message == null || (Long) WishHud30.get(owner, "messageUntil") <= now) return;
        String said = fit(plain((Component) message), 17, p.width() * .5f);
        float end = p.width() - p.edge(), from = end - width(said, 17) - 80;
        shapes(false);
        AstralGfx.hgrad(from, 724, from + 60, 762, alpha(0x061022, 0), alpha(0x061022, .88));
        AstralGfx.rect(from + 60, 724, end, 762, alpha(0x061022, .88));
        AstralGfx.rect(end - 3, 724, end, 762, alpha(GOLD, 1));
        shapesEnd();
        right(said, end - 16, 749, 17, 0xffffd9b0);
    }

    private static void waiting(Page p) {
        float x = p.edge() + 6;
        boolean none = WishHud30.order().isEmpty();
        icon("seal", x + 12, 231, 25);
        heading("CobbleGacha", x + 39, 236, 14, GOLD);
        title(none ? "No banners yet" : "One moment", x, 330, 64, CREAM);
        text(none ? "Banners appear here as soon as the server has sent them." : "Waiting for the server...", x, 380, 18, SOFT);
    }

    /** The banner's name, its time and what wishing on it means. */
    private static void titles(WishHud30.Ui u, Page p, Object banner, WishKind27 kind, long age) {
        float in = still() ? 1 : ease(age / 620.0), before = ResonanceArt.fade, x = p.fit() ? p.edge() + 6 : 74;
        ResonanceArt.fade = before * in;
        g.pose().pushPose();
        g.pose().translate(-30 * (1 - in), 16 * (1 - in), 0);
        boolean permanent = (Boolean) WishHud30.get(banner, "permanent");
        icon("seal", x + 12, 231, 25);
        heading(permanent ? "Standard wish" : "Featured wish", x + 39, 236, 14, GOLD);
        String name = ResonanceText.clean(WishHud30.str(banner, "name"));
        float size = name.length() > 15 ? 64 : 86, room = p.width() * .315f;
        var lines = names(name, size, room);
        while (size > 36 && (lines.size() * size > 200 || widest(lines, size) > room)) {
            size -= 4;
            lines = names(name, size, room);
        }
        float y = 254;
        for (String part : lines) {
            title(part, x - 1, y + size * .83f, size, 0xfffff7e7);
            y += size * .99f;
        }
        y += 41;
        shapes(false);
        AstralGfx.hgrad(x + 4, y, x + 349, y + 1.4f, alpha(0xfadca0, 1), alpha(0xfadca0, 0));
        shapesEnd();
        diamond(x + 4, y + .7f, 5.5f, GOLD);
        y += 43;
        long gone = System.currentTimeMillis() - (Long) WishHud30.get(BannerDirectHooks.class, "bannerSyncAtMs");
        icon("clock", x + 10, y - 1, 22);
        text(permanent ? "Always here" : WishHud30.time((Long) WishHud30.get(banner, "remainingMs") - gone) + " remaining", x + 31, y + 5, 18, 0xffffe4b4);
        y += 40;
        text(WishClient27.pokemonMode() ? "A new companion. A new adventure." : "Rewards from this banner's collection.", x, y + 5, 18, SOFT);
        y += 34;
        wish(kind, x + 11, y, 24);
        String uses = "Uses " + kind.label;
        text(uses, x + 31, y + 6, 18, kind == WishKind27.GACHA ? SOFT : StatRadar.mix(0xff000000 | kind.color, 0xffffffff, .25));
        if ((Boolean) WishHud30.get(banner, "fiftyFifty")) {
            boolean sure = (Boolean) WishHud30.get(banner, "guaranteed");
            float at = x + 31 + width(uses, 18) + 18;
            diamond(at, y, 3.5f, GOLD);
            text(sure ? "Featured reward guaranteed" : "50/50 for a featured reward", at + 16, y + 6, 18, sure ? GOLD : SOFT);
        }
        y += 44;
        boolean hover = over(x, y - 22, 146, 42);
        float heat = eased("more", hover ? 1 : 0, .2f);
        text("View details", x, y + 5, 18, StatRadar.mix(INK, GOLD, heat));
        icon("next", x + 131 + 6 * heat, y - 1, 17);
        rect(x, y + 20, 143, 1, 0xffffff, .5);
        hit(x, y - 22, 146, 42, () -> u.page = "DETAILS");
        g.pose().popPose();
        ResonanceArt.fade = before;
    }

    private static float widest(List<String> lines, float size) {
        float widest = 0;
        for (String line : lines) widest = Math.max(widest, titleWidth(line, size));
        return widest;
    }

    /** GPT breaks a name after its first word; longer ones wrap. */
    private static List<String> names(String name, float size, float room) {
        int space = name.indexOf(' ');
        if (space > 0 && titleWidth(name, size) > room * .6f && titleWidth(name.substring(space + 1), size) <= room) return List.of(name.substring(0, space), name.substring(space + 1));
        return ResonanceText.wrap(ResonanceText.Face.TITLE, size, name, room);
    }

    // ------------------------------------------------------------------ the rewards in the water

    /** GPT's three places on a page 1600 wide: the large one in front, then left and right. Across, down, size, turn. */
    private static final float[][] PLACES = {{1040, 678, 502, 9}, {698, 619, 398, 30}, {1371, 618, 390, -14}}, PAIR = {{1240, 678, 502, -8}, {840, 630, 398, 24}};

    private static float[] place(int at, int count) { return count == 2 ? PAIR[at] : PLACES[Math.min(at, 2)]; }

    private static void models(WishHud30.Ui u, State s, Page p, int selected, long now) {
        var featured = Gallery32.featured(WishHud30.pool(selected));
        if (u.orderBanner != selected || u.order.length != featured.size()) {
            u.orderBanner = selected;
            // GPT puts the middle one in front.
            u.order = featured.size() == 3 ? new int[] {1, 0, 2} : java.util.stream.IntStream.range(0, featured.size()).toArray();
            s.spots.clear();
        }
        long age = now - s.changed;
        boolean moving = !still() && s.before != Integer.MIN_VALUE && !s.leaving.isEmpty();
        if (moving && age < 180) {
            float gone = age / 180f;
            for (int at = s.leaving.size() - 1; at >= 0; at--) {
                float[] place = place(at, s.leaving.size());
                actor(s.leaving.get(at), s.before * 5 + at, place[0] * p.width() / 1600 - 32 * gone, place[1], place[2], place[3], 1 - gone);
            }
            return;
        }
        var lineup = new ArrayList<Object>();
        for (int n : u.order) lineup.add(featured.get(n));
        s.leaving = lineup;
        int hovered = -1;
        // The two behind first, then the one in front.
        for (int at = u.order.length - 1; at >= 0; at--) {
            int n = u.order[at];
            Object entry = featured.get(n);
            float[] place = place(at, u.order.length), spot = s.spots.computeIfAbsent(n, key -> place.clone());
            float follow = still() ? 1 : 1 - (float) Math.exp(-step * 8);
            for (int i = 0; i < 4; i++) spot[i] += (place[i] - spot[i]) * follow;
            float in = still() ? 1 : ease((age - (moving ? 180 : 0) - at * 68) / 620.0);
            float x = spot[0] * p.width() / 1600, size = spot[2], w = size * .62f, h = size * .74f;
            var key = new WishHud30.ModelKey(selected, "WISH", n, WishClient27.state.mode, WishHud30.str(entry, "itemId"));
            float[] turn = u.turns.get(key);
            actor(entry, selected * 5 + n, x + 38 * (1 - in), spot[1] + 16 * (1 - in), size, spot[3] + (turn == null ? 0 : turn[0]), in);
            // The one in front is found first by the mouse.
            u.models.addFirst(new WishHud30.ModelRegion(key, entry, Math.round(x - w / 2), Math.round(spot[1] - h), Math.round(w), Math.round(h + 20)));
            if (over(x - w / 2, spot[1] - h, w, h + 20)) hovered = at;
        }
        for (int at = 0; at < u.order.length; at++) {
            float seen = eased("name" + at, at == hovered || GachaOptions.Switch.NAMES.on() ? 1 : 0, .25f);
            if (seen < .02f) continue;
            float[] spot = s.spots.get(u.order[at]);
            Object entry = featured.get(u.order[at]);
            String name = ResonanceText.clean(WishHud30.rewardName(entry));
            float x = spot[0] * p.width() / 1600, y = Math.min(spot[1] + 8, 664), w = titleWidth(name, 20), before = ResonanceArt.fade;
            ResonanceArt.fade = before * seen;
            band(x, y, Math.max(w + 110, at == hovered ? 420 : 240), at == hovered ? 52 : 32, 0x020919, .8);
            title(name, x - w / 2, y + 22, 20, TIER[rank(entry)]);
            if (at == hovered) centred(at == 0 ? "Drag to turn   ·   Right-click for stats" : "Click to bring forward   ·   Right-click for stats", x, y + 43, 14, SOFT);
            ResonanceArt.fade = before;
        }
    }

    private static void actor(Object entry, int seed, float x, float y, float size, double yaw, float strength) {
        if (strength <= .02f || !(WishHud30.invoke(entry, "getStack") instanceof ItemStack stack) || stack.isEmpty()) return;
        boolean pokemon = (Boolean) WishHud30.get(entry, "pokemon");
        if (pokemon && !WishClient27.pokemonMode()) return;
        ResonanceStage.actor(g, new ResonanceStage.Actor(stack, pokemon, seed, x, y, size * .92f, size * .74f, yaw, strength, 0xffffff), time, true);
    }

    // ------------------------------------------------------------------ links and footer

    private static void links(Object owner, WishHud30.Ui u, State s, GachaStateS2C state, Page p) {
        String page = u.page.equals(RewardStatsPage.PAGE) ? RewardStatsPage.back : u.page;
        String[][] links = {{"WISH", "Wish", WishModels.picture(WishClient27.selected(owner))}, {"DETAILS", "Details", "details"}, {"HISTORY", "History", "history"}, {"REWARDS", "Rewards", "rewards"}};
        float x = p.edge();
        for (String[] link : links) {
            float w = buttonWidth(link[2], link[1], 125);
            button("link" + link[0], x, 717, w, 46, link[2], link[1], page.equals(link[0]), true, () -> {
                u.page = link[0];
                u.poolPage = 0;
            });
            x += w + 9;
        }
        daily(owner, s, state, "link", x, 717, 200);
    }

    private static void daily(Object owner, State s, GachaStateS2C state, String id, float x, float y, float w) {
        boolean offered = state != null && state.getDailyTimerMs() >= 0;
        if (offered && state.getDailyReady()) {
            plate("daily" + id, "daily_ready", "tab_gold", x, y, w, 46, "daily", "Daily reward", GOLD, false, true, () -> {
                s.claimed = net.minecraft.Util.getMillis();
                s.owned = owned();
                s.said = WishHud30.get(owner, "message");
                s.gift = "";
                ClientPlayNetworking.send(new ClaimDailyC2S());
            });
            return;
        }
        // What the claim gave is shown once the server has confirmed it.
        if (s.claimed > 0 && offered) {
            s.claimed = 0;
            s.dialog = "DAILY";
            s.dialogAt = net.minecraft.Util.getMillis();
        }
        String label = offered ? "Daily   ·   " + WishHud30.time((Long) WishHud30.invoke(owner, "liveDailyMs")) : "Daily disabled";
        float before = ResonanceArt.fade, at = x + (w - 42 - width(label, 17)) / 2;
        ResonanceArt.fade = before * (offered ? .85f : .5f);
        wide(offered ? "daily_wait" : "daily_disabled", x, y, w, 46, 1);
        icon(offered ? "clock" : "locked", at + 15, y + 23, 30);
        text(label, at + 42, y + 29.5f, 17, 0xffaac4df);
        ResonanceArt.fade = before;
    }

    private static Map<String, Long> owned() {
        var owned = new HashMap<String, Long>();
        WishClient27.state.balances.forEach((key, amount) -> owned.put("WISH " + key, amount));
        owned.putAll(WishClient27.state.currencies);
        return owned;
    }

    private static void footer(Object owner, WishHud30.Ui u, GachaStateS2C state, Page p, WishKind27 kind) {
        float left = p.edge(), right = p.width() - p.edge();
        rect(left, 774, right - left, 1, 0xb1d8fc, .29);
        var pity = ResonancePages.Pity.of(kind);
        icon("pity", left + 9, 785, 18);
        heading(pity == null ? "Waiting for pity" : pity.global() ? "Global pity" : kind.label + " pity", left + 22, 790, 12, 0xffbdd5ec);
        float all = p.fit() ? Math.min((right - left) * .59f, 1100) : 690, w = (all - 42) / 3;
        for (int i = 0; i < 3 && pity != null; i++) {
            int rank = i + 3;
            float x = left + i * (w + 21), heat = eased("pity" + i, over(x, 797, w, 72) ? 1 : 0, .2f);
            lively(TIER_KEY[rank], x + 16, 820, 36, heat);
            text(TIER_NAME[rank], x + 39, 826, 18, StatRadar.mix(TIER[rank], GOLD, heat));
            right(pity.counts()[i] + " / " + pity.limits()[i], x + w, 826, 18, INK);
            meter("pity" + i, rank, x, 846, w, 17, pity.share(i));
            hit(x, 797, w, 72, () -> u.page = "DETAILS");
        }
        int multi = Math.max(2, PackClient46.mult(state, owner)), amount = WishClient27.count(null, owner);
        long cooldown = (Long) WishHud30.invoke(owner, "liveGachaCd"), cost = state.getCostWishes();
        float big = right - 294, small = big - 18 - 264;
        pull("single", small, 264, "power", "Wish ×1", false, cooldown <= 0 && amount >= cost, () -> WishHud30.pull(owner, false, false));
        pull("multi", big, 294, "multi", "Wish ×" + multi, true, cooldown <= 0 && amount >= cost * multi, () -> WishHud30.pull(owner, true, false));
        for (int i = 0; i < 2; i++) {
            long price = i == 0 ? cost : cost * multi;
            String note = cooldown > 0 ? "Ready in " + WishHud30.time(cooldown) : amount >= price ? "Cost " + number(price) : "You need " + number(price) + " " + wishes(kind, price);
            centred(note, i == 0 ? small + 132 : big + 147, 890, 14.5f, cooldown > 0 ? GOLD : 0xffc9dbeb);
        }
    }

    private static void pull(String name, float x, float w, String icon, String label, boolean gold, boolean enabled, Runnable run) {
        float y = 794, h = 78;
        boolean hover = enabled && over(x, y, w, h);
        float heat = eased("pull" + name, hover ? 1 : 0, .2f), push = eased("push" + name, hover && NeonSkin.pressing() ? 1 : 0, .07f);
        y += 4 * push - 3 * heat;
        shapes(false);
        AstralGfx.radial(x + w / 2, y + h / 2 + 4, w * .56f, h * .85f, gold ? 0xffbd51 : 0x67d8ff, .26f * heat * ResonanceArt.fade, new float[] {0, 1, .6f, .6f, 1, 0}, 40);
        shapesEnd();
        ResonanceArt.draw(g, name + (enabled ? "_idle" : "_disabled"), x, y, w, h);
        ResonanceArt.draw(g, name + "_hover", x, y, w, h, 0xffffff, heat);
        ResonanceArt.draw(g, name + "_pressed", x, y, w, h, 0xffffff, push);
        if (enabled) currents("pull" + name, Shape.WISH, x, y, w, h, gold, 32, heat);
        float size = gold ? 49 : 43, at = x + (w - size - 9 - titleWidth(label, 24)) / 2;
        double lift = still() ? 0 : heat * (.5 - .5 * Math.cos(time * 3.5));
        ResonanceArt.turned(g, icon, at + size / 2, (float) (y + h / 2 - 3 * lift), size, size, (float) (-9 * lift), enabled ? 1 : .45f);
        title(label, at + size + 9, y + h / 2 + 8.5f, 24, !enabled ? 0xff8092a6 : gold ? 0xff43250e : INK);
        if (enabled) hit(x, y, w, h, run);
    }

    // ------------------------------------------------------------------ pages

    private static void page(Object owner, WishHud30.Ui u, State s, int selected, Object banner, WishKind27 kind, float left, float right) {
        Runnable back = () -> u.page = "WISH";
        switch (u.page) {
            case "DETAILS" -> {
                bar("Banner details", ResonanceText.clean(WishHud30.str(banner, "name")) + "   /   " + kind.label, left, right, right, back);
                ResonancePages.details(owner, s.pageAt, left, right);
            }
            case "HISTORY" -> {
                bar("Wish history", "", left, right, ResonancePages.historyFilters(right), back);
                ResonancePages.history(s.pageAt, left, right);
            }
            case "REWARDS" -> {
                bar("Banner rewards", "Drag to turn   ·   Right-click for stats", left, right, ResonancePages.rewardTabs(u, selected, right) - 8, back);
                ResonancePages.rewards(u, selected, s.pageAt, left, right);
            }
            case "UPCOMING" -> ResonanceUpcoming.draw(owner, u, s.pageAt, left, right, back);
            case RewardStatsPage.PAGE -> {
                if (RewardStatsPage.entry == null) {
                    u.page = "WISH";
                    return;
                }
                try {
                    bar(ResonanceText.clean(WishHud30.rewardName(RewardStatsPage.entry)), ResonanceStats.about(), left, right, right, () -> RewardStatsPage.close(u));
                    ResonanceStats.draw(u, left, right);
                } catch (RuntimeException | LinkageError failure) {
                    // A reward from another mod that cannot be read must not take the whole menu down.
                    System.err.println("[CobbleGacha] Could not show a reward's stats: " + failure);
                    RewardStatsPage.entry = null;
                    RewardStatsPage.close(u);
                }
            }
            default -> u.page = "WISH";
        }
    }

    // ------------------------------------------------------------------ the directory

    static void hub(WishHud30.Ui u, boolean open) {
        var s = u.resonance;
        s.hub = open;
        s.hubAt = net.minecraft.Util.getMillis();
        // Coming back, the stage makes its entrance again.
        if (!open) s.changed = s.pageAt = s.hubAt;
        s.before = Integer.MIN_VALUE;
    }

    private record Tile(String label, String icon, Runnable run) {}

    private static void hub(Object owner, WishHud30.Ui u, State s, GachaStateS2C state, Page p) {
        float edge = p.edge(), in = entered(s.hubAt, 0, 620), before = ResonanceArt.fade;
        wallet(owner, u, p, 59);
        button("return", edge, 36, 139, 46, "back", "Return", false, true, () -> hub(u, false));

        // The compass turns once every two minutes around the floating wish.
        float cx = p.fit() ? .24f * p.width() : 378, cy = 454, grow = still() ? 1 : .65f + .35f * ease((net.minecraft.Util.getMillis() - s.hubAt) / 900.0);
        shapes(false);
        AstralGfx.radial(cx, cy, 312 * grow, 312 * grow, 0x66ccff, .42f * in * before, new float[] {0, 1, .4f, .55f, .7f, .2f, 1, 0}, 60);
        shapesEnd();
        float turn = still() ? 0 : (float) (time * 360 / 125 % 360) - 35 * (1 - in);
        ResonanceArt.turned(g, "compass", cx, cy, 624 * grow, 624 * grow, turn, in);
        double bob = still() ? 0 : .5 - .5 * Math.cos(time * Math.PI * 2 / 5);
        WishModels.icon(g, WishKind27.GACHA, cx, (float) (cy - 16 * bob), 306 * grow, (float) (3 * bob), in, true);

        float left = p.fit() ? .48f * p.width() : 766, right = p.fit() ? p.width() - 16 : 1512;
        g.pose().pushPose();
        g.pose().translate(36 * (1 - in), 0, 0);
        ResonanceArt.fade = before * in;
        icon("seal", left + 12, 178, 25);
        heading("CobbleGacha", left + 39, 183, 14, GOLD);
        title("Menu", left, 268, 70, 0xfffff7e7);
        g.pose().popPose();
        ResonanceArt.fade = before;

        var tiles = new ArrayList<Tile>();
        tiles.add(new Tile("Wish", "wish_icon", () -> go(u, "WISH")));
        tiles.add(new Tile("Shop", "shop", () -> ShopClient67.open(false)));
        tiles.add(new Tile("Quests", "quests", () -> WishHud30.invoke(QuestClient67.class, "open", false)));
        if (WishClient27.rankingsEnabled()) tiles.add(new Tile("Rankings", "rankings", () -> BankScreen52.open(false)));
        tiles.add(new Tile("Upcoming", "upcoming", () -> {
            u.upcomingPool = false;
            go(u, "UPCOMING");
        }));
        tiles.add(new Tile("Settings", "settings", GachaOptionsScreen::open));
        float w = (right - left - 30) / 3;
        for (int i = 0; i < tiles.size(); i++) {
            var tile = tiles.get(i);
            float x = left + i % 3 * (w + 15), y = 321 + i / 3 * 179;
            unfold(s.hubAt + 70, i, () -> tile(tile, x, y, w));
        }

        record Shortcut(String label, String icon, Runnable run) {}
        var shortcuts = new ArrayList<Shortcut>();
        if (Gallery32.admin()) shortcuts.add(new Shortcut("Editor", "editor", () -> {
            if (Gallery32.admin()) Minecraft.getInstance().player.connection.sendCommand("gachabanner editor");
        }));
        shortcuts.add(new Shortcut("History", "history", () -> go(u, "HISTORY")));
        shortcuts.add(new Shortcut("", "", null));
        if (WishClient27.companionMode()) shortcuts.add(new Shortcut("Constellations", "star_lit", ConstellationScreen::open));
        if (CardGallery.available()) shortcuts.add(new Shortcut("Card Gallery", "gallery", CardGallery::open));
        // They share one line: when it gets tight, each gives up a little of the space around its name.
        float end = p.width() - 16, all = -8;
        for (var one : shortcuts) all += (one.run == null ? 196 : buttonWidth(one.icon, one.label, 100) - 8) + 8;
        float less = Math.clamp((all - (end - left)) / shortcuts.size(), 0, 24), at = left, line = 694;
        for (var one : shortcuts) {
            float wide = (one.run == null ? 196 : buttonWidth(one.icon, one.label, 100) - 8) - less;
            if (at + wide > end + 1) {
                at = left;
                line += 54;
            }
            if (one.run == null) daily(owner, s, state, "hub", at, line, wide);
            else button("hub" + one.label, at, line, wide, 46, one.icon, one.label, false, true, one.run);
            at += wide + 8;
        }
    }

    private static void go(WishHud30.Ui u, String page) {
        u.page = page;
        u.poolPage = 0;
        hub(u, false);
    }

    private static void tile(Tile tile, float x, float y, float w) {
        boolean hover = over(x, y, w, 164);
        float heat = eased("tile" + tile.label, hover ? 1 : 0, .25f), push = eased("tilePush" + tile.label, hover && NeonSkin.pressing() ? 1 : 0, .07f), cx = x + w / 2;
        g.pose().pushPose();
        g.pose().translate(cx, y + 82 - 4 * heat, 0);
        g.pose().scale(1 - .03f * push, 1 - .03f * push, 1);
        g.pose().translate(-cx, -y - 82, 0);
        frame("tile", x, y, w, 164, 40);
        shapes(false);
        AstralGfx.radial(cx, y + 60, w * .42f, 88, 0x6cbfff, (.16f + .16f * heat) * ResonanceArt.fade, new float[] {0, 1, .5f, .45f, 1, 0}, 40);
        shapesEnd();
        ResonanceArt.turned(g, "compass", cx, y + 66, 106 * (1 + .18f * heat), 106 * (1 + .18f * heat), 45 * heat, .21f + .24f * heat);
        currents("tile" + tile.label, Shape.TILE, x, y, w, 164, false, 44, heat);
        lively(tile.icon, cx, y + 62, 76, heat);
        centred(tile.label, cx, y + 135, 20, StatRadar.mix(INK, GOLD, heat));
        g.pose().popPose();
        hit(x, y, w, 164, tile.run);
    }

    // ------------------------------------------------------------------ dialogs

    private static void dialog(Object owner, WishHud30.Ui u, State s, GachaStateS2C state, Page p) {
        u.hits.clear();
        u.models.clear();
        tip(List.of());
        float in = entered(s.dialogAt, 0, 320), before = ResonanceArt.fade, off = (float) (p.x() / p.scale()), above = (float) (p.y() / p.scale());
        rect(-off, -above, p.width() + 2 * off, 900 + 2 * above, 0x020815, .7 * in);
        boolean daily = s.dialog.equals("DAILY");
        List<String> lines = new ArrayList<>();
        if (daily) {
            Object message = WishHud30.get(owner, "message");
            if (message != null && message != s.said) s.gift = plain((Component) message);
            var now = owned();
            for (var kind : WishKind27.values()) gained(lines, s, now, "WISH " + kind.name(), kind.label);
            gained(lines, s, now, "WISHSTONE", "Wishstone");
            gained(lines, s, now, "WISHLIGHT", "Wishlight");
            gained(lines, s, now, "WISHPRISM", "Wishprism");
            if (!s.gift.isEmpty()) lines = new ArrayList<>(ResonanceText.wrap(ResonanceText.Face.BODY, 18, s.gift, 470));
            else if (lines.isEmpty()) lines.add("Your reward has been claimed.");
        }
        float w = 560, h = daily ? 372 + lines.size() * 26 : 292, x = (p.width() - w) / 2, y = (900 - h) / 2, cx = x + w / 2;
        ResonanceArt.fade = before * in;
        g.pose().pushPose();
        g.pose().translate(0, 14 * (1 - in), 0);
        frame("contract", x, y, w, h, 60);
        icon("seal", x + 56, y + 52, 25);
        heading("CobbleGacha", x + 83, y + 57, 14, GOLD);
        Runnable close = () -> s.dialog = "";
        if (daily) {
            title("Daily reward", x + 44, y + 112, 38, 0xfffff7e7);
            float bob = still() ? 0 : (float) (8 - 8 * Math.cos(time * Math.PI / 2));
            ResonanceArt.turned(g, "daily", cx, y + 200 - bob * .6f, 128, 128, bob * .3f, 1);
            for (int i = 0; i < lines.size(); i++) centred(lines.get(i), cx, y + 292 + i * 26, 18, SOFT);
            button("dialogDone", cx - 90, y + h - 82, 180, 46, "check", "Continue", false, true, close);
        } else {
            int multi = Math.max(2, PackClient46.mult(state, owner));
            var kind = WishClient27.selected(owner);
            title("Wish ×" + multi, x + 44, y + 112, 38, 0xfffff7e7);
            wish(kind, x + 62, y + 156, 36);
            text("This uses " + number(state.getCostWishes() * multi) + " of your " + number(WishClient27.count(null, owner)) + " " + wishes(kind, 2) + ".", x + 92, y + 162, 18, SOFT);
            button("dialogNo", x + 44, y + h - 84, 180, 46, "close", "Not now", false, true, close);
            button("dialogYes", x + w - 264, y + h - 84, 220, 46, "multi", "Make the wish", true, true, () -> {
                s.dialog = "";
                WishHud30.pull(owner, true, true);
            });
        }
        g.pose().popPose();
        ResonanceArt.fade = before;
    }

    /** "Gacha Wish", or "Gacha Wishes" for more of them. */
    private static String wishes(WishKind27 kind, long amount) { return amount != 1 && kind.label.endsWith("Wish") ? kind.label + "es" : kind.label; }

    /** A message without the small pictures that the menu's letters do not have. */
    private static String plain(Component message) { return ResonanceText.clean(message.getString()).replaceAll("[^\\p{L}\\p{N}\\p{P}\\p{Sc}\\p{Zs}+×=%<>|]", "").strip(); }

    private static void gained(List<String> lines, State s, Map<String, Long> now, String key, String name) {
        long more = now.getOrDefault(key, 0L) - s.owned.getOrDefault(key, 0L);
        if (more > 0) lines.add("+" + number(more) + " " + name);
    }
}
