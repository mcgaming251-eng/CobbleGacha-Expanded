package com.cobbleserverutils.client;

import static java.lang.Math.PI;
import static java.lang.Math.abs;
import static java.lang.Math.exp;
import static java.lang.Math.floor;
import static java.lang.Math.hypot;
import static java.lang.Math.max;
import static java.lang.Math.min;

import java.util.Arrays;
import java.util.HashSet;
import java.util.Set;
import java.util.concurrent.CompletableFuture;
import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL20;
import org.lwjgl.opengl.GL30;

/**
 * GPT's crater, where Cosmic Capture's rewards stand: the twilight sky with falling meteors (sky.js, crater.js), the
 * block crater with its magma and crystal shards (basin.js), and his three render passes (orbit.js) with the crater,
 * the reward and the rising motes sharing one camera and one depth buffer.
 */
final class CosmicCrater {
    /** Camera distance, the height it orbits, and the reward's size (orbit.js). */
    /**
     * The reward's own render keeps depth only between 1.5 and 12 units from the camera: clip z = RANGE * depth - OFFSET.
     * Sharing the valley's range left too little precision for layers a hair apart, such as a pupil over an eye.
     */
    static final double RANGE = 13.5 / 10.5, OFFSET = 36 / 10.5;
    static final double DISTANCE = 5.45, FOCUS = .94, SIZE = .80, SCALE = .395;
    private static final double RING = 1.29;

    private CosmicCrater() {}

    private static double sat(double v) { return max(0, min(1, v)); }
    private static double smooth(double v) { double t = sat(v); return t * t * (3 - 2 * t); }

    // ------------------------------------------------------------------ the crater's blocks (basin.js)

    private record Basin(float[] data, int length, float[] lights) {}

    private static CompletableFuture<Basin> building;

    /** Starts building the crater in the background. */
    static synchronized void warm() {
        if (building == null) building = CompletableFuture.supplyAsync(() -> new Builder().build());
    }

    private static final class Builder {
        private static final double BLOCK = .28;
        private float[] data = new float[2_000_000];
        private int at;
        private final Set<Integer> molten = new HashSet<>();

        private static double hash(double x, double y) { double n = StrictMath.sin(x * 43.17 + y * 117.7) * 8389.52; return n - floor(n); }
        private static double sin(double v) { return StrictMath.sin(v); }
        private static double cos(double v) { return StrictMath.cos(v); }
        private static int key(int i, int j) { return i * 256 + j; }

        private static double height(double i, double j, double step) {
            double x = i * step, y = j * step, r = hypot(x, y), angle = StrictMath.atan2(y, x), q = hash(i, j);
            if (r < 1.48) return 0;
            if (r < 1.77 + q * .17) return -1;
            if (r < 2.04 + q * .25) return -2;
            if (r >= 13) {
                double hills = sin(x * .43 + y * .17) + cos(y * .55 - x * .14) + .56 * cos(x * .93 + y * .72);
                double rise = max(0, min(1, (r - 20) / 6));
                return -3 + floor(max(0, rise * (14 + 5 * hills + 6 * sin(angle * 9) + 3 * q)));
            }
            double ridge = 9.6 + .6 * sin(angle * 5) + .28 * cos(angle * 9);
            double slope = max(0, min(1, min((r - 4.6) / (ridge - 4.6), (13 - r) / 2.4)));
            double peak = 6.9 + 2.1 * sin(angle * 7) + 1.3 * sin(angle * 19) + 1.65 * cos(angle * 4) + 2.9 * q;
            return -3 + floor(slope * slope * peak + q * .92);
        }

        private void corner(double[] p, double material, double brightness) {
            data[at++] = (float) p[0];
            data[at++] = (float) p[1];
            data[at++] = (float) p[2];
            data[at++] = (float) material;
            data[at++] = (float) brightness;
        }

        private void quad(double[] a, double[] b, double[] c, double[] d, double material, double brightness) {
            if (at + 30 > data.length) data = Arrays.copyOf(data, data.length * 2);
            for (double[] p : new double[][] {a, b, c, a, c, d}) corner(p, material, brightness);
        }

        private double heat(int i, int j) {
            double d = 20;
            for (int u = -4; u <= 4; u++) for (int v = -4; v <= 4; v++) if (molten.contains(key(i + u, j + v))) d = min(d, u * u + v * v);
            return .45 * exp(-d * .22);
        }

        private static final int[][] SIDES = {{1, 0}, {0, 1}, {-1, 0}, {0, -1}};

