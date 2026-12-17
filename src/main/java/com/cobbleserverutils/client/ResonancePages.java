package com.cobbleserverutils.client;

import static com.cobbleserverutils.client.ResonanceKit.*;

import com.cobbleserverutils.GachaEntry;
import com.cobbleserverutils.GachaStateS2C;
import com.cobbleserverutils.compat.FittedPokemonPreview;
import com.cobbleserverutils.economy.Pity28;
import com.cobbleserverutils.economy.WishKind27;
import com.cobbleserverutils.mode.CompanionRewards;
import com.mojang.blaze3d.systems.RenderSystem;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.stream.Collectors;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;

/** The Details, History and Rewards pages of the Celestial Resonance menu. */
final class ResonancePages {
    private static final int ROWS = 6;

    private ResonancePages() {}

    /** The large panel every page sits on. */
    static void panel(Page p) { ResonanceKit.frame("folio", p.edge(), 128, p.width() - 2 * p.edge(), 573, 60); }

    /** How far the player is toward each guarantee of a wish type, and whether all types share one counter. */
    record Pity(boolean global, int[] counts, int[] limits) {
        static Pity of(WishKind27 kind) {
            var view = ProgressClient28.view();
            if (view == null) return null;
            boolean global = view.settings.mode.equals("GLOBAL");
            String key = global ? "GLOBAL" : kind.name();
            return new Pity(global, view.counters.getOrDefault(key, new int[3]), Pity28.limits(view.settings, key, new int[] {10, 56, 111}));
        }
        double share(int i) { return counts[i] / (double) Math.max(1, limits[i]); }
    }

    // ------------------------------------------------------------------ details

    static void details(Object owner, long opened, float left, float right) {
        var state = (GachaStateS2C) WishHud30.get(owner, "state");
        var kind = WishClient27.selected(owner);
        long cost = state.getCostWishes();
        int multi = Math.max(2, PackClient46.mult(state, owner));
        boolean fifty = ProgressPage71.fifty(owner);
        float w = (right - left - 30) / 2, r = left + w + 30;
        unfold(opened, 0, () -> {
            ResonanceKit.frame("panel", left, 212, w, 452, 30);
            float x = left + 25, end = left + w - 25;
            ResonanceMenu.wish(kind, x + 28, 251, 56);
            bold(number(cost) + " per pull", x + 72, 261, 24, INK);
            right("×" + multi + "   /   " + number(cost * multi) + " wishes", end, 259, 18, 0xffa0f6ff);
            heading("×" + multi + " guarantees Rare+" + (fifty ? "   ·   50/50 on" : ""), x, 309);
            heading("Odds per pull", x, 342);
            double[] odds = {0, 0, state.getChanceRare(), state.getChanceEpic(), state.getChanceUltra(), state.getChanceLegendary()};
            odds[1] = Math.max(0, 100 - odds[2] - odds[3] - odds[4] - odds[5]);
            for (int i = 0; i < 5; i++) {
                int rank = 5 - i;
                float y = 374 + i * 54;
                icon(TIER_KEY[rank], x + 16, y, 33);
                text(TIER_NAME[rank], x + 41, y + 5, 18, INK);
                boldRight(Gallery32.rate(odds[rank]), end, y + 8, 18, TIER[rank]);
                meter("odds" + rank, rank, x, y + 17, w - 50, 17, odds[rank] <= 0 ? 0 : Math.max(.02, Math.sqrt(odds[rank] / 100)));
            }
            text("Square-root scale keeps small odds visible.", x, 648, 16, MUTED);
        });
        unfold(opened, 1, () -> {
            ResonanceKit.frame("panel", r, 212, w, 452, 30);
            float x = r + 25, inner = w - 50;
            var pity = Pity.of(kind);
            heading("Pity   /   " + (pity == null ? "" : pity.global ? "Shared globally" : kind.label), x, 245);
            if (pity == null) {
                text("Waiting for the pity settings...", x, 285, 18, MUTED);
                return;
            }
            for (int i = 0; i < 3; i++) {
                int rank = i + 3, left2 = Math.max(0, pity.limits[i] - pity.counts[i]);
                float y = 264 + i * 94;
                ResonanceKit.frame("slot", x, y, inner, 79, 22);
                icon(TIER_KEY[rank], x + 34, y + 26, 33);
                String name = TIER_NAME[rank];
                bold(name, x + 58, y + 30, 18, TIER[rank]);
                bold(pity.counts[i] + " / " + pity.limits[i], x + 80 + boldWidth(name, 18), y + 30, 18, TIER[rank]);
                right(left2 == 0 ? "Guaranteed on the next pull" : left2 + (left2 == 1 ? " pull" : " pulls") + " to guarantee", x + inner - 18, y + 33, 18, INK);
                meter("details" + rank, rank, x + 18, y + 50, inner - 36, 17, pity.share(i));
            }
            lines("Each rarity has its own counter. Pulling that rarity resets only its counter."
                    + (fifty ? " Lose a 50/50 and the next featured reward is guaranteed." : ""), x, 569, 16, inner, 24, MUTED);
        });
    }

