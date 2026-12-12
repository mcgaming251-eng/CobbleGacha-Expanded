package com.cobbleserverutils.economy;

import java.time.*;
import java.time.temporal.TemporalAdjusters;
import java.util.*;
import static com.cobbleserverutils.economy.ShopModel67.*;

/** Per-player wish purchases, bucketed by UTC day so schedule edits can recount the same purchases. */
final class WishShopLimits {
    private WishShopLimits() {}

    static String id(String currency, WishKind27 kind) {
        String suffix = kind == WishKind27.GACHA ? "wish" : kind.itemId;
        return (currency.equals("WISHLIGHT") ? "builtin_wl_" : "builtin_wp_") + suffix;
    }

    static WishOfferSetting setting(AutoShopSettings settings, String currency, WishKind27 kind) {
        WishOfferSetting saved = settings.wishOffers.get(id(currency, kind));
        if (saved != null) return saved;
        var defaults = new WishOfferSetting();
        boolean light = currency.equals("WISHLIGHT");
        defaults.price = light ? 20 : 10;
        defaults.limit = light ? 20 : 0;
        return defaults;
    }

    static void validate(AutoShopSettings settings) {
        if (!"WEEKLY".equals(settings.wishCycle) && !"MONTHLY".equals(settings.wishCycle)) {
            throw new IllegalArgumentException("Wish refresh must be weekly or monthly.");
        }
        if (!validLimit(settings.wishlightBudget) || !validLimit(settings.wishprismBudget)
                || settings.wishResetDay < 0 || settings.wishResetDay > 7 || settings.wishOffers == null || settings.wishOffers.size() > 8) {
            throw new IllegalArgumentException("Wish budgets and limits must be 0-1,000,000.");
        }
        Set<String> ids = new HashSet<>();
        for (WishKind27 kind : WishKind27.values()) {
            ids.add(id("WISHLIGHT", kind));
            ids.add(id("WISHPRISM", kind));
        }
        settings.wishOffers.forEach((id, rule) -> {
            if (!ids.contains(id) || rule == null || rule.price < 1 || rule.price > 1_000_000 || !validLimit(rule.limit)) {
                throw new IllegalArgumentException("Wish prices must be 1-1,000,000 and limits 0-1,000,000.");
            }
        });
    }

    private static boolean validLimit(int value) {
        return value >= 0 && value <= 1_000_000;
    }

    private static LocalDate date(long now) {
        return Instant.ofEpochMilli(now).atZone(ZoneOffset.UTC).toLocalDate();
    }

    static int weekday(AutoShopSettings settings) {
        return settings.wishResetDay == 0 ? settings.weeklyResetDay : settings.wishResetDay;
    }

    private static LocalDate start(AutoShopSettings settings, long now) {
        LocalDate date = date(now);
        if (settings.wishCycle.equals("MONTHLY")) return date.withDayOfMonth(1);
        return date.with(TemporalAdjusters.previousOrSame(DayOfWeek.of(weekday(settings))));
    }

    static long nextReset(AutoShopSettings settings, long now) {
        LocalDate start = start(settings, now);
        LocalDate reset = settings.wishCycle.equals("MONTHLY") ? start.plusMonths(1) : start.plusWeeks(1);
        return reset.atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli();
    }

    static void migrate(Wallet wallet, long now) {
        if (wallet.wishPurchases != null) return;
        wallet.wishPurchases = new HashMap<>();
        if (wallet.weeklyPurchases == null || wallet.purchaseWeekStart <= 0
                || now < wallet.purchaseWeekStart || now - wallet.purchaseWeekStart >= Duration.ofDays(7).toMillis()) return;
        long day = date(now).toEpochDay();
        for (WishKind27 kind : WishKind27.values()) {
            String id = id("WISHLIGHT", kind);
            int count = wallet.weeklyPurchases.getOrDefault(id, 0);
            if (count > 0) wallet.wishPurchases.computeIfAbsent(day, key -> new HashMap<>()).put(id, count);
        }
    }

    static int remaining(Wallet wallet, Offer offer, AutoShopSettings settings, long now) {
        migrate(wallet, now);
        long firstDay = start(settings, now).toEpochDay();
        long today = date(now).toEpochDay();
        String prefix = offer.currency.equals("WISHLIGHT") ? "builtin_wl_" : "builtin_wp_";
        long bought = 0;
        long total = 0;
        for (var day : wallet.wishPurchases.entrySet()) {
            if (day.getKey() < firstDay || day.getKey() > today) continue;
            bought += day.getValue().getOrDefault(offer.id, 0);
            for (var purchase : day.getValue().entrySet()) {
                if (purchase.getKey().startsWith(prefix)) total += purchase.getValue();
            }
        }
        int budget = offer.currency.equals("WISHLIGHT") ? settings.wishlightBudget : settings.wishprismBudget;
        long offerLeft = offer.weeklyLimit == 0 ? Long.MAX_VALUE : offer.weeklyLimit - bought;
        long budgetLeft = budget == 0 ? Long.MAX_VALUE : budget - total;
        long remaining = Math.min(offerLeft, budgetLeft);
        return remaining == Long.MAX_VALUE ? -1 : (int)Math.max(0, remaining);
    }

    static void change(Wallet wallet, Offer offer, long now, int amount) {
        migrate(wallet, now);
        long day = date(now).toEpochDay();
        wallet.wishPurchases.keySet().removeIf(saved -> saved < day - 32);
        var purchases = wallet.wishPurchases.computeIfAbsent(day, key -> new HashMap<>());
        int count = purchases.getOrDefault(offer.id, 0);
        if (amount < 0 && count <= 1) {
            purchases.remove(offer.id);
            if (purchases.isEmpty()) wallet.wishPurchases.remove(day);
        } else if (count < Integer.MAX_VALUE || amount < 0) {
            purchases.put(offer.id, count + amount);
        }
    }
}
