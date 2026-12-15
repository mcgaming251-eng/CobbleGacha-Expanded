package com.cobbleserverutils.client;

import java.nio.FloatBuffer;
import java.util.ArrayDeque;
import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL14;
import org.lwjgl.opengl.GL15;
import org.lwjgl.opengl.GL20;
import org.lwjgl.opengl.GL30;
import org.lwjgl.system.MemoryUtil;

/**
 * The parts of a browser's 2D canvas that GPT's page uses, drawn with OpenGL into an anti-aliased target: an affine
 * transform, a global alpha, fills, strokes, gradients, images and the source-over, lighter and screen operators.
 * Colours are 0xAARRGGBB, interpolated without premultiplying, and stored premultiplied, as a canvas does.
 */
final class CosmicCanvas {
    enum Op { OVER, LIGHTER, SCREEN }

    private static final int FLOATS = 9;
    /** Falloffs: none, GPT's wash (40% at .38), a straight fade, and the sky's clouds (42% at .42). */
    private static final float FLAT = 0, WASH = 1, GLOW = 2, CLOUD = 3;

    private static int flat, imageProgram, gradientProgram, quad, quadBuffer, stream, streamBuffer;
    private static int uStops, uPlace, uCount, uRadial, uFrom, uTo, uGradientAlpha;
    private static int uImageAlpha, uImageStraight, uImageBoost;

    private FloatBuffer vertices;
    private int count;
    private double scaleX, scaleY, offsetX, offsetY;
    // The current transform, in canvas order a b c d e f.
    private double a = 1, b, c, d = 1, e, f;
    double alpha = 1;
    private Op op = Op.OVER;
    private final ArrayDeque<double[]> saved = new ArrayDeque<>();

