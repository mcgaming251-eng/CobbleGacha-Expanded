package com.cobbleserverutils.client;

import static java.lang.Math.abs;
import static java.lang.Math.atan2;
import static java.lang.Math.cos;
import static java.lang.Math.exp;
import static java.lang.Math.floor;
import static java.lang.Math.hypot;
import static java.lang.Math.max;
import static java.lang.Math.min;
import static java.lang.Math.pow;
import static java.lang.Math.sin;

import java.nio.ByteBuffer;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL13;
import org.lwjgl.opengl.GL20;
import org.lwjgl.opengl.GL30;
import org.lwjgl.opengl.GL31;
import org.lwjgl.system.MemoryUtil;

/**
 * GPT's Cosmic Capture opening (meteor.js and descent.js), drawn live: the voxel Earth, the arriving meteor with its
 * heat and debris, the atmosphere, the rear chase down through the clouds and the fire at the edges of the lens. Every position is a
 * function of the opening's clock in seconds, in GPT's 1280 x 720 design units, from his seed 4041.
 */
final class CosmicMeteor {
    static final double SPLIT = 4.81, DIVE = 3.35, IMPACT = SPLIT + DIVE;
    private static final double TAU = 2 * Math.PI;

    private CosmicMeteor() {}

    static double sat(double x) { return max(0, min(1, x)); }
    static double ease(double x) { double t = sat(x); return t * t * (3 - 2 * t); }
    static double mix(double a, double b, double k) { return a + (b - a) * k; }

    /** The pulls as the opening shows them: the best rarity's colour for the core, the other pulls as streams. */
    static final class Cast {
        final int tint;
        final int[] streams;
        private final List<Block> core = new ArrayList<>();

        /** rarity colours in pull order; best is the index of the pull that stays in the core. */
        Cast(int[] colors, int best) {
            tint = colors[best];
            streams = new int[colors.length - 1];
            for (int i = 0, k = 0; i < colors.length; i++) if (i != best) streams[k++] = colors[i];
            for (Block o : scenery().rock) {
                Block c = o.copy();
                c.hot = false;
                c.color = shade(tint, o.hot ? 1.18 : .60 + .42 * (o.y + 3) / 6);
                core.add(c);
            }
        }
    }

    // ------------------------------------------------------------------ scenery, built once

    private static final class Block {
        double x, y, z, w, h, d, v, spin;
        boolean hot;
        int color;
        int[] shades;
        boolean[] show;

        Block copy() {
            Block b = new Block();
            b.x = x; b.y = y; b.z = z; b.w = w; b.h = h; b.d = d; b.v = v; b.spin = spin; b.hot = hot; b.color = color;
            return b;
        }
    }

    private static final class Scenery {
        private long seed = 4041;
        final List<Block> globe = new ArrayList<>(), clouds = new ArrayList<>(), rock = new ArrayList<>();
        final double[][] sparks = new double[200][4];
        final float[] field = new float[65536];
        final List<double[]> beacons = new ArrayList<>();
        final int[] galaxy = new int[1680 * 880];
        float[] cubes;
        int cubeFloats;

        double rand() {
            seed = (seed * 1664525L + 1013904223L) & 0xffffffffL;
            return seed / 4294967296.0;
        }

        double noise(double x, double y) {
            int i = (int) floor(x), j = (int) floor(y);
            double a = x - i, b = y - j;
            int m = (j & 255) * 256, n = ((j + 1) & 255) * 256, l = i & 255, r = (i + 1) & 255;
            return mix(mix(field[m + l], field[m + r], a), mix(field[n + l], field[n + r], a), b);
        }
    }

    private static CompletableFuture<Scenery> building;

    /** Starts building the scenery in the background, so the first wish opens without a pause. */
    static synchronized void warm() {
        if (building == null) building = CompletableFuture.supplyAsync(CosmicMeteor::build);
    }

    private static Scenery scenery() {
        warm();
        return building.join();
    }

    /** One factor over a colour, rounded and clamped per channel as CSS does. */
    private static int shade(int rgb, double f) { return channel((rgb >> 16) & 255, f) << 16 | channel((rgb >> 8) & 255, f) << 8 | channel(rgb & 255, f); }

    private static int channel(int v, double f) { return (int) max(0, min(255, floor(v * f + .5))); }

    private static final double[] SIDES = {.56, 1.1, .85};

    private static int[] shades(int rgb, double f) {
        int[] out = new int[3];
        for (int i = 0; i < 3; i++) {
            int c = 0;
            // The page rounds the colour before shading it and only clamps the result.
            for (int s = 16; s >= 0; s -= 8) c = c << 8 | channel((int) floor(((rgb >> s) & 255) * f + .5), SIDES[i]);
            out[i] = c;
        }
        return out;
    }

    private static double continent(double x, double y, double z) {
        return sin(.32 * x + .21 * y + sin(z * .42)) + .74 * cos(.41 * z + .27 * y + .18 * x)
                + .49 * sin(.49 * x - .37 * z + .25 * y) + .23 * cos(1.17 * y - .8 * x + z) + .12 * sin(1.71 * z + x * 1.4) - .26;
    }

    private static final double RADIUS = 11.6;

    private static boolean inside(int x, int y, int z) { return x * x + y * y + z * z <= RADIUS * RADIUS; }

    private static Scenery build() {
        Scenery s = new Scenery();
        // A stepped ocean shell, keeping only the faces the orbital camera can see.
        for (int x = -11; x <= 11; x++) for (int y = -11; y <= 11; y++) for (int z = -11; z <= 11; z++) {
            if (!inside(x, y, z)) continue;
            boolean[] show = {!inside(x + 1, y, z), !inside(x, y + 1, z), !inside(x, y, z + 1)};
            if (!show[0] && !show[1] && !show[2]) continue;
            double h = continent(x * 1.1, y * 1.1, z * 1.1), polar = abs(y) + sin(x * .65) * .59 + cos(z * .7) * .48;
            int c = polar > 10.1 ? 0xe0faff : h < -1.2 ? 0x164fb4 : h < -.64 ? 0x1679df : h < -.22 ? 0x19a5ec : h < 0 ? 0x45ded6
                    : h < .115 ? 0xffe297 : h < .5 ? 0xa1de58 : h < 1.28 ? 0x4aba52 : h < 1.78 ? 0x208853 : h < 1.97 ? 0x849994 : 0xe9ffff;
            Block b = new Block();
            b.x = x; b.y = y; b.z = z; b.w = b.h = b.d = 1;
            b.shades = shades(c, (.94 + .1 * s.rand()) * (.76 + .24 * sat(.52 + .04 * x + .05 * y - .04 * z)));
            b.show = show;
            s.globe.add(b);
        }
        for (int i = 0; i < 13; i++) {
            double x = s.rand() * 40 - 20, z = s.rand() * 37 - 18, y = 6 + s.rand() * 9, w = 1 + s.rand() * 5;
            for (int j = 0; j < 3; j++) {
                Block b = new Block();
                b.x = x + s.rand() * w;
                b.y = y + s.rand() * .58;
                b.z = z + s.rand() * 2;
                b.w = w * (.3 + s.rand() * .74);
                b.h = .28 + s.rand() * .68;
                b.d = 1 + s.rand() * 2;
                b.shades = shades(0xd4ecff, 1);
                s.clouds.add(b);
            }
        }
        int[] stone = {0x403554, 0x614058, 0x232340, 0x372c45, 0x734151};
        for (int x = -3; x <= 3; x++) for (int y = -3; y <= 3; y++) for (int z = -3; z <= 3; z++) {
            double r = Math.sqrt(x * x + y * y + z * z);
            if (r > 3.37 + s.rand() * .43 || r < 2.45) continue;
            Block b = new Block();
            b.x = x; b.y = y; b.z = z;
            b.w = .84 + s.rand() * .22;
            b.h = .86 + s.rand() * .19;
            b.d = .9 + s.rand() * .16;
            b.color = stone[(int) floor(s.rand() * 5)];
            b.v = 280 + s.rand() * 620;
            b.spin = s.rand() * 12 - 6;
            b.hot = s.rand() < .19;
            s.rock.add(b);
        }
        for (double[] spark : s.sparks) for (int k = 0; k < 4; k++) spark[k] = s.rand();
        for (int i = 0; i < s.field.length; i++) s.field[i] = (float) s.rand();
        galaxy(s);
        land(s);
        return s;
    }

