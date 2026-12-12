package com.cobbleserverutils.economy;
import org.junit.jupiter.api.Test;
import java.util.*;
import static org.junit.jupiter.api.Assertions.*;
class ModPermissionsTest {
    final UUID player=UUID.randomUUID();
    boolean can(ModPermissions.Config c,int op,String n,Boolean external){return ModPermissions.decide(c,player,op,ModPermissions.PREFIX+n,external);}
    ModPermissions.Assignment assign(ModPermissions.Config c,String role){var a=new ModPermissions.Assignment();a.roles.add(role);c.players.put(player.toString(),a);return a;}
    @Test void ordinaryPlayersReceiveNoAdminAccess(){var c=new ModPermissions.Config();for(String n:ModPermissions.NODES)assertFalse(can(c,0,n,null),n);}
    @Test void bannerEditorCannotDeleteOrManageAnotherSystem(){var c=new ModPermissions.Config();assign(c,"banner_editor");for(String n:List.of("banners.view","banners.create","banners.edit","banners.backgrounds"))assertTrue(can(c,0,n,null));for(String n:List.of("banners.delete","shop.edit","economy.manage","permissions.manage","machines.manage"))assertFalse(can(c,0,n,null));}
    @Test void operatorCompatibilityAndOwnerRecovery(){var c=new ModPermissions.Config();for(String n:ModPermissions.NODES){assertEquals(!n.equals("permissions.manage"),can(c,2,n,null));assertTrue(can(c,4,n,false));}c.operatorDefaults=false;assertFalse(can(c,2,"banners.edit",null));assertTrue(can(null,4,"permissions.manage",false));}
    @Test void explicitDenyAndSpecificRules(){var c=new ModPermissions.Config();var a=assign(c,"manager");a.permissions.put("cobblegacha.banners.*",false);a.permissions.put("cobblegacha.banners.create",true);assertTrue(can(c,0,"banners.create",null));assertFalse(can(c,2,"banners.delete",null));assertTrue(can(c,0,"shop.edit",null));assertFalse(can(c,0,"permissions.manage",null));}
    @Test void roleDenialWinsAcrossMultipleRoles(){var c=new ModPermissions.Config();var a=assign(c,"manager");c.roles.put("no_money",Map.of("cobblegacha.economy.*",false));a.roles.add("no_money");assertFalse(can(c,2,"economy.manage",null));assertTrue(can(c,0,"banners.edit",null));}
    @Test void externalPermissionResultsRespectExplicitDenials(){var c=new ModPermissions.Config();assign(c,"manager");assertFalse(can(c,2,"shop.edit",false));assertTrue(can(c,0,"permissions.manage",true));assertTrue(can(c,0,"shop.edit",null));assertFalse(can(c,4,"not_a_node",true));}
    @Test void invalidConfigurationRejected(){var c=new ModPermissions.Config();c.players.put("player name",new ModPermissions.Assignment());assertThrows(IllegalArgumentException.class,()->ModPermissions.validate(c));c.players.clear();c.roles.put("bad",Map.of("minecraft.command.op",true));assertThrows(IllegalArgumentException.class,()->ModPermissions.validate(c));}
    @Test void eachBannerActionHasItsOwnCapability(){assertEquals("banners.create",ModPermissions.bannerPermission("CREATEFULL"));assertEquals("banners.edit",ModPermissions.bannerPermission("SAVEFULL"));assertEquals("banners.delete",ModPermissions.bannerPermission("DELETE"));assertEquals("banners.rotation",ModPermissions.bannerPermission("START"));assertEquals("pity.edit",ModPermissions.bannerPermission("PITYSAVE"));assertNull(ModPermissions.bannerPermission("UNKNOWN"));}
}
