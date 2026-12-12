package com.cobbleserverutils.economy;

import com.cobbleserverutils.banner.BannerAdminMutationHooks;
import com.cobbleserverutils.banner.BannerTestRuntime;
import java.util.List;

final class AdminBanners {
    record Request(String action, String id, Boolean expectedActive) {}
    record Banner(String id, String name, boolean permanent, boolean active, String remaining) {}

    static List<Banner> run(Request request) {
        if (request == null || request.action() == null) throw new IllegalArgumentException("Missing banner action");
        if (!request.action().equals("LIST")) {
            if (!List.of("START", "STOP").contains(request.action()) || request.id() == null
                    || !request.id().matches("[a-z0-9_-]{1,64}") || request.expectedActive() == null) {
                throw new IllegalArgumentException("Invalid banner action");
            }
            var banner = BannerTestRuntime.byId(request.id());
            if (banner == null || banner.permanent) throw new IllegalArgumentException("Select a limited banner");
            boolean active = BannerTestRuntime.isActive(banner);
            if (active != request.expectedActive()) throw new IllegalArgumentException("Banner changed. Refresh before editing it.");
            boolean changed = switch (request.action()) {
                case "START" -> !active && BannerTestRuntime.startBannerDefault(banner.id);
                case "STOP" -> active && BannerAdminMutationHooks.stop(banner.id);
                default -> false;
            };
            if (!changed) throw new IllegalArgumentException("Banner state could not be changed. Check the active slots.");
            System.getLogger("CobbleGacha/Admin").log(System.Logger.Level.INFO,
                "Web admin " + request.action() + " banner " + banner.id);
        }
        return BannerTestRuntime.allBanners().stream().map(banner -> {
            boolean active = BannerTestRuntime.isActive(banner);
            String remaining = active && !banner.permanent
                ? BannerTestRuntime.formatDuration(BannerTestRuntime.remainingMs(banner)) : "";
            return new Banner(banner.id, banner.name, banner.permanent, active, remaining);
        }).toList();
    }
}