    static void prepare() {
        if (flat != 0) return;
        String textured = """
                in vec2 pos; in vec2 uv;
                out vec2 at;
                void main() { gl_Position = vec4(pos, 0., 1.); at = uv; }
                """;
        imageProgram = CosmicGl.program(textured, """
                in vec2 at;
                uniform sampler2D image; uniform float alpha; uniform int straight; uniform int boost;
                out vec4 frag;
                void main() {
                  vec4 c = texture(image, at);
                  if (straight == 1) c.rgb *= c.a;
                  if (boost == 1 && c.a > 0.) {
                    // CSS brightness(1.5) saturate(1.6), each clamped, on the straight colour.
                    vec3 s = clamp(c.rgb/c.a*1.5, 0., 1.);
                    float k = 1.6;
                    s = clamp(vec3(
                      dot(s, vec3(.213+.787*k, .715-.715*k, .072-.072*k)),
                      dot(s, vec3(.213-.213*k, .715+.285*k, .072-.072*k)),
                      dot(s, vec3(.213-.213*k, .715-.715*k, .072+.928*k))), 0., 1.);
                    c.rgb = s*c.a;
                  }
                  frag = c*alpha;
                }
                """, "pos", "uv");
        uImageAlpha = CosmicGl.at(imageProgram, "alpha");
        uImageStraight = CosmicGl.at(imageProgram, "straight");
        uImageBoost = CosmicGl.at(imageProgram, "boost");
        gradientProgram = CosmicGl.program(textured, """
                in vec2 at;
                uniform vec4 stops[9]; uniform float place[9]; uniform int count; uniform int radial;
                uniform vec2 from; uniform vec2 to; uniform float alpha;
                out vec4 frag;
                void main() {
                  // Radial: from is the centre and to holds both radii. Linear: from and to are the end points.
                  float t = radial == 1 ? (length(at-from)-to.x)/(to.y-to.x) : dot(at-from, to-from)/dot(to-from, to-from);
                  vec4 c = stops[0];
                  for (int i = 1; i < count; i++)
                    if (t > place[i-1]) c = mix(stops[i-1], stops[i], clamp((t-place[i-1])/max(1e-6, place[i]-place[i-1]), 0., 1.));
                  float k = c.a*alpha;
                  frag = vec4(c.rgb*k, k);
                }
                """, "pos", "uv");
        uStops = CosmicGl.at(gradientProgram, "stops[0]");
        uPlace = CosmicGl.at(gradientProgram, "place[0]");
        uCount = CosmicGl.at(gradientProgram, "count");
        uRadial = CosmicGl.at(gradientProgram, "radial");
        uFrom = CosmicGl.at(gradientProgram, "from");
        uTo = CosmicGl.at(gradientProgram, "to");
        uGradientAlpha = CosmicGl.at(gradientProgram, "alpha");

        stream = GL30.glGenVertexArrays();
        GL30.glBindVertexArray(stream);
        streamBuffer = GL15.glGenBuffers();
        GL15.glBindBuffer(GL15.GL_ARRAY_BUFFER, streamBuffer);
        CosmicGl.layout(2, 4, 3);
        quad = GL30.glGenVertexArrays();
        GL30.glBindVertexArray(quad);
        quadBuffer = GL15.glGenBuffers();
        GL15.glBindBuffer(GL15.GL_ARRAY_BUFFER, quadBuffer);
        CosmicGl.layout(2, 2);
        flat = CosmicGl.program("""
                in vec2 pos; in vec4 color; in vec3 shape;
                out vec4 tint; out vec3 form;
                void main() { gl_Position = vec4(pos, 0., 1.); tint = color; form = shape; }
                """, """
                in vec4 tint; in vec3 form;
                out vec4 frag;
                void main() {
                  float k = 1., r = length(form.xy);
                  if (form.z > 9.5) {
                    // A stroke with round ends: x and y in half widths, then half the length between the ends plus 10.
                    float off = length(vec2(max(abs(form.x)-(form.z-10.), 0.), form.y));
                    float soft = max(fwidth(form.y), 1e-4);
                    k = clamp((1.-off)/soft+.5, 0., 1.);
                  } else if (form.z < -.005) {
                    // A blurred box, measured in sigmas. Its half width is in the kind; chips are .55 tall to .65 wide.
                    vec2 size = vec2(-form.z, -form.z*.84615);
                    vec2 hi = (form.xy+size)*.85, lo = (form.xy-size)*.85;
                    vec2 edge = .5*(tanh(hi)-tanh(lo));
                    k = edge.x*edge.y;
                  } else if (form.z > 2.5) k = r < .42 ? mix(1., .42, r/.42) : max(0., .42*(1.-(r-.42)/.58));
                  else if (form.z > 1.5) k = max(0., 1.-r);
                  else if (form.z > .5) k = r < .38 ? mix(1., .4, r/.38) : max(0., .4*(1.-(r-.38)/.62));
                  float alpha = tint.a*k;
                  frag = vec4(tint.rgb*alpha, alpha);
                }
                """, "pos", "color", "shape");
    }

    /** Starts drawing into the bound target, showing design units x0..x0+w across and y0..y0+h down. */
    void begin(double x0, double y0, double w, double h) {
        if (vertices == null) vertices = MemoryUtil.memAllocFloat(3 * FLOATS * 20_000);
        scaleX = 2 / w;
        scaleY = -2 / h;
        offsetX = -1 - x0 * scaleX;
        offsetY = 1 - y0 * scaleY;
        a = d = 1;
        b = c = e = f = 0;
        alpha = 1;
        saved.clear();
        vertices.clear();
        count = 0;
        op = Op.OVER;
        blend();
    }

    // ------------------------------------------------------------------ canvas state

    void save() { saved.push(new double[] {a, b, c, d, e, f, alpha, op.ordinal()}); }

    void restore() {
        double[] s = saved.pop();
        a = s[0]; b = s[1]; c = s[2]; d = s[3]; e = s[4]; f = s[5];
        alpha = s[6];
        op(Op.values()[(int) s[7]]);
    }

    void translate(double x, double y) { e += a * x + c * y; f += b * x + d * y; }

    void scale(double x, double y) { a *= x; b *= x; c *= y; d *= y; }

    void rotate(double angle) {
        double cs = Math.cos(angle), sn = Math.sin(angle), na = a * cs + c * sn, nb = b * cs + d * sn;
        c = c * cs - a * sn;
        d = d * cs - b * sn;
        a = na;
        b = nb;
    }

    void op(Op next) {
        if (next == op) return;
        flush();
        op = next;
        blend();
    }

