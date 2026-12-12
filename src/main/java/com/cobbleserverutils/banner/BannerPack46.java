package com.cobbleserverutils.banner;
import com.cobbleserverutils.economy.WishTypes27;
/** Server chooses the paid count from the active banner, never from a client-only label. */
public final class BannerPack46 {
 public static int normalize(int requested,boolean pack){return pack&&requested>1?5:requested;}
 public static int decodeAndSelect(int encoded){int count=BannerTestRuntime.decodeAndSelect(encoded);
  if (!com.cobbleserverutils.mode.GachaProfiles.usesPokemon()) return normalize(count,true);
  try{
  var field=BannerTestRuntime.class.getDeclaredField("SERVER_BANNER");field.setAccessible(true);int index=(Integer)((ThreadLocal<?>)field.get(null)).get();
  var banner=BannerTestRuntime.byIndex(index);return normalize(count,banner!=null&&"PACK".equals(Backgrounds39.read(WishTypes27.properties(),banner.id).animation));
 }catch(ReflectiveOperationException e){throw new IllegalStateException("Cannot resolve banner pack size",e);}}
}
