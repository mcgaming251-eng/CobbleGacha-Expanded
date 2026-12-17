package com.cobbleserverutils.client;

import com.cobbleserverutils.banner.BackgroundFraming41;
import com.cobbleserverutils.banner.BannerEditorHooks;
import com.cobbleserverutils.banner.Backgrounds39;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

/** How a banner looks: what is behind the menu, and the picture on its tab. Shown exactly as players will see it. */
public final class BackgroundScreen39 extends Screen implements NeonEditor {
    private static final int W = 960, H = 540;
    /** The list on the left, and the preview on the right. */
    private static final int LX = 24, LY = 118, LW = 296, LH = 348, SX = 348, SY = 118, SW = 586, SH = 330;
    /** The classic strip in the preview of the banner picture. */
    private static final int STRIP_Y = SY + 30, STRIP_H = 122;

    private record Hit(int x, int y, int w, int h, Runnable run) {
        boolean has(double px, double py) { return px >= x && px < x + w && py >= y && py < y + h; }
    }

    /** One picture of the list. An empty asset adds a new one. */
    private record Choice(String asset, String name) {}

    private final Screen previous;
    private final Backgrounds39.Settings settings;
    private final int banner;
    private final String name;
    /** True for what is behind the menu, false for the picture on the tab. */
    private boolean menu = true, mine;
    private String error = "", taken = BackgroundClient39.localId;
    private int row;
    private boolean moving;
    private double movedX, movedY;
    private double scale, ox, oy;
    private final List<Hit> hits = new ArrayList<>();
    private Map<String, String> art;

    BackgroundScreen39(Screen previous, Backgrounds39.Settings settings) {
        super(Component.literal("Banner look"));
        this.previous = previous;
        this.settings = settings;
        String written = String.valueOf(WishHud30.get(BannerEditorHooks.class, "draftName"));
        name = written.isBlank() ? "New banner" : written;
        String id = String.valueOf(WishHud30.get(BannerEditorHooks.class, "draftBannerId"));
        banner = Boolean.TRUE.equals(WishHud30.get(BannerEditorHooks.class, "builderCreate")) ? -1
            : WishHud30.banners().entrySet().stream().filter(entry -> id.equals(WishHud30.str(entry.getValue(), "id"))).map(Map.Entry::getKey).findFirst().orElse(-1);
        mine = settings.modern.asset.startsWith("upload:");
        BackgroundClient39.status = PictureImport.problem = "";
    }

    private Backgrounds39.View view() { return menu ? settings.modern : settings.legacy; }

    @Override
    protected void init() {
        scale = Math.min(width / (double) W, height / (double) H);
        ox = (width - W * scale) / 2;
        oy = (height - H * scale) / 2;
    }

    @Override public boolean isPauseScreen() { return false; }
    @Override public void renderBackground(GuiGraphics g, int mx, int my, float dt) {}
    @Override public void onClose() { Minecraft.getInstance().setScreen(previous); }

    // ------------------------------------------------------------------ choosing

    private List<Choice> choices() {
        var list = new ArrayList<Choice>();
        if (mine) {
            list.add(new Choice("", "Add a picture"));
            String local = BackgroundClient39.localId;
            if (!local.isEmpty() && !BackgroundClient39.library.containsKey(local)) list.add(new Choice("upload:" + local, plain(BackgroundClient39.localName)));
            var saved = new ArrayList<>(BackgroundClient39.library.values());
            // The newest comes first.
            for (int i = saved.size() - 1; i >= 0; i--) list.add(new Choice("upload:" + saved.get(i).id(), plain(saved.get(i).name())));
        } else if (menu) {
            list.add(new Choice("preset:observatory", "Player's choice"));
            for (var scene : GachaOptions.Scene.values()) list.add(new Choice(ResonanceMenu.SCENERY + scene.picture + ".png", scene.label));
        } else {
            if (Backgrounds39.preset(settings.modern.asset) == null) list.add(new Choice(settings.modern.asset, "Same as the menu background"));
            art().forEach((asset, label) -> list.add(new Choice(asset, label)));
        }
        return list;
    }

