package com.cobbleserverutils.machine.client;

import com.cobbleserverutils.banner.BannerItemStacks;
import com.cobbleserverutils.client.RewardModelPreview;
import com.cobbleserverutils.mode.CompanionRewards;
import java.util.List;
import java.util.Locale;
import java.util.function.Predicate;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;

/** Draft-only editor. The normal banner save handles publishing and permissions. */
public final class BannerCompanionScreen extends AdminScreenBase {
    @FunctionalInterface
    public interface Apply {
        void accept(String id, int min, int max);
    }

    private static final int MINT = 0xffa1e1d5, TEXT = 0xffe4ebec, MUTED = 0xffadc0cd;
    private final Apply save;
    private final Predicate<String> duplicate;
    private final List<ItemStack> available;
    private ItemStack source, preview;
    private List<ItemStack> displayedChoices = List.of();
    private CompoundTag settings;
    private EditBox search, min, max, health, size, gear;
    private final java.util.Map<CompanionRewards.Stat, EditBox> attributes = new java.util.LinkedHashMap<>();
    private String query = "", minimum, maximum, gearText = "";
    private int page;
    private EquipmentSlot slot = EquipmentSlot.HEAD;
    private enum Tab { DETAILS, EQUIPMENT, BEHAVIOR }
    private Tab tab = Tab.DETAILS;
    private boolean rotating;
    private ItemStack draggedGear = ItemStack.EMPTY;
    private float rotation;

    public static void open(ItemStack existing, int min, int max, Predicate<String> duplicate, Apply save) {
        var client = Minecraft.getInstance();
        client.setScreen(new BannerCompanionScreen(client.screen, existing, min, max, duplicate, save));
    }

    private BannerCompanionScreen(Screen parent, ItemStack existing, int min, int max, Predicate<String> duplicate, Apply save) {
        super(existing == null ? "Add companion" : "Companion reward settings", parent);
        this.save = save;
        this.duplicate = duplicate;
        this.source = existing;
        minimum = Integer.toString(min);
        maximum = Integer.toString(max);
        available = existing != null ? List.of() : BuiltInRegistries.ITEM.keySet().stream().sorted()
                .map(id -> new ItemStack(BuiltInRegistries.ITEM.get(id)))
                .filter(stack -> CompanionRewards.kind(stack) != null).toList();
        settings = existing == null ? new CompoundTag() : CompanionRewards.settings(existing);
        refreshPreview();
    }

    private void refreshPreview() {
        preview = source == null ? null : CompanionRewards.configure(source, settings);
    }

    @Override protected void layout() {
        min = max = health = size = gear = search = null;
        attributes.clear();
        button(720, 496, 92, "Cancel", this::onClose);
        if (source == null) {
            picker();
            return;
        }
        button(824, 496, 110, "Apply reward", "Keep this draft. Save the banner to publish it.", this::apply);
        if (CompanionRewards.kind(source) == CompanionRewards.Kind.RANDOM) {
            quantity(143);
            return;
        }
        button(346, 107, 164, tab == Tab.DETAILS ? "✓ Details" : "Details", "Set name, health, size and quantity.", () -> tab(Tab.DETAILS));
        button(522, 107, 164, tab == Tab.EQUIPMENT ? "✓ Equipment" : "Equipment", "Choose armor and held items.", () -> tab(Tab.EQUIPMENT));
        button(698, 107, 164, tab == Tab.BEHAVIOR ? "✓ Behavior" : "Behavior", "Set combat stats and summon behavior.", () -> tab(Tab.BEHAVIOR));
        switch (tab) {
            case EQUIPMENT -> equipmentLayout();
            case BEHAVIOR -> behaviorLayout();
            case DETAILS -> detailsLayout();
        }
    }

