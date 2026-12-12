package com.cobbleserverutils.alpha;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.server.MinecraftServer;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.saveddata.SavedData;

final class ItemBanner extends SavedData {
    record Prize(ItemStack stack, int weight) {}

    private static final Factory<ItemBanner> FACTORY = new Factory<>(ItemBanner::new, ItemBanner::load, null);
    private final List<Prize> prizes = new ArrayList<>();
    private boolean configured;
    private int revision;

    static ItemBanner get(MinecraftServer server) {
        return server.overworld().getDataStorage().computeIfAbsent(FACTORY, "general_gacha_alpha");
    }

    boolean configured() { return configured; }
    int revision() { return revision; }
    List<Prize> prizes() { return List.copyOf(prizes); }

    boolean setup() {
        if (configured) return false;
        configured = true;
        add(new ItemStack(Items.IRON_INGOT, 4), 65);
        add(new ItemStack(Items.GOLD_INGOT, 2), 25);
        add(new ItemStack(Items.DIAMOND), 10);
        return true;
    }

    boolean add(ItemStack stack, int weight) {
        if (!configured || stack.isEmpty() || prizes.size() >= 18 || weight < 1 || weight > 10000) return false;
        prizes.add(new Prize(stack.copy(), weight));
        revision++;
        setDirty();
        return true;
    }

    boolean remove(int index) {
        if (index < 0 || index >= prizes.size()) return false;
        prizes.remove(index);
        revision++;
        setDirty();
        return true;
    }

    ItemStack roll(RandomSource random) {
        int total = prizes.stream().mapToInt(Prize::weight).sum();
        if (total == 0) return ItemStack.EMPTY;
        int result = random.nextInt(total);
        for (Prize prize : prizes) {
            result -= prize.weight();
            if (result < 0) return prize.stack().copy();
        }
        throw new IllegalStateException("Invalid item banner weights");
    }

    private static ItemBanner load(CompoundTag tag, HolderLookup.Provider registries) {
        var banner = new ItemBanner();
        banner.configured = tag.getString("mode").equals("item");
        for (Tag entry : tag.getList("prizes", Tag.TAG_COMPOUND)) {
            if (entry instanceof CompoundTag prize) {
                ItemStack.parse(registries, prize.getCompound("stack"))
                    .ifPresent(stack -> banner.add(stack, prize.getInt("weight")));
            }
        }
        banner.setDirty(false);
        return banner;
    }

    @Override
    public CompoundTag save(CompoundTag tag, HolderLookup.Provider registries) {
        if (configured) tag.putString("mode", "item");
        var list = new ListTag();
        for (Prize prize : prizes) {
            var entry = new CompoundTag();
            entry.put("stack", prize.stack().save(registries));
            entry.putInt("weight", prize.weight());
            list.add(entry);
        }
        tag.put("prizes", list);
        return tag;
    }
}
