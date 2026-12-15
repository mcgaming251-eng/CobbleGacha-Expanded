package com.cobbleserverutils.client;

import java.nio.ByteBuffer;
import java.nio.FloatBuffer;
import org.lwjgl.opengl.GL;
import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL12;
import org.lwjgl.opengl.GL13;
import org.lwjgl.opengl.GL14;
import org.lwjgl.opengl.GL15;
import org.lwjgl.opengl.GL20;
import org.lwjgl.opengl.GL21;
import org.lwjgl.opengl.GL30;
import org.lwjgl.opengl.GL31;
import org.lwjgl.opengl.GL33;
import org.lwjgl.system.MemoryStack;
import org.lwjgl.system.MemoryUtil;

/**
 * The OpenGL plumbing for Cosmic Capture: programs, anti-aliased render targets, and a snapshot of the state that
 * Minecraft tracks, put back exactly after each pass. Nothing here depends on Minecraft.
 */
final class CosmicGl {
    private CosmicGl() {}

    /** The most edge smoothing any target uses, from the player's graphics settings. */
    static int mostSamples = 4;

    // ------------------------------------------------------------------ programs

    static int program(String vertex, String fragment, String... attributes) {
        int program = GL20.glCreateProgram();
        int vs = shader(GL20.GL_VERTEX_SHADER, vertex), fs = shader(GL20.GL_FRAGMENT_SHADER, fragment);
        GL20.glAttachShader(program, vs);
        GL20.glAttachShader(program, fs);
        for (int i = 0; i < attributes.length; i++) GL20.glBindAttribLocation(program, i, attributes[i]);
        GL30.glBindFragDataLocation(program, 0, "frag");
        GL20.glLinkProgram(program);
        String log = GL20.glGetProgrami(program, GL20.GL_LINK_STATUS) == 0 ? GL20.glGetProgramInfoLog(program) : null;
        GL20.glDeleteShader(vs);
        GL20.glDeleteShader(fs);
        if (log != null) {
            GL20.glDeleteProgram(program);
            throw new IllegalStateException("Cosmic Capture program: " + log);
        }
        return program;
    }

    private static int shader(int kind, String source) {
        int shader = GL20.glCreateShader(kind);
        GL20.glShaderSource(shader, "#version 150\n" + source);
        GL20.glCompileShader(shader);
        if (GL20.glGetShaderi(shader, GL20.GL_COMPILE_STATUS) == 0) {
            String log = GL20.glGetShaderInfoLog(shader);
            GL20.glDeleteShader(shader);
            throw new IllegalStateException("Cosmic Capture shader: " + log);
        }
        return shader;
    }

    static int at(int program, String name) { return GL20.glGetUniformLocation(program, name); }

    // ------------------------------------------------------------------ textures