    private static String plain(String file) { return file.replaceFirst("\\.[A-Za-z0-9]{3,4}$", ""); }

    /** All banner art in the game and its resource packs, and whatever other banners use. */
    private Map<String, String> art() {
        if (art != null) return art;
        art = new LinkedHashMap<>();
        art.put(ResonanceMenu.STANDARD, "Standard");
        for (var file : Minecraft.getInstance().getResourceManager().listResources("textures/gui/banners", id -> id.getPath().endsWith(".png")).keySet())
            art.put(file.toString(), words(file.getPath()));
        for (Object known : WishHud30.banners().values()) {
            String texture = WishHud30.str(known, "texture");
            if (!texture.startsWith(Backgrounds39.TOKEN) && texture.matches("[a-z0-9_.-]+:[a-z0-9_/.-]+\\.png")) art.putIfAbsent(texture, words(texture));
        }
        return art;
    }

    private static String words(String path) {
        var text = new StringBuilder();
        for (String word : path.substring(path.lastIndexOf('/') + 1).replace(".png", "").split("_"))
            if (!word.isEmpty()) text.append(text.isEmpty() ? "" : " ").append(word.substring(0, 1).toUpperCase(Locale.ROOT)).append(word.substring(1));
        return text.toString();
    }

    private void choose(String asset) {
        error = "";
        if (asset.isEmpty()) {
            PictureImport.choose();
            return;
        }
        if (missing(asset) && !ResonanceMenu.gone(asset)) BackgroundClient39.uploadLocal();
        String before = settings.modern.asset;
        // The tab follows the menu's picture until it is given one of its own.
        boolean follows = menu && Backgrounds39.preset(asset) == null && (settings.legacy.asset.equals(before) || settings.legacy.asset.equals(ResonanceMenu.STANDARD));
        if (!view().asset.equals(asset)) place(view(), asset);
        if (follows && !settings.legacy.asset.equals(asset)) place(settings.legacy, asset);
    }

    private static void place(Backgrounds39.View view, String asset) {
        view.asset = asset;
        view.fit = "COVER";
        view.zoom = 100;
        view.focusX = view.focusY = 50;
    }

    /** Whether this picture is still only on this computer. */
    private static boolean missing(String asset) { return asset.startsWith("upload:") && !BackgroundClient39.library.containsKey(asset.substring(7)); }

    /** A new picture is chosen and sent to the server by itself. */
    @Override
    public void tick() {
        String local = BackgroundClient39.localId;
        if (local.isEmpty() || local.equals(taken) || BackgroundClient39.localPng == null) return;
        taken = local;
        mine = true;
        row = 0;
        choose("upload:" + local);
    }

    @Override
    public void onFilesDrop(List<Path> files) {
        if (!files.isEmpty()) PictureImport.take(files.getFirst());
    }

    private void use() {
        try {
            // The pull animation is chosen on a screen of its own.
            settings.animation = BackgroundClient39.draft.animation;
            BackgroundClient39.apply(settings);
            onClose();
        } catch (IllegalArgumentException notYet) {
            error = notYet.getMessage();
        }
    }

    // ------------------------------------------------------------------ placing

    /** The size of the window a picture is placed in. */
    private int wide() { return menu ? 1600 : 448; }
    private int high() { return menu ? 900 : 94; }

    private boolean placed() { return view().fit.equals("COVER") && (!menu || Backgrounds39.preset(view().asset) == null && ResonanceMenu.scenery(view().asset) == null); }

    /** How far a picture can move each way before an edge would show, in percent of the window. */
    private double[] reach() {
        int[] size = BackgroundClient39.sourceSize(view());
        double fill = Math.max(wide() / (double) size[0], high() / (double) size[1]) * view().zoom / 100;
        return new double[] {Math.max(0, (size[0] * fill / wide() - 1) * 50), Math.max(0, (size[1] * fill / high() - 1) * 50)};
    }

