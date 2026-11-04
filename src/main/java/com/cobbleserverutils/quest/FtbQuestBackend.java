package com.cobbleserverutils.quest;

import java.lang.reflect.Method;
import java.util.Collection;

public final class FtbQuestBackend implements QuestBackend {
   private static final String API = "dev.ftb.mods.ftbquests.api.FTBQuestsAPI";
   private static final String CLIENT = "dev.ftb.mods.ftbquests.client.FTBQuestsClient";
   private volatile boolean initialized;
   private volatile boolean apiPresent;

   @Override
   public String id() {
      return "ftbquests";
   }

   @Override
   public String displayName() {
      return "FTB Quests";
   }

   @Override
   public boolean available() {
      return QuestAvailability.get().ftbQuests();
   }

   @Override
   public void initialize() {
      if (!this.initialized) {
         this.initialized = true;

         try {
            Class.forName("dev.ftb.mods.ftbquests.api.FTBQuestsAPI", false, FtbQuestBackend.class.getClassLoader());
            this.apiPresent = true;
            System.out.println("[CobbleGacha] FTB Quests API bridge detected and ready.");
         } catch (Throwable var2) {
            this.apiPresent = false;
            System.err.println("[CobbleGacha] FTB Quests is loaded but its public API was not found: " + var2);
         }
      }
   }

   public boolean apiPresent() {
      return this.apiPresent;
   }

   public boolean openQuestBookClient() {
      if (!this.available()) {
         return false;
      } else {
         try {
            Class var1 = Class.forName("dev.ftb.mods.ftbquests.client.FTBQuestsClient", true, FtbQuestBackend.class.getClassLoader());
            var1.getMethod("openGui").invoke(null);
            return true;
         } catch (Throwable var2) {
            return false;
         }
      }
   }

   public FtbQuestBackend.Validation validateClient(Collection<String> var1) {
      int var2 = 0;
      int var3 = 0;
      if (var1 != null) {
         for (String var5 : var1) {
            if (var5 != null && !var5.isBlank()) {
               var2++;
               if (this.questExistsClient(var5)) {
                  var3++;
               }
            }
         }
      }

      return new FtbQuestBackend.Validation(var3, var2, Math.max(0, var2 - var3));
   }

   public boolean questExistsClient(String var1) {
      if (this.available() && var1 != null && !var1.isBlank()) {
         try {
            Class var2 = Class.forName("dev.ftb.mods.ftbquests.client.FTBQuestsClient", false, FtbQuestBackend.class.getClassLoader());
            Object var3 = var2.getMethod("getClientQuestFile").invoke(null);
            return questExistsInFile(var3, var1);
         } catch (Throwable var4) {
            return false;
         }
      } else {
         return false;
      }
   }

   public boolean questExists(String var1, boolean var2) {
      return var2 ? this.questExistsClient(var1) : false;
   }

   private static boolean questExistsInFile(Object var0, String var1) throws Exception {
      if (var0 == null) {
         return false;
      } else {
         String var2 = var1.trim();
         Long var3 = parseQuestId(var2);
         if (var3 != null) {
            for (Method var7 : var0.getClass().getMethods()) {
               if (var7.getName().equals("getQuest") && var7.getParameterCount() == 1) {
                  Class var8 = var7.getParameterTypes()[0];
                  if (var8 == long.class || var8 == Long.class) {
                     return var7.invoke(var0, var3) != null;
                  }
               }
            }
         }

         try {
            Method var14 = var0.getClass().getMethod("getID", String.class);
            if (var14.invoke(var0, var2) instanceof Number var16) {
               long var17 = var16.longValue();

               for (Method var12 : var0.getClass().getMethods()) {
                  if (var12.getName().equals("getQuest")
                     && var12.getParameterCount() == 1
                     && (var12.getParameterTypes()[0] == long.class || var12.getParameterTypes()[0] == Long.class)) {
                     return var12.invoke(var0, var17) != null;
                  }
               }
            }
         } catch (NoSuchMethodException var13) {
         }

         return false;
      }
   }

   private static Long parseQuestId(String var0) {
      String var1 = var0.trim();
      if (var1.startsWith("0x") || var1.startsWith("0X")) {
         var1 = var1.substring(2);
      }

      if (!var1.matches("[0-9a-fA-F]{1,16}")) {
         return null;
      } else {
         try {
            return Long.parseUnsignedLong(var1, 16);
         } catch (NumberFormatException var3) {
            return null;
         }
      }
   }

   public record Validation(int resolved, int total, int invalid) {
   }
}