    // ------------------------------------------------------------------ history

    /** Draws the filters in the heading line and returns where they begin. */
    static float historyFilters(float right) {
        float x = right;
        for (int i = ProgressClient28.KEYS.length - 1; i >= 0; i--) {
            String key = ProgressClient28.KEYS[i], name = i == 0 ? "All wishes" : ProgressClient28.name(key);
            float w = Math.max(132, width(name, 17) + 36);
            x -= w;
            tab("history" + key, x, 148, w, 42, name, key.equals(ProgressClient28.filter), () -> {
                ProgressClient28.filter = key;
                ProgressClient28.page = 0;
            });
            x -= 8;
        }
        return x;
    }

    static void history(long opened, float left, float right) {
        List<GachaEntry> list = ProgressClient28.entries();
        var view = ProgressClient28.view();
        long total = view == null ? list.size() : view.totals.getOrDefault(ProgressClient28.filter, (long) list.size());
        long legendary = 0, ultra = 0, shiny = 0, since = -1;
        for (int i = list.size() - 1; i >= 0; i--) {
            int rank = ProgressPage71.rank(list.get(i).getTier());
            if (rank == 4) {
                legendary++;
                if (since < 0) since = list.size() - 1 - i;
            }
            if (rank == 3) ultra++;
            if (Pity28.shiny(list.get(i).getDesc())) shiny++;
        }
        // The server counts every pull ever made; the list only holds the latest ones.
        long[] tally = view == null || view.tally == null ? null : view.tally.get(ProgressClient28.filter);
        if (tally != null && tally.length == 4) {
            legendary = tally[0];
            ultra = tally[1];
            shiny = tally[2];
            since = tally[3] > 0 ? Math.max(0, total - tally[3]) : -1;
        }
        boolean pokemon = WishClient27.pokemonMode();
        String last = since < 0 ? legendary > 0 ? "Not recorded" : "None yet" : since == 0 ? "Latest pull" : number(since) + (since == 1 ? " pull ago" : " pulls ago");
        String[][] stats = {{"power", "Total pulls", number(total)}, {"legendary", "Legendary", number(legendary)},
                pokemon ? new String[] {"shiny", "Shiny", number(shiny)} : new String[] {"ultra", "Ultra", number(ultra)}, {"history", "Last legendary", last}};
        int[] tints = {0x6dafff, 0xff7b49, 0xffcc53, 0xac93ff};
        float w = (right - left - 33) / 4;
        for (int i = 0; i < 4; i++) {
            int n = i;
            float x = left + i * (w + 11);
            unfold(opened, i, () -> {
                ResonanceKit.frame("stat", x, 212, w, 64, 24);
                shapes(false);
                AstralGfx.hgrad(x + 4, 216, x + w * .6f, 272, alpha(tints[n], .17), alpha(tints[n], 0));
                shapesEnd();
                icon(stats[n][0], x + 40, 244, 42);
                text(stats[n][1], x + 77, 238, 16, MUTED);
                bold(boldFit(stats[n][2], 22, w - 90), x + 77, 265, 22, INK);
            });
        }
        var shown = ProgressClient28.shown();
        int pages = Math.max(1, (shown.size() + ROWS - 1) / ROWS);
        ProgressClient28.page = Math.clamp(ProgressClient28.page, 0, pages - 1);
        int only = ProgressClient28.rarity;
        if (shown.isEmpty()) text(only < 0 || list.isEmpty() ? "No recorded pulls yet." : "No " + TIER_NAME[only + 1].toLowerCase(java.util.Locale.ROOT) + " pulls recorded here.", left + 8, 325, 18, MUTED);
        for (int i = 0; i < ROWS; i++) {
            int at = shown.size() - 1 - ProgressClient28.page * ROWS - i, n = i;
            if (at < 0) break;
            unfold(opened, i, () -> row(shown.get(at), at, left, 289 + n * 56, right - left));
        }
        pager("history", (left + right) / 2, 633, ProgressClient28.page, pages, page -> ProgressClient28.page = page);
        rarities(left);
        if (only >= 0) right(number(shown.size()) + " " + TIER_NAME[only + 1].toLowerCase(java.util.Locale.ROOT) + (shown.size() == 1 ? " pull" : " pulls"), right, 656, 16, TIER[only + 1]);
        else if (total > list.size() && !list.isEmpty()) right("Latest " + number(list.size()) + " of " + number(total) + " pulls", right, 656, 16, MUTED);
    }

