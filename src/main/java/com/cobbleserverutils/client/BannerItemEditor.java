package com.cobbleserverutils.client;

import com.cobbleserverutils.banner.BannerEditorHooks;
import com.cobbleserverutils.banner.BannerItemStacks;
import net.minecraft.*;

import java.lang.reflect.Constructor;
import java.util.List;

public final class BannerItemEditor extends net.minecraft.client.gui.screens.Screen implements NeonEditor {
    private final net.minecraft.client.gui.screens.Screen parent;
    private final Object entry;
    private final String original;
    private net.minecraft.client.gui.components.EditBox item, min, max;
    private net.minecraft.world.item.ItemStack preview;
    private String message = "";
    private int left, top, panelWidth;

    private BannerItemEditor(net.minecraft.client.gui.screens.Screen parent, Object entry) {
        super(net.minecraft.network.chat.Component.literal("Banner item settings"));
        this.parent = parent;
        this.entry = entry;
        this.original = entry == null ? "" : (String)WishHud30.get(entry, "id");
        this.preview = preview(original);
    }

    public static void openEdit() {
        int index = (Integer)WishHud30.get(BannerEditorHooks.class, "itemAmountIndex");
        WishHud30.set(BannerEditorHooks.class, "mode", "BUILDER");
        var mc = net.minecraft.client.Minecraft.getInstance();
        mc.setScreen(new BannerItemEditor(mc.screen, entries().get(index)));
    }

    static void openNew() {
        var mc = net.minecraft.client.Minecraft.getInstance();
        mc.setScreen(new BannerItemEditor(mc.screen, null));
    }

    @SuppressWarnings("unchecked")
    private static List<Object> entries() {
        return (List<Object>)WishHud30.get(BannerEditorHooks.class, "draftItems");
    }

    public static Object resolveCustom(String id) {
        return preview(id);
    }

    public static String builderName(String id) {
        if (!BannerItemStacks.encoded(id)) return (String)WishHud30.invoke(BannerEditorHooks.class,"pretty",id);
        var stack = preview(id);
        return stack == null ? "Custom item" : com.cobbleserverutils.mode.CompanionRewards.title(stack);
    }

    private static net.minecraft.world.item.ItemStack preview(String id) {
        var world = net.minecraft.client.Minecraft.getInstance().level;
        if (world == null || id == null || id.isBlank()) return null;
        try {
            return BannerItemStacks.parse(id, world.registryAccess());
        } catch (Exception invalid) {
            return null;
        }
    }

    @Override
    protected void init() {
        String spec = item == null ? initialSpec() : item.getValue();
        String minimum = min == null ? count("minAmount") : min.getValue();
        String maximum = max == null ? count("maxAmount") : max.getValue();
        panelWidth = Math.min(540, width - 16);
        left = (width - panelWidth) / 2;
        top = Math.max(4, (height - 238) / 2);
        item = input("Item and components", spec, 14, 52, panelWidth - 28, BannerItemStacks.MAX_TEXT * 2 + 64);
        int column = (panelWidth - 36) / 2;
        min = input("Minimum", minimum, 14, 152, column, 2);
        max = input("Maximum", maximum, 22 + column, 152, column, 2);
        button(14, 80, column, "COPY MAIN HAND", () -> copyHeld(false));
        button(22 + column, 80, column, "COPY OFF HAND", () -> copyHeld(true));
        button(14, 202, column, "CANCEL", this::onClose);
        button(22 + column, 202, column, entry == null ? "ADD TO BANNER" : "APPLY ITEM", this::apply);
        item.setResponder(value -> refresh());
    }

    private String initialSpec() {
        if (preview == null) return original;
        return BannerItemStacks.encoded(original)?original:spec(preview);
    }

    private String spec(net.minecraft.world.item.ItemStack stack) {
        var registry = net.minecraft.client.Minecraft.getInstance().level.registryAccess();
        return new net.minecraft.commands.arguments.item.ItemInput(stack.getItemHolder(), stack.getComponentsPatch()).serialize(registry);
    }

    private String count(String field) {
        return entry == null ? "1" : String.valueOf(WishHud30.get(entry, field));
    }

    private net.minecraft.client.gui.components.EditBox input(String label, String value, int x, int y, int width, int limit) {
        var field = label.startsWith("Item") ? NeonSkin.field(font, left+x, top+y, width, 22, net.minecraft.network.chat.Component.literal(label))
                : NeonSkin.number(font, left+x, top+y, width, 22, net.minecraft.network.chat.Component.literal(label), 1, 64);
        field.setMaxLength(limit);
        field.setValue(value);
        return addRenderableWidget(field);
    }

    private void button(int x, int y, int width, String label, Runnable action) {
        int bx=left+x, by=top+y;
        int accent=label.equals("CANCEL")?0xffc58a98:label.startsWith("COPY")?0xff8daeba:0xff8fdfc3;
        addRenderableWidget(new net.minecraft.client.gui.components.Button(bx,by,width,21,net.minecraft.network.chat.Component.literal(label),b->action.run(),supplier->supplier.get()){
            @Override
            public void renderWidget(net.minecraft.client.gui.GuiGraphics g,int mx,int my,float delta){
                EditorSkin43.widget(g,bx,by,width,21,label,accent,active,
                    mx>=bx&&mx<bx+width&&my>=by&&my<by+21 || isFocused());
            }
        });
    }

