package com.cobbleserverutils.client;
/** Pure sequential deck timing, independent of gameplay reward granting. */
public final class DeckProgress48 {
 public static final long FLIP=600_000_000L,SLIDE=480_000_000L;
 public final int count;public int index;public long flipped,sliding;
 public DeckProgress48(int count){this.count=Math.max(1,count);}
 public void tick(long now){if(sliding!=0&&now-sliding>=SLIDE){index++;flipped=0;sliding=0;}}
 public int advance(long now){tick(now);if(sliding!=0)return 0;if(flipped==0){flipped=now;return 1;}if(now-flipped<FLIP)return 0;if(index+1==count)return 3;sliding=now;return 2;}
 public double flip(long now){return flipped==0?0:Math.max(0,Math.min(1,(now-flipped)/(double)FLIP));}
 public double slide(long now){return sliding==0?0:Math.max(0,Math.min(1,(now-sliding)/(double)SLIDE));}
 public String label(long now){return flipped==0?"FLIP CARD":flip(now)<1?"REVEALING...":index+1==count?"CONTINUE":"NEXT CARD";}
}