    private void move(double x, double y) {
        double[] reach = reach();
        movedX = Math.clamp(x, 50 - Math.min(50, reach[0]), 50 + Math.min(50, reach[0]));
        movedY = Math.clamp(y, 50 - Math.min(50, reach[1]), 50 + Math.min(50, reach[1]));
        view().focusX = (int) Math.round(movedX);
        view().focusY = (int) Math.round(movedY);
    }

    private void zoom(int percent) {
        view().zoom = Math.clamp(percent, 100, 200);
        move(view().focusX, view().focusY);
    }

    private boolean onPicture(double x, double y) { return x >= SX && x < SX + SW && (menu ? y >= SY && y < SY + SH : y >= STRIP_Y && y < STRIP_Y + STRIP_H); }

    // ------------------------------------------------------------------ input

    @Override
    public boolean mouseClicked(double x, double y, int button) {
        if (button != 0) return false;
        double cx = (x - ox) / scale, cy = (y - oy) / scale;
        NeonSkin.press(cx, cy);
        for (Hit hit : List.copyOf(hits)) if (hit.has(cx, cy)) {
            GachaOptions.click();
            hit.run.run();
            return true;
        }
        if (placed() && onPicture(cx, cy)) {
            moving = true;
            movedX = view().focusX;
            movedY = view().focusY;
        }
        return true;
    }

    @Override
    public boolean mouseDragged(double x, double y, int button, double dx, double dy) {
        if (!moving || button != 0) return false;
        move(movedX + dx / scale * 100 / SW, movedY + dy / scale * 100 / (menu ? SH : STRIP_H));
        return true;
    }

    @Override
    public boolean mouseReleased(double x, double y, int button) {
        moving = false;
        return super.mouseReleased(x, y, button);
    }

    @Override
    public boolean mouseScrolled(double x, double y, double sideways, double by) {
        double cx = (x - ox) / scale, cy = (y - oy) / scale;
        if (cx >= LX && cx < LX + LW + 12 && cy >= LY && cy < LY + LH) row -= (int) Math.signum(by);
        else if (placed() && onPicture(cx, cy)) zoom(view().zoom + (int) Math.signum(by) * 5);
        return true;
    }