        /** A stepped meteor fragment on the far lip; each layer shifts by half a block. */
        private void shard(int i, int j, int layers, int dx, int dy, int mat) {
            double base = height(i, j, BLOCK) * BLOCK, unit = BLOCK / 2;
            for (int k = 0; k < layers; k++) {
                int shift = k / 3;
                double x = i * BLOCK + dx * unit * shift, y = j * BLOCK + dy * unit * shift, w = k == layers - 1 ? unit * .5 : unit;
                double low = base + k * unit, high = base + (k + 1) * unit, material = mat + (double) k / layers;
                quad(new double[] {x - w, y - w, high}, new double[] {x + w, y - w, high}, new double[] {x + w, y + w, high},
                        new double[] {x - w, y + w, high}, material, 1);
                for (int[] side : SIDES) {
                    int u = side[0], v = side[1];
                    double ax = x + w * (u + v), ay = y + w * (v - u), bx = x + w * (u - v), by = y + w * (v + u);
                    quad(new double[] {ax, ay, low}, new double[] {bx, by, low}, new double[] {bx, by, high}, new double[] {ax, ay, high},
                            material, .7 + .15 * u - .13 * v);
                }
            }
        }

        Basin build() {
            // Branching magma channels and pools, sampled once for both the faces and the light they reflect.
            for (int i = -34; i <= 34; i++) for (int j = -34; j <= 34; j++) {
                double r = hypot(i, j) * BLOCK, a = StrictMath.atan2(j, i);
                if (r < 2.43 || r > 8.6 || height(i, j, BLOCK) > 0) continue;
                double channel = cos(8 * a + 1.4 * sin(r * 1.6 + a * 3) + .45 * sin(4 * r + a * 5));
                double pool = abs(r - 3.45 - .55 * sin(5 * a) - .29 * cos(13 * a));
                if (channel > .58 + .043 * r + .12 * hash(i, j) || pool < .37 && sin(4 * a + r) > -.44) molten.add(key(i, j));
            }
            int[][] groups = {{-14, 36, 3}, {30, 24, 5}, {32, -22, 3}, {-8, -38, 5}, {-38, 2, 3}};
            float[] lights = new float[20];
            for (int g = 0; g < 5; g++) {
                int cx = groups[g][0], cy = groups[g][1], mat = groups[g][2], i = cx, j = cy;
                for (int x = cx - 3; x <= cx + 3; x++) for (int y = cy - 3; y <= cy + 3; y++)
                    if (hypot(x, y) * BLOCK >= 10.2 && height(x, y, BLOCK) > height(i, j, BLOCK)) { i = x; j = y; }
                lights[g * 4] = (float) (i * BLOCK);
                lights[g * 4 + 1] = (float) (j * BLOCK);
                lights[g * 4 + 2] = (float) (height(i, j, BLOCK) * BLOCK + .24);
                lights[g * 4 + 3] = mat;
                int dx = abs(i) < abs(j) ? 1 : 0, dy = 1 - dx;
                if (!molten.contains(key(i, j))) shard(i, j, 7, dx, dy, mat);
                if (!molten.contains(key(i - dx, j - dy))) shard(i - dx, j - dy, 4, -dx, -dy, mat);
            }
            for (double step : new double[] {BLOCK, BLOCK * 3}) for (int i = -49; i <= 49; i++) for (int j = -49; j <= 49; j++) {
                boolean fine = step == BLOCK;
                if (!fine && max(abs(i), abs(j)) <= 16) continue;
                double x = i * step, y = j * step, r = hypot(x, y), h = height(i, j, step), q = hash(i, j), half = step / 2, top = h * BLOCK;
                boolean lava = fine && molten.contains(key(i, j));
                double rock = (r < 2.4 ? 1 : 0) + (r < 10 ? heat(i, j) : 0);
                quad(new double[] {x - half, y - half, top}, new double[] {x + half, y - half, top}, new double[] {x + half, y + half, top},
                        new double[] {x - half, y + half, top}, lava ? 2 : rock, .82 + .32 * q);
                for (int[] side : SIDES) {
                    int u = side[0], v = side[1];
                    double low = height(i + u, j + v, step);
                    if (low >= h) continue;
                    double ax = x + half * (u + v), ay = y + half * (v - u), bx = x + half * (u - v), by = y + half * (v + u), bottom = low * BLOCK;
                    quad(new double[] {ax, ay, bottom}, new double[] {bx, by, bottom}, new double[] {bx, by, top}, new double[] {ax, ay, top},
                            lava && molten.contains(key(i + u, j + v)) ? 2 : rock, (.55 + .12 * u + .08 * v) * (.8 + .4 * hash(i + h, j)));
                }
            }
            return new Basin(data, at, lights);
        }
    }

