package com.cobbleserverutils.client;

import static com.cobbleserverutils.client.ResonanceKit.*;

import com.cobbleserverutils.mode.CompanionRewards;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.EnumMap;
import java.util.List;
import java.util.Locale;
import net.minecraft.client.Minecraft;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;

/** A banner reward's stats in the Celestial Resonance menu. RewardStatsPage asks the server and keeps what it answered. */
final class ResonanceStats {
    private static final float TOP = 212, HIGH = 452;
    private static ItemStack hovered = ItemStack.EMPTY;

    private ResonanceStats() {}

    private static float in(int after, int length) { return entered(RewardStatsPage.opened, after, length); }

    /** The line beside the reward's name. */
    static String about() {
        var parts = new ArrayList<String>();
        if (WishHud30.featuredReward(RewardStatsPage.entry)) parts.add("Rate up");
        parts.add(TIER_NAME[rank(RewardStatsPage.entry)]);
        if (RewardStatsPage.info != null) {
            parts.add(String.join(" and ", RewardStatsPage.info.types().stream().map(RewardStatsMon.Type::name).toList()));
            parts.add(RewardStatsPage.info.size().replace("  /  ", "   ·   "));
        } else if (!RewardStatsPage.mon) parts.add(entity() == null ? "Item" : "Companion");
        return String.join("   /   ", parts);
    }

    private static LivingEntity entity() { return RewardStatsPage.mon || !WishClient27.companionMode() ? null : RewardModelPreview.entity(RewardStatsPage.stack); }

    static void draw(WishHud30.Ui u, float left, float right) {
        hovered = ItemStack.EMPTY;
        Object entry = RewardStatsPage.entry;
        var stack = RewardStatsPage.stack;
        long opened = RewardStatsPage.opened;
        float middle = left + 455, last = right - 404, wide = last - 25 - middle;
        int tone = TIER[rank(entry)];
        unfold(opened, 0, () -> {
            frame("panel", left, TOP, 430, HIGH, 30);
            float cx = left + 215;
            shapes(false);
            double breathe = still() ? .5 : .5 + .5 * Math.sin(time * 1.6);
            AstralGfx.radial(cx, TOP + 176, 170, 160, tone & 0xffffff, (float) (.2 + .07 * breathe) * ResonanceArt.fade, new float[] {0, 1, .45f, .45f, 1, 0}, 48);
            shapesEnd();
            g.pose().pushPose();
            g.pose().translate(cx, TOP + 292, 0);
            StatRadar.platform(g, 0, 0, 132, 19, tone, time * .5, .9 * ResonanceArt.fade);
            StatRadar.platform(g, 0, 0, 100, 13, INK, -time * .8, .45 * ResonanceArt.fade);
            g.flush();
            g.pose().popPose();
            double size = .6 + .4 * (still() ? 1 : StatRadar.spring((net.minecraft.Util.getMillis() - opened) / 520.0));
            int w = (int) Math.min(380, 340 * size), h = (int) Math.min(330, 296 * size);
            WishHud30.rotatableStack(u, RewardStatsPage.banner, RewardStatsPage.PAGE, 0, g, entry, stack, Math.round(cx - w / 2f), Math.round(TOP + 164 - h / 2f), w, h,
                    RewardStatsPage.banner * 31 + Math.abs(RewardStatsPage.entry.hashCode() % 97));
            double rate = ((Number) WishHud30.get(entry, "rate")).doubleValue();
            String extra = WishHud30.str(entry, "extra");
            fact("Chance per pull", rate <= 0 ? "Set by the pool" : Gallery32.rate(rate), left + 25, TOP + 324, 380, tone, null);
            fact("You receive", !RewardStatsPage.mon && extra.startsWith("ITEM X") ? extra.substring(6).replace("-", " to ") : "1", left + 25, TOP + 378, 380, tone, null);
        });
        unfold(opened, 1, () -> frame("panel", middle, TOP, wide, HIGH, 30));
        unfold(opened, 2, () -> frame("panel", last, TOP, 404, HIGH, 30));
        var entity = entity();
        if (RewardStatsPage.mon) pokemon(middle + 25, wide - 50, last + 25);
        else if (entity != null) entity(entity, middle + 25, wide - 50, last + 25);
        else item(middle + 25, wide - 50, last + 25);
    }