    private void blend() {
        GL11.glEnable(GL11.GL_BLEND);
        switch (op) {
            case OVER -> GL11.glBlendFunc(GL11.GL_ONE, GL11.GL_ONE_MINUS_SRC_ALPHA);
            case LIGHTER -> GL11.glBlendFunc(GL11.GL_ONE, GL11.GL_ONE);
            case SCREEN -> GL14.glBlendFuncSeparate(GL11.GL_ONE, GL11.GL_ONE_MINUS_SRC_COLOR, GL11.GL_ONE, GL11.GL_ONE_MINUS_SRC_ALPHA);
        }
    }

    /** Puts back this canvas's own blending after something else drew into its target. */
    void resume() { blend(); }

    // ------------------------------------------------------------------ shapes

    private void vertex(double x, double y, int argb, double strength, float u, float v, float kind) {
        vertices.put((float) (offsetX + (a * x + c * y + e) * scaleX)).put((float) (offsetY + (b * x + d * y + f) * scaleY))
                .put(((argb >> 16) & 255) / 255f).put(((argb >> 8) & 255) / 255f).put((argb & 255) / 255f)
                .put((float) ((argb >>> 24) / 255f * strength)).put(u).put(v).put(kind);
        count++;
    }

    private void room(int n) { if (vertices.remaining() < n * FLOATS) flush(); }

    void triangle(double x0, double y0, int c0, double x1, double y1, int c1, double x2, double y2, int c2) {
        room(3);
        vertex(x0, y0, c0, alpha, 0, 0, FLAT);
        vertex(x1, y1, c1, alpha, 0, 0, FLAT);
        vertex(x2, y2, c2, alpha, 0, 0, FLAT);
    }

    void quad(double x0, double y0, double x1, double y1, double x2, double y2, double x3, double y3, int argb) {
        triangle(x0, y0, argb, x1, y1, argb, x2, y2, argb);
        triangle(x0, y0, argb, x2, y2, argb, x3, y3, argb);
    }

    void rect(double x, double y, double w, double h, int argb) { quad(x, y, x + w, y, x + w, y + h, x, y + h, argb); }

    /** A rectangle with a left-to-right gradient. */
    void rect(double x, double y, double w, double h, int left, int right) {
        triangle(x, y, left, x + w, y, right, x + w, y + h, right);
        triangle(x, y, left, x + w, y + h, right, x, y + h, left);
    }

    /** A straight stroke with butt ends. */
    void line(double x0, double y0, double x1, double y1, double width, int argb) {
        double dx = x1 - x0, dy = y1 - y0, length = Math.hypot(dx, dy);
        if (length < 1e-9 || width <= 0) return;
        double nx = -dy / length * width / 2, ny = dx / length * width / 2;
        quad(x0 + nx, y0 + ny, x1 + nx, y1 + ny, x1 - nx, y1 - ny, x0 - nx, y0 - ny, argb);
    }

    /** A straight stroke with round ends. */
    void capsule(double x0, double y0, double x1, double y1, double width, int argb) {
        double dx = x1 - x0, dy = y1 - y0, length = Math.hypot(dx, dy), r = width / 2, ratio = length / width;
        double ux = length < 1e-9 ? 1 : dx / length, uy = length < 1e-9 ? 0 : dy / length;
        // One extra tenth of a half width leaves room for the smoothed edge.
        double grow = 1.1, ex = ux * r * grow, ey = uy * r * grow, nx = -ey, ny = ex, end = ratio + grow;
        float kind = (float) (10 + ratio), u = (float) end, v = (float) grow;
        room(6);
        vertex(x0 - ex + nx, y0 - ey + ny, argb, alpha, -u, v, kind);
        vertex(x1 + ex + nx, y1 + ey + ny, argb, alpha, u, v, kind);
        vertex(x1 + ex - nx, y1 + ey - ny, argb, alpha, u, -v, kind);
        vertex(x0 - ex + nx, y0 - ey + ny, argb, alpha, -u, v, kind);
        vertex(x1 + ex - nx, y1 + ey - ny, argb, alpha, u, -v, kind);
        vertex(x0 - ex - nx, y0 - ey - ny, argb, alpha, -u, -v, kind);
    }

