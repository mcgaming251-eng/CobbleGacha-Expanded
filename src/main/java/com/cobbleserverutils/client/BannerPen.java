package com.cobbleserverutils.client;

import java.nio.FloatBuffer;
import java.util.ArrayDeque;
import java.util.Arrays;
import java.util.HashMap;
import java.util.Map;
import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL12;
import org.lwjgl.opengl.GL13;
import org.lwjgl.opengl.GL14;
import org.lwjgl.opengl.GL15;
import org.lwjgl.opengl.GL20;
import org.lwjgl.opengl.GL30;
import org.lwjgl.system.MemoryUtil;

/**
 * The part of a web canvas that GPT's banner scenes draw with, as triangles for the graphics card: filled and stroked
 * shapes, gradients, soft glows, and a stack of transforms. Everything goes into one batch, in the order it was drawn.
 */
final class BannerPen {
    /** Colours from start to end. Its row in the texture of gradients is found once and kept. */
    record Ramp(int row) {}
    /** A ramp laid over the shape from one point to another. */
    record Fill(Ramp ramp, double x, double y, double dx, double dy, int color) {}

    private static final int FLOATS = 9, WIDE = 256, ROWS = 1024;
    private static final Map<String, Ramp> RAMPS = new HashMap<>();
    private static final FloatBuffer COLORS = MemoryUtil.memAllocFloat(WIDE * ROWS * 4);
    private static final Ramp PLAIN = ramp(0xffffffff), GLOW = ramp(0xffffffff, 0x99ffffff, 0x38ffffff, 0x09ffffff, 0x00ffffff);
    private static int program, vao, vbo, ramps, uploaded, buffered;
    private static FloatBuffer floats = MemoryUtil.memAllocFloat(FLOATS * 60000);

    private double a = 1, b, c, d = 1, e, f;
    private final ArrayDeque<double[]> saved = new ArrayDeque<>();
    double alpha = 1;

    void start() {
        // There is room for the colours of many banners, but not for all of them at once.
        if (RAMPS.size() > ROWS - 400) {
            RAMPS.values().removeIf(ramp -> ramp.row > GLOW.row);
            uploaded = RAMPS.size();
        }
        floats.clear();
        saved.clear();
        a = d = alpha = 1;
        b = c = e = f = 0;
    }

    // ------------------------------------------------------------------ transforms

    void save() { saved.push(new double[] {a, b, c, d, e, f, alpha}); }

    void restore() {
        double[] s = saved.pop();
        a = s[0]; b = s[1]; c = s[2]; d = s[3]; e = s[4]; f = s[5]; alpha = s[6];
    }

    void translate(double x, double y) { e += a * x + c * y; f += b * x + d * y; }
    void scale(double x, double y) { a *= x; b *= x; c *= y; d *= y; }

    void rotate(double angle) {
        double cos = Math.cos(angle), sin = Math.sin(angle), na = a * cos + c * sin, nb = b * cos + d * sin;
        c = c * cos - a * sin;
        d = d * cos - b * sin;
        a = na;
        b = nb;
    }

    // ------------------------------------------------------------------ colours

    static Ramp ramp(int... argb) {
        return RAMPS.computeIfAbsent(Arrays.toString(argb), key -> {
            int row = RAMPS.size();
            if (row >= ROWS) throw new IllegalStateException("Too many banner gradients");
            for (int i = 0; i < WIDE; i++) {
                double at = argb.length == 1 ? 0 : i / (WIDE - 1d) * (argb.length - 1);
                int from = Math.min((int) at, Math.max(0, argb.length - 2)), to = Math.min(from + 1, argb.length - 1);
                float part = (float) (at - from), alpha = mix(argb[from] >>> 24, argb[to] >>> 24, part);
                for (int channel = 0; channel < 4; channel++) {
                    int shift = 16 - 8 * channel;
                    COLORS.put((row * WIDE + i) * 4 + channel, channel == 3 ? alpha : alpha * mix(argb[from] >> shift & 255, argb[to] >> shift & 255, part));
                }
            }
            return new Ramp(row);
        });
    }

    private static float mix(int from, int to, float part) { return (from + (to - from) * part) / 255; }

