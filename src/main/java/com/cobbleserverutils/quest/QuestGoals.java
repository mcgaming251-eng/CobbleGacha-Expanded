package com.cobbleserverutils.quest;

import com.cobbleserverutils.ResultEntry;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.TickTask;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.stats.Stat;
import net.minecraft.stats.Stats;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;

/** Counts what players do in the world and with the gacha towards their quests. Works the same with and without Cobblemon. */
public final class QuestGoals {
   private static final TagKey<EntityType<?>> BOSSES = TagKey.create(Registries.ENTITY_TYPE, ResourceLocation.parse("c:bosses"));
   private static final Set<EntityType<?>> VANILLA_BOSSES = Set.of(EntityType.ENDER_DRAGON, EntityType.WITHER, EntityType.WARDEN, EntityType.ELDER_GUARDIAN);
   private static final Map<ResourceLocation, String> ONCE = Map.of(
      Stats.FISH_CAUGHT, "CATCH_FISH", Stats.ENCHANT_ITEM, "ENCHANT_ITEM", Stats.TRADED_WITH_VILLAGER, "TRADE_VILLAGER",
      Stats.ANIMALS_BRED, "BREED_ANIMAL", Stats.RAID_WIN, "WIN_RAID");
   private static final Map<ResourceLocation, String> WAYS = Map.ofEntries(
      Map.entry(Stats.WALK_ONE_CM, "WALK"), Map.entry(Stats.CROUCH_ONE_CM, "WALK"), Map.entry(Stats.SPRINT_ONE_CM, "RUN"),
      Map.entry(Stats.SWIM_ONE_CM, "SWIM"), Map.entry(Stats.WALK_UNDER_WATER_ONE_CM, "SWIM"), Map.entry(Stats.WALK_ON_WATER_ONE_CM, "SWIM"),
      Map.entry(Stats.CLIMB_ONE_CM, "CLIMB"), Map.entry(Stats.HORSE_ONE_CM, "RIDE"), Map.entry(Stats.PIG_ONE_CM, "RIDE"),
      Map.entry(Stats.STRIDER_ONE_CM, "RIDE"), Map.entry(Stats.BOAT_ONE_CM, "BOAT"), Map.entry(Stats.MINECART_ONE_CM, "MINECART"),
      Map.entry(Stats.AVIATE_ONE_CM, "GLIDE"));
   private static final int MINUTE = 1200;
   private static final long TRIP = 3000;

   /** Distance and time arrive a little every tick, so they are gathered before they are written down. */
   private static final class Trip {
      final Map<String, Integer> cm = new HashMap<>();
      long written;
      int ticks;
   }

   private static final Map<UUID, Trip> TRIPS = new HashMap<>();
   private static volatile Set<String> wanted = Set.of();
   private static volatile long wantedUntil;

   private QuestGoals() {}

   /** Whether any quest running now counts this, so that nothing is worked out for nobody. */
   private static boolean wants(String objective) {
      long now = System.currentTimeMillis();
      if (now >= wantedUntil || now < wantedUntil - 1000) {
         var types = new HashSet<String>();
         var config = QuestFrameworkConfig.get();
         if (config.enabled && config.quests != null) {
            var running = new HashSet<String>();
            for (var cycle : List.of(QuestCycleManager.daily(), QuestCycleManager.weekly(), QuestCycleManager.monthly(), QuestCycleManager.event()))
               if (cycle.enabled()) running.addAll(cycle.selectedQuestIds());
            for (var quest : config.quests) if (quest != null && running.contains(quest.id)) types.add(quest.type);
         }
         wanted = types;
         wantedUntil = now + 1000;
      }
      return wanted.contains(objective);
   }

   public static void count(ServerPlayer player, String objective, Map<String, String> facts, int amount) {
      if (amount > 0 && wants(objective)) QuestTestService67.record(player, objective, quest -> QuestFilters.matches(quest, facts), amount);
   }