    static int texture(int width, int height, int internal, int format, int type, ByteBuffer pixels, int filter, int wrap) {
        int id = GL11.glGenTextures();
        GL11.glBindTexture(GL11.GL_TEXTURE_2D, id);
        GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_MIN_FILTER, filter);
        GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_MAG_FILTER, filter);
        GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_WRAP_S, wrap);
        GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_WRAP_T, wrap);
        GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL12.GL_TEXTURE_MAX_LEVEL, 0);
        GL11.glTexImage2D(GL11.GL_TEXTURE_2D, 0, internal, width, height, 0, format, type, pixels);
        return id;
    }

    static void bind(int unit, int texture) {
        GL13.glActiveTexture(GL13.GL_TEXTURE0 + unit);
        GL11.glBindTexture(GL11.GL_TEXTURE_2D, texture);
    }

    // ------------------------------------------------------------------ render targets

    /** A colour target, optionally multisampled and with depth, resolved into a texture. */
    static final class Target {
        int width, height, samples, texture;
        private int draw, resolve, color, depth;
        private final boolean withDepth, mips;

        Target(boolean withDepth, boolean mips) { this.withDepth = withDepth; this.mips = mips; }

        /** Sizes the target (when needed) and binds it for drawing. */
        void bind(int w, int h, int wantedSamples) {
            wantedSamples = Math.min(wantedSamples, mostSamples);
            int s = wantedSamples < 2 ? 0 : Math.min(wantedSamples, GL11.glGetInteger(GL30.GL_MAX_SAMPLES));
            if (s < 2) s = 0;
            if (draw == 0 || w != width || h != height || s != samples) create(w, h, s);
            GL30.glBindFramebuffer(GL30.GL_FRAMEBUFFER, draw);
            GL11.glViewport(0, 0, width, height);
        }

        private void create(int w, int h, int s) {
            delete();
            width = w;
            height = h;
            samples = s;
            GL13.glActiveTexture(GL13.GL_TEXTURE0);
            texture = CosmicGl.texture(w, h, GL11.GL_RGBA8, GL11.GL_RGBA, GL11.GL_UNSIGNED_BYTE, null, GL11.GL_LINEAR, GL13.GL_CLAMP_TO_BORDER);
            if (mips) {
                GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL12.GL_TEXTURE_MAX_LEVEL, 1000);
                GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_MIN_FILTER, GL11.GL_LINEAR_MIPMAP_LINEAR);
            }
            resolve = GL30.glGenFramebuffers();
            GL30.glBindFramebuffer(GL30.GL_FRAMEBUFFER, resolve);
            GL30.glFramebufferTexture2D(GL30.GL_FRAMEBUFFER, GL30.GL_COLOR_ATTACHMENT0, GL11.GL_TEXTURE_2D, texture, 0);
            draw = resolve;
            if (s > 0) {
                draw = GL30.glGenFramebuffers();
                GL30.glBindFramebuffer(GL30.GL_FRAMEBUFFER, draw);
                color = GL30.glGenRenderbuffers();
                GL30.glBindRenderbuffer(GL30.GL_RENDERBUFFER, color);
                GL30.glRenderbufferStorageMultisample(GL30.GL_RENDERBUFFER, s, GL11.GL_RGBA8, w, h);
                GL30.glFramebufferRenderbuffer(GL30.GL_FRAMEBUFFER, GL30.GL_COLOR_ATTACHMENT0, GL30.GL_RENDERBUFFER, color);
            }
            if (withDepth) {
                depth = GL30.glGenRenderbuffers();
                GL30.glBindRenderbuffer(GL30.GL_RENDERBUFFER, depth);
                if (s > 0) GL30.glRenderbufferStorageMultisample(GL30.GL_RENDERBUFFER, s, GL14.GL_DEPTH_COMPONENT24, w, h);
                else GL30.glRenderbufferStorage(GL30.GL_RENDERBUFFER, GL14.GL_DEPTH_COMPONENT24, w, h);
                GL30.glFramebufferRenderbuffer(GL30.GL_FRAMEBUFFER, GL30.GL_DEPTH_ATTACHMENT, GL30.GL_RENDERBUFFER, depth);
            }
            GL30.glBindRenderbuffer(GL30.GL_RENDERBUFFER, 0);
            int status = GL30.glCheckFramebufferStatus(GL30.GL_FRAMEBUFFER);
            if (status != GL30.GL_FRAMEBUFFER_COMPLETE) throw new IllegalStateException("Cosmic Capture target " + w + "x" + h + ": " + status);
        }

        void clear(float r, float g, float b, float a) {
            GL11.glClearColor(r, g, b, a);
            GL11.glClear(withDepth ? GL11.GL_COLOR_BUFFER_BIT | GL11.GL_DEPTH_BUFFER_BIT : GL11.GL_COLOR_BUFFER_BIT);
        }

        /** Makes everything drawn so far readable through the texture. Leaves another framebuffer bound. */
        int resolved() {
            if (draw != resolve) {
                GL30.glBindFramebuffer(GL30.GL_READ_FRAMEBUFFER, draw);
                GL30.glBindFramebuffer(GL30.GL_DRAW_FRAMEBUFFER, resolve);
                GL30.glBlitFramebuffer(0, 0, width, height, 0, 0, width, height, GL11.GL_COLOR_BUFFER_BIT, GL11.GL_NEAREST);
            }
            if (mips) {
                CosmicGl.bind(0, texture);
                GL30.glGenerateMipmap(GL11.GL_TEXTURE_2D);
            }
            return texture;
        }

        /** The resolved image's framebuffer, for reading pixels back. */
        int readable() { return resolve; }

        void delete() {
            if (texture != 0) GL11.glDeleteTextures(texture);
            if (draw != 0 && draw != resolve) GL30.glDeleteFramebuffers(draw);
            if (resolve != 0) GL30.glDeleteFramebuffers(resolve);
            if (color != 0) GL30.glDeleteRenderbuffers(color);
            if (depth != 0) GL30.glDeleteRenderbuffers(depth);
            texture = draw = resolve = color = depth = 0;
        }
    }

    // ------------------------------------------------------------------ meshes

    /** A static mesh of interleaved floats; returns its vertex array. */
    static int mesh(float[] data, int length, int... sizes) {
        int vao = GL30.glGenVertexArrays();
        GL30.glBindVertexArray(vao);
        GL15.glBindBuffer(GL15.GL_ARRAY_BUFFER, GL15.glGenBuffers());
        FloatBuffer buffer = MemoryUtil.memAllocFloat(length);
        try {
            buffer.put(data, 0, length).flip();
            GL15.glBufferData(GL15.GL_ARRAY_BUFFER, buffer, GL15.GL_STATIC_DRAW);
        } finally {
            MemoryUtil.memFree(buffer);
        }
        layout(sizes);
        return vao;
    }

    static void layout(int... sizes) {
        int stride = 0, offset = 0;
        for (int size : sizes) stride += size * 4;
        for (int i = 0; i < sizes.length; i++) {
            GL20.glEnableVertexAttribArray(i);
            GL20.glVertexAttribPointer(i, sizes[i], GL11.GL_FLOAT, false, stride, offset);
            offset += sizes[i] * 4;
        }
    }

    /** Four-float texels a vertex shader can read by index. */
    static int bufferTexture(float[] data, int length) {
        int buffer = GL15.glGenBuffers();
        GL15.glBindBuffer(GL31.GL_TEXTURE_BUFFER, buffer);
        FloatBuffer floats = MemoryUtil.memAllocFloat(length);
        try {
            floats.put(data, 0, length).flip();
            GL15.glBufferData(GL31.GL_TEXTURE_BUFFER, floats, GL15.GL_STATIC_DRAW);
        } finally {
            MemoryUtil.memFree(floats);
        }
        int texture = GL11.glGenTextures();
        GL13.glActiveTexture(GL13.GL_TEXTURE0);
        GL11.glBindTexture(GL31.GL_TEXTURE_BUFFER, texture);
        GL31.glTexBuffer(GL31.GL_TEXTURE_BUFFER, GL30.GL_RGBA32F, buffer);
        return texture;
    }

    // ------------------------------------------------------------------ state

    /** Saves the OpenGL state these passes touch and restores it, so Minecraft's own cached state stays true. */
    static final class State implements AutoCloseable {
        private static final int UNITS = 3;
        private final int drawFbo = GL11.glGetInteger(GL30.GL_DRAW_FRAMEBUFFER_BINDING), readFbo = GL11.glGetInteger(GL30.GL_READ_FRAMEBUFFER_BINDING);
        private final int program = GL11.glGetInteger(GL20.GL_CURRENT_PROGRAM), vao = GL11.glGetInteger(GL30.GL_VERTEX_ARRAY_BINDING);
        private final int array = GL11.glGetInteger(GL15.GL_ARRAY_BUFFER_BINDING);
        private final int unpackBuffer = GL11.glGetInteger(GL21.GL_PIXEL_UNPACK_BUFFER_BINDING);
        private final int active = GL11.glGetInteger(GL13.GL_ACTIVE_TEXTURE);
        private final int[] textures = new int[UNITS], buffers = new int[UNITS], samplers = new int[UNITS];
        private final boolean samplerObjects = GL.getCapabilities().OpenGL33;
        private final int srcRgb = GL11.glGetInteger(GL14.GL_BLEND_SRC_RGB), dstRgb = GL11.glGetInteger(GL14.GL_BLEND_DST_RGB);
        private final int srcAlpha = GL11.glGetInteger(GL14.GL_BLEND_SRC_ALPHA), dstAlpha = GL11.glGetInteger(GL14.GL_BLEND_DST_ALPHA);
        private final int equationRgb = GL11.glGetInteger(GL20.GL_BLEND_EQUATION_RGB), equationAlpha = GL11.glGetInteger(GL20.GL_BLEND_EQUATION_ALPHA);
        private final int depthFunc = GL11.glGetInteger(GL11.GL_DEPTH_FUNC);
        private final boolean blend = GL11.glIsEnabled(GL11.GL_BLEND), depth = GL11.glIsEnabled(GL11.GL_DEPTH_TEST);
        private final boolean cull = GL11.glIsEnabled(GL11.GL_CULL_FACE), scissor = GL11.glIsEnabled(GL11.GL_SCISSOR_TEST);
        private final boolean depthMask = GL11.glGetBoolean(GL11.GL_DEPTH_WRITEMASK);
        private final int alignment = GL11.glGetInteger(GL11.GL_UNPACK_ALIGNMENT), rowLength = GL11.glGetInteger(GL11.GL_UNPACK_ROW_LENGTH);
        private final int skipRows = GL11.glGetInteger(GL11.GL_UNPACK_SKIP_ROWS), skipPixels = GL11.glGetInteger(GL11.GL_UNPACK_SKIP_PIXELS);
        final int[] viewport = new int[4];
        private final float[] clear = new float[4];
        private final boolean[] mask = new boolean[4];

        State() {
            GL11.glGetIntegerv(GL11.GL_VIEWPORT, viewport);
            GL11.glGetFloatv(GL11.GL_COLOR_CLEAR_VALUE, clear);
            try (MemoryStack stack = MemoryStack.stackPush()) {
                ByteBuffer m = stack.malloc(4);
                GL11.glGetBooleanv(GL11.GL_COLOR_WRITEMASK, m);
                for (int i = 0; i < 4; i++) mask[i] = m.get(i) != 0;
            }
            for (int i = 0; i < UNITS; i++) {
                GL13.glActiveTexture(GL13.GL_TEXTURE0 + i);
                textures[i] = GL11.glGetInteger(GL11.GL_TEXTURE_BINDING_2D);
                buffers[i] = GL11.glGetInteger(GL31.GL_TEXTURE_BINDING_BUFFER);
                if (samplerObjects) {
                    samplers[i] = GL11.glGetInteger(GL33.GL_SAMPLER_BINDING);
                    GL33.glBindSampler(i, 0);
                }
            }
            GL15.glBindBuffer(GL21.GL_PIXEL_UNPACK_BUFFER, 0);
            GL11.glPixelStorei(GL11.GL_UNPACK_ALIGNMENT, 4);
            GL11.glPixelStorei(GL11.GL_UNPACK_ROW_LENGTH, 0);
            GL11.glPixelStorei(GL11.GL_UNPACK_SKIP_ROWS, 0);
            GL11.glPixelStorei(GL11.GL_UNPACK_SKIP_PIXELS, 0);
            GL11.glDisable(GL11.GL_SCISSOR_TEST);
            GL11.glDisable(GL11.GL_CULL_FACE);
            GL11.glDisable(GL11.GL_DEPTH_TEST);
            GL11.glEnable(GL11.GL_BLEND);
            GL14.glBlendEquation(GL14.GL_FUNC_ADD);
            GL11.glColorMask(true, true, true, true);
            GL11.glDepthMask(true);
        }

        /** Back to the framebuffer that was bound before, clipped as it was, to draw a finished layer onto it. */
        void output() {
            GL30.glBindFramebuffer(GL30.GL_FRAMEBUFFER, drawFbo);
            GL11.glViewport(viewport[0], viewport[1], viewport[2], viewport[3]);
            GL11.glDisable(GL11.GL_DEPTH_TEST);
            toggle(GL11.GL_SCISSOR_TEST, scissor);
        }

        @Override
        public void close() {
            GL30.glBindFramebuffer(GL30.GL_DRAW_FRAMEBUFFER, drawFbo);
            GL30.glBindFramebuffer(GL30.GL_READ_FRAMEBUFFER, readFbo);
            GL11.glViewport(viewport[0], viewport[1], viewport[2], viewport[3]);
            GL20.glUseProgram(program);
            GL30.glBindVertexArray(vao);
            GL15.glBindBuffer(GL15.GL_ARRAY_BUFFER, array);
            GL15.glBindBuffer(GL31.GL_TEXTURE_BUFFER, 0);
            GL15.glBindBuffer(GL21.GL_PIXEL_UNPACK_BUFFER, unpackBuffer);
            for (int i = 0; i < UNITS; i++) {
                GL13.glActiveTexture(GL13.GL_TEXTURE0 + i);
                GL11.glBindTexture(GL11.GL_TEXTURE_2D, textures[i]);
                GL11.glBindTexture(GL31.GL_TEXTURE_BUFFER, buffers[i]);
                if (samplerObjects) GL33.glBindSampler(i, samplers[i]);
            }
            GL13.glActiveTexture(active);
            GL14.glBlendFuncSeparate(srcRgb, dstRgb, srcAlpha, dstAlpha);
            GL20.glBlendEquationSeparate(equationRgb, equationAlpha);
            GL11.glDepthFunc(depthFunc);
            toggle(GL11.GL_BLEND, blend);
            toggle(GL11.GL_DEPTH_TEST, depth);
            toggle(GL11.GL_CULL_FACE, cull);
            toggle(GL11.GL_SCISSOR_TEST, scissor);
            GL11.glDepthMask(depthMask);
            GL11.glColorMask(mask[0], mask[1], mask[2], mask[3]);
            GL11.glClearColor(clear[0], clear[1], clear[2], clear[3]);
            GL11.glPixelStorei(GL11.GL_UNPACK_ALIGNMENT, alignment);
            GL11.glPixelStorei(GL11.GL_UNPACK_ROW_LENGTH, rowLength);
            GL11.glPixelStorei(GL11.GL_UNPACK_SKIP_ROWS, skipRows);
            GL11.glPixelStorei(GL11.GL_UNPACK_SKIP_PIXELS, skipPixels);
        }

        private static void toggle(int what, boolean on) {
            if (on) GL11.glEnable(what);
            else GL11.glDisable(what);
        }
    }
}
