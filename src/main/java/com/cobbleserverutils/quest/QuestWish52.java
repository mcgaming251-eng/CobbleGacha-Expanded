package com.cobbleserverutils.quest;
import com.cobbleserverutils.economy.*;
import java.util.*;import java.util.function.Consumer;

/** Backward-compatible typed wish rewards, committed with the existing quest receipt. */
public final class QuestWish52 {
 public static WishKind27 kind(Object q){if(q==null)return WishKind27.GACHA;try{Object s=q.getClass().getField("rewardWishType").get(q);return WishKind27.parse(s==null?"GACHA":s.toString());}catch(ReflectiveOperationException ex){return WishKind27.GACHA;}}
 public static void type(Object q,WishKind27 k){try{q.getClass().getField("rewardWishType").set(q,k.name());}catch(ReflectiveOperationException e){throw new IllegalStateException(e);}}
 public static void copy(Object target,Object source){type(target,kind(source));}
 public static boolean grant(net.minecraft.server.level.ServerPlayer p,String receipt,int wishes,int light,int prism,int stone,ShopModel67.Offer extra,Object q){return Economy67.claimQuestTyped52(p,receipt,wishes,light,prism,stone,extra,Pity28.effective(Pity28.settings(),kind(q)));}
 /** receipt can be several, one on each line. They are saved together, or not at all when one was used before. */
 public static boolean commit(ShopModel67.Wallet w,String receipt,int wishes,int light,int prism,int stone,WishKind27 kind,Consumer<ShopModel67.Wallet> persist){
  if(w.questReceipts==null)w.questReceipts=new HashSet<>();List<String> receipts=List.of(receipt.split("\n"));if(receipts.stream().anyMatch(w.questReceipts::contains))return false;
  for(int n:new int[]{wishes,light,prism,stone})if(n<0||n>10000)throw new IllegalArgumentException("Invalid reward");
  long a=w.wishes,b=w.solarWishes,c=w.lunarWishes,d=w.verdantWishes,e=w.wishlight,f=w.wishprism,h=w.wishstone;
  long selected=switch(kind){case GACHA->a;case SOLAR->b;case LUNAR->c;case VERDANT->d;};
  if(selected+wishes>1_000_000_000L||e+light>1_000_000_000L||f+prism>1_000_000_000L||h+stone>1_000_000_000L)throw new IllegalArgumentException("Bank balance limit");
  try{switch(kind){case GACHA->w.wishes+=wishes;case SOLAR->w.solarWishes+=wishes;case LUNAR->w.lunarWishes+=wishes;case VERDANT->w.verdantWishes+=wishes;}w.wishlight+=light;w.wishprism+=prism;w.wishstone+=stone;w.questReceipts.addAll(receipts);persist.accept(w);return true;}
  catch(RuntimeException ex){w.wishes=a;w.solarWishes=b;w.lunarWishes=c;w.verdantWishes=d;w.wishlight=e;w.wishprism=f;w.wishstone=h;receipts.forEach(w.questReceipts::remove);throw ex;}
 }
}
