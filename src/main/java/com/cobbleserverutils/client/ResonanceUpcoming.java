package com.cobbleserverutils.client;

import static com.cobbleserverutils.client.ResonanceKit.*;

import com.cobbleserverutils.GachaStateS2C;
import com.cobbleserverutils.banner.BannerDirectHooks;
import com.cobbleserverutils.economy.WishKind27;
import java.util.List;
import java.util.Locale;
import net.minecraft.world.item.ItemStack;

/** The Upcoming page of the Celestial Resonance menu: what is scheduled, with its rate-ups, odds and reminders. */
final class ResonanceUpcoming {
    private static final int SHOWN = 4, ROWS = 9;
    private static final float LIST = 430;

    private ResonanceUpcoming() {}

    static void draw(Object owner, WishHud30.Ui u, long opened, float left, float right, Runnable back) {
        var all = UpcomingPage70.list();
        String next = all.isEmpty() ? "" : all.size() + (all.size() == 1 ? " banner" : " banners") + " scheduled";
        bar("Upcoming banners", next, left, right, right - 212, back);
        button("remindAll", right - 196, 148, 196, 42, "check", "Remind me of all", false, !all.isEmpty(), UpcomingPage70::remindAll);
        if (all.isEmpty()) {
            icon("upcoming", (left + right) / 2, 380, 150);
            centred("No banners are scheduled right now.", (left + right) / 2, 500, 20, INK);
            centred("New ones appear here as soon as the server plans them.", (left + right) / 2, 530, 17, MUTED);
            return;
        }
        int pages = (all.size() + SHOWN - 1) / SHOWN;
        u.upcomingSel = Math.clamp(u.upcomingSel, 0, all.size() - 1);
        u.upcomingListPage = Math.clamp(u.upcomingListPage, 0, pages - 1);
        for (int i = 0; i < SHOWN; i++) {
            int at = u.upcomingListPage * SHOWN + i;
            if (at >= all.size()) break;
            float y = 212 + i * 106;
            unfold(opened, i, () -> entry(u, all.get(at), at, left, y));
        }
        if (pages > 1) pager("upcoming", left + LIST / 2, 640, u.upcomingListPage, pages, page -> u.upcomingListPage = page);
        unfold(opened, 1, () -> banner(owner, u, all, all.get(u.upcomingSel), left + LIST + 22, right));
    }

    private static boolean reminded(Object banner) { return UpcomingPage70.reminders().contains(UpcomingPage70.id(banner).toLowerCase(Locale.ROOT)); }

    private static void entry(WishHud30.Ui u, Object banner, int at, float x, float y) {
        boolean on = at == u.upcomingSel;
        int accent = StatRadar.mix(UpcomingPage70.accent(banner), 0xffffffff, .2);
        float heat = eased("upcoming" + at, over(x, y, LIST, 98) ? 1 : 0, .18f), glow = eased("upcomingOn" + at, on ? 1 : 0, .2f);
        frame("slot", x, y, LIST, 98, 22);
        shapes(false);
        AstralGfx.hgrad(x + 3, y + 3, x + LIST * .8f, y + 95, alpha(accent, .1 + .1 * heat + .16 * glow), alpha(accent, 0));
        AstralGfx.rect(x, y + 14, x + 3, y + 84, alpha(GOLD, glow));
        shapesEnd();
        ResonanceMenu.art(banner, x + 12, y + 11, 147, 76, 16);
        ResonanceArt.ends(g, on ? "banner_hover" : "banner_off", x + 12, y + 11, 147, 76, 37, 80, 1);
        float tx = x + 172, room = LIST - 172 - 40;
        title(titleFit(ResonanceText.clean(WishHud30.str(banner, "name")), 21, room), tx, y + 31, 21, on ? GOLD : CREAM);
        text(fit(UpcomingPage70.countdown(banner), 16, room + 24), tx, y + 56, 16, 0xff9fe9ff);
        text(fit(UpcomingPage70.waiting(banner) ? "Runs for " + UpcomingPage70.days(UpcomingPage70.duration(banner))
                : UpcomingPage70.when(System.currentTimeMillis() + UpcomingPage70.remaining(banner)) + "   ·   " + UpcomingPage70.days(UpcomingPage70.duration(banner)), 15, room + 24), tx, y + 80, 15, MUTED);
        if (reminded(banner)) icon("check", x + LIST - 24, y + 24, 24);
        hit(x, y, LIST, 98, () -> {
            if (u.upcomingSel == at) return;
            u.upcomingSel = at;
            u.upcomingPool = false;
            u.poolPage = 0;
        });
    }

