package com.cobbleserverutils.economy;
import java.util.*;import java.nio.file.*;
/** Pure bank-only edit validation. Never consumes inventory items. */
public final class BankAdmin53 {
 public static ShopModel67.Wallet apply(Path file,Path auditDir,ShopModel67.Wallet original,String currency,String action,long amount,long expected,String token,String actor,String reason)throws Exception{
  if(reason==null||reason.isBlank()||reason.length()>120)throw new IllegalArgumentException("An audit reason is required");
  var json=new com.google.gson.Gson();var candidate=json.fromJson(json.toJson(original),ShopModel67.Wallet.class);long next=change(candidate,currency,action,amount,expected);
  UUID actionId=UUID.fromString(token);
  Path audit=auditDir.resolve(actionId+".json");if(!BankStore67.shared()&&Files.exists(audit))throw new IllegalArgumentException("This action was already submitted");
  var record=new LinkedHashMap<String,Object>();record.put("time",System.currentTimeMillis());record.put("actor",actor);record.put("wallet",file.getFileName().toString());record.put("currency",currency);record.put("action",action);record.put("before",expected);record.put("after",next);record.put("reason",reason);record.put("state","PREPARED");
  if(BankStore67.shared()){
   candidate.databaseRevision=original.databaseRevision;record.put("state","COMMITTED");
   BankStore67.writeAudited(file,candidate,actionId,json.toJson(record));return candidate;
  }
  BankStore67.atomic(audit,json.toJson(record));BankStore67.write(file,candidate);record.put("state","COMMITTED");try{BankStore67.atomic(audit,json.toJson(record));}catch(Exception ex){System.err.println("[CobbleGacha] Bank saved; audit completion failed: "+ex);}return candidate;
 }
 public static long change(ShopModel67.Wallet w,String currency,String action,long amount,long expected){
  if(!Arrays.asList(BankServer52.CURRENCIES).contains(currency)||!Set.of("SET","ADD","REMOVE").contains(action))throw new IllegalArgumentException("Invalid bank action");
  if(amount<0||amount>1_000_000_000L)throw new IllegalArgumentException("Amount must be 0 to 1,000,000,000");
  long old=value(w,currency);if(old!=expected)throw new IllegalArgumentException("Balance changed; refresh and review again");
  long next=switch(action){case "SET"->amount;case "ADD"->old+amount;default->old-amount;};
  if(next<0||next>1_000_000_000L)throw new IllegalArgumentException("Insufficient bank balance or balance limit");
  switch(currency){case "GACHA"->w.wishes=next;case "SOLAR"->w.solarWishes=next;case "LUNAR"->w.lunarWishes=next;case "VERDANT"->w.verdantWishes=next;case "WISHSTONE"->w.wishstone=next;case "WISHLIGHT"->w.wishlight=next;case "WISHPRISM"->w.wishprism=next;}return next;
 }
 public static long value(ShopModel67.Wallet w,String c){return switch(c){case "GACHA"->w.wishes;case "SOLAR"->w.solarWishes;case "LUNAR"->w.lunarWishes;case "VERDANT"->w.verdantWishes;case "WISHSTONE"->w.wishstone;case "WISHLIGHT"->w.wishlight;case "WISHPRISM"->w.wishprism;default->throw new IllegalArgumentException("Invalid currency");};}
}