   /** For places in the middle of other work, such as a reward that is still being handed over. */
   public static void countLater(ServerPlayer player, String objective, Map<String, String> facts, int amount) {
      player.server.tell(new TickTask(player.server.getTickCount(), () -> count(player, objective, facts, amount)));
   }

   private static String id(Item item) { return BuiltInRegistries.ITEM.getKey(item).toString(); }

   /** Minecraft keeps statistics of nearly everything; each one a player earns passes here. */
   public static void stat(ServerPlayer player, Stat<?> stat, int amount) {
      if (amount <= 0 || player.isCreative() || player.isSpectator()) return;
      Object value = stat.getValue();
      if (stat.getType() == Stats.ITEM_CRAFTED) {
         count(player, "CRAFT_ITEM", Map.of("ITEM", id((Item) value)), amount);
      } else if (stat.getType() == Stats.ITEM_USED) {
         Item item = (Item) value;
         // Carrots and potatoes can be eaten and planted; only eating takes a while.
         if (player.isUsingItem() && item.components().has(DataComponents.FOOD)) count(player, "EAT_FOOD", Map.of("ITEM", id(item)), amount);
         else if (item instanceof BlockItem) count(player, "PLACE_BLOCK", Map.of("ITEM", id(item)), amount);
      } else if (stat.getType() == Stats.CUSTOM) {
         var id = (ResourceLocation) value;
         if (id.equals(Stats.PLAY_TIME)) played(player, amount);
         else if (WAYS.containsKey(id)) travelled(player, WAYS.get(id), amount);
         else if (ONCE.containsKey(id)) count(player, ONCE.get(id), Map.of(), amount);
         else if (id.equals(Stats.EAT_CAKE_SLICE)) count(player, "EAT_FOOD", Map.of("ITEM", "minecraft:cake"), amount);
      }
   }

   private static void played(ServerPlayer player, int ticks) {
      if (!wants("PLAY_TIME")) return;
      Trip trip = TRIPS.computeIfAbsent(player.getUUID(), id -> new Trip());
      trip.ticks += ticks;
      if (trip.ticks < MINUTE) return;
      int minutes = trip.ticks / MINUTE;
      trip.ticks %= MINUTE;
      count(player, "PLAY_TIME", Map.of(), minutes);
   }

   private static void travelled(ServerPlayer player, String way, int cm) {
      if (!wants("TRAVEL")) return;
      Trip trip = TRIPS.computeIfAbsent(player.getUUID(), id -> new Trip());
      trip.cm.merge(way, cm, Integer::sum);
      long now = System.currentTimeMillis();
      if (now - trip.written < TRIP) return;
      trip.written = now;
      for (var part : trip.cm.entrySet()) {
         int blocks = part.getValue() / 100;
         if (blocks == 0) continue;
         part.setValue(part.getValue() % 100);
         count(player, "TRAVEL", Map.of("WAY", part.getKey()), blocks);
      }
   }

   static void defeated(ServerPlayer player, LivingEntity victim, boolean hostile) {
      if (victim instanceof Player) return;
      var facts = Map.of("MOB", BuiltInRegistries.ENTITY_TYPE.getKey(victim.getType()).toString());
      if (hostile) count(player, "DEFEAT_HOSTILE", facts, 1);
      count(player, "DEFEAT_MOB", facts, 1);
      if (VANILLA_BOSSES.contains(victim.getType()) || victim.getType().is(BOSSES)) count(player, "DEFEAT_BOSS", facts, 1);
   }

   public static void pulled(ServerPlayer player, List<? extends ResultEntry> results, String banner) {
      int[] won = new int[QuestFilters.RARITIES.size()];
      for (var result : results) won[result.getTier().ordinal()]++;
      for (int tier = 0; tier < won.length; tier++)
         if (won[tier] > 0) countLater(player, "PULL", Map.of("RARITY", QuestFilters.RARITIES.get(tier), "BANNER", banner), won[tier]);
   }
}