    /** The rarity buttons below the list: all of them, then one each from legendary down. */
    private static void rarities(float left) {
        float x = left;
        for (int rank = 5; rank >= 0; rank--) {
            int only = rank == 5 ? -1 : rank;
            boolean on = ProgressClient28.rarity == only;
            float w = only < 0 ? 64 : on ? 58 + width(TIER_NAME[only + 1], 17) : 46;
            plate("rarity" + only, "tab", "tab_gold", x, 633, w, 35, only < 0 ? null : TIER_KEY[only + 1], only < 0 ? "All" : on ? TIER_NAME[only + 1] : "", on && only >= 0 ? TIER[only + 1] : on ? GOLD : 0xffb1cde7, on, true, () -> {
                ProgressClient28.rarity = on ? -1 : only;
                ProgressClient28.page = 0;
            });
            if (only >= 0 && !on && over(x, 633, w, 35)) tip(List.of(Component.literal("Only " + TIER_NAME[only + 1].toLowerCase(java.util.Locale.ROOT) + " pulls")));
            x += w + 6;
        }
    }

    private static void row(GachaEntry entry, int seed, float x, float y, float w) {
        var info = ProgressPage71.parse(entry.getDesc());
        int rank = ProgressPage71.rank(entry.getTier()) + 1, tone = TIER[rank];
        float heat = eased("row" + (int) y, over(x, y, w, 51) ? 1 : 0, .18f);
        wide("row", x, y, w, 51, 1);
        shapes(false);
        AstralGfx.hgrad(x + 3, y + 3, x + w * .3f, y + 48, alpha(tone, .16 + .12 * heat), alpha(tone, 0));
        AstralGfx.rect(x + 1, y + 10, x + 9, y + 41, alpha(tone, .22));
        AstralGfx.rect(x + 4, y + 10, x + 7, y + 41, alpha(tone, 1));
        AstralGfx.disc(x + 47, y + 25.5f, 24, alpha(tone, .45), 40);
        AstralGfx.disc(x + 47, y + 25.5f, 22.8f, alpha(0x0a1a38, 1), 40);
        shapesEnd();
        reward(info, rank, Math.round(x + 26), Math.round(y + 4.5f), 42, seed);
        float end = x + w, names = w - 437 - 110;
        String name = boldFit(rowName(info), 17, names);
        if (info.detail().isEmpty()) bold(name, x + 86, y + 32, 17, INK);
        else {
            bold(name, x + 86, y + 22, 17, INK);
            text(fit(info.detail().replace("  -  ", "   ·   "), 14.5f, names), x + 86, y + 42, 14.5f, 0xffacc3d7);
        }
        if (info.shiny()) {
            float at = x + 106 + Math.max(boldWidth(name, 17), width(info.detail(), 14.5f));
            icon("shiny", at + 8, y + 26, 22);
            text("Shiny", at + 23, y + 31, 15, 0xffffe296);
        }
        icon(TIER_KEY[rank], end - 437, y + 25, 29);
        bold(TIER_NAME[rank], end - 415, y + 31, 17, tone);
        text(fit(ProgressPage71.wishName(entry.wishType28), 17, 140), end - 279, y + 32, 17, INK);
        right(ProgressPage71.WHEN.format(new Date(entry.getTime())).replace(" ", "   "), end - 25, y + 31, 15, 0xffacc3d7);
    }