    public static void acceptServerCopy(String id,String message){var screen=net.minecraft.client.Minecraft.getInstance().screen;if(screen instanceof BannerItemEditor editor){if(!id.isBlank())editor.item.setValue(id);editor.message=message;}}
    private void copyHeld(boolean offHand) {
        var request=new com.cobbleserverutils.machine.MachineWire.Request();request.action="BANNER_HELD";request.group=offHand;com.cobbleserverutils.machine.client.MachineScreen.sender.accept(request);message="Copying full item data from server...";
    }
    private void refresh() {
        preview = preview(item.getValue());
        message = preview == null ? BannerItemStacks.encoded(item.getValue())?"Full item data retained; server will validate when saved.":"Enter a valid item ID and components." : "";
    }

    private void apply() {
        int lower;
        int upper;
        try {
            lower = Integer.parseInt(min.getValue().trim());
            upper = Integer.parseInt(max.getValue().trim());
            if (lower < 1 || upper < lower || upper > 64) throw new NumberFormatException();
        } catch (NumberFormatException invalid) {
            message = "Use quantities from 1 to 64 with minimum no higher than maximum.";
            return;
        }
        String id;
        try {
            var registry = net.minecraft.client.Minecraft.getInstance().level.registryAccess();
            String spec = item.getValue();
            var originalStack = preview(original);
            if (!spec.equals(original) && originalStack != null && BannerItemStacks.featured(originalStack)) {
                var replacement = BannerItemStacks.parse(spec, registry);
                BannerItemStacks.setFeatured(replacement, true);
                id = BannerItemStacks.fromStack(replacement, registry);
            } else {
                id = BannerItemStacks.encoded(spec) ? spec : BannerItemStacks.fromStack(BannerItemStacks.parse(spec, registry), registry);
            }
        } catch (Exception invalid) {
            message = invalid.getMessage() == null ? "Invalid item or components." : invalid.getMessage();
            return;
        }
        if (entries().stream().anyMatch(row -> row != entry && id.equals(WishHud30.get(row,"id")))) {
            message = "That item stack is already on this banner.";
            return;
        }
        if (entry == null) addDraft(id, lower, upper);
        else {
            WishHud30.set(entry, "id", id);
            WishHud30.set(entry, "minAmount", lower);
            WishHud30.set(entry, "maxAmount", upper);
        }
        onClose();
    }

    private static void addDraft(String id, int lower, int upper) {
        try {
            Class<?> type = Class.forName(BannerEditorHooks.class.getName()+"$DraftEntry");
            Constructor<?> constructor = type.getDeclaredConstructor(String.class,String.class,boolean.class,boolean.class,int.class,int.class);
            constructor.setAccessible(true);
            entries().add(constructor.newInstance(id,"common",false,true,lower,upper));
            int[] box=(int[])WishHud30.invoke(BannerEditorHooks.class,"builderBox",960,540);
            int rows=Math.max(5,Math.min(9,(box[3]-170)/38));
            WishHud30.set(BannerEditorHooks.class,"builderPage",(entries().size()-1)/rows);
        } catch (ReflectiveOperationException error) {
            throw new IllegalStateException("Could not add banner item", error);
        }
    }

    @Override public void onClose() { net.minecraft.client.Minecraft.getInstance().setScreen(parent); }
    @Override public boolean isPauseScreen() { return false; }
    @Override public void renderBackground(net.minecraft.client.gui.GuiGraphics g,int mx,int my,float dt) {}

    @Override
    public void render(net.minecraft.client.gui.GuiGraphics g,int mx,int my,float dt) {
        NeonSkin.backdrop(g,width,height);
        NeonSkin.panel(g,left,top,panelWidth,238);
        NeonSkin.title(g,"Banner item settings",left+14,top+12,1.25f);
        label(g,"Item ID and components",14,38,0xffa8bfd8);
        if (preview != null) {
            g.renderItem(preview,left+14,top+111);
            label(g,preview.getHoverName().getString(),36,115,0xffe9eef5);
        }
        label(g,"MINIMUM QUANTITY",14,138,0xffa8bfd8);
        label(g,"MAXIMUM QUANTITY",22+(panelWidth-36)/2,138,0xffa8bfd8);
        label(g,message.isEmpty() ? "Equal quantities give a fixed amount. Save the banner to publish." : message,
            14,182,message.isEmpty()?0xffa8bfd8:0xffff9393);
        super.render(g,mx,my,dt);
    }

    private void label(net.minecraft.client.gui.GuiGraphics g,String text,int x,int y,int color) {
        NeonSkin.text(g,font.plainSubstrByWidth(text,panelWidth-x-12),left+x,top+y,color);
    }
}
