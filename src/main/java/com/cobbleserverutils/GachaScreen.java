package com.cobbleserverutils;

import com.cobbleserverutils.animation.Phase3AnimationHooks;
import com.cobbleserverutils.banner.BannerDirectHooks;
import com.cobbleserverutils.banner.BannerEditorHooks;
import com.cobbleserverutils.banner.BannerTestRuntime;
import com.cobbleserverutils.client.AstralCardStage65;
import com.cobbleserverutils.client.AstralPull65;
import com.cobbleserverutils.client.CardUnboxing65;
import com.cobbleserverutils.client.MenuEffects;
import com.cobbleserverutils.client.PackClient46;
import com.cobbleserverutils.client.PackReveal46;
import com.cobbleserverutils.client.ProgressClient28;
import com.cobbleserverutils.client.ResponsiveUi66;
import com.cobbleserverutils.client.ResultSkin36;
import com.cobbleserverutils.client.RevealExperience63;
import com.cobbleserverutils.client.UiStyle36;
import com.cobbleserverutils.client.WishClient27;
import com.cobbleserverutils.client.WishHud30;
import com.cobbleserverutils.economy.ShopClient67;
import com.cobbleserverutils.quest.QuestClient67;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import java.math.BigInteger;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import kotlin.NoWhenBranchMatchedException;
import kotlin.Pair;
import kotlin.ResultKt;
import kotlin.TuplesKt;
import kotlin.Result.Failure;
import kotlin.collections.CollectionsKt;
import kotlin.enums.EnumEntries;
import kotlin.jvm.internal.Intrinsics;
import kotlin.jvm.internal.Ref.IntRef;
import kotlin.ranges.IntRange;
import kotlin.ranges.RangesKt;
import kotlin.text.StringsKt;
import com.cobbleserverutils.platform.client.networking.v1.ClientPlayNetworking;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.core.Holder;
import net.minecraft.core.Holder.Reference;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

public final class GachaScreen extends Screen {
   @NotNull
   public static final GachaScreen.Companion Companion = new GachaScreen.Companion();
   @NotNull
   private GachaStateS2C state;
   private long stateAt;
   @NotNull
   private GachaScreen.Phase phase;
   @NotNull
   private GachaScreen.Tab tab;
   private long shakeStart;
   private long flashStart;
   private long revealStart;
   @Nullable
   private PullResultS2C pendingResult;
   @NotNull
   private GachaTier revealTier;
   @NotNull
   private String revealDesc;
   @NotNull
   private List<? extends Pair<? extends GachaTier, String>> revealResults;
   private boolean multiMode;
   @Nullable
   private Component message;
   private long messageUntil;
   @NotNull
   private static final SimpleDateFormat HIST_DATE = new SimpleDateFormat("dd/MM HH:mm");
   private static final int PANEL_W = 340;
   private static final int PANEL_H = 252;
   private static final long SHAKE_MIN_MS = 1000L;
   private static final long FLASH_MS = 320L;
   private int cobbleBannerTest$selectedBanner;

   public GachaScreen(@NotNull GachaStateS2C var1) {
      super(Component.translatable("gui.cobbleserverutils.gacha.title"));
      Intrinsics.checkNotNullParameter(var1, "state");
      this.state = var1;
      this.stateAt = net.minecraft.Util.getMillis();
      this.phase = GachaScreen.Phase.IDLE;
      this.tab = GachaScreen.Tab.MACHINE;
      this.revealTier = GachaTier.COMUM;
      this.revealDesc = "";
      this.revealResults = CollectionsKt.emptyList();
      BannerDirectHooks.resetUi();
   }

   @NotNull
   public final GachaStateS2C getState() {
      return this.state;
   }

   public final void setState(@NotNull GachaStateS2C var1) {
      Intrinsics.checkNotNullParameter(var1, "value");
      this.state = var1;
      this.stateAt = net.minecraft.Util.getMillis();
   }

   public boolean isPauseScreen() {
      return false;
   }

   protected void renderBlurredBackground(float var1) {
   }

   private final int pl() {
      return (this.width - 520) / 2;
   }

   private final int pt() {
      return (this.height - 390) / 2;
   }

   private final GachaScreen.Rect rTab(int var1) {
      return new GachaScreen.Rect(this.pl() + 25 + var1 * 120, this.pt() + 8, 110, 26);
   }

   private final GachaScreen.Rect rMx1() {
      return new GachaScreen.Rect(this.capsuleX() - 82, this.pt() + 282, 76, 22);
   }

   private final GachaScreen.Rect rMx10() {
      return new GachaScreen.Rect(this.capsuleX() + 6, this.pt() + 282, 76, 22);
   }

   private final GachaScreen.Rect rSpinWish() {
      return new GachaScreen.Rect(this.pl() + 70, this.pt() + 314, 380, 34);
   }

   private final GachaScreen.Rect rDaily() {
      return new GachaScreen.Rect(this.pl() + 40, this.pt() + 350, 440, 28);
   }

   @Override
   public boolean mouseDragged(double x, double y, int button, double deltaX, double deltaY) {
      return WishHud30.dragPreview(this, button, deltaX) || super.mouseDragged(x, y, button, deltaX, deltaY);
   }

   @Override
   public boolean mouseReleased(double x, double y, int button) {
      return WishHud30.releasePreview(this, button) || super.mouseReleased(x, y, button);
   }

   private final int capsuleX() {
      return this.pl() + 260;
   }

   private final int capsuleY() {
      return this.pt() + 224;
   }

   private final long now() {
      return net.minecraft.Util.getMillis();
   }

   private final long liveGachaCd() {
      return RangesKt.coerceAtLeast(BannerTestRuntime.decodeCooldown(this.state.getGachaCooldownMs()) - (this.now() - this.stateAt), 0L);
   }

   private final long liveDailyMs() {
      return RangesKt.coerceAtLeast(this.state.getDailyTimerMs() - (this.now() - this.stateAt), 0L);
   }

   private final int mult() {
      return this.multiMode ? RangesKt.coerceAtLeast(PackClient46.mult(this.state, this), 2) : 1;
   }

   private final boolean canSpinWish() {
      return this.phase == GachaScreen.Phase.IDLE
         && this.liveGachaCd() <= 0L
         && WishClient27.count(this.state, this) >= this.state.getCostWishes() * this.mult();
   }