    // ------------------------------------------------------------------ programs (orbit.js)

    /** The shared camera: world point to clip space, orbiting a fixed point above the stone summit. */
    private static final String CAMERA = """
            uniform vec2 turn; uniform vec2 viewportScale; uniform float elevation; uniform float zoom;
            const vec3 right = vec3(.981, .194, 0.);
            vec4 place(vec3 surface) {
              float s = sin(elevation), c = cos(elevation);
              vec3 up = vec3(-.194*s, .981*s, c), eye = vec3(.194*c, -.981*c, s);
              vec3 framed = surface-vec3(0., 0., .94);
              float depth = 5.45-dot(framed, eye);
              return vec4(dot(framed, right)*viewportScale.x*5.45*zoom,
                dot(framed, up)*viewportScale.y*5.45*zoom-.052*depth, 1.002*depth-.16, depth);
            }
            vec3 rotate(vec3 p) { return vec3(turn.x*p.x-turn.y*p.y, turn.y*p.x+turn.x*p.y, p.z); }
            """;

    private static int basinProgram, rewardProgram, moteProgram, basinMesh, basinCount, moteMesh;
    private static final CosmicGl.Target STAGE = new CosmicGl.Target(true, false), SKY = new CosmicGl.Target(false, false);
    private static final CosmicCanvas G = new CosmicCanvas();

