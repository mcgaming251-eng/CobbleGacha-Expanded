package machinetest;
import com.cobbleserverutils.economy.ModPermissions;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.*;
import java.nio.file.*;
import java.util.*;
public final class LuckPermsProbe {
    private static Object api,manager,user;
    private static void node(String key,boolean value)throws Exception{
        Object builder=Class.forName("net.luckperms.api.node.Node").getMethod("builder",String.class).invoke(null,key);
        Class<?> b=Class.forName("net.luckperms.api.node.NodeBuilder");b.getMethod("value",boolean.class).invoke(builder,value);Object node=b.getMethod("build").invoke(builder);
        Object data=Class.forName("net.luckperms.api.model.PermissionHolder").getMethod("data").invoke(user);
        Class.forName("net.luckperms.api.model.data.NodeMap").getMethod("add",Class.forName("net.luckperms.api.node.Node")).invoke(data,node);
        Object cached=Class.forName("net.luckperms.api.model.PermissionHolder").getMethod("getCachedData").invoke(user);Class.forName("net.luckperms.api.cacheddata.CachedDataManager").getMethod("invalidate").invoke(cached);
    }
    private static void check(boolean value,String why){if(!value)throw new AssertionError(why);}
    public static void run(MinecraftServer server)throws Exception{
        api=Class.forName("net.luckperms.api.LuckPermsProvider").getMethod("get").invoke(null);manager=Class.forName("net.luckperms.api.LuckPerms").getMethod("getUserManager").invoke(api);
        UUID id=UUID.randomUUID();var profile=new com.mojang.authlib.GameProfile(id,"LuckPermsMod");var p=new ServerPlayer(server,server.overworld(),profile,ClientInformation.createDefault());
        user=((java.util.concurrent.CompletableFuture<?>)Class.forName("net.luckperms.api.model.user.UserManager").getMethod("loadUser",UUID.class).invoke(manager,id)).get(20,java.util.concurrent.TimeUnit.SECONDS);
        Path file=Path.of("config/cobblegacha/permissions.json");String original=Files.readString(file);
        try{
            check(!p.hasPermissions(2)&&!ModPermissions.has(p,"banners.edit"),"LP ordinary player denied");
            node("cobblegacha.banners.edit",true);check(ModPermissions.has(p,"banners.edit"),"LP non-op edit grant");
            check(ModPermissions.has(p.createCommandSourceStack(),"banners.edit"),"LP command source UUID uses same grant");
            check(!ModPermissions.has(p,"shop.edit")&&!ModPermissions.has(p,"permissions.manage"),"LP grant isolated");
            ModPermissions.assign(id,"role","manager",true);node("cobblegacha.banners.edit",false);check(!ModPermissions.has(p,"banners.edit"),"LP deny overrides local manager role");
            node("cobblegacha.shop.edit",true);check(ModPermissions.has(p,"shop.edit"),"LP independent shop grant");
            node("cobblegacha.banners.*",true);node("cobblegacha.banners.delete",false);check(ModPermissions.has(p,"banners.create")&&!ModPermissions.has(p,"banners.delete"),"LP wildcard and exact denial");
            ModPermissions.assign(id,"role","none",true);check(!ModPermissions.has(p,"machines.manage"),"role removal visible with LP present");
            Files.writeString(Path.of("luckperms-result.txt"),"PASS: actual LuckPerms 5.4.140 API: non-op grants, command-source checks, unrelated denial, explicit denial over local role, independent shop access, wildcard with exact denial, immediate local role removal.\n");
        }finally{Files.writeString(file,original);ModPermissions.reload();}
    }
}