    private void picker() {
        search = field(34, 84, 682, query, 128, "Find a companion", "Search by character name or provider ID.");
        search.setHint(net.minecraft.network.chat.Component.literal("Search names and providers"));
        search.setResponder(value -> {
            query = value;
            page = 0;
        });
        button(730, 83, 196, "Search", () -> init());
        var matches = matches();
        displayedChoices = matches;
        for (int i = 0; i < 9 && page * 9 + i < matches.size(); i++) {
            var candidate = matches.get(page * 9 + i);
            button(72 + (i % 3) * 303, 122 + (i / 3) * 102, 244, CompanionRewards.name(candidate).getString(),
                    CompanionRewards.kind(candidate).label, () -> {
                        source = candidate;
                        refreshPreview();
                        init();
                    });
        }
        button(34, 430, 102, "Previous", () -> { if (page > 0) { page--; init(); } });
        button(824, 430, 102, "Next", () -> { if ((page + 1) * 9 < matches().size()) { page++; init(); } });
    }

    private List<ItemStack> matches() {
        String term = query.strip().toLowerCase(Locale.ROOT);
        return available.stream().filter(stack -> CompanionRewards.name(stack).getString().toLowerCase(Locale.ROOT).contains(term)
                || BuiltInRegistries.ITEM.getKey(stack.getItem()).toString().contains(term)).toList();
    }

    private void tab(Tab next) {
        if (tab == next || !captureDetails()) return;
        tab = next;
        init();
    }

    private void quantity(int y) {
        min = field(346, y, 160, minimum, 2, "Minimum quantity", "Minimum number of summon items awarded.");
        max = field(522, y, 160, maximum, 2, "Maximum quantity", "Maximum number of summon items awarded.");
        min.setResponder(value -> minimum = value);
        max.setResponder(value -> maximum = value);
    }

    private void detailsLayout() {
        button(346, 163, 171, "Design name", "Choose Minecraft colors and formatting with a live preview.", () -> {
            if (captureDetails()) minecraft.setScreen(new CompanionNameScreen(this, settings, edited -> {
                settings = edited;
                refreshPreview();
            }));
        });
        health = field(346, 227, 160, number("Health"), 8, "Maximum health", "Health points. Blank uses the provider's default.");
        size = field(522, 227, 160, number("Scale"), 8, "Scale", "0.5 to 2 times the entity's normal size. Blank uses the default.");
        toggle(346, 265, 216, "Show custom name", "ShowName");
        toggle(576, 265, 182, "Glow outline", "Glow");
        quantity(329);
        button(706, 329, 180, "Update preview", this::captureDetails);
    }

    private void behaviorLayout() {
        var entity = RewardModelPreview.entity(preview);
        if (entity != null) {
            for (var stat : CompanionRewards.STATS) {
                if (entity.getAttribute(stat.attribute()) == null) continue;
                int i = attributes.size();
                attributes.put(stat, field(346 + i % 2 * 264, 173 + i / 2 * 63, 244, number(stat.key()), 8,
                        stat.label(), "Blank uses the companion default. Range " + stat.min() + " to " + stat.max() + "."));
            }
        }
        toggle(346, 294, 244, "Silent", "Silent");
        toggle(610, 294, 244, "Prevent natural despawn", "Persistent");
        if (entity != null && CompanionRewards.ownershipAvailable(entity)) toggle(346, 334, 244, "Tame on summon", "Own");
    }

    private String number(String key) {
        return settings.contains(key, Tag.TAG_ANY_NUMERIC) ? Double.toString(settings.getDouble(key)) : "";
    }

    private void toggle(int x, int y, int width, String label, String setting) {
        button(x, y, width, label + (settings.getBoolean(setting) ? ": On" : ": Off"), () -> {
            if (!captureDetails()) return;
            if (settings.getBoolean(setting)) settings.remove(setting);
            else settings.putBoolean(setting, true);
            refreshPreview();
            init();
        });
    }

