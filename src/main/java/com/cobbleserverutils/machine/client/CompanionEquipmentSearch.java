package com.cobbleserverutils.machine.client;

import java.util.List;
import java.util.Locale;
import java.util.function.Consumer;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;

final class CompanionEquipmentSearch extends AdminScreenBase {
    private record Entry(ResourceLocation id, String name) {}
    private final Consumer<ItemStack> choose;
    private final List<Entry> catalog;
    private List<Entry> results;
    private String query = "";
    private int page;
    private EditBox search;

    CompanionEquipmentSearch(Screen parent, String slot, Consumer<ItemStack> choose) {
        super("Find equipment for " + slot, parent);
        this.choose = choose;
        catalog = BuiltInRegistries.ITEM.keySet().stream().sorted()
                .filter(id -> !BuiltInRegistries.ITEM.get(id).getDefaultInstance().isEmpty())
                .map(id -> new Entry(id, BuiltInRegistries.ITEM.get(id).getDefaultInstance().getHoverName().getString())).toList();
        results = catalog;
    }

    @Override protected void layout() {
        search = field(39, 89, 739, query, 112, "Search items", "Search by Minecraft item name or registry ID.");
        search.setHint(net.minecraft.network.chat.Component.literal("Item name or ID"));
        search.setResponder(value -> query = value);
        button(796, 88, 124, "Search", this::runSearch);
        for (int i = 0; i < 18 && page * 18 + i < results.size(); i++) {
            var entry = results.get(page * 18 + i);
            button(68 + (i % 3) * 294, 128 + (i / 3) * 45, 264, entry.name(), entry.id().toString(), () -> {
                choose.accept(new ItemStack(BuiltInRegistries.ITEM.get(entry.id())));
                onClose();
            });
        }
        button(39, 421, 118, "Previous", () -> { if (page > 0) { page--; init(); } });
        button(802, 421, 118, "Next", () -> { if ((page + 1) * 18 < results.size()) { page++; init(); } });
        button(802, 496, 118, "Cancel", this::onClose);
    }

    @Override public boolean keyPressed(int key, int scan, int mods) {
        if ((key == 257 || key == 335) && search.isFocused()) { runSearch(); return true; }
        return super.keyPressed(key, scan, mods);
    }

    private void runSearch() {
        String term = query.strip().toLowerCase(Locale.ROOT);
        results = catalog.stream().filter(entry -> entry.id().toString().contains(term)
                || entry.name().toLowerCase(Locale.ROOT).contains(term)).toList();
        page = 0;
        init();
    }

    @Override protected void draw(GuiGraphics graphics) {
        for (int i = 0; i < 18 && page * 18 + i < results.size(); i++) {
            var entry = results.get(page * 18 + i);
            graphics.renderItem(new ItemStack(BuiltInRegistries.ITEM.get(entry.id())), 42 + (i % 3) * 294, 132 + (i / 3) * 45);
        }
        String progress = results.isEmpty() ? "No matching items" : "Page " + (page + 1) + " of " + ((results.size() + 17) / 18);
        graphics.drawCenteredString(font, progress, 480, 428, 0xffadc0cd);
    }
}
