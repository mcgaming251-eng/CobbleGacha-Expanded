package com.cobbleserverutils.machine.client;

import com.cobbleserverutils.client.NeonSkin;
import com.cobbleserverutils.machine.MachineWire;
import com.cobbleserverutils.mode.BannerSetFile;
import com.cobbleserverutils.mode.CompatibleMods;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.Set;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

/** Which of the mod's own banner sets this server uses. */
public final class BannerSetsScreen extends AdminScreenBase {
    private static final int LEFT = 26, TOP = 72, COLUMNS = 3, CELL_W = 182, CELL_H = 46, STEP_X = 187, STEP_Y = 51, TICK = 17;
    private static final int PANEL_X = 594, PANEL_W = 340, PANEL_H = 386, ART_X = PANEL_X + 12, ART_W = PANEL_W - 24, ART_H = ART_W * 26 / 119;

    private MachineWire.View view;
    private boolean automatic;
    private final Set<String> on = new LinkedHashSet<>();
    private String selected = "", shown = "";
    /** The set whose restore button was pressed once. */
    private String sure = "";

    private BannerSetsScreen(Screen parent) { super("Default banners", parent); }

    public static void open() {
        var mc = Minecraft.getInstance();
        var screen = new BannerSetsScreen(mc.screen);
        mc.setScreen(screen);
        screen.send("BANNER_SETS_OPEN", "");
    }

    @Override protected String subtitle() { return "Banner sets that come with the mod. Tick the ones this server should have."; }

    private void send(String action, String value) {
        var request = new MachineWire.Request();
        request.action = action;
        request.value = value;
        waiting = true;
        sent = System.currentTimeMillis();
        MachineScreen.sender.accept(request);
    }

    void update(MachineWire.View incoming) {
        boolean saved = view == null || incoming.message.startsWith("Default banners saved.");
        view = incoming;
        waiting = false;
        message = view.message;
        if (saved) reset();
        if (set(selected) == null) selected = view.sets.stream().filter(row -> row.on).map(row -> row.id).findFirst().orElse("vanilla");
        init();
    }

    private void reset() {
        automatic = view.automatic;
        on.clear();
        for (var row : view.sets) if (row.on) on.add(row.id);
    }

    private boolean changed() {
        if (view == null) return false;
        if (automatic != view.automatic) return true;
        return !automatic && view.sets.stream().anyMatch(row -> row.on != on.contains(row.id));
    }

    private static BannerSetFile.Set set(String id) { return BannerSetFile.all().stream().filter(set -> set.id().equals(id)).findFirst().orElse(null); }
    private MachineWire.BannerSet row(String id) { return view == null ? null : view.sets.stream().filter(row -> row.id.equals(id)).findFirst().orElse(null); }

    private static String modName(BannerSetFile.Set set) {
        if (set.mod().equals("minecraft")) return "Minecraft";
        return CompatibleMods.ALL.stream().filter(mod -> mod.id().equals(set.mod())).map(CompatibleMods.Info::name).findFirst().orElse(set.mod());
    }

    private static String banners(int many) { return many + (many == 1 ? " banner" : " banners"); }

    // ------------------------------------------------------------------ the controls

