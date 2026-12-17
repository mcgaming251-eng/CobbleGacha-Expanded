package com.cobbleserverutils.machine.client;

import com.cobbleserverutils.client.NeonSkin;
import com.cobbleserverutils.banner.BannerItemStacks;
import com.cobbleserverutils.client.RewardModelPreview;
import com.cobbleserverutils.client.WishFrames;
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
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

/** Draft-only editor. The normal banner save handles publishing and permissions. */
public final class BannerCompanionScreen extends AdminScreenBase {
    @FunctionalInterface
    public interface Apply {
        void accept(String id, int min, int max);
    }

    private static final int MINT = NeonSkin.Tone.MINT.color, TEXT = NeonSkin.BODY, MUTED = NeonSkin.LABEL;
    private static final int VIO = NeonSkin.Tone.VIOLET.color, GOLD = NeonSkin.Tone.GOLD.color, SILVER = 0xffc9d4dc, PANEL = 0xf0142739, WELL = 0xf0081016,
            SELECTED = 0xf02a2346, STAGE_BODY = 0xef101d2a, CORAL = NeonSkin.Tone.RED.color, CYAN = NeonSkin.Tone.ICE.color, GOLDEN = GOLD;
    private static final int MODEL_X = 49, MODEL_Y = 128, MODEL_W = 236, MODEL_H = 256;
    /** Content panel to the right of the preview, its inner left edge and width, and the right-hand column. */
    private static final int CX = 330, CY = 122, CW = 604, CH = 336, X = 350, WD = 564, RX = 616, RW = 298;
    private static final ResourceLocation SWITCH_ON = ResourceLocation.fromNamespaceAndPath("cobbleserverutils", "textures/gui/switch/quick_switch_on.png"),
            SWITCH_OFF = ResourceLocation.fromNamespaceAndPath("cobbleserverutils", "textures/gui/switch/quick_switch_off.png");
    private int cellStep = 28;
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
    private enum Tab { DETAILS, EQUIPMENT, BEHAVIOR, WARDROBE }
    /** One Armourer's Workshop wardrobe cell: AW slot id, index in that slot, and its place on screen. */
    private record Cell(String slot, int index, int x, int y) {}
    private static final List<Cell> WARDROBE = wardrobeCells();
    private static final String[] ROW_LABELS = {"Head", "Chest", "Legs", "Feet", "Wings", "Outfit", "Weapons", "Off hand", "Tools", "Backpack"};
    private int invX = 346, invY = 284, offX = 636, offY = 368, mouseX, mouseY;
    private Cell draggedFrom;
    private Tab tab = Tab.DETAILS;
    private boolean rotating, moving;
    private ItemStack draggedGear = ItemStack.EMPTY;
    /** The preview turned to the right and its front downward, its zoom, and how far it was moved while zoomed in. */
    private final float[] turn = new float[2];
    private float zoom = 1, panX, pan;

    private static List<Cell> wardrobeCells() {
        var cells = new java.util.ArrayList<Cell>();
        String[][] rows = {{"head"}, {"chest"}, {"legs"}, {"feet"}, {"wings"}, {"outfit"},
            {"sword", "shield", "bow", "trident"}, {CompanionRewards.OFF_HAND_SKIN}, {"pickaxe", "axe", "shovel", "hoe"}, {"backpack"}};
        for (int row = 0; row < rows.length; row++) {
            int y = 144 + row * 28;
            if (rows[row].length == 1 && row < 6) {
                for (int i = 0; i < 3; i++) cells.add(new Cell(rows[row][0], i, 432 + i * 30, y));
            } else {
                for (int i = 0; i < rows[row].length; i++) cells.add(new Cell(rows[row][i], 0, 432 + i * 30, y));
            }
        }
        return List.copyOf(cells);
    }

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

    @Override protected String subtitle() {
        return source == null ? super.subtitle() : "Edit how this companion is summoned. Hover over any setting for help.";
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
        invX = 346; invY = 284; offX = 636; offY = 368; cellStep = 28;
        if (CompanionRewards.kind(source) == CompanionRewards.Kind.RANDOM) {
            quantity(X, 176);
            return;
        }
        tabButton(0, Tab.DETAILS, "DETAILS", "Name, size, quantity", new ItemStack(Items.NAME_TAG), "Set name, health, size and quantity.");
        tabButton(1, Tab.EQUIPMENT, "EQUIPMENT", "Armor and held items", new ItemStack(Items.NETHERITE_CHESTPLATE), "Choose armor and held items.");
        tabButton(2, Tab.BEHAVIOR, "BEHAVIOR", "Combat and summoning", new ItemStack(Items.IRON_SWORD), "Set combat stats and summon behavior.");
        switch (tab) {
            case WARDROBE -> wardrobeLayout();
            case EQUIPMENT -> equipmentLayout();
            case BEHAVIOR -> behaviorLayout();
            case DETAILS -> detailsLayout();
        }
    }

    // ---------------------------------------------------------------- drawing helpers
    @FunctionalInterface private interface Painter { void paint(GuiGraphics g, int x, int y, int w, int h, boolean hover); }

