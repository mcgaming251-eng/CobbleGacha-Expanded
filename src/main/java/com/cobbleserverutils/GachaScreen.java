package com.cobbleserverutils;

import com.cobbleserverutils.banner.BannerDirectHooks;
import com.cobbleserverutils.banner.BannerEditorHooks;
import com.cobbleserverutils.banner.BannerTestRuntime;
import com.cobbleserverutils.client.AstralPull65;
import com.cobbleserverutils.client.MenuEffects;
import com.cobbleserverutils.client.PackClient46;
import com.cobbleserverutils.client.PackReveal46;
import com.cobbleserverutils.client.ResponsiveUi66;
import com.cobbleserverutils.client.RevealExperience63;
import com.cobbleserverutils.client.WishClient27;
import com.cobbleserverutils.client.WishHud30;
import com.cobbleserverutils.platform.client.networking.v1.ClientPlayNetworking;
import com.cobbleserverutils.quest.QuestClient67;
import java.util.ArrayList;
import java.util.List;
import kotlin.Pair;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;

/**
 * The gacha menu's window. It keeps what the server sent, the cooldowns and how far a pull has come; the menu itself, the
 * pulls, the quest board and the editors are drawn by classes of their own, which also read the fields below by name.
 */
public final class GachaScreen extends Screen {
    public static final Companion Companion = new Companion();

    /** How long each rarity's light shows before its cards, in milliseconds. */
    private static final int[] FLASH = {850, 1000, 1250, 1900, 3400};

    private enum Phase { IDLE, SHAKING, FLASH, REVEAL }

    private GachaStateS2C state;
    private long stateAt;
    private Phase phase = Phase.IDLE;
    private long shakeStart, flashStart, revealStart;
    private PullResultS2C pendingResult;
    private GachaTier revealTier = GachaTier.COMUM;
    private String revealDesc = "";
    private List<? extends Pair<? extends GachaTier, String>> revealResults = List.of();
    private boolean multiMode;
    private Component message;
    private long messageUntil;
    private int cobbleBannerTest$selectedBanner;

    public GachaScreen(GachaStateS2C state) {
        super(Component.translatable("gui.cobbleserverutils.gacha.title"));
        setState(state);
        BannerDirectHooks.resetUi();
    }

    public GachaStateS2C getState() { return state; }

    public void setState(GachaStateS2C state) {
        this.state = state;
        stateAt = now();
    }

    @Override public boolean isPauseScreen() { return false; }
    @Override protected void renderBlurredBackground(float dt) {}

    private static long now() { return net.minecraft.Util.getMillis(); }
    private long liveGachaCd() { return Math.max(0, BannerTestRuntime.decodeCooldown(state.getGachaCooldownMs()) - (now() - stateAt)); }
    private long liveDailyMs() { return Math.max(0, state.getDailyTimerMs() - (now() - stateAt)); }
    private int mult() { return multiMode ? Math.max(2, PackClient46.mult(state, this)) : 1; }
    private boolean canSpinWish() { return phase == Phase.IDLE && liveGachaCd() <= 0 && WishClient27.count(state, this) >= (long) state.getCostWishes() * mult(); }
    private void banner() { cobbleBannerTest$selectedBanner = BannerDirectHooks.normalizeSelectedForClient(cobbleBannerTest$selectedBanner); }

    // ------------------------------------------------------------------ a pull

    private void startSpin(PaymentType payment) {
        banner();
        phase = Phase.SHAKING;
        shakeStart = now();
        pendingResult = null;
        message = null;
        play(SoundEvents.UI_BUTTON_CLICK.value(), 1.2f);
        ClientPlayNetworking.send(new PullC2S(payment, BannerTestRuntime.encodeCount(mult(), cobbleBannerTest$selectedBanner)));
        RevealExperience63.start(this);
        AstralPull65.start(this);
    }

    private void handlePull(PullResultS2C result) {
        if (result.getSuccess()) {
            pendingResult = result;
            return;
        }
        phase = Phase.IDLE;
        String reason = switch (String.valueOf(result.getFailureKey())) {
            case "no_money" -> "no_money";
            case "no_wish" -> "no_wish";
            default -> "spinning";
        };
        showMessage(WishClient27.failure("gui.cobbleserverutils.gacha." + reason, this));
        play(SoundEvents.VILLAGER_NO, 1);
    }

    private void handleDaily(DailyResultS2C result) {
        if (!result.getSuccess()) {
            showMessage(WishClient27.label("gui.cobbleserverutils.gacha.daily_timer", new Object[] {formatMs(liveDailyMs())}, this));
            return;
        }
        showMessage(WishClient27.label("gui.cobbleserverutils.gacha.daily_got", new Object[] {result.getRewardText()}, this));
        play(SoundEvents.PLAYER_LEVELUP, 1.4f);
        if (result.getMilestone()) play(SoundEvents.UI_TOAST_CHALLENGE_COMPLETE, 1);
    }

    private void showMessage(Component text) {
        message = text;
        messageUntil = now() + 4000;
    }