    private static void banner(Object owner, WishHud30.Ui u, List<Object> all, Object banner, float x, float right) {
        float w = right - x, in = x + 22, end = right - 22;
        frame("panel", x, 212, w, 452, 30);
        // The banner's picture fades into the panel behind its name.
        float picture = Math.min(w * .62f, 640);
        ResonanceMenu.art(banner, right - picture - 2, 214, picture, 112, 0);
        shapes(false);
        AstralGfx.hgrad(right - picture - 3, 213, right - 2, 326, alpha(0x14263f, 1), alpha(0x14263f, .12));
        int clear = alpha(0x14233b, 0), full = alpha(0x14233b, 1);
        AstralGfx.quad(right - picture - 3, 275, clear, right - 1, 275, clear, right - 1, 327, full, right - picture - 3, 327, full);
        shapesEnd();
        title(titleFit(ResonanceText.clean(WishHud30.str(banner, "name")), 36, w - 60), in, 256, 36, CREAM);
        long start = System.currentTimeMillis() + UpcomingPage70.remaining(banner), lasts = UpcomingPage70.duration(banner);
        icon("clock", in + 10, 279, 22);
        String count = UpcomingPage70.countdown(banner), partner = UpcomingPage70.alongside(all, banner);
        bold(count, in + 30, 285, 18, 0xffffe4b4);
        if (partner != null) text(fit("Runs alongside " + partner, 16, w - 90 - boldWidth(count, 18)), in + 48 + boldWidth(count, 18), 285, 16, SOFT);
        text(UpcomingPage70.waiting(banner) ? "Starts as soon as a banner slot opens, for " + UpcomingPage70.days(lasts)
                : UpcomingPage70.when(start) + "   to   " + UpcomingPage70.when(start + lasts) + "   ·   " + UpcomingPage70.days(lasts), in, 313, 16, SOFT);

        var entries = UpcomingPage70.pool(banner);
        if (u.upcomingPool) pool(u, entries, in, end);
        else overview(owner, u, banner, entries, in, end);

        boolean set = reminded(banner);
        button("remind", in, 614, 218, 40, set ? "check" : "clock", set ? "Reminder set" : "Remind me when live", set, true, () -> UpcomingPage70.toggleReminder(banner));
        button("pool", in + 228, 614, 196, 40, u.upcomingPool ? "back" : "rewards", u.upcomingPool ? "Back to details" : "See the full pool", false, !entries.isEmpty(), () -> {
            u.upcomingPool = !u.upcomingPool;
            u.poolPage = 0;
        });
        if (!u.upcomingPool) right(fit(entries.isEmpty() ? "The pool is announced closer to launch." : "Rates are final once it goes live.", 15, end - in - 440), end, 640, 15, MUTED);
    }

