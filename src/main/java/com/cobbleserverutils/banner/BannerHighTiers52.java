package com.cobbleserverutils.banner;
import com.cobbleserverutils.GachaPools;import com.cobblemon.mod.common.api.pokemon.PokemonSpecies;import com.cobblemon.mod.common.pokemon.Species;import java.util.*;
/** Uses complete effective inherited tiers for rolls, reward previews and editor drafts. */
public final class BannerHighTiers52 {
 public static List<?> select(List<?> original,int index,String tier){var result=resolve(original,index,tier);com.cobbleserverutils.economy.LuckStats53.candidates(result,index,tier);return result;}
 public static List<?> viewer(List<?> original,int index){String tier=original==GachaPools.INSTANCE.getRare()?"rare":original==GachaPools.INSTANCE.getEpic()?"epic":original==GachaPools.INSTANCE.getUltra()?"ultra":original==GachaPools.INSTANCE.getLegendary()?"legendary":"";return resolve(original,index,tier);}
 public static String tierKey(String tier){return switch(tier==null?"":tier.toLowerCase(Locale.ROOT)){case "r"->"rare";case "e"->"epic";case "u"->"ultra";case "l"->"legendary";default->tier==null?"":tier.toLowerCase(Locale.ROOT);};}
 static List<?> resolve(List<?> original,int index,String tier){tier=tierKey(tier);if(!List.of("rare","epic","ultra","legendary").contains(tier))return BannerTestRuntime.filterPoolForBanner(original,index);
  var b=BannerTestRuntime.byIndex(index);if(b==null)return original;var props=com.cobbleserverutils.economy.WishTypes27.properties();String prefix="banner."+b.id+".";
  if(Boolean.parseBoolean(props.getProperty(prefix+"customPools","false")))return BannerTestRuntime.filterPoolForBanner(original,index);
  String value=BannerPools54.assignment(props,BannerPools54.defaults(),b.id,tier);if(value==null)return BannerTestRuntime.filterPoolForBanner(original,index);
  if(value.isBlank())return List.of();List<Species> result=new ArrayList<>();for(String id:value.split(",")){var s=PokemonSpecies.getByName(id.trim().replace("cobblemon:",""));if(s!=null&&!result.contains(s))result.add(s);}return result.isEmpty()?BannerTestRuntime.filterPoolForBanner(original,index):result;
 }
 public static Properties editor(Properties actual,String id){
  return BannerPools54.editorProperties(actual,BannerPools54.defaults(),id,tier->{var b=BannerTestRuntime.byId(id);if(b==null)return "";
   List<?> original=switch(tier){case "rare"->GachaPools.INSTANCE.getRare();case "epic"->GachaPools.INSTANCE.getEpic();case "ultra"->GachaPools.INSTANCE.getUltra();case "legendary"->GachaPools.INSTANCE.getLegendary();default->List.of();};List<String> ids=new ArrayList<>();for(Object obj:resolve(original,b.index,tier))if(obj instanceof Species species)ids.add(species.getResourceIdentifier().toString());return String.join(",",ids);
  });
 }
}