   public boolean mouseClicked(double var1, double var3, int var5) {
      if (PackReveal46.click(this, var1, var3, var5)) {
         return true;
      } else if (WishHud30.click(this, var1, var3, var5)) {
         return true;
      } else if (UiStyle36.classicClick(this, var1, var3, var5)) {
         return true;
      } else if (QuestClient67.click(this, var1, var3, var5)) {
         return true;
      } else if (ShopClient67.click(this, var1, var3, var5)) {
         return true;
      } else if (AstralPull65.click(this, var1, var3, var5)) {
         return true;
      } else if (CardUnboxing65.click(this, var1, var3, var5)) {
         return true;
      } else {
         MenuEffects.beginClick(this, var1, var3, var5);
         this.cobbleBannerTest$selectedBanner = BannerDirectHooks.normalizeSelectedForClient(this.cobbleBannerTest$selectedBanner);
         if (BannerEditorHooks.isOpen()) {
            boolean var11 = ResponsiveUi66.clickEditor(var1, var3, var5, this.width, this.height);
            MenuEffects.finishClick(var11);
            return var11;
         } else {
            var1 = this.cobbleGacha$mouseX(var1);
            var3 = this.cobbleGacha$mouseY(var3);
            if (ProgressClient28.globalClick(var1, var3, var5, this.pl(), this.pt(), this)) {
               MenuEffects.finishClick(true);
               return true;
            } else {
               if (this.tab == GachaScreen.Tab.MACHINE && this.phase == GachaScreen.Phase.IDLE) {
                  int var6 = BannerDirectHooks.handleClick(
                     var1, var3, var5, this.pl(), this.pt(), this.cobbleBannerTest$selectedBanner, this.state.getGachaCooldownMs(), this.stateAt, this.now()
                  );
                  if (var6 != -1) {
                     if (var6 != -2) {
                        this.cobbleBannerTest$selectedBanner = var6;
                        MenuEffects.finishClick(true);
                        return true;
                     }

                     MenuEffects.finishClick(true);
                     return true;
                  }
               }

               if (var5 == 0) {
                  if (this.phase == GachaScreen.Phase.REVEAL) {
                     this.phase = GachaScreen.Phase.IDLE;
                     MenuEffects.finishClick(true);
                     return true;
                  }

                  for (int var9 = 0; var9 < 3; var9++) {
                     if (this.rTab(var9).has(var1, var3)) {
                        this.tab = (GachaScreen.Tab)GachaScreen.Tab.getEntries().get(var9);
                        this.click();
                        MenuEffects.finishClick(true);
                        return true;
                     }
                  }

                  if (this.tab == GachaScreen.Tab.MACHINE && this.phase == GachaScreen.Phase.IDLE) {
                     if (this.rMx1().has(var1, var3)) {
                        this.multiMode = false;
                        this.click();
                        MenuEffects.finishClick(true);
                        return true;
                     }

                     if (this.rMx10().has(var1, var3)) {
                        this.multiMode = true;
                        this.click();
                        MenuEffects.finishClick(true);
                        return true;
                     }

                     if (this.rSpinWish().has(var1, var3) && this.canSpinWish()) {
                        this.startSpin(PaymentType.WISH);
                        MenuEffects.finishClick(true);
                        return true;
                     }

                     if (this.state.getDailyTimerMs() >= 0L && this.rDaily().has(var1, var3) && this.state.getDailyReady()) {
                        ClientPlayNetworking.send(new ClaimDailyC2S());
                        this.click();
                        MenuEffects.finishClick(true);
                        return true;
                     }
                  }
               }

               boolean var10 = super.mouseClicked(var1, var3, var5);
               MenuEffects.finishClick(var10);
               return var10;
            }
         }
      }
   }

   private final void startSpin(PaymentType var1) {
      this.cobbleBannerTest$selectedBanner = BannerDirectHooks.normalizeSelectedForClient(this.cobbleBannerTest$selectedBanner);
      this.phase = GachaScreen.Phase.SHAKING;
      this.shakeStart = this.now();
      this.pendingResult = null;
      this.message = null;
      Reference var2 = SoundEvents.UI_BUTTON_CLICK;
      Intrinsics.checkNotNullExpressionValue(SoundEvents.UI_BUTTON_CLICK, "UI_BUTTON_CLICK");
      this.playUi(var2, 1.2F);
      ClientPlayNetworking.send(new PullC2S(var1, BannerTestRuntime.encodeCount(this.mult(), this.cobbleBannerTest$selectedBanner)));
      RevealExperience63.start(this);
      AstralPull65.start(this);
   }

   private final void handlePull(PullResultS2C var1) {
      if (var1.getSuccess()) {
         this.pendingResult = var1;
      } else {
         this.phase = GachaScreen.Phase.IDLE;
         String var2 = var1.getFailureKey();
         String var3 = Intrinsics.areEqual(var2, "no_money")
            ? "gui.cobbleserverutils.gacha.no_money"
            : (Intrinsics.areEqual(var2, "no_wish") ? "gui.cobbleserverutils.gacha.no_wish" : "gui.cobbleserverutils.gacha.spinning");
         MutableComponent var4 = WishClient27.failure(var3, this);
         Intrinsics.checkNotNullExpressionValue(var4, "translatable(...)");
         this.showMessage(var4);
         SoundEvent var5 = SoundEvents.VILLAGER_NO;
         Intrinsics.checkNotNullExpressionValue(SoundEvents.VILLAGER_NO, "VILLAGER_NO");
         this.playUi(var5, 1.0F);
      }
   }

   private final void handleDaily(DailyResultS2C var1) {
      if (var1.getSuccess()) {
         Object[] var2 = new Object[]{var1.getRewardText()};
         MutableComponent var3 = WishClient27.label("gui.cobbleserverutils.gacha.daily_got", var2, this);
         Intrinsics.checkNotNullExpressionValue(var3, "translatable(...)");
         this.showMessage(var3);
         SoundEvent var4 = SoundEvents.PLAYER_LEVELUP;
         Intrinsics.checkNotNullExpressionValue(SoundEvents.PLAYER_LEVELUP, "PLAYER_LEVELUP");
         this.playUi(var4, 1.4F);
         if (var1.getMilestone()) {
            SoundEvent var5 = SoundEvents.UI_TOAST_CHALLENGE_COMPLETE;
            Intrinsics.checkNotNullExpressionValue(SoundEvents.UI_TOAST_CHALLENGE_COMPLETE, "UI_TOAST_CHALLENGE_COMPLETE");
            this.playUi(var5, 1.0F);
         }
      } else {
         Object[] var6 = new Object[]{this.formatMs(this.liveDailyMs())};
         MutableComponent var7 = WishClient27.label("gui.cobbleserverutils.gacha.daily_timer", var6, this);
         Intrinsics.checkNotNullExpressionValue(var7, "translatable(...)");
         this.showMessage(var7);
      }
   }