    private static void overview(Object owner, WishHud30.Ui u, Object banner, List<Object> entries, float left, float right) {
        var featured = Gallery32.featured(entries);
        var ids = UpcomingPage70.rateupIds(banner);
        int count = featured.isEmpty() ? Math.min(3, ids.size()) : featured.size(), index = UpcomingPage70.index(banner);
        heading("Rate up", left, 347);
        if (count == 0) text("No featured rewards announced yet.", left, 420, 17, MUTED);
        float w = (right - left - 24) / 3;
        for (int i = 0; i < count; i++) {
            float x = left + i * (w + 12), y = 357;
            Object entry = featured.isEmpty() ? null : featured.get(i);
            int rank = entry == null ? 5 : rank(entry);
            ResonanceArt.columns(g, "card_" + TIER_KEY[rank], x, y, w, 144, new float[] {0, 500, 860, 940}, 144 / 460f, 1);
            int mx = Math.round(x + 7), my = Math.round(y + 3), size = 138;
            String name;
            if (entry != null) {
                WishHud30.rotatablePreview(u, -1 - index, "UPCOMING", i, g, entry, mx, my, 146, size, index * 7 + i);
                name = WishHud30.rewardName(entry);
            } else {
                String id = ids.get(i);
                name = RewardStatsPage.pretty(id);
                if (WishClient27.pokemonMode() && WishHud30.invoke(BannerDirectHooks.class, "createPokemonStackFromId", id) instanceof ItemStack stack && !stack.isEmpty())
                    WishHud30.preview(g, true, stack, mx, my, 146, size, index * 7 + i, null);
            }
            float tx = x + 168, room = w - 182;
            heading(TIER_NAME[rank], tx, y + 44, 13, TIER[rank]);
            title(titleFit(ResonanceText.clean(name), 19, room), tx, y + 70, 19, CREAM);
            if (entry != null) text(Gallery32.rate((Double) WishHud30.get(entry, "rate")), tx, y + 113, 16, MUTED);
        }

        var state = (GachaStateS2C) WishHud30.get(owner, "state");
        long cost = state.getCostWishes();
        int multi = Math.max(2, PackClient46.mult(state, owner));
        var kind = WishKind27.parse(WishClient27.state.banners.getOrDefault(UpcomingPage70.id(banner), "GACHA"));
        var pity = ResonancePages.Pity.of(kind);
        String[][] facts = {{"Cost", number(cost) + (cost == 1 ? " wish" : " wishes")}, {"×" + multi, number(cost * multi) + " wishes"}, {"Pity", pity == null ? "-" : pity.counts()[2] + " / " + pity.limits()[2]},
                {"Pool", entries.isEmpty() ? "Not yet" : entries.size() + " rewards"}, {"Pity for", pity == null ? "-" : pity.global() ? "All banners" : kind.label}};
        float f = (right - left - 32) / 5;
        for (int i = 0; i < facts.length; i++) fact(facts[i][0], facts[i][1], left + i * (f + 8), 510, f, GOLD, null);

        if (entries.isEmpty()) return;
        double[] odds = UpcomingPage70.tierOdds(entries);
        double total = 0;
        for (int rank = 1; rank <= 5; rank++) total += odds[rank];
        if (total <= 0) return;
        float wide = right - left;
        wide("track", left, 566, wide, 17, 1);
        float from = left + wide * .026f, all = wide * .948f, at = from, label = left;
        for (int rank = 5; rank >= 1; rank--) {
            if (odds[rank] <= 0) continue;
            // Even the rarest keeps a sliver that can be seen.
            float part = rank == 1 ? from + all - at : Math.max(9, (float) (all * odds[rank] / total));
            wide("fill_" + TIER_KEY[rank], at, 570, part, 9, 1);
            at += part + 1;
            icon(TIER_KEY[rank], label + 9, 596, 20);
            String says = TIER_NAME[rank] + " " + Gallery32.rate(odds[rank]);
            text(says, label + 23, 601, 14.5f, TIER[rank]);
            label += 41 + width(says, 14.5f);
        }
    }

    private static void pool(WishHud30.Ui u, List<Object> entries, float left, float right) {
        int each = ROWS * 2, pages = Math.max(1, (entries.size() + each - 1) / each);
        u.poolPage = Math.clamp(u.poolPage, 0, pages - 1);
        heading("Full pool   /   " + entries.size() + " rewards", left, 347);
        float w = (right - left - 14) / 2;
        for (int i = 0; i < each; i++) {
            int at = u.poolPage * each + i;
            if (at >= entries.size()) break;
            Object entry = entries.get(at);
            float x = left + i / ROWS * (w + 14), y = 358 + i % ROWS * 28;
            int rank = rank(entry);
            boolean up = WishHud30.featuredReward(entry);
            rect(x, y, w, 26, i % 2 == 0 ? 0x0d2138 : 0x091a30, .75);
            rect(x, y, 2.5f, 26, TIER[rank], 1);
            if (WishHud30.invoke(entry, "getStack") instanceof ItemStack stack && !stack.isEmpty()) ProgressPage71.item(g, stack, Math.round(x + 9), Math.round(y + 2), 22);
            String rate = Gallery32.rate((Double) WishHud30.get(entry, "rate"));
            float room = w - 62 - width(rate, 15);
            String name = fit(ResonanceText.clean(WishHud30.rewardName(entry)), 15.5f, room);
            text(name, x + 40, y + 18.5f, 15.5f, up ? GOLD : INK);
            right(rate, x + w - 10, y + 18.5f, 15, TIER[rank]);
        }
        pager("pool", right - 130, 616, u.poolPage, pages, page -> u.poolPage = page);
    }
}
