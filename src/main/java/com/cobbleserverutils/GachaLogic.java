package com.cobbleserverutils;

import com.cobblemon.mod.common.Cobblemon;
import com.cobblemon.mod.common.api.pokemon.PokemonProperties;
import com.cobblemon.mod.common.pokemon.Pokemon;
import com.cobblemon.mod.common.pokemon.Species;
import com.cobbleserverutils.animation.PokemonIvHooks;
import com.cobbleserverutils.banner.BannerCustomRewardHooks;
import com.cobbleserverutils.banner.BannerPack46;
import com.cobbleserverutils.banner.BannerTestRuntime;
import com.cobbleserverutils.banner.LegendaryIvHooks;
import com.cobbleserverutils.banner.PokemonEntrySettingsHooks;
import com.cobbleserverutils.economy.Economy67;
import com.cobbleserverutils.economy.Pity28;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Iterator;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.ThreadLocalRandom;
import kotlin.NoWhenBranchMatchedException;
import kotlin.collections.CollectionsKt;
import kotlin.jvm.internal.Intrinsics;
import kotlin.jvm.internal.SourceDebugExtension;
import kotlin.random.Random;
import kotlin.ranges.RangesKt;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.players.PlayerList;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.ItemLike;
import org.jetbrains.annotations.NotNull;

@SourceDebugExtension(
   "SMAP\nGachaLogic.kt\nKotlin\n*S Kotlin\n*F\n+ 1 GachaLogic.kt\ncom/cobbleserverutils/GachaLogic\n+ 2 fake.kt\nkotlin/jvm/internal/FakeKt\n+ 3 _Collections.kt\nkotlin/collections/CollectionsKt___CollectionsKt\n*L\n1#1,283:1\n1#2:284\n2746#3,3:285\n*S KotlinDebug\n*F\n+ 1 GachaLogic.kt\ncom/cobbleserverutils/GachaLogic\n*L\n107#1:285,3\n*E\n"
)
public final class GachaLogic {
   @NotNull
   public static final GachaLogic INSTANCE = new GachaLogic();

   private GachaLogic() {
   }

   public final int countWishes(@NotNull net.minecraft.server.level.ServerPlayer player) {
      return com.cobbleserverutils.economy.Economy67.countWishes(player);
   }

   private final boolean removeWishes(net.minecraft.server.level.ServerPlayer player, int amount) {
      return com.cobbleserverutils.economy.Economy67.removeWishes(player, amount);
   }

   public final long cooldownRemainingMillis(@NotNull PlayerData data) {
      Intrinsics.checkNotNullParameter(data, "data");
      long cd = com.cobbleserverutils.machine.ServerSettings.get().cooldownMs;
      return RangesKt.coerceAtLeast(data.getGachaLastUseMillis() + cd - System.currentTimeMillis(), 0L);
   }

