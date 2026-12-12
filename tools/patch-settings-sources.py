"""Apply the loader-specific settings bindings to the admin preview sources."""
import argparse
from pathlib import Path


def update(path, changes):
    text = path.read_text(encoding="utf-8")
    for before, after in changes:
        if text.count(before) != 1:
            raise ValueError(f"Expected one match in {path}: {before[:80]}")
        text = text.replace(before, after)
    path.write_text(text, encoding="utf-8")


def integrate_auto_shop(root, fabric):
    path = root / "src/main/java/com/cobbleserverutils/economy/Economy67.java"
    player_id = "p.method_5667()" if fabric else "p.getUUID()"
    update(path, [
        ('        if(prismSettingsFile==null)throw new IllegalStateException("Potential Prism config is not loaded");',
         '        if (SettingsSync.shared("prism")) {\n            SettingsSync.save("prism", JSON.toJson(cfg));\n            return;\n        }\n        if(prismSettingsFile==null)throw new IllegalStateException("Potential Prism config is not loaded");'),

        ('    private static void saveAutoShop(AutoShopSettings incoming)throws Exception{',
         '''    static String autoShopSettingsJson() {
        return JSON.toJson(ShopDefaults86.settings());
    }

    static void applySharedAutoShop(String json) {
        AutoShopSettings settings = JSON.fromJson(json, AutoShopSettings.class);
        if (settings == null) throw new IllegalArgumentException("Missing shared auto shop settings");
        ShopDefaults86.configure(settings);
    }

    private static void saveAutoShop(AutoShopSettings incoming)throws Exception{'''),
        ('        if(autoShopFile==null)throw new IllegalStateException("Auto shop config is not loaded");',
         '''        if (SettingsSync.shared("auto-shop")) {
            SettingsSync.save("auto-shop", JSON.toJson(cfg));
            return;
        }
        if(autoShopFile==null)throw new IllegalStateException("Auto shop config is not loaded");'''),
        ('''            if(SettingsSync.shared("shop")&&Set.of("SAVE","DELETE","BUY").contains(r.action)
                    &&!r.nonce.startsWith(SettingsSync.revision("shop")+":")){''',
         '''            if(Set.of("SAVE","DELETE","BUY","AUTO_SAVE","RESET_LIMITS","PRISM_SAVE","IV").contains(r.action)
                    &&!r.nonce.startsWith(SettingsSync.shopRevisionPrefix())){'''),
        ('(SettingsSync.shared("shop")?SettingsSync.revision("shop")+":":"")+UUID.randomUUID()',
         'SettingsSync.shopRevisionPrefix()+UUID.randomUUID()'),
        ('"Shop offers: "+SettingsSync.scope("shop")',
         '"Shop offers: "+SettingsSync.scope("shop")+" / Auto shop: "+SettingsSync.scope("auto-shop")'),
        ('try{save(p,w);}catch(RuntimeException e){set(w,o.currency,oldBalance);ShopDefaults86.decrement(w,o,now);throw e;}',
         f'''try {{
            BankStore67.writePurchase(directory.resolve({player_id}+".json"), w);
        }} catch (Exception e) {{
            set(w,o.currency,oldBalance);
            ShopDefaults86.decrement(w,o,now);
            if (e instanceof IllegalArgumentException rejected) throw rejected;
            throw new IllegalStateException("Cannot save shop purchase", e);
        }}'''),
        ('Wallet w=wallet(p);ShopDefaults86.normalizeWeek(w,now);if(PotentialPrismRules25.normalizeUse(w,now))',
         'Wallet w=wallet(p);if(PotentialPrismRules25.normalizeUse(w,now))'),
        ('AutoShopSettings before=ShopDefaults86.settings();saveAutoShop(r.autoShop);String msg=',
         'AutoShopSettings before=ShopDefaults86.settings();saveAutoShop(r.autoShop);String msg=SettingsSync.shared("auto-shop")?"Auto shop settings saved for the network.":'),
    ])


