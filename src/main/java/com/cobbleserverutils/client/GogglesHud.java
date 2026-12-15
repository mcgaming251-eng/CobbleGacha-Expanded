package com.cobbleserverutils.client;

import com.cobbleserverutils.machine.Constellations;
import com.cobbleserverutils.machine.Goggles;
import com.cobbleserverutils.machine.MachineWire;
import com.cobbleserverutils.machine.StarRules;
import com.cobbleserverutils.machine.client.MachineScreen;
import java.util.Locale;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.ProjectileUtil;

/** The panel of the Star Goggles. The server is only asked about the one entity being looked at, and only while it is. */
public final class GogglesHud {
    private static final int WIDTH = 158, ASK_EVERY = 15, KEEP = 12;
    private static LivingEntity target;
    private static Goggles.Stats stats;
    private static int tick = -1, asked, seen;

    private GogglesHud() {}

    public static void accept(MachineWire.View view) { if (target != null && view.goggles != null && view.goggles.entity == target.getId()) stats = view.goggles; }

    public static void render(GuiGraphics g) {
        var client = Minecraft.getInstance();
        if (client.player == null || client.level == null || !Goggles.used(client.player)) {
            target = null;
            stats = null;
            return;
        }
        if (client.player.tickCount != tick) {
            tick = client.player.tickCount;
            look(client);
        }
        if (target == null || client.options.hideGui || client.screen != null) return;
        draw(g, client);
    }

    private static void look(Minecraft client) {
        var player = client.player;
        var eye = player.getEyePosition();
        double reach = player.pick(Goggles.REACH, 1, false).getLocation().distanceTo(eye);
        var way = player.getViewVector(1).scale(reach);
        var hit = ProjectileUtil.getEntityHitResult(player, eye, eye.add(way), player.getBoundingBox().expandTowards(way).inflate(1),
                entity -> entity instanceof LivingEntity living && living.isAlive() && !living.isSpectator() && !living.isInvisibleTo(player), reach * reach);
        if (hit != null && hit.getEntity() instanceof LivingEntity found) {
            if (found != target) {
                target = found;
                stats = null;
                asked = tick - ASK_EVERY;
            }
            seen = tick;
        } else if (target != null && (Math.abs(tick - seen) > KEEP || target.isRemoved())) target = null;
        if (target == null || Math.abs(tick - asked) < ASK_EVERY) return;
        asked = tick;
        var request = new MachineWire.Request();
        request.action = "GOGGLES_LOOK";
        request.value = String.valueOf(target.getId());
        MachineScreen.sender.accept(request);
    }

    private static void draw(GuiGraphics g, Minecraft client) {
        var font = client.font;
        var now = stats;
        boolean companion = Constellations.key(target) != null;
        int height = companion ? 143 : 98, x = Math.min(g.guiWidth() / 2 + 40, g.guiWidth() - WIDTH - 6), y = Math.max(4, g.guiHeight() / 2 - height / 2);
        CelestialKit.quest(g, x, y, WIDTH, height, companion ? CelestialKit.Tone.GOLD : CelestialKit.Tone.ICE, false);
        int left = x + 12, right = x + WIDTH - 12, at = y + 11;
        String name = target.getDisplayName().getString().replaceAll("§.", "").replaceAll("\\p{Cntrl}", "");
        g.drawString(font, NeonSkin.fit(font, name, WIDTH - (companion ? 44 : 24)), left, at, CelestialKit.TITLE, false);
        if (companion && now != null) {
            String level = "C" + Math.max(0, now.stars);
            g.drawString(font, level, right - font.width(level), at, now.stars > 0 ? CelestialKit.Tone.GOLD.color : CelestialKit.OFF, false);
        }
        at += 13;
        if (companion) {
            g.flush();
            AstralGfx.begin(g, false);
            for (int i = 0; i < StarRules.STARS; i++) ConstellationScreen.spark(left + 5 + i * 13, at + 3, 5, now != null && i < now.stars ? 0xffffd27a : 0xff3d5475);
            AstralGfx.end();
            at += 12;
        }
        double health = target.getHealth(), most = target.getMaxHealth();
        CelestialKit.progress(g, left, at, WIDTH - 24, 8, most <= 0 ? 0 : health / most, CelestialKit.Tone.MINT);
        at += 12;
        row(g, left, right, at, "Health", number(health) + " / " + number(most), now == null ? 0 : now.healthBonus, "");
        if (now == null) {
            g.drawString(font, "Reading...", left, at + 12, CelestialKit.MUTED, false);
            return;
        }
        row(g, left, right, at += 12, "Armor", number(now.armor), now.armorBonus, "");
        row(g, left, right, at += 12, "Attack", number(now.attack), now.attackBonus, "");
        // Shown in hundredths, as the game's own numbers are tiny.
        row(g, left, right, at += 12, "Speed", number(now.speed * 100), now.speedBonus * 100, "");
        row(g, left, right, at += 12, "Knockback res.", number(now.knockback * 100) + "%", now.knockbackBonus * 100, "%");
        if (!companion) return;
        row(g, left, right, at += 12, "Last hit", now.hitAge < 0 ? "-" : number(now.hit), now.hitBonus, "");
        g.drawString(font, NeonSkin.fit(font, now.owner.isEmpty() ? "No owner, so no stars" : "Owner: " + now.owner, WIDTH - 24), left, at + 14, CelestialKit.MUTED, false);
    }

    /** The value includes the bonus, which is repeated in green behind it. */
    private static void row(GuiGraphics g, int left, int right, int y, String label, String value, double bonus, String unit) {
        var font = Minecraft.getInstance().font;
        g.drawString(font, label, left, y, CelestialKit.MUTED, false);
        int x = right;
        if (bonus > .004) {
            String more = "+" + number(bonus) + unit;
            g.drawString(font, more, x - font.width(more), y, CelestialKit.Tone.MINT.color, false);
            x -= font.width(more) + 5;
        }
        g.drawString(font, value, x - font.width(value), y, CelestialKit.BODY, false);
    }

    private static String number(double value) {
        if (value >= 100) return String.valueOf(Math.round(value));
        String text = String.format(Locale.ROOT, "%.1f", value);
        return text.endsWith(".0") ? text.substring(0, text.length() - 2) : text;
    }
}