   @NotNull
   public final PullOutcome attemptPull(@NotNull ServerPlayer player, @NotNull PaymentType payment, int count) {
      BannerTestRuntime.setCurrentPlayer(player);
      count = BannerPack46.decodeAndSelect(count);
      String invalid = com.cobbleserverutils.machine.RewardSafety.checkSelected(player);
      if (invalid != null) {
         player.sendSystemMessage(Component.literal(invalid));
         return PullOutcome.Companion.fail("invalid_banner");
      }
      Intrinsics.checkNotNullParameter(player, "player");
      Intrinsics.checkNotNullParameter(payment, "payment");
      UtilsConfig config = ServerUtils.INSTANCE.getConfig();
      PlayerData data = PlayerDataStore.INSTANCE.get(player);
      int n = RangesKt.coerceIn(count, 1, 64);
      if (this.cooldownRemainingMillis(data) > 0L) {
         return PullOutcome.Companion.fail("cooldown");
      } else if (!this.removeWishes(player, config.getGachaWishCostCount() * n)) {
         return PullOutcome.Companion.fail("no_wish");
      } else {
         data.setGachaLastUseMillis(System.currentTimeMillis());
         ArrayList tiers = new ArrayList(n);

         for (int results = 0; results < n; results++) {
            int _i_a__repeat_GachaLogic_attemptPull_1 = 0;
            tiers.add(INSTANCE.rollTier(data));
         }

         if (n >= 2 && config.getMultiPullGuaranteeRare()) {
            var $this$none$iv = tiers;
            int $i$f$none = 0;
            boolean var10000;
            if ($this$none$iv instanceof Collection && ((Collection)$this$none$iv).isEmpty()) {
               var10000 = true;
            } else {
               label107: {
                  for (Object element$iv : $this$none$iv) {
                     GachaTier it = (GachaTier)element$iv;
                     int _i_a__none_GachaLogic_attemptPull_2 = 0;
                     if (it.ordinal() >= GachaTier.RARO.ordinal()) {
                        var10000 = false;
                        break label107;
                     }
                  }

                  var10000 = true;
               }
            }

            if (var10000) {
               com.cobbleserverutils.machine.BannerTierRules.multiSet(tiers, CollectionsKt.getLastIndex(tiers), GachaTier.RARO);
            }
         }

         ArrayList results = new ArrayList(n);
         long now = System.currentTimeMillis();
         Object var34 = tiers.iterator();
         Intrinsics.checkNotNullExpressionValue(var34, "iterator(...)");
         Iterator var23 = (Iterator)var34;

         while (var23.hasNext()) {
            var34 = var23.next();
            Intrinsics.checkNotNullExpressionValue(var34, "next(...)");
            GachaTier tier = (GachaTier)var34;
            String description = Economy67.reward(this.grantReward(player, tier), player, tier);
            long var14 = data.getTotalPulls();
            data.setTotalPulls(var14 + 1L);
            switch (tier) {
               case COMUM:
                  long var33 = data.getTotalCommon();
                  data.setTotalCommon(var33 + 1L);
                  break;
               case RARO:
                  long var32 = data.getTotalRare();
                  data.setTotalRare(var32 + 1L);
                  break;
               case EPICO:
                  long var31 = data.getTotalEpic();
                  data.setTotalEpic(var31 + 1L);
                  break;
               case ULTRA:
                  long var30 = data.getTotalUltra();
                  data.setTotalUltra(var30 + 1L);
                  break;
               case LENDARIO:
                  long var16 = data.getTotalLegendary();
                  data.setTotalLegendary(var16 + 1L);
                  break;
               default:
                  throw new NoWhenBranchMatchedException();
            }

            List var36 = data.getHistory();
            GachaEntry var10001 = new GachaEntry(now, tier.name(), description);
            Pity28.tag(var10001, player);
            var36.add(var10001);
            results.add(new ResultEntry(tier, description));
         }

         while (data.getHistory().size() > Pity28.kept()) {
            data.getHistory().remove(0);
         }

         PlayerDataStore.INSTANCE.save(player);
         com.cobbleserverutils.machine.ActivityLog.pull(player, results);
         var34 = results.iterator();
         Intrinsics.checkNotNullExpressionValue(var34, "iterator(...)");
         var23 = (Iterator)var34;

         while (var23.hasNext()) {
            var34 = var23.next();
            Intrinsics.checkNotNullExpressionValue(var34, "next(...)");
            ResultEntry r = (ResultEntry)var34;
            if (com.cobbleserverutils.machine.ServerSettings.announces(r.getTier(), r.getDescription())) {
               String star = r.getTier() == GachaTier.LENDARIO ? "\ud83c\udf08" : (r.getTier() == GachaTier.ULTRA ? "\ud83c\udf1f" : "âœ¨");
               PlayerList var39 = player.server.getPlayerList();
               MutableComponent var40 = Component.literal(star + " ").withStyle(r.getTier().getColor());
               Object[] var29 = new Object[]{player.getGameProfile().getName(), r.getDescription(), Component.translatable(r.getTier().getDisplayKey())};
               var39.broadcastSystemMessage(
                  (Component)var40.append(
                     (Component)Component.translatable("message.cobbleserverutils.gacha_broadcast", var29).withStyle(r.getTier().getColor())
                  ),
                  false
               );
            }
         }

         return PullOutcome.Companion.ok(results);
      }
   }

   private final GachaTier rollTier(PlayerData var1) {
      return Pity28.roll(var1);
   }