    private static double lane(double x) { return 274 - .29 * (x - 740) + 64 * sin(x * .0043) + 118 * (1 - ease(x / 640)); }

    private static double ribbon(double h, double p, double w) { return exp(-((h - p) * (h - p)) / w); }

    /** The dust lane and star field, painted once as GPT does on an offscreen canvas. */
    private static void galaxy(Scenery s) {
        int w = 840, h = 440, width = 1680, height = 880;
        double[][] dust = new double[3][w * h];
        for (int j = 0; j < h; j++) for (int i = 0; i < w; i++) {
            double x = i * 2, y = j * 2;
            double bend = 62 * (s.noise(x / 160, y / 115) - .5) + 19 * (s.noise(x / 47, y / 53) - .5);
            double q = y - lane(x) + bend;
            double cloud = .45 * s.noise(x / 115, q / 42) + .28 * s.noise(x / 48, q / 16) + .17 * s.noise(x / 17, q / 7) + .1 * s.noise(x / 4, q / 3);
            double band = exp(-q * q / 11500) * cloud * cloud;
            double blue = ribbon(q, 27, 1240) * cloud + ribbon(q, 39, 42) * .25;
            double violet = ribbon(q, -43, 1900) * cloud + ribbon(q, -22, 110) * .2;
            int k = j * w + i;
            dust[0][k] = Math.rint(min(255, 72 * band + 99 * violet + 10 * blue));
            dust[1][k] = Math.rint(min(255, 80 * band + 19 * violet + 88 * blue));
            dust[2][k] = Math.rint(min(255, 159 * band + 144 * violet + 120 * blue));
        }
        float[][] sky = new float[3][width * height];
        for (int j = 0; j < height; j++) for (int i = 0; i < width; i++) {
            double x = max(0, (i + .5) / 2 - .5), y = max(0, (j + .5) / 2 - .5);
            int x0 = min(w - 1, (int) x), y0 = min(h - 1, (int) y), x1 = min(w - 1, x0 + 1), y1 = min(h - 1, y0 + 1);
            double fx = x - x0, fy = y - y0;
            for (int c = 0; c < 3; c++) {
                double[] d = dust[c];
                sky[c][j * width + i] = (float) mix(mix(d[y0 * w + x0], d[y0 * w + x1], fx), mix(d[y1 * w + x0], d[y1 * w + x1], fx), fy);
            }
        }
        for (int i = 0; i < 3700; i++) {
            double x = s.rand() * 1680, y = i < 1900 ? s.rand() * 880 : lane(x) + (s.rand() + s.rand() - 1) * 175;
            double size = .55 + pow(s.rand(), 7) * 1.9;
            double alpha = .13 + .8 * pow(s.rand(), 3);
            int color = i % 9 != 0 ? 0xc1eaff : 0xffd9b2;
            for (int py = (int) floor(y); py < y + size; py++) for (int px = (int) floor(x); px < x + size; px++) {
                if (px < 0 || py < 0 || px >= width || py >= height) continue;
                double cover = (min(px + 1, x + size) - max(px, x)) * (min(py + 1, y + size) - max(py, y)) * alpha;
                for (int c = 0; c < 3; c++) {
                    float[] d = sky[c];
                    int k = py * width + px;
                    d[k] = (float) (d[k] * (1 - cover) + ((color >> (16 - 8 * c)) & 255) * cover);
                }
            }
            if (i % 69 == 0) s.beacons.add(new double[] {x, y, size, s.rand() * TAU});
        }
        // The lower part fades out, premultiplied.
        for (int j = 0; j < height; j++) {
            double alpha = 1 - sat((j + .5 - 415) / 260);
            for (int i = 0; i < width; i++) {
                int k = j * width + i;
                int r = (int) Math.rint(sky[0][k] * alpha), g = (int) Math.rint(sky[1][k] * alpha), b = (int) Math.rint(sky[2][k] * alpha);
                s.galaxy[k] = (int) Math.rint(255 * alpha) << 24 | b << 16 | g << 8 | r;
            }
        }
    }

    // ------------------------------------------------------------------ the land below (descent.js)

    private static double hash(double x, double z) { double q = sin(x * 37.73 + z * 83.54) * 7193.9; return q - floor(q); }

    private static double hill(double x, double z, double a, double b, double r) { return exp(-((x - a) * (x - a) + (z - b) * (z - b)) / r); }

    private static void cube(Scenery s, double x, double y, double z, double w, double h, double d, int rgb, double light) {
        if (s.cubeFloats + 12 > s.cubes.length) s.cubes = Arrays.copyOf(s.cubes, s.cubes.length * 2);
        float[] data = s.cubes;
        int at = s.cubeFloats;
        data[at] = (float) x; data[at + 1] = (float) y; data[at + 2] = (float) z;
        data[at + 4] = (float) w; data[at + 5] = (float) h; data[at + 6] = (float) d;
        data[at + 8] = (float) (((rgb >> 16) & 255) * light / 255);
        data[at + 9] = (float) (((rgb >> 8) & 255) * light / 255);
        data[at + 10] = (float) ((rgb & 255) * light / 255);
        s.cubeFloats += 12;
    }

    private static void land(Scenery s) {
        s.cubes = new float[12 * 60_000];
        int[] leaves = {0x135245, 0x247455, 0x44975d};
        // A stepped river valley with a mostly clear landing site on the nearer bank.
        for (int j = -42; j < 77; j++) for (int i = -52; i < 92; i++) {
            double x = i * 3, z = j * 3, q = hash(i, j);
            double bank = abs(x - 22 - 16 * sin(z * .045) - 7 * sin(z * .092));
            double ridge = 39 * hill(x, z, -56, 66, 1400) + 54 * hill(x, z, 98, 102, 1590) + 43 * hill(x, z, 9, 169, 2020)
                    + 27 * hill(x, z, -87, -27, 960) + 39 * hill(x, z, 152, 15, 1200);
            double grass = max(0, min(1, (bank - 11) / 15));
            double h = bank < 10 ? 0 : 1.5 * floor(1 + grass * (ridge + max(0, 3 + 2 * sin(x * .12) * cos(z * .14) + q * 2) * min(1, hypot(x, z) / 30)) / 1.5);
            boolean water = h == 0;
            int color = water ? (bank > 7 ? 0x39b8bf : 0x2187b8) : bank < 13 ? 0xe7c294 : h > 29 ? 0xdbeefa : h > 19 ? 0x7f8aa1 : h > 12 ? 0x5a8e73
                    : q < .48 ? 0x66a652 : 0x71b35a;
            cube(s, x, h / 2 - 2, z, 3, h + 4, 3, color, .9 + .18 * hash(j, i));
            if (water && q > .71) cube(s, x, .04, z, 2.2, .06, .18, 0x95eaff, 1);
            if (bank > 15 && h < 19 && q > .82 && hypot(x, z) > 10) {
                double k = .7 + .62 * hash(i + 48, j + 7);
                cube(s, x, h + 2 * k, z, .85, 4 * k, .85, 0x583934, 1);
                for (int l = 0; l < 3; l++) cube(s, x, h + (3 + l * 1.53) * k, z, (4 - l) * k, 1.85 * k, (4 - l) * k, leaves[l], .86 + k * .1);
            }
        }
        // Distant foothills cover the wide lens outside the detailed valley.
        for (int j = -50; j <= 50; j++) for (int i = -50; i <= 50; i++) {
            double x = i * 12, z = j * 12;
            if (x >= -144 && x <= 264 && z >= -120 && z <= 216) continue;
            double h = 8 + floor(10 * hash(i, j) + 7 * sin(i * .33) * cos(j * .39));
            cube(s, x, h / 2 - 7, z, 12, h + 14, 12, 0x49805c, .76 + .33 * hash(j, i));
        }
        // A cloud deck with a gap along the flight path.
        for (int i = 0; i < 47; i++) {
            double x = hash(i, 3) * 245 - 75, z = hash(i, 2) * 190 - 72, y = hash(i, 4) * 60 + 32;
            if (hypot(x - .62 * y, z - .08 * y) < 33) continue;
            for (int j = 0; j < 4; j++) cube(s, x + j * 4, y + hash(i, j) * 2, z + j * 1.9, 12, 2, 7, 0xe0f4ff, 1);
        }
        // Passing wisps and distant shelves give separate depth cues above the valley.
        for (int i = 0; i < 330; i++) {
            double y = 50 + i * 4.65, theta = i * 2.39996;
            boolean large = i % 3 == 0;
            double r = large ? 64 + hash(i, 9) * 92 : 16 + hash(i, 9) * 43;
            double x = .62 * y + r * cos(theta), z = .08 * y + r * sin(theta), k = large ? 3.4 : .55 + .55 * hash(i, 5);
            for (int j = 0; j < 5; j++) cube(s, x + (j - 2) * 3 * k, y + hash(i, j) * 2 * k, z + (hash(i, j + 2) - .5) * 8 * k,
                    (6 + hash(j, i) * 6) * k, 2 * k, (6 + hash(i, j) * 5) * k, 0xe0f5ff, 1);
        }
        // Broken decks at varying heights, leaving a clear corridor around the camera.
        for (int layer = 1; layer < 13; layer++) {
            double y = 148 + layer * 111;
            for (int i = 0; i < 36; i++) {
                double theta = layer * 1.87 + i * .48, r = 52 + hash(layer, i) * 148;
                double x = .62 * y + r * cos(theta), z = .08 * y + r * sin(theta);
                double size = 10 + hash(i, layer) * 17;
                for (int j = 0; j < 4; j++) {
                    double lift = hash(i + j, layer + 16) * 5;
                    cube(s, x + (j - 1.5) * size * .6, y + lift, z + lift * 1.8, size, 3 + lift, size * .85, 0xf0faff, 1);
                }
            }
        }
    }

