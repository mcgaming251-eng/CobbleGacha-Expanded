package com.cobbleserverutils.economy;

import com.google.gson.*;
import java.nio.file.*;
import java.lang.reflect.*;
import java.util.*;

/** Server-authoritative, loader-neutral access policy. Never trusts a client admin flag. */
public final class ModPermissions {
    public static final String PREFIX="cobblegacha.";
    public static final List<String> NODES=List.of("banners.view","banners.create","banners.edit","banners.delete","banners.rotation","banners.backgrounds","banners.balance","banners.simulate","events.manage","shop.edit","quests.edit","loot.edit","rankings.manage","economy.manage","machines.manage","pity.edit","rewards.edit","network.view","settings.manage","logs.view","permissions.manage");
    private static final Gson JSON=new GsonBuilder().setPrettyPrinting().create();
    public static final class Assignment {public List<String> roles=new ArrayList<>();public Map<String,Boolean> permissions=new TreeMap<>();}
    public static final class Config {
        public String _help="Server-local Minecraft permissions. Assign online players or UUIDs with /cobblegacha permissions role <player> <role>. Edit roles below, then run /cobblegacha permissions reload. LuckPerms nodes use cobblegacha.<node>. Level 4 operators retain recovery access. Web accounts are separate.";
        public String _precedence="Level 4 recovery > explicit LuckPerms result > local player override > role rules (deny wins) > level 2 operator default. No permissions are granted to ordinary players by default.";
        public List<String> availablePermissions=new ArrayList<>(NODES.stream().map(n->PREFIX+n).toList());
        public boolean operatorDefaults=true;
        public Map<String,Map<String,Boolean>> roles=new TreeMap<>();
        public Map<String,Assignment> players=new TreeMap<>();
        public Config(){
            roles.put("banner_editor",grants("banners.view","banners.create","banners.edit","banners.backgrounds","banners.simulate"));
            roles.put("shop_manager",grants("shop.edit","banners.view","banners.balance"));
            roles.put("quest_manager",grants("quests.edit"));
            roles.put("machine_manager",grants("machines.manage"));
            roles.put("moderator",grants("banners.view","banners.rotation","rankings.manage"));
            roles.put("manager",grants(NODES.stream().filter(n->!n.equals("permissions.manage")).toArray(String[]::new)));
        }
    }
    private static Map<String,Boolean> grants(String...nodes){var out=new TreeMap<String,Boolean>();for(String n:nodes)out.put(PREFIX+n,true);return out;}
    private static Path file=Path.of("config/cobblegacha/permissions.json");
    private static volatile Config config;
    private static volatile boolean failed;
    private ModPermissions(){}
    public static synchronized void init(){if(config==null&&!failed)try{reload();}catch(Exception ex){failed=true;System.getLogger("CobbleGacha/Permissions").log(System.Logger.Level.ERROR,"Cannot load permissions; delegated access disabled. Repair permissions.json and reload. Original file preserved.",ex);}}
    public static synchronized void reload()throws Exception{
        Config next;
        if(Files.exists(file)){if(Files.size(file)>2_000_000)throw new IllegalArgumentException("Permissions file is too large");next=JSON.fromJson(Files.readString(file),Config.class);}
        else {next=new Config();validate(next);write(next);}
        validate(next);config=next;failed=false;
    }
    public static void validate(Config c){
        if(c==null||c.roles==null||c.players==null)throw new IllegalArgumentException("roles and players must be objects");
        for(var role:c.roles.entrySet()){if(!role.getKey().matches("[a-z0-9_-]{1,40}")||role.getKey().equals("none"))throw new IllegalArgumentException("Invalid role name");validateRules(role.getValue());}
        for(var p:c.players.entrySet()){UUID.fromString(p.getKey());var a=p.getValue();if(a==null||a.roles==null||a.permissions==null)throw new IllegalArgumentException("Invalid player assignment");for(String r:a.roles)if(!c.roles.containsKey(r))throw new IllegalArgumentException("Unknown role: "+r);validateRules(a.permissions);}
    }
    private static void validateRules(Map<String,Boolean> rules){if(rules==null)throw new IllegalArgumentException("Permissions must be an object");for(var e:rules.entrySet())if(e.getValue()==null||!validNode(e.getKey(),true))throw new IllegalArgumentException("Unknown permission: "+e.getKey());}
    public static boolean validNode(String node,boolean wildcard){if(node==null)return false;if(wildcard&&(node.equals(PREFIX+"*")||node.equals("*")))return true;if(wildcard&&node.endsWith(".*"))return NODES.stream().anyMatch(n->(PREFIX+n).startsWith(node.substring(0,node.length()-1)));return node.startsWith(PREFIX)&&NODES.contains(node.substring(PREFIX.length()));}
    private static Boolean rule(Map<String,Boolean> rules,String node){if(rules.containsKey(node))return rules.get(node);for(int i=node.lastIndexOf('.');i>0;i=node.lastIndexOf('.',i-1)){String key=node.substring(0,i)+".*";if(rules.containsKey(key))return rules.get(key);}return rules.get("*");}
    public static boolean decide(Config c,UUID id,int op,String node,Boolean external){
        if(!validNode(node,false))return false;
        if(op>=4)return true;
        if(external!=null)return external;
        if(c==null)return false;
        var a=id==null?null:c.players.get(id.toString());Boolean granted=null;
        if(a!=null){Boolean explicit=rule(a.permissions,node);if(explicit!=null)return explicit;for(String role:a.roles){Boolean value=rule(c.roles.getOrDefault(role,Map.of()),node);if(Boolean.FALSE.equals(value))return false;if(Boolean.TRUE.equals(value))granted=true;}}
        return Boolean.TRUE.equals(granted)||(c.operatorDefaults&&op>=2&&!node.equals(PREFIX+"permissions.manage"));
    }
    private static Object invoke(Object object,String...names){for(String n:names)try{return object.getClass().getMethod(n).invoke(object);}catch(ReflectiveOperationException ignored){}return null;}
    public static UUID uuid(Object subject){if(subject==null)return null;Object id=invoke(subject,"getUUID","method_5667");if(id instanceof UUID u)return u;Object player=invoke(subject,"getPlayer","method_44023","getEntity","method_9228");if(player!=null&&player!=subject)return uuid(player);return null;}
    private static boolean vanilla(Object subject,int level){if(subject==null)return false;for(String n:List.of("hasPermissions","method_5687","hasPermission","method_9259"))try{return Boolean.TRUE.equals(subject.getClass().getMethod(n,int.class).invoke(subject,level));}catch(ReflectiveOperationException ignored){}return false;}
    private static int op(Object subject){return vanilla(subject,4)?4:vanilla(subject,2)?2:0;}
    /** Query the public LuckPerms interfaces, using active player contexts. No optional API is linked at class load. */
    private static Boolean luckPerms(UUID id,String node){
        if(id==null)return null;
        try{
            Object api=Class.forName("net.luckperms.api.LuckPermsProvider").getMethod("get").invoke(null);
            Object manager=Class.forName("net.luckperms.api.LuckPerms").getMethod("getUserManager").invoke(api);
            Object user=Class.forName("net.luckperms.api.model.user.UserManager").getMethod("getUser",UUID.class).invoke(manager,id);if(user==null)return false;
            Object cached=Class.forName("net.luckperms.api.model.PermissionHolder").getMethod("getCachedData").invoke(user);
            Object data=Class.forName("net.luckperms.api.cacheddata.CachedDataManager").getMethod("getPermissionData").invoke(cached);
            String value=String.valueOf(Class.forName("net.luckperms.api.cacheddata.CachedPermissionData").getMethod("checkPermission",String.class).invoke(data,node));
            return value.equals("TRUE")?true:value.equals("FALSE")?false:null;
        }catch(ClassNotFoundException absent){return null;}catch(Exception error){return false;}
    }
    public static boolean has(Object subject,String node){init();String full=node.startsWith(PREFIX)?node:PREFIX+node;UUID id=uuid(subject);return decide(failed?null:config,id,op(subject),full,luckPerms(id,full));}
    public static void require(Object subject,String node){if(!has(subject,node))throw new SecurityException("Missing permission: "+PREFIX+node);}
    public static boolean editor(Object subject){for(String node:NODES)if(!node.equals("permissions.manage")&&has(subject,node))return true;return false;}
    /** Replacement for legacy level-2 checks at a category-specific boundary. */
    public static boolean check(Object subject,int level,String node){return level==2?(node.equals("editor")?editor(subject):node.equals("bank")?bank(subject):has(subject,node)):vanilla(subject,level);}
    public static boolean bank(Object subject){return has(subject,"economy.manage")||has(subject,"rankings.manage")||has(subject,"network.view");}
    public static void bankCommand(Object subject,boolean admin){if(admin)require(subject,"economy.manage");}
    public static boolean clientLevel(Object subject,int level){return true;} // Only used after the server-sent admin flag in Gallery32.
    public static String bannerPermission(String action){return switch(action.toUpperCase(Locale.ROOT)){
        case "CATALOG","DETAIL","SEARCH"->"banners.view";
        case "CREATE","CREATEFULL","DUPLICATE"->"banners.create";
        case "SAVE","SAVEFULL"->"banners.edit";
        case "DELETE"->"banners.delete";
        case "START","STOP","SCHEDULE","AUTOCONFIG","AUTOSAVE"->"banners.rotation";
        case "PITYCONFIG","PITYSAVE"->"pity.edit";
        case "DAILYCONFIG","DAILYSAVE"->"rewards.edit";
        default->null;};}
    public static boolean banner(Object subject,String payload){String action=payload.split("\\|",2)[0];String node=bannerPermission(action);return node!=null&&(has(subject,node)||(node.equals("banners.view")&&List.of("banners.create","banners.edit","banners.delete","banners.rotation","banners.balance","banners.backgrounds").stream().anyMatch(n->has(subject,n))));}
    public static void bankRequest(Object subject,Object request){try{Class<?> c=request.getClass();if(!c.getField("admin").getBoolean(request))return;String action=(String)c.getField("action").get(request);require(subject,switch(action){case "STATUS"->"network.view";case "LEADERBOARD"->"rankings.manage";default->"economy.manage";});}catch(ReflectiveOperationException e){throw new SecurityException("Invalid bank permissions request",e);}}
    public static synchronized void assign(UUID target,String kind,String key,Boolean value)throws Exception{
        init();if(failed||config==null)throw new IllegalStateException("Repair permissions.json before editing assignments");
        Config next=JSON.fromJson(JSON.toJson(config),Config.class);Assignment a=next.players.computeIfAbsent(target.toString(),x->new Assignment());
        if(kind.equals("role")){if(!key.equals("none")&&!next.roles.containsKey(key))throw new IllegalArgumentException("Unknown role: "+key);a.roles.clear();if(!key.equals("none"))a.roles.add(key);}
        else {if(!validNode(key,true))throw new IllegalArgumentException("Unknown permission: "+key);if(value==null)a.permissions.remove(key);else a.permissions.put(key,value);}
        if(a.roles.isEmpty()&&a.permissions.isEmpty())next.players.remove(target.toString());validate(next);write(next);config=next;
    }
    private static void write(Config c)throws Exception{Files.createDirectories(file.getParent());Path tmp=Files.createTempFile(file.getParent(),"permissions-",".tmp");try{Files.writeString(tmp,JSON.toJson(c));Files.move(tmp,file,StandardCopyOption.ATOMIC_MOVE,StandardCopyOption.REPLACE_EXISTING);}finally{Files.deleteIfExists(tmp);}}
    public static Set<String> roles(){init();return config==null?Set.of():Set.copyOf(config.roles.keySet());}
    public static String describe(UUID id){init();if(config==null)return "Permissions unavailable";var a=config.players.get(id.toString());return a==null?"No local roles or overrides":JSON.toJson(a);}
}
