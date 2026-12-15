package com.cobbleserverutils.client;

import java.util.Locale;
import java.util.Set;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;

/**
 * The Banner Schedule look, shared by every editor and admin menu: cut-corner teal buttons,
 * flat sections with a hairline top edge, corner brackets and quiet sentence-case labels.
 */
public final class ScheduleSkin {
    private ScheduleSkin() {}

    public enum Tone { NORMAL, PRIMARY, DANGER }

    public static final int INK = 0xffe1e9ea, MUTED = 0xff90a9b6, TEAL = 0xff8dd7c6, GOLD = 0xffe6ce93, ROSE = 0xffe39aa6;
    public static final int SECTION = 0xe5102433, SIDEBAR = 0xd20b1b29, HAIRLINE = 0xff294655, FRAME = 0xff4f7487;
    private static final Set<String> KEEP = Set.of("UI", "ID", "XP", "HP", "NPC", "UTC", "RTP", "GUI", "API", "JSON", "PVP", "IV", "IVS", "EV", "EVS");

    /** Picks a tone from an editor label: "> " marks a selected choice, destructive words get the rose edge. */
    public static Tone tone(String label) {
        String l = label == null ? "" : label.trim().toUpperCase(Locale.ROOT);
        if (l.startsWith("> ")) return Tone.PRIMARY;
        if (l.equals("X") || l.equals("CANCEL") || l.startsWith("DELETE") || l.equals("STOP") || l.startsWith("REMOVE") || l.contains("DISABLE") || l.startsWith("CLEAR")) return Tone.DANGER;
        return Tone.NORMAL;
    }

    /** Draws a button with its label. A leading "> " is the old selected marker: it is dropped and the button shows as primary. */
    public static void button(GuiGraphics g, int x, int y, int w, int h, String label, Tone tone, boolean enabled, boolean hover) {
        String text = label == null ? "" : label;
        if (text.startsWith("> ")) { text = text.substring(2); tone = Tone.PRIMARY; }
        frame(g, x, y, w, h, tone, enabled, enabled && hover);
        var font = Minecraft.getInstance().font;
        String shown = font.plainSubstrByWidth(display(text), Math.max(1, w - 12));
        int colour = !enabled ? 0xff5f7380 : tone == Tone.DANGER ? (hover ? 0xfff6c3cb : 0xffe8b8c0) : INK;
        g.drawString(font, shown, x + (w - font.width(shown)) / 2, y + (h - 7) / 2, colour, false);
    }

