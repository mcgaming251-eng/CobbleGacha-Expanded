package com.cobbleserverutils.loot;
import java.util.*;import java.util.function.Predicate;import com.google.gson.*;
/** Additive loot policy. Probability is per rule per table generation, not item weight. */
public final class ChestLoot55 {
 public static final Gson JSON=new Gson();
 public static final class Config {public int schema=1,presetRevision;public boolean enabled=false;public List<Rule> rules=new ArrayList<>();}
 public static final class Rule {public String id=UUID.randomUUID().toString(),name="New chest reward",item="cobbleserverutils:desejo_de_arceus",scope="TABLES";public boolean enabled=true;public double chance=5;public int min=1,max=1;public List<String> tables=new ArrayList<>();}
 public static final class Request {public String action="OPEN",revision="",search="chests/";public int page,slots=27;public String table="RANDOM";public long sequence;public Config config;}
 public static final class Reply {public Config config;public String revision="",message="";public List<String> tables=new ArrayList<>();public int page,total;public long sequence;public boolean busy;public LootSimulation57.Result simulation;}
 public static boolean id(String s){return s!=null&&s.length()<=128&&s.matches("[a-z0-9_.-]+:[a-z0-9/._-]+");}
 public static final Set<String> detectedChests=java.util.concurrent.ConcurrentHashMap.newKeySet();
 public static boolean chest(String table){if(detectedChests.contains(table))return true;int colon=table.indexOf(':');String path=table.substring(colon+1);return path.startsWith("chests/")||path.contains("/chests/");}
 public static boolean matches(Rule r,String table){return r.enabled&&com.cobbleserverutils.mode.ModeRules.item(r.item)&&(r.scope.equals("ALL_CHESTS")?chest(table):r.tables.contains(table));}
 public static Config copy(Config c){return JSON.fromJson(JSON.toJson(c),Config.class);}
 public static Config validate(Config c,Predicate<String> itemExists,Predicate<String> tableExists){
  if(c==null||c.schema!=1||c.rules==null||c.rules.size()>64)throw new IllegalArgumentException("Invalid chest loot configuration (maximum 64 rules)");Set<String> ids=new HashSet<>();
  for(Rule r:c.rules){if(r==null||r.id==null||!ids.add(UUID.fromString(r.id).toString())||r.name==null||r.name.isBlank()||r.name.length()>64||!id(r.item)||!itemExists.test(r.item)||r.item.equals("minecraft:air"))throw new IllegalArgumentException("Invalid or unknown reward item/rule");
   if(!Set.of("TABLES","ALL_CHESTS").contains(r.scope)||r.tables==null||r.tables.size()>8||new HashSet<>(r.tables).size()!=r.tables.size())throw new IllegalArgumentException("Choose up to eight different loot tables per rule");
   for(String table:r.tables)if(!id(table)||!tableExists.test(table))throw new IllegalArgumentException("Unknown loot table: "+table);
   if(r.enabled&&r.scope.equals("TABLES")&&r.tables.isEmpty())throw new IllegalArgumentException("Select a loot table, or disable the unfinished rule");
   if(!Double.isFinite(r.chance)||r.chance<0||r.chance>100||r.min<1||r.max<r.min||r.max>64)throw new IllegalArgumentException("Chance must be 0-100%; quantity must be 1-64, minimum <= maximum");
  }
  if(JSON.toJson(c).length()>24000)throw new IllegalArgumentException("Configuration too large; reduce rule targets");return copy(c);
 }
 public static JsonObject pool(Rule r){JsonObject pool=new JsonObject();pool.addProperty("rolls",1);JsonArray conditions=new JsonArray();JsonObject chance=new JsonObject();chance.addProperty("condition","minecraft:random_chance");chance.addProperty("chance",r.chance/100d);conditions.add(chance);pool.add("conditions",conditions);
  JsonObject item=new JsonObject();item.addProperty("type","minecraft:item");item.addProperty("name",r.item);JsonArray functions=new JsonArray();JsonObject count=new JsonObject();count.addProperty("function","minecraft:set_count");JsonObject range=new JsonObject();range.addProperty("type","minecraft:uniform");range.addProperty("min",r.min);range.addProperty("max",r.max);count.add("count",range);functions.add(count);item.add("functions",functions);JsonArray entries=new JsonArray();entries.add(item);pool.add("entries",entries);return pool;
 }
 public static int sample(Rule r,java.util.random.RandomGenerator random){return random.nextDouble()<r.chance/100d?random.nextInt(r.min,r.max+1):0;}
 public static List<String> search(Collection<String> ids,String query,int page){String q=query.toLowerCase(Locale.ROOT);return ids.stream().filter(s->s.toLowerCase(Locale.ROOT).contains(q)).sorted().skip(page*12L).limit(12).toList();}
 public static String revision(Config c){try{return java.util.HexFormat.of().formatHex(java.security.MessageDigest.getInstance("SHA-256").digest(JSON.toJson(c).getBytes(java.nio.charset.StandardCharsets.UTF_8)));}catch(Exception e){throw new IllegalStateException(e);}}
}
