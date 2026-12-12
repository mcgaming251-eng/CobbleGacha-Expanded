package com.cobbleserverutils.economy;
import java.util.*;import java.nio.file.*;
/** Disk-only report reader. Corrupt records are skipped, never repaired or overwritten. */
public final class BankReportStore52 {
 public record Snapshot(List<BankServer52.Row> rows,int skipped){}
 public static Snapshot read(Path bank,Map<UUID,ShopModel67.Wallet> live,Map<String,String> names)throws Exception{
  Map<UUID,BankServer52.Row> all=new HashMap<>();int invalid=0;
  var shared=BankStore67.snapshot(bank);
  if(shared!=null){
   for(var entry:shared.entrySet())try{
    UUID id=entry.getKey();
    all.put(id,BankServer52.row(id,names.getOrDefault(id.toString(),id.toString().substring(0,8)),BankStore67.decode(entry.getValue().json())));
   }catch(RuntimeException bad){invalid++;}
  }else{
   for(Path file:BankStore67.localPaths(bank))try{
    UUID id=UUID.fromString(file.getFileName().toString().substring(0,36));if(live.containsKey(id))continue;
    all.put(id,BankServer52.row(id,names.getOrDefault(id.toString(),id.toString().substring(0,8)),BankStore67.read(file)));
   }catch(Exception bad){invalid++;}
  }
  live.forEach((id,w)->all.putIfAbsent(id,BankServer52.row(id,names.getOrDefault(id.toString(),id.toString().substring(0,8)),w)));
  return new Snapshot(new ArrayList<>(all.values()),invalid);
 }
}
