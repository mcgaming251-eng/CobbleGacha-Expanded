package com.cobbleserverutils.client;

import com.cobbleserverutils.compat.FittedPokemonPreview;
import com.mojang.blaze3d.pipeline.TextureTarget;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.VertexSorting;
import com.mojang.math.Axis;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.world.item.ItemStack;
import org.joml.Matrix4f;
import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL14;
import org.lwjgl.opengl.GL20;
import org.lwjgl.opengl.GL30;

/** The scene behind the Celestial Resonance menu: its landscape, and the rewards standing in the water with their reflections. */
final class ResonanceStage {
    private ResonanceStage() {}

    // ------------------------------------------------------------------ the landscape

    /** How the landscape is shown this frame. hub goes from 0 to 1 as the menu opens. */
    static final class View {
        String texture = "lake";
        boolean dusk;
        /** Colour turn in degrees, and how strong and bright the colours are. */
        float hue, saturation = .81f, light = 1;
        float hub;
        /** A picture of the banner's own instead of the landscape, and the part of it that fills the window: left, top, width, height. */
        ResonanceArt.Tex own;
        float[] part;
        /** Where the mouse has pulled the picture, in design units. */
        float x, y;
        /** The header's shade, as a share of the window's height. */
        float header = .15f;
        /** The part of the screen to fill, in real pixels from the bottom left, or null for the whole window. */
        int[] box;
    }

    private static int program, quad;
    private static int uCrop, uHue, uLook, uView, uLod;
    private static boolean broken;

    private static final String VERTEX = """
            in vec2 at;
            out vec2 p;
            void main(){ p=vec2(at.x*.5+.5,.5-at.y*.5); gl_Position=vec4(at,0.,1.); }
            """;
    private static final String FRAGMENT = """
            in vec2 p;
            out vec4 frag;
            uniform sampler2D tex;
            uniform vec4 crop;
            uniform float hue,lod;
            uniform vec2 look;
            uniform vec3 view;
            vec4 over(vec4 base,vec3 c,float a){ return vec4(c*a+base.rgb*(1.-a),a+base.a*(1.-a)); }
            float ramp(float a,float b,float x){ return clamp((x-a)/(b-a),0.,1.); }
            void main(){
              vec3 c=textureLod(tex,crop.xy+p*crop.zw,lod).rgb;
              float s=sin(hue),k=cos(hue);
              c=mat3(.213+k*.787-s*.213,.213-k*.213+s*.143,.213-k*.213-s*.787,
                     .715-k*.715-s*.715,.715+k*.285+s*.140,.715-k*.715+s*.715,
                     .072-k*.072+s*.928,.072-k*.072-s*.283,.072+k*.928+s*.072)*c;
              float grey=dot(c,vec3(.213,.715,.072));
              c=clamp(mix(vec3(grey),c,look.x)*look.y,0.,1.);
              vec4 o=vec4(c,1.);
              float hub=view.x,dusk=view.y,head=view.z,stage=1.-hub;
              float top=mix(.8,.85,dusk)*(1.-ramp(0.,mix(.22,.24,dusk),p.y));
              float low=.11*ramp(.22,.68,p.y)+(.91-.11)*ramp(.68,.86,p.y)+.09*ramp(.86,.99,p.y);
              o=over(o,mix(vec3(.008,.039,.106),vec3(.024,.02,.114),dusk),top*stage);
              o=over(o,mix(mix(vec3(.035,.082,.196),vec3(.1,.055,.157),dusk),mix(vec3(.012,.04,.09),vec3(.035,.028,.105),dusk),ramp(.68,.86,p.y)),low*stage);
              float side=mix(.91,.74,ramp(0.,.17,p.x))*(1.-ramp(.17,.46,p.x));
              o=over(o,mix(vec3(.02,.045,.09),vec3(.07,.042,.14),dusk),side*stage);
              o=over(o,vec3(.012,.047,.125),.67*(1.-ramp(0.,head,p.y))*stage);
              o=over(o,vec3(.008,.047,.106),.85*ramp(.52,1.,p.y)*hub);
              o=over(o,vec3(.016,.055,.125),mix(mix(.31,.66,ramp(0.,.44,p.x)),.96,ramp(.44,1.,p.x))*hub);
              // A trace of noise keeps the dark gradients from showing bands.
              float noise=fract(sin(dot(gl_FragCoord.xy,vec2(12.9898,78.233)))*43758.5453)-.5;
              frag=vec4(clamp(o.rgb+noise/255.,0.,1.),o.a);
            }
            """;

