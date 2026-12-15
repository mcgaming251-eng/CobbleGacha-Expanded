package com.cobbleserverutils.client;
import com.cobbleserverutils.GachaStateS2C;
public final class PackClient46 {
 public static boolean selected(Object owner){try{int index=(Integer)WishHud30.get(owner,"cobbleBannerTest$selectedBanner");var settings=WishClient27.state.backgroundIndices.get(index);return settings!=null&&!"COSMIC".equals(settings.animation);}catch(RuntimeException ignored){return false;}}
 public static int mult(GachaStateS2C state,Object owner){return selected(owner)&&!AstralLoom.astral(owner)?5:state.getMultiPullCount();}
 public static int rarityColor(int ordinal){return new int[]{0xff9cacc2,0xff73ccff,0xffc3a0ff,0xffffd47a,0xffff718e}[Math.max(0,Math.min(4,ordinal))];}
 public static String rarity(int ordinal){return new String[]{"COMMON","RARE","EPIC","ULTRA","LEGENDARY"}[Math.max(0,Math.min(4,ordinal))];}
 public static String cardTexture(int rgb){for(int i=0;i<5;i++)if(rarityColor(i)==rgb)return "card47_back_"+i;return "card47_back_1";}
}
