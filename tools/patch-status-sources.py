"""Install the shared sync status flow on each loader's existing bank screen."""
import argparse
from pathlib import Path


def update(path, changes):
    code = path.read_text(encoding="utf-8")
    for old, new in changes:
        if code.count(old) != 1:
            raise ValueError(f"Expected one match in {path}: {old[:80]}")
        code = code.replace(old, new)
    path.write_text(code, encoding="utf-8")


def integrate(root, fabric):
    src = root / "src/main/java/com/cobbleserverutils"
    config_loader = "FabricLoader" if fabric else "PlatformLoader"
    permission = "p.method_5687(2)" if fabric else "p.hasPermissions(2)"
    init = "method_25426" if fabric else "init"
    close = "method_25419" if fabric else "onClose"
    fill = "method_25294" if fabric else "fill"
    client = "class_310.method_1551()" if fabric else "net.minecraft.client.Minecraft.getInstance()"
    screen = "field_1755" if fabric else "screen"
    set_screen = "method_1507" if fabric else "setScreen"
    update(src / "economy/Economy67.java", [
        (f'{config_loader}.getInstance().getConfigDir().resolve("cobblegacha"),server::execute,',
         'server::execute,'),
    ])
    update(src / "economy/BankServer52.java", [
        ('public boolean sharedRankings;', 'public boolean sharedRankings;public SettingsSync.Status syncStatus;'),
        ('"QUERY","SET","ADD","REMOVE","LEADERBOARD"', '"QUERY","SET","ADD","REMOVE","LEADERBOARD","STATUS"'),
        ('    if(r.action.equals("QUERY")){', '''    if(r.action.equals("STATUS")){
     result.complete(SettingsSync.status());
     return;
    }
    if(r.action.equals("QUERY")){'''),
        (f'Rankings58.allow(r.admin,{permission});if(r.action.equals("LEADERBOARD"))',
         f'''Rankings58.allow(r.admin,{permission});if(r.action.equals("STATUS")){{
     State reply=settings(p,r.sequence);reply.syncStatus=SettingsSync.status();send(p,reply);return;
    }}if(r.action.equals("LEADERBOARD"))'''),
    ])
    update(src / "client/BankScreen52.java", [
        ('boolean settingsWaiting,waiting,manage,confirm;', 'boolean settingsWaiting,waiting,manage,confirm,statusMode;'),
        ('if(b==0&&!manage&&!waiting&&admin&&a>=32', 'if(b==0&&!statusMode&&!manage&&!waiting&&admin&&a>=32'),
        (' void receive(BankServer52.State reply){', f''' void receive(BankServer52.State reply){{
  if(statusMode){{
   if(RankingFlow59.applies(reply.sequence,sequence)){{waiting=false;state=reply;if(!reply.error&&reply.syncStatus!=null)state.message="Updated at "+java.time.LocalTime.now().withNano(0);{init}();}}
   return;
  }}'''),
        (' void request(String action){', f''' public static void openStatus(){{
  var mc={client};var modal=new BankScreen52(true,mc.{screen});
  modal.statusMode=true;mc.{set_screen}(modal);modal.request("STATUS");
 }}
 void request(String action){{'''),
        ('else if(!action.equals("QUERY")){if(selected==null)', 'else if(!action.equals("QUERY")&&!action.equals("STATUS")){if(selected==null)'),
        (f'  button(818,15,110,"CLOSE",true,this::{close});', f'''  if(statusMode){{
   button(195,442,125,"REFRESH",!waiting,()->request("STATUS"));
   button(645,442,120,"CLOSE",true,this::{close});
   return;
  }}
  button(818,15,110,"CLOSE",true,this::{close});'''),
        ('   Polish51.emblem(g,8,27,10,33,0xffe3cf92);', f'''   if(statusMode){{
    g.{fill}(170,60,790,490,0xff8b79b7);
    g.{fill}(171,61,789,489,0xff182339);
    text(g,"SERVER SYNC STATUS",195,85,0xffeddb9c);
    var snapshot=state.syncStatus;
    if(snapshot!=null){{
     text(g,"PostgreSQL enabled: "+(snapshot.postgresqlEnabled()?"Yes":"No"),195,115,0xffdbe8f3);
     text(g,"Settings sync enabled: "+(snapshot.syncEnabled()?"Yes":"No"),195,139,0xffdbe8f3);
     int y=172;
     if(snapshot.categories().isEmpty())text(g,"Shared settings: None",195,y,0xffb8d0df);
     for(String category:snapshot.categories()){{
      String name=switch(category){{
       case "shop"->"Shop offers";case "auto-shop"->"Auto Shop";case "quests"->"Quest settings";case "rankings"->"Rankings";case "quest-progress"->"Quest progress";case "pity-history"->"Pity and history";case "banners"->"Banners";case "backgrounds"->"Backgrounds";case "prism"->"Potential Prism";case "chest-loot"->"Chest loot";case "player-stats"->"Names and statistics";default->category;
      }};
      var health=snapshot.health()==null?null:snapshot.health().get(category);
      String detail=health==null?"":health.state();
      if(health!=null&&health.lastSuccessEpochMs()>0){{
       var checked=java.time.Instant.ofEpochMilli(health.lastSuccessEpochMs()).atZone(java.time.ZoneId.systemDefault()).toLocalTime().withNano(0);
       detail+=" / "+checked;
      }}
      text(g,name+" / "+detail,195,y,0xffb8d0df);
      y+=19;
     }}
    }}
    if(waiting||snapshot==null||!state.message.isBlank())text(g,waiting?"Loading server status...":state.message,195,416,0xffe4cd96);
   }}else{{
   Polish51.emblem(g,8,27,10,33,0xffe3cf92);'''),
        ('   super.' + ('method_25394' if fabric else 'render') + '(g,', '   }\n   super.' + ('method_25394' if fabric else 'render') + '(g,'),
    ])


if __name__ == "__main__":
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("root", type=Path)
    parser.add_argument("--fabric", action="store_true")
    args = parser.parse_args()
    integrate(args.root, args.fabric)