    /** The canvas shadow of a chip 1.3 by 1.1 units of 'w' at the origin, blurred by sigma. */
    void softChip(double w, double sigma, int argb) {
        double half = .65 * w / sigma, u = half + 3, v = half * .84615 + 3, x = u * sigma, y = v * sigma;
        float kind = (float) -half, fu = (float) u, fv = (float) v;
        room(6);
        vertex(-x, -y, argb, alpha, -fu, -fv, kind);
        vertex(x, -y, argb, alpha, fu, -fv, kind);
        vertex(x, y, argb, alpha, fu, fv, kind);
        vertex(-x, -y, argb, alpha, -fu, -fv, kind);
        vertex(x, y, argb, alpha, fu, fv, kind);
        vertex(-x, y, argb, alpha, -fu, fv, kind);
    }

    /** How many target pixels one design unit covers, for a target this wide. */
    double pixels(int width) { return Math.hypot(a, b) * scaleX * width / 2; }

    void disc(double x, double y, double r, int argb) {
        int n = 14;
        for (int i = 0; i < n; i++) {
            double p = i * 2 * Math.PI / n, q = (i + 1) * 2 * Math.PI / n;
            triangle(x, y, argb, x + r * Math.cos(p), y + r * Math.sin(p), argb, x + r * Math.cos(q), y + r * Math.sin(q), argb);
        }
    }

    void circle(double x, double y, double r, double width, int argb) {
        int n = 180;
        double inner = Math.max(0, r - width / 2), outer = r + width / 2;
        for (int i = 0; i < n; i++) {
            double p = i * 2 * Math.PI / n, q = (i + 1) * 2 * Math.PI / n;
            quad(x + inner * Math.cos(p), y + inner * Math.sin(p), x + outer * Math.cos(p), y + outer * Math.sin(p),
                    x + outer * Math.cos(q), y + outer * Math.sin(q), x + inner * Math.cos(q), y + inner * Math.sin(q), argb);
        }
    }

    /** GPT's eight-point star at the origin: the given long radius, with the points between pulled in to .245. */
    void star(double r, int argb) {
        for (int k = 0; k < 8; k++) {
            double v = k % 2 == 1 ? r * .245 : r, w = k % 2 == 1 ? r : r * .245, p = k * Math.PI / 4, q = (k + 1) * Math.PI / 4;
            triangle(0, 0, argb, v * Math.cos(p), v * Math.sin(p), argb, w * Math.cos(q), w * Math.sin(q), argb);
        }
    }

    private final double[] px = new double[4], py = new double[4], ox = new double[4], oy = new double[4], ix = new double[4], iy = new double[4];

    /** Fills a convex quad and strokes its outline in the same colour, which seals the gaps between neighbours. */
    void face(double x0, double y0, double x1, double y1, double x2, double y2, double x3, double y3, double stroke, int argb) {
        px[0] = x0; py[0] = y0; px[1] = x1; py[1] = y1; px[2] = x2; py[2] = y2; px[3] = x3; py[3] = y3;
        outline(stroke / 2, ox, oy);
        if (alpha >= .999 && (argb >>> 24) == 255) {
            quad(ox[0], oy[0], ox[1], oy[1], ox[2], oy[2], ox[3], oy[3], argb);
            return;
        }
        quad(x0, y0, x1, y1, x2, y2, x3, y3, argb);
        outline(-stroke / 2, ix, iy);
        for (int i = 0; i < 4; i++) {
            int j = (i + 1) & 3;
            quad(ix[i], iy[i], ox[i], oy[i], ox[j], oy[j], ix[j], iy[j], argb);
        }
    }