    /** Moves a pull on from waiting for the server to showing what it gave. The pull animations call this. */
    private void advance() {
        long now = now();
        if (phase == Phase.SHAKING && pendingResult != null && now - shakeStart >= 1350) {
            var results = new ArrayList<Pair<GachaTier, String>>();
            revealTier = GachaTier.COMUM;
            for (var pair : pendingResult.getResults()) {
                var tier = GachaTier.Companion.byOrdinal(((Number) pair.getFirst()).intValue());
                results.add(new Pair<>(tier, String.valueOf(pair.getSecond())));
                if (tier.ordinal() > revealTier.ordinal()) revealTier = tier;
            }
            revealResults = results;
            revealDesc = results.isEmpty() ? "" : results.getFirst().getSecond();
            pendingResult = null;
            phase = Phase.FLASH;
            flashStart = now;
        }
        if (phase == Phase.FLASH && now - flashStart >= FLASH[revealTier.ordinal()]) {
            phase = Phase.REVEAL;
            revealStart = now;
        }
        if (message != null && now > messageUntil) message = null;
    }

    // ------------------------------------------------------------------ drawing

    @Override public void render(GuiGraphics g, int mouseX, int mouseY, float dt) {
        if (PackReveal46.render(this, g, mouseX, mouseY) || WishHud30.render(this, g, mouseX, mouseY, dt)
                || QuestClient67.renderExclusiveGacha(this, g, mouseX, mouseY) || PackReveal46.cinematic(this, g, mouseX, mouseY)) return;
        banner();
        if (BannerEditorHooks.isOpen()) {
            MenuEffects.begin(this, mouseX, mouseY);
            ResponsiveUi66.renderEditor(g, width, height);
            return;
        }
        // Nothing could be drawn. A pull's rewards are the player's already, so they are named and the menu comes back.
        g.fill(0, 0, width, height, 0xff050d1b);
        if (phase == Phase.IDLE) {
            g.drawCenteredString(font, "The gacha menu could not be drawn. Close it and open it again.", width / 2, height / 2 - 4, 0xffffdfa0);
            return;
        }
        advance();
        if (phase != Phase.REVEAL) return;
        phase = Phase.IDLE;
        showMessage(Component.literal("You received: " + String.join(", ", revealResults.stream().limit(5).map(Pair::getSecond).toList())
                + (revealResults.size() > 5 ? " and " + (revealResults.size() - 5) + " more" : "")));
    }

    // ------------------------------------------------------------------ input

    @Override public boolean mouseClicked(double x, double y, int button) {
        if (PackReveal46.click(this, x, y, button) || WishHud30.click(this, x, y, button)
                || QuestClient67.click(this, x, y, button) || AstralPull65.click(this, x, y, button)) return true;
        if (!BannerEditorHooks.isOpen()) return super.mouseClicked(x, y, button);
        return ResponsiveUi66.clickEditor(x, y, button, width, height);
    }

    @Override public boolean mouseDragged(double x, double y, int button, double deltaX, double deltaY) {
        return WishHud30.dragPreview(this, button, deltaX) || super.mouseDragged(x, y, button, deltaX, deltaY);
    }

    @Override public boolean mouseScrolled(double x, double y, double across, double down) {
        return WishHud30.scroll(this, x, y, down) || super.mouseScrolled(x, y, across, down);
    }

    @Override public boolean mouseReleased(double x, double y, int button) {
        return WishHud30.releasePreview(this, button) || super.mouseReleased(x, y, button);
    }

    @Override public boolean keyPressed(int key, int scan, int modifiers) {
        if (QuestClient67.editorModalOpen() && QuestClient67.handleKeyPressed(key, scan, modifiers)) return true;
        if (key == org.lwjgl.glfw.GLFW.GLFW_KEY_ESCAPE && QuestClient67.gachaModalOpen()) {
            QuestClient67.closeModal();
            return true;
        }
        return BannerEditorHooks.isOpen() ? BannerEditorHooks.handleKeyPressed(key, scan, modifiers) : super.keyPressed(key, scan, modifiers);
    }

    @Override public boolean charTyped(char letter, int modifiers) {
        if (QuestClient67.editorModalOpen() && QuestClient67.handleCharTyped(letter, modifiers)) return true;
        return BannerEditorHooks.isOpen() ? BannerEditorHooks.handleCharTyped(letter, modifiers) : super.charTyped(letter, modifiers);
    }

    private static void play(SoundEvent sound, float pitch) {
        Minecraft.getInstance().getSoundManager().play(SimpleSoundInstance.forUI(sound, pitch));
    }

    private static String formatMs(long ms) { return Util.INSTANCE.formatDuration(ms / 1000 + (ms % 1000 > 0 ? 1 : 0)); }

    /** Where the server's answers arrive. */
    public static final class Companion {
        private Companion() {}

        public void onState(GachaStateS2C state) {
            var client = Minecraft.getInstance();
            if (client.screen instanceof GachaScreen screen) screen.setState(state);
            else client.setScreen(new GachaScreen(state));
        }

        public void onPullResult(PullResultS2C result) { if (Minecraft.getInstance().screen instanceof GachaScreen screen) screen.handlePull(result); }
        public void onDailyResult(DailyResultS2C result) { if (Minecraft.getInstance().screen instanceof GachaScreen screen) screen.handleDaily(result); }
    }
}
