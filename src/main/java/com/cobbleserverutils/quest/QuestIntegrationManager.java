package com.cobbleserverutils.quest;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Optional;

public final class QuestIntegrationManager {
   private static final Map<String, QuestBackend> BACKENDS = new LinkedHashMap<>();

   private QuestIntegrationManager() {
   }

   public static synchronized void register(QuestBackend var0) {
      if (var0 != null && var0.id() != null && !var0.id().isBlank()) {
         BACKENDS.put(var0.id(), var0);
      } else {
         throw new IllegalArgumentException("Quest backend must have an id");
      }
   }

   public static synchronized Optional<QuestBackend> backend(String var0) {
      return Optional.ofNullable(BACKENDS.get(var0));
   }

   public static synchronized void initializeAvailable() {
      for (QuestBackend var1 : BACKENDS.values()) {
         if (var1.available()) {
            var1.initialize();
         }
      }
   }
}