    private void equipmentLayout() {
        for (int i = 0; i < CompanionRewards.SLOTS.size(); i++) {
            var candidate = CompanionRewards.SLOTS.get(i);
            int x = 346 + (i % 3) * 180, y = 150 + (i / 3) * 33;
            button(x, y, candidate.isArmor() ? 134 : 164,
                    (candidate == slot ? "✓ " : "") + slotName(candidate), () -> {
                        slot = candidate;
                        gearText = "";
                        init();
                    });
            if (candidate.isArmor()) armorVisibility(x + 140, y, candidate);
        }
        button(346, 220, 164, "Search items", "Choose an item by name or registry ID.", () ->
                minecraft.setScreen(new CompanionEquipmentSearch(this, slotName(slot).toLowerCase(Locale.ROOT), this::setEquipment)));
        button(526, 220, 164, "Clear slot", () -> {
            settings.remove(slot.getName());
            CompanionRewards.setHiddenArmor(settings, slot, false);
            refreshPreview();
            init();
            message = slotName(slot) + " cleared.";
        });
        gear = field(346, 415, 354, gearText, BannerItemStacks.MAX_TEXT, "Advanced item ID",
                "Enter an item ID with optional Minecraft components.");
        gear.setHint(net.minecraft.network.chat.Component.literal("Advanced item ID and components"));
        gear.setResponder(value -> gearText = value);
        button(717, 414, 169, "Equip item", this::equip);
    }

    private void armorVisibility(int x, int y, EquipmentSlot armorSlot) {
        boolean hidden = CompanionRewards.hiddenArmor(settings, armorSlot);
        String label = (hidden ? "Show " : "Hide ") + slotName(armorSlot).toLowerCase(Locale.ROOT) + " armor";
        var visibility = addRenderableWidget(new Button(x, y, 24, 23, Component.literal(label), button -> {
            CompanionRewards.setHiddenArmor(settings, armorSlot, !hidden);
            refreshPreview();
            init();
            message = hidden ? "Armor is visible." : "Armor is hidden. Its stats stay active.";
        }, narration -> narration.get()) {
            @Override public void renderWidget(GuiGraphics graphics, int mx, int my, float delta) {
                MachineTheme.button(graphics, x, y, 24, 23, "", active, isHoveredOrFocused());
                int color = !active ? 0xff647886 : hidden ? 0xffe8b9a5 : MINT;
                int left = x + 5, top = y + 7;
                graphics.fill(left + 3, top, left + 11, top + 1, color);
                graphics.fill(left + 3, top + 8, left + 11, top + 9, color);
                graphics.fill(left + 1, top + 2, left + 3, top + 7, color);
                graphics.fill(left + 11, top + 2, left + 13, top + 7, color);
                graphics.fill(left + 6, top + 3, left + 8, top + 6, color);
                if (hidden) for (int i = 0; i < 12; i++) {
                    graphics.fill(left + i, top + 9 - i, left + i + 2, top + 10 - i, color);
                }
            }
        });
        visibility.active = settings.contains(armorSlot.getName(), Tag.TAG_COMPOUND);
        help.add(visibility, label, "Change how this armor looks on the companion. Equipped armor keeps its stats.");
    }

    private static String slotName(EquipmentSlot slot) {
        return switch (slot) {
            case HEAD -> "Head";
            case CHEST -> "Chest";
            case LEGS -> "Legs";
            case FEET -> "Feet";
            case MAINHAND -> "Main hand";
            case OFFHAND -> "Off hand";
            default -> slot.getName();
        };
    }

    private void equip() {
        try {
            setEquipment(BannerItemStacks.parse(gearText, minecraft.level.registryAccess()));
        } catch (Exception invalid) {
            message = "Enter a valid equipment item and components.";
        }
    }

    private void setEquipment(ItemStack stack) {
        settings.put(slot.getName(), stack.copyWithCount(1).save(minecraft.level.registryAccess()));
        refreshPreview();
        init();
        message = stack.getHoverName().getString() + " equipped in " + slotName(slot).toLowerCase(Locale.ROOT) + ".";
    }

