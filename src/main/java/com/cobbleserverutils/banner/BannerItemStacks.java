package com.cobbleserverutils.banner;

import com.cobbleserverutils.ServerUtils;
import com.cobbleserverutils.Util;
import com.mojang.brigadier.StringReader;
import net.minecraft.*;

import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Base64;
import java.util.HexFormat;
import java.util.List;
import java.util.concurrent.ThreadLocalRandom;

/** Component-bearing item rewards fit the banner protocol without colliding with its delimiters. */
public final class BannerItemStacks {
    private static final String PREFIX = "cobblegacha:stack/";
    private static final String FEATURED = "cobblegacha_banner_featured";
    public static final int MAX_TEXT = 4096;

    private BannerItemStacks() {}

    public static boolean encoded(String id) {
        return id != null && id.startsWith(PREFIX);
    }

    public static boolean featured(net.minecraft.world.item.ItemStack stack) {
        var data = stack.get(net.minecraft.core.component.DataComponents.CUSTOM_DATA);
        return data != null && data.copyTag().getBoolean(FEATURED);
    }

    public static void setFeatured(net.minecraft.world.item.ItemStack stack, boolean featured) {
        var component = net.minecraft.core.component.DataComponents.CUSTOM_DATA;
        var old = stack.get(component);
        if (old == null && !featured) return;
        var data = old == null ? new net.minecraft.nbt.CompoundTag() : old.copyTag();
        if (featured) data.putBoolean(FEATURED, true);
        else data.remove(FEATURED);
        if (data.isEmpty()) stack.remove(component);
        else stack.set(component, net.minecraft.world.item.component.CustomData.of(data));
    }

    public static boolean featured(Object player, String id) {
        if (!encoded(id) || !(player instanceof net.minecraft.server.level.ServerPlayer member)) return false;
        try {
            return featured(parse(id, member.serverLevel().registryAccess()));
        } catch (Exception invalid) {
            return false;
        }
    }

    public static String fromStack(net.minecraft.world.item.ItemStack stack, net.minecraft.core.HolderLookup.Provider registries) {
        if (stack.isEmpty()) throw new IllegalArgumentException("Hold an item to copy.");
        var single = stack.copyWithCount(1);
        if (single.getComponentsPatch().isEmpty()) {
            return net.minecraft.core.registries.BuiltInRegistries.ITEM.getKey(single.getItem()).toString();
        }
        return encode('s', single.save(registries).toString());
    }

    private static String encode(char kind, String value) {
        byte[] bytes = value.getBytes(StandardCharsets.UTF_8);
        if (bytes.length > MAX_TEXT) throw new IllegalArgumentException("Item data exceeds 4096 bytes.");
        return PREFIX + kind + HexFormat.of().formatHex(bytes);
    }

    private static String payload(String id) {
        int offset = PREFIX.length() + 1;
        if (id.length() <= offset || id.length() > offset + 2 * MAX_TEXT) {
            throw new IllegalArgumentException("Invalid or oversized banner item data.");
        }
        return new String(HexFormat.of().parseHex(id.substring(offset)), StandardCharsets.UTF_8);
    }

    public static net.minecraft.world.item.ItemStack parse(String value, net.minecraft.core.HolderLookup.Provider registries) throws Exception {
        value = value.strip();
        if (encoded(value)) {
            String data = payload(value);
            if (value.charAt(PREFIX.length()) == 's') {
                return requireItem(net.minecraft.world.item.ItemStack.parse(registries, net.minecraft.nbt.TagParser.parseTag(data))
                    .orElseThrow(() -> new IllegalArgumentException("Unknown item or invalid components.")));
            }
            if (value.charAt(PREFIX.length()) != 'q') throw new IllegalArgumentException("Unknown banner item format.");
            value = data;
        }
        if (value.getBytes(StandardCharsets.UTF_8).length > MAX_TEXT) throw new IllegalArgumentException("Item data exceeds 4096 bytes.");
        int legacy = value.indexOf('{');
        int modern = value.indexOf('[');
        if (legacy >= 0 && (modern < 0 || legacy < modern)) {
            var tag = net.minecraft.nbt.TagParser.parseTag(value.substring(legacy));
            var components = new ArrayList<String>();
            for (String key : tag.getAllKeys()) {
                if (!key.matches("(?:[a-z0-9_.-]+:)?[a-z0-9_./-]+")) throw new IllegalArgumentException("Invalid component ID.");
                components.add(key + "=" + tag.get(key));
            }
            value = value.substring(0, legacy).strip() + "[" + String.join(",", components) + "]";
        }
        var reader = new StringReader(value);
        var parsed = new net.minecraft.commands.arguments.item.ItemParser(registries).parse(reader);
        reader.skipWhitespace();
        if (reader.canRead()) throw new IllegalArgumentException("Unexpected text after item components.");
        return requireItem(new net.minecraft.commands.arguments.item.ItemInput(parsed.item(), parsed.components()).createItemStack(1, true));
    }

