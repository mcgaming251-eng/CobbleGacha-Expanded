package com.cobbleserverutils.loot;
import java.nio.charset.StandardCharsets;import java.util.*;
/** Opt-out defaults: deterministic identities, installed once, never resurrect deleted rules. */
public final class ChestLootPresets57 {
 public static List<ChestLoot55.Rule> rules(){var out=new ArrayList<ChestLoot55.Rule>();
  out.add(rule("wish","Explorer's Wish","desejo_de_arceus",2.5,1,1));
  out.add(rule("light","Wishlight Cache","wishlight",18,1,3));
  out.add(rule("prism","Wishprism Discovery","wishprism",3,1,1));
  out.add(rule("potential","Rare Potential Prism","iv_prism",0.2,1,1));return out;
 }
 static ChestLoot55.Rule rule(String key,String name,String item,double chance,int min,int max){var r=new ChestLoot55.Rule();r.id=UUID.nameUUIDFromBytes(("cobblegacha:loot-preset57/"+key).getBytes(StandardCharsets.UTF_8)).toString();r.name=name;r.item="cobbleserverutils:"+item;r.scope="ALL_CHESTS";r.chance=chance;r.min=min;r.max=max;return r;}
 public static int addMissing(ChestLoot55.Config config){var ids=new HashSet<String>();for(var r:config.rules)ids.add(r.id);int n=0;for(var r:rules())if(ids.add(r.id)&&config.rules.size()<64){config.rules.add(r);n++;}config.presetRevision=1;return n;}
 public static ChestLoot55.Config fresh(){var c=new ChestLoot55.Config();c.enabled=true;addMissing(c);return c;}
 public static ChestLoot55.Config upgrade(ChestLoot55.Config c){if(c.presetRevision<1)addMissing(c);return c;}
}