    private boolean captureDetails() {
        try {
            var next = settings.copy();
            if (health != null) {
                decimal(next, "Health", health.getValue(), 1, 1024);
                decimal(next, "Scale", size.getValue(), .5, 2);
            }
            for (var field : attributes.entrySet()) {
                var stat = field.getKey();
                decimal(next, stat.key(), field.getValue().getValue(), stat.min(), stat.max());
            }
            settings = next;
            refreshPreview();
            message = "";
            return true;
        } catch (IllegalArgumentException invalid) {
            message = invalid.getMessage();
            return false;
        }
    }

    private static void decimal(CompoundTag tag, String key, String value, double min, double max) {
        if (value.isBlank()) { tag.remove(key); return; }
        try {
            var parsed = Double.parseDouble(value.strip());
            if (!Double.isFinite(parsed) || parsed < min || parsed > max) throw new NumberFormatException();
            tag.putDouble(key, parsed);
        } catch (NumberFormatException invalid) {
            throw new IllegalArgumentException(key + " must be between " + min + " and " + max + ".");
        }
    }

    private void apply() {
        if (!captureDetails()) return;
        try {
            int low = Integer.parseInt(minimum), high = Integer.parseInt(maximum);
            if (low < 1 || high < low || high > 64) {
                message = "Use quantities from 1 to 64, with the minimum no higher than the maximum.";
                return;
            }
            var id = BannerItemStacks.fromStack(preview, minecraft.level.registryAccess());
            if (duplicate.test(id)) { message = "This reward is already on the banner."; return; }
            save.accept(id, low, high);
            onClose();
        } catch (NumberFormatException invalid) {
            message = "Enter whole numbers for both quantities.";
        } catch (IllegalArgumentException invalid) {
            message = invalid.getMessage();
        }
    }

    @Override protected void draw(GuiGraphics graphics) {
        if (source == null) {
            var matches = displayedChoices;
            for (int i = 0; i < 9 && page * 9 + i < matches.size(); i++) {
                var candidate = matches.get(page * 9 + i);
                int x = 34 + (i % 3) * 303, y = 116 + (i / 3) * 102;
                card(graphics, x, y, 290, 92, "");
                RewardModelPreview.draw(graphics, candidate, x + 40, y + 32, 210, 57, null);
            }
            text(graphics, matches.isEmpty() ? "No matching companions" : "Page " + (page + 1) + " of " + ((matches.size() + 8) / 9),
                    407, 437, MUTED, 150);
            return;
        }
        var kind = CompanionRewards.kind(source);
        card(graphics, 30, 82, 282, 358, CompanionRewards.name(source).getString());
        text(graphics, kind.label, 44, 110, MINT, 254);
        RewardModelPreview.draw(graphics, preview, 53, 129, 236, 252, rotation);
        if (kind != CompanionRewards.Kind.RANDOM) {
            text(graphics, "Drag to rotate", 44, 390, MUTED, 244);
            int left = 45;
            for (var worn : CompanionRewards.SLOTS) {
                graphics.fill(left, 410, left + 19, 429, 0xff1e3343);
                graphics.renderItem(CompanionRewards.equipment(settings, worn, minecraft.level.registryAccess()), left + 1, 411);
                left += 24;
            }
        }
        text(graphics, source.getHoverName().getString(), 346, 85, MINT, 548);
        if (kind == CompanionRewards.Kind.RANDOM) {
            text(graphics, "The summoning book chooses the companion in its own menu.", 346, 112, MUTED, 548);
            quantityLabels(graphics, 128);
        } else if (tab == Tab.EQUIPMENT) {
            text(graphics, "Drag from your inventory onto an equipment slot", 346, 260, TEXT, 550);
            drawInventory(graphics);
            var equipped = CompanionRewards.equipment(settings, slot, minecraft.level.registryAccess());
            if (!equipped.isEmpty()) {
                graphics.renderItem(equipped, 672, 296);
                text(graphics, equipped.getHoverName().getString(), 696, 300, MINT, 210);
            }
        } else if (tab == Tab.BEHAVIOR) {
            int i = 0;
            for (var stat : attributes.keySet()) {
                text(graphics, stat.label(), 346 + i % 2 * 264, 157 + i / 2 * 63, TEXT, 244);
                i++;
            }
            if (kind == CompanionRewards.Kind.TOKEN) text(graphics, "The token bonds the companion to the player who uses it.", 346, 346, MUTED, 550);
        } else {
            text(graphics, "Custom name", 346, 148, TEXT, 540);
            if (!settings.getString("Name").isBlank()) graphics.drawString(font, CompanionRewards.customName(settings), 530, 170, TEXT, false);
            text(graphics, "Maximum health", 346, 211, TEXT, 160);
            text(graphics, "Scale", 522, 211, TEXT, 160);
            quantityLabels(graphics, 313);
        }
    }

