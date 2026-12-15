package com.cobbleserverutils.banner;

import com.google.gson.Gson;
import java.nio.charset.StandardCharsets;
import java.util.*;

/** Versioned, independently saved appearance choices for the two banner layouts. */
public final class Backgrounds39 {
    public static final Gson JSON = new Gson();
    public static final String TOKEN = "cobblegacha39:";
    public static final int MAX_BYTES = 2 * 1024 * 1024, CHUNK_BYTES = 16384;
    public record Preset(String id, String name, int tint, int glow) {}
    public static final List<Preset> PRESETS = List.of(
        new Preset("observatory", "Celestial / Original", 0xffffff, 0x9adfee),
        new Preset("moonlight", "Moonlight / Violet", 0xd4b9ff, 0xc1a2ff),
        new Preset("solar", "Solar / Amber", 0xffd29c, 0xffdf9b),
        new Preset("verdant", "Verdant / Teal", 0xa8ffd2, 0x8ce8bf),
        new Preset("rose", "Rose / Twilight", 0xffb5d0, 0xffb4d5),
        new Preset("glacial", "Glacial / Blue", 0xb1e4ff, 0x9be4ff));
    public static final class View {
        public String asset = "preset:observatory", fit = "COVER";
        public int focusX = 50, focusY = 50, zoom = 100;
        public boolean effects = true;
        public View copy() { return JSON.fromJson(JSON.toJson(this), View.class); }
    }
    public static final class Settings {
        public View modern = new View(), legacy = new View();
        public String animation = "COSMIC";
        public Settings() { legacy.asset = "cobbleserverutils:textures/gui/banner_standard.png"; }
        public Settings copy() { return JSON.fromJson(JSON.toJson(this), Settings.class); }
    }
    public record Image(String id, String name, int width, int height, int bytes) {}
    public record Crop(double u, double v, double width, double height) {}
    private Backgrounds39() {}