    private static net.minecraft.world.item.ItemStack requireItem(net.minecraft.world.item.ItemStack stack) {
        if (stack.isEmpty()) throw new IllegalArgumentException("Air cannot be a reward.");
        return stack;
    }

    /** Accepts plain IDs, bracket component syntax, and the legacy-looking component compound. */
    public static List<String> splitItems(String value) {
        var items = new ArrayList<String>();
        if (value == null || value.isBlank()) return items;
        int start = 0;
        int depth = 0;
        char quote = 0;
        boolean escaped = false;
        for (int i = 0; i <= value.length(); i++) {
            if (i == value.length() || (value.charAt(i) == ',' && depth == 0 && quote == 0)) {
                String item = value.substring(start, i).strip();
                if (!item.isEmpty()) {
                    try {
                        items.add(item.indexOf('[') >= 0 || item.indexOf('{') >= 0 ? encode('q', item) : item);
                    } catch (IllegalArgumentException ex) {
                        ServerUtils.INSTANCE.getLOGGER().warn("Skipping oversized custom banner item.");
                    }
                }
                start = i + 1;
                continue;
            }
            char ch = value.charAt(i);
            if (quote != 0) {
                if (escaped) escaped = false;
                else if (ch == '\\') escaped = true;
                else if (ch == quote) quote = 0;
            } else if (ch == 34 || ch == 39) quote = ch;
            else if (ch == '[' || ch == '{') depth++;
            else if (ch == ']' || ch == '}') depth = Math.max(0, depth - 1);
        }
        return items;
    }

    public static void validateDraft(Object player, String[] fields) throws Exception {
        if (fields.length < 9 || fields[8].isBlank()) return;
        var registries = ((net.minecraft.server.level.ServerPlayer)player).serverLevel().registryAccess();
        String items = new String(Base64.getUrlDecoder().decode(fields[8]), StandardCharsets.UTF_8);
        for (String spec : items.split(";")) {
            String id = spec.split("~", 2)[0];
            if (encoded(id)) parse(id, registries);
        }
    }

    public static String grant(Object player, String id, int min, int max) {
        var recipient = (net.minecraft.server.level.ServerPlayer) player;
        net.minecraft.world.item.ItemStack stack;
        try {
            stack = parse(id, recipient.serverLevel().registryAccess());
        } catch (Exception error) {
            ServerUtils.INSTANCE.getLOGGER().warn("Skipping invalid component-bearing banner reward", error);
            return null;
        }
        if (featured(stack)) setFeatured(stack, false);
        int lower = Math.max(1, Math.min(64, min));
        int upper = Math.max(lower, Math.min(64, max));
        int amount = ThreadLocalRandom.current().nextInt(lower, upper + 1);
        int remaining = amount;
        if (com.cobbleserverutils.mode.CompanionRewards.entityId(stack) != null) {
            com.cobbleserverutils.machine.Constellations.give(recipient, stack, amount);
            remaining = 0;
        }
        while (remaining > 0) {
            int count = Math.min(remaining, stack.getMaxStackSize());
            Util.INSTANCE.giveStack(recipient, stack.copyWithCount(count));
            remaining -= count;
        }
        return amount + "x " + com.cobbleserverutils.mode.CompanionRewards.title(stack);
    }
}