   private final String grantReward(ServerPlayer var1, GachaTier var2) {
      String var3 = BannerCustomRewardHooks.tryGrant(this, var1, var2);
      if (var3 != null) {
         return var3;
      } else {
         return switch (var2) {
            case COMUM -> this.giveCommonItem(var1);
            case RARO -> {
               double var15 = ThreadLocalRandom.current().nextDouble() * 100.0;
               ServerUtils.INSTANCE.getConfig();
               boolean var23 = var15 < 100.0;
               List var27 = BannerTestRuntime.selectPoolForTier(GachaPools.INSTANCE.getRare(), "R");
               yield var23 && !var27.isEmpty()
                  ? givePokemon$default(this, var1, (Species)CollectionsKt.random(var27, Random.Default), false, 0, 8, null)
                  : this.fallbackEpic(var1);
            }
            case EPICO -> {
               UtilsConfig var14 = ServerUtils.INSTANCE.getConfig();
               double var18 = ThreadLocalRandom.current().nextDouble() * 100.0;
               double var26 = !GachaPools.INSTANCE.getMegaStones().isEmpty() ? var14.getEpicMegaStoneChancePercent() : 0.0;
               double var9 = var26 + (!var14.getEpicMaterials().isEmpty() ? var14.getEpicMaterialChancePercent() : 0.0);
               if (var18 < var26) {
                  yield this.giveMegaStone(var1);
               } else if (var18 < var9) {
                  String var11 = this.giveItemReward(var1, var14.getEpicMaterials());
                  yield var11 != null ? var11 : this.fallbackEpic(var1);
               } else {
                  yield this.fallbackEpic(var1);
               }
            }
            case ULTRA -> {
               List var12 = BannerTestRuntime.selectPoolForTier(GachaPools.INSTANCE.getUltra(), "U");
               List var16;
               if (var12.isEmpty()) {
                  boolean var20 = false;
                  var16 = BannerTestRuntime.selectPoolForTier(GachaPools.INSTANCE.getEpic(), "E");
               } else {
                  var16 = var12;
               }

               Collection var13 = var16;
               if (var13.isEmpty()) {
                  boolean var21 = false;
                  var16 = BannerTestRuntime.selectPoolForTier(GachaPools.INSTANCE.getRare(), "R");
               } else {
                  var16 = (List)var13;
               }

               List var22 = var16;
               if (!var22.isEmpty()) {
                  yield givePokemon$default(this, var1, (Species)CollectionsKt.random(var22, Random.Default), true, 0, 8, null);
               } else {
                  String var25 = this.giveBattleItem(var1);
                  yield var25 != null ? var25 : this.giveCommonItem(var1);
               }
            }
            case LENDARIO -> {
               UtilsConfig var4 = ServerUtils.INSTANCE.getConfig();
               List var5 = BannerTestRuntime.selectPoolForTier(GachaPools.INSTANCE.getLegendary(), "L");
               if (!var5.isEmpty()) {
                  boolean var6 = ThreadLocalRandom.current().nextDouble() * 100.0 < var4.getLegendaryShinyChancePercent();
                  Species var7 = (Species)CollectionsKt.random(var5, Random.Default);
                  int var8 = var4.getLegendaryPokemonLevel();
                  LegendaryIvHooks.prepare();
                  yield this.givePokemon(var1, var7, var6, var8);
               } else {
                  List var19 = BannerTestRuntime.selectPoolForTier(GachaPools.INSTANCE.getUltra(), "U");
                  List var24;
                  if (var19.isEmpty()) {
                     boolean var28 = false;
                     var24 = BannerTestRuntime.selectPoolForTier(GachaPools.INSTANCE.getEpic(), "E");
                  } else {
                     var24 = var19;
                  }

                  List var29 = var24;
                  yield !var29.isEmpty()
                     ? givePokemon$default(this, var1, (Species)CollectionsKt.random(var29, Random.Default), true, 0, 8, null)
                     : this.giveCommonItem(var1);
               }
            }
            default -> throw new NoWhenBranchMatchedException();
         };
      }
   }

   private final String fallbackEpic(ServerPlayer var1) {
      List var3 = BannerTestRuntime.selectPoolForTier(GachaPools.INSTANCE.getEpic(), "E");
      String var2;
      if (!var3.isEmpty()) {
         var2 = givePokemon$default(this, var1, (Species)CollectionsKt.random(var3, Random.Default), false, 0, 8, null);
      } else {
         var2 = this.giveBattleItem(var1);
         if (var2 == null) {
            var2 = this.giveCommonItem(var1);
         }
      }

      return var2;
   }

   private final String giveMegaStone(net.minecraft.server.level.ServerPlayer player) {
      net.minecraft.world.item.Item item = (net.minecraft.world.item.Item)CollectionsKt.random(GachaPools.INSTANCE.getMegaStones(), (Random)Random.Default);
      net.minecraft.world.item.ItemStack stack = new net.minecraft.world.item.ItemStack((net.minecraft.world.level.ItemLike)item, 1);
      String name = stack.getHoverName().getString();
      Util.INSTANCE.giveStack(player, stack);
      Intrinsics.checkNotNull(name);
      return name;
   }

   private final String giveItemReward(net.minecraft.server.level.ServerPlayer player, List<ItemReward> rewards) {
      net.minecraft.world.item.ItemStack var10000 = Util.INSTANCE.rollReward(rewards);
      if (var10000 == null) {
         return null;
      } else {
         net.minecraft.world.item.ItemStack stack = var10000;
         String name = stack.getCount() + "x " + stack.getHoverName().getString();
         Util.INSTANCE.giveStack(player, stack);
         return name;
      }
   }