    private static void prepare() {
        CosmicCanvas.prepare();
        if (basinProgram != 0) return;
        warm();
        Basin basin = building.join();
        basinMesh = CosmicGl.mesh(basin.data, basin.length, 3, 2);
        basinCount = basin.length / 5;
        float[] motes = new float[24 * 6 * 5];
        int at = 0;
        for (int i = 0; i < 24; i++) {
            double angle = (i + .25 * Math.sin(i * 5.41)) * PI * 2 / 24, phase = (i * .61803399 + .13) % 1;
            for (int[] c : new int[][] {{0, 0}, {1, 0}, {1, 1}, {0, 0}, {1, 1}, {0, 1}}) {
                motes[at++] = (float) (Math.cos(angle) * RING);
                motes[at++] = (float) (Math.sin(angle) * RING);
                motes[at++] = (float) phase;
                motes[at++] = c[0];
                motes[at++] = c[1];
            }
        }
        moteMesh = CosmicGl.mesh(motes, motes.length, 3, 2);
        moteProgram = CosmicGl.program(CAMERA + """
                uniform float effectTime; uniform float transfer;
                in vec3 pos; in vec2 corner;
                out vec2 uv; out vec3 surface; out float particleAge;
                void main() {
                  vec3 p = pos;
                  float seed = p.z, age = fract(seed+effectTime*(.34+.145*seed)), surge = abs(transfer);
                  particleAge = age;
                  vec2 outward = normalize(p.xy), tangent = vec2(-outward.y, outward.x);
                  p.xy += outward*(.055*age+.16*surge*age)+tangent*(sin(age*3.3)*(.12*seed-.045));
                  p.z = .005+age*(.94+.69*seed+.64*surge);
                  surface = rotate(p);
                  float s = sin(elevation), c = cos(elevation);
                  surface += right*((corner.x-.5)*(.054+seed*.046))+vec3(-.194*s, .981*s, c)*((corner.y-.76)*(.14+seed*.15));
                  gl_Position = place(surface);
                  uv = corner;
                }
                """, """
                in vec2 uv; in vec3 surface; in float particleAge;
                uniform vec3 deckTint; uniform float transfer;
                out vec4 frag;
                void main() {
                  vec3 ringLight = mix(deckTint, vec3(1.), .19);
                  float surge = abs(transfer);
                  if (surface.z < .004) discard;
                  vec2 head = (uv-vec2(.5, .76))*vec2(3.25, 5.8);
                  float core = exp(-dot(head, head)*2.);
                  float feather = pow(max(0., 1.-abs(uv.x-.5)*2.), 2.8);
                  float tail = feather*smoothstep(.02, .73, uv.y)*(1.-smoothstep(.73, .97, uv.y));
                  float bounds = smoothstep(0., .14, uv.x)*(1.-smoothstep(.86, 1., uv.x));
                  bounds *= smoothstep(0., .10, uv.y)*(1.-smoothstep(.84, 1., uv.y));
                  float lifetime = smoothstep(.006, .086, particleAge)*(1.-smoothstep(.59, 1., particleAge));
                  float alpha = (core*.77+tail*.29)*bounds*lifetime*(1.+.34*surge);
                  frag = vec4(mix(deckTint, mix(ringLight, vec3(1.), .22), core), min(alpha, 1.));
                }
                """, "pos", "corner");
        rewardProgram = CosmicGl.program("""
                in vec2 pos; in vec2 corner;
                out vec2 at;
                void main() { gl_Position = vec4(pos, 0., 1.); at = corner; }
                """, """
                in vec2 at;
                uniform sampler2D skin; uniform sampler2D range;
                uniform vec2 turn; uniform vec2 viewportScale; uniform float elevation; uniform float zoom;
                uniform vec2 pixel;
                uniform vec3 deckTint; uniform float effectTime; uniform float formation; uniform float transfer;
                out vec4 frag;

                // How far from the camera a depth in the model's own render lies.
                float away(float stored) { return (36./10.5)/(13.5/10.5-(stored*2.-1.)); }

                // The world position behind a point of the model's own render, from its depth.
                vec3 locate(vec2 p, float stored) {
                  vec2 ndc = p*2.-1.;
                  float depth = away(stored);
                  float s = sin(elevation), c = cos(elevation);
                  float r = ndc.x*depth/(viewportScale.x*5.45*zoom), u = (ndc.y*depth+.052*depth)/(viewportScale.y*5.45*zoom);
                  return r*vec3(.981, .194, 0.)+u*vec3(-.194*s, .981*s, c)+(5.45-depth)*vec3(.194*c, -.981*c, s)+vec3(0., 0., .94);
                }

                float ringSample(vec3 point, vec3 normal, vec2 direction) {
                  vec3 ray = vec3(direction*1.29, .012)-point;
                  return max(0., dot(normal, normalize(ray)))/(.58+dot(ray, ray));
                }

                vec3 slope(vec2 p, vec3 here, float stored, vec2 step) {
                  float a = texture(range, p+step).r, b = texture(range, p-step).r;
                  return abs(a-stored) < abs(b-stored) ? locate(p+step, a)-here : here-locate(p-step, b);
                }

                void main() {
                  vec3 sum = vec3(0.); float cover = 0., nearest = 1.;
                  vec3 ringLight = mix(deckTint, vec3(1.), .19), bounce = mix(ringLight, deckTint, .22);
                  for (int i = 0; i < 4; i++) {
                    vec2 p = at+(vec2(i&1, i>>1)-.5)*.5*pixel;
                    vec4 texel = texture(skin, p);
                    float stored = texture(range, p).r;
                    if (texel.a < .1 || stored >= 1.) continue;
                    texel.rgb /= texel.a;
                    vec3 surface = locate(p, stored);
                    vec3 localPosition = vec3(turn.x*surface.x+turn.y*surface.y, turn.x*surface.y-turn.y*surface.x, surface.z)/.80;
                    float noise = fract(sin(dot(floor(localPosition*58.), vec3(12.9898, 78.233, 37.719)))*1721.71);
                    float dissolve = mix(-.34, 3.1, formation)-localPosition.z;
                    if (formation < .999 && dissolve < .14*(noise-.43)) continue;
                    vec3 normal = normalize(cross(slope(p, surface, stored, vec2(pixel.x*.5, 0.)), slope(p, surface, stored, vec2(0., pixel.y*.5))));
                    vec3 base = texel.rgb;
                    float spread = ringSample(surface, normal, vec2(0., -1.))+ringSample(surface, normal, vec2(0., 1.))
                      +ringSample(surface, normal, vec2(-1., 0.))+ringSample(surface, normal, vec2(1., 0.));
                    base += bounce*(texel.rgb*.27+.08)*spread;
                    float stripe = pow(.5+.5*cos(localPosition.z*87.), 12.);
                    float scan = pow(.5+.5*cos(localPosition.z*8.2-effectTime*3.7), 14.);
                    base += (.10*stripe*pow(max(0., 1.-localPosition.z*.36), 2.)+.12*scan)*bounce;
                    float scanEdge = (1.-smoothstep(.025, .36, dissolve))*(1.-step(.999, formation));
                    base = mix(base, mix(deckTint, vec3(1.), .38), scanEdge*.87);
                    sum += min(base, vec3(1.))*texel.a;
                    cover += texel.a;
                    nearest = min(nearest, stored);
                  }
                  if (cover <= 0.) discard;
                  frag = vec4(sum/cover, cover*.25);
                  // Back to the valley's depth range.
                  gl_FragDepth = (1.002-.16/away(nearest))*.5+.5;
                }
                """, "pos", "corner");
        basinProgram = CosmicGl.program(CAMERA + """
                in vec3 pos; in vec2 material;
                out vec2 uv; out vec3 surface; out vec3 localPosition;
                void main() { localPosition = pos; surface = rotate(pos); gl_Position = place(surface); uv = material; }
                """, """
                in vec2 uv; in vec3 surface; in vec3 localPosition;
                uniform vec4 stage; uniform vec4 crystalLights[5]; uniform vec3 deckTint; uniform float effectTime; uniform vec2 foot;
                out vec4 frag;
                void main() {
                  vec3 normal = normalize(cross(dFdx(surface), dFdy(surface)));
                  vec3 p = localPosition;
                  vec3 cell = fract(p/.28+vec3(.5, .5, 0.));
                  vec3 pix = floor(p/.035+normal*.02);
                  float fleck = fract(sin(dot(pix, vec3(51.9, 27.1, 14.4)))*4358.4);
                  float r = length(p.xy);
                  float grain = fract(sin(dot(floor(pix/2.), vec3(19.7, 81.3, 55.2)))*1532.);
                  float seam = min(.5-abs(cell.x-.5), .5-abs(cell.y-.5));
                  vec3 stone = uv.x > .5 ? vec3(.28, .30, .42) : vec3(.17, .19, .31);
                  stone *= uv.y*(.68+.27*fleck+.32*grain);
                  if (abs(normal.z) < .5) stone *= .69+.44*step(.86, cell.z)+.15*step(.4, cell.z);
                  else stone *= .83+.17*smoothstep(.0, .065, seam);
                  stone += vec3(1.15, .28, .053)*fract(uv.x)*(.79+.10*sin(effectTime*2.+r)+.2*grain);
                  if (uv.x > 2.5) {
                    float t = uv.x > 4.5 ? uv.x-5. : uv.x-3.;
                    vec3 gem = uv.x > 4.5 ? vec3(.08, .76, 1.) : vec3(.58, .22, 1.);
                    stone = mix(.17*gem, gem, smoothstep(.0, .79, t))*uv.y;
                    stone += vec3(.62, .86, 1.)*(.43*smoothstep(.65, .67, t)+.44*smoothstep(.84, 1., t))*uv.y;
                    stone += gem*(.035*fleck+.04*sin(3.*t+effectTime*1.4+r)+.12);
                    stone *= .52;
                  } else if (uv.x > 1.5) {
                    vec3 q = pix*.035;
                    float flow = sin(7.*q.x+4.*q.z+1.8*sin(5.*q.y+effectTime*.8))+cos(9.*q.y+effectTime*.92+3.*q.x);
                    float temp = .45+.21*flow+.24*(grain-.5)+.15*(fleck-.5);
                    stone = mix(vec3(.77, .081, .035), vec3(1., .39, .035), smoothstep(.02, .42, temp));
                    stone = mix(stone, vec3(1., .91, .32), smoothstep(.44, .99, temp));
                  }
                  if (r < 2.4) {
                    stone += deckTint*.18*exp(-r*r*.56);
                    stone *= .37+.63*smoothstep(.08, .79, length(p.xy-foot));
                  }
                  // Soft local colour on the ridge, occluded naturally by the terrain.
                  if (r > 8.8 && r < 13.5 && uv.x < 1.5) {
                    for (int i = 0; i < 5; i++) {
                      vec4 light = crystalLights[i];
                      vec3 delta = p-light.xyz;
                      vec3 tint = light.w > 4. ? vec3(.09, .72, 1.) : vec3(.56, .23, 1.);
                      stone += .24*tint*exp(-2.75*dot(delta, delta));
                    }
                  }
                  float mist = smoothstep(5., 16., r);
                  stone = mix(stone, vec3(.35, .26, .48), mist*.44);
                  stone = mix(stone, vec3(.57, .42, .62), smoothstep(13., 41., r)*.86);
                  // Darker at the lower left, behind the reward's name.
                  vec2 screen = (gl_FragCoord.xy-stage.xy)/stage.zw;
                  float shade = (1.-smoothstep(.12, .39, screen.x))*(1.-smoothstep(.15, .43, screen.y));
                  frag = vec4(mix(stone, vec3(.024, .038, .088), .84*shade), 1.);
                }
                """, "pos", "material");
        GL20.glUseProgram(basinProgram);
        GL20.glUniform4fv(CosmicGl.at(basinProgram, "crystalLights[0]"), basin.lights);
        GL20.glUseProgram(rewardProgram);
        GL20.glUniform1i(CosmicGl.at(rewardProgram, "skin"), 0);
        GL20.glUniform1i(CosmicGl.at(rewardProgram, "range"), 1);
        building = null;
    }