    // ------------------------------------------------------------------ graphics resources

    private static int landProgram, uCamera, uOrientation, uFocal, uLight, landTexels, landCount;
    private static int fireProgram, uAge, uPower, uRush, fieldTexture, galaxyTexture;
    private static int blurProgram, uStep, uSigma, uSource, emptyMesh;
    /** Whether the chase shakes and the landing flashes white. */
    static boolean impact = true;
    private static final CosmicGl.Target MAIN = new CosmicGl.Target(false, false), LAND = new CosmicGl.Target(true, false);
    private static final CosmicGl.Target SHELL = new CosmicGl.Target(false, true), FIRE = new CosmicGl.Target(false, false);
    private static final CosmicGl.Target SHADOW = new CosmicGl.Target(false, false), SHADOW_A = new CosmicGl.Target(false, false), SHADOW_B = new CosmicGl.Target(false, false);
    private static final CosmicGl.Target GAS = new CosmicGl.Target(false, false), HAZE = new CosmicGl.Target(false, false), HAZE_PASS = new CosmicGl.Target(false, false);
    private static final CosmicGl.Target[] BLUR = new CosmicGl.Target[6];
    private static final CosmicCanvas G = new CosmicCanvas(), SURFACE = new CosmicCanvas();

    private static void prepare() {
        CosmicCanvas.prepare();
        if (landProgram != 0) return;
        Scenery s = scenery();
        for (int i = 0; i < BLUR.length; i++) BLUR[i] = new CosmicGl.Target(false, false);
        GL13.glActiveTexture(GL13.GL_TEXTURE0);
        ByteBuffer pixels = MemoryUtil.memAlloc(1680 * 880 * 4);
        ByteBuffer values = MemoryUtil.memAlloc(65536 * 4);
        try {
            pixels.asIntBuffer().put(s.galaxy);
            galaxyTexture = CosmicGl.texture(1680, 880, GL11.GL_RGBA8, GL11.GL_RGBA, GL11.GL_UNSIGNED_BYTE, pixels, GL11.GL_LINEAR, GL13.GL_CLAMP_TO_BORDER);
            values.asFloatBuffer().put(s.field);
            fieldTexture = CosmicGl.texture(256, 256, GL30.GL_R32F, GL11.GL_RED, GL11.GL_FLOAT, values, GL11.GL_NEAREST, GL11.GL_REPEAT);
        } finally {
            MemoryUtil.memFree(pixels);
            MemoryUtil.memFree(values);
        }
        landTexels = CosmicGl.bufferTexture(s.cubes, s.cubeFloats);
        landCount = s.cubeFloats / 12;
        s.cubes = null;
        emptyMesh = GL30.glGenVertexArrays();
        String full = """
                in vec2 pos; in vec2 uv;
                out vec2 at;
                void main() { gl_Position = vec4(pos, 0., 1.); at = uv; }
                """;
        blurProgram = CosmicGl.program(full, """
                in vec2 at;
                uniform sampler2D source; uniform vec2 stride; uniform float sigma; uniform vec4 window;
                out vec4 frag;
                void main() {
                  vec4 sum = vec4(0.); float total = 0.;
                  int reach = int(ceil(sigma*3.));
                  for (int i = -reach; i <= reach; i++) {
                    float w = exp(-.5*float(i*i)/(sigma*sigma));
                    // window maps this pass onto its source; anything outside the source is empty.
                    vec2 p = (at+stride*float(i)-.5)*window.x+.5;
                    if (all(greaterThanEqual(p, vec2(0.))) && all(lessThanEqual(p, vec2(1.)))) sum += w*texture(source, p);
                    total += w;
                  }
                  frag = sum/total;
                }
                """, "pos", "uv");
        uStep = CosmicGl.at(blurProgram, "stride");
        uSigma = CosmicGl.at(blurProgram, "sigma");
        uSource = CosmicGl.at(blurProgram, "window");
        // Noise advected along the lens radius, meeting the edges of the screen (reentry's fire canvas).
        fireProgram = CosmicGl.program(full, """
                in vec2 at;
                uniform sampler2D field; uniform float age; uniform float power; uniform float rush;
                out vec4 frag;
                float cell(int x, int y) { return texelFetch(field, ivec2(x&255, y&255), 0).r; }
                float noise(float x, float y) {
                  float i = floor(x), j = floor(y), a = x-i, b = y-j;
                  int l = int(i), m = int(j);
                  return mix(mix(cell(l, m), cell(l+1, m), a), mix(cell(l, m+1), cell(l+1, m+1), a), b);
                }
                void main() {
                  vec2 p = vec2(at.x*2.-1., 1.-at.y*2.);
                  float edge = pow(pow(p.x, 2.)*pow(p.x, 2.)*pow(p.x, 2.)+pow(p.y, 2.)*pow(p.y, 2.)*pow(p.y, 2.), 1./6.);
                  frag = vec4(0.);
                  if (edge < 1.-power*.89) return;
                  float a = atan(p.y, p.x)*256./6.283185307179586, v = length(p)*6.-age*9.;
                  float drift = noise(a*.25, v*.72), bend = a+5.*drift;
                  float flame = .55*noise(bend*.5, v)+.3*noise(bend, v*2.)+.15*noise(bend*2., v*4.);
                  float heat = (edge-1.)/power+.15+.25*power+.17*rush+(flame-.5)*.63;
                  if (heat <= 0.) return;
                  float alpha = clamp(heat*3.2, 0., 1.)*power;
                  frag = vec4(min(vec3(1.), vec3(1., max(0., heat-.32)*670./255., max(0., heat-.60)*760./255.))*alpha, alpha);
                }
                """.replace("pow(p.x, 2.)*pow(p.x, 2.)*pow(p.x, 2.)", "p.x*p.x*p.x*p.x*p.x*p.x").replace("pow(p.y, 2.)*pow(p.y, 2.)*pow(p.y, 2.)", "p.y*p.y*p.y*p.y*p.y*p.y"),
                "pos", "uv");
        uAge = CosmicGl.at(fireProgram, "age");
        uPower = CosmicGl.at(fireProgram, "power");
        uRush = CosmicGl.at(fireProgram, "rush");
        landProgram = CosmicGl.program("""
                uniform samplerBuffer cubes; uniform vec3 camera; uniform vec4 orientation; uniform float focal;
                out vec3 shade; out vec3 spot; out float depth;
                void main() {
                  vec3 pos = texelFetch(cubes, gl_InstanceID*3).xyz, size = texelFetch(cubes, gl_InstanceID*3+1).xyz;
                  vec3 pigment = texelFetch(cubes, gl_InstanceID*3+2).xyz;
                  int face = gl_VertexID/6;
                  int id = int[6](0, 1, 2, 0, 2, 3)[gl_VertexID%6];
                  vec2 uv = vec2((id==1||id==2) ? .5 : -.5, id>=2 ? .5 : -.5);
                  vec3 dir = sign(camera-pos);
                  vec3 offset = face==0 ? vec3(uv.x, .5, uv.y) : face==1 ? vec3(uv, dir.z*.5) : vec3(dir.x*.5, uv.yx);
                  spot = pos+offset*size;
                  vec3 p = spot-camera;
                  float right = p.x*orientation.x-p.z*orientation.y;
                  float ahead = p.z*orientation.x+p.x*orientation.y;
                  float up = p.y*orientation.z+ahead*orientation.w;
                  depth = ahead*orientation.z-p.y*orientation.w;
                  gl_Position = vec4(right*focal/640., up*focal/360., depth*1.001-1., depth);
                  shade = pigment*(face==0 ? 1. : face==1 ? (dir.z>0. ? .7 : .54) : (dir.x>0. ? .82 : .45));
                }
                """, """
                in vec3 shade; in vec3 spot; in float depth;
                uniform vec4 light;
                out vec4 frag;
                void main() {
                  float haze = smoothstep(25., 445., depth);
                  vec3 c = shade*vec3(.71, .74, .9);
                  if (spot.y > 60.) c = shade*vec3(.84, .91, 1.);
                  c = mix(c, vec3(.24, .48, .83), haze);
                  c += light.rgb*exp(-length(spot-vec3(.62, 1., .08)*light.a)*.09)*1.4;
                  frag = vec4(c, 1.);
                }
                """);
        uCamera = CosmicGl.at(landProgram, "camera");
        uOrientation = CosmicGl.at(landProgram, "orientation");
        uFocal = CosmicGl.at(landProgram, "focal");
        uLight = CosmicGl.at(landProgram, "light");
    }