    /** An item's own description, in the game's own style over the finished page. */
    static void tooltip(int mouseX, int mouseY) {
        if (hovered.isEmpty()) return;
        g.renderTooltip(WishHud30.font(), hovered, mouseX, mouseY);
        g.flush();
        hovered = ItemStack.EMPTY;
    }

    // ------------------------------------------------------------------ the three kinds

    private static void pokemon(float x, float w, float side) {
        var info = RewardStatsPage.info;
        var row = RewardStatsPage.row;
        int total = info == null ? 0 : Arrays.stream(info.base()).sum(), level = row == null ? 0 : row.stats.getOrDefault("level", 1);
        heading("Base stats" + (info == null ? "" : "   /   Total " + (int) (total * in(150, 900))), x, 245);
        String[] iv = {"HP", "ATK", "DEF", "SPA", "SPD", "SPE"};
        var axes = new StatRadar.Axis[6];
        for (int i = 0; i < 6; i++) {
            int stat = RewardStatsPage.AROUND[i], base = info == null ? 0 : info.base()[stat];
            Integer fixed = row == null ? null : row.stats.get(iv[stat]);
            axes[i] = new StatRadar.Axis(RewardStatsPage.STAT[stat], info == null ? "-" : Integer.toString(Math.round(base * in(250 + i * 70, 600))),
                    fixed == null ? "" : "IV " + fixed, RewardStatsPage.STAT_COLOR[stat], base / 180.0, base / 180.0);
        }
        int corner = chart(axes, x + w / 2, 418);
        if (corner >= 0 && info != null) {
            int stat = RewardStatsPage.AROUND[corner], base = info.base()[stat];
            Integer fixed = row == null ? null : row.stats.get(iv[stat]);
            var lines = new ArrayList<Component>();
            lines.add(line(RewardStatsPage.STAT[stat] + "  " + base, RewardStatsPage.STAT_COLOR[stat]));
            lines.add(line(base >= 130 ? "Outstanding" : base >= 100 ? "Great" : base >= 80 ? "Good" : base >= 55 ? "Average" : "Low", GOLD));
            lines.add(line(fixed == null ? "IV: random, 0 to 31" : "IV: always " + fixed, INK));
            if (level > 0) {
                int low = RewardStatsPage.stat(stat, base, fixed == null ? 0 : fixed, level), high = RewardStatsPage.stat(stat, base, fixed == null ? 31 : fixed, level);
                lines.add(line("At level " + level + ": " + (low == high ? low : low + " to " + high), GREEN));
                if (stat != 0) lines.add(line("Before its nature", MUTED));
            }
            tip(lines);
        }

        heading("How it is given", side, 245);
        if (row == null) {
            boolean late = net.minecraft.Util.getMillis() - RewardStatsPage.asked > 6000;
            String wait = !RewardStatsPage.message.isBlank() ? RewardStatsPage.message : late ? "The server did not answer. Go back and try again." : "Asking the server...";
            lines(wait, side, 284, 17, 354, 24, MUTED);
        } else {
            String nature = row.ranges.getOrDefault("nature", ""), gender = row.ranges.getOrDefault("gender", ""), ability = row.ranges.getOrDefault("ability", "");
            String abilities = !ability.isBlank() ? RewardStatsMon.ability(ability) : info == null || info.abilities().isEmpty() ? "Random" : String.join(" or ", info.abilities());
            long answered = RewardStatsPage.answered;
            given(answered, 0, side, "Level", Integer.toString(Math.round(level * entered(answered, 100, 700))), 0xff7fe6ff, "The level it joins you at.");
            given(answered, 1, side, "Shiny", row.ranges.getOrDefault("shiny", "Never"), 0xffffd75e, "The chance that this Pokémon is shiny when you pull it.");
            given(answered, 2, side, "Nature", nature.isBlank() ? "Random" : RewardStatsMon.nature(nature), 0xffff8fcf, "A nature raises one stat by a tenth and lowers another.");
            given(answered, 3, side, "Gender", gender.isBlank() ? "Random" : gender, 0xffc2a4ff, gender.isBlank() ? "Picked the way the species allows." : "Always " + gender.toLowerCase(Locale.ROOT) + ".");
            given(answered, 4, side, "Perfect IVs", row.ranges.getOrDefault("perfect", "None guaranteed").replace(" guaranteed", ""), GREEN, "How many of its stats are sure to have the best IV of 31.");
            given(answered, 5, side, "Ability", abilities, 0xffffb47a, ability.isBlank() ? "One of: " + abilities : "Always " + abilities + ".");
        }

        var held = row == null ? ItemStack.EMPTY : RewardStatsPage.held(row.icon);
        String name = row == null ? "..." : row.icon.isBlank() ? "None" : held.isEmpty() ? RewardStatsPage.pretty(row.icon) : held.getHoverName().getString();
        slot("Held item", held, name, x, 584, w);
    }

