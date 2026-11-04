package com.cobbleserverutils.banner;
import java.util.*;import java.io.*;
/** Pure policy shared by inherited resolution and explicit administrator repair. */
public final class BannerPools54 {
 private static final Properties DEFAULTS=load();
 static Properties load(){Properties p=new Properties();try(var in=BannerPools54.class.getResourceAsStream("/defaults/cobblegacha/cobbleserverutils-banners.properties")){if(in==null)throw new IllegalStateException("Bundled banner defaults missing");p.load(new InputStreamReader(in,java.nio.charset.StandardCharsets.UTF_8));return p;}catch(IOException e){throw new IllegalStateException(e);}}
 public static Properties defaults(){Properties p=new Properties();p.putAll(DEFAULTS);return p;}
 public static String assignment(Properties actual,Properties defaults,String id,String tier){String prefix="banner."+id+".",key=prefix+"pokemon."+tier;
  if(actual.containsKey(key))return actual.getProperty(key);
  if(Boolean.parseBoolean(actual.getProperty(prefix+"customPools","false"))||id.equals("standard"))return null;
  return defaults.getProperty(key);
 }
 public static Properties editorProperties(Properties actual,Properties defaults,String id,java.util.function.Function<String,String> inherited){
  if(Boolean.parseBoolean(actual.getProperty("banner."+id+".customPools","false")))return actual;
  Properties out=new Properties();out.putAll(actual);for(String tier:List.of("common","rare","epic","ultra","legendary")){String key="banner."+id+".pokemon."+tier;if(out.containsKey(key))continue;String value=assignment(actual,defaults,id,tier);out.setProperty(key,value==null?inherited.apply(tier):value);}return out;
 }
 public static Properties repair(Properties actual,Properties defaults){Properties out=new Properties();out.putAll(actual);Set<String> known=new HashSet<>(Arrays.asList(defaults.getProperty("banner.order","").split(",")));
  for(String id:actual.getProperty("banner.order","").split(",")){if(id.equals("standard")||!known.contains(id)||!actual.containsKey("banner."+id+".name"))continue;String prefix="banner."+id+".";Set<String> allow=csv(out.getProperty(prefix+"pokemon",""));
   for(String tier:List.of("rare","epic","ultra")){String key=prefix+"pokemon."+tier;Set<String> current=csv(out.getProperty(key,""));if(current.isEmpty()||(tier.equals("rare")&&current.size()<4)){current.addAll(csv(defaults.getProperty(key,"")));if(!current.isEmpty()){out.setProperty(key,String.join(",",current));allow.addAll(current);}}}
   if(!allow.isEmpty())out.setProperty(prefix+"pokemon",String.join(",",allow));
  }return out;
 }
 static Set<String> csv(String value){Set<String> ids=new LinkedHashSet<>();for(String s:value.split(","))if(!s.isBlank())ids.add(s.trim());return ids;}
 public static Map<String,String> differences(Properties before,Properties after){Map<String,String> changes=new TreeMap<>();after.forEach((k,v)->{if(!Objects.equals(before.getProperty(k.toString()),v))changes.put(k.toString(),v.toString());});return changes;}
}