    /** Frees the large render targets between pulls; the small static resources stay. */
    static void release() {
        for (CosmicGl.Target t : new CosmicGl.Target[] {MAIN, LAND, SHELL, FIRE, SHADOW, SHADOW_A, SHADOW_B, GAS, HAZE, HAZE_PASS}) t.delete();
        for (CosmicGl.Target t : BLUR) if (t != null) t.delete();
    }

    // ------------------------------------------------------------------ boxes

    private static double[] faces = new double[10 * 4096];
    private static long[] order = new long[4096];
    private static int[] fills = new int[4096];

    /** Draws the exposed box faces of a list back to front in camera space (meteor.js boxes). */
    private static void boxes(CosmicCanvas g, List<Block> list, double cx, double cy, double unit, double yaw, double pitch, double fracture, double margin) {
        double a = cos(yaw), b = sin(yaw), c = cos(pitch), d = sin(pitch);
        double[][] basis = {{a, b * d, b * c}, {0, -c, d}, {-b, a * d, a * c}};
        double[][] axes = new double[3][3];
        int n = 0;
        if (fills.length < list.size() * 3) {
            faces = new double[10 * list.size() * 3];
            order = new long[list.size() * 3];
            fills = new int[list.size() * 3];
        }
        for (Block o : list) {
            double f = fracture < 0 ? 0 : fracture * o.v / 100;
            double depth = o.x * b + o.z * a, x = cx + (o.x * a - o.z * b) * unit * (1 + f), y = cy + (depth * d - o.y * c) * unit * (1 + f) + f * f * 1.7;
            if (fracture < 0 && (x < -margin || x > 1280 + margin || y < -margin || y > 720 + margin)) continue;
            double spin = f != 0 ? f * o.spin * .32 : 0, cs = cos(spin), sn = sin(spin);
            for (int i = 0; i < 3; i++) {
                double size = i == 0 ? o.w : i == 1 ? o.h : o.d, u = basis[i][0], v = basis[i][1];
                axes[i][0] = (u * cs - v * sn) * unit * size / 2;
                axes[i][1] = (v * cs + u * sn) * unit * size / 2;
                axes[i][2] = basis[i][2] * size / 2;
            }
            for (int i = 0; i < 3; i++) {
                if (o.show != null && !o.show[i]) continue;
                double dz = axes[i][2], sign = Math.signum(dz);
                if (sign == 0) continue;
                double[] u = axes[(i + 1) % 3], v = axes[(i + 2) % 3];
                int at = n * 10;
                faces[at] = x + axes[i][0] * sign;
                faces[at + 1] = y + axes[i][1] * sign;
                faces[at + 2] = u[0];
                faces[at + 3] = u[1];
                faces[at + 4] = v[0];
                faces[at + 5] = v[1];
                faces[at + 6] = i;
                fills[n] = fracture < 0 ? o.shades[i] : o.hot ? (i == 1 ? 0xffe8ac : 0xff7023) : o.color;
                order[n] = key(depth * c + o.y * d + abs(dz), n);
                n++;
            }
        }
        Arrays.sort(order, 0, n);
        for (int k = 0; k < n; k++) {
            int index = (int) (order[k] & 0xffffff), at = index * 10;
            double x = faces[at], y = faces[at + 1], u = faces[at + 2], v = faces[at + 3], w = faces[at + 4], h = faces[at + 5];
            g.face(x - u - w, y - v - h, x + u - w, y + v - h, x + u + w, y + v + h, x - u + w, y - v + h, .7, 0xff000000 | fills[index]);
            if (fracture < 0) continue;
            int side = (int) faces[at + 6];
            int over = side == 1 ? 0x22ffe8ae : (int) Math.round((side == 0 ? .44 : .15) * 255) << 24 | 0x030921;
            g.quad(x - u - w, y - v - h, x + u - w, y + v - h, x + u + w, y + v + h, x - u + w, y - v + h, over);
        }
    }

    /** A sortable depth with the original position as the tie-break, which keeps the sort stable. */
    private static long key(double depth, int index) { return ((long) ((depth + 4000) * 1e7) << 24) | index; }

    // ------------------------------------------------------------------ the meteor's bloom

    private static void beginShell() {
        SHELL.bind(512, 512, 4);
        SHELL.clear(0, 0, 0, 0);
        SURFACE.begin(-128, -128, 256, 256);
    }

    /** Finishes the meteor's silhouette and blurs it three ways, for GPT's layered glow. */
    private static void endShell(boolean bloom) {
        SURFACE.flush();
        int shell = SHELL.resolved();
        if (!bloom) return;
        GL11.glDisable(GL11.GL_BLEND);
        blur(shell, BLUR[0], BLUR[1], 224, 448, 31, 256.0);
        blur(shell, BLUR[2], BLUR[3], 224, 448, 13, 256.0);
        blur(shell, BLUR[4], BLUR[5], 448, 448, 5, 256.0);
        GL11.glEnable(GL11.GL_BLEND);
    }