    /** The quad grown by 'by' on every side with mitred corners (or shrunk, when negative). */
    private void outline(double by, double[] outX, double[] outY) {
        double area = 0;
        for (int i = 0; i < 4; i++) { int j = (i + 1) & 3; area += px[i] * py[j] - px[j] * py[i]; }
        double side = area >= 0 ? 1 : -1;
        for (int i = 0; i < 4; i++) {
            int h = (i + 3) & 3, j = (i + 1) & 3;
            double ax = px[i] - px[h], ay = py[i] - py[h], bx = px[j] - px[i], bz = py[j] - py[i];
            double al = Math.hypot(ax, ay), bl = Math.hypot(bx, bz);
            if (al < 1e-6 || bl < 1e-6) { outX[i] = px[i]; outY[i] = py[i]; continue; }
            double n1x = ay / al * side, n1y = -ax / al * side, n2x = bz / bl * side, n2y = -bx / bl * side;
            double k = 1 + n1x * n2x + n1y * n2y;
            // A canvas falls back to a bevel past its mitre limit of 10.
            if (k < .02) k = 1;
            outX[i] = px[i] + (n1x + n2x) / k * by;
            outY[i] = py[i] + (n1y + n2y) / k * by;
        }
    }

    // ------------------------------------------------------------------ gradient ellipses

    private void ellipse(double x, double y, double w, double h, int argb, double strength, float kind) {
        room(6);
        double s = alpha * strength;
        vertex(x - w, y - h, argb, s, -1, -1, kind);
        vertex(x + w, y - h, argb, s, 1, -1, kind);
        vertex(x + w, y + h, argb, s, 1, 1, kind);
        vertex(x - w, y - h, argb, s, -1, -1, kind);
        vertex(x + w, y + h, argb, s, 1, 1, kind);
        vertex(x - w, y + h, argb, s, -1, 1, kind);
    }

    /** GPT's wash(): light added in an ellipse that falls to 40% at .38 of its radius. */
    void wash(double x, double y, double w, double h, int rgb, double strength) {
        if (strength <= 0 || w <= 0 || h <= 0) return;
        Op before = op;
        op(Op.LIGHTER);
        ellipse(x, y, w, h, 0xff000000 | rgb, Math.min(1, strength), WASH);
        op(before);
    }

    /** An ellipse fading straight from the colour's own alpha to nothing. */
    void glow(double x, double y, double w, double h, int argb) { ellipse(x, y, w, h, argb, 1, GLOW); }

    void cloud(double x, double y, double w, double h, int rgb, double strength) {
        if (strength > 0) ellipse(x, y, w, h, 0xff000000 | rgb, strength, CLOUD);
    }

    /**
     * Fills a rectangle with a gradient of up to nine stops. Radial: from is the centre, to holds the inner and outer
     * radius. Linear: from and to are the end points.
     */
    void gradient(double x, double y, double w, double h, boolean radial, double fromX, double fromY, double toX, double toY, int[] colors, double[] places) {
        flush();
        GL20.glUseProgram(gradientProgram);
        float[] stops = new float[36], at = new float[9];
        for (int i = 0; i < colors.length; i++) {
            int v = colors[i];
            stops[i * 4] = ((v >> 16) & 255) / 255f;
            stops[i * 4 + 1] = ((v >> 8) & 255) / 255f;
            stops[i * 4 + 2] = (v & 255) / 255f;
            stops[i * 4 + 3] = (v >>> 24) / 255f;
            at[i] = (float) places[i];
        }
        GL20.glUniform4fv(uStops, stops);
        GL20.glUniform1fv(uPlace, at);
        GL20.glUniform1i(uCount, colors.length);
        GL20.glUniform1i(uRadial, radial ? 1 : 0);
        GL20.glUniform2f(uFrom, (float) fromX, (float) fromY);
        GL20.glUniform2f(uTo, (float) toX, (float) toY);
        GL20.glUniform1f(uGradientAlpha, (float) alpha);
        textured(x, y, w, h, x, y, x + w, y + h);
    }

    // ------------------------------------------------------------------ images

    /**
     * Draws a texture. target: it is a render target, stored bottom row first. straight: its colour is not
     * premultiplied. boost: GPT's bloom filter, brightness(1.5) saturate(1.6).
     */
    void image(int texture, double x, double y, double w, double h, boolean target, boolean straight, boolean boost) {
        flush();
        GL20.glUseProgram(imageProgram);
        CosmicGl.bind(0, texture);
        GL20.glUniform1f(uImageAlpha, (float) alpha);
        GL20.glUniform1i(uImageStraight, straight ? 1 : 0);
        GL20.glUniform1i(uImageBoost, boost ? 1 : 0);
        textured(x, y, w, h, 0, target ? 1 : 0, 1, target ? 0 : 1);
    }

