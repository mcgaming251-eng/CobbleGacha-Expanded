package com.cobbleserverutils.machine.client;

import com.google.gson.*;
import java.io.*;
import java.nio.charset.StandardCharsets;
import java.util.*;
import org.joml.Matrix4f;

/** Parsed once, not per frame. No Minecraft/client classes so the asset rig can be tested independently. */
public final class MachineModel {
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
    public record DrawFace(Face source,float[] uv,float[][] choices) {}
    public record DrawCube(Cube source,int phase,DrawFace[] faces) {}
    /** Pass order and original cube order are retained, including translucent surfaces. */
    public final DrawCube[][] passes;
    private static final class ClipFrame {
        final Matrix4f[] matrices;final boolean[] changing;float time=Float.NaN;
        ClipFrame(int count){matrices=new Matrix4f[count];changing=new boolean[count];for(int i=0;i<count;i++)matrices[i]=new Matrix4f();}
    }
    private final ClipFrame[] frames=new ClipFrame[8];
    private final float[] position = new float[3], rotation = new float[3], scale = new float[3];

    public MachineModel(String variant) {
        try (InputStream stream = MachineModel.class.getResourceAsStream("/assets/cobbleserverutils/machines/" + variant + ".json")) {
            if (stream == null) throw new IOException("Missing machine asset: " + variant);
            JsonObject root = JsonParser.parseReader(new InputStreamReader(stream, StandardCharsets.UTF_8)).getAsJsonObject();
            groups = new Group[root.getAsJsonArray("groups").size()];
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
            passes=compilePasses();
            for(int c=0;c<frames.length;c++){
                var frame=frames[c]=new ClipFrame(groups.length);
                for(int i=0;i<groups.length;i++){
                    var group=groups[i];boolean varying=false;
                    for(var keys:group.clips[c])if(keys!=null)for(int k=1;k<keys.values.length;k++)if(!Arrays.equals(keys.values[0],keys.values[k]))varying=true;
                    frame.changing[i]=varying||(group.parent>=0&&frame.changing[group.parent]);
                    transform(frame,c,i,0);
                }
            }
        } catch (IOException e) { throw new IllegalStateException("Cannot load machine model", e); }
    }
    private static float[] floats(JsonArray array) {
        float[] result = new float[array.size()];
        for (int i = 0; i < result.length; i++) result[i] = array.get(i).getAsFloat();
        return result;
    }
    public Matrix4f[] animate(boolean opening, float seconds) { return animate(opening,seconds,6); }
    public Matrix4f[] animate(boolean opening, float seconds, int pick) {
        int clip=opening?1+Math.clamp(pick,0,6):0;var frame=frames[clip];
        // Idle machines share the exact same render time; no animation-rate reduction is used.
        if(Float.floatToIntBits(frame.time)==Float.floatToIntBits(seconds))return frame.matrices;
        for(int i=0;i<groups.length;i++)if(frame.changing[i])transform(frame,clip,i,seconds);
        frame.time=seconds;return frame.matrices;
    }
    private void transform(ClipFrame frame,int clipIndex,int index,float seconds){
        Group g=groups[index];Keys[] clip=g.clips[clipIndex];
        Arrays.fill(position,0);Arrays.fill(rotation,0);Arrays.fill(scale,1);
        if(clip[0]!=null)clip[0].sample(seconds,position);
        if(clip[1]!=null)clip[1].sample(seconds,rotation);
        if(clip[2]!=null)clip[2].sample(seconds,scale);
        Matrix4f matrix=frame.matrices[index];if(g.parent<0)matrix.identity();else matrix.set(frame.matrices[g.parent]);
        float[] p=g.pivot;float radians=(float)Math.PI/180;
        matrix.translate(p[0]+position[0]/16,p[1]+position[1]/16,p[2]+position[2]/16)
            .rotateZ(rotation[2]*radians).rotateY(rotation[1]*radians).rotateX(rotation[0]*radians)
            .scale(scale[0],scale[1],scale[2]).translate(-p[0],-p[1],-p[2]);
    }
    private DrawCube[][] compilePasses(){
        DrawCube[][] result=new DrawCube[hasLcd?4:3][];
        for(int pass=0;pass<result.length;pass++){
            List<DrawCube> draw=new ArrayList<>();
            for(int phase=0;phase<cubes.length;phase++){
                var cube=cubes[phase];if(pass!=3&&(cube.glass?1:cube.emissive?2:0)!=pass)continue;if(pass==3&&!cube.emissive)continue;
                List<DrawFace> faces=new ArrayList<>();
                for(var face:cube.faces){
                    if(face.lcd!=(pass==3))continue;
                    float[][] choices=null;
                    if(face.uvChoices!=null){choices=new float[face.uvChoices.length][];for(int i=0;i<choices.length;i++)choices[i]=face.lcd?lcd(face.uvChoices[i]):face.uvChoices[i];}
                    faces.add(new DrawFace(face,face.lcd?lcd(face.uv):face.uv,choices));
                }
                if(!faces.isEmpty())draw.add(new DrawCube(cube,phase,faces.toArray(DrawFace[]::new)));
            }
            result[pass]=draw.toArray(DrawCube[]::new);
        }
        return result;
    }
    private static float[] lcd(float[] uv){
        float left=Math.min(uv[0],uv[2]),right=Math.max(uv[0],uv[2]),top=Math.min(uv[1],uv[5]),bottom=Math.max(uv[1],uv[5]);
        float[] result=new float[8];for(int i=0;i<4;i++){result[i*2]=(uv[i*2]-left)/(right-left)*.5f;result[i*2+1]=(uv[i*2+1]-top)/(bottom-top);}return result;
    }
}
