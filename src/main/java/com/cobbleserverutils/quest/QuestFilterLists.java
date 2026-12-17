package com.cobbleserverutils.quest;

import com.cobbleserverutils.banner.BannerEditorHooks;
import com.cobbleserverutils.mode.CompanionRewards;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.item.BlockItem;

/** What the quest editor offers for each filter. Pokemon filters stay in their own class, which needs Cobblemon. */
final class QuestFilterLists {
   static final String CUSTOM = "CUSTOM VALUE...";

   private QuestFilterLists() {}

   static List<String> values(QuestDefinition67 quest, QuestDefinition67.Condition condition) {
      if (QuestFilters.POKEMON.contains(condition.key)) return QuestFilterOptions13.values(quest, condition);
      if (condition.key.equals("WAY")) return QuestFilters.WAYS;
      if (condition.key.equals("RARITY")) return QuestFilters.RARITIES;
      var found = new ArrayList<String>();
      found.add(CUSTOM);
      found.addAll(switch (condition.key) {
         case "BLOCK" -> names(BuiltInRegistries.BLOCK.keySet().stream());
         case "ITEM" -> names(BuiltInRegistries.ITEM.entrySet().stream().filter(entry -> switch (quest.type) {
            case "PLACE_BLOCK" -> entry.getValue() instanceof BlockItem;
            case "EAT_FOOD" -> entry.getValue().components().has(DataComponents.FOOD);
            default -> true;
         }).map(entry -> entry.getKey().location()));
         case "MOB" -> names(BuiltInRegistries.ENTITY_TYPE.entrySet().stream()
            .filter(entry -> entry.getValue().getCategory() != MobCategory.MISC || entry.getKey().location().getPath().matches("villager|iron_golem|snow_golem"))
            .map(entry -> entry.getKey().location()));
         case "COMPANION" -> names(BuiltInRegistries.ENTITY_TYPE.keySet().stream().filter(id -> CompanionRewards.PROVIDERS.contains(id.getNamespace())));
         case "BANNER" -> BannerEditorHooks.bannerIds();
         default -> List.<String>of();
      });
      return found;
   }

   private static List<String> names(java.util.stream.Stream<ResourceLocation> ids) { return ids.map(ResourceLocation::toString).sorted().toList(); }

   /** A filter's name on the button; what it stands for is in the help. */
   static String name(String key) {
      return switch (key) {
         case "MIN_LEVEL" -> "Lowest level";
         case "MAX_LEVEL" -> "Highest level";
         default -> key.charAt(0) + key.substring(1).toLowerCase(Locale.ROOT);
      };
   }

   static String operator(String operator) {
      return switch (operator) {
         case "EQUALS" -> "is";
         case "CONTAINS" -> "contains";
         case "AT_LEAST" -> "at least";
         case "AT_MOST" -> "at most";
         default -> operator.toLowerCase(Locale.ROOT);
      };
   }

   static String[] help(String key) {
      return switch (key) {
         case "BLOCK" -> new String[]{"Only this block counts.", "Use CONTAINS for a group, such as \"_log\".", "Blocks of other mods work too."};
         case "ITEM" -> new String[]{"Only this item counts.", "Use CONTAINS for a group, such as \"_sword\".", "Items of other mods work too."};
         case "MOB" -> new String[]{"Only this mob counts.", "Use CONTAINS for a group, such as \"zombie\".", "Mobs of other mods work too."};
         case "WAY" -> new String[]{"Only distance travelled this way counts.", "Ride covers horses, pigs and striders.", "Glide is flying with an elytra."};
         case "RARITY" -> new String[]{"The wish must be this rarity or better."};
         case "BANNER" -> new String[]{"Only wishes on this banner count."};
         case "COMPANION" -> new String[]{"Only this companion counts."};
         default -> QuestFilters.POKEMON.contains(key) ? QuestFilterOptions13.help(key)
            : new String[]{"EQUALS matches the entire value.", "CONTAINS matches part of the value.", "Matching ignores upper/lower case."};
      };
   }

   static List<String> search(List<String> options, String text) {
      String wanted = text.toLowerCase(Locale.ROOT);
      return options.stream().filter(option -> option.equals(CUSTOM) || option.toLowerCase(Locale.ROOT).contains(wanted)).toList();
   }
}