    private static void given(long answered, int at, float x, String label, String value, int color, String help) {
        unfold(answered, at, () -> fact(label, value, x, 262 + at * 54, 354, color, List.of(line(label + "  " + value, color), line(help, INK))));
    }

    private static void entity(LivingEntity entity, float x, float w, float side) {
        var stack = RewardStatsPage.stack;
        var settings = CompanionRewards.settings(stack);
        var registries = entity.registryAccess();
        var gear = new EnumMap<EquipmentSlot, ItemStack>(EquipmentSlot.class);
        for (var slot : CompanionRewards.SLOTS) gear.put(slot, CompanionRewards.equipment(settings, slot, registries));
        heading("Entity stats", x, 245);
        var colors = RewardStatsPage.STAT_COLOR;
        var stats = List.of(
                RewardStatsPage.measure("Health", entity, Attributes.MAX_HEALTH, gear, 1, "", 100, colors[0], "How much damage it can take."),
                RewardStatsPage.measure("Attack", entity, Attributes.ATTACK_DAMAGE, gear, 1, "", 20, colors[1], "The damage of each of its hits."),
                RewardStatsPage.measure("Armor", entity, Attributes.ARMOR, gear, 1, "", 30, colors[2], "Softens the hits it takes."),
                RewardStatsPage.measure("Knockback", entity, Attributes.KNOCKBACK_RESISTANCE, gear, 100, "%", 1, colors[3], "How well it stands its ground when hit."),
                RewardStatsPage.measure("Size", entity, Attributes.SCALE, gear, 100, "%", 2, colors[4], "Its size next to the usual one."),
                RewardStatsPage.measure("Speed", entity, Attributes.MOVEMENT_SPEED, gear, 1, "", .5, colors[5], "How fast it moves. Yours is 0.1."));
        int corner = chart(stats.stream().map(RewardStatsPage.Measure::axis).toArray(StatRadar.Axis[]::new), x + w / 2, 418);
        if (corner >= 0) tip(stats.get(corner).lines());

        heading("Equipment", side, 245);
        String[] names = {"Head", "Chest", "Legs", "Feet", "Main hand", "Off hand"};
        for (int i = 0; i < names.length; i++) {
            var slot = CompanionRewards.SLOTS.get(i);
            var worn = gear.get(slot);
            String name = names[i] + (!worn.isEmpty() && CompanionRewards.hiddenArmor(settings, slot) ? " (hidden)" : "");
            int n = i;
            unfold(RewardStatsPage.opened, i + 2, () -> slot(name, worn, worn.isEmpty() ? "Empty" : worn.getHoverName().getString(), side, 262 + n * 54, 354));
        }
        var tags = new ArrayList<String>();
        var kind = CompanionRewards.kind(stack);
        if (kind != null) tags.add(kind.label);
        if (settings.getBoolean("Persistent")) tags.add("Never despawns");
        if (CompanionRewards.owned(stack, settings) && CompanionRewards.ownershipAvailable(entity)) tags.add("Already yours");
        if (settings.getBoolean("Glow")) tags.add("Glows");
        if (settings.getBoolean("Silent")) tags.add("Silent");
        lines(String.join("   ·   ", tags), side, 609, 16, 354, 22, MUTED);

        var skins = CompanionRewards.awSkins(settings, registries);
        if (skins.isEmpty()) {
            fact("Skins", "None", x, 584, w, GOLD, null);
            return;
        }
        frame("fact", x, 584, w, 48, 14);
        text("Skins", x + 15, 614, 17, MUTED);
        int room = (int) ((w - 130) / 44), shown = Math.min(skins.size(), room);
        for (int i = 0; i < shown; i++) {
            var skin = skins.get(i).stack();
            float at = x + 84 + i * 44;
            boolean hover = over(at, 588, 40, 40);
            int size = hover ? 38 : 32;
            ProgressPage71.item(g, skin, Math.round(at + 20 - size / 2f), Math.round(608 - size / 2f), size);
            if (hover) hovered = skin;
        }
        if (skins.size() > shown) right("+" + (skins.size() - shown), x + w - 15, 614, 17, MUTED);
    }

