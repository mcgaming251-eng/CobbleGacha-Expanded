package com.cobbleserverutils.quest;

import com.cobbleserverutils.economy.ShopModel67;
import com.google.gson.Gson;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

public final class QuestDefinition67 {
   public String id = "";
   public boolean enabled = true;
   public String cycle = "DAILY";
   public String type = "CAPTURE";
   public String title = "NEW QUEST";
   public String description = "Complete the objective.";
   public int target = 1;
   public int weight = 100;
   public ShopModel67.Offer extraReward;
   public int rewardWishes;
   public int rewardWishlight;
   public int rewardWishprism;
   public int rewardWishstone;
   public List<QuestDefinition67.Condition> conditions = new ArrayList<>();
   public String rewardWishType;

   public QuestDefinition67 copy() {
      QuestDefinition67 var1 = new QuestDefinition67();
      var1.id = this.id;
      var1.enabled = this.enabled;
      var1.cycle = this.cycle;
      var1.type = this.type;
      var1.title = this.title;
      var1.description = this.description;
      var1.target = this.target;
      var1.weight = this.weight;
      var1.extraReward = this.extraReward == null ? null : (ShopModel67.Offer)new Gson().fromJson(new Gson().toJson(this.extraReward), ShopModel67.Offer.class);
      var1.rewardWishstone = this.rewardWishstone;
      QuestWish52.copy(var1, this);
      var1.rewardWishes = this.rewardWishes;
      var1.rewardWishlight = this.rewardWishlight;
      var1.rewardWishprism = this.rewardWishprism;
      var1.conditions = new ArrayList<>();
      if (this.conditions != null) {
         for (QuestDefinition67.Condition var3 : this.conditions) {
            var1.conditions.add(var3 == null ? new QuestDefinition67.Condition() : var3.copy());
         }
      }

      return var1;
   }

   public void sanitize(int var1) {
      QuestWish52.type(this, QuestWish52.kind(this));
      this.id = cleanId(this.id, var1);
      this.cycle = normalizeChoice(this.cycle, Set.of("DAILY", "WEEKLY", "MONTHLY", "EVENT"), "DAILY");
      this.type = normalizeChoice(this.type, QuestCatalog12.TYPES, "CAPTURE");
      if (this.title == null || this.title.isBlank()) {
         this.title = this.autoTitle();
      }

      this.title = trim(this.title, 72);
      if (this.description == null) {
         this.description = "";
      }

      this.description = trim(this.description, 120);
      this.target = Math.max(1, Math.min(1000000, this.target));
      this.weight = Math.max(1, Math.min(1000000, this.weight));
      if (this.conditions == null) {
         this.conditions = new ArrayList<>();
      }

      this.conditions.removeIf(var0 -> var0 == null);

      for (QuestDefinition67.Condition var3 : this.conditions) {
         var3.sanitize();
      }

      if (this.conditions.size() > 16) {
         this.conditions = new ArrayList<>(this.conditions.subList(0, 16));
      }
   }

   public String autoTitle() {
      if (!"CAPTURE".equalsIgnoreCase(this.type)) {
         return "QUEST";
      } else if (this.conditions != null && !this.conditions.isEmpty()) {
         if (this.conditions.size() == 1) {
            QuestDefinition67.Condition var1 = this.conditions.get(0);
            if (var1 != null) {
               String var2 = upper(var1.key);
               String var3 = safe(var1.value);
               if ("LABEL".equals(var2) && !var3.isBlank()) {
                  return "CATCH " + article(var3) + " " + var3.toUpperCase(Locale.ROOT);
               }

               if ("SPECIES".equals(var2) && !var3.isBlank()) {
                  return "CATCH " + this.target + " " + var3.toUpperCase(Locale.ROOT);
               }

               if ("TYPE".equals(var2) && !var3.isBlank()) {
                  return "CATCH " + this.target + " " + var3.toUpperCase(Locale.ROOT) + " POKEMON";
               }

               if ("SHINY".equals(var2) && truthy(var3)) {
                  return "CATCH " + this.target + " SHINY POKEMON";
               }
            }
         }

         return "CATCH " + this.target + " MATCHING POKEMON";
      } else {
         return "CATCH " + this.target + " POKEMON";
      }
   }

