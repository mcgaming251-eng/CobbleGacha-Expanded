package com.cobbleserverutils.machine;

import com.cobbleserverutils.economy.ModPermissions;
import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import net.minecraft.commands.*;
import net.minecraft.network.chat.Component;
import java.util.*;

/** Permission assignments require their own owner-level capability, never a general editor session. */
public final class PermissionCommands {
    private PermissionCommands(){}
    public static void register(CommandDispatcher<CommandSourceStack> dispatcher){
        ModPermissions.init();
        BannerReminders.register(dispatcher);
        var root=Commands.literal("permissions").requires(s->ModPermissions.has(s,"permissions.manage"));
        root.then(Commands.literal("list").executes(c->{c.getSource().sendSuccess(()->Component.literal("Roles: "+String.join(", ",new TreeSet<>(ModPermissions.roles()))+"\nNodes: "+String.join(", ",ModPermissions.NODES)),false);return 1;}));
        root.then(Commands.literal("reload").executes(c->{try{ModPermissions.reload();refresh(c.getSource());c.getSource().sendSuccess(()->Component.literal("CobbleGacha permissions reloaded."),false);return 1;}catch(Exception e){c.getSource().sendFailure(Component.literal("Permissions were not loaded: "+e.getMessage()));return 0;}}));
        root.then(Commands.literal("check").then(Commands.argument("player_or_uuid",StringArgumentType.word()).executes(c->{try{UUID id=target(c.getSource(),StringArgumentType.getString(c,"player_or_uuid"));var p=c.getSource().getServer().getPlayerList().getPlayer(id);String effective=p==null?"Offline: local assignments shown; effective LuckPerms contexts require an online player.":"Allowed now: "+ModPermissions.NODES.stream().filter(n->ModPermissions.has(p,n)).toList();c.getSource().sendSuccess(()->Component.literal(id+"\n"+ModPermissions.describe(id)+"\n"+effective),false);return 1;}catch(Exception e){c.getSource().sendFailure(Component.literal(e.getMessage()));return 0;}})));
        for(String action:List.of("role","grant","deny","unset"))root.then(Commands.literal(action)
            .then(Commands.argument("player_or_uuid",StringArgumentType.word())
            .then(Commands.argument(action.equals("role")?"role":"permission",StringArgumentType.word()).suggests((c,b)->{
                if(action.equals("role")){ModPermissions.roles().forEach(b::suggest);b.suggest("none");}else ModPermissions.NODES.forEach(n->b.suggest(ModPermissions.PREFIX+n));return b.buildFuture();
            }).executes(c->{try{
                // Recheck when executing, including an already-open command tree.
                ModPermissions.require(c.getSource(),"permissions.manage");
                UUID id=target(c.getSource(),StringArgumentType.getString(c,"player_or_uuid"));
                String key=StringArgumentType.getString(c,action.equals("role")?"role":"permission");
                ModPermissions.assign(id,action,key,action.equals("unset")?null:!action.equals("deny"));
                System.getLogger("CobbleGacha/Permissions").log(System.Logger.Level.INFO,c.getSource().getTextName()+" changed "+id+" "+action+" "+key);
                refresh(c.getSource());c.getSource().sendSuccess(()->Component.literal("Saved "+action+" "+key+" for "+id+". Reopen the editor to refresh access."),true);return 1;
            }catch(Exception e){c.getSource().sendFailure(Component.literal(e.getMessage()));return 0;}}))));
        dispatcher.register(Commands.literal("cobblegacha").then(root)
            .then(Commands.literal("events").requires(s->ModPermissions.has(s,"events.manage")).executes(c->{var p=c.getSource().getPlayerOrException();var r=new MachineWire.Request();r.action="EVENT_LIST";EventManager.handle(p,r);return 1;}))
            .then(Commands.literal("simulate").requires(s->ModPermissions.has(s,"banners.simulate")).executes(c->{var p=c.getSource().getPlayerOrException();var r=new MachineWire.Request();r.action="SIM_OPEN";BannerSimulation.handle(p,r);return 1;})));
    }
    private static UUID target(CommandSourceStack source,String text){var p=source.getServer().getPlayerList().getPlayerByName(text);if(p!=null)return p.getUUID();try{return UUID.fromString(text);}catch(Exception e){throw new IllegalArgumentException("Use an online player's name or their UUID");}}
    private static void refresh(CommandSourceStack source){for(var p:source.getServer().getPlayerList().getPlayers()){source.getServer().getCommands().sendCommands(p);com.cobbleserverutils.economy.WishTypes27.sync(p);}}
    public static LiteralArgumentBuilder<CommandSourceStack> bannerNode(LiteralArgumentBuilder<CommandSourceStack> node,String label){
        String permission=switch(label){case "start","stop","extend","schedule","unschedule","standard","next"->"banners.rotation";case "reload"->"banners.edit";case "list","status"->"banners.view";default->null;};
        if(permission!=null)node.requires(s->ModPermissions.has(s,permission));return node;
    }
}