    public static Preset preset(String asset) {
        if (asset == null || !asset.startsWith("preset:")) return null;
        return PRESETS.stream().filter(p -> asset.equals("preset:" + p.id())).findFirst().orElse(null);
    }
    public static View validate(View view) {
        if (view == null || view.asset == null || view.asset.length() > 300)
            throw new IllegalArgumentException("Choose a valid background.");
        if (preset(view.asset) == null && !view.asset.matches("upload:[a-f0-9]{64}")
                && !view.asset.matches("[a-z0-9_.-]+:[a-z0-9_/.-]+\\.png"))
            throw new IllegalArgumentException("Unknown background selection.");
        if (view.asset.contains("..")) throw new IllegalArgumentException("Invalid background texture.");
        if (!Set.of("COVER", "CONTAIN", "STRETCH").contains(view.fit))
            throw new IllegalArgumentException("Unknown image fit.");
        view.focusX = Math.max(0, Math.min(100, view.focusX));
        view.focusY = Math.max(0, Math.min(100, view.focusY));
        view.zoom = Math.max(100, Math.min(200, view.zoom));
        return view;
    }
    public static Settings validate(Settings settings) {
        if (settings == null) throw new IllegalArgumentException("Missing background settings.");
        validate(settings.modern); validate(settings.legacy);
        if(settings.animation==null)settings.animation="COSMIC";
        if(!Set.of("COSMIC","PACK","FORGE","CONSTELLATION","ASTRAL").contains(settings.animation))throw new IllegalArgumentException("Unknown pull animation.");
        return settings;
    }
    public static String encode(Settings settings) {
        return Base64.getUrlEncoder().withoutPadding().encodeToString(JSON.toJson(validate(settings)).getBytes(StandardCharsets.UTF_8));
    }
    public static Settings decode(String encoded) {
        if (encoded.length() > 4096) throw new IllegalArgumentException("Background settings are too large.");
        try { return validate(JSON.fromJson(new String(Base64.getUrlDecoder().decode(encoded), StandardCharsets.UTF_8), Settings.class)); }
        catch (RuntimeException exception) { throw new IllegalArgumentException("Invalid background settings.", exception); }
    }
    public static String token(View view) {
        return TOKEN + Base64.getUrlEncoder().withoutPadding().encodeToString(JSON.toJson(validate(view)).getBytes(StandardCharsets.UTF_8));
    }
    public static View fromToken(String token) {
        if (token == null || !token.startsWith(TOKEN) || token.length() > 2048) return null;
        try { return validate(JSON.fromJson(new String(Base64.getUrlDecoder().decode(token.substring(TOKEN.length())), StandardCharsets.UTF_8), View.class)); }
        catch (RuntimeException exception) { throw new IllegalArgumentException("Invalid legacy background.", exception); }
    }
    public static Settings read(Properties properties, String bannerId) {
        Settings settings = new Settings(); String prefix = "banner." + bannerId + ".";
        settings.animation = properties.getProperty(prefix + "animation", "COSMIC");
        if(!Set.of("COSMIC","PACK","FORGE","CONSTELLATION","ASTRAL").contains(settings.animation))settings.animation="COSMIC";
        String texture = properties.getProperty(prefix + "texture", settings.legacy.asset);
        try { settings.legacy = texture.startsWith(TOKEN) ? fromToken(texture) : settings.legacy; settings.legacy.asset = texture.startsWith(TOKEN) ? settings.legacy.asset : texture; }
        catch (RuntimeException ignored) {}
        for (String scope : List.of("modern", "legacy")) {
            String raw = properties.getProperty(prefix + "background." + scope);
            if (raw == null) continue;
            try { View view = validate(JSON.fromJson(raw, View.class)); if (scope.equals("modern")) settings.modern = view; else settings.legacy = view; }
            catch (RuntimeException ignored) {}
        }
        return settings;
    }
    public static void saveLines(List<String> lines, String[] payload) {
        String encoded = null;
        for (String part : payload) if (part.startsWith("BACKGROUND39=")) encoded = part.substring(13);
        if (encoded == null) return;
        Settings settings = decode(encoded);
        String id = payload[1];
        if (payload[0].equals("CREATEFULL")) {
            for (String line : lines) if (line.startsWith("banner.") && line.contains(".name="))
                id = line.substring(7, line.indexOf(".name="));
        }
        if (id == null || !id.matches("[a-z0-9_-]+")) throw new IllegalArgumentException("Invalid banner identifier.");
        String prefix = "banner." + id + ".";
        // Older background editors omit this field; preserve a banner's existing choice.
        var supplied=com.google.gson.JsonParser.parseString(new String(Base64.getUrlDecoder().decode(encoded),StandardCharsets.UTF_8)).getAsJsonObject();
        if(supplied.has("animation"))set(lines, prefix + "animation", settings.animation);
        set(lines, prefix + "background.modern", JSON.toJson(settings.modern));
        set(lines, prefix + "background.legacy", JSON.toJson(settings.legacy));
        set(lines, prefix + "texture", token(settings.legacy));
    }
    private static void set(List<String> lines, String key, String value) {
        lines.removeIf(line -> line.startsWith(key + "=")); lines.add(key + "=" + value);
    }
    public static Crop cover(int sw, int sh, int dw, int dh, int focusX, int focusY) {
        return cover(sw,sh,dw,dh,focusX,focusY,100);
    }
    public static Crop cover(int sw, int sh, int dw, int dh, int focusX, int focusY, int zoom) {
        double scale = Math.max(dw / (double) sw, dh / (double) sh);
        scale *= Math.max(100,Math.min(200,zoom))/100d;
        double width = dw / scale, height = dh / scale;
        return new Crop((sw-width)*Math.max(0,Math.min(100,focusX))/100d,
                        (sh-height)*Math.max(0,Math.min(100,focusY))/100d, width, height);
    }
}
