package com.cobbleserverutils.quest;

import com.cobbleserverutils.client.UiStyle36;

/** Shared player-board geometry for drawing and hit-testing. */
public final class QuestLayout37 {
 private static int height=430;
 private QuestLayout37(){}
 public static int panelWidth(int classicMax,int available){return UiStyle36.modern()?Math.max(1,available):Math.min(classicMax,available);}
 public static int panelHeight(int classicMax,int available){height=UiStyle36.modern()?Math.max(1,available):Math.min(classicMax,available);return height;}
 public static int pageSize(){return UiStyle36.modern()?Math.max(1,Math.min(5,(height-175)/54)):5;}
 public static int rowStep(){return UiStyle36.modern()?Math.max(54,Math.min(100,(height-160)/pageSize())):54;}
 public static int rowHeight(){return UiStyle36.modern()?rowStep()-8:48;}
}