    /** Frees the render targets between pulls; the crater's mesh stays. */
    static void release() {
        STAGE.delete();
        SKY.delete();
    }

    // ------------------------------------------------------------------ one frame

    /** What the crater shows. Angles in degrees; effect times in seconds; width and height in pixels. */
    static final class View {
        int width, height;
        /** GPT's 16:9 stage inside the picture, in pixels from the bottom left. */
        double stageX, stageY, stageWidth, stageHeight;
        double yaw, pitch, zoom = 1, time, formation = 1, transfer;
        float[] tint = {1, 1, 1};
        /** The reward's own render (colour and depth), or 0 for the empty crater. */
        int model, modelDepth;
        /** Where the reward's feet meet the stone, from its middle, before the valley turns. */
        double footX, footY;

        double elevation() { return Math.toRadians(11 + pitch); }
        double scaleX() { return SCALE * stageHeight / width; }
        double scaleY() { return SCALE * stageHeight / height; }
    }

    private static void uniforms(int program, View v) {
        GL20.glUseProgram(program);
        double turn = Math.toRadians(v.yaw);
        GL20.glUniform2f(CosmicGl.at(program, "turn"), (float) Math.cos(turn), (float) Math.sin(turn));
        GL20.glUniform2f(CosmicGl.at(program, "viewportScale"), (float) v.scaleX(), (float) v.scaleY());
        GL20.glUniform1f(CosmicGl.at(program, "elevation"), (float) v.elevation());
        GL20.glUniform1f(CosmicGl.at(program, "zoom"), (float) v.zoom);
        GL20.glUniform3f(CosmicGl.at(program, "deckTint"), v.tint[0], v.tint[1], v.tint[2]);
        GL20.glUniform1f(CosmicGl.at(program, "effectTime"), (float) v.time);
        GL20.glUniform1f(CosmicGl.at(program, "transfer"), (float) v.transfer);
    }