   public static void access$handlePull(GachaScreen var0, PullResultS2C var1) {
      if (var0 != null && var1 != null) {
         var0.handlePull(var1);
      }
   }

   public static void access$handleDaily(GachaScreen var0, DailyResultS2C var1) {
      if (var0 != null && var1 != null) {
         var0.handleDaily(var1);
      }
   }

   private final void showMessage(Component var1) {
      this.message = var1;
      this.messageUntil = this.now() + 4000L;
   }

   private final void advance() {
      long var1 = this.now();
      if (this.phase == GachaScreen.Phase.SHAKING && this.pendingResult != null && var1 - this.shakeStart >= 1350L) {
         Object var3 = this.pendingResult;
         Intrinsics.checkNotNull(this.pendingResult);
         PullResultS2C var4 = (PullResultS2C)var3;
         List var5 = var4.getResults();
         boolean var6 = false;
         ArrayList var7 = new ArrayList(CollectionsKt.collectionSizeOrDefault(var5, 10));
         boolean var8 = false;

         for (Object var10 : var5) {
            Pair var11 = (Pair)var10;
            boolean var12 = false;
            var7.add(TuplesKt.to(GachaTier.Companion.byOrdinal(((Number)var11.getFirst()).intValue()), var11.getSecond()));
         }

         this.revealResults = var7;
         List var21 = this.revealResults;
         boolean var22 = false;
         Iterator var23 = var21.iterator();
         if (!var23.hasNext()) {
            var3 = null;
         } else {
            Object var24 = var23.next();
            if (!var23.hasNext()) {
               var3 = var24;
            } else {
               Pair var13 = (Pair)var24;
               boolean var14 = false;
               int var15 = ((GachaTier)var13.getFirst()).ordinal();

               do {
                  Object var16 = var23.next();
                  Pair var17 = (Pair)var16;
                  boolean var18 = false;
                  int var19 = ((GachaTier)var17.getFirst()).ordinal();
                  if (var15 < var19) {
                     var24 = var16;
                     var15 = var19;
                  }
               } while (var23.hasNext());

               var3 = var24;
            }
         }

         GachaTier var25;
         label50: {
            Pair var26 = (Pair)var3;
            if ((Pair)var3 != null) {
               var25 = (GachaTier)var26.getFirst();
               if (var25 != null) {
                  break label50;
               }
            }

            var25 = GachaTier.COMUM;
         }

         String var27;
         label45: {
            this.revealTier = var25;
            Pair var28 = (Pair)CollectionsKt.firstOrNull(this.revealResults);
            if (var28 != null) {
               var27 = (String)var28.getSecond();
               if (var27 != null) {
                  break label45;
               }
            }

            var27 = "";
         }

         this.revealDesc = var27;
         this.pendingResult = null;
         this.phase = GachaScreen.Phase.FLASH;
         this.flashStart = var1;
         CardUnboxing65.deferSound(this, this.revealTier);
      }

      if (this.phase == GachaScreen.Phase.FLASH && var1 - this.flashStart >= Phase3AnimationHooks.flashDuration(this.revealTier.ordinal())) {
         this.phase = GachaScreen.Phase.REVEAL;
         this.revealStart = var1;
      }

      if (this.message != null && var1 > this.messageUntil) {
         this.message = null;
      }
   }

   public void render(@NotNull GuiGraphics var1, int var2, int var3, float var4) {
      if (!PackReveal46.render(this, var1, var2, var3)) {
         if (WishHud30.render(this, var1, var2, var3, var4)) {
            UiStyle36.classicOverlay(this, var1, var2, var3);
         } else if (QuestClient67.renderExclusiveGacha(this, var1, var2, var3)) {
            UiStyle36.classicOverlay(this, var1, var2, var3);
         } else {
            if (!PackReveal46.cinematic(this, var1, var2, var3)) {
               CardUnboxing65.begin(this, var2, var3);
               MenuEffects.begin(this, var2, var3);
               this.cobbleBannerTest$selectedBanner = BannerDirectHooks.normalizeSelectedForClient(this.cobbleBannerTest$selectedBanner);
               if (BannerEditorHooks.isOpen()) {
                  ResponsiveUi66.renderEditor(var1, this.width, this.height);
                  AstralPull65.overlay(this, var1);
                  ShopClient67.overlay(this, var1, var2, var3);
                  QuestClient67.overlay(this, var1, var2, var3);
               } else {
                  var2 = (int)this.cobbleGacha$mouseX(var2);
                  var3 = (int)this.cobbleGacha$mouseY(var3);
                  this.cobbleGacha$pushScale(var1);
                  Intrinsics.checkNotNullParameter(var1, "g");
                  this.advance();
                  ResponsiveUi66.background(var1, 0, 0, this.width, this.height, -1073346544, -570030064);
                  this.drawPanel(var1);

                  for (int var5 = 0; var5 < 3; var5++) {
                     GachaScreen.Rect var6 = this.rTab(var5);
                     boolean var7 = this.tab.ordinal() == var5;
                     this.drawButtonBox(var1, var6, var7, var6.has(var2, var3), true);
                     String[] var8 = new String[]{"tab_machine", "tab_info", "tab_history"};
                     String var9 = (String)CollectionsKt.listOf(var8).get(var5);
                     MenuEffects.centered(
                        var1,
                        this.font,
                        Component.translatable("gui.cobbleserverutils.gacha." + var9),
                        var6.getX() + var6.getW() / 2,
                        var6.getY() + 6,
                        var7 ? GachaScreenKt.access$getCOL_GOLD$p() : -4669232
                     );
                  }

                  if (this.phase != GachaScreen.Phase.REVEAL
                     && this.phase == GachaScreen.Phase.IDLE
                     && !BannerDirectHooks.isPoolOpen()
                     && this.tab == GachaScreen.Tab.MACHINE) {
                     Font var10 = this.font;
                     MutableComponent var12 = Component.literal("âœ¦ ").withStyle(ChatFormatting.GOLD);
                     Object[] var14 = new Object[]{String.valueOf(WishClient27.count(this.state, this))};
                     MenuEffects.centered(
                        var1,
                        var10,
                        var12.append(WishClient27.label("gui.cobbleserverutils.gacha.wishes", var14, this).withStyle(ChatFormatting.GOLD)),
                        this.capsuleX(),
                        this.pt() + 174,
                        GachaScreenKt.access$getCOL_GOLD$p()
                     );
                  }

                  switch (this.tab) {
                     case MACHINE:
                        if (!BannerDirectHooks.isPoolOpen()) {
                           this.renderMachine(var1, var2, var3);
                        }
                        break;
                     case INFO:
                        this.renderInfo(var1);
                        break;
                     case HISTORY:
                        this.renderHistory(var1);
                        break;
                     default:
                        throw new NoWhenBranchMatchedException();
                  }

                  if (this.message != null) {
                     Component var11 = this.message;
                     boolean var13 = false;
                     int var15 = this.pt() + 390 - 6;
                     int var16 = this.font.width(var11) + 16;
                     var1.fill(this.pl() + (520 - var16) / 2, var15 - 14, this.pl() + (520 + var16) / 2, var15, -871362536);
                     MenuEffects.centered(var1, this.font, var11, this.pl() + 260, var15 - 12, -1);
                  }

                  super.render(var1, var2, var3, var4);
                  if (this.tab == GachaScreen.Tab.MACHINE && this.phase == GachaScreen.Phase.IDLE) {
                     BannerDirectHooks.render(
                        var1, this.pl(), this.pt(), this.cobbleBannerTest$selectedBanner, this.state.getGachaCooldownMs(), this.stateAt, this.now()
                     );
                  }

                  BannerDirectHooks.renderGlobal(var1, this.pl(), this.pt());
                  var1.flush();
                  ResultSkin36.header(this, var1);
                  this.cobbleGacha$popScale(var1);
                  AstralPull65.overlay(this, var1);
                  ShopClient67.overlay(this, var1, var2, var3);
                  QuestClient67.overlay(this, var1, var2, var3);
               }
            }

            UiStyle36.classicOverlay(this, var1, var2, var3);
         }
      }
   }

