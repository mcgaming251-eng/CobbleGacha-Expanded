"""Apply the shared server-admin sources to a clean Fabric Alpha59 source tree."""
import argparse
from pathlib import Path
import shutil


def replace(path, edits):
    source = path.read_text(encoding="utf-8")
    for old, new in edits:
        if source.count(old) != 1:
            raise ValueError(f"Expected one match in {path}: {old[:80]}")
        source = source.replace(old, new)
    path.write_text(source, encoding="utf-8")


def integrate(root, fabric):
    economy = root / "src/main/java/com/cobbleserverutils/economy"
    uuid = "p.method_5667()" if fabric else "p.getUUID()"
    players = "server.method_3760().method_14571()" if fabric else "server.getPlayerList().getPlayers()"
    online_id = "player.method_5667()" if fabric else "player.getUUID()"
    config = "FabricLoader" if fabric else "PlatformLoader"
    config_dir = f'{config}.getInstance().getConfigDir().resolve("cobblegacha")'
    dedicated = "net.minecraft.class_3176" if fabric else "net.minecraft.server.dedicated.DedicatedServer"
    replace(economy / "Economy67.java", [
        ('directory=server.', 'Path bank=server.'),
        ('            shopFile=', f'            if(server instanceof {dedicated})BankStore67.start(bank, {config_dir});\n            directory=bank;\n            shopFile='),
        ('server->{wallets.clear();', 'server->{BankStore67.stop();wallets.clear();'),
        ('        return wallets.computeIfAbsent(', f'        if(BankStore67.shared())try{{return BankStore67.read(directory.resolve({uuid}+".json"));}}catch(Exception e){{throw new IllegalStateException("Shared wallet unavailable",e);}}\n        return wallets.computeIfAbsent('),
        ('Wallet original=wallets.get(id);', 'Wallet original=BankStore67.shared()?null:wallets.get(id);'),
        ('if(!Files.isRegularFile(file))throw new IllegalArgumentException("No bank record for this player");original=BankStore67.read(file);',
         'original=BankStore67.read(file);if(BankStore67.shared()?original.databaseRevision==0:!Files.isRegularFile(file))throw new IllegalArgumentException("No bank record for this player");'),
        ('wallets.put(id,candidate);', 'if(!BankStore67.shared())wallets.put(id,candidate);'),
        (f'atomic(directory.resolve({uuid}+".json"),JSON.toJson(w));', f'BankStore67.write(directory.resolve({uuid}+".json"),w);'),
        ('Wallet w=wallet(p);long old=get(w,currency);set(w,currency,Math.addExact(old,amount));save(p,w);',
         'Wallet w=wallet(p);long old=get(w,currency);set(w,currency,Math.addExact(old,amount));try{save(p,w);}catch(RuntimeException e){set(w,currency,old);throw e;}'),
        ('long now=System.currentTimeMillis();Set<UUID> cached=new HashSet<>();',
         'long now=System.currentTimeMillis();\n        if(BankStore67.shared()){BankStore67.updateAll(w->PotentialPrismRules25.resetUse(w,now));return;}\n        Set<UUID> cached=new HashSet<>();'),
        ('long start=ShopDefaults86.weekStart(now);\n        Set<UUID> cached=new HashSet<>();',
         'long start=ShopDefaults86.weekStart(now);\n        if(BankStore67.shared()){BankStore67.updateAll(w->{WishShopLimits.migrate(w,now);w.weeklyPurchases=new HashMap<>();if(!rebase)w.wishPurchases.clear();if(rebase)w.purchaseWeekStart=start;});return;}\n        Set<UUID> cached=new HashSet<>();'),
    ])
    replace(economy / "BankServer52.java", [
        (' private static final Map<String,String> names=', ' private static AdminHttp web;\n private static final Map<String,String> names='),
        ('LuckStats53.init(directory);});', f'LuckStats53.init(directory);\n   if(s instanceof {dedicated})web=AdminHttp.open({config_dir}, s::execute, r->webRequest(s,r));\n  }});'),
        ('s->{directory=null;requests.clear();', 's->{if(web!=null){web.close();web=null;}directory=null;requests.clear();'),
        (' public static void register(){Rankings58.load();', f''' private static CompletableFuture<?> webRequest(MinecraftServer server, Request r){{
  CompletableFuture<Object> result=new CompletableFuture<>();
  server.execute(()->{{
   if(result.isDone())return;
   try{{
    if(r.action.equals("QUERY")){{
     query(server,r,true).whenComplete((state,error)->{{
      if(error==null)result.complete(state);else result.completeExceptionally(error);
     }});
     return;
    }}
    if(r.action.equals("LEADERBOARD")){{
     if(r.expectedLeaderboardRevision<0)throw new IllegalArgumentException("Refresh before changing rankings");
     Rankings58.set(r.leaderboardEnabled,r.expectedLeaderboard,r.expectedLeaderboardRevision);
     for(var player:{players}){{
      try{{var state=settings(player,0);state.settingsOnly=true;send(player,state);}}
      catch(RuntimeException e){{System.getLogger("CobbleGacha/Admin").log(System.Logger.Level.WARNING,"Rankings saved but a client sync failed",e);}}
     }}
     result.complete(Map.of("message","Rankings setting saved"));
     return;
    }}
    UUID target=UUID.fromString(r.target);
    long balance=Economy67.adminBank53(target,r.currency,r.action,r.amount,r.expected,r.token,"web-admin",r.reason);
    for(var player:{players})if({online_id}.equals(target)){{
     try{{WishTypes27.sync(player);}}
     catch(RuntimeException e){{System.getLogger("CobbleGacha/Admin").log(System.Logger.Level.WARNING,"Wallet saved but client sync failed",e);}}
    }}
    result.complete(Map.of("message","Wallet saved","balance",balance));
   }}catch(Exception e){{result.completeExceptionally(e);}}
  }});
  return result;
 }}
 public static void register(){{Rankings58.load();'''),
    ])
    if fabric:
        path = economy / "BankServer52.java"
        replace(path, [('package com.cobbleserverutils.economy;', 'package com.cobbleserverutils.economy;\nimport net.fabricmc.loader.api.FabricLoader;')])
    else:
        path = economy / "BankServer52.java"
        replace(path, [('package com.cobbleserverutils.economy;', 'package com.cobbleserverutils.economy;\nimport com.cobbleserverutils.platform.loader.PlatformLoader;')])


