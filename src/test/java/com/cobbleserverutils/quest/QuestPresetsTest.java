package com.cobbleserverutils.quest;

import static org.junit.jupiter.api.Assertions.*;

import java.nio.charset.StandardCharsets;
import java.util.Base64;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;

class QuestPresetsTest {
   private static final com.google.gson.Gson JSON = new com.google.gson.GsonBuilder().setPrettyPrinting().create();

   private static final class Board { java.util.List<QuestDefinition67> quests = new java.util.ArrayList<>(); }
   private static Board empty() { return new Board(); }

   @Test void everyModeHasItsOwnBoard() {
      var ids = new HashSet<String>();
      var titles = new HashSet<String>();
      for (String mode : List.of("ITEM", "COBBLEMON", "WAIFU", "MIXED")) {
         var quests = QuestStarterPack17.quests(mode);
         for (String cycle : List.of("DAILY", "WEEKLY", "MONTHLY")) assertTrue(quests.stream().filter(q -> q.cycle.equals(cycle)).count() > 8, mode + cycle);
         for (var quest : quests) {
            assertTrue(ids.add(quest.id), quest.id);
            assertTrue(titles.add(mode + quest.title), quest.title);
            assertTrue(QuestCatalog12.TYPES.contains(quest.type), quest.type);
            for (var condition : quest.conditions) assertTrue(QuestFilters.keys(quest.type).contains(condition.key), quest.id);
            if (mode.equals("ITEM") || mode.equals("WAIFU")) {
               assertTrue(QuestCatalog12.vanillaObjective(quest.type), quest.id);
               assertTrue(quest.extraReward == null || !quest.extraReward.value.startsWith("cobblemon:"), quest.id);
            }
            if (mode.equals("ITEM") || mode.equals("COBBLEMON")) assertFalse(QuestCatalog12.companionObjective(quest.type), quest.id);
         }
      }
   }

   @Test void presetsPassTheEditorsRulesAndFitOneMessage() {
      var config = empty();
      QuestStarterPack17.merge(config.quests, 0);
      var editor = new QuestView67.Editor();
      editor.daily = new QuestView67.Cycle();
      editor.weekly = new QuestView67.Cycle();
      editor.monthly = new QuestView67.Cycle();
      editor.event = new QuestView67.Cycle();
      editor.quests = config.quests;
      assertEquals("", QuestEditorRules11.validate(editor));
      for (var quest : config.quests) {
         quest.rewardWishType = "GACHA";
         var before = JSON.toJson(quest);
         quest.sanitize(1);
         assertEquals(before, JSON.toJson(quest));
      }
      String json = JSON.toJson(editor);
      System.out.println("presets: " + config.quests.size() + " state " + QuestWire17.pack(json).length()
         + " save " + QuestWire17.pack("SAVE_EDITOR:" + Base64.getEncoder().encodeToString(json.getBytes(StandardCharsets.UTF_8))).length());
   }

   @Test void olderFilesKeepWhatWasChanged() {
      var config = empty();
      QuestStarterPack17.merge(config.quests, 0);
      config.quests.removeIf(q -> !q.mode.equals("COBBLEMON") || List.of("PULL", "TRAVEL").contains(q.type));
      config.quests.forEach(q -> q.mode = "");
      assertEquals(32, config.quests.size());
      var edited = config.quests.get(0);
      edited.target = 99;
      String deleted = config.quests.remove(5).id;
      QuestStarterPack17.merge(config.quests, 1);
      assertEquals("", edited.mode);
      assertEquals(99, edited.target);
      assertTrue(config.quests.stream().noneMatch(q -> q.id.equals(deleted)));
      assertEquals(QuestStarterPack17.quests().size() - 1, config.quests.size());
      assertTrue(config.quests.stream().allMatch(q -> q == edited || !q.mode.isEmpty()));
   }

   @Test void ownBoardsAreLeftAlone() {
      var config = empty();
      var own = new QuestDefinition67();
      own.id = "server:mine";
      config.quests.add(own);
      QuestStarterPack17.merge(config.quests, 1);
      assertTrue(config.quests.stream().allMatch(q -> q == own || !q.enabled));
   }

   private static QuestDefinition67 quest(String... filters) {
      var quest = new QuestDefinition67();
      quest.conditions = new java.util.ArrayList<>();
      for (int i = 0; i < filters.length; i += 3) {
         var condition = new QuestDefinition67.Condition();
         condition.key = filters[i];
         condition.operator = filters[i + 1];
         condition.value = filters[i + 2];
         quest.conditions.add(condition);
      }
      return quest;
   }

   @Test void filters() {
      assertTrue(QuestFilters.matches(quest(), Map.of()));
      var oak = quest("BLOCK", "EQUALS", "oak_log", "BLOCK", "EQUALS", "minecraft:birch_log");
      assertTrue(QuestFilters.matches(oak, Map.of("BLOCK", "minecraft:birch_log")));
      assertTrue(QuestFilters.matches(oak, Map.of("BLOCK", "minecraft:oak_log")));
      assertFalse(QuestFilters.matches(oak, Map.of("BLOCK", "minecraft:stone")));
      assertFalse(QuestFilters.matches(oak, Map.of()));
      var lucky = quest("RARITY", "AT_LEAST", "EPIC", "BANNER", "EQUALS", "a");
      assertTrue(QuestFilters.matches(lucky, Map.of("RARITY", "LEGENDARY", "BANNER", "a")));
      assertFalse(QuestFilters.matches(lucky, Map.of("RARITY", "RARE", "BANNER", "a")));
      assertFalse(QuestFilters.matches(lucky, Map.of("RARITY", "EPIC", "BANNER", "b")));
      assertTrue(QuestFilters.matches(quest("MOB", "CONTAINS", "zombie"), Map.of("MOB", "minecraft:zombie_villager")));
   }
}