    /** A clickable area drawn by the given painter. Painters may draw outside their own bounds. */
    private Button widget(int x, int y, int width, int height, String label, String hint, Runnable task, Painter painter) {
        var widget = addRenderableWidget(new Button(x, y, width, height, Component.literal(label), b -> { if (!waiting) task.run(); }, s -> s.get()) {
            @Override protected void renderWidget(GuiGraphics g, int mx, int my, float dt) {
                painter.paint(g, getX(), getY(), getWidth(), getHeight(), isHoveredOrFocused());
            }
        });
        help.add(widget, label, hint);
        return widget;
    }

    private static void box(GuiGraphics g, WishFrames.Family family, int x, int y, int w, int h, int body, int accent, float glow) {
        // Sunken squares are fields, big stages are panels, and everything else is a row that lights up.
        if (body == WELL) NeonSkin.well(g, x, y, w, h, "idle");
        else if (family == WishFrames.Family.STAGE) NeonSkin.panel(g, x, y, w, h);
        else if (family == WishFrames.Family.CARD || h <= 40) NeonSkin.row(g, x, y, w, h, toneOf(accent), glow > .54f);
        else NeonSkin.card(g, x, y, w, h, toneOf(accent));
    }

    private static NeonSkin.Tone toneOf(int color) {
        for (var tone : NeonSkin.Tone.values()) if (tone.color == color) return tone;
        return NeonSkin.Tone.ICE;
    }

    private void heading(GuiGraphics g, String label, int x, int y, int width) {
        String shown = com.cobbleserverutils.client.ScheduleSkin.display(label);
        NeonSkin.heading(g, shown, x, y - 2);
        int lineX = x + 8 + NeonSkin.headingWidth(shown);
        NeonSkin.rule(g, lineX, y + 2, x + width - lineX);
    }

    private static void item(GuiGraphics g, ItemStack stack, int x, int y, int size) {
        if (stack == null || stack.isEmpty()) return;
        g.pose().pushPose();
        g.pose().translate(x, y, 0);
        g.pose().scale(size / 16f, size / 16f, 1);
        g.renderItem(stack, 0, 0);
        g.pose().popPose();
        g.flush();
    }

    private static void well(GuiGraphics g, int x, int y, int size, int accent, ItemStack stack) {
        box(g, WishFrames.Family.COMPACT, x, y, size, size, WELL, accent, .6f);
        int icon = size >= 34 ? 20 : 16;
        item(g, stack, x + (size - icon) / 2, y + (size - icon) / 2, icon);
    }

    private static void switchIcon(GuiGraphics g, int x, int y, boolean on) {
        g.flush();
        com.mojang.blaze3d.systems.RenderSystem.enableBlend();
        g.blit(on ? SWITCH_ON : SWITCH_OFF, x, y, 30, 18, 1f, 7f, 30, 18, 32, 32);
        g.flush();
    }

    private void chip(GuiGraphics g, String label, int x, int y, int color, boolean filled) {
        int width = font.width(label) + 14;
        NeonSkin.row(g, x, y, width, 15, toneOf(color), filled);
        g.drawString(font, label, x + 7, y + 4, color, false);
    }

    private void scaledText(GuiGraphics g, Component value, int x, int y, float k, int color) {
        g.pose().pushPose();
        g.pose().translate(x, y, 0);
        g.pose().scale(k, k, 1);
        g.drawString(font, value, 0, 0, color, true);
        g.pose().popPose();
    }