    private static void item(float x, float w, float side) {
        var stack = RewardStatsPage.stack;
        heading("Item stats", x, 245);
        String[][] facts = {{"Stack size", Integer.toString(stack.getMaxStackSize())},
                {"Durability", stack.isDamageableItem() ? number(stack.getMaxDamage() - stack.getDamageValue()) + " / " + number(stack.getMaxDamage()) : "Never wears out"},
                {"From", RewardStatsPage.pretty(BuiltInRegistries.ITEM.getKey(stack.getItem()).getNamespace())},
                {"Item rarity", RewardStatsPage.pretty(stack.getRarity().name().toLowerCase(Locale.ROOT))}};
        for (int i = 0; i < facts.length; i++) {
            int n = i;
            unfold(RewardStatsPage.opened, i + 1, () -> fact(facts[n][0], facts[n][1], x, 262 + n * 54, w, GOLD, null));
        }
        heading("Details", side, 245);
        float y = 278;
        var lines = new ArrayList<Component>();
        if (CompanionRewards.kind(stack) == CompanionRewards.Kind.RANDOM) lines.add(line("Summons a random companion, so its stats are not known yet.", GOLD));
        var client = Minecraft.getInstance();
        var details = stack.getTooltipLines(Item.TooltipContext.of(client.level), client.player, TooltipFlag.NORMAL);
        // The first line is the name, which the page already shows.
        for (int i = 1; i < details.size(); i++) if (!details.get(i).getString().isBlank()) lines.add(details.get(i));
        if (lines.isEmpty()) lines.add(line("No enchantments, effects or other details.", MUTED));
        for (Component line : lines) {
            if (y > 630) {
                text("Point at the item to read the rest.", side, y + 6, 15, GOLD);
                break;
            }
            var color = line.getStyle().getColor();
            for (var child : line.getSiblings()) if (color == null) color = child.getStyle().getColor();
            y = lines(ResonanceText.clean(line.getString()), side, y, 16, 354, 22, color == null ? SOFT : StatRadar.mix(0xff000000 | color.getValue(), 0xffffffff, .25)) + 3;
        }
        if (over(x - 455, 230, 380, 290)) hovered = stack;
    }

    /** A fact about something carried, with its picture. */
    private static void slot(String label, ItemStack held, String name, float x, float y, float w) {
        if (held.isEmpty()) {
            fact(label, name, x, y, w, GOLD, null);
            return;
        }
        boolean hover = over(x, y, w, 48);
        float heat = eased("slot" + label, hover ? 1 : 0, .18f);
        frame("fact", x, y, w, 48, 14);
        if (heat > .01f) rect(x + 3, y + 11, 3, 26, GOLD, heat);
        text(label, x + 15, y + 30, 17, MUTED);
        ProgressPage71.item(g, held, Math.round(x + w - 47), Math.round(y + 8), 32);
        boldRight(boldFit(name, 17, w - 84 - width(label, 17)), x + w - 56, y + 30, 17, StatRadar.mix(0xffcdeaff, GOLD, heat));
        if (hover) hovered = held;
    }

    // ------------------------------------------------------------------ the chart

    private static final float RADIUS = 112;

    private static float px(float cx, double r, int side) { return (float) (cx + Math.sin(side * Math.PI / 3) * r); }
    private static float py(float cy, double r, int side) { return (float) (cy - Math.cos(side * Math.PI / 3) * r); }