    static Fill grad(double x, double y, double u, double v, int... argb) {
        double dx = u - x, dy = v - y, length = dx * dx + dy * dy;
        if (length == 0) return flat(argb[argb.length - 1]);
        return new Fill(ramp(argb), x, y, dx / length, dy / length, 0xffffffff);
    }

    static Fill flat(int argb) { return new Fill(PLAIN, 0, 0, 0, 0, argb); }

    // ------------------------------------------------------------------ corners

    /** One corner. u and v are its place in the gradient; a round glow keeps both, a straight gradient only u. */
    private void corner(double x, double y, double u, double v, float row, int argb) {
        if (floats.remaining() < FLOATS) {
            var larger = MemoryUtil.memAllocFloat(floats.capacity() * 2);
            larger.put(floats.flip());
            MemoryUtil.memFree(floats);
            floats = larger;
        }
        float strength = (float) ((argb >>> 24) / 255d * alpha);
        floats.put((float) (a * x + c * y + e)).put((float) (b * x + d * y + f)).put((float) u).put((float) v).put(row)
                .put((argb >> 16 & 255) / 255f * strength).put((argb >> 8 & 255) / 255f * strength).put((argb & 255) / 255f * strength).put(strength);
    }

    private void corner(double x, double y, Fill fill) {
        corner(x, y, (x - fill.x) * fill.dx + (y - fill.y) * fill.dy, 0, fill.ramp.row, fill.color);
    }

    private void triangle(double x, double y, double u, double v, double s, double t, Fill fill) {
        corner(x, y, fill);
        corner(u, v, fill);
        corner(s, t, fill);
    }

    // ------------------------------------------------------------------ shapes

    void rect(double x, double y, double w, double h, Fill fill) {
        triangle(x, y, x + w, y, x + w, y + h, fill);
        triangle(x, y, x + w, y + h, x, y + h, fill);
    }

    void fog(double x, double y, double r, int rgb, double opacity, double aspect) {
        double before = alpha;
        alpha *= opacity;
        int color = 0xff000000 | rgb;
        double[][] ends = {{-1, -1}, {1, -1}, {1, 1}, {-1, -1}, {1, 1}, {-1, 1}};
        // A negative row asks the shader for the distance from the middle.
        for (double[] end : ends) corner(x + end[0] * r, y + end[1] * r * aspect, end[0], end[1], -1 - GLOW.row, color);
        alpha = before;
    }

    static double[] round(double x, double y, double r) {
        int steps = Math.clamp((int) (r * 1.6) + 8, 8, 72);
        double[] points = new double[steps * 2];
        for (int i = 0; i < steps; i++) {
            points[i * 2] = x + r * Math.cos(2 * Math.PI * i / steps);
            points[i * 2 + 1] = y + r * Math.sin(2 * Math.PI * i / steps);
        }
        return points;
    }

    void circle(double x, double y, double r, Fill fill) { if (r > 0) fan(x, y, round(x, y, r), fill); }

    /** Fills an outline of which every corner can be seen from x, y. */
    void fan(double x, double y, double[] p, Fill fill) {
        for (int i = 0, n = p.length; i < n; i += 2) triangle(x, y, p[i], p[i + 1], p[(i + 2) % n], p[(i + 3) % n], fill);
    }

    /** Fills any simple outline, however it bends inwards. */
    void fill(double[] p, Fill fill) {
        int n = p.length / 2;
        double area = 0;
        for (int i = 0; i < n; i++) area += p[i * 2] * p[(i + 1) % n * 2 + 1] - p[(i + 1) % n * 2] * p[i * 2 + 1];
        double way = Math.signum(area);
        int[] left = new int[n];
        for (int i = 0; i < n; i++) left[i] = i;
        while (n > 3) {
            int ear = -1;
            for (int i = 0; i < n && ear < 0; i++) {
                int q = left[(i + n - 1) % n], r = left[i], s = left[(i + 1) % n];
                if (side(p, q, r, s) * way <= 0) continue;
                boolean empty = true;
                for (int j = 0; j < n && empty; j++) {
                    int o = left[j];
                    if (o != q && o != r && o != s) empty = side(p, q, r, o) * way < 0 || side(p, r, s, o) * way < 0 || side(p, s, q, o) * way < 0;
                }
                if (empty) ear = i;
            }
            if (ear < 0) ear = 0;
            triangle(p, left[(ear + n - 1) % n], left[ear], left[(ear + 1) % n], fill);
            System.arraycopy(left, ear + 1, left, ear, --n - ear);
        }
        triangle(p, left[0], left[1], left[2], fill);
    }

