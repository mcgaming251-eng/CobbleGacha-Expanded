package machinetest;
import com.cobbleserverutils.economy.*;
import com.cobbleserverutils.banner.*;
import com.cobbleserverutils.machine.*;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.*;
import net.minecraft.server.network.*;
import net.minecraft.network.*;
import net.minecraft.network.protocol.PacketFlow;
import java.nio.file.*;
import java.util.*;
public final class PermissionProbe {
    private static int checks;
    private static void check(boolean value,String reason){checks++;if(!value)throw new AssertionError(reason);}
    private static void banner(ServerPlayer p,String action)throws Exception{var method=BannerEditorServerNet.class.getDeclaredMethod("process",Object.class,String.class);method.setAccessible(true);method.invoke(null,p,action);}
    public static void run(MinecraftServer server)throws Exception{
        var profile=new com.mojang.authlib.GameProfile(UUID.randomUUID(),"PermissionMod");var p=new ServerPlayer(server,server.overworld(),profile,ClientInformation.createDefault());
        p.connection=new ServerGamePacketListenerImpl(server,new Connection(PacketFlow.SERVERBOUND),p,CommonListenerCookie.createInitial(profile,false)){@Override public void send(net.minecraft.network.protocol.Packet<?> packet){}};
        Path policy=Path.of("config/cobblegacha/permissions.json");String oldPolicy=Files.readString(policy);
        var field=BannerTestRuntime.class.getDeclaredField("CONFIG_FILE");field.setAccessible(true);Path banners=(Path)field.get(null);String original=Files.readString(banners);
        Path shops=Path.of("config/cobblegacha/cobblegacha-shop.json");String oldShop=Files.exists(shops)?Files.readString(shops):null;
        try{
            check(!p.hasPermissions(2),"test moderator is not an operator");
            check(!ModPermissions.editor(p),"ordinary player has no editor capability");
            BannerEditorServerNet.authorize(p);banner(p,"CREATE");check(original.equals(Files.readString(banners)),"cached legacy authorization cannot bypass permissions");
            var dispatcher=server.getCommands().getDispatcher();var ownerNode=dispatcher.getRoot().getChild("cobblegacha").getChild("permissions");
            check(!ownerNode.canUse(p.createCommandSourceStack()),"ordinary players cannot assign permissions");
            check(ownerNode.canUse(server.createCommandSourceStack()),"console retains owner recovery access");
            ModPermissions.assign(p.getUUID(),"role","banner_editor",true);
            check(ModPermissions.editor(p)&&ModPermissions.has(p.createCommandSourceStack(),"banners.edit"),"non-op role works for player and command source");
            check(!ownerNode.canUse(p.createCommandSourceStack()),"banner editor cannot promote themselves");
            var root=dispatcher.getRoot().getChild("gachabanner");check(root.canUse(p.createCommandSourceStack()),"delegated user can enter editor command");
            check(!root.getChild("start").canUse(p.createCommandSourceStack()),"banner designer cannot schedule without rotation access");
            var ids=new HashSet<>(BannerTestRuntime.allBanners().stream().map(b->b.id).toList());banner(p,"CREATE");
            check(!original.equals(Files.readString(banners)),"delegated create changes real banner config");
            String created=BannerTestRuntime.allBanners().stream().map(b->b.id).filter(id->!ids.contains(id)).findFirst().orElseThrow();
            String afterCreate=Files.readString(banners);banner(p,"DELETE|"+created);check(afterCreate.equals(Files.readString(banners)),"create/edit role cannot delete banner");
            banner(p,"SAVE|"+created+"|rate=2.25");check(!afterCreate.equals(Files.readString(banners)),"delegated edit updates banner");
            ModPermissions.assign(p.getUUID(),"deny","cobblegacha.banners.edit",false);String beforeDenied=Files.readString(banners);banner(p,"SAVE|"+created+"|rate=3.25");check(beforeDenied.equals(Files.readString(banners)),"revocation takes effect in an existing editor session");
            ModPermissions.assign(p.getUUID(),"grant","cobblegacha.banners.delete",true);banner(p,"DELETE|"+created);check(BannerTestRuntime.byId(created)==null,"explicit delete grant works");
            var bank=new BankServer52.Request();bank.admin=true;
            for(String action:List.of("QUERY","SET","ADD","REMOVE","LEADERBOARD","STATUS")){bank.action=action;boolean denied=false;try{ModPermissions.bankRequest(p,bank);}catch(SecurityException expected){denied=true;}check(denied,"banner role cannot access bank action "+action);}
            ModPermissions.assign(p.getUUID(),"role","moderator",true);bank.action="LEADERBOARD";ModPermissions.bankRequest(p,bank);checks++;
            bank.action="ADD";boolean denied=false;try{ModPermissions.bankRequest(p,bank);}catch(SecurityException expected){denied=true;}check(denied,"rankings moderator cannot credit wallets");
            var open=new MachineWire.Request();open.action="MANAGER_LIST";var response=new java.util.concurrent.atomic.AtomicReference<MachineWire.View>();MachineWire.reply=(player,view)->response.set(view);MachineService.request(p,MachineWire.JSON.toJson(open));check(response.get()==null,"unauthorized machine request reveals no directory");
            ModPermissions.assign(p.getUUID(),"role","machine_manager",true);MachineService.request(p,MachineWire.JSON.toJson(open));check(response.get()!=null&&response.get().section.equals("MANAGER"),"non-op machine manager can view directory");
            check(!ModPermissions.has(p,"shop.edit")&&!ModPermissions.has(p,"quests.edit")&&!ModPermissions.has(p,"loot.edit")&&!ModPermissions.has(p,"pity.edit"),"machine access grants no other system");
            ModPermissions.assign(p.getUUID(),"role","shop_manager",true);
            check(ModPermissions.check(p,2,"shop.edit")&&!p.hasPermissions(2),"shop delegation grants only mod access");
            var offer=new ShopModel67.Offer();offer.id="permission_probe";offer.name="Permissions Test";offer.kind="ITEM";offer.value="minecraft:diamond";offer.currency="WISHLIGHT";offer.price=2;offer.quantity=1;
            var request=Economy67.class.getDeclaredMethod("request",ServerPlayer.class,String.class);request.setAccessible(true);request.invoke(null,p,"{\"action\":\"EDIT\"}");
            var ticketField=Economy67.class.getDeclaredField("tickets");ticketField.setAccessible(true);String nonce=(String)((Map<?,?>)ticketField.get(null)).get(p.getUUID());
            var json=new com.google.gson.JsonObject();json.addProperty("action","SAVE");json.addProperty("nonce",nonce);json.add("offer",Economy67.JSON.toJsonTree(offer));request.invoke(null,p,json.toString());
            check(Files.readString(shops).contains("permission_probe"),"delegated shop editor saves real offer");
            ModPermissions.assign(p.getUUID(),"role","banner_editor",true);request.invoke(null,p,"{\"action\":\"EDIT\"}");nonce=(String)((Map<?,?>)ticketField.get(null)).get(p.getUUID());json.addProperty("nonce",nonce);offer.price=999;json.add("offer",Economy67.JSON.toJsonTree(offer));String beforeShop=Files.readString(shops);request.invoke(null,p,json.toString());check(beforeShop.equals(Files.readString(shops)),"forged shop save from banner role is rejected");
            ModPermissions.reload();check(ModPermissions.has(p,"banners.create")&&!ModPermissions.has(p,"banners.edit"),"roles and explicit denial survive file reload");
            Files.writeString(Path.of("permissions-result.txt"),"PASS: "+checks+" live permission checks: non-op banner creation/editing, independent deletion, stale authorization/revocation, command access, owner protection, wallet/rankings separation, machine directory and shop saves, persistence.\n");
        }finally{Files.writeString(policy,oldPolicy);ModPermissions.reload();Files.writeString(banners,original);BannerTestRuntime.reload();if(oldShop!=null)Files.writeString(shops,oldShop);}
    }
}
