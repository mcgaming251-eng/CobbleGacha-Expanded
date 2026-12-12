package com.cobbleserverutils.quest;

import com.cobbleserverutils.platform.loader.ModInitializer;

public final class QuestBootstrap implements ModInitializer {
   public void onInitialize() {
      QuestFrameworkConfig.loadOrCreate();
      QuestTestService67.register();
      if (com.cobbleserverutils.platform.loader.PlatformLoader.getInstance().isModLoaded("cobblemon")) {
         CobblemonQuestEvents.register();
      }
      QuestAvailability.Snapshot var1 = QuestAvailability.refresh();
      QuestIntegrationManager.register(new FtbQuestBackend());
      QuestIntegrationManager.initializeAvailable();
      QuestCycleManager.CycleSnapshot var2 = QuestCycleManager.daily();
      QuestCycleManager.CycleSnapshot var3 = QuestCycleManager.weekly();
      System.out
         .println(
            "[CobbleGacha] Quest rotations: daily "
               + var2.selectedQuestIds().size()
               + "/"
               + var2.requestedCount()
               + " from "
               + var2.configuredPoolSize()
               + " configured; weekly "
               + var3.selectedQuestIds().size()
               + "/"
               + var3.requestedCount()
               + " from "
               + var3.configuredPoolSize()
               + " configured."
         );
      System.out
         .println(
            "[CobbleGacha] Custom quest board enabled; optional backend status: "
               + var1.shortStatus()
               + " (FTB Quests="
               + var1.ftbQuests()
               + ", Cobblemon Quests Reloaded="
               + var1.cobblemonQuestsReloaded()
               + ")"
         );
   }
}