   private final void renderMachine(GuiGraphics var1, int var2, int var3) {
      if (!AstralCardStage65.render(this, var1)) {
         int var4 = this.capsuleX();
         int var5 = this.capsuleY();
         long var6 = this.now();
         switch (this.phase) {
            case IDLE:
               this.softGlow(var1, var4, var5, 48, GachaScreenKt.access$getCOL_GOLD$p() & 16777215, 0.1F);
               break;
            case SHAKING:
               float var8 = RangesKt.coerceIn((float)(var6 - this.shakeStart) / 1000.0F, 0.0F, 1.0F);
               this.softGlow(var1, var4, var5, (int)(48.0F + 24.0F * var8), GachaScreenKt.access$getCOL_GOLD$p() & 16777215, 0.1F + 0.3F * var8);
               this.chargeSparkles(var1, var4, var5, var6, var8);
               break;
            case FLASH:
            case REVEAL:
               this.drawRays(var1, var4, var5, this.revealTier.getRgb(), (float)(var6 - this.flashStart) / 1000.0F);
               this.softGlow(var1, var4, var5, 74, this.revealTier.getRgb(), 0.4F);
               break;
            default:
               throw new NoWhenBranchMatchedException();
         }

         float var24 = 0.0F;
         float var9 = 0.0F;
         float var10 = 1.0F;
         float var11 = 1.0F;
         int var12 = 0;
         switch (this.phase) {
            case IDLE:
               float var13 = (float)Math.sin(var6 / 620.0);
               var24 = var13 * 1.2F;
               var11 = 1.0F + var13 * 0.02F;
               var10 = 1.0F - var13 * 0.02F;
               break;
            case SHAKING:
               long var29 = var6 - this.shakeStart;
               float var16 = RangesKt.coerceIn((float)var29 / 1000.0F, 0.0F, 1.0F);
               double var17 = 42.0 - 24.0 * var16;
               var24 = (float)Math.sin(var29 / var17) * (2.0F + 7.0F * var16);
               var9 = (float)Math.sin(var29 / (var17 * 1.35)) * (4.0F + 9.0F * var16);
               float var19 = (float)Math.sin(var29 / 85.0) * (0.02F + 0.05F * var16);
               var10 = 1.0F + var19;
               var11 = 1.0F - var19;
               break;
            case FLASH:
               float var28 = 1.0F + this.easeOutCubic(RangesKt.coerceIn((float)(var6 - this.flashStart) / 320.0F, 0.0F, 1.0F)) * 0.22F;
               var10 = var28;
               var11 = var28;
               break;
            case REVEAL:
               float var14 = RangesKt.coerceIn((float)(var6 - this.revealStart) / 380.0F, 0.0F, 1.0F);
               var12 = (int)(this.easeOutCubic(var14) * 20.0F);
               float var15 = 1.0F - this.easeOutCubic(var14) * 0.26F;
               var10 = var15;
               var11 = var15;
               break;
            default:
               throw new NoWhenBranchMatchedException();
         }

         PoseStack var27 = var1.pose();
         var27.pushPose();
         var27.translate(var4 + var24, var5, 0.0);
         var27.scale(var10, var11, 1.0F);
         if (var9 != 0.0F) {
            var27.mulPose(Axis.ZP.rotationDegrees(var9));
         }

         this.drawPokeball(var1, 40, var12, this.revealTier);
         var27.popPose();
         if (this.phase == GachaScreen.Phase.FLASH) {
            float var30 = RangesKt.coerceIn((float)(var6 - this.flashStart) / 320.0F, 0.0F, 1.0F);
            float var33 = 1.0F - var30;
            this.ring(var1, var4, var5, (int)(22.0F + 130.0F * this.easeOutCubic(var30)), (int)(3.0F + 6.0F * var33), this.withAlpha(16777215, var33 * 0.85F));
            this.ring(
               var1,
               var4,
               var5,
               (int)(12.0F + 92.0F * this.easeOutCubic(var30)),
               (int)(2.0F + 4.0F * var33),
               this.withAlpha(this.revealTier.getRgb(), var33 * 0.8F)
            );
            var1.fill(this.pl() + 4, this.pt() + 42, this.pl() + 520 - 4, this.pt() + 292, this.withAlpha(16777215, var33 * 0.7F));
         }

         if (this.phase == GachaScreen.Phase.REVEAL) {
            this.burstSparkles(var1, var4, var5, var6 - this.revealStart, this.revealTier.getRgb());
            float var31 = RangesKt.coerceIn((float)(var6 - this.revealStart) / 330.0F, 0.0F, 1.0F);
            if (this.revealResults.size() <= 1) {
               this.drawPrizeCard(var1, var4, var5 + 44, var31);
            } else {
               this.drawMultiReveal(var1);
            }

            if (var31 > 0.55F) {
               var1.drawCenteredString(this.font, Component.translatable(""), var4, this.pt() + 390 - 18, this.withAlpha(8950438, (var31 - 0.55F) / 0.45F));
            }
         }

         if (this.phase == GachaScreen.Phase.SHAKING) {
            var1.drawCenteredString(this.font, Component.translatable(""), var4, var5 + 52, GachaScreenKt.access$getCOL_GOLD$p());
         }

         if (this.phase == GachaScreen.Phase.IDLE) {
            int var32 = this.mult();
            GachaScreen.Rect var34 = this.rMx1();
            GachaScreen.Rect var35 = this.rMx10();
            this.drawButtonBox(var1, var34, !this.multiMode, var34.has(var2, var3), true);
            var1.drawCenteredString(
               this.font,
               Component.literal("x1"),
               var34.getX() + var34.getW() / 2,
               var34.getY() + 4,
               !this.multiMode ? GachaScreenKt.access$getCOL_GOLD$p() : -4669232
            );
            this.drawButtonBox(var1, var35, this.multiMode, var35.has(var2, var3), true);
            var1.drawCenteredString(
               this.font,
               Component.literal("x" + PackClient46.mult(this.state, this)),
               var35.getX() + var35.getW() / 2,
               var35.getY() + 4,
               this.multiMode ? GachaScreenKt.access$getCOL_GOLD$p() : -4669232
            );
            if (this.multiMode) {
               var1.drawCenteredString(this.font, Component.translatable("gui.cobbleserverutils.gacha.multi_hint"), this.capsuleX(), this.pt() + 272, -7826778);
            }

            String var36 = var32 > 1 ? " x" + var32 : "";
            GachaScreen.Rect var18 = this.rSpinWish();
            this.drawButtonBox(var1, var18, false, var18.has(var2, var3), this.canSpinWish());
            var1.drawCenteredString(
               this.font,
               Component.literal(this.lang("spin_wish") + " âœ¦" + this.state.getCostWishes() * var32 + var36),
               var18.getX() + var18.getW() / 2,
               var18.getY() + 10,
               this.canSpinWish() ? GachaScreenKt.access$getCOL_GOLD$p() : -9406328
            );
            long var37 = this.liveGachaCd();
            if (var37 > 0L) {
               Object[] var21 = new Object[]{this.formatMs(var37)};
               MutableComponent var22 = WishClient27.label("gui.cobbleserverutils.gacha.cooldown", var21, this);
               var1.drawCenteredString(this.font, var22, this.capsuleX(), this.rSpinWish().getY() - 12, -2062790);
            }

            if (this.state.getDailyTimerMs() >= 0L) {
               GachaScreen.Rect var38 = this.rDaily();
               if (this.state.getDailyReady()) {
                  this.drawButtonBox(var1, var38, false, var38.has(var2, var3), true);
                  var1.drawCenteredString(
                     this.font, Component.translatable("gui.cobbleserverutils.gacha.daily_claim"), var38.getX() + var38.getW() / 2, var38.getY() + 8, -6363232
                  );
               } else {
                  this.drawButtonBox(var1, var38, false, false, false);
                  Font var39 = this.font;
                  Object[] var23 = new Object[]{this.formatMs(this.liveDailyMs())};
                  var1.drawCenteredString(
                     var39,
                     WishClient27.label("gui.cobbleserverutils.gacha.daily_timer", var23, this),
                     var38.getX() + var38.getW() / 2,
                     var38.getY() + 8,
                     -7826778
                  );
               }
            }
         }

         Phase3AnimationHooks.render(
            var1,
            this.phase.ordinal(),
            this.revealTier.ordinal(),
            this.revealTier.getRgb(),
            this.now(),
            this.shakeStart,
            this.flashStart,
            this.revealStart,
            this.pl(),
            this.pt(),
            this.capsuleX(),
            this.capsuleY(),
            this.revealResults.size(),
            this.cobbleBannerTest$selectedBanner
         );
      }
   }

