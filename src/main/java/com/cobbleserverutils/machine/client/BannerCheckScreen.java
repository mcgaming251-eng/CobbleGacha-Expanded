package com.cobbleserverutils.machine.client;

import com.cobbleserverutils.client.NeonSkin;
import com.cobbleserverutils.machine.BannerCheck;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import java.util.List;

/** The report of the banner check: every problem with the way to repair it. */
public final class BannerCheckScreen extends AdminScreenBase {
    private static final int TOP = 112, BOTTOM = 458, LEFT = 26, WIDE = 896, TEXT = WIDE - 110;
    private final String banner;
    private final List<BannerCheck.Finding> found;
    private final boolean editor;
    private int scroll;

    private BannerCheckScreen(Screen parent, String banner, List<BannerCheck.Finding> found, boolean editor) {
        super("BANNER CHECK", parent);
        this.banner = banner.isBlank() ? "New banner" : banner;
        this.found = found;
        this.editor = editor;
        message = editor ? "This looked at what is in the editor now, including changes you have not saved."
                : "To repair the banner, select it and press Edit. Check banner in there looks again at any time.";
    }

    public static void show(String banner, List<BannerCheck.Finding> found, boolean editor) {
        var mc = Minecraft.getInstance();
        mc.setScreen(new BannerCheckScreen(mc.screen instanceof BannerCheckScreen open ? open.parent : mc.screen, banner, found, editor));
    }

    @Override protected String subtitle() { return banner; }

    @Override protected void layout() {
        button(712, 498, 220, editor ? "Back to editor" : "Close", "Return to the banner editor.", this::onClose);
    }

    private static NeonSkin.Tone tone(BannerCheck.Level level) {
        return switch (level) { case ERROR -> NeonSkin.Tone.RED; case WARNING -> NeonSkin.Tone.GOLD; case TIP -> NeonSkin.Tone.ICE; };
    }
    private static String label(BannerCheck.Level level) { return switch (level) { case ERROR -> "Must fix"; case WARNING -> "Warning"; case TIP -> "Tip"; }; }

    private String summary() {
        int errors = (int) found.stream().filter(f -> f.level() == BannerCheck.Level.ERROR).count(), others = found.size() - errors;
        if (found.isEmpty()) return "Everything looks good. This banner is ready.";
        if (errors == 0) return "No errors. " + (others == 1 ? "One thing is" : others + " things are") + " worth a look.";
        return (errors == 1 ? "One problem stops" : errors + " problems stop") + " this banner from working"
                + (others == 0 ? "." : ", and " + (others == 1 ? "one more thing is" : others + " more things are") + " worth a look.");
    }

    private int height(BannerCheck.Finding finding) {
        return 22 + 11 * (font.split(Component.literal(finding.title()), TEXT).size() + font.split(Component.literal("Fix: " + finding.fix()), TEXT).size());
    }
    private int total() { return found.stream().mapToInt(f -> height(f) + 7).sum(); }
    private int most() { return Math.max(0, total() - (BOTTOM - TOP)); }

    @Override protected void draw(GuiGraphics g) {
        var worst = found.isEmpty() ? NeonSkin.Tone.MINT : tone(found.getFirst().level());
        NeonSkin.card(g, LEFT, 72, WIDE + 12, 32, worst);
        NeonSkin.heading(g, summary(), LEFT + 14, 84, worst.color);
        if (found.isEmpty()) {
            g.drawString(font, "Every rarity has rewards, all of them can be given, and the banner can run.", LEFT + 14, TOP + 12, NeonSkin.BODY, false);
            return;
        }
        scroll = Math.clamp(scroll, 0, most());
        g.flush();
        g.enableScissor((int) Math.floor(LEFT * scale), (int) Math.floor(TOP * scale), (int) Math.ceil((LEFT + WIDE) * scale), (int) Math.ceil(BOTTOM * scale));
        int y = TOP - scroll;
        for (var finding : found) {
            int tall = height(finding);
            var tone = tone(finding.level());
            NeonSkin.card(g, LEFT, y, WIDE, tall, tone);
            g.drawString(font, label(finding.level()), LEFT + 14, y + 9, tone.color, false);
            int line = y + 9;
            for (var part : font.split(Component.literal(finding.title()), TEXT)) { g.drawString(font, part, LEFT + 86, line, NeonSkin.BODY, false); line += 11; }
            line += 3;
            for (var part : font.split(Component.literal("Fix: " + finding.fix()), TEXT)) { g.drawString(font, part, LEFT + 86, line, NeonSkin.Tone.MINT.color, false); line += 11; }
            y += tall + 7;
        }
        g.flush();
        g.disableScissor();
        if (most() > 0) {
            int tall = BOTTOM - TOP, thumb = Math.max(24, tall * tall / total());
            NeonSkin.scrollbar(g, LEFT + WIDE + 4, TOP, 8, tall, TOP + (tall - thumb) * scroll / most(), thumb);
        }
    }

    @Override public boolean mouseScrolled(double x, double y, double dx, double dy) {
        scroll = Math.clamp(scroll - (int) Math.round(dy * 24), 0, most());
        return true;
    }
}