    private void triangle(double[] p, int q, int r, int s, Fill fill) { triangle(p[q * 2], p[q * 2 + 1], p[r * 2], p[r * 2 + 1], p[s * 2], p[s * 2 + 1], fill); }

    private static double side(double[] p, int q, int r, int s) {
        return (p[r * 2] - p[q * 2]) * (p[s * 2 + 1] - p[q * 2 + 1]) - (p[r * 2 + 1] - p[q * 2 + 1]) * (p[s * 2] - p[q * 2]);
    }

    /** What two bulging outlines have in common. */
    static double[] common(double[] subject, double[] clip) {
        double[] now = subject;
        int m = clip.length;
        for (int i = 0; i < m && now.length > 0; i += 2) {
            double x = clip[i], y = clip[i + 1], dx = clip[(i + 2) % m] - x, dy = clip[(i + 3) % m] - y;
            double[] next = new double[now.length * 2 + 4];
            int count = 0, n = now.length;
            for (int j = 0; j < n; j += 2) {
                double px = now[j], py = now[j + 1], qx = now[(j + 2) % n], qy = now[(j + 3) % n];
                double p = dx * (py - y) - dy * (px - x), q = dx * (qy - y) - dy * (qx - x);
                if (p >= 0) { next[count++] = px; next[count++] = py; }
                if (p >= 0 != q >= 0) { next[count++] = px + (qx - px) * p / (p - q); next[count++] = py + (qy - py) * p / (p - q); }
            }
            now = Arrays.copyOf(next, count);
        }
        return now;
    }

    /** The space between two lines with the same number of points. */
    void strip(double[] p, double[] q, Fill fill) {
        for (int i = 0; i + 3 < p.length; i += 2) {
            triangle(p[i], p[i + 1], q[i], q[i + 1], q[i + 2], q[i + 3], fill);
            triangle(p[i], p[i + 1], q[i + 2], q[i + 3], p[i + 2], p[i + 3], fill);
        }
    }

    /** An open line with square ends, or a closed one whose last point repeats the first. */
    void stroke(double[] p, double width, Fill fill) {
        int n = p.length / 2;
        if (n < 2) return;
        boolean closed = n > 3 && Math.hypot(p[0] - p[n * 2 - 2], p[1] - p[n * 2 - 1]) < 1e-6;
        double[] left = new double[n * 2], right = new double[n * 2];
        for (int i = 0; i < n; i++) {
            int before = i > 0 ? i - 1 : closed ? n - 2 : 0, after = i < n - 1 ? i + 1 : closed ? 1 : n - 1;
            double ux = p[i * 2] - p[before * 2], uy = p[i * 2 + 1] - p[before * 2 + 1], vx = p[after * 2] - p[i * 2], vy = p[after * 2 + 1] - p[i * 2 + 1];
            double u = Math.hypot(ux, uy), v = Math.hypot(vx, vy);
            if (u < 1e-9) { ux = vx; uy = vy; u = v; }
            if (v < 1e-9) { vx = ux; vy = uy; v = u; }
            if (u < 1e-9) { left[i * 2] = right[i * 2] = p[i * 2]; left[i * 2 + 1] = right[i * 2 + 1] = p[i * 2 + 1]; continue; }
            double nx = -uy / u - vy / v, ny = ux / u + vx / v, length = nx * nx + ny * ny;
            // Corners are pointed, up to three times the width of the line.
            double reach = length < .05 ? 0 : Math.min(width / length, 1.5 * width / Math.sqrt(length));
            if (reach == 0) { nx = -uy / u; ny = ux / u; reach = width / 2; }
            left[i * 2] = p[i * 2] + nx * reach; left[i * 2 + 1] = p[i * 2 + 1] + ny * reach;
            right[i * 2] = p[i * 2] - nx * reach; right[i * 2 + 1] = p[i * 2 + 1] - ny * reach;
        }
        strip(left, right, fill);
    }

    static double[] bend(double x, double y, double r, double start, double end) {
        int steps = Math.clamp((int) Math.ceil(Math.abs(end - start) / (2 * Math.PI) * (r * 1.6 + 8)), 2, 128);
        double[] points = new double[steps * 2 + 2];
        for (int i = 0; i <= steps; i++) {
            double angle = start + (end - start) * i / steps;
            points[i * 2] = x + r * Math.cos(angle);
            points[i * 2 + 1] = y + r * Math.sin(angle);
        }
        return points;
    }