    @Override protected void layout() {
        var sets = BannerSetFile.all();
        for (int i = 0; i < sets.size(); i++) {
            var set = sets.get(i);
            int x = LEFT + i % COLUMNS * STEP_X, y = TOP + i / COLUMNS * STEP_Y;
            var row = row(set.id());
            String hint = set.about() + (row == null ? "" : !row.available ? " " + modName(set) + " is not installed on this server."
                    : row.fits ? "" : " Stays off until the gacha mode allows its rewards.");
            help.add(x, y, CELL_W, CELL_H, set.title(), hint);
        }
        if (view == null) {
            button(786, 490, 132, "Back", this::onClose);
            return;
        }
        button(LEFT, 490, 170, automatic ? "Automatic: on" : "Automatic: off", "While this is on, the server uses every set whose mod is installed, and follows along when mods come and go.", () -> {
            automatic = !automatic;
            if (automatic) {
                on.clear();
                for (var row : view.sets) if (row.available) on.add(row.id);
            }
            touched();
        });
        var row = row(selected);
        boolean asked = sure.equals(selected);
        var restore = button(LEFT + 182, 490, 170, asked ? "Yes, restore it" : "Restore this set",
                "Brings back the banners of the selected set that were deleted, and undoes every change made to the others.", () -> {
            if (!sure.equals(selected)) {
                sure = selected;
                message = "This undoes your changes to the banners of " + set(selected).title() + ". Press again to do it.";
                init();
                return;
            }
            sure = "";
            send("BANNER_SETS_RESTORE", selected);
        });
        restore.active = row != null && row.on && !changed() && row.states.stream().anyMatch(state -> state.equals("CHANGED") || state.equals("DELETED"));
        button(649, 490, 123, changed() ? "Cancel" : "Back", () -> {
            if (!changed()) {
                onClose();
                return;
            }
            reset();
            message = "";
            init();
        });
        var save = button(786, 490, 148, "Save", "Adds the banners of the ticked sets and takes away those of the others. Banners you changed are kept.",
                () -> send("BANNER_SETS_SAVE", automatic ? "AUTO" : String.join(",", on)));
        save.active = changed();
    }

    private void touched() {
        sure = "";
        message = changed() ? "Not saved yet." : "";
        init();
    }

    private void toggle(MachineWire.BannerSet row) {
        // Choosing by hand starts from what is ticked now.
        automatic = false;
        if (!on.remove(row.id)) on.add(row.id);
        touched();
    }