    /** Only the button frame, for callers that draw their own content on top. */
    public static void frame(GuiGraphics g, int x, int y, int w, int h, Tone tone, boolean enabled, boolean hover) {
        boolean primary = tone == Tone.PRIMARY, danger = tone == Tone.DANGER;
        int cut = Math.max(2, Math.min(w < 50 ? 3 : 5, h / 4));
        int edge = !enabled ? 0xff334a58 : primary ? 0xff85d8cd : danger ? (hover ? 0xffe7a6b2 : 0xffa86f7e) : hover ? 0xffa4ced9 : 0xff5c8297;
        int top1, top2, bottom1;
        if (!enabled) { top1 = 0xff16242f; top2 = 0xff142230; bottom1 = 0xff0e1823; }
        else if (primary) { top1 = hover ? 0xff376b70 : 0xff294e5c; top2 = hover ? 0xff315c66 : 0xff244653; bottom1 = 0xff142e3f; }
        else if (danger) { top1 = hover ? 0xff4c2c3c : 0xff33222f; top2 = hover ? 0xff452a39 : 0xff2d1f2c; bottom1 = 0xff1a1220; }
        else { top1 = hover ? 0xff2c485d : 0xff1e3449; top2 = hover ? 0xff284357 : 0xff192f43; bottom1 = 0xff101e30; }
        g.fillGradient(x + cut, y, x + w - cut, y + h, top1, bottom1);
        g.fillGradient(x, y + cut, x + w, y + h - cut, top2, danger ? 0xff1c1422 : 0xff112333);
        g.fill(x + cut, y, x + w - cut, y + 1, edge); g.fill(x + cut, y + h - 1, x + w - cut, y + h, edge);
        g.fill(x, y + cut, x + 1, y + h - cut, edge); g.fill(x + w - 1, y + cut, x + w, y + h - cut, edge);
        for (int i = 0; i < cut; i++) {
            g.fill(x + i, y + cut - i, x + i + 1, y + cut - i + 1, edge); g.fill(x + w - i - 1, y + cut - i, x + w - i, y + cut - i + 1, edge);
            g.fill(x + i, y + h - cut + i - 1, x + i + 1, y + h - cut + i, edge); g.fill(x + w - i - 1, y + h - cut + i - 1, x + w - i, y + h - cut + i, edge);
        }
        if (!enabled) return;
        if (h >= 16) { g.fill(x + cut + 3, y + 3, x + w - cut - 3, y + 4, 0x486eb9c5); g.fill(x + cut + 3, y + h - 4, x + w - cut - 3, y + h - 3, 0x303d647d); }
        if (primary && w >= 80) {
            double phase = (net.minecraft.Util.getMillis() % 14000) / 14000.0;
            int spark = x + cut + 3 + (int) ((w - 2 * cut - 12) * phase), glow = (int) (40 * Math.sin(phase * Math.PI));
            g.fill(spark, y + 3, spark + 9, y + 4, (glow << 24) | 0xc9f5e4);
        }
        if (w >= 80) {
            int length = Math.min(24, w / 5);
            g.fill(x + cut + 2, y, x + cut + 2 + length, y + 2, primary ? 0xffb6eddb : danger ? 0xffd9a3ae : 0xff9cbed0);
            g.fill(x + w - cut - length - 2, y + h - 2, x + w - cut - 2, y + h, primary ? 0xffdbc793 : danger ? 0xff9a6372 : 0xff7298af);
        }
    }

    /** A flat schedule section: dark fill, hairline top edge and soft corner brackets. */
    public static void section(GuiGraphics g, int x, int y, int w, int h) {
        // Small cards sit inside bigger sections, so they get a lighter fill to stay visible.
        boolean card = w < 260 && h < 180;
        g.fill(x, y, x + w, y + h, card ? 0xf0182f40 : SECTION);
        g.fill(x, y, x + w, y + 1, card ? 0xff3a5f70 : HAIRLINE);
        if (w >= 40 && h >= 30) brackets(g, x, y, w, h, FRAME);
    }

    /** Corner brackets, the trim used around schedule cards. */
    public static void brackets(GuiGraphics g, int x, int y, int w, int h, int colour) {
        int length = Math.min(12, Math.max(3, w / 5)), tall = Math.min(8, Math.max(2, h / 4));
        g.fill(x, y, x + length, y + 1, colour); g.fill(x, y, x + 1, y + tall, colour);
        g.fill(x + w - length, y, x + w, y + 1, colour); g.fill(x + w - 1, y, x + w, y + tall, colour);
        g.fill(x, y + h - 1, x + length, y + h, colour); g.fill(x, y + h - tall, x + 1, y + h, colour);
        g.fill(x + w - length, y + h - 1, x + w, y + h, colour); g.fill(x + w - 1, y + h - tall, x + w, y + h, colour);
    }

    /** All-caps editor labels read as sentence case, like the schedule. Mixed-case labels are left alone. */
    public static String display(String label) {
        if (label == null || label.isEmpty() || !label.equals(label.toUpperCase(Locale.ROOT)) || label.equals(label.toLowerCase(Locale.ROOT))) return label;
        String[] words = label.split(" ", -1);
        StringBuilder out = new StringBuilder(label.length());
        boolean first = true;
        for (int i = 0; i < words.length; i++) {
            String word = words[i];
            if (i > 0) out.append(' ');
            String bare = word.replaceAll("[^A-Z]", "");
            if (KEEP.contains(bare) || word.length() <= 1 && !first) out.append(word);
            else if (first && !bare.isEmpty()) { out.append(word.charAt(0)).append(word.substring(1).toLowerCase(Locale.ROOT)); }
            else out.append(word.toLowerCase(Locale.ROOT));
            if (!bare.isEmpty()) first = false;
        }
        return out.toString();
    }
}
