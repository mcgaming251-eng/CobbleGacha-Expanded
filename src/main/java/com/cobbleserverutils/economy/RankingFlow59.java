package com.cobbleserverutils.economy;
/** Pure client protocol rules. A late packet may update data, never revert a newer setting. */
public final class RankingFlow59 {
 public record Version(boolean enabled,long revision){}
 public static Version accept(Version current,Version incoming){return incoming.revision()>current.revision()?incoming:current;}
 public static boolean applies(long response,long pending){return response!=0&&response==pending;}
 public static boolean expired(boolean waiting,long sentAt,long now){return waiting&&now-sentAt>=15000;}
}