    @Override public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (super.mouseClicked(mouseX, mouseY, button)) return true;
        if (button != 0 || view == null || waiting) return false;
        double x = mouseX / scale, y = mouseY / scale;
        var sets = BannerSetFile.all();
        for (int i = 0; i < sets.size(); i++) {
            int left = LEFT + i % COLUMNS * STEP_X, top = TOP + i / COLUMNS * STEP_Y;
            if (x < left || x >= left + CELL_W || y < top || y >= top + CELL_H) continue;
            NeonSkin.clicked();
            var row = row(sets.get(i).id());
            if (!selected.equals(row.id)) sure = "";
            selected = row.id;
            shown = "";
            if (row.available && x >= left + CELL_W - TICK - 14) toggle(row);
            else init();
            return true;
        }
        String banner = bannerAt(x, y);
        if (banner.isEmpty()) return false;
        shown = banner;
        return true;
    }

    // ------------------------------------------------------------------ the drawing

    private static int rowHeight(int banners) { return Math.min(14, 206 / Math.max(1, (banners + 1) / 2)); }
    private static final int LIST_Y = TOP + 172;

    private String bannerAt(double x, double y) {
        var set = set(selected);
        if (set == null || x < ART_X || x >= ART_X + ART_W || y < LIST_Y) return "";
        int each = rowHeight(set.banners().size()), rows = (set.banners().size() + 1) / 2, line = (int) ((y - LIST_Y) / each);
        int at = line + (x < ART_X + ART_W / 2 ? 0 : rows);
        return line < rows && at < set.banners().size() ? set.banners().get(at).id() : "";
    }

    static void logo(GuiGraphics graphics, String id, String name, int x, int y, int size) {
        var minecraft = Minecraft.getInstance();
        if (id.equals("minecraft")) {
            graphics.pose().pushPose();
            graphics.pose().translate(x, y, 0);
            graphics.pose().scale(size / 16f, size / 16f, 1);
            graphics.renderItem(new ItemStack(Items.GRASS_BLOCK), 0, 0);
            graphics.pose().popPose();
            return;
        }
        var texture = ResourceLocation.fromNamespaceAndPath("cobblegacha_astral", "textures/mods/" + id + ".png");
        // Evo Waifu Companions brings its own logo along.
        if (id.equals(com.cobbleserverutils.mode.CompanionRewards.EVO)) texture = ResourceLocation.fromNamespaceAndPath(id, "textures/item/evowaifu_logo.png");
        if (minecraft.getResourceManager().getResource(texture).isPresent()) {
            NeonSkin.picture(graphics, texture, x, y, size);
            return;
        }
        NeonSkin.well(graphics, x, y, size, size, "idle");
        String letter = name.isEmpty() ? "?" : name.substring(0, 1);
        graphics.drawString(minecraft.font, letter, x + (size - minecraft.font.width(letter)) / 2 + 1, y + (size - 7) / 2, NeonSkin.BODY, false);
    }

    @Override protected void draw(GuiGraphics g) {
        if (view == null) return;
        double mouseX = minecraft.mouseHandler.xpos() * width / minecraft.getWindow().getScreenWidth() / scale, mouseY = minecraft.mouseHandler.ypos() * height / minecraft.getWindow().getScreenHeight() / scale;
        var sets = BannerSetFile.all();
        for (int i = 0; i < sets.size(); i++) {
            int x = LEFT + i % COLUMNS * STEP_X, y = TOP + i / COLUMNS * STEP_Y;
            cell(g, sets.get(i), x, y, mouseX >= x && mouseX < x + CELL_W && mouseY >= y && mouseY < y + CELL_H);
        }
        panel(g, bannerAt(mouseX, mouseY));
        if (view.shared) text(g, "These banners are shared with your other servers.", LEFT + 364, 498, 0xffd9ad96, 250);
    }

    private void cell(GuiGraphics g, BannerSetFile.Set set, int x, int y, boolean hover) {
        var row = row(set.id());
        if (row == null) return;
        boolean ticked = on.contains(set.id()), chosen = selected.equals(set.id());
        NeonSkin.row(g, x, y, CELL_W, CELL_H, ticked ? NeonSkin.Tone.MINT : NeonSkin.Tone.ICE, chosen || hover && row.available);
        logo(g, set.mod(), modName(set), x + 9, y + 7, 31);
        int room = CELL_W - 48 - TICK - 16;
        fitted(g, modName(set), x + 48, y + 10, row.available ? room : room + TICK + 8, NeonSkin.BODY);
        String under = !row.available ? "Not installed" : !row.fits ? "Off in this mode" : set.title();
        fitted(g, under, x + 48, y + 26, room, row.available && !row.fits ? NeonSkin.Tone.GOLD.color : NeonSkin.LABEL);
        if (!row.available) {
            g.pose().pushPose();
            // The block on the vanilla card and item logos are drawn in front of plain shapes.
            g.pose().translate(0, 0, 200);
            g.fill(x + 1, y + 1, x + CELL_W - 1, y + CELL_H - 1, 0xa80a1428);
            g.pose().popPose();
            return;
        }
        int left = x + CELL_W - TICK - 10, top = y + (CELL_H - TICK) / 2;
        NeonSkin.well(g, left, top, TICK, TICK, ticked ? "focus" : "idle");
        if (ticked) tick(g, left + 4, top + 5, NeonSkin.Tone.MINT.color);
    }

    /** A little smaller when it is long, and cut off only when that is not enough. */
    private void fitted(GuiGraphics g, String text, int x, int y, int room, int color) {
        float size = Math.max(.72f, Math.min(1, room / (float) font.width(text)));
        g.pose().pushPose();
        g.pose().translate(x, y + (1 - size) * 4, 0);
        g.pose().scale(size, size, 1);
        g.drawString(font, NeonSkin.fit(font, text, Math.round(room / size) + 1), 0, 0, color, false);
        g.pose().popPose();
    }

    private static void tick(GuiGraphics g, int x, int y, int color) {
        for (int i = 0; i < 4; i++) g.fill(x + i, y + 3 + i, x + i + 1, y + 5 + i, color);
        for (int i = 0; i < 6; i++) g.fill(x + 3 + i, y + 6 - i, x + 4 + i, y + 8 - i, color);
    }

    private void panel(GuiGraphics g, String hovered) {
        var set = set(selected);
        var row = row(selected);
        NeonSkin.panel(g, PANEL_X, TOP, PANEL_W, PANEL_H);
        if (set == null || row == null) return;
        String picture = !hovered.isEmpty() ? hovered : !shown.isEmpty() ? shown : set.banners().getFirst().id();
        var art = ResourceLocation.fromNamespaceAndPath("cobbleserverutils", "textures/gui/banners/" + picture + ".png");
        com.mojang.blaze3d.systems.RenderSystem.enableBlend();
        g.blit(art, ART_X, TOP + 12, ART_W, ART_H, 0, 0, 952, 208, 952, 208);
        String name = set.banners().stream().filter(banner -> banner.id().equals(picture)).map(BannerSetFile.Banner::name).findFirst().orElse("");
        g.fill(ART_X, TOP + ART_H - 6, ART_X + ART_W, TOP + ART_H + 12, 0x9004091b);
        NeonSkin.heading(g, name, ART_X + 8, TOP + ART_H - 1);

        int y = TOP + ART_H + 22;
        NeonSkin.bigHeading(g, set.title(), ART_X, y, Math.min(1.25f, ART_W / (float) Math.max(1, NeonSkin.headingWidth(set.title()))));
        long here = row.states.stream().filter(state -> state.equals("HERE") || state.equals("CHANGED")).count(), waiting = count(row, "WAITING");
        String state = !row.available ? modName(set) + " is not installed on this server."
                : here == 0 ? banners(set.banners().size()) + ", none on this server." : here + " of " + banners(set.banners().size()) + " on this server.";
        g.drawString(font, NeonSkin.fit(font, state, ART_W), ART_X, y + 17, row.available ? NeonSkin.Tone.MINT.color : NeonSkin.Tone.GOLD.color, false);
        y += 31;
        int lines = 0;
        for (var line : font.split(Component.literal(set.about()), ART_W)) {
            if (lines++ == 2) break;
            g.drawString(font, line, ART_X, y, NeonSkin.LABEL, false);
            y += 11;
        }
        var all = set.banners();
        int each = rowHeight(all.size()), rows = (all.size() + 1) / 2, half = ART_W / 2;
        for (int i = 0; i < all.size(); i++) {
            int x = ART_X + (i < rows ? 0 : half), v = LIST_Y + i % rows * each;
            String is = i < row.states.size() ? row.states.get(i) : "";
            int color = switch (is) {
                case "HERE" -> NeonSkin.Tone.MINT.color;
                case "CHANGED" -> NeonSkin.Tone.GOLD.color;
                case "DELETED" -> 0xffe08a94;
                default -> 0xff5d6c86;
            };
            if (all.get(i).id().equals(picture)) g.fill(x - 2, v - 1, x + half - 6, v + each - 1, 0x304fc8e8);
            g.fill(x + 1, v + 2, x + 5, v + 6, color);
            g.drawString(font, NeonSkin.fit(font, all.get(i).name(), half - 18), x + 10, v, is.isEmpty() || is.equals("WAITING") ? NeonSkin.LABEL : NeonSkin.BODY, false);
        }
        var notes = new ArrayList<String>();
        if (count(row, "CHANGED") > 0) notes.add(count(row, "CHANGED") + " changed by you");
        if (count(row, "DELETED") > 0) notes.add(count(row, "DELETED") + " deleted");
        if (waiting > 0) notes.add(waiting + (waiting == 1 ? " waits" : " wait") + " for rewards this server lacks");
        if (!notes.isEmpty()) g.drawString(font, NeonSkin.fit(font, String.join(", ", notes) + ".", ART_W), ART_X, TOP + PANEL_H - 15, NeonSkin.LABEL, false);
    }

    private static long count(MachineWire.BannerSet row, String state) { return row.states.stream().filter(state::equals).count(); }
}