   private final String giveCommonItem(net.minecraft.server.level.ServerPlayer player) {
      net.minecraft.world.item.ItemStack var10000 = Util.INSTANCE.rollReward(ServerUtils.INSTANCE.getConfig().getCommonRewards());
      if (var10000 == null) {
         var10000 = new net.minecraft.world.item.ItemStack((net.minecraft.world.level.ItemLike)net.minecraft.world.item.Items.IRON_INGOT, 3);
      }

      net.minecraft.world.item.ItemStack stack = var10000;
      String name = stack.getCount() + "x " + stack.getHoverName().getString();
      Util.INSTANCE.giveStack(player, stack);
      return name;
   }

   private final String giveBattleItem(net.minecraft.server.level.ServerPlayer player) {
      List ids = ServerUtils.INSTANCE.getConfig().getRareBattleItems();
      if (ids.isEmpty()) {
         return null;
      } else {
         net.minecraft.world.item.Item var10000 = Util.INSTANCE.resolveItem((String)ids.get(ThreadLocalRandom.current().nextInt(ids.size())));
         if (var10000 == null) {
            return null;
         } else {
            net.minecraft.world.item.Item item = var10000;
            net.minecraft.world.item.ItemStack stack = new net.minecraft.world.item.ItemStack((net.minecraft.world.level.ItemLike)item, 1);
            String name = "1x " + stack.getHoverName().getString();
            Util.INSTANCE.giveStack(player, stack);
            return name;
         }
      }
   }

   private final String giveRareItem(net.minecraft.server.level.ServerPlayer player) {
      UtilsConfig config = ServerUtils.INSTANCE.getConfig();
      boolean tryMaterial = !config.getRareMaterials().isEmpty()
         && (config.getRareBattleItems().isEmpty() || ThreadLocalRandom.current().nextDouble() * 100.0 < config.getRareMaterialChancePercent());
      if (tryMaterial) {
         net.minecraft.world.item.ItemStack stack = Util.INSTANCE.rollReward(config.getRareMaterials());
         if (stack != null) {
            String name = stack.getCount() + "x " + stack.getHoverName().getString();
            Util.INSTANCE.giveStack(player, stack);
            return name;
         }
      }

      String var10000 = this.giveBattleItem(player);
      if (var10000 == null) {
         var10000 = this.giveCommonItem(player);
      }

      return var10000;
   }

   private final String givePokemon(ServerPlayer player, Object rewardSpecies, boolean shiny, int level) {
      Species species = (Species) rewardSpecies;
      shiny = PokemonEntrySettingsHooks.overrideShiny(shiny);
      level = PokemonEntrySettingsHooks.overrideLevel(level);
      BannerTestRuntime.recordPokemonAward(player, species);
      PokemonProperties props = new PokemonProperties();
      props.setSpecies(species.getResourceIdentifier().toString());
      props.setLevel(level);
      if (shiny) {
         props.setShiny(true);
      }

      LegendaryIvHooks.applyPending(props);
      PokemonEntrySettingsHooks.applyPendingProperties(props);
      Pokemon pokemon = props.create(player);
      PokemonEntrySettingsHooks.applyPendingPokemon(pokemon);
      Cobblemon.INSTANCE.getStorage().getParty(player).add(pokemon);
      String var8 = species.getName();
      String var18;
      if (var8.length() > 0) {
         StringBuilder var10000 = new StringBuilder();
         char it = var8.charAt(0);
         StringBuilder var11 = var10000;
         int $i$a$_replaceFirstCharWithCharSequence_GachaLogic$givePokemon$displayName$1 = 0;
         var18 = String.valueOf(it);
         Intrinsics.checkNotNull(var18, "null cannot be cast to non-null type java.lang.String");
         var18 = var18.toUpperCase(Locale.ROOT);
         Intrinsics.checkNotNullExpressionValue(var18, "toUpperCase(...)");
         StringBuilder var17 = var11.append(var18);
         byte var14 = 1;
         String var10001 = var8.substring(var14);
         Intrinsics.checkNotNullExpressionValue(var10001, "substring(...)");
         var18 = var17.append(var10001).toString();
      } else {
         var18 = var8;
      }

      String displayName = var18;
      return PokemonIvHooks.appendActualIvs(displayName + " (Lv. " + level + ")" + (shiny ? " SHINY" : ""), pokemon);
   }

   static String givePokemon$default(GachaLogic var0, net.minecraft.server.level.ServerPlayer var1, Object var2, boolean var3, int var4, int var5, Object var6) {
      if ((var5 & 8) != 0) {
         var4 = ServerUtils.INSTANCE.getConfig().getGachaPokemonLevel();
      }

      return var0.givePokemon(var1, var2, var3, var4);
   }
}