    /** Fills the window. Returns false when the picture could not be drawn, so that something simpler can be. */
    static boolean landscape(GuiGraphics g, View v) {
        var tex = v.own != null ? v.own : ResonanceArt.get(v.texture);
        if (broken || tex == null) return false;
        g.flush();
        var window = Minecraft.getInstance().getWindow();
        int tallness = Math.max(1, v.box == null ? window.getHeight() : v.box[3]);
        float screen = (v.box == null ? window.getWidth() : v.box[2]) / (float) tallness, picture = tex.width() / (float) tex.height();
        float wide = Math.min(1, screen / picture), tall = Math.min(1, picture / screen);
        // A little larger than the window, so that following the mouse never shows an edge; the menu moves in closer.
        float zoom = 1 / (1.02f + .18f * v.hub), du = wide * zoom, dv = tall * zoom;
        float u = (1 - du) * .5f + .05f * du * v.hub - v.x / 1600 * du, t = (1 - dv) * (v.hub > 0 ? .67f - .17f * v.hub : .67f) - v.y / 900 * dv;
        if (v.part != null) {
            du = v.part[2] * zoom;
            dv = v.part[3] * zoom;
            u = v.part[0] + (v.part[2] - du) / 2 - v.x / 1600 * du;
            t = v.part[1] + (v.part[3] - dv) / 2 - v.y / 900 * dv;
        }
        u = Math.clamp(u, 0, 1 - du);
        t = Math.clamp(t, 0, 1 - dv);
        try (CosmicGl.State state = new CosmicGl.State()) {
            if (program == 0) {
                program = CosmicGl.program(VERTEX, FRAGMENT, "at");
                uCrop = CosmicGl.at(program, "crop");
                uHue = CosmicGl.at(program, "hue");
                uLook = CosmicGl.at(program, "look");
                uView = CosmicGl.at(program, "view");
                uLod = CosmicGl.at(program, "lod");
                quad = CosmicGl.mesh(new float[] {-1, -1, 1, -1, 1, 1, -1, -1, 1, 1, -1, 1}, 12, 2);
            }
            state.output();
            if (v.box != null) GL11.glViewport(v.box[0], v.box[1], v.box[2], v.box[3]);
            GL20.glUseProgram(program);
            CosmicGl.bind(0, tex.id());
            GL20.glUniform1i(CosmicGl.at(program, "tex"), 0);
            GL20.glUniform4f(uCrop, u, t, du, dv);
            GL20.glUniform1f(uHue, (float) Math.toRadians(v.hue));
            GL20.glUniform2f(uLook, v.saturation, v.light * (1 - .44f * v.hub));
            GL20.glUniform3f(uView, v.hub, v.dusk ? 1 : 0, v.header);
            GL20.glUniform1f(uLod, (float) Math.max(0, Math.log(tex.height() * dv / tallness) / Math.log(2)));
            GL14.glBlendFuncSeparate(GL11.GL_ONE, GL11.GL_ONE_MINUS_SRC_ALPHA, GL11.GL_ONE, GL11.GL_ONE_MINUS_SRC_ALPHA);
            GL30.glBindVertexArray(quad);
            GL11.glDrawArrays(GL11.GL_TRIANGLES, 0, 6);
            return true;
        } catch (RuntimeException failure) {
            broken = true;
            System.err.println("[CobbleGacha] The menu's landscape is unavailable: " + failure);
            return false;
        }
    }

    // ------------------------------------------------------------------ a reward in the water

    /** The box around an actor's feet that is drawn away from the screen, in design units. */
    private static final float WIDE = 660, ABOVE = 560, BELOW = 70;
    private static TextureTarget target;

    /** One reward standing with its feet at (x, y), fitted inside width by height. */
    record Actor(ItemStack stack, boolean pokemon, int seed, float x, float y, float width, float height, double yaw, float strength, int light) {}