    /** What was won, small: a species' own sprite if a resource pack has one, its model, or the item. */
    /** A companion is listed by its own name instead of that of the item that calls it. */
    private static String rowName(ProgressPage71.Row row) {
        if (row.pokemon() || !WishClient27.companionMode()) return row.name();
        var stack = ProgressPage71.itemFor(row.itemName());
        if (stack.isEmpty() || CompanionRewards.entityId(stack) == null) return row.name();
        String own = CompanionRewards.name(stack).getString();
        return row.name().startsWith("1x ") || !row.name().endsWith("x " + row.itemName()) ? own : row.name().substring(0, row.name().length() - row.itemName().length()) + own;
    }

    private static void reward(ProgressPage71.Row row, int rank, int x, int y, int size, int seed) {
        try {
            if (row.pokemon()) {
                var art = ProgressPage71.sprite(row.itemName(), row.shiny());
                if (art.isPresent()) {
                    g.flush();
                    RenderSystem.enableBlend();
                    RenderSystem.defaultBlendFunc();
                    g.blit(art.get(), x + 2, y + 2, 0, 0f, 0f, size - 4, size - 4, size - 4, size - 4);
                    g.flush();
                    return;
                }
                if (ProgressPage71.monFor(row.itemName()) instanceof ItemStack stack && !stack.isEmpty()) {
                    var parsed = new WishHud30.Preview(true, stack);
                    FittedPokemonPreview.windowBackground(g, x, y, x + size, y + size, 0, 0, parsed);
                    if (FittedPokemonPreview.draw(g, parsed, x + size / 2, y + size / 2, size, net.minecraft.Util.getMillis(), seed, 0f)) return;
                }
            } else {
                var stack = ProgressPage71.itemFor(row.itemName());
                if (!stack.isEmpty()) {
                    if (WishClient27.companionMode() && RewardModelPreview.drawPortrait(g, stack, x + 2, y + 2, size - 4)) return;
                    ProgressPage71.item(g, stack, x + 5, y + 5, size - 10);
                    return;
                }
            }
        } catch (RuntimeException unknown) {
            // The rarity's gem stands in for it.
        }
        icon(TIER_KEY[rank], x + size / 2f, y + size / 2f, size * .8f);
    }

    // ------------------------------------------------------------------ rewards

    /** The rewards of one kind, and the tab that shows them. */
    private record Group(String name, String view, List<Object> entries, Runnable choose) {}

    private static List<Group> groups(WishHud30.Ui u, List<Object> all) {
        var groups = new ArrayList<Group>();
        var rest = Gallery32.filtered(all, false);
        if (WishClient27.pokemonMode()) groups.add(new Group("Pokémon", "POKEMON", Gallery32.filtered(all, true), () -> {
            u.pokemonRewards = true;
            u.poolPage = 0;
        }));
        if (WishClient27.companionMode()) {
            var split = rest.stream().collect(Collectors.partitioningBy(Gallery32::isCompanion));
            groups.add(new Group("Entities", "ENTITY", split.get(true), () -> {
                u.pokemonRewards = false;
                u.companionRewards = true;
                u.poolPage = 0;
            }));
            rest = split.get(false);
        }
        groups.add(new Group("Items", "ITEMS", rest, () -> {
            u.pokemonRewards = false;
            u.companionRewards = false;
            u.poolPage = 0;
        }));
        // Only the kinds this banner really gives get a tab.
        if (groups.stream().anyMatch(group -> !group.entries.isEmpty())) groups.removeIf(group -> group.entries.isEmpty());
        return groups;
    }

    private static Group chosen(WishHud30.Ui u, List<Group> groups) {
        boolean pokemon = WishClient27.pokemonMode() && u.pokemonRewards;
        boolean entities = WishClient27.companionMode() && (u.companionRewards == null ? !WishClient27.mixedMode() : u.companionRewards);
        String view = pokemon ? "POKEMON" : entities ? "ENTITY" : "ITEMS";
        return groups.stream().filter(group -> group.view.equals(view)).findFirst().orElse(groups.getFirst());
    }