    /** Draws the crater, the reward and the motes into their own layer. Returns its texture (colour not premultiplied). */
    static int render(View v) {
        prepare();
        STAGE.bind(v.width, v.height, 4);
        STAGE.clear(0, 0, 0, 0);
        GL11.glEnable(GL11.GL_DEPTH_TEST);
        GL11.glDepthFunc(GL11.GL_LESS);
        GL11.glEnable(GL11.GL_BLEND);
        org.lwjgl.opengl.GL14.glBlendFuncSeparate(GL11.GL_SRC_ALPHA, GL11.GL_ONE_MINUS_SRC_ALPHA, GL11.GL_ONE, GL11.GL_ONE_MINUS_SRC_ALPHA);
        uniforms(basinProgram, v);
        GL20.glUniform4f(CosmicGl.at(basinProgram, "stage"), (float) v.stageX, (float) v.stageY, (float) v.stageWidth, (float) v.stageHeight);
        GL20.glUniform2f(CosmicGl.at(basinProgram, "foot"), (float) v.footX, (float) v.footY);
        GL30.glBindVertexArray(basinMesh);
        GL11.glDrawArrays(GL11.GL_TRIANGLES, 0, basinCount);
        if (v.model != 0 && v.formation > 0) {
            uniforms(rewardProgram, v);
            GL20.glUniform1f(CosmicGl.at(rewardProgram, "formation"), (float) v.formation);
            GL20.glUniform2f(CosmicGl.at(rewardProgram, "pixel"), 1f / v.width, 1f / v.height);
            CosmicGl.bind(1, v.modelDepth);
            CosmicGl.bind(0, v.model);
            CosmicCanvas.drawQuad(CosmicCanvas.FULL);
        }
        uniforms(moteProgram, v);
        GL11.glDepthMask(false);
        GL30.glBindVertexArray(moteMesh);
        GL11.glDrawArrays(GL11.GL_TRIANGLES, 0, 24 * 6);
        GL11.glDepthMask(true);
        GL11.glDisable(GL11.GL_DEPTH_TEST);
        return STAGE.resolved();
    }