    /** A Gaussian blur of a source 'from' units wide into a window 'units' wide. */
    private static void blur(int source, CosmicGl.Target first, CosmicGl.Target second, int texels, double units, double sigma, double from) {
        GL20.glUseProgram(blurProgram);
        GL20.glUniform1f(uSigma, (float) (sigma * texels / units));
        first.bind(texels, texels, 0);
        CosmicGl.bind(0, source);
        GL20.glUniform2f(uStep, 1f / texels, 0);
        GL20.glUniform4f(uSource, (float) (units / from), 0, 0, 0);
        CosmicCanvas.drawQuad(CosmicCanvas.FULL);
        second.bind(texels, texels, 0);
        CosmicGl.bind(0, first.texture);
        GL20.glUniform2f(uStep, 0, 1f / texels);
        GL20.glUniform4f(uSource, 1, 0, 0, 0);
        CosmicCanvas.drawQuad(CosmicCanvas.FULL);
    }

    private static void emit(CosmicCanvas g, double strength) {
        g.save();
        double[] power = {1, .92, .72};
        for (int i = 0; i < 3; i++) {
            g.alpha = strength * power[i];
            g.image(BLUR[i * 2 + 1].texture, -224, -224, 448, 448, true, false, true);
        }
        g.restore();
    }

    // ------------------------------------------------------------------ debris and atmospheric heating

    /** GPT samples the same fragments in both views, so the scene's random numbers stay as they were. */
    private static final int DEBRIS = 126;

    private static void chip(CosmicCanvas g, double x, double y, double dx, double dy, double w, double alpha, int rgb, boolean stone) {
        if (alpha < .015) return;
        g.save();
        g.translate(x, y);
        g.rotate(atan2(dy, dx));
        g.alpha *= sat(alpha);
        double length = max(w, hypot(dx, dy)), bend = -length * .22;
        g.rect(-length, -w * .36, length * .78, w * .72, rgb, 0x75000000 | rgb);
        g.rect(bend, -w * .36, -bend, w * .72, 0x75000000 | rgb, 0xff000000 | rgb);
        g.softChip(w, min(12, w * 1.8) / 2, 0xff000000 | rgb);
        g.rect(-w * .65, -w * .55, w * 1.3, w * 1.1, 0xff000000 | rgb);
        g.rect(-w * .44, -w * .44, w * .88, w * .88, stone ? 0xff452b42 : 0xfffff4cf);
        g.restore();
    }

    /** The tapered trail behind the rock in the orbital view. */
    private static void wake(CosmicCanvas g, int tint, double t, double x, double y, double size, double focus, double heat) {
        g.save();
        g.translate(x, y);
        g.rotate(-.51 - .24 * focus);
        double span = 155 + 355 * focus;
        double[][] sparks = scenery().sparks;
        for (int i = 0; i < DEBRIS; i++) {
            double a = sparks[i][0], b = sparks[i][1], c = sparks[i][2], d = sparks[i][3];
            double u = (b + (t + .14 * t * t) * (.67 + .68 * d)) % 1;
            double along = size * .54 + span * (.64 + .46 * c) * u;
            double cross = sin(a * TAU) * (size * .84 + u * (26 + 58 * focus)) + sin(7 * u + a * TAU) * u * 12;
            double w = (1.3 + focus * 2.8) * (.6 + 1.1 * d) * (1 - .67 * u);
            int color = c < heat * .62 ? tint : c < .72 ? 0xff9445 : 0xffdc88;
            chip(g, along, cross, 2 + u * (6 + 24 * focus) * d, cross * .025, w, ease(t / .18) * (1 - u * u) * (.52 + .48 * c), color, d > .84 && focus > .25);
        }
        g.restore();
    }

    /** Fragments shed in the chase: they lag along the flight axis until the camera overtakes them. */
    private static void shed(CosmicCanvas g, int tint, Chase view, double[] centre, double age, double dive) {
        double distance = (21 - 3 * dive) * view.lens() / hypot(hypot(.62, .08), 1);
        double[][] sparks = scenery().sparks;
        for (int i = 0; i < DEBRIS; i++) {
            double a = sparks[i][0], b = sparks[i][1], c = sparks[i][2], d = sparks[i][3];
            double rate = 1.22 + .82 * d, u = (b + (age + .15 * age * age) * rate) % 1;
            if (u > .96) continue;
            double[] at = lag(view, centre, distance, a, b, c, d, u), from = lag(view, centre, distance, a, b, c, d, max(0, u - rate * (1 + .30 * age) * .016));
            if (abs(from[0]) > 720 || abs(from[1]) > 440) continue;
            double w = min(17, (1.2 + 3.6 * d) * 18 / at[2]);
            chip(g, at[0], at[1], at[0] - from[0], at[1] - from[1], w, ease(u / .14) * (.68 + .32 * c), c < .32 ? tint : c < .74 ? 0xff9546 : 0xffdb83, d > .82);
        }
    }

    private static double[] lag(Chase view, double[] centre, double distance, double a, double b, double c, double d, double q) {
        return orbit(view, centre, distance * q, 1.05 + .18 * c + q * (.55 + 2.4 * c), TAU * a + .21 * sin(q * 3 + TAU * b) + q * (d - .5) * .46);
    }

    /**
     * The glowing gas around the rock (meteor.js shockSurface): one open shell along the flight axis, wrapped over the
     * nose and flared into the wake. Seen from the side on entry, and from behind through the chase camera.
     */
    private static final class Shock {
        private static final int AROUND = 128, ALONG = 42;
        /** Where the gas layer ends, in shell units, and how far its blur may spread past that. */
        private static final double EDGE = 4, SPREAD = 4.8;
        private final double t, strength, x, y, size, focus, unit, ct, st;
        private final Chase view;
        private final double[] centre;
        /** The surface's points: across, down and toward the viewer. */
        private final double[][] grid;

        /** view is null for the side view. */
        Shock(double t, double strength, Chase view, double[] centre, double x, double y, double size, double focus) {
            this.t = t; this.strength = strength; this.view = view; this.centre = centre;
            this.x = x; this.y = y; this.size = size; this.focus = focus;
            unit = view == null ? size : 45;
            double tilt = .23 + .14 * focus;
            ct = cos(tilt); st = sin(tilt);
            grid = strength <= .001 ? null : new double[AROUND * (ALONG + 1)][];
            if (grid == null) return;
            for (int i = 0; i < AROUND; i++) for (int j = 0; j <= ALONG; j++) grid[i * (ALONG + 1) + j] = sample(j == 0 ? .01 : j * .075, TAU * i / AROUND);
        }

        private double[] sample(double q, double a) {
            double phi = min(q, Math.PI / 2), tail = max(0, q - Math.PI / 2);
            double h = -1.57 * cos(phi) + tail * 1.65;
            double theta = a + .10 * q + .045 * sin(4 * q - 7 * t + 3 * a);
            double ripple = .035 * sin(theta * 5 + q * 4 - t * 6) + .022 * sin(theta * 9 - 11 * t + q * 7) + .016 * sin(theta * 16 + 8 * t - q * 9);
            double radius = sin(phi) * (1.54 + ripple * (1 + tail * 2)) + .24 * tail + .18 * tail * tail;
            if (view != null) {
                double[] at = orbit(view, centre, h, radius, theta);
                return new double[] {at[0] / unit, at[1] / unit, h};
            }
            double z = radius * sin(theta);
            return new double[] {h * ct - z * st, radius * cos(theta), h * st + z * ct};
        }