    private void tabButton(int index, Tab target, String label, String sub, ItemStack icon, String hint) {
        boolean on = tab == target || target == Tab.EQUIPMENT && tab == Tab.WARDROBE;
        widget(CX + index * 206, 74, 198, 40, label, hint, () -> tab(target), (g, x, y, w, h, hover) -> {
            box(g, WishFrames.Family.CARD, x, y, w, h, on ? SELECTED : 0xf0101d2a, on ? VIO : SILVER, on ? 1f : hover ? .7f : .35f);
            well(g, x + 8, y + 7, 26, on ? VIO : SILVER, icon);
            g.drawString(font, label, x + 42, y + 9, on || hover ? TEXT : MUTED, false);
            g.drawString(font, font.plainSubstrByWidth(sub, w - 50), x + 42, y + 22, NeonSkin.OFF, false);
        });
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

    /** Minimum and maximum quantity steppers. Labels are drawn in {@link #quantityCard}. */
    private void quantity(int x, int y) {
        button(x + 12, y, 22, "-", "Lower the minimum quantity.", () -> stepQuantity(true, -1));
        min = field(x + 38, y + 1, 56, minimum, 2, "Minimum quantity", "Minimum number of summon items awarded.");
        button(x + 98, y, 22, "+", "Raise the minimum quantity.", () -> stepQuantity(true, 1));
        button(x + 162, y, 22, "-", "Lower the maximum quantity.", () -> stepQuantity(false, -1));
        max = field(x + 188, y + 1, 56, maximum, 2, "Maximum quantity", "Maximum number of summon items awarded.");
        button(x + 248, y, 22, "+", "Raise the maximum quantity.", () -> stepQuantity(false, 1));
        min.setResponder(value -> minimum = value);
        max.setResponder(value -> maximum = value);
    }

    private void stepQuantity(boolean lower, int delta) {
        int low = parse(minimum, 1), high = parse(maximum, low);
        if (lower) { low = Math.clamp(low + delta, 1, 64); high = Math.max(high, low); }
        else { high = Math.clamp(high + delta, 1, 64); low = Math.min(low, high); }
        minimum = Integer.toString(low);
        maximum = Integer.toString(high);
        if (min != null) min.setValue(minimum);
        if (max != null) max.setValue(maximum);
    }

    private static int parse(String value, int fallback) {
        try { return Integer.parseInt(value.strip()); } catch (NumberFormatException invalid) { return fallback; }
    }

    private void detailsLayout() {
        button(X + WD - 130, 161, 120, "Design name", "Choose Minecraft colors and formatting with a live preview.", () -> {
            if (captureDetails()) minecraft.setScreen(new CompanionNameScreen(this, settings, edited -> {
                settings = edited;
                refreshPreview();
            }));
        });
        toggle(X, 204, 277, "Show name above head", "Visible to every player", "ShowName", new ItemStack(Items.NAME_TAG), MINT);
        toggle(X + 287, 204, 277, "Glow outline", "Seen through walls", "Glow", new ItemStack(Items.GLOWSTONE_DUST), VIO);
        health = field(X + 10, 290, 257, number("Health"), 8, "Maximum health", "Health points. Blank uses the provider's default.");
        health.setHint(Component.literal("Default"));
        size = field(X + 297, 290, 257, number("Scale"), 8, "Scale", "0.5 to 2 times the entity's normal size. Blank uses the default.");
        size.setHint(Component.literal("1.0"));
        health.setResponder(value -> livePreview());
        size.setResponder(value -> livePreview());
        quantity(X, 360);
    }

    /** Applies typed values to the preview as they change; invalid values only show a message. */
    private void livePreview() {
        if (health == null || size == null) return;
        captureDetails();
    }

    private void behaviorLayout() {
        var entity = RewardModelPreview.entity(preview);
        if (entity != null) {
            for (var stat : CompanionRewards.STATS) {
                if (entity.getAttribute(stat.attribute()) == null) continue;
                int i = attributes.size();
                var input = field(X + i % 2 * 287 + 277 - 82, 158 + i / 2 * 70, 72, number(stat.key()), 8,
                        stat.label(), "Blank uses the companion default. Range " + trim(stat.min()) + " to " + trim(stat.max()) + ".");
                input.setHint(Component.literal("Default"));
                attributes.put(stat, input);
            }
        }
        toggle(X, 312, 277, "Silent", "Makes no ambient sounds", "Silent", new ItemStack(Items.BELL), MINT);
        toggle(X + 287, 312, 277, "Prevent natural despawn", "Stays when chunks unload", "Persistent", new ItemStack(Items.ENDER_PEARL), MINT);
        if (entity != null && CompanionRewards.ownershipAvailable(entity))
            toggle(X, 356, 277, "Tame on summon", "Owned by the summoner", "Own", new ItemStack(Items.LEAD), VIO);
    }

    private static String trim(double value) {
        return value == Math.rint(value) ? Long.toString((long) value) : Double.toString(value);
    }

    private String number(String key) {
        return settings.contains(key, Tag.TAG_ANY_NUMERIC) ? Double.toString(settings.getDouble(key)) : "";
    }

    /** A setting card with an icon, a description and GPT's Quick Switch; clicking anywhere on it flips the setting. */
    private void toggle(int x, int y, int width, String label, String description, String setting, ItemStack icon, int accent) {
        boolean on = setting.equals("Own") ? CompanionRewards.owned(source, settings) : settings.getBoolean(setting);
        widget(x, y, width, 38, label, description + ". Currently " + (on ? "on" : "off") + ".", () -> {
            if (!captureDetails()) return;
            // A totem belongs to the summoner unless it says no, so there the plain setting is on.
            if (setting.equals("Own") && CompanionRewards.owned(source, new CompoundTag())) {
                if (on) settings.putBoolean(setting, false);
                else settings.remove(setting);
            } else if (on) settings.remove(setting);
            else settings.putBoolean(setting, true);
            refreshPreview();
            init();
        }, (g, bx, by, bw, bh, hover) -> {
            box(g, WishFrames.Family.COMPACT, bx, by, bw, bh, PANEL, on ? accent : SILVER, on ? .75f : hover ? .55f : .3f);
            well(g, bx + 6, by + 6, 26, accent, icon);
            g.drawString(font, font.plainSubstrByWidth(label, bw - 86), bx + 40, by + 8, TEXT, false);
            g.drawString(font, font.plainSubstrByWidth(description, bw - 86), bx + 40, by + 21, MUTED, false);
            switchIcon(g, bx + bw - 38, by + 10, on);
        });
    }

    private void equipmentLayout() {
        invX = X; invY = 366; cellStep = 23; offX = X + 9 * 23 + 16; offY = 366;
        var registries = minecraft.level.registryAccess();
        for (int i = 0; i < CompanionRewards.SLOTS.size(); i++) {
            var candidate = CompanionRewards.SLOTS.get(i);
            int y = 150 + i * 34;
            // The row button stops short of the visibility chip so the chip keeps its own clicks.
            widget(X, y, candidate.isArmor() ? 180 : 250, 30, slotName(candidate), "Select this slot. Drop an item here to equip it.", () -> {
                slot = candidate;
                gearText = "";
                init();
            }, (g, bx, by, bw, bh, hover) -> {
                boolean selected = candidate == slot;
                var worn = CompanionRewards.equipment(settings, candidate, registries);
                box(g, WishFrames.Family.COMPACT, bx, by, 250, bh, selected ? SELECTED : PANEL, selected ? VIO : SILVER, selected ? 1f : hover ? .6f : .35f);
                NeonSkin.well(g, bx + 4, by + 4, 22, 22, "idle");
                item(g, worn, bx + 7, by + 7, 16);
                g.drawString(font, slotName(candidate), bx + 32, by + 5, MUTED, false);
                g.drawString(font, font.plainSubstrByWidth(worn.isEmpty() ? "Empty" : worn.getHoverName().getString(), candidate.isArmor() ? 150 : 210),
                        bx + 32, by + 16, worn.isEmpty() ? NeonSkin.OFF : TEXT, false);
            });
            if (candidate.isArmor()) armorVisibility(X + 186, y + 7, candidate);
        }
        button(RX, 218, 144, "Search items", "Choose an item by name or registry ID.", () ->
                minecraft.setScreen(new CompanionEquipmentSearch(this, slotName(slot).toLowerCase(Locale.ROOT), this::setEquipment)));
        button(RX + 154, 218, 144, "Clear slot", () -> {
            settings.remove(slot.getName());
            CompanionRewards.setHiddenArmor(settings, slot, false);
            refreshPreview();
            init();
            message = slotName(slot) + " cleared.";
        });
        gear = field(RX, 249, 220, gearText, BannerItemStacks.MAX_TEXT, "Advanced item ID",
                "Enter an item ID with optional Minecraft components.");
        gear.setHint(net.minecraft.network.chat.Component.literal("Advanced item ID and components"));
        gear.setResponder(value -> gearText = value);
        button(RX + 226, 248, 72, "Equip", "Equip the item typed in the advanced field.", this::equip);
        if (CompanionRewards.armourersLoaded()) wardrobeButton(RX, 282, RW);
    }

    /** The Armourer's Workshop wardrobe card: AW's logo, how many skins are worn, and an Open link. */
    private void wardrobeButton(int x, int y, int width) {
        widget(x, y, width, 32, "Wardrobe", "Dress this companion in Armourer's Workshop skins. Spawned companions keep them.", () -> tab(Tab.WARDROBE),
                (g, bx, by, bw, bh, hover) -> {
                    box(g, WishFrames.Family.COMPACT, bx, by, bw, bh, PANEL, GOLD, hover ? .9f : .5f);
                    var logo = ArmourersLogo.texture();
                    if (logo != null) {
                        com.mojang.blaze3d.systems.RenderSystem.enableBlend();
                        g.blit(logo, bx + 8, by + 8, 16, 16, 0f, 0f, 256, 256, 256, 256);
                    }
                    int worn = CompanionRewards.awSkins(settings, minecraft.level.registryAccess()).size();
                    g.drawString(font, "Wardrobe", bx + 32, by + 6, TEXT, false);
                    g.drawString(font, worn == 0 ? "No Armourer's Workshop skins" : worn + (worn == 1 ? " Armourer's Workshop skin" : " Armourer's Workshop skins"), bx + 32, by + 18, MUTED, false);
                    String open = "Open  >";
                    g.drawString(font, open, bx + bw - 10 - font.width(open), by + 12, hover ? 0xffffffff : GOLD, false);
                });
    }

    private void wardrobeLayout() {
        invX = 612; invY = 172; offX = 612; offY = 290; cellStep = 28;
        button(612, 382, 150, "Back to equipment", "Return to armor and held items.", () -> tab(Tab.EQUIPMENT));
        button(772, 382, 150, "Clear all skins", "Remove every Armourer's Workshop skin from this companion.", () -> {
            CompanionRewards.clearAwSkins(settings);
            refreshPreview();
            init();
            message = "Wardrobe cleared.";
        });
    }

    private Cell cellAt(double x, double y) {
        for (var cell : WARDROBE) if (x >= cell.x && x < cell.x + 25 && y >= cell.y && y < cell.y + 25) return cell;
        return null;
    }

    private void drawWardrobe(GuiGraphics graphics) {
        var registries = minecraft.level.registryAccess();
        var logo = ArmourersLogo.texture();
        int titleX = 346;
        if (logo != null) {
            com.mojang.blaze3d.systems.RenderSystem.enableBlend();
            graphics.blit(logo, 346, 130, 14, 14, 0f, 0f, 256, 256, 256, 256);
            titleX = 366;
        }
        for (int row = 0; row < ROW_LABELS.length; row++) text(graphics, ROW_LABELS[row], 346, 152 + row * 28, MUTED, 80);
        Cell hovered = cellAt(mouseX, mouseY);
        for (var cell : WARDROBE) {
            var stack = CompanionRewards.awSkin(settings, cell.slot, cell.index, registries);
            boolean hover = cell.equals(hovered);
            NeonSkin.well(graphics, cell.x, cell.y, 25, 25, hover || !stack.isEmpty() ? "focus" : "idle");
            if (stack.isEmpty()) {
                graphics.setColor(1, 1, 1, .32f);
                com.mojang.blaze3d.systems.RenderSystem.enableBlend();
                String icon = cell.slot.equals(CompanionRewards.OFF_HAND_SKIN) ? "shield" : cell.slot;
                graphics.blit(ResourceLocation.fromNamespaceAndPath("armourers_workshop", "textures/item/slot/" + icon + ".png"),
                        cell.x + 4, cell.y + 4, 0f, 0f, 16, 16, 16, 16);
                graphics.setColor(1, 1, 1, 1);
            } else {
                graphics.renderItem(stack, cell.x + 4, cell.y + 4);
            }
        }
        text(graphics, "Armourer's Workshop wardrobe", titleX, 133, MINT, 520);
        text(graphics, "Drag skins from your inventory onto a slot.", 612, 148, TEXT, 320);
        text(graphics, "Right-click a slot to empty it.", 612, 160, MUTED, 320);
        drawInventory(graphics);
        String detail = "Skins show on the preview and on summoned companions.";
        int color = MUTED;
        if (hovered != null) {
            var stack = CompanionRewards.awSkin(settings, hovered.slot, hovered.index, registries);
            detail = !stack.isEmpty() ? stack.getHoverName().getString() : hovered.slot.equals(CompanionRewards.OFF_HAND_SKIN)
                    ? "Off hand: any weapon or shield skin. Empty shows only the main weapon." : "Empty " + hovered.slot + " slot";
            color = stack.isEmpty() ? MUTED : MINT;
        }
        text(graphics, detail, 612, 330, color, 320);
        int worn = CompanionRewards.awSkins(settings, registries).size();
        text(graphics, worn + (worn == 1 ? " skin equipped" : " skins equipped"), 612, 346, MUTED, 320);
    }

    private static boolean isArmourersSkin(ItemStack stack) {
        if (!CompanionRewards.armourersLoaded()) return false;
        try {
            return com.cobbleserverutils.compat.ArmourersSkins.isSkin(stack);
        } catch (LinkageError incompatible) {
            return false;
        }
    }

    private static String skinSlot(ItemStack stack) {
        try {
            return com.cobbleserverutils.compat.ArmourersSkins.slotId(stack);
        } catch (LinkageError incompatible) {
            return "";
        }
    }

    private static boolean fits(Cell cell, String type) {
        return cell.slot.equals(type) || cell.slot.equals(CompanionRewards.OFF_HAND_SKIN) && CompanionRewards.isHeldSkinType(type);
    }

    /** Puts a skin in the given cell, or in the first free cell of its type when the cell is null or the wrong type. */
    private boolean placeSkin(ItemStack stack, Cell target) {
        String type = skinSlot(stack);
        var registries = minecraft.level.registryAccess();
        if (target == null || !fits(target, type)) {
            target = null;
            for (var cell : WARDROBE) {
                if (cell.slot.equals(type) && CompanionRewards.awSkin(settings, cell.slot, cell.index, registries).isEmpty()) {
                    target = cell;
                    break;
                }
            }
        }
        if (target == null) {
            message = type.isEmpty() ? "This skin has no wardrobe slot." : "Every " + type + " slot is full. Empty one first.";
            return false;
        }
        CompanionRewards.setAwSkin(settings, target.slot, target.index, stack, registries);
        refreshPreview();
        message = stack.getHoverName().getString() + " added to the " + type + " slot.";
        return true;
    }

    /** SHOWN / HIDDEN chip beside an armor slot: hides the armor's look while it keeps its stats. */
    private void armorVisibility(int x, int y, EquipmentSlot armorSlot) {
        boolean hidden = CompanionRewards.hiddenArmor(settings, armorSlot);
        boolean worn = settings.contains(armorSlot.getName(), Tag.TAG_COMPOUND);
        String label = (hidden ? "Show " : "Hide ") + slotName(armorSlot).toLowerCase(Locale.ROOT) + " armor";
        var visibility = widget(x, y, 58, 16, label, "Change how this armor looks on the companion. Equipped armor keeps its stats.", () -> {
            CompanionRewards.setHiddenArmor(settings, armorSlot, !hidden);
            refreshPreview();
            init();
            message = hidden ? "Armor is visible." : "Armor is hidden. Its stats stay active.";
        }, (g, bx, by, bw, bh, hover) -> {
            if (!worn) return;
            String text = hidden ? "HIDDEN" : "SHOWN";
            chip(g, text, bx + bw - font.width(text) - 14, by, hidden ? CORAL : MINT, !hidden || hover);
        });
        visibility.active = worn;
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
        var registries = minecraft.level.registryAccess();
        String kindLabel = kind.label;
        chip(graphics, kindLabel, w - 26 - font.width(kindLabel) - 14, 26, VIO, true);
        // ---- preview panel
        box(graphics, WishFrames.Family.STAGE, 26, 74, 290, 384, STAGE_BODY, VIO, 1f);
        String name = CompanionRewards.name(source).getString();
        float nameScale = font.width(name) * 2 <= 250 ? 2f : 1.5f;
        scaledText(graphics, Component.literal(font.plainSubstrByWidth(name, (int) (250 / nameScale))), 44, 90, nameScale, TEXT);
        text(graphics, CompanionRewards.title(source), 44, 112, VIO, 250);
        RewardModelPreview.draw(graphics, preview, MODEL_X, MODEL_Y, MODEL_W, MODEL_H, turn[0], turn[1], zoom, panX, pan);
        if (kind != CompanionRewards.Kind.RANDOM) {
            String hint = zoom > 1.01f ? "Drag to rotate - right-drag to move" : "Drag to rotate - scroll to zoom";
            graphics.drawString(font, hint, 171 - font.width(hint) / 2, 392, MUTED, false);
            for (int i = 0; i < CompanionRewards.SLOTS.size(); i++) {
                var worn = CompanionRewards.equipment(settings, CompanionRewards.SLOTS.get(i), registries);
                int x = 44 + i * 42;
                box(graphics, WishFrames.Family.COMPACT, x, 410, 34, 30, WELL, worn.isEmpty() ? SILVER : VIO, worn.isEmpty() ? .3f : .7f);
                if (worn.isEmpty()) graphics.drawString(font, "+", x + 15, 421, NeonSkin.OFF, false);
                else item(graphics, worn, x + 9, 417, 16);
            }
        }
        // ---- content panel
        box(graphics, WishFrames.Family.STAGE, CX, CY, CW, CH, STAGE_BODY, VIO, 1f);
        if (kind == CompanionRewards.Kind.RANDOM) {
            heading(graphics, "REWARD QUANTITY", X, 138, WD);
            text(graphics, "The summoning book chooses the companion in its own menu.", X, 150, MUTED, WD);
            quantityCard(graphics, kind, 152);
            return;
        }
        switch (tab) {
            case EQUIPMENT -> drawEquipment(graphics, registries);
            case WARDROBE -> drawWardrobe(graphics);
            case BEHAVIOR -> drawBehavior(graphics, kind);
            case DETAILS -> drawDetails(graphics, kind);
        }
    }

    private void drawDetails(GuiGraphics g, CompanionRewards.Kind kind) {
        heading(g, "IDENTITY", X, 138, WD);
        box(g, WishFrames.Family.COMPACT, X, 150, WD, 46, PANEL, VIO, .55f);
        well(g, X + 6, 155, 36, VIO, new ItemStack(Items.NAME_TAG));
        g.drawString(font, "Custom name", X + 52, 158, MUTED, false);
        if (settings.getString("Name").isBlank()) g.drawString(font, "Uses the companion's own name", X + 52, 172, NeonSkin.OFF, false);
        else scaledText(g, CompanionRewards.customName(settings), X + 52, 170, 1.5f, TEXT);
        heading(g, "SIZE AND HEALTH", X, 252, WD);
        String[][] cards = {{"Maximum health", "Blank uses the default"}, {"Scale", "Between 0.5x and 2x"}};
        for (int i = 0; i < 2; i++) {
            int x = X + i * 287, y = 264;
            box(g, WishFrames.Family.COMPACT, x, y, 277, 54, PANEL, VIO, .45f);
            if (i == 0) {
                com.mojang.blaze3d.systems.RenderSystem.enableBlend();
                g.blitSprite(ResourceLocation.withDefaultNamespace("hud/heart/full"), x + 11, y + 9, 9, 9);
            } else item(g, new ItemStack(Items.SPYGLASS), x + 8, y + 5, 16);
            g.drawString(font, cards[i][0], x + 28, y + 9, TEXT, false);
            g.drawString(font, cards[i][1], x + 267 - font.width(cards[i][1]), y + 9, MUTED, false);
        }
        quantityCard(g, kind, 330);
        g.drawString(font, "Changes show on the preview straight away.", X, 406, NeonSkin.OFF, false);
    }

    /** Quantity card; the steppers themselves are widgets placed by {@link #quantity}. */
    private void quantityCard(GuiGraphics g, CompanionRewards.Kind kind, int headingY) {
        if (kind != CompanionRewards.Kind.RANDOM) heading(g, "REWARD QUANTITY", X, headingY, WD);
        int y = headingY + 12;
        box(g, WishFrames.Family.COMPACT, X, y, WD, 54, PANEL, VIO, .45f);
        g.drawString(font, "Minimum", X + 12, y + 5, MUTED, false);
        g.drawString(font, "Maximum", X + 162, y + 5, MUTED, false);
        item(g, source, X + 310, y + 18, 20);
        int low = parse(minimum, 1), high = parse(maximum, low);
        String noun = kind == CompanionRewards.Kind.EGG ? "egg" : kind == CompanionRewards.Kind.TOTEM ? "totem" : kind == CompanionRewards.Kind.RANDOM ? "book" : "token";
        String amount = low == high ? "exactly " + low + " " + noun + (low == 1 ? "" : "s") : low + " to " + high + " " + noun + "s";
        g.drawString(font, "Each pull gives", X + 338, y + 16, MUTED, false);
        g.drawString(font, amount, X + 338, y + 29, TEXT, false);
    }

    private void drawEquipment(GuiGraphics g, net.minecraft.core.RegistryAccess registries) {
        heading(g, "SLOTS", X, 138, 250);
        heading(g, slotName(slot).toUpperCase(Locale.ROOT), RX, 138, RW);
        var equipped = CompanionRewards.equipment(settings, slot, registries);
        box(g, WishFrames.Family.COMPACT, RX, 150, RW, 60, PANEL, VIO, .6f);
        box(g, WishFrames.Family.COMPACT, RX + 6, 156, 48, 48, WELL, VIO, .8f);
        if (equipped.isEmpty()) {
            g.drawString(font, "Nothing equipped", RX + 64, 166, TEXT, false);
            g.drawString(font, "Search, type an ID, or drag an item", RX + 64, 180, MUTED, false);
        } else {
            item(g, equipped, RX + 14, 164, 32);
            String title = equipped.getHoverName().getString();
            if (font.width(title) * 1.5f <= RW - 72) scaledText(g, Component.literal(title), RX + 64, 164, 1.5f, TEXT);
            else text(g, title, RX + 64, 166, TEXT, RW - 72);
            text(g, BuiltInRegistries.ITEM.getKey(equipped.getItem()).toString(), RX + 64, 184, MUTED, RW - 72);
        }
        heading(g, "YOUR INVENTORY", X, 354, WD - 150);
        String hint = "Drag an item onto a slot";
        g.drawString(font, hint, X + WD - font.width(hint), 353, MUTED, false);
        drawInventory(g);
    }

    private void drawBehavior(GuiGraphics g, CompanionRewards.Kind kind) {
        heading(g, "COMBAT STATS", X, 138, WD);
        if (attributes.isEmpty()) g.drawString(font, "This companion has no adjustable combat stats.", X, 154, MUTED, false);
        int i = 0;
        for (var entry : attributes.entrySet()) {
            var stat = entry.getKey();
            int x = X + i % 2 * 287, y = 150 + i / 2 * 70;
            int accent; ItemStack icon;
            switch (stat.key()) {
                case "Attack" -> { accent = CORAL; icon = new ItemStack(Items.IRON_SWORD); }
                case "Speed" -> { accent = MINT; icon = new ItemStack(Items.FEATHER); }
                case "Armor" -> { accent = CYAN; icon = new ItemStack(Items.IRON_CHESTPLATE); }
                case "Knockback" -> { accent = GOLDEN; icon = new ItemStack(Items.NETHERITE_INGOT); }
                default -> { accent = VIO; icon = new ItemStack(Items.NETHER_STAR); }
            }
            box(g, WishFrames.Family.COMPACT, x, y, 277, 62, PANEL, accent, .55f);
            well(g, x + 6, y + 6, 26, accent, icon);
            text(g, stat.label(), x + 40, y + 8, TEXT, 150);
            g.drawString(font, "Range " + trim(stat.min()) + " - " + trim(stat.max()), x + 40, y + 21, MUTED, false);
            float progress = 0;
            try {
                String value = entry.getValue().getValue().strip();
                if (!value.isEmpty()) progress = (float) ((Double.parseDouble(value) - stat.min()) / (stat.max() - stat.min()));
            } catch (NumberFormatException ignored) {}
            NeonSkin.meter(g, x + 8, y + 47, 261, progress, toneOf(accent));
            i++;
        }
        heading(g, "SUMMONING", X, 300, WD);
        if (kind == CompanionRewards.Kind.TOKEN) {
            box(g, WishFrames.Family.COMPACT, X + 287, 356, 277, 38, 0xc00f2131, SILVER, .3f);
            item(g, new ItemStack(Items.TOTEM_OF_UNDYING), X + 297, 367, 16);
            g.drawString(font, "The token bonds the companion", X + 320, 362, MUTED, false);
            g.drawString(font, "to the player who uses it.", X + 320, 375, MUTED, false);
        }
    }

    private ItemStack inventoryStack(int cell) {
        if (cell == 36) return minecraft.player.getOffhandItem();
        return minecraft.player.getInventory().getItem(cell < 27 ? cell + 9 : cell - 27);
    }

    private void drawInventory(GuiGraphics graphics) {
        int size = cellStep - 3;
        for (int cell = 0; cell <= 36; cell++) {
            int x = cell == 36 ? offX : invX + cell % 9 * cellStep;
            int y = cell == 36 ? offY : invY + cell / 9 * cellStep;
            NeonSkin.well(graphics, x, y, size, size, "idle");
            graphics.renderItem(inventoryStack(cell), x + (size - 16) / 2, y + (size - 16) / 2);
        }
        text(graphics, "Off hand", offX + cellStep + 2, offY + (cellStep - 3) / 2 - 4, MUTED, 120);
    }

    @Override public void render(GuiGraphics graphics, int mx, int my, float delta) {
        mouseX = (int) (mx / scale);
        mouseY = (int) (my / scale);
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


    @Override public boolean mouseClicked(double x, double y, int button) {
        if (tab == Tab.WARDROBE) {
            var wardrobeCell = cellAt(x / scale, y / scale);
            if (wardrobeCell != null) {
                var registries = minecraft.level.registryAccess();
                var worn = CompanionRewards.awSkin(settings, wardrobeCell.slot, wardrobeCell.index, registries);
                if (!worn.isEmpty() && button <= 1) com.cobbleserverutils.client.GachaOptions.click();
                if (!worn.isEmpty() && button == 1) {
                    CompanionRewards.setAwSkin(settings, wardrobeCell.slot, wardrobeCell.index, ItemStack.EMPTY, registries);
                    refreshPreview();
                    message = worn.getHoverName().getString() + " removed.";
                    return true;
                }
                if (!worn.isEmpty() && button == 0) {
                    // Pick the skin up: drop it on another slot to move it, or anywhere else to remove it.
                    CompanionRewards.setAwSkin(settings, wardrobeCell.slot, wardrobeCell.index, ItemStack.EMPTY, registries);
                    draggedGear = worn;
                    draggedFrom = wardrobeCell;
                    refreshPreview();
                    return true;
                }
            }
        }
        if (button == 0 && (tab == Tab.EQUIPMENT || tab == Tab.WARDROBE)) {
            double localX = x / scale, localY = y / scale;
            int cell = -1;
            if (localX >= invX && localX < invX + 9 * cellStep && localY >= invY && localY < invY + 4 * cellStep) {
                cell = (int)((localX - invX) / cellStep) + 9 * (int)((localY - invY) / cellStep);
            } else if (localX >= offX && localX < offX + cellStep - 3 && localY >= offY && localY < offY + cellStep - 3) cell = 36;
            if (cell >= 0 && !inventoryStack(cell).isEmpty()) {
                draggedGear = inventoryStack(cell).copyWithCount(1);
                com.cobbleserverutils.client.GachaOptions.click();
                return true;
            }
        }
        if (button <= 1 && preview != null && x / scale >= MODEL_X && x / scale < MODEL_X + MODEL_W && y / scale >= MODEL_Y && y / scale < MODEL_Y + MODEL_H) {
            rotating = button == 0;
            moving = button == 1;
            return true;
        }
        return super.mouseClicked(x, y, button);
    }

    @Override public boolean mouseScrolled(double x, double y, double horizontal, double vertical) {
        if (preview != null && x / scale >= MODEL_X && x / scale < MODEL_X + MODEL_W && y / scale >= MODEL_Y && y / scale < MODEL_Y + MODEL_H) {
            float before = zoom;
            zoom = Math.clamp(zoom * (vertical > 0 ? 1.15f : 1 / 1.15f), 1f, 5f);
            if (zoom <= 1.01f) {
                zoom = 1;
                pan = panX = 0;
            } else {
                // Keep the point under the cursor in place while zooming.
                float centre = MODEL_Y + MODEL_H / 2f + pan, cursor = (float)(y / scale);
                pan = clampPan(pan + (cursor - centre) * (1 - zoom / before));
            }
            return true;
        }
        return super.mouseScrolled(x, y, horizontal, vertical);
    }

    private float clampPan(float value) {
        float limit = MODEL_H / 2f * zoom;
        return Math.clamp(value, -limit, limit);
    }

    @Override public boolean mouseDragged(double x, double y, int button, double dx, double dy) {
        if (button == 0 && !draggedGear.isEmpty()) return true;
        if (moving && button == 1) {
            // When zoomed in, the model can be moved so the head, feet or a weapon can be inspected.
            if (zoom > 1.01f) {
                float side = MODEL_W / 2f * zoom;
                panX = Math.clamp(panX + (float) (dx / scale), -side, side);
                pan = clampPan(pan + (float) (dy / scale));
            }
            return true;
        }
        if (!rotating || button != 0) return super.mouseDragged(x, y, button, dx, dy);
        com.cobbleserverutils.client.WishHud30.turn(turn, dx / scale, dy / scale);
        return true;
    }

    @Override public boolean mouseReleased(double x, double y, int button) {
        if (button == 0 && !draggedGear.isEmpty()) {
            double localX = x / scale, localY = y / scale;
            var stack = draggedGear;
            draggedGear = ItemStack.EMPTY;
            var from = draggedFrom;
            draggedFrom = null;
            if (tab == Tab.WARDROBE) {
                var target = cellAt(localX, localY);
                if (!isArmourersSkin(stack)) {
                    if (target != null) message = "Only Armourer's Workshop skins fit the wardrobe.";
                } else if (target != null && !fits(target, skinSlot(stack))) {
                    message = "That is a " + skinSlot(stack) + " skin. It goes in the " + skinSlot(stack) + " row.";
                    if (from != null) CompanionRewards.setAwSkin(settings, from.slot, from.index, stack, minecraft.level.registryAccess());
                } else if (target != null) {
                    var replaced = CompanionRewards.awSkin(settings, target.slot, target.index, minecraft.level.registryAccess());
                    CompanionRewards.setAwSkin(settings, target.slot, target.index, stack, minecraft.level.registryAccess());
                    // Moving onto a filled slot swaps the two skins.
                    if (from != null && !replaced.isEmpty() && fits(from, skinSlot(replaced))) CompanionRewards.setAwSkin(settings, from.slot, from.index, replaced, minecraft.level.registryAccess());
                    message = stack.getHoverName().getString() + " equipped.";
                } else if (from != null) {
                    message = stack.getHoverName().getString() + " removed.";
                }
                refreshPreview();
                return true;
            }
            if (isArmourersSkin(stack)) {
                // Skins dropped on the equipment tab go to the first free wardrobe slot of their type.
                if (localX >= CX && localX < CX + CW && localY >= CY && localY < CY + CH) placeSkin(stack, null);
                init();
                return true;
            }
            for (int i = 0; i < CompanionRewards.SLOTS.size(); i++) {
                int top = 150 + i * 34;
                var target = CompanionRewards.SLOTS.get(i);
                if (localX >= X && localX < X + 250 && localY >= top && localY < top + 30) {
                    slot = target;
                    setEquipment(stack);
                    break;
                }
            }
            return true;
        }
        if (moving && button == 1) {
            moving = false;
            return true;
        }
        if (!rotating || button != 0) return super.mouseReleased(x, y, button);
        rotating = false;
        return true;
    }
}
