package com.cobbleserverutils.quest;

import com.cobbleserverutils.economy.ShopModel67;
import java.util.ArrayList;
import java.util.List;

public final class QuestView67 {
   private QuestView67() {
   }

   public static final class Cycle {
      public long startsAtEpochMs;
      public long endsAtEpochMs;
      public boolean enabled = true;
      public int questsPerCycle = 1;
      public int resetHourUtc;
      public int resetDay = 1;
      public String seedSalt = "cobblegacha";
   }

   public static final class Editor {
      public int monthlyWishBudget = 30;
      public String resetToken = "";
      public boolean enabled = true;
      public QuestView67.Cycle daily = new QuestView67.Cycle();
      public QuestView67.Cycle weekly = new QuestView67.Cycle();
      public QuestView67.Cycle monthly = new QuestView67.Cycle();
      public QuestView67.Cycle event = new QuestView67.Cycle();
      public List<QuestDefinition67> quests = new ArrayList<>();
      public String configPath = "config/cobblegacha/cobblegacha-quests.json";
   }

   public static final class Quest {
      public String id = "";
      public String cycle = "";
      public String title = "";
      public String description = "";
      public int progress;
      public int target = 1;
      public boolean complete;
      public boolean claimed;
      public String reward = "";
      public String type = "CAPTURE";
      public int rewardWishstone;
      public int rewardWishes;
      public int rewardWishlight;
      public int rewardWishprism;
      public ShopModel67.Offer extraReward;
      public long resetsAtEpochMs;
      public String rewardWishType;
   }

   public static final class State {
      public long serverEpochMs;
      public List<QuestView67.Quest> daily = new ArrayList<>();
      public List<QuestView67.Quest> weekly = new ArrayList<>();
      public List<QuestView67.Quest> monthly = new ArrayList<>();
      public List<QuestView67.Quest> event = new ArrayList<>();
      public boolean canEdit;
      public String editorMessage = "";
      public QuestView67.Editor editor;
   }
}