    static void actor(GuiGraphics g, Actor a, double time, boolean water) {
        if (a.strength <= .02f || !render(g, a)) return;
        int texture = target.getColorTextureId();
        float x0 = a.x - WIDE / 2, all = ABOVE + BELOW;
        if (water) {
            // The mirrored picture, broken up by the ripples and fading with its depth.
            float depth = a.height * .52f, step = 2.5f;
            ResonanceArt.begin(g, texture);
            for (float d = 0; d < depth; d += step) {
                float sway = sway(d, time), next = sway(d + step, time);
                float v0 = (BELOW + d) / all, v1 = (BELOW + d + step) / all;
                float s0 = shade(d, depth, time) * a.strength, s1 = shade(d + step, depth, time) * a.strength;
                ResonanceArt.corner(x0 + sway, a.y + d, 0, v0, 0x7fb4d2, s0, false);
                ResonanceArt.corner(x0 + next, a.y + d + step, 0, v1, 0x7fb4d2, s1, false);
                ResonanceArt.corner(x0 + next + WIDE, a.y + d + step, 1, v1, 0x7fb4d2, s1, false);
                ResonanceArt.corner(x0 + sway + WIDE, a.y + d, 1, v0, 0x7fb4d2, s0, false);
            }
            ResonanceArt.end();
        }
        AstralGfx.begin(g, false);
        AstralGfx.radial(a.x, a.y - 2, a.width * .46f, a.width * .072f, 0x010a1a, .92f * a.strength, new float[] {0, .95f, .3f, .75f, .65f, .3f, 1, 0}, 40);
        AstralGfx.end();
        if (water) for (int i = 0; i < 2; i++) {
            double phase = CosmicStage.still() ? .45 + i * .3 : ((time + a.seed % 3 * .9) / 4.7 + i * .5) % 1;
            float size = (float) (.37 + .87 * phase), seen = (float) (phase < .24 ? phase / .24 : 1 - (phase - .24) / .76) * .8f * a.strength;
            ResonanceArt.draw(g, "wake", a.x - a.width * .56f * size, a.y - a.width * .08f * size, a.width * 1.12f * size, a.width * .16f * size, 0xffffff, seen);
        }

        // The reward itself, darker where the water takes its light.
        int body = a.light, foot = StatRadar.mix(0xff000000 | body, 0xff0c2436, .42) & 0xffffff;
        float bright = a.height * .3f;
        ResonanceArt.begin(g, texture);
        strip(a, x0, all, -ABOVE, -bright, body, body);
        strip(a, x0, all, -bright, 0, body, foot);
        strip(a, x0, all, 0, BELOW, foot, foot);
        ResonanceArt.end();
        if (water) {
            float lap = CosmicStage.still() ? 1 : (float) (1.04 + .04 * Math.sin(time * 2 + a.seed));
            var wake = ResonanceArt.get("wake");
            if (wake != null) {
                // Only the near half of a ripple passes in front of the feet.
                float half = a.width * .42f * lap, high = a.width * .055f * lap;
                ResonanceArt.begin(g, wake.id());
                ResonanceArt.corner(a.x - half, a.y + 3, 0, .5f, 0xffffff, 0, false);
                ResonanceArt.corner(a.x - half, a.y + 3 + high, 0, 1, 0xffffff, .75f * a.strength, false);
                ResonanceArt.corner(a.x + half, a.y + 3 + high, 1, 1, 0xffffff, .75f * a.strength, false);
                ResonanceArt.corner(a.x + half, a.y + 3, 1, .5f, 0xffffff, 0, false);
                ResonanceArt.end();
            }
        }
    }

    private static float sway(float d, double time) { return CosmicStage.still() ? 0 : (float) ((Math.sin(d * .19 + time * 2.2) * 2.2 + Math.sin(d * .47 - time * 1.7) * 1.1) * Math.min(1, d / 40)); }
    private static float shade(float d, float depth, double time) {
        double bands = CosmicStage.still() ? 0 : Math.sin(d * .61 + time * 2.2) + .55 * Math.sin(d * 1.54 - time * 1.7);
        return (float) (Math.max(0, 1 - d / depth) * (.46 + .1 * bands));
    }