        /** Draws the half behind the rock, or the half in front of it. */
        void draw(CosmicCanvas g, int width, boolean front) {
            if (grid == null) return;
            g.flush();
            GAS.bind(640, 640, 0);
            GAS.clear(0, 0, 0, 0);
            SURFACE.begin(-EDGE, -EDGE, EDGE * 2, EDGE * 2);
            SURFACE.op(CosmicCanvas.Op.LIGHTER);
            // Thin layers add up where the curved surface turns edge-on.
            for (int i = 0; i < AROUND; i++) {
                double a = TAU * i / AROUND;
                for (int j = 1; j <= ALONG; j++) {
                    double[] p = grid[i * (ALONG + 1) + j - 1], b = grid[i * (ALONG + 1) + j];
                    if (p[2] + b[2] > 0 != front) continue;
                    double q = j * .075;
                    SURFACE.alpha = max(0, (view == null ? .088 : .119) * (1 - ease((q - 1.22) / 1.84)) * (.76 + .24 * sin(8 * a - 3 * q + 5 * t)) * sin(min(q, Math.PI / 2)));
                    SURFACE.capsule(p[0], p[1], b[0], b[1], .125, q < 1.18 ? 0xffffac47 : q < 1.75 ? 0xffff7526 : 0xffff4219);
                }
            }
            SURFACE.flush();
            int gas = GAS.resolved();

            g.save();
            g.translate(x, y);
            if (view == null) g.rotate(-.51 - .24 * focus);
            double alpha = g.alpha * strength, pixels = g.pixels(width) * unit;
            double[][] layers = {{.22, .57}, {.054, .94}};
            for (double[] layer : layers) {
                GL11.glDisable(GL11.GL_BLEND);
                blur(gas, HAZE_PASS, HAZE, 384, SPREAD * 2, max(.5 / pixels, layer[0]), EDGE * 2);
                resume(g, width);
                g.alpha = alpha * layer[1];
                g.image(HAZE.texture, -SPREAD * unit, -SPREAD * unit, SPREAD * 2 * unit, SPREAD * 2 * unit, true, false, false);
            }
            // Short heated filaments run along the surface.
            g.scale(unit, unit);
            double[][] sparks = scenery().sparks;
            for (int i = 0; i < DEBRIS; i++) {
                double c = sparks[i][2], d = sparks[i][3], u = (sparks[i][1] + t * (1.13 + .54 * d)) % 1, theta = TAU * sparks[i][0], q = .18 + 2.33 * u;
                double[] from = sample(q, theta);
                if (from[2] > 0 != front) continue;
                g.alpha = alpha * (.18 + .48 * c) * sin(Math.PI * u);
                for (int j = 1; j <= 8; j++) {
                    double[] to = sample(q + j * (.021 + .031 * d), theta);
                    g.line(from[0], from[1], to[0], to[1], .012 + .029 * d, c > .45 ? 0xffffdf88 : 0xffff8434);
                    from = to;
                }
            }
            g.restore();
        }
    }

    // ------------------------------------------------------------------ the chase camera

    /** The descent's camera, shared by the land and everything projected over it. */
    private static final class Chase {
        final double focal, a, b, s, c, distance, height;
        final double[] eye;

        Chase(double u) {
            height = 1 + 1549 * (1 - u) * (1 + .48 * u + .24 * u * u);
            double yaw = atan2(-.62, -.08), tilt = Math.atan(hypot(.62, .08));
            focal = 970 - 350 * u * u * (3 - 2 * u) - 92 * pow(u, 6);
            a = cos(yaw); b = sin(yaw); s = sin(tilt); c = cos(tilt);
            distance = (21 - 3 * u) * focal / 900;
            double behind = height + distance * c;
            eye = new double[] {behind * .62, behind, behind * .08};
        }

        double lens() { return focal / 900; }

        double[] project(double x, double y, double z) {
            double right = x * a - z * b, ahead = z * a + x * b, up = y * s + ahead * c, depth = distance + ahead * s - y * c;
            return new double[] {640 + focal * right / depth, 360 - focal * up / depth, depth * 900 / focal};
        }
    }

    private static void drawLand(Chase chase, int tint, int width) {
        int w = min(1920, width);
        LAND.bind(w, (int) Math.round(w * 9 / 16.0), 4);
        LAND.clear(.24f, .48f, .83f, 1);
        GL11.glDisable(GL11.GL_BLEND);
        GL11.glEnable(GL11.GL_DEPTH_TEST);
        GL11.glDepthFunc(GL11.GL_LESS);
        GL20.glUseProgram(landProgram);
        GL13.glActiveTexture(GL13.GL_TEXTURE0);
        GL11.glBindTexture(GL31.GL_TEXTURE_BUFFER, landTexels);
        GL20.glUniform1f(uFocal, (float) chase.focal);
        GL20.glUniform3f(uCamera, (float) chase.eye[0], (float) chase.eye[1], (float) chase.eye[2]);
        GL20.glUniform4f(uOrientation, (float) chase.a, (float) chase.b, (float) chase.s, (float) chase.c);
        GL20.glUniform4f(uLight, ((tint >> 16) & 255) / 255f, ((tint >> 8) & 255) / 255f, (tint & 255) / 255f, (float) chase.height);
        GL30.glBindVertexArray(emptyMesh);
        GL31.glDrawArraysInstanced(GL11.GL_TRIANGLES, 0, 18, landCount);
        GL11.glDisable(GL11.GL_DEPTH_TEST);
        GL11.glEnable(GL11.GL_BLEND);
        LAND.resolved();
    }

    // ------------------------------------------------------------------ the shower: a true rear chase

    private static void shower(CosmicCanvas g, Cast cast, double age, boolean still, int width) {
        double chase = ease((age - .06) / .55);
        if (age <= 0) return;
        Scenery s = scenery();
        // The whole chase shakes together over the last 1.55 seconds; the flames and flash stay in screen space.
        g.save();
        double approach = age - DIVE + 1.55;
        if (approach > 0 && !still && impact) {
            double strength = pow(ease(approach / 1.55), 1.25), phase = TAU * approach;
            double dx = strength * (6.8 * sin(phase * 6.4) + 3.2 * sin(phase * 11.2 + .6));
            double dy = strength * (5.5 * sin(phase * 7.8 + 1.1) + 2.5 * sin(phase * 12.7));
            double overscan = 1 + .027 * strength;
            g.translate(640 + dx, 360 + dy);
            g.scale(overscan, overscan);
            g.translate(-640, -360);
        }
        double dive = sat(age / DIVE);
        Chase view = new Chase(dive);
        g.save();
        g.alpha = chase;
        g.image(LAND.texture, 0, 0, 1280, 720, true, false, false);
        g.restore();

        double[] centre = view.project(0, 0, 0);
        double gather = ease((age - DIVE + .4) / .45), open = ease(age / .68), scale = open * (1 - gather);
        double x = centre[0], y = mix(341, centre[1], chase), visible = ease(age / .075);
        g.save();
        g.translate(x, y);
        // Distant wind streaks, quieter than the material coming off the rock.
        for (double[] spark : s.sparks) {
            double a = spark[0], b = spark[1], c = spark[2], d = spark[3];
            double u = (b + (age * 1.85 + age * age * .47) * (.73 + d * .58)) % 1, r = 110 + u * u * 680;
            double velocity = .64 + dive * .69 + .76 * pow(dive, 7);
            g.save();
            g.rotate(a * TAU);
            g.alpha = visible * open * sin(Math.PI * u) * (.14 + .23 * dive) * (.42 + .58 * c);
            double length = velocity * (22 + u * u * 440 * c), thick = 1 + 2.8 * c * u;
            int mid = dive > .81 ? 0xffffb046 : 0xffe7faff;
            g.rect(r, 0, length * .73, thick, 0x00ffffff, mid);
            g.rect(r + length * .73, 0, length * .27, thick, mid, 0x00ffffff);
            g.restore();
        }
        // The core: one sustained charge after the split, with no cyclic highlights.
        double energy = .14 + .86 * pow(ease((dive - .05) / .82), 1.45);
        g.alpha = visible;
        emit(g, visible * energy);
        Shock shock = new Shock(SPLIT + age, visible * (.74 + .26 * dive) * (1 - gather), view, centre, 0, 0, 1, 0);
        shock.draw(g, width, false);
        g.alpha = visible;
        g.image(SHELL.texture, -128, -128, 256, 256, true, false, false);
        g.save();
        g.op(CosmicCanvas.Op.LIGHTER);
        g.alpha = visible * energy * .48;
        g.image(SHELL.texture, -128, -128, 256, 256, true, false, false);
        g.restore();

        shock.draw(g, width, true);
        g.save();
        g.alpha = visible * open * (1 - gather);
        shed(g, cast.tint, view, centre, age, dive);
        g.restore();

        // Every other pull on its own spiral around the flight axis.
        int n = cast.streams.length;
        double[][] heads = new double[n][];
        for (int i = 0; i < n; i++) {
            int color = cast.streams[i];
            double phase = TAU * i / n + age * 1.87, offset = .55 * sin(i * 2.1 + age * 2.6);
            heads[i] = stream(view, centre, scale, offset, phase, 0);
            double[] previous = heads[i];
            for (int j = 1; j <= 40; j++) {
                double u = j / 40.0;
                double[] p = stream(view, centre, scale, offset, phase, u);
                g.alpha = visible * scale * pow(1 - u, 1.55);
                g.line(previous[0], previous[1], p[0], p[1], 19 - 12 * u, 0x44000000 | color);
                g.line(previous[0], previous[1], p[0], p[1], 6 - 5 * u, 0xff000000 | color);
                g.line(previous[0], previous[1], p[0], p[1], 1.6 - u, 0xadfffafa);
                previous = p;
            }
        }
        // The stars' coloured halo: a 10 px canvas shadow around every head.
        g.alpha = 1;
        if (n > 0 && SHADOW_B.texture != 0) g.image(SHADOW_B.texture, -640, -360, 1280, 720, true, false, false);
        for (int i = 0; i < n; i++) {
            g.save();
            g.translate(heads[i][0], heads[i][1]);
            g.alpha = visible * scale;
            double r = 185 / heads[i][2];
            g.wash(0, 0, r * 4, r * 4, cast.streams[i], .92);
            g.star(r * 2.04, 0xff000000 | cast.streams[i]);
            g.star(r * 1.22, 0xffffffff);
            g.restore();
        }
        g.restore();
        g.restore();
        reentry(g, age);
    }

