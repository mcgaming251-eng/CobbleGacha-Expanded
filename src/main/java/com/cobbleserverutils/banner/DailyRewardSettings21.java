package com.cobbleserverutils.banner;

import com.cobbleserverutils.ConfigFiles56;
import com.cobbleserverutils.ItemReward;
import com.cobbleserverutils.Util;
import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ThreadLocalRandom;
import com.cobbleserverutils.platform.loader.PlatformLoader;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ItemLike;

public final class DailyRewardSettings21 {
   private static final Gson JSON = new GsonBuilder().setPrettyPrinting().create();
   private static final Path FILE = ConfigFiles56.relocate(ConfigFiles56.prepare(PlatformLoader.getInstance().getConfigDir()).resolve("cobblegacha-daily.json"));
   private static DailyRewardSettings21.Data data;

   private DailyRewardSettings21() {
   }

   public static synchronized boolean isEnabled() {
      ensureLoaded();
      return data.enabled;
   }

   public static synchronized List<DailyRewardSettings21.Reward> getRewards(List<ItemReward> var0) {
      ensureLoaded();
      return data.rewards != null && !data.rewards.isEmpty() ? copyAndSanitize(data.rewards) : defaults(var0);
   }

   public static synchronized boolean setEnabled(boolean var0) {
      ensureLoaded();
      data.enabled = var0;
      return persist();
   }

   public static synchronized boolean save(boolean var0, List<DailyRewardSettings21.Reward> var1) {
      ensureLoaded();
      List var2 = copyAndSanitize(var1);
      if (var0 && var2.isEmpty()) {
         return false;
      } else {
         for (DailyRewardSettings21.Reward var4 : (Iterable<DailyRewardSettings21.Reward>)(Iterable<?>)(Iterable<DailyRewardSettings21.Reward>)(Iterable<?>)var2) {
            if (Util.INSTANCE.resolveItem(var4.item) == null) {
               return false;
            }
         }

         data.enabled = var0;
         data.rewards = var2;
         return persist();
      }
   }

   public static synchronized ItemStack rollReward(List<ItemReward> var0) {
      List var1 = com.cobbleserverutils.mode.ModeRules.daily(getRewards(var0));
      ArrayList var2 = new ArrayList();
      ArrayList var3 = new ArrayList();
      long var4 = 0L;

      for (DailyRewardSettings21.Reward var7 : (Iterable<DailyRewardSettings21.Reward>)(Iterable<?>)(Iterable<DailyRewardSettings21.Reward>)(Iterable<?>)var1) {
         Item var8 = Util.INSTANCE.resolveItem(var7.item);
         if (var8 != null) {
            var2.add(var7);
            var3.add(var8);
            var4 += Math.max(1, var7.weight);
         }
      }

      if (!var2.isEmpty() && var4 > 0L) {
         long var15 = ThreadLocalRandom.current().nextLong(var4);
         int var16 = var2.size() - 1;
         long var9 = 0L;

         for (int var11 = 0; var11 < var2.size(); var11++) {
            var9 += Math.max(1, ((DailyRewardSettings21.Reward)var2.get(var11)).weight);
            if (var15 < var9) {
               var16 = var11;
               break;
            }
         }

         DailyRewardSettings21.Reward var17 = (DailyRewardSettings21.Reward)var2.get(var16);
         int var12 = Math.max(1, Math.min(64, var17.min));
         int var13 = Math.max(var12, Math.min(64, var17.max));
         int var14 = var13 > var12 ? ThreadLocalRandom.current().nextInt(var12, var13 + 1) : var12;
         return new ItemStack((ItemLike)var3.get(var16), var14);
      } else {
         return null;
      }
   }

   private static List<DailyRewardSettings21.Reward> defaults(List<ItemReward> var0) {
      ArrayList var1 = new ArrayList();
      if (var0 != null) {
         for (ItemReward var3 : var0) {
            if (var3 != null && var3.getItem() != null && !var3.getItem().isBlank()) {
               var1.add(new DailyRewardSettings21.Reward(var3.getItem(), var3.getMin(), var3.getMax(), 100));
            }
         }
      }

      return copyAndSanitize(var1);
   }

   private static List<DailyRewardSettings21.Reward> copyAndSanitize(List<DailyRewardSettings21.Reward> var0) {
      ArrayList var1 = new ArrayList();
      if (var0 == null) {
         return var1;
      } else {
         for (DailyRewardSettings21.Reward var3 : var0) {
            if (var3 != null && var3.item != null && !var3.item.isBlank()) {
               String var4 = var3.item.trim();
               int var5 = Math.max(1, Math.min(64, var3.min));
               int var6 = Math.max(var5, Math.min(64, var3.max));
               int var7 = Math.max(1, Math.min(1000, var3.weight));
               var1.add(new DailyRewardSettings21.Reward(var4, var5, var6, var7));
            }
         }

         return var1;
      }
   }

   private static void ensureLoaded() {
      if (data == null) {
         load();
      }
   }

   private static void load() {
      data = new DailyRewardSettings21.Data();

      try {
         if (Files.exists(FILE)) {
            DailyRewardSettings21.Data var0 = (DailyRewardSettings21.Data)JSON.fromJson(Files.readString(FILE), DailyRewardSettings21.Data.class);
            if (var0 != null) {
               data.enabled = var0.enabled;
               data.rewards = (List<DailyRewardSettings21.Reward>)(var0.rewards == null ? new ArrayList<>() : copyAndSanitize(var0.rewards));
            }
         } else {
            persist();
         }
      } catch (Exception var1) {
         data = new DailyRewardSettings21.Data();
         System.err.println("[CobbleGacha] Could not load daily reward settings; using defaults: " + var1);
      }
   }

   private static boolean persist() {
      try {
         Files.createDirectories(FILE.getParent());
         Path var0 = ConfigFiles56.relocate(FILE.resolveSibling(FILE.getFileName() + ".tmp"));
         Files.writeString(var0, JSON.toJson(data));

         try {
            Files.move(var0, FILE, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
         } catch (Exception var2) {
            Files.move(var0, FILE, StandardCopyOption.REPLACE_EXISTING);
         }

         return true;
      } catch (Exception var3) {
         System.err.println("[CobbleGacha] Could not save daily reward settings: " + var3);
         return false;
      }
   }

   private static final class Data {
      boolean enabled = true;
      List<DailyRewardSettings21.Reward> rewards = new ArrayList<>();
   }

   public static final class Reward {
      public String item = "minecraft:stone";
      public int min = 1;
      public int max = 1;
      public int weight = 100;

      public Reward() {
      }

      public Reward(String var1, int var2, int var3, int var4) {
         this.item = var1 == null ? "minecraft:stone" : var1;
         this.min = var2;
         this.max = var3;
         this.weight = var4;
      }
   }
}