    private static void strip(Actor a, float x0, float all, float from, float to, int top, int bottom) {
        float v0 = (BELOW - from) / all, v1 = (BELOW - to) / all;
        ResonanceArt.corner(x0, a.y + from, 0, v0, top, a.strength, false);
        ResonanceArt.corner(x0, a.y + to, 0, v1, bottom, a.strength, false);
        ResonanceArt.corner(x0 + WIDE, a.y + to, 1, v1, bottom, a.strength, false);
        ResonanceArt.corner(x0 + WIDE, a.y + from, 1, v0, top, a.strength, false);
    }

    /** Draws the reward alone into the target, larger than it will be shown for smooth edges. */
    private static boolean render(GuiGraphics g, Actor a) {
        g.flush();
        if (!a.pokemon) RewardModelPreview.measure(g, a.stack);
        var client = Minecraft.getInstance();
        double scale = g.pose().last().pose().m00() * client.getWindow().getGuiScale(), tall = ABOVE + BELOW;
        double sharp = Math.max(.75, Math.min(GachaOptions.quality().sharp, Math.sqrt(5_500_000 / (WIDE * scale * tall * scale))));
        int w = Math.max(16, (int) Math.round(WIDE * scale * sharp)), h = Math.max(16, (int) Math.round(tall * scale * sharp));
        boolean clipped = GL11.glIsEnabled(GL11.GL_SCISSOR_TEST), projected = false;
        if (clipped) GL11.glDisable(GL11.GL_SCISSOR_TEST);
        var pose = g.pose();
        pose.pushPose();
        try {
            if (target == null) target = new TextureTarget(w, h, true, Minecraft.ON_OSX);
            else if (target.width != w || target.height != h) target.resize(w, h, Minecraft.ON_OSX);
            target.setFilterMode(GL11.GL_LINEAR);
            target.setClearColor(0, 0, 0, 0);
            target.clear(Minecraft.ON_OSX);
            target.bindWrite(true);
            RenderSystem.backupProjectionMatrix();
            RenderSystem.getModelViewStack().pushMatrix().identity();
            projected = true;
            RenderSystem.applyModelViewMatrix();
            RenderSystem.enableDepthTest();
            RenderSystem.setProjectionMatrix(new Matrix4f().setOrtho(-WIDE / 2, WIDE / 2, BELOW, -ABOVE, -4000, 4000), VertexSorting.ORTHOGRAPHIC_Z);
            pose.setIdentity();
            pose.mulPose(Axis.XP.rotationDegrees(-7));
            pose.mulPose(Axis.YP.rotationDegrees((float) a.yaw));
            return stand(g, a);
        } catch (RuntimeException | LinkageError failure) {
            System.err.println("[CobbleGacha] Could not show " + a.stack + " on the menu: " + failure);
            return false;
        } finally {
            g.flush();
            if (projected) {
                RenderSystem.getModelViewStack().popMatrix();
                RenderSystem.applyModelViewMatrix();
                RenderSystem.restoreProjectionMatrix();
            }
            pose.popPose();
            client.getMainRenderTarget().bindWrite(true);
            if (clipped) GL11.glEnable(GL11.GL_SCISSOR_TEST);
        }
    }

    private static boolean stand(GuiGraphics g, Actor a) {
        if (a.pokemon) return FittedPokemonPreview.drawGrounded(g, new WishHud30.Preview(true, a.stack), (int) (a.width / .84f + 8), (int) (a.height / .84f + 8), a.seed, 0, 0, .8, CosmicStage.hover(a.height * .12));
        boolean companion = WishClient27.companionMode() && RewardModelPreview.entity(a.stack) != null;
        float size = a.height * .62f;
        if (!companion) {
            // An item floats just over the water, turning its face a little.
            g.pose().translate(0, CosmicStage.lowest(a.stack) * size - CosmicStage.hover(a.height * .09), 0);
            float tilt = CosmicStage.tilt(a.stack);
            if (tilt != 0) {
                g.pose().translate(0, -size / 2, 0);
                g.pose().mulPose(Axis.XP.rotationDegrees(tilt));
                g.pose().translate(0, size / 2, 0);
            }
        }
        return RewardModelPreview.drawGrounded(g, a.stack, a.width, a.height, size);
    }
}