   private final void renderInfo(GuiGraphics var1) {
      ProgressClient28.info(this, var1);
   }

   private final void renderHistory(GuiGraphics var1) {
      ProgressClient28.history(this, var1);
   }

   private final void drawPanel(GuiGraphics var1) {
      int var2 = this.pl();
      int var3 = this.pt();
      var1.fill(var2 - 2, var3 - 2, var2 + 520 + 2, var3 + 390 + 2, GachaScreenKt.access$getCOL_GOLD$p());
      var1.fillGradient(var2, var3, var2 + 520, var3 + 390, GachaScreenKt.access$getCOL_PANEL_TOP$p(), GachaScreenKt.access$getCOL_PANEL_BOT$p());
      var1.fill(var2, var3, var2 + 520, var3 + 4, GachaScreenKt.access$getCOL_RED$p());
      var1.fill(var2, var3 + 38, var2 + 520, var3 + 39, 872415231);
   }

   private final void drawButtonBox(net.minecraft.client.gui.GuiGraphics var1, GachaScreen.Rect var2, boolean var3, boolean var4, boolean var5) {
      MenuEffects.mainBox(this, var1, var2, var3, var4, var5);
   }

   private final void drawBorder(net.minecraft.client.gui.GuiGraphics g, int x, int y, int w, int h, int color) {
      g.fill(x, y, x + w, y + 1, color);
      g.fill(x, y + h - 1, x + w, y + h, color);
      g.fill(x, y, x + 1, y + h, color);
      g.fill(x + w - 1, y, x + w, y + h, color);
   }

   private final float easeOutCubic(float x) {
      float u = 1.0F - RangesKt.coerceIn(x, 0.0F, 1.0F);
      return 1.0F - u * u * u;
   }

   private final float easeOutBack(float x) {
      float c1 = 1.70158F;
      float c3 = c1 + 1.0F;
      float u = RangesKt.coerceIn(x, 0.0F, 1.0F) - 1.0F;
      return 1.0F + c3 * u * u * u + c1 * u * u;
   }

   private final int withAlpha(int rgb, float a) {
      return (int)(RangesKt.coerceIn(a, 0.0F, 1.0F) * 255.0F) << 24 | rgb & 16777215;
   }

