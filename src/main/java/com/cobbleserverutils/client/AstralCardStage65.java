package com.cobbleserverutils.client;
import java.util.List;
/** Replaces the legacy capsule stage only while displaying the new reward cards. */
public final class AstralCardStage65 {
 public static boolean render(Object screen,Object gui){
  try{
   if(!"REVEAL".equals(String.valueOf(RevealExperience63.field(screen,"phase"))))return false;
   List<?> results=(List<?>)RevealExperience63.field(screen,"revealResults");
   if(results.size()>1)CardUnboxing65.multi(screen,gui);
   else CardUnboxing65.single(screen,gui,((Number)CardUnboxing63.call(screen,new String[]{"capsuleX"})).intValue(),0,1f);
   return true;
  }catch(Exception e){System.err.println("[CobbleGacha] Card stage fallback: "+e);return false;}
 }
}
