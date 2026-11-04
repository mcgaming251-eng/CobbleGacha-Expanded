package com.cobbleserverutils.quest;

public interface QuestBackend {
   String id();

   String displayName();

   boolean available();

   void initialize();
}