   private final int blend(int var1, int var2, float var3) {
      float var4 = RangesKt.coerceIn(var3, 0.0F, 1.0F);
      int var5 = (int)((var1 >> 16 & 0xFF) * (1.0F - var4) + (var2 >> 16 & 0xFF) * var4);
      int var6 = (int)((var1 >> 8 & 0xFF) * (1.0F - var4) + (var2 >> 8 & 0xFF) * var4);
      int var7 = (int)((var1 & 0xFF) * (1.0F - var4) + (var2 & 0xFF) * var4);
      return 0xFF000000 | var5 << 16 | var6 << 8 | var7;
   }

   private final void disc(GuiGraphics var1, int var2, int var3) {
      for (int var4 = -var2; var4 <= var2; var4++) {
         int var5 = (int)Math.sqrt(var2 * var2 - var4 * var4);
         var1.fill(-var5, var4, var5 + 1, var4 + 1, var3);
      }
   }

   private final void discAt(GuiGraphics var1, int var2, int var3, int var4, int var5) {
      for (int var6 = -var4; var6 <= var4; var6++) {
         int var7 = (int)Math.sqrt(var4 * var4 - var6 * var6);
         var1.fill(var2 - var7, var3 + var6, var2 + var7 + 1, var3 + var6 + 1, var5);
      }
   }

   private final void softGlow(GuiGraphics var1, int var2, int var3, int var4, int var5, float var6) {
      byte var7 = 5;

      for (int var8 = var7; 0 < var8; var8--) {
         int var9 = var4 * var8 / var7;
         this.discAt(var1, var2, var3, var9, this.withAlpha(var5, var6 * (1.0F - (var8 - 1.0F) / var7)));
      }
   }

   private final void ring(GuiGraphics var1, int var2, int var3, int var4, int var5, int var6) {
      if (var4 > 0) {
         int var7 = RangesKt.coerceAtLeast(var4 - RangesKt.coerceAtLeast(var5, 1), 0);

         for (int var8 = -var4; var8 <= var4; var8++) {
            int var9 = (int)Math.sqrt(var4 * var4 - var8 * var8);
            if (Math.abs(var8) <= var7) {
               int var10 = (int)Math.sqrt(var7 * var7 - var8 * var8);
               var1.fill(var2 - var9, var3 + var8, var2 - var10, var3 + var8 + 1, var6);
               var1.fill(var2 + var10 + 1, var3 + var8, var2 + var9 + 1, var3 + var8 + 1, var6);
            } else {
               var1.fill(var2 - var9, var3 + var8, var2 + var9 + 1, var3 + var8 + 1, var6);
            }
         }
      }
   }

   private final void sparkle(net.minecraft.client.gui.GuiGraphics g, int x, int y, int s, int color) {
      g.fill(x - s, y, x + s + 1, y + 1, color);
      g.fill(x, y - s, x + 1, y + s + 1, color);
   }

   private final void chargeSparkles(GuiGraphics var1, int var2, int var3, long var4, float var6) {
      byte var7 = 10;

      for (int var8 = 0; var8 < var7; var8++) {
         float var9 = (float)((var4 / 620.0 + var8 * 0.41) % 1.0);
         double var10 = (var8 * 137.5 + var4 / 9.0) * Math.PI / 180.0;
         float var12 = 96.0F - 52.0F * var9;
         float var13 = (1.0F - Math.abs(var9 - 0.5F) * 2.0F) * (0.25F + 0.6F * var6);
         int var14 = var2 + (int)(Math.cos(var10) * var12);
         int var15 = var3 + (int)(Math.sin(var10) * var12);
         this.sparkle(var1, var14, var15, var9 > 0.6F ? 2 : 1, this.withAlpha(16771488, var13));
      }
   }

   private final void burstSparkles(GuiGraphics var1, int var2, int var3, long var4, int var6) {
      float var7 = RangesKt.coerceIn((float)var4 / 750.0F, 0.0F, 1.0F);
      if (!(var7 >= 1.0F)) {
         byte var8 = 14;

         for (int var9 = 0; var9 < var8; var9++) {
            double var10 = (var9 * (360.0 / var8) + var7 * 50.0) * Math.PI / 180.0;
            float var12 = 26.0F + this.easeOutCubic(var7) * 86.0F;
            int var13 = var2 + (int)(Math.cos(var10) * var12);
            int var14 = var3 + (int)(Math.sin(var10) * var12);
            this.sparkle(var1, var13, var14, var7 < 0.4F ? 3 : 2, this.withAlpha(var9 % 2 == 0 ? var6 : 16777215, 1.0F - var7));
         }
      }
   }

   private final void drawPokeball(GuiGraphics var1, int var2, int var3, GachaTier var4) {
      PoseStack var5 = var1.pose();
      var5.pushPose();
      var5.translate(0.0, var2 + 7, 0.0);
      var5.scale(1.0F, 0.2F, 1.0F);
      this.disc(var1, var2 - 3, 1426063360);
      var5.popPose();
      if (var3 > 0) {
         int var6 = -var3;
         if (var6 <= var3) {
            while (true) {
               float var7 = 1.0F - Math.abs(var6) / (var3 + 1.0F);
               int var8 = (int)(var2 * (0.5F + 0.5F * var7));
               var1.fill(-var8, var6, var8 + 1, var6 + 1, this.withAlpha(this.blend(var4.getRgb(), 16777215, var7), 0.45F + 0.55F * var7));
               if (var6 == var3) {
                  break;
               }

               var6++;
            }
         }
      }

      this.drawBallHalf(var1, var2, true, -var3);
      this.drawBallHalf(var1, var2, false, var3);
      float var9 = var2 / 2.0F;
      if (var3 < var9) {
         this.drawBallButton(var1, var2, 1.0F - var3 / var9);
      }
   }