    /** A point on a pull's spiral, relative to the core, with its depth. */
    private static double[] stream(Chase view, double[] centre, double scale, double offset, double phase, double u) {
        return orbit(view, centre, view.lens() * scale * (3.5 + offset + 7 * u), scale * (2.9 + .2 * cos(phase * 3) + u * .35), phase - u * 1.62);
    }

    /** A point h along the flight axis toward the eye and r out from it, relative to the core, with its depth. */
    private static double[] orbit(Chase view, double[] centre, double h, double r, double theta) {
        double len = hypot(.62, .08), norm = hypot(len, 1), a = .08 / len, b = .62 / len;
        double p = r * cos(theta), q = r * sin(theta);
        double[] at = view.project(.62 * h - a * p - b * q / norm, h + len * q / norm, .08 * h + b * p - a * q / norm);
        return new double[] {at[0] - centre[0], at[1] - centre[1], at[2]};
    }

    /** The core turned by the chase, projected into the shell, then blurred for its glow. */
    private static void chaseShell(Cast cast, double age) {
        double dive = sat(age / DIVE), gather = ease((age - DIVE + .4) / .45);
        Chase view = new Chase(dive);
        double[] centre = view.project(0, 0, 0);
        double yaw = age * 1.74 + .7, tilt = age * .95 + .23;
        double[][] axis = {{cos(yaw), sin(yaw) * sin(tilt), sin(yaw) * cos(tilt)}, {0, cos(tilt), -sin(tilt)}, {-sin(yaw), cos(yaw) * sin(tilt), cos(yaw) * cos(tilt)}};
        double size = .315 * (1 - gather * .25);
        int n = 0, count = cast.core.size() * 3;
        double[][] points = new double[count][];
        int[] colors = new int[count], sides = new int[count];
        long[] sorted = new long[count];
        int[][] corners = {{-1, -1}, {1, -1}, {1, 1}, {-1, 1}};
        int[] overlay = {0x42100826, 0x0a160820, 0x6817081e};
        for (Block o : cast.core) {
            double[] mid = {o.x, o.y, o.z}, w = {o.w, o.h, o.d};
            for (int i = 0; i < 3; i++) {
                int m = (i + 1) % 3;
                double[] near = mid.clone();
                near[i] += .1;
                int sign = corner(view, axis, size, near)[2] < corner(view, axis, size, mid)[2] ? 1 : -1;
                double[] at = new double[8];
                double depth = 0;
                for (int k = 0; k < 4; k++) {
                    double[] p = new double[3];
                    for (int j = 0; j < 3; j++) p[j] = mid[j] + w[j] * .5 * (j == i ? sign : j == m ? corners[k][0] : corners[k][1]);
                    double[] q = corner(view, axis, size, p);
                    at[k * 2] = q[0] - centre[0];
                    at[k * 2 + 1] = q[1] - centre[1];
                    depth += q[2];
                }
                points[n] = at;
                colors[n] = o.color;
                sides[n] = i;
                sorted[n] = key(-depth, n);
                n++;
            }
        }
        Arrays.sort(sorted, 0, n);
        beginShell();
        for (int k = 0; k < n; k++) {
            int i = (int) (sorted[k] & 0xffffff);
            double[] p = points[i];
            SURFACE.face(p[0], p[1], p[2], p[3], p[4], p[5], p[6], p[7], .55, 0xff000000 | colors[i]);
            SURFACE.quad(p[0], p[1], p[2], p[3], p[4], p[5], p[6], p[7], overlay[sides[i]]);
        }
        endShell(true);
    }

    private static double[] corner(Chase view, double[][] axis, double size, double[] p) {
        double[] v = new double[3];
        for (int j = 0; j < 3; j++) v[j] = (axis[0][j] * p[0] + axis[1][j] * p[1] + axis[2][j] * p[2]) * size;
        return view.project(v[0], v[1], v[2]);
    }

    /** The stars' shapes in their own colours, blurred by the canvas shadow's 5 px. */
    private static void starShadows(Cast cast, double age) {
        double gather = ease((age - DIVE + .4) / .45), scale = ease(age / .68) * (1 - gather), visible = ease(age / .075);
        Chase view = new Chase(sat(age / DIVE));
        double[] centre = view.project(0, 0, 0);
        SHADOW.bind(640, 360, 4);
        SHADOW.clear(0, 0, 0, 0);
        SURFACE.begin(-640, -360, 1280, 720);
        int n = cast.streams.length;
        for (int i = 0; i < n; i++) {
            double[] at = stream(view, centre, scale, .55 * sin(i * 2.1 + age * 2.6), TAU * i / n + age * 1.87, 0);
            SURFACE.save();
            SURFACE.translate(at[0], at[1]);
            SURFACE.alpha = visible * scale;
            SURFACE.star(185 / at[2] * 2.04, 0xff000000 | cast.streams[i]);
            SURFACE.restore();
        }
        SURFACE.flush();
        int source = SHADOW.resolved();
        GL11.glDisable(GL11.GL_BLEND);
        GL20.glUseProgram(blurProgram);
        GL20.glUniform1f(uSigma, 2.5f);
        GL20.glUniform4f(uSource, 1, 0, 0, 0);
        SHADOW_A.bind(640, 360, 0);
        CosmicGl.bind(0, source);
        GL20.glUniform2f(uStep, 1 / 640f, 0);
        CosmicCanvas.drawQuad(CosmicCanvas.FULL);
        SHADOW_B.bind(640, 360, 0);
        CosmicGl.bind(0, SHADOW_A.texture);
        GL20.glUniform2f(uStep, 0, 1 / 360f);
        CosmicCanvas.drawQuad(CosmicCanvas.FULL);
        GL11.glEnable(GL11.GL_BLEND);
    }

    private static void drawFire(double age) {
        double power = ease((age - DIVE + .85) / .85), rush = sat((age - DIVE + .42) / .42);
        FIRE.bind(480, 270, 0);
        FIRE.clear(0, 0, 0, 0);
        GL11.glDisable(GL11.GL_BLEND);
        GL20.glUseProgram(fireProgram);
        CosmicGl.bind(0, fieldTexture);
        GL20.glUniform1f(uAge, (float) age);
        GL20.glUniform1f(uPower, (float) power);
        GL20.glUniform1f(uRush, (float) rush);
        CosmicCanvas.drawQuad(CosmicCanvas.FULL);
        GL11.glEnable(GL11.GL_BLEND);
    }