    // ------------------------------------------------------------------ the sky (sky.js) and falling meteors (crater.js)

    private static final double[][] STARS = new double[188][4], RAIN = new double[21][6];
    static {
        long seed = 837491;
        for (double[] star : STARS) {
            double[] r = new double[4];
            for (int k = 0; k < 4; k++) {
                seed = (seed * 1664525L + 1013904223L) & 0xffffffffL;
                r[k] = seed / 4294967296.0;
            }
            star[0] = r[0] * 2 * PI;
            star[1] = Math.sqrt(r[1]) * .82 + .055;
            star[2] = r[2] * r[2];
            star[3] = r[3] * 2 * PI;
        }
        // GPT's sequence (seed 9323), as it stands once his painted land has been drawn.
        seed = 2126073755L;
        for (int i = 0; i < RAIN.length; i++) {
            double[] r = new double[6];
            for (int k = 0; k < (i % 4 == 0 ? 5 : 6); k++) {
                seed = (seed * 1664525L + 1013904223L) & 0xffffffffL;
                r[k] = seed / 4294967296.0;
            }
            RAIN[i] = new double[] {165 + r[0] * 1190, 2.6 + r[1] * 2.3, r[2], 245 + r[3] * 200, .43 + r[4] * .39, i % 4 == 0 ? 1.2 : .48 + r[5] * .42};
        }
    }

    /** What the sky shows: sizes in GPT's CSS pixels, yaw in radians, pitch in degrees. */
    static final class Sky {
        double width, height, ambient, time, finish, yaw, pitch;
        boolean rain, wrap;
        /** Nothing stands in front of the sky, so its glow fades out below the horizon as well. */
        boolean open;
        int nebula;
    }

    /** Draws the sky into its own layer of w x h pixels. Returns its texture. */
    static int sky(Sky s, int w, int h) {
        prepare();
        CosmicGl.bind(0, s.nebula);
        SKY.bind(w, h, 4);
        SKY.clear(8 / 255f, 13 / 255f, 33 / 255f, 1);
        CosmicCanvas g = G;
        double width = s.width, height = s.height, ambient = s.ambient, finish = s.finish;
        g.begin(0, 0, width, height);
        double charge = smooth((s.time - .20) / 2.9) * (1 - finish), progress = smooth((s.time - 3.21) / (4.50 - 3.21));
        double arrival = progress + (1 - progress) * finish, burst = (s.time - 3.21) / 1.03;
        double pulse = smooth(burst / .17) * (1 - smooth((burst - .17) / .83)) * (1 - finish), drift = Math.sin(ambient * .24);
        double centerX = width * .50, centerY = height * (.48 + .075 * arrival), zoom = 1.10 + .11 * charge * (1 - arrival);
        // Once the valley can be turned the whole sky turns with it, four screens to a full turn like the falling meteors.
        // GPT's only moved the stars and meteors. With the camera at rest this is exactly his picture.
        double panX = s.wrap ? -2 * width * s.yaw / PI : 0, panY = s.wrap ? -height * s.pitch * 6 / 720 : 0;
        g.alpha = .79 + .21 * arrival;
        g.panorama(s.nebula, centerX - width * zoom / 2 + width * .017 * drift, height * (1 - zoom) / 2 + height * .018 * Math.sin(ambient * .19),
                width * zoom, height * zoom, -panX / (width * zoom), -panY / (height * zoom), false);
        g.alpha = 1;

        g.op(CosmicCanvas.Op.SCREEN);
        haze(g, width, panX, width * (.23 + .025 * drift), panY + height * (.25 + .08 * arrival), width * .66, height * .51, 0x2065be, .25 + .20 * charge * (1 - arrival));
        haze(g, width, panX, width * (.73 - .03 * drift), panY + height * (.73 - .10 * arrival), width * .58, height * .49, 0x6c33ac, .19 + .21 * charge * (1 - arrival) + .16 * arrival);
        haze(g, width, panX, width * .65, panY + height * .22, width * .54, height * .35, 0x218ea0, .25 * arrival);
        g.cloud(centerX, centerY, width * .46, height * .64, 0x9d54ab, .49 * pulse);
        for (double[] star : STARS) {
            double angle = star[0] + drift * .11 * (.24 + star[2]) + (1 - arrival) * charge * .10;
            double distance = star[1] * (1 - .19 * charge * (1 - arrival) + .15 * pulse * star[2]);
            double x = centerX + Math.cos(angle) * distance * width * .88, y = centerY + Math.sin(angle) * distance * height * .87;
            if (s.wrap) {
                x = ((x + panX) % width + width) % width;
                y += panY;
            }
            double opacity = (.18 + .61 * star[2]) * (.74 + .26 * Math.sin(ambient * (.8 + star[2]) + star[3])), radius = .43 + star[2] * 1.05;
            g.alpha = opacity;
            g.disc(x, y, radius, 0xffbcdaff);
            if (pulse > .02 && star[2] > .48) {
                g.alpha = opacity * pulse * .44;
                g.line(x, y, x + (x - centerX) * .12 * pulse, y + (y - centerY) * .12 * pulse, radius * .65, 0xffb5c0ff);
            }
        }
        g.alpha = 1;
        g.op(CosmicCanvas.Op.OVER);
        if (s.rain) {
            g.save();
            g.scale(width / 1280, height / 720);
            double horizon = s.wrap ? -s.pitch * 6 : 0;
            if (425 + horizon > 0) g.gradient(0, 0, 1280, 425 + horizon, false, 0, horizon, 0, 425 + horizon, new int[] {0x11070821, 0x33454299, 0xaadb7897, 0xffffaa6b, 0xffffb881},
                    new double[] {0, .43, .68, .85, 1});
            if (horizon < 0) g.rect(0, 425 + horizon, 1280, -horizon, 0xffffb881);
            if (s.open) g.gradient(0, 425, 1280, 296, false, 0, 425, 0, 721, new int[] {0xffffb881, 0xe6f79f74, 0x99a9618c, 0x3d453a80, 0x00110821}, new double[] {0, .12, .38, .7, 1});
            g.op(CosmicCanvas.Op.LIGHTER);
            for (double[] m : RAIN) streak(g, m, ambient, s.yaw, s.pitch);
            g.restore();
        }
        g.flush();
        return SKY.resolved();
    }