    /** As image, with the texture slid by whole-texture fractions and mirrored past its edges, so it never ends. */
    void panorama(int texture, double x, double y, double w, double h, double slideU, double slideV, boolean boost) {
        flush();
        GL20.glUseProgram(imageProgram);
        CosmicGl.bind(0, texture);
        int wrapS = GL11.glGetTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_WRAP_S), wrapT = GL11.glGetTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_WRAP_T);
        GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_WRAP_S, org.lwjgl.opengl.GL14.GL_MIRRORED_REPEAT);
        GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_WRAP_T, org.lwjgl.opengl.GL14.GL_MIRRORED_REPEAT);
        GL20.glUniform1f(uImageAlpha, (float) alpha);
        GL20.glUniform1i(uImageStraight, 1);
        GL20.glUniform1i(uImageBoost, boost ? 1 : 0);
        textured(x, y, w, h, slideU, slideV, slideU + 1, slideV + 1);
        GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_WRAP_S, wrapS);
        GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_WRAP_T, wrapT);
    }

    private void textured(double x, double y, double w, double h, double u0, double v0, double u1, double v1) {
        float[] data = new float[24];
        double[][] corners = {{x, y, u0, v0}, {x + w, y, u1, v0}, {x + w, y + h, u1, v1}, {x, y, u0, v0}, {x + w, y + h, u1, v1}, {x, y + h, u0, v1}};
        int i = 0;
        for (double[] p : corners) {
            data[i++] = (float) (offsetX + (a * p[0] + c * p[1] + e) * scaleX);
            data[i++] = (float) (offsetY + (b * p[0] + d * p[1] + f) * scaleY);
            data[i++] = (float) p[2];
            data[i++] = (float) p[3];
        }
        drawQuad(data);
    }

    /** The whole target, with texture coordinates 0 to 1. */
    static final float[] FULL = {-1, -1, 0, 0, 1, -1, 1, 0, 1, 1, 1, 1, -1, -1, 0, 0, 1, 1, 1, 1, -1, 1, 0, 1};

    /** Six vertices of clip-space position and texture coordinates, drawn with the current program. */
    static void drawQuad(float[] data) {
        GL30.glBindVertexArray(quad);
        GL15.glBindBuffer(GL15.GL_ARRAY_BUFFER, quadBuffer);
        GL15.glBufferData(GL15.GL_ARRAY_BUFFER, data, GL15.GL_STREAM_DRAW);
        GL11.glDrawArrays(GL11.GL_TRIANGLES, 0, 6);
    }

    void flush() {
        if (count == 0) return;
        vertices.flip();
        GL20.glUseProgram(flat);
        GL30.glBindVertexArray(stream);
        GL15.glBindBuffer(GL15.GL_ARRAY_BUFFER, streamBuffer);
        GL15.glBufferData(GL15.GL_ARRAY_BUFFER, vertices, GL15.GL_STREAM_DRAW);
        GL11.glDrawArrays(GL11.GL_TRIANGLES, 0, count);
        vertices.clear();
        count = 0;
    }

    // ------------------------------------------------------------------ onto the screen

    /**
     * Draws a finished layer onto the bound framebuffer, over x0..x1, y0..y1 in clip space. straight treats its colour
     * as not premultiplied, as the page does for its WebGL canvas.
     */
    static void present(int texture, float x0, float y0, float x1, float y1, double alpha, boolean straight) {
        GL20.glUseProgram(imageProgram);
        CosmicGl.bind(0, texture);
        GL11.glEnable(GL11.GL_BLEND);
        GL11.glBlendFunc(GL11.GL_ONE, GL11.GL_ONE_MINUS_SRC_ALPHA);
        GL20.glUniform1f(uImageAlpha, (float) alpha);
        GL20.glUniform1i(uImageStraight, straight ? 1 : 0);
        GL20.glUniform1i(uImageBoost, 0);
        drawQuad(new float[] {x0, y0, 0, 0, x1, y0, 1, 0, x1, y1, 1, 1, x0, y0, 0, 0, x1, y1, 1, 1, x0, y1, 0, 1});
    }
}