    /** The red wash, the burning edges of the lens and the last burst of light. */
    private static void reentry(CosmicCanvas g, double age) {
        double power = ease((age - DIVE + .85) / .85), rush = sat((age - DIVE + .42) / .42);
        if (power == 0) return;
        g.save();
        g.alpha = .38 * power * power + .33 * pow(rush, 3);
        g.rect(0, 0, 1280, 720, 0xffed0006);
        g.alpha = 1;
        g.image(FIRE.texture, 0, 0, 1280, 720, true, false, false);
        g.wash(640, 360, 900, 56, 0xff9c3e, pow(rush, 6));
        double burst = ease((age - DIVE + .09) / .09);
        if (burst > 0) g.wash(640, 360, 1800 * burst, 1250 * burst, 0xfff8cd, burst);
        g.restore();
    }

    // ------------------------------------------------------------------ the atmosphere

    private static final int[] AIR = {0xff438dd9, 0xff8cd9ff, 0xffffe1c9, 0xffc9f6ff, 0xff55ceff, 0xff2678cf, 0xff193978, 0xff101637, 0xff050a21};
    private static final double[] AIR_AT = {0, .065, .1, .116, .15, .235, .44, .7, 1};

    private static void atmosphere(CosmicCanvas g, double t, double focus, double entry) {
        if (entry <= 0) return;
        g.save();
        g.alpha *= entry;
        double horizon = 310 + 275 * focus, depth = 2900 + 1900 * focus;
        g.gradient(0, 0, 1280, 720, true, 612, horizon + depth, depth - 80, depth + 650, AIR, AIR_AT);
        double dx = -84 - 18 * t, dy = -143 + 134 * focus;
        g.translate(dx, dy);
        g.op(CosmicCanvas.Op.LIGHTER);
        g.image(galaxyTexture, 0, 0, 1680, 880, false, false, false);
        for (double[] beacon : scenery().beacons) {
            double x = beacon[0], y = beacon[1], r = beacon[2];
            double light = (.62 + .28 * sin(t * 1.8 + beacon[3])) * sat((horizon - y - dy) / 115);
            g.wash(x, y, 11 * r, 11 * r, 0x568fff, light * .51);
            g.wash(x, y, r * 5, r * .9, 0xfffdfa, light);
            g.wash(x, y, r * .8, r * 7, 0xd7fcff, light);
        }
        g.restore();
    }

    // ------------------------------------------------------------------ one frame

    /** Draws the opening at t seconds into its own layer, width pixels wide (16:9). Returns its texture. */
    static int render(Cast cast, double t, int width, boolean still) {
        prepare();
        Scenery s = scenery();
        if (still) t = min(t, 1);
        double focus = ease((t - 1.32) / 2.58), entry = ease((t - 1.55) / 1.88), age = max(0, t - SPLIT);
        double shock = ease(age / .65), heat = ease((t - 3.5) / 1.28);
        boolean flash = t >= IMPACT;
        double fall = 1 - pow(1 - sat(t / 3.32), 1.35), x = 1130 - 490 * fall, y = 32 + 264 * fall + 50 * focus + 6 * sin(t * 4) * focus;
        double size = 3 + 5 * fall + 48 * pow(focus, 1.6) + heat * 5;

        CosmicCanvas g = G;
        if (!flash && age > 0) {
            drawLand(new Chase(sat(age / DIVE)), cast.tint, width);
            if (cast.streams.length > 0) starShadows(cast, age);
            if (ease((age - DIVE + .85) / .85) > 0) drawFire(age);
        }
        MAIN.bind(width, (int) Math.round(width * 9 / 16.0), 4);
        MAIN.clear(0, 0, 0, 0);
        g.begin(0, 0, 1280, 720);
        if (flash) {
            g.rect(0, 0, 1280, 720, impact ? 0xffffffff : 0xff0b1630);
        } else if (age > .76) {
            chaseShell(cast, age);
            resume(g, width);
            shower(g, cast, age, still, width);
        } else {
            double zoom = 1 + focus * focus * 5.4, approach = ease((t - 1.15) / 1.95);
            double planet = 218 * zoom, arc = .87 - .71 * approach;
            double px = 453 + 174 * approach - planet * sin(arc) + 166 * (1 - approach), py = 421 + planet * cos(arc) - 140 + 120 * focus;
            g.save();
            g.alpha = 1 - shock;
            g.wash(px, py, planet * 1.58, planet * 1.58, 0x238cff, .76);
            g.gradient(0, 0, 1280, 720, true, px, py, planet * .9, planet * 1.19, new int[] {0x00346df8, 0xbf79e8ff, 0x5c388cff, 0x00285dfe}, new double[] {0, .37, .53, 1});
            atmosphere(g, t, focus, entry);
            double yaw = .44 + t * .127, pitch = .31 - .20 * focus;
            g.save();
            g.alpha *= 1 - ease((focus - .56) / .39);
            if (g.alpha > 0) boxes(g, s.globe, px, py, planet / RADIUS, yaw, pitch, -1, planet / RADIUS * 1.6);
            g.restore();
            g.wash(px, py + 30 * zoom, 405 * zoom, 93 * zoom, 0x64ceff, .17 + entry * .42);
            g.save();
            g.alpha *= .62 * ease((focus - .47) / .39);
            double drift = pow(max(0, t - 2.8), 2);
            if (g.alpha > 0) boxes(g, s.clouds, 610 - 8 * t + 76 * drift, 276 + focus * 956 - 42 * drift, 11.4 * zoom, yaw, pitch, -1, 11.4 * zoom * 6);
            g.restore();
            g.restore();

            g.save();
            g.alpha = 1 - shock;
            wake(g, cast.tint, t, x, y, size, focus, heat);
            Shock gas = new Shock(t, ease((entry - .09) / .83) * (1 - shock), null, null, x, y, size, focus);
            gas.draw(g, width, false);
            boxes(g, s.rock, x, y, size * .31, t * 1.2, t * .65, age, 0);
            if (heat > 0 && shock < 1) {
                g.flush();
                beginShell();
                boxes(SURFACE, cast.core, 0, 0, size * .31, t * 1.2, t * .65, age, 0);
                endShell(true);
                resume(g, width);
                g.translate(x, y);
                g.alpha = heat * (1 - shock);
                emit(g, g.alpha * heat * (1 - ease(age / .065)));
                if (age == 0) g.image(SHELL.texture, -128, -128, 256, 256, true, false, false);
            }
            g.restore();
            gas.draw(g, width, true);
            g.wash(x, y, 62, 62, 0xfffaff, 1 - focus);
            g.wash(x, y, 3, 36, 0xfffefe, 1 - focus);
            if (age > 0) {
                g.save();
                g.alpha = .45 * (1 - shock);
                g.circle(x, y, age * 1460, 2, 0xff000000 | cast.tint);
                for (double[] spark : s.sparks) {
                    double r = 60 + age * (450 + spark[1] * 1300), w = 2 + spark[3] * 7;
                    g.rect(x + r * cos(spark[0] * TAU), y + r * sin(spark[0] * TAU), w, w, 0xff000000 | (spark[2] > .5 ? cast.tint : 0xfff4ca));
                }
                g.restore();
                g.wash(x, y, 835, 670, 0xffffff, (1 - ease(age / .34)) * 1.15);
                g.wash(x, y, 130, 130, cast.tint, 1 - shock);
                g.flush();
                chaseShell(cast, age);
                resume(g, width);
                shower(g, cast, age, still, width);
            }
        }
        g.flush();
        return MAIN.resolved();
    }

    /** Returns to the main layer after drawing into another target. */
    private static void resume(CosmicCanvas g, int width) {
        MAIN.bind(width, (int) Math.round(width * 9 / 16.0), 4);
        g.resume();
    }

    static int readable() { return MAIN.readable(); }
}