   private final void drawBallHalf(GuiGraphics var1, int var2, boolean var3, int var4) {
      int var5 = Math.max(2, var2 / 12);
      int var6 = -15395556;
      int var7 = -15000797;
      IntRange var8 = var3 ? new IntRange(-var2, 0) : new IntRange(0, var2);
      int var9 = var8.getFirst();
      int var10 = var8.getLast();
      if (var9 <= var10) {
         while (true) {
            int var11 = (int)Math.sqrt(var2 * var2 - var9 * var9);
            if (var11 > 0) {
               int var12 = var9 + var4;
               int var13 = var3
                  ? (var9 > -var5 ? var7 : this.blend(16743026, 12856115, (float)(var9 + var2) / var2))
                  : (var9 < var5 ? var7 : this.blend(16777215, 12765136, (float)var9 / var2));
               var1.fill(-var11, var12, var11 + 1, var12 + 1, var13);
               var1.fill(-var11, var12, -var11 + 2, var12 + 1, var6);
               var1.fill(var11 - 1, var12, var11 + 1, var12 + 1, var6);
            }

            if (var9 == var10) {
               break;
            }

            var9++;
         }
      }

      if (var3) {
         PoseStack var14 = var1.pose();
         var14.pushPose();
         var14.translate(-var2 * 0.36, -var2 * 0.44 + var4, 0.0);
         var14.scale(1.5F, 0.85F, 1.0F);
         this.disc(var1, (int)(var2 * 0.17F), 989855743);
         var14.popPose();
      }
   }

   private final void drawBallButton(GuiGraphics var1, int var2, float var3) {
      int var4 = Math.max(2, var2 / 12);
      this.disc(var1, var4 + 7, this.withAlpha(1381660, var3));
      this.disc(var1, var4 + 4, this.withAlpha(15922424, var3));
      this.disc(var1, var4 + 1, this.withAlpha(12502222, var3));
      var1.fill(-var4, -var4 - 1, -var4 + 2, -var4 + 1, this.withAlpha(16777215, var3 * 0.9F));
   }

   private final void drawRays(net.minecraft.client.gui.GuiGraphics var1, int var2, int var3, int var4, float var5) {
   }

   private final void softGlowRect(GuiGraphics var1, int var2, int var3, int var4, int var5, int var6) {
      for (int var7 = 1; var7 < 4; var7++) {
         var1.fill(var2 - var7, var3 - var7, var2 + var4 + var7, var3 + var5 + var7, var6);
      }
   }

   private final void click() {
      Reference var1 = SoundEvents.UI_BUTTON_CLICK;
      Intrinsics.checkNotNullExpressionValue(SoundEvents.UI_BUTTON_CLICK, "UI_BUTTON_CLICK");
      this.playUi(var1, 1.0F);
   }

   private final void playUi(SoundEvent var1, float var2) {
      MenuEffects.soundHandled();
      Minecraft.getInstance().getSoundManager().play(SimpleSoundInstance.forUI(var1, var2));
   }

   private final void playUi(Holder<SoundEvent> var1, float var2) {
      MenuEffects.soundHandled();
      Object var3 = var1.value();
      Intrinsics.checkNotNullExpressionValue(var3, "value(...)");
      this.playUi((SoundEvent)var3, var2);
   }

   // $VF: Unable to simplify switch on enum
   // Please report this to the Vineflower issue tracker, at https://github.com/Vineflower/vineflower/issues with a copy of the class file (if you have the rights to distribute it!)
   private final void playRevealSound(GachaTier var1) {
      switch (var1) {
         case COMUM:
            SoundEvent var2 = SoundEvents.EXPERIENCE_ORB_PICKUP;
            Intrinsics.checkNotNullExpressionValue(SoundEvents.EXPERIENCE_ORB_PICKUP, "EXPERIENCE_ORB_PICKUP");
            this.playUi(var2, 1.0F);
            break;
         case RARO:
            SoundEvent var3 = SoundEvents.AMETHYST_BLOCK_CHIME;
            Intrinsics.checkNotNullExpressionValue(SoundEvents.AMETHYST_BLOCK_CHIME, "AMETHYST_BLOCK_CHIME");
            this.playUi(var3, 1.0F);
            break;
         case EPICO:
            SoundEvent var4 = SoundEvents.PLAYER_LEVELUP;
            Intrinsics.checkNotNullExpressionValue(SoundEvents.PLAYER_LEVELUP, "PLAYER_LEVELUP");
            this.playUi(var4, 1.0F);
            break;
         case ULTRA:
            SoundEvent var5 = SoundEvents.UI_TOAST_CHALLENGE_COMPLETE;
            Intrinsics.checkNotNullExpressionValue(SoundEvents.UI_TOAST_CHALLENGE_COMPLETE, "UI_TOAST_CHALLENGE_COMPLETE");
            this.playUi(var5, 1.0F);
            break;
         case LENDARIO:
            SoundEvent var6 = SoundEvents.UI_TOAST_CHALLENGE_COMPLETE;
            Intrinsics.checkNotNullExpressionValue(SoundEvents.UI_TOAST_CHALLENGE_COMPLETE, "UI_TOAST_CHALLENGE_COMPLETE");
            this.playUi(var6, 1.0F);
            var6 = SoundEvents.PLAYER_LEVELUP;
            Intrinsics.checkNotNullExpressionValue(SoundEvents.PLAYER_LEVELUP, "PLAYER_LEVELUP");
            this.playUi(var6, 1.2F);
            break;
         default:
            throw new NoWhenBranchMatchedException();
      }
   }

   private final String lang(String key) {
      return net.minecraft.network.chat.Component.translatable("gui.cobbleserverutils.gacha." + key).getString();
   }

   private final String formatMs(long var1) {
      return Util.INSTANCE.formatDuration(var1 / 1000L + (var1 % 1000L > 0L ? 1 : 0));
   }

   private final String pretty(String var1) {
      Object var3;
      try {
         boolean var4 = false;
         var3 = Util.INSTANCE.formatMoney(new BigInteger(var1));
      } catch (Throwable var5) {
         var3 = ResultKt.createFailure(var5);
      }

      return (String)(var3 instanceof Failure ? var1 : var3);
   }

   private final String shortValue(long var1) {
      String var6;
      if (var1 >= 1000000L) {
         var6 = String.valueOf(var1 / 1000L / 1000.0);
         char[] var4 = new char[]{'0'};
         var6 = StringsKt.trimEnd(var6, var4);
         var4 = new char[]{'.'};
         var6 = StringsKt.trimEnd(var6, var4) + "kk";
      } else {
         var6 = var1 >= 1000L ? var1 / 1000L + "k" : String.valueOf(var1);
      }

      return var6;
   }

   private static final void renderInfo$line(GuiGraphics var0, GachaScreen var1, int var2, IntRef var3, Component var4, int var5) {
      var0.drawString(var1.font, var4, var2, var3.element, var5, false);
      var3.element += 12;
   }