   public static List<QuestDefinition67> defaults() {
      ArrayList var0 = new ArrayList();
      QuestDefinition67 var1 = new QuestDefinition67();
      var1.id = "cobblegacha:catch_2_pokemon";
      var1.cycle = "DAILY";
      var1.type = "CAPTURE";
      var1.title = "CATCH 2 POKEMON";
      var1.description = "Catch any 2 Pokemon.";
      var1.target = 2;
      var1.weight = 100;
      var0.add(var1);
      QuestDefinition67 var2 = new QuestDefinition67();
      var2.id = "cobblegacha:catch_legendary";
      var2.cycle = "WEEKLY";
      var2.type = "CAPTURE";
      var2.title = "CATCH A LEGENDARY";
      var2.description = "Catch any Legendary Pokemon.";
      var2.target = 1;
      var2.weight = 100;
      QuestDefinition67.Condition var3 = new QuestDefinition67.Condition();
      var3.key = "LABEL";
      var3.operator = "CONTAINS";
      var3.value = "legendary";
      var2.conditions.add(var3);
      var0.add(var2);
      return var0;
   }

   private static String cleanId(String var0, int var1) {
      String var2 = safe(var0).trim().toLowerCase(Locale.ROOT).replace(' ', '_');
      StringBuilder var3 = new StringBuilder();

      for (int var4 = 0; var4 < var2.length(); var4++) {
         char var5 = var2.charAt(var4);
         if (var5 >= 'a' && var5 <= 'z' || var5 >= '0' && var5 <= '9' || var5 == '_' || var5 == '-' || var5 == ':' || var5 == '/' || var5 == '.') {
            var3.append(var5);
         }
      }

      if (var3.length() == 0) {
         var3.append("cobblegacha:quest_").append(Math.max(1, var1));
      }

      if (var3.indexOf(":") < 0) {
         var3.insert(0, "cobblegacha:");
      }

      return trim(var3.toString(), 96);
   }

   private static String normalizeChoice(String var0, Set<String> var1, String var2) {
      String var3 = upper(var0);
      return var1.contains(var3) ? var3 : var2;
   }

   private static String article(String var0) {
      if (var0 != null && !var0.isBlank()) {
         char var1 = Character.toLowerCase(var0.charAt(0));
         return "aeiou".indexOf(var1) >= 0 ? "AN" : "A";
      } else {
         return "A";
      }
   }

   private static String trim(String var0, int var1) {
      return var0.length() <= var1 ? var0 : var0.substring(0, var1);
   }

   private static String safe(String var0) {
      return var0 == null ? "" : var0;
   }

   private static String upper(String var0) {
      return safe(var0).trim().toUpperCase(Locale.ROOT);
   }

   private static boolean truthy(String var0) {
      String var1 = safe(var0).trim().toLowerCase(Locale.ROOT);
      return var1.equals("true") || var1.equals("yes") || var1.equals("1");
   }

   public static final class Condition {
      public String key = "LABEL";
      public String operator = "CONTAINS";
      public String value = "legendary";

      public QuestDefinition67.Condition copy() {
         QuestDefinition67.Condition var1 = new QuestDefinition67.Condition();
         var1.key = this.key;
         var1.operator = this.operator;
         var1.value = this.value;
         return var1;
      }

      void sanitize() {
         LinkedHashSet var1 = new LinkedHashSet<>(List.of("SPECIES", "TYPE", "LABEL", "SHINY", "MIN_LEVEL", "MAX_LEVEL", "FORM", "ASPECT"));
         this.key = QuestDefinition67.normalizeChoice(this.key, var1, "LABEL");
         this.operator = QuestDefinition67.upper(this.operator);
         if (this.key.equals("MIN_LEVEL")) {
            this.operator = "AT_LEAST";
         } else if (this.key.equals("MAX_LEVEL")) {
            this.operator = "AT_MOST";
         } else if (this.key.equals("SHINY")) {
            this.operator = "EQUALS";
         } else if (!this.operator.equals("EQUALS") && !this.operator.equals("CONTAINS")) {
            this.operator = "CONTAINS";
         }

         if (this.value == null) {
            this.value = "";
         }

         this.value = QuestDefinition67.trim(this.value.trim(), 80);
         if (this.key.equals("SHINY") && this.value.isBlank()) {
            this.value = "true";
         }

         if ((this.key.equals("MIN_LEVEL") || this.key.equals("MAX_LEVEL")) && this.value.isBlank()) {
            this.value = "1";
         }
      }
   }
}