    /** Points along a curve after its first, written into p from the given place on; returns the place after them. */
    static int curve(double[] p, int at, double x0, double y0, double x1, double y1, double x2, double y2, double x3, double y3, int steps) {
        for (int i = 1; i <= steps; i++) {
            double t = i / (double) steps, s = 1 - t, q = s * s * s, r = 3 * s * s * t, u = 3 * s * t * t, v = t * t * t;
            p[at++] = q * x0 + r * x1 + u * x2 + v * x3;
            p[at++] = q * y0 + r * y1 + u * y2 + v * y3;
        }
        return at;
    }

    // ------------------------------------------------------------------ onto the graphics card

    /** Draws the batch into what is bound, w by h in the scene's own measure, with its top at the first row of pixels. */
    void finish(double w, double h) {
        if (program == 0) {
            program = CosmicGl.program("""
                    in vec2 place; in vec3 at; in vec4 tint; uniform vec2 size; out vec3 spot; out vec4 tone;
                    void main() { spot = at; tone = tint; gl_Position = vec4(place / size * 2. - 1., 0., 1.); }
                    """, """
                    uniform sampler2D ramps; in vec3 spot; in vec4 tone; out vec4 frag;
                    void main() {
                        bool round = spot.z < -.5;
                        float t = clamp(round ? length(spot.xy) : spot.x, 0., 1.), row = round ? -1. - spot.z : spot.z;
                        vec4 color = texture(ramps, vec2((t * 255. + .5) / 256., (floor(row + .5) + .5) / 1024.)) * tone;
                        // A grain too fine to see, so that the wide dark gradients do not fall into bands.
                        float grain = fract(52.9829189 * fract(dot(gl_FragCoord.xy, vec2(.06711056, .00583715)))) - .5;
                        frag = vec4(max(color.rgb + grain * color.a / 255., 0.), color.a);
                    }
                    """, "place", "at", "tint");
            vao = GL30.glGenVertexArrays();
            vbo = GL15.glGenBuffers();
            GL30.glBindVertexArray(vao);
            GL15.glBindBuffer(GL15.GL_ARRAY_BUFFER, vbo);
            CosmicGl.layout(2, 3, 4);
            GL13.glActiveTexture(GL13.GL_TEXTURE0);
            ramps = CosmicGl.texture(WIDE, ROWS, GL30.GL_RGBA16F, GL11.GL_RGBA, GL11.GL_FLOAT, null, GL11.GL_LINEAR, GL12.GL_CLAMP_TO_EDGE);
        }
        CosmicGl.bind(0, ramps);
        if (uploaded < RAMPS.size()) {
            GL11.glTexSubImage2D(GL11.GL_TEXTURE_2D, 0, 0, uploaded, WIDE, RAMPS.size() - uploaded, GL11.GL_RGBA, GL11.GL_FLOAT, COLORS.slice(uploaded * WIDE * 4, (RAMPS.size() - uploaded) * WIDE * 4));
            uploaded = RAMPS.size();
        }
        floats.flip();
        GL30.glBindVertexArray(vao);
        GL15.glBindBuffer(GL15.GL_ARRAY_BUFFER, vbo);
        // A fresh store each time, so the card never has to wait for the picture before.
        buffered = Math.max(buffered, floats.limit());
        GL15.glBufferData(GL15.GL_ARRAY_BUFFER, buffered * 4L, GL15.GL_STREAM_DRAW);
        GL15.glBufferSubData(GL15.GL_ARRAY_BUFFER, 0, floats);
        GL20.glUseProgram(program);
        GL20.glUniform1i(CosmicGl.at(program, "ramps"), 0);
        GL20.glUniform2f(CosmicGl.at(program, "size"), (float) w, (float) h);
        GL14.glBlendFuncSeparate(GL11.GL_ONE, GL11.GL_ONE_MINUS_SRC_ALPHA, GL11.GL_ONE, GL11.GL_ONE_MINUS_SRC_ALPHA);
        GL11.glDrawArrays(GL11.GL_TRIANGLES, 0, floats.limit() / FLOATS);
    }
}