   static void renderInfo$line$default(net.minecraft.client.gui.GuiGraphics var0, GachaScreen var1, int var2, IntRef var3, net.minecraft.network.chat.Component var4, int var5, int var6, Object var7) {
      if ((var6 & 32) != 0) {
         var5 = -2827546;
      }

      renderInfo$line(var0, var1, var2, var3, var4, var5);
   }

   private static final String renderInfo$odds(double var0) {
      String var2;
      if (var0 > 0.0) {
         Object[] var3 = new Object[]{Math.round(100.0 / var0)};
         var2 = Component.translatable("gui.cobbleserverutils.gacha.odds", var3).getString();
         Intrinsics.checkNotNullExpressionValue(var2, "getString(...)");
      } else {
         var2 = "—";
      }

      return var2;
   }

   public boolean keyPressed(int var1, int var2, int var3) {
      if (QuestClient67.editorModalOpen() && QuestClient67.handleKeyPressed(var1, var2, var3)) {
         return true;
      } else {
         return BannerEditorHooks.isOpen() ? BannerEditorHooks.handleKeyPressed(var1, var2, var3) : super.keyPressed(var1, var2, var3);
      }
   }

   public boolean charTyped(char var1, int var2) {
      if (QuestClient67.editorModalOpen() && QuestClient67.handleCharTyped(var1, var2)) {
         return true;
      } else {
         return BannerEditorHooks.isOpen() ? BannerEditorHooks.handleCharTyped(var1, var2) : super.charTyped(var1, var2);
      }
   }

   private float cobbleGacha$uiScale() {
      return com.cobbleserverutils.client.ResponsiveUi66.mainScale(this.width, this.height);
   }

   private double cobbleGacha$mouseX(double var1) {
      return (var1 - this.width / 2.0) / this.cobbleGacha$uiScale() + this.width / 2.0;
   }

   private double cobbleGacha$mouseY(double var1) {
      return (var1 - this.height / 2.0) / this.cobbleGacha$uiScale() + this.height / 2.0;
   }

   private void cobbleGacha$pushScale(GuiGraphics var1) {
      PoseStack var2 = var1.pose();
      float var3 = this.cobbleGacha$uiScale();
      var2.pushPose();
      var2.translate(this.width / 2.0, this.height / 2.0, 0.0);
      var2.scale(var3, var3, 1.0F);
      var2.translate(-(this.width / 2.0), -(this.height / 2.0), 0.0);
   }

   private void cobbleGacha$popScale(net.minecraft.client.gui.GuiGraphics var1) {
      var1.pose().popPose();
   }

   private final void drawPrizeCard(net.minecraft.client.gui.GuiGraphics var1, int var2, int var3, float var4) {
      CardUnboxing65.single(this, var1, var2, var3, var4);
   }

   private final void drawMultiReveal(net.minecraft.client.gui.GuiGraphics var1) {
      CardUnboxing65.multi(this, var1);
   }

   public static final class Companion {
      private Companion() {
      }

      public final void onState(@NotNull GachaStateS2C payload) {
         Intrinsics.checkNotNullParameter(payload, "payload");
         Minecraft mc = Minecraft.getInstance();
         Screen scr = mc.screen;
         if (scr instanceof GachaScreen) {
            ((GachaScreen)scr).setState(payload);
         } else {
            mc.setScreen(new GachaScreen(payload));
         }
      }

      public final void onPullResult(@NotNull PullResultS2C payload) {
         Intrinsics.checkNotNullParameter(payload, "payload");
         Screen var2 = Minecraft.getInstance().screen;
         GachaScreen var10000 = var2 instanceof GachaScreen ? (GachaScreen)var2 : null;
         if ((var2 instanceof GachaScreen ? (GachaScreen)var2 : null) != null) {
            GachaScreen.access$handlePull(var10000, payload);
         }
      }

      public final void onDailyResult(@NotNull DailyResultS2C payload) {
         Intrinsics.checkNotNullParameter(payload, "payload");
         Screen var2 = Minecraft.getInstance().screen;
         GachaScreen var10000 = var2 instanceof GachaScreen ? (GachaScreen)var2 : null;
         if ((var2 instanceof GachaScreen ? (GachaScreen)var2 : null) != null) {
            GachaScreen.access$handleDaily(var10000, payload);
         }
      }
   }

   private static enum Phase {
      IDLE,
      SHAKING,
      FLASH,
      REVEAL;

      @NotNull
      public static EnumEntries<GachaScreen.Phase> getEntries() {
         return kotlin.enums.EnumEntriesKt.enumEntries(values());
      }
   }

   private static final class Rect {
      private final int x;
      private final int y;
      private final int w;
      private final int h;

      public Rect(int x, int y, int w, int h) {
         this.x = x;
         this.y = y;
         this.w = w;
         this.h = h;
      }

      public final int getX() {
         return this.x;
      }

      public final int getY() {
         return this.y;
      }

      public final int getW() {
         return this.w;
      }

      public final int getH() {
         return this.h;
      }

      public final boolean has(double mx, double my) {
         return mx >= this.x && mx <= this.x + this.w && my >= this.y && my <= this.y + this.h;
      }

      public final int component1() {
         return this.x;
      }

      public final int component2() {
         return this.y;
      }

      public final int component3() {
         return this.w;
      }

      public final int component4() {
         return this.h;
      }

      @NotNull
      public final GachaScreen.Rect copy(int x, int y, int w, int h) {
         return new GachaScreen.Rect(x, y, w, h);
      }

      @NotNull
      @Override
      public String toString() {
         return "Rect(x=" + this.x + ", y=" + this.y + ", w=" + this.w + ", h=" + this.h + ")";
      }

      @Override
      public int hashCode() {
         int result = Integer.hashCode(this.x);
         result = result * 31 + Integer.hashCode(this.y);
         result = result * 31 + Integer.hashCode(this.w);
         return result * 31 + Integer.hashCode(this.h);
      }

      @Override
      public boolean equals(@Nullable Object other) {
         if (this == other) {
            return true;
         } else if (!(other instanceof GachaScreen.Rect var2)) {
            return false;
         } else if (this.x != var2.x) {
            return false;
         } else if (this.y != var2.y) {
            return false;
         } else {
            return this.w != var2.w ? false : this.h == var2.h;
         }
      }
   }

   private static enum Tab {
      MACHINE,
      INFO,
      HISTORY;

      @NotNull
      public static EnumEntries<GachaScreen.Tab> getEntries() {
         return kotlin.enums.EnumEntriesKt.enumEntries(values());
      }
   }
}
