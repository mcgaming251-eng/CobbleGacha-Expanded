package hotfixui;

import com.google.gson.*;
import java.io.*;
import java.nio.charset.StandardCharsets;
import java.util.*;
import org.joml.Matrix4f;

/** Parsed once, not per frame. No Minecraft/client classes so the asset rig can be tested independently. */
public final class BaselineMachineModel {
    public record Face(float[] vertices, float[] uv, float[] normal, float[][] uvChoices, boolean lcd) {}
    public record Cube(int group, boolean glass, boolean emissive, Face[] faces) {}
    public record Keys(float[] times, float[][] values) {
        public void sample(float time, float[] out) {
            int hi = 0;
            while (hi < times.length - 1 && time > times[hi]) hi++;
            int lo = Math.max(0, hi - 1);
            float ratio = hi == lo ? 0 : Math.clamp((time - times[lo]) / (times[hi] - times[lo]), 0, 1);
            for (int i = 0; i < 3; i++) out[i] = values[lo][i] + (values[hi][i] - values[lo][i]) * ratio;
        }
    }
    public record Group(int parent, float[] pivot, Keys[][] clips) {}
    public final Group[] groups;
    public final Cube[] cubes;
    public final boolean hasLcd;
    private final Matrix4f[] matrices;
    private final float[] position = new float[3], rotation = new float[3], scale = new float[3];

    public BaselineMachineModel(String variant) {
        try (InputStream stream = com.cobbleserverutils.machine.client.MachineModel.class.getResourceAsStream("/assets/cobbleserverutils/machines/" + variant + ".json")) {
            if (stream == null) throw new IOException("Missing machine asset: " + variant);
            JsonObject root = JsonParser.parseReader(new InputStreamReader(stream, StandardCharsets.UTF_8)).getAsJsonObject();
            groups = new Group[root.getAsJsonArray("groups").size()];
            matrices = new Matrix4f[groups.length];
            for (int i = 0; i < groups.length; i++) {
                JsonObject value = root.getAsJsonArray("groups").get(i).getAsJsonObject();
                Keys[][] clips = new Keys[8][3];
                for (int c = 0; c < 8; c++) {
                    JsonObject clip = value.getAsJsonObject(c == 0 ? "idle" : "dispense"+(c-1));
                    String[] channels = {"position", "rotation", "scale"};
                    for (int j = 0; j < 3; j++) {
                        JsonArray keys = clip.getAsJsonArray(channels[j]);
                        if (keys == null) continue;
                        float[] times = new float[keys.size()]; float[][] values = new float[keys.size()][];
                        for (int k = 0; k < keys.size(); k++) {
                            JsonArray key = keys.get(k).getAsJsonArray();
                            times[k] = key.get(0).getAsFloat(); values[k] = floats(key.get(1).getAsJsonArray());
                        }
                        clips[c][j] = new Keys(times, values);
                    }
                }
                groups[i] = new Group(value.get("parent").getAsInt(), floats(value.getAsJsonArray("pivot")), clips);
                if (groups[i].parent >= i) throw new IOException("Machine rig parent must precede child");
                matrices[i] = new Matrix4f();
            }
            List<Cube> result = new ArrayList<>();
            for (JsonElement element : root.getAsJsonArray("cubes")) {
                JsonObject value = element.getAsJsonObject(); List<Face> faces = new ArrayList<>();
                for (JsonElement f : value.getAsJsonArray("faces")) {
                    JsonObject face = f.getAsJsonObject();
                    faces.add(new Face(floats(face.getAsJsonArray("vertices")), floats(face.getAsJsonArray("uv")), floats(face.getAsJsonArray("normal")), face.has("uvChoices") ? java.util.stream.StreamSupport.stream(face.getAsJsonArray("uvChoices").spliterator(),false).map(v -> floats(v.getAsJsonArray())).toArray(float[][]::new) : null, face.has("lcd") && face.get("lcd").getAsBoolean()));
                }
                result.add(new Cube(value.get("group").getAsInt(), value.get("glass").getAsBoolean(), value.get("emissive").getAsBoolean(), faces.toArray(Face[]::new)));
            }
            cubes = result.toArray(Cube[]::new);
            hasLcd = result.stream().anyMatch(c -> Arrays.stream(c.faces()).anyMatch(Face::lcd));
        } catch (IOException e) { throw new IllegalStateException("Cannot load machine model", e); }
    }
    private static float[] floats(JsonArray array) {
        float[] result = new float[array.size()];
        for (int i = 0; i < result.length; i++) result[i] = array.get(i).getAsFloat();
        return result;
    }
    public Matrix4f[] animate(boolean opening, float seconds) { return animate(opening,seconds,6); }
    public Matrix4f[] animate(boolean opening, float seconds, int pick) {
        for (int i = 0; i < groups.length; i++) {
            Group g = groups[i]; Keys[] clip = g.clips[opening ? 1+Math.clamp(pick,0,6) : 0];
            Arrays.fill(position, 0); Arrays.fill(rotation, 0); Arrays.fill(scale, 1);
            if (clip[0] != null) clip[0].sample(seconds, position);
            if (clip[1] != null) clip[1].sample(seconds, rotation);
            if (clip[2] != null) clip[2].sample(seconds, scale);
            Matrix4f matrix = matrices[i];
            if (g.parent < 0) matrix.identity(); else matrix.set(matrices[g.parent]);
            float[] p = g.pivot; float radians = (float) Math.PI / 180;
            matrix.translate(p[0] + position[0] / 16, p[1] + position[1] / 16, p[2] + position[2] / 16)
                .rotateZ(rotation[2] * radians).rotateY(rotation[1] * radians).rotateX(rotation[0] * radians)
                .scale(scale[0], scale[1], scale[2]).translate(-p[0], -p[1], -p[2]);
        }
        return matrices;
    }
}