def integrate(root, fabric):
    directory = root / "src/main/java/com/cobbleserverutils/economy"
    loader = "FabricLoader" if fabric else "PlatformLoader"
    dedicated = "net.minecraft.class_3176" if fabric else "net.minecraft.server.dedicated.DedicatedServer"
    players = "server.method_3760().method_14571()" if fabric else "server.getPlayerList().getPlayers()"
    update(directory / "Economy67.java", [
        ("            wallets.clear();tickets.clear();loadAutoShop();loadPrismSettings();loadShop();",
         f"""            wallets.clear();tickets.clear();loadAutoShop();loadPrismSettings();loadShop();
            NetworkSettings.attach(server);
            Rankings58.load();
            if(server instanceof {dedicated})SettingsSync.start(
                {loader}.getInstance().getConfigDir().resolve("cobblegacha"),server::execute,
                ()->BankServer52.broadcastRankings(server));"""),
        ("server->{BankStore67.stop();", "server->{SettingsSync.stop();BankStore67.stop();"),
        ("            Offer[] loaded=JSON.fromJson(Files.readString(shopFile),Offer[].class);",
         """            offers=decodeShop(Files.readString(shopFile));
        }
        atomic(shopFile,JSON.toJson(offers));
    }catch(Exception e){offers=new ArrayList<>();ServerUtils.INSTANCE.getLOGGER().error("Shop config invalid; custom shop offers disabled until corrected",e);}}

    static String shopSettingsJson(){return JSON.toJson(offers);}
    static void applySharedShop(String json){offers=decodeShop(json);}

    private static List<Offer> decodeShop(String json){
            List<Offer> result=new ArrayList<>();
            Offer[] loaded=JSON.fromJson(json,Offer[].class);"""),
        ("""if(!ids.add(o.id))throw new IllegalArgumentException("Duplicate offer ID");offers.add(o);
            }
        }
        atomic(shopFile,JSON.toJson(offers));
    }catch(Exception e){offers=new ArrayList<>();ServerUtils.INSTANCE.getLOGGER().error("Shop config invalid; custom shop offers disabled until corrected",e);}}""",
         """if(!ids.add(o.id))throw new IllegalArgumentException("Duplicate offer ID");result.add(o);
            }
            return result;
    }
    private static void saveShop(List<Offer> updated)throws Exception{
        String json=JSON.toJson(updated);
        if(SettingsSync.shared("shop"))SettingsSync.save("shop",json);
        else{atomic(shopFile,json);offers=updated;}
    }"""),
        ('            switch(r.action){', '''            if(SettingsSync.shared("shop")&&Set.of("SAVE","DELETE","BUY").contains(r.action)
                    &&!r.nonce.startsWith(SettingsSync.revision("shop")+":")){
                throw new IllegalArgumentException("Network shop changed. Reopen the shop and review the latest offers.");
            }
            switch(r.action){'''),
        ('atomic(shopFile,JSON.toJson(updated));offers=updated;send(p,"EDIT","Offer saved")',
         'saveShop(updated);send(p,"EDIT","Offer saved")'),
        ('atomic(shopFile,JSON.toJson(updated));offers=updated;send(p,"EDIT","Offer deleted")',
         'saveShop(updated);send(p,"EDIT","Offer deleted: "+SettingsSync.scope("shop"))'),
        ('s.message=message;', 's.message=mode.equals("EDIT")&&message.isEmpty()?"Shop offers: "+SettingsSync.scope("shop"):message;'),
        ('s.nonce=UUID.randomUUID().toString();', 's.nonce=(SettingsSync.shared("shop")?SettingsSync.revision("shop")+":":"")+UUID.randomUUID();'),
    ])
    integrate_auto_shop(root, fabric)
    update(directory / "BankServer52.java", [
        ("public boolean admin;public boolean leaderboardEnabled=true;", "public boolean admin;public boolean sharedRankings;public boolean leaderboardEnabled=true;"),
        ("s.admin=request.admin&&allowed;s.leaderboardEnabled=", "s.admin=request.admin&&allowed;s.sharedRankings=SettingsSync.shared(\"rankings\");s.leaderboardEnabled="),
        ('   try{BankStore67.atomic(bank.resolve("profiles52.json")',
         '   if(s.admin)s.message+=" Rankings: "+SettingsSync.scope("rankings")+".";\n   try{BankStore67.atomic(bank.resolve("profiles52.json")'),
        (f'''     for(var player:{players}){{
      try{{var state=settings(player,0);state.settingsOnly=true;send(player,state);}}
      catch(RuntimeException e){{System.getLogger("CobbleGacha/Admin").log(System.Logger.Level.WARNING,"Rankings saved but a client sync failed",e);}}
     }}''', '''     if(!SettingsSync.shared("rankings"))broadcastRankings(server);'''),
        (" private static CompletableFuture<?> webRequest(", f''' static void broadcastRankings(MinecraftServer server){{
  for(var player:{players}){{
   try{{var state=settings(player,0);state.settingsOnly=true;send(player,state);}}
   catch(RuntimeException e){{System.getLogger("CobbleGacha/Admin").log(System.Logger.Level.WARNING,"Could not update a rankings client",e);}}
  }}
 }}
 private static CompletableFuture<?> webRequest('''),
    ])


if __name__ == "__main__":
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("root", type=Path)
    parser.add_argument("--fabric", action="store_true")
    args = parser.parse_args()
    integrate(args.root, args.fabric)
