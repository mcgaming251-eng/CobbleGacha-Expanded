package com.cobbleserverutils.client;
/** One bounded music voice, stopped when the pack screen closes or becomes idle. */
public final class DeckAudio48 {
 static Object owner,sound;static long started;static boolean groove;
 public static void phase(Object screen,String phase){boolean active=screen!=null&&!"IDLE".equals(phase)&&PackClient46.selected(screen);
  if(!active){stop();return;}long now=System.nanoTime();boolean pack=PackOpening45.stickerPack(screen);
  if(screen!=owner||pack!=groove||now-started>=(pack?30_000_000_000L:24_000_000_000L)){stop();owner=screen;groove=pack;started=now;try{sound=pack ? WishAudio63.packMusic() : WishHud30.invoke(WishAudio63.class,"play","pack_music48",true,.35f);}catch(RuntimeException ignored){}}
 }
 public static void stop(){if(sound!=null)try{WishHud30.invoke(WishAudio63.class,"stop",sound);}catch(RuntimeException ignored){}sound=null;owner=null;}
 public static void swipe(){try{WishHud30.invoke(WishAudio63.class,"play","pack_swipe48",false,.35f);}catch(RuntimeException ignored){}}
}