if __name__ == "__main__":
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("target", type=Path)
    parser.add_argument("--neoforge", action="store_true")
    args = parser.parse_args()
    if not args.neoforge:
        source = Path(__file__).resolve().parents[1]
        shared = Path("src/main/java/com/cobbleserverutils/economy")
        for name in ("ModPermissions.java", "AdminAccounts.java", "AdminControl.java", "AdminBanners.java", "AdminHttp.java", "BankStore67.java", "NetworkConfig.java", "PostgresWallets.java", "BankAdmin53.java", "BankReportStore52.java", "ShopModel67.java", "ShopDefaults86.java", "WishShopLimits.java", "SettingsSync.java", "Rankings58.java", "NetworkData.java", "NetworkHooks.java", "NetworkSettings.java", "NetworkFiles.java"):
            shutil.copyfile(source / shared / name, args.target / shared / name)
        quest = Path("src/main/java/com/cobbleserverutils/quest/QuestFrameworkConfig.java")
        (args.target / quest).parent.mkdir(parents=True, exist_ok=True)
        for relative in (quest, shared / "Rankings58.java"):
            destination = args.target / relative
            destination.write_text(
                (source / relative).read_text(encoding="utf-8")
                .replace("com.cobbleserverutils.platform.loader.PlatformLoader", "net.fabricmc.loader.api.FabricLoader")
                .replace("PlatformLoader.getInstance()", "FabricLoader.getInstance()"),
                encoding="utf-8",
            )
        loot = Path("src/main/java/com/cobbleserverutils/loot/ChestLootStore55.java")
        (args.target / loot).parent.mkdir(parents=True, exist_ok=True)
        shutil.copyfile(source / loot, args.target / loot)
        assets = Path("src/main/resources/cobblegacha-web")
        shutil.copytree(source / assets, args.target / assets, dirs_exist_ok=True)
    integrate(args.target, fabric=not args.neoforge)
