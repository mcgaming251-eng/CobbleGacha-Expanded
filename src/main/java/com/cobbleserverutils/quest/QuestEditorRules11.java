package com.cobbleserverutils.quest;

import com.cobbleserverutils.economy.ShopModel67;
import java.util.HashSet;
import java.util.Set;

public final class QuestEditorRules11 {
   public static String validate(QuestView67.Editor var0) {
      if (var0 == null || var0.quests == null || var0.daily == null || var0.weekly == null) {
         return "MISSING QUEST CONFIG";
      } else if (var0.monthly != null && var0.event != null) {
         if (!var0.event.enabled
            || !var0.quests.stream().anyMatch(var0x -> var0x != null && var0x.enabled && "EVENT".equals(var0x.cycle))
            || var0.event.startsAtEpochMs > 0L && var0.event.endsAtEpochMs > var0.event.startsAtEpochMs) {
            if (var0.monthlyWishBudget >= 30 && var0.monthlyWishBudget <= 240) {
               if (var0.quests.size() > QuestCatalog12.MOST) {
                  return "MAXIMUM " + QuestCatalog12.MOST + " QUESTS";
               } else {
                  HashSet var1 = new HashSet();

                  for (QuestDefinition67 var3 : var0.quests) {
                     if (var3 != null && var3.id != null && var3.id.matches("[a-z0-9_.-]+:[a-z0-9_./-]+") && var3.id.length() <= 96) {
                        if (!var1.add(var3.id)) {
                           return "DUPLICATE QUEST ID: " + var3.id;
                        }

                        if (var3.title != null && !var3.title.isBlank() && var3.title.length() <= 72) {
                           if (var3.description != null && var3.description.length() <= 120) {
                              if (var3.cycle != null
                                 && Set.of("DAILY", "WEEKLY", "MONTHLY", "EVENT").contains(var3.cycle)
                                 && QuestCatalog12.TYPES.contains(var3.type == null ? "" : var3.type)) {
                                 if (var3.target >= 1 && var3.target <= 1000000 && var3.weight >= 1 && var3.weight <= 1000000) {
                                    if (var3.conditions != null && var3.conditions.size() <= 16) {
                                       if (var3.rewardWishstone >= 0
                                          && var3.rewardWishstone <= 10000
                                          && var3.rewardWishes >= 0
                                          && var3.rewardWishes <= 10000
                                          && var3.rewardWishlight >= 0
                                          && var3.rewardWishlight <= 10000
                                          && var3.rewardWishprism >= 0
                                          && var3.rewardWishprism <= 10000) {
                                          if (var3.mode != null && !var3.mode.isEmpty() && !QuestCatalog12.MODES.contains(var3.mode)) {
                                             return "UNKNOWN GACHA MODE FOR " + var3.id;
                                          }

                                          if (var3.extraReward != null) {
                                             try {
                                                ShopModel67.validate(var3.extraReward);
                                             } catch (Exception var9) {
                                                return "REWARD: " + var9.getMessage();
                                             }
                                          }

                                          int var4 = 1;
                                          int var5 = 100;

                                          for (QuestDefinition67.Condition var7 : var3.conditions) {
                                             if (var7 != null
                                                && var7.key != null
                                                && QuestFilters.keys(var3.type).contains(var7.key)) {
                                                if (var7.value != null && !var7.value.isBlank() && var7.value.length() <= 80) {
                                                   if (!var7.key.equals("MIN_LEVEL") && !var7.key.equals("MAX_LEVEL")) {
                                                      continue;
                                                   }

                                                   try {
                                                      int var8 = Integer.parseInt(var7.value);
                                                      if (var8 >= 1 && var8 <= 100) {
                                                         if (var7.key.equals("MIN_LEVEL")) {
                                                            var4 = Math.max(var4, var8);
                                                         } else {
                                                            var5 = Math.min(var5, var8);
                                                         }
                                                         continue;
                                                      }

                                                      return "LEVEL FILTER MUST BE 1-100";
                                                   } catch (NumberFormatException var10) {
                                                      return "LEVEL FILTER MUST BE A NUMBER";
                                                   }
                                                }

                                                return "SET A CONDITION VALUE FOR " + var3.id;
                                             }

                                             return "\"" + var3.title + "\" HAS A FILTER ITS OBJECTIVE CANNOT USE";
                                          }

                                          if (var4 > var5) {
                                             return "MINIMUM LEVEL EXCEEDS MAXIMUM FOR " + var3.id;
                                          }
                                          continue;
                                       }

                                       return "REWARD AMOUNTS MUST BE 0-10000";
                                    }

                                    return "MAXIMUM 16 CONDITIONS PER QUEST";
                                 }

                                 return "TARGET AND WEIGHT MUST BE 1-1000000";
                              }

                              return "INVALID QUEST CYCLE OR EVENT";
                           }

                           return "DESCRIPTION MUST BE AT MOST 120 CHARACTERS";
                        }

                        return "QUEST TITLE MUST BE 1-72 CHARACTERS";
                     }

                     return "QUEST ID MUST BE A UNIQUE namespace:name";
                  }

                  return "";
               }
            } else {
               return "BUDGET MUST BE 30-240";
            }
         } else {
            return "SET EVENT START AND END (END MUST FOLLOW START)";
         }
      } else {
         return "MISSING MONTHLY / EVENT CONFIG";
      }
   }
}