    /** GPT's web with the values stretched over it; returns the corner that is pointed at, or -1. */
    private static int chart(StatRadar.Axis[] axes, float cx, float cy) {
        double distance = Math.hypot(mx - cx, my - cy);
        int corner = distance < 12 || distance > RADIUS + 62 ? -1 : Math.floorMod((int) Math.round(Math.toDegrees(Math.atan2(mx - cx, cy - my)) / 60), 6);
        float open = in(60, 420), half = RADIUS * 1.25f;
        double breathe = still() ? .5 : .5 + .5 * Math.sin(time * 1.7);
        shapes(false);
        AstralGfx.radial(cx, cy, RADIUS * 1.5f, RADIUS * 1.5f, 0x68b6ff, (float) (.12 + .05 * breathe) * open, new float[] {0, 1, .5f, .4f, 1, 0}, 40);
        shapesEnd();
        ResonanceArt.draw(g, "radar", cx - half * open, cy - half * open, half * 2 * open, half * 2 * open, 0xffffff, open);

        float[] heat = new float[6];
        double[] base = new double[6], full = new double[6];
        long age = net.minecraft.Util.getMillis() - RewardStatsPage.opened;
        for (int i = 0; i < 6; i++) {
            heat[i] = eased("corner" + i, i == corner ? 1 : 0, .15f);
            // Each corner springs out a little after the one before it.
            double grow = still() ? 1 : StatRadar.spring((age - 180 - i * 70) / 620.0) * (1 + .01 * Math.sin(time * 2.3 + i * 1.9));
            base[i] = RADIUS * grow * (.04 + .96 * StatRadar.clamp(axes[i].base()));
            full[i] = RADIUS * grow * (.04 + .96 * StatRadar.clamp(axes[i].full()));
        }
        shapes(false);
        for (int i = 0; i < 6; i++) {
            int n = (i + 1) % 6;
            if (full[i] > base[i] + .5 || full[n] > base[n] + .5) AstralGfx.tri(cx, cy, alpha(GREEN, .1), px(cx, full[i], i), py(cy, full[i], i), alpha(GREEN, .42), px(cx, full[n], n), py(cy, full[n], n), alpha(GREEN, .42));
        }
        for (int i = 0; i < 6; i++) {
            int n = (i + 1) % 6;
            AstralGfx.tri(cx, cy, alpha(spectrum(0, 0), .5), px(cx, base[i], i), py(cy, base[i], i), alpha(at(base[i], i), .6 + .06 * breathe + .25 * heat[i]), px(cx, base[n], n), py(cy, base[n], n), alpha(at(base[n], n), .6 + .06 * breathe + .25 * heat[n]));
        }
        for (int i = 0; i < 6; i++) {
            int n = (i + 1) % 6;
            AstralGfx.segment(px(cx, base[i], i), py(cy, base[i], i), px(cx, base[n], n), py(cy, base[n], n), 5, alpha(StatRadar.mix(at((base[i] + base[n]) / 2, i), 0xffffffff, .3), 1));
        }
        for (int i = 0; i < 6; i++) {
            double tip = Math.max(base[i], full[i]);
            float x = px(cx, tip, i), y = py(cy, tip, i), r = 3.4f + 2 * heat[i];
            AstralGfx.radial(x, y, 16 + 12 * heat[i], 16 + 12 * heat[i], axes[i].color() & 0xffffff, .5f + .4f * heat[i], new float[] {0, .8f, .4f, .3f, 1, 0}, 18);
            AstralGfx.disc(x, y, r, alpha(StatRadar.mix(axes[i].color(), 0xffffffff, .45), 1), 16);
        }
        shapesEnd();
        for (int i = 0; i < 6; i++) {
            float seen = entered(RewardStatsPage.opened, 260 + i * 70, 380), before = ResonanceArt.fade;
            ResonanceArt.fade = before * seen;
            float x = px(cx, RADIUS + (i % 3 == 0 ? 22 : 42), i), y = py(cy, RADIUS + (i % 3 == 0 ? 22 : 34), i);
            if (i == 0) y -= 14;
            if (i == 3) y += 4;
            centred(axes[i].name(), x, y, 16, StatRadar.mix(SOFT, axes[i].color(), .25 + .75 * heat[i]));
            String value = axes[i].value(), note = axes[i].note();
            float w = boldWidth(value, 17), gap = note.isEmpty() ? 0 : 6 + width(note, 14);
            bold(value, x - (w + gap) / 2, y + 19, 17, INK);
            if (!note.isEmpty()) text(note, x - (w + gap) / 2 + w + 6, y + 19, 14, note.startsWith("+") ? GREEN : GOLD);
            ResonanceArt.fade = before;
        }
        return corner;
    }

    private static int at(double r, int side) { return spectrum(Math.sin(side * Math.PI / 3) * r / RADIUS, -Math.cos(side * Math.PI / 3) * r / RADIUS); }

    /** GPT's sweep from blue over violet to gold, across the chart from its top left. */
    private static int spectrum(double x, double y) {
        double s = StatRadar.clamp(.5 + (x + y) * .42);
        return s < .48 ? StatRadar.mix(0xff68e6ff, 0xffbe84ff, s / .48) : StatRadar.mix(0xffbe84ff, 0xffffc06d, (s - .48) / .52);
    }
}