    // ------------------------------------------------------------------ drawing

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float dt) {
        NeonSkin.backdrop(g, width, height);
        hits.clear();
        NeonSkin.beginSliders();
        int mx = (int) ((mouseX - ox) / scale), my = (int) ((mouseY - oy) / scale);
        var pose = g.pose();
        pose.pushPose();
        try {
            pose.translate(ox, oy, 0);
            pose.scale((float) scale, (float) scale, 1);
            NeonSkin.panel(g, 8, 8, W - 16, H - 16);
            NeonSkin.title(g, "Banner look", 26, 22, 1.5f);
            text(g, NeonSkin.fit(font, name, 300), 28, 46, NeonSkin.Tone.GOLD.color);
            tab(g, SX, 24, 288, "Menu background", "Behind the whole menu", true, mx, my);
            tab(g, SX + 298, 24, 288, "Banner picture", "On the banner's tab and in lists", false, mx, my);
            NeonSkin.rule(g, 24, 74, W - 48);
            list(g, mx, my);
            if (menu) menuPreview(g);
            else picturePreview(g);
            controls(g, mx, my);
            footer(g, mx, my);
        } finally {
            g.flush();
            pose.popPose();
        }
    }

    private static void text(GuiGraphics g, String text, int x, int y, int color) { g.drawString(WishHud30.font(), text, x, y, color, false); }

    private static boolean over(int mx, int my, int x, int y, int w, int h) { return mx >= x && mx < x + w && my >= y && my < y + h; }

    private void button(GuiGraphics g, int x, int y, int w, int h, String label, NeonSkin.Tone tone, boolean enabled, int mx, int my, Runnable run) {
        NeonSkin.button(g, x, y, w, h, label, tone, enabled, enabled && over(mx, my, x, y, w, h));
        if (enabled) hits.add(new Hit(x, y, w, h, run));
    }

    private void tab(GuiGraphics g, int x, int y, int w, String label, String note, boolean forMenu, int mx, int my) {
        boolean on = menu == forMenu, hover = over(mx, my, x, y, w, 42);
        NeonSkin.row(g, x, y, w, 42, NeonSkin.Tone.ICE, on || hover);
        AstralLoom.label(g, label, x + 16, y + 9, 1, on ? NeonSkin.BODY : NeonSkin.LABEL);
        text(g, note, x + 16, y + 24, on ? NeonSkin.LABEL : NeonSkin.OFF);
        if (on) g.fill(x + 10, y + 40, x + w - 10, y + 42, NeonSkin.Tone.GOLD.color);
        hits.add(new Hit(x, y, w, 42, () -> {
            menu = forMenu;
            mine = view().asset.startsWith("upload:");
            row = 0;
            error = "";
        }));
    }

    private void list(GuiGraphics g, int mx, int my) {
        for (int i = 0; i < 2; i++) {
            boolean own = i == 1;
            button(g, LX + i * 150, 84, 146, 24, own ? "YOUR PICTURES" : menu ? "SCENERY" : "BANNER ART", mine == own ? NeonSkin.Tone.GOLD : NeonSkin.Tone.ICE, true, mx, my, () -> {
                mine = own;
                row = 0;
            });
        }
        var choices = choices();
        // Banner art is long and low, so it gets the whole width.
        boolean strips = !mine && !menu;
        int columns = strips ? 1 : 2, tileW = strips ? LW : 143, tileH = strips ? 65 : 80, step = strips ? 87 : 116, shown = LH / step, rows = (choices.size() + columns - 1) / columns;
        row = Math.clamp(row, 0, Math.max(0, rows - shown));
        for (int i = row * columns; i < Math.min(choices.size(), (row + shown) * columns); i++) {
            var choice = choices.get(i);
            int x = LX + i % columns * 153, y = LY + (i / columns - row) * step;
            boolean on = chosen(choice.asset), hover = over(mx, my, x, y, tileW, tileH + 14);
            tile(g, choice, x, y, tileW, tileH);
            int edge = on ? NeonSkin.Tone.GOLD.color : hover ? NeonSkin.Tone.ICE.color : 0xff2b4668;
            g.renderOutline(x - 1, y - 1, tileW + 2, tileH + 2, edge);
            if (on) g.renderOutline(x - 2, y - 2, tileW + 4, tileH + 4, edge);
            text(g, NeonSkin.fit(font, choice.name, tileW), x, y + tileH + 5, on ? NeonSkin.Tone.GOLD.color : hover ? NeonSkin.BODY : NeonSkin.LABEL);
            hits.add(new Hit(x, y, tileW, tileH + 14, () -> choose(choice.asset)));
        }
        if (rows > shown) {
            int thumb = Math.max(24, LH * shown / rows);
            NeonSkin.scrollbar(g, LX + LW + 5, LY, 6, LH, LY + (LH - thumb) * row / (rows - shown), thumb);
        }
        if (mine && choices.size() == 1) {
            int y = LY + 2;
            for (String line : List.of("Choose a file, or drop", "a picture onto this", "window. Big ones are", "made smaller for you.")) text(g, line, LX + 158, y += 14, NeonSkin.LABEL);
        }
    }

    private boolean chosen(String asset) {
        if (asset.isEmpty()) return false;
        return asset.equals(view().asset) || menu && asset.startsWith("preset:") && Backgrounds39.preset(view().asset) != null;
    }

    private void tile(GuiGraphics g, Choice choice, int x, int y, int w, int h) {
        if (choice.asset.isEmpty()) {
            NeonSkin.well(g, x, y, w, h, "idle");
            int cx = x + w / 2, cy = y + h / 2, color = PictureImport.busy ? NeonSkin.OFF : NeonSkin.Tone.MINT.color;
            g.fill(cx - 11, cy - 1, cx + 11, cy + 2, color);
            g.fill(cx - 1, cy - 11, cx + 2, cy + 11, color);
        } else if (choice.asset.startsWith("preset:")) {
            // Three landscapes side by side: the player decides.
            var scenes = GachaOptions.Scene.values();
            for (int i = 0; i < scenes.length; i++) {
                int from = x + w * i / scenes.length, to = x + w * (i + 1) / scenes.length;
                BackgroundClient39.draw(g, BackgroundFraming41.thumbnail(ResonanceMenu.SCENERY + scenes[i].picture + ".png"), from, y, to - from, h, false);
            }
        } else {
            BackgroundClient39.draw(g, BackgroundFraming41.thumbnail(choice.asset), x, y, w, h, false);
            if (missing(choice.asset)) {
                g.fill(x, y + h - 14, x + w, y + h, 0xd0051020);
                text(g, BackgroundClient39.uploading ? "Sending to the server" : "Not sent: click to retry", x + 5, y + h - 11, NeonSkin.Tone.GOLD.color);
            }
        }
    }

    private void menuPreview(GuiGraphics g) {
        ResonanceMenu.preview(g, settings, name, banner, SX, SY, SW, SH);
        frame(g, SX, SY, SW, SH);
    }

    private void picturePreview(GuiGraphics g) {
        NeonSkin.heading(g, "In banner lists and the classic menu", SX, SY + 10);
        if (ResonanceMenu.gone(settings.legacy.asset)) g.fill(SX, STRIP_Y, SX + SW, STRIP_Y + STRIP_H, 0xff0a1730);
        else BackgroundClient39.draw(g, settings.legacy, SX, STRIP_Y, SW, STRIP_H, true);
        frame(g, SX, STRIP_Y, SW, STRIP_H);
        int y = STRIP_Y + STRIP_H + 24;
        NeonSkin.heading(g, "On the banner's tab in the menu", SX, y);
        text(g, "Chosen", SX + 6, y + 18, NeonSkin.LABEL);
        text(g, "Not chosen", SX + 378, y + 18, NeonSkin.LABEL);
        var pose = g.pose();
        pose.pushPose();
        pose.translate(SX, y, 0);
        pose.scale(1.1f, 1.1f, 1);
        ResonanceMenu.previewTabs(g, settings, banner);
        g.flush();
        pose.popPose();
    }

    private static void frame(GuiGraphics g, int x, int y, int w, int h) { NeonSkin.banner(g, x - 2, y - 2, w + 4, h + 4); }

    private void controls(GuiGraphics g, int mx, int my) {
        int y = SY + SH + 12;
        var view = view();
        if (menu && Backgrounds39.preset(view.asset) != null) {
            text(g, "Lake light", SX, y + 8, NeonSkin.LABEL);
            String[] names = {"Banner", "Violet", "Amber", "Teal", "Rose", "Blue"};
            for (int i = 0; i < names.length; i++) {
                var preset = Backgrounds39.PRESETS.get(i);
                int x = SX + 66 + i * 87, color = 0xff000000 | preset.glow();
                boolean on = view.asset.equals("preset:" + preset.id()), hover = over(mx, my, x, y, 82, 24);
                NeonSkin.row(g, x, y, 82, 24, NeonSkin.Tone.ICE, on || hover);
                g.fill(x + 10, y + 8, x + 18, y + 16, color);
                text(g, names[i], x + 25, y + 8, on ? NeonSkin.BODY : NeonSkin.LABEL);
                if (on) g.fill(x + 8, y + 22, x + 74, y + 24, NeonSkin.Tone.GOLD.color);
                hits.add(new Hit(x, y, 82, 24, () -> view.asset = "preset:" + preset.id()));
            }
            return;
        }
        if (menu && ResonanceMenu.scenery(view.asset) != null) {
            text(g, "Every player sees this landscape on this banner, whatever their own setting is.", SX, y + 8, NeonSkin.LABEL);
            return;
        }
        boolean moves = placed();
        text(g, "Zoom", SX, y + 8, moves ? NeonSkin.LABEL : NeonSkin.OFF);
        NeonSkin.slider(g, "lookZoom", SX + 36, y + 12, 150, (view.zoom - 100) / 100.0, NeonSkin.Tone.ICE, moves, mx, my, value -> zoom(100 + (int) Math.round(value * 100)));
        text(g, view.zoom + "%", SX + 194, y + 8, moves ? NeonSkin.BODY : NeonSkin.OFF);
        String[] fits = menu ? new String[] {"COVER", "STRETCH"} : new String[] {"COVER", "CONTAIN", "STRETCH"}, labels = menu ? new String[] {"FILL", "STRETCH"} : new String[] {"FILL", "WHOLE", "STRETCH"};
        int x = SX + SW - 84 - fits.length * 84;
        for (int i = 0; i < fits.length; i++) {
            String fit = fits[i];
            // The menu has no bars beside a picture, so "whole" fills it as well.
            boolean on = view.fit.equals(fit) || menu && i == 0 && view.fit.equals("CONTAIN");
            button(g, x + i * 84, y, 80, 24, labels[i], on ? NeonSkin.Tone.GOLD : NeonSkin.Tone.ICE, true, mx, my, () -> view.fit = fit);
        }
        button(g, SX + SW - 80, y, 80, 24, "RESET", NeonSkin.Tone.VIOLET, true, mx, my, () -> place(view, view.asset));
    }

    private void footer(GuiGraphics g, int mx, int my) {
        int y = 492;
        boolean waiting = missing(settings.modern.asset) || missing(settings.legacy.asset);
        String lost = ResonanceMenu.gone(settings.modern.asset) ? "menu background" : ResonanceMenu.gone(settings.legacy.asset) ? "banner picture" : "";
        String problem = !error.isEmpty() ? error : !lost.isEmpty() && !PictureImport.busy ? "This server no longer has the " + lost + ". Choose another one." : !PictureImport.problem.isEmpty() ? PictureImport.problem : failure();
        String line = !problem.isEmpty() ? problem
            : PictureImport.busy || BackgroundClient39.loadingFile ? "Getting your picture ready..."
            : BackgroundClient39.uploading || waiting ? "Sending your picture to the server..."
            : placed() ? reach()[0] + reach()[1] < 1 ? "Zoom in to move the picture around." : "Drag the picture to move it. Scroll over it to zoom."
            : "Players see this after you save the banner.";
        text(g, NeonSkin.fit(font, line, 560), 28, y + 10, problem.isEmpty() ? NeonSkin.LABEL : NeonSkin.Tone.RED.color);
        button(g, SX + SW - 320, y, 110, 28, "CANCEL", NeonSkin.Tone.RED, true, mx, my, this::onClose);
        button(g, SX + SW - 200, y, 200, 28, !lost.isEmpty() ? "CHOOSE A PICTURE FIRST" : waiting ? "WAITING FOR THE PICTURE" : "USE THIS LOOK", NeonSkin.Tone.MINT, !waiting, mx, my, this::use);
    }

    /** What went wrong with a picture, leaving out the messages about ordinary progress. */
    private static String failure() {
        String status = BackgroundClient39.status;
        // Servers before alpha.66 also say this when only their spare copy of the library failed.
        if (status.startsWith("Image processing/export failed") && BackgroundClient39.library.containsKey(BackgroundClient39.localId)) return "";
        for (String start : List.of("Added", "Local preview", "Uploading", "Preparing", "Choose a PNG or JPEG image...")) if (status.startsWith(start)) return "";
        return status;
    }
}