    private ItemStack inventoryStack(int cell) {
        if (cell == 36) return minecraft.player.getOffhandItem();
        return minecraft.player.getInventory().getItem(cell < 27 ? cell + 9 : cell - 27);
    }

    private void drawInventory(GuiGraphics graphics) {
        for (int cell = 0; cell <= 36; cell++) {
            int x = cell == 36 ? 636 : 346 + cell % 9 * 28;
            int y = cell == 36 ? 368 : 284 + cell / 9 * 28;
            graphics.fill(x, y, x + 25, y + 25, 0xff1e3343);
            var stack = inventoryStack(cell);
            graphics.renderItem(stack, x + 4, y + 4);
        }
        text(graphics, "Off hand", 668, 375, MUTED, 120);
    }

    @Override public void render(GuiGraphics graphics, int mx, int my, float delta) {
        super.render(graphics, mx, my, delta);
        if (draggedGear.isEmpty()) return;
        graphics.pose().pushPose();
        try {
            graphics.pose().translate(mx, my, 300);
            graphics.renderItem(draggedGear, -8, -8);
            graphics.flush();
        } finally {
            graphics.pose().popPose();
        }
    }

    private void quantityLabels(GuiGraphics graphics, int y) {
        text(graphics, "Minimum quantity", 346, y, TEXT, 160);
        text(graphics, "Maximum quantity", 522, y, TEXT, 160);
    }

    @Override public boolean mouseClicked(double x, double y, int button) {
        if (button == 0 && tab == Tab.EQUIPMENT) {
            double localX = x / scale, localY = y / scale;
            int cell = -1;
            if (localX >= 346 && localX < 598 && localY >= 284 && localY < 396) {
                cell = (int)((localX - 346) / 28) + 9 * (int)((localY - 284) / 28);
            } else if (localX >= 636 && localX < 661 && localY >= 368 && localY < 393) cell = 36;
            if (cell >= 0 && !inventoryStack(cell).isEmpty()) {
                draggedGear = inventoryStack(cell).copyWithCount(1);
                return true;
            }
        }
        if (button == 0 && preview != null && x / scale >= 53 && x / scale < 289 && y / scale >= 129 && y / scale < 381) {
            rotating = true;
            return true;
        }
        return super.mouseClicked(x, y, button);
    }

    @Override public boolean mouseDragged(double x, double y, int button, double dx, double dy) {
        if (button == 0 && !draggedGear.isEmpty()) return true;
        if (!rotating || button != 0) return super.mouseDragged(x, y, button, dx, dy);
        rotation = (rotation + (float)(dx / scale)) % 360;
        return true;
    }

    @Override public boolean mouseReleased(double x, double y, int button) {
        if (button == 0 && !draggedGear.isEmpty()) {
            double localX = x / scale, localY = y / scale;
            var stack = draggedGear;
            draggedGear = ItemStack.EMPTY;
            for (int i = 0; i < CompanionRewards.SLOTS.size(); i++) {
                int left = 346 + i % 3 * 180, top = 150 + i / 3 * 33;
                var target = CompanionRewards.SLOTS.get(i);
                if (localX >= left && localX < left + (target.isArmor() ? 134 : 164) && localY >= top && localY < top + 23) {
                    slot = target;
                    setEquipment(stack);
                    break;
                }
            }
            return true;
        }
        if (!rotating || button != 0) return super.mouseReleased(x, y, button);
        rotating = false;
        return true;
    }
}