    static float rewardTabs(WishHud30.Ui u, int banner, float right) {
        var groups = groups(u, WishHud30.pool(banner));
        if (groups.size() < 2) return right;
        var chosen = chosen(u, groups);
        float x = right;
        for (int i = groups.size() - 1; i >= 0; i--) {
            var group = groups.get(i);
            String label = group.name + "   " + group.entries.size();
            float w = Math.max(132, width(label, 17) + 36);
            x -= w;
            tab("rewards" + group.view, x, 148, w, 42, label, group == chosen, group.choose);
            x -= 8;
        }
        return x;
    }

    static void rewards(WishHud30.Ui u, int banner, long opened, float left, float right) {
        var group = chosen(u, groups(u, WishHud30.pool(banner)));
        var list = group.entries;
        int pages = Math.max(1, (list.size() + 5) / 6);
        u.poolPage = Math.clamp(u.poolPage, 0, pages - 1);
        if (list.isEmpty()) text("This banner has no " + (group.view.equals("POKEMON") ? "Pokémon" : group.name.toLowerCase(java.util.Locale.ROOT)) + " in its pool.", left + 8, 250, 18, MUTED);
        float w = (right - left - 24) / 3;
        for (int i = 0; i < 6; i++) {
            int at = u.poolPage * 6 + i;
            if (at >= list.size()) break;
            Object entry = list.get(at);
            float x = left + i % 3 * (w + 12), y = 212 + i / 3 * 214;
            unfold(opened, i, () -> {
                int rank = rank(entry);
                float heat = eased("card" + (int) x + (int) y, over(x, y, w, 202) ? 1 : 0, .18f);
                g.pose().pushPose();
                g.pose().translate(0, -3 * heat, 0);
                // The ring around the model keeps its shape; only the plain part beside it grows with the window.
                ResonanceArt.columns(g, "card_" + TIER_KEY[rank], x, y, w, 202, new float[] {0, 500, 860, 940}, 202 / 460f, 1);
                if (heat > .01f) rect(x + 8, y + 8, w - 16, 186, TIER[rank], .05 * heat);
                WishHud30.rotatablePreview(u, banner, group.view, at, g, entry, Math.round(x + 10), Math.round(y + 4), 205, 194, banner * 1000 + at);
                WishHud30.card(u, banner, group.view, at, entry, Math.round(x), Math.round(y), Math.round(w), 202);
                float tx = x + 238, room = w - 258;
                heading(TIER_NAME[rank], tx, y + 65, 15, TIER[rank]);
                var names = ResonanceText.wrap(ResonanceText.Face.TITLE, 23, ResonanceText.clean(WishHud30.rewardName(entry)), room);
                boolean two = names.size() > 1;
                float size = two ? 20 : 23;
                if (two) names = ResonanceText.wrap(ResonanceText.Face.TITLE, 20, ResonanceText.clean(WishHud30.rewardName(entry)), room);
                title(titleFit(names.getFirst(), size, room), tx, y + (two ? 89 : 100), size, CREAM);
                if (two && names.size() > 1) title(titleFit(String.join(" ", names.subList(1, names.size())), size, room), tx, y + 112, size, CREAM);
                double rate = ((Number) WishHud30.get(entry, "rate")).doubleValue();
                String shown = rate <= 0 ? "Set by the pool" : Gallery32.rate(rate), extra = WishHud30.str(entry, "extra");
                if (group.view.equals("ENTITY") && WishHud30.invoke(entry, "getStack") instanceof ItemStack stack && CompanionRewards.kind(stack) != null) shown = CompanionRewards.kind(stack).label + "   ·   " + shown;
                else if (group.view.equals("ITEMS")) shown = extra.replace("ITEM X", "×").replace("-", " to ") + "   ·   " + shown;
                text(fit(shown, 17, room), tx, y + 153, 17, MUTED);
                if (WishHud30.featuredReward(entry)) text("Rate up", tx, y + 177, 15, GOLD);
                g.pose().popPose();
            });
        }
        pager("rewards", (left + right) / 2, 636, u.poolPage, pages, page -> {
            u.poolPage = page;
        });
    }
}