    /** A cloud that turns with the sky, repeating every two screens. */
    private static void haze(CosmicCanvas g, double width, double panX, double x, double y, double w, double h, int rgb, double strength) {
        double period = 2 * width, at = ((x + panX + period / 2) % period + period) % period - period / 2;
        for (int i = -1; i <= 1; i++) {
            double cx = at + i * period;
            if (cx + w > 0 && cx - w < width) g.cloud(cx, y, w, h, rgb, strength);
        }
    }

    private static void streak(CosmicCanvas g, double[] m, double t, double yaw, double pitch) {
        double period = m[1], speed = m[3], slope = m[4], size = m[5];
        double age = (t / period + m[2]) % 1 * period, y = age * speed - 35 - pitch * 6, span = 1280 + 440;
        double x = ((m[0] - 3 * span * yaw / (2 * PI)) % span + span) % span - 115 - y * slope;
        if (y > 460 || x < -160) return;
        g.save();
        g.translate(x, y);
        g.rotate(Math.atan2(-1, slope));
        g.scale(size, size);
        g.alpha = min(1, min(1, min(age * 6, max(0, (460 - y) / 180))) * (.6 + .4 * size));
        int color = size > 1 ? 0xff8641 : 0x6fb6ff;
        g.glow(0, 0, 32, 20, 0xa0000000 | color);
        int[] colors = {0x52000000 | color, 0xff000000 | color, 0xfffff5db};
        double[] widths = {8, 3, 1.4}, lengths = {188, 162, 95};
        for (int i = 0; i < 3; i++) {
            int full = colors[i], none = full & 0xffffff, near = (int) Math.round((full >>> 24) * (1 - 4 / lengths[i])) << 24 | none;
            g.triangle(-2, 0, full, 4, -widths[i], near, lengths[i], 0, none);
            g.triangle(-2, 0, full, lengths[i], 0, none, 4, widths[i], near);
        }
        g.rect(-3, -2, 6, 4, 0xfffff9db);
        for (int k = 0; k < 9; k++) {
            double u = (age * 1.4 + k * .371) % 1;
            g.rect(u * 102, Math.sin(97 * k) * u * 14, 3, 1.5, 0xff000000 | color);
        }
        g.restore();
    }

    static int stageReadable() { return STAGE.readable(); }
    static int skyReadable() { return SKY.readable(); }
}
