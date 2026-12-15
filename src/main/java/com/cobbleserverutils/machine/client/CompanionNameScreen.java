package com.cobbleserverutils.machine.client;

import com.cobbleserverutils.mode.CompanionRewards;
import java.util.Locale;
import java.util.function.Consumer;
import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;

final class CompanionNameScreen extends AdminScreenBase {
    private final CompoundTag draft;
    private final Consumer<CompoundTag> save;
    private EditBox name, hex;
    private String hexText;

    CompanionNameScreen(Screen parent, CompoundTag settings, Consumer<CompoundTag> save) {
        super("Design a custom name", parent);
        draft = settings.copy();
        this.save = save;
        hexText = draft.contains("NameColor", Tag.TAG_INT) ? String.format(Locale.ROOT, "%06X", draft.getInt("NameColor")) : "";
    }

    @Override protected void layout() {
        name = field(45, 109, 868, draft.getString("Name"), 64, "Name text", "Leave blank to use the original character name.");
        name.setResponder(value -> draft.putString("Name", value));
        hex = field(646, 185, 143, hexText, 7, "Hex color", "Enter a six-digit RGB color, or leave blank for the normal color.");
        hex.setHint(net.minecraft.network.chat.Component.literal("RRGGBB"));
        hex.setResponder(value -> hexText = value);
        button(805, 183, 108, "Default color", () -> hex.setValue(""));
        int index = 0;
        for (var color : ChatFormatting.values()) {
            if (!color.isColor()) continue;
            int x = 45 + index % 8 * 70, y = 184 + index / 8 * 35;
            button(x, y, 65, color.getName().replace('_', ' '), () -> hex.setValue(String.format(Locale.ROOT, "%06X", color.getColor())));
            index++;
        }
        int x = 45;
        for (var style : CompanionRewards.NAME_STYLES) {
            button(x, 290, 161, (draft.getBoolean(style) ? "✓ " : "") + style, () -> {
                if (draft.getBoolean(style)) draft.remove(style);
                else draft.putBoolean(style, true);
                init();
            });
            x += 173;
        }
        button(649, 496, 122, "Cancel", this::onClose);
        button(786, 496, 127, "Apply name", () -> {
            if (!updateColor()) {
                message = "Enter six hexadecimal digits for the name color.";
                return;
            }
            save.accept(draft.copy());
            onClose();
        });
    }

    private boolean updateColor() {
        String value = hexText.strip().replaceFirst("^#", "");
        if (value.isEmpty()) draft.remove("NameColor");
        else if (value.matches("[0-9a-fA-F]{6}")) draft.putInt("NameColor", Integer.parseInt(value, 16));
        else return false;
        return true;
    }

    @Override protected void draw(GuiGraphics graphics) {
        text(graphics, "Name text", 45, 91, 0xffeddaa3, 800);
        text(graphics, "Minecraft colors", 45, 163, 0xffeddaa3, 410);
        text(graphics, "Custom color", 646, 163, 0xffeddaa3, 266);
        text(graphics, "Text formatting", 45, 269, 0xffeddaa3, 800);
        card(graphics, 45, 339, 868, 84, "In-game name preview");
        updateColor();
        var display = draft.copy();
        if (display.getString("Name").isBlank()) display.putString("Name", "Companion");
        graphics.drawCenteredString(font, CompanionRewards.customName(display), 479, 385, 0xffe5e9ec);
        if (display.contains("NameColor", Tag.TAG_INT)) graphics.fill(646, 212, 789, 219, 0xff000000 | display.getInt("NameColor"));
    }
}
