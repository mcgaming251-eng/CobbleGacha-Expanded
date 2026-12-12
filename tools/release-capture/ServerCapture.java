package releasecapture;

import com.cobbleserverutils.machine.*;
import net.minecraft.core.*;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.*;
import net.minecraft.world.level.block.*;
import net.minecraft.network.chat.Component;
import java.util.*;

/** Disposable local showcase world. Never included in a production build. */
@net.neoforged.fml.common.Mod("cgshowcase")
public final class ServerCapture {
    private static final int Y=100;
    public ServerCapture(){
        net.neoforged.neoforge.common.NeoForge.EVENT_BUS.addListener((net.neoforged.neoforge.event.RegisterCommandsEvent e)->e.getDispatcher().register(net.minecraft.commands.Commands.literal("cgshowcase").requires(s->s.hasPermission(2)).then(net.minecraft.commands.Commands.argument("scene",com.mojang.brigadier.arguments.StringArgumentType.word()).executes(c->{scene(c.getSource().getPlayerOrException(),com.mojang.brigadier.arguments.StringArgumentType.getString(c,"scene"));return 1;}))));
        net.neoforged.neoforge.common.NeoForge.EVENT_BUS.addListener((net.neoforged.neoforge.event.entity.player.PlayerEvent.PlayerLoggedInEvent e)->{if(e.getEntity() instanceof ServerPlayer p)p.server.execute(()->setup(p));});
    }
    private static BlockPos pos(int index){return new BlockPos((index%5)*5,Y,(index/5)*6);}
    private static MachineEntity machine(ServerPlayer p,int i){return (MachineEntity)p.serverLevel().getBlockEntity(pos(i));}
    private static void setup(ServerPlayer p){
        try{
            var world=p.serverLevel();p.server.getPlayerList().op(p.getGameProfile());p.setGameMode(net.minecraft.world.level.GameType.CREATIVE);p.getAbilities().flying=true;p.onUpdateAbilities();
            world.setDayTime(6000);world.setWeatherParameters(1000000,0,false,false);world.getGameRules().getRule(net.minecraft.world.level.GameRules.RULE_DAYLIGHT).set(false,p.server);world.getGameRules().getRule(net.minecraft.world.level.GameRules.RULE_DOMOBSPAWNING).set(false,p.server);
            for(int x=-8;x<=30;x++)for(int z=-12;z<=28;z++){world.setBlock(new BlockPos(x,Y-1,z),(x==-8||x==30||z==-12||z==28?Blocks.POLISHED_BLACKSTONE:((x+z)%7==0?Blocks.SEA_LANTERN:Blocks.SMOOTH_QUARTZ)).defaultBlockState(),3);for(int y=Y;y<Y+7;y++)world.setBlock(new BlockPos(x,y,z),Blocks.AIR.defaultBlockState(),3);}
            for(int i=0;i<20;i++){
                var block=(MachineBlock)BuiltInRegistries.BLOCK.get(ResourceLocation.parse("cobbleserverutils:"+MachineVariants.ALL[i].id()));var state=block.defaultBlockState().setValue(MachineBlock.FACING,Direction.NORTH);world.setBlock(pos(i),state,3);block.setPlacedBy(world,pos(i),state,p,new ItemStack(block));var m=machine(p,i);
                if(i==19){m.ledger.owner=p.getUUID();m.changed();continue;}
                m.ledger.configure(p.getUUID(),true,i==18?MachineLedger.Mode.USER:MachineLedger.Mode.ADMIN,"8426");m.ledger.payment=MachineService.stack(new ItemStack(Items.EMERALD),p.registryAccess());m.ledger.paymentCount=2;
                Item[] prizes={Items.DIAMOND,Items.GOLD_INGOT,Items.EMERALD,Items.IRON_INGOT,Items.AMETHYST_SHARD,Items.ENDER_PEARL,Items.GLOWSTONE_DUST,Items.QUARTZ,Items.REDSTONE,Items.LAPIS_LAZULI,Items.PRISMARINE_CRYSTALS,Items.NETHERITE_SCRAP};
                for(int n=0;n<prizes.length;n++){var r=new MachineLedger.Reward();var stack=new ItemStack(prizes[n],n%3+1);r.label=stack.getHoverName().getString();r.quantity=stack.getCount();r.weight=n+1;r.payload=MachineService.stack(stack,p.registryAccess());r.icon=r.payload;if(i==18)for(int count=0;count<12-n/2;count++)r.stock.add(r.payload);else if(n%3==0){r.limit=30;r.remaining=24-n;r.restock="DAILY";}m.ledger.rewards.add(r);}
                for(String spec:new String[]{"lapras level=42 nature=modest","eevee level=20 shiny","pikachu level=25"}){var mon=MachinePokemon.create(spec);var r=new MachineLedger.Reward();r.kind=MachineLedger.Kind.POKEMON;r.label=mon.getSpecies().getName();r.payload=MachinePokemon.save(p,mon);r.icon=MachineService.stack(MachinePokemon.icon(mon),p.registryAccess());r.stats=MachinePokemon.stats(mon);r.detail=MachinePokemon.details(mon);r.weight=2;if(i==18)r.stock.add(r.payload);m.ledger.rewards.add(r);}
                m.changed();
            }
            p.getInventory().clearContent();p.getInventory().setItem(0,new ItemStack(Items.EMERALD,64));p.getInventory().setItem(1,new ItemStack(item("raspberry_pi_pico_board")));p.getInventory().setItem(2,new ItemStack(item("wish_machine")));p.getInventory().setItem(3,new ItemStack(item("wish_machine_claw_neon")));
            var pc=com.cobblemon.mod.common.Cobblemon.INSTANCE.getStorage().getPC(p);
            for(String spec:new String[]{"lapras level=42 nature=modest","lapras level=42 nature=calm","eevee level=15 shiny","pikachu level=25","gardevoir level=35","dragonite level=50"})pc.add(MachinePokemon.create(spec));
            var templates=new MachineTemplates(p.server.getServerDirectory().resolve("config/cobblegacha"));var saveTemplate=MachineTemplates.class.getDeclaredMethod("saveAuthorized",UUID.class,boolean.class,MachineLedger.class,String.class,boolean.class);saveTemplate.setAccessible(true);saveTemplate.invoke(templates,p.getUUID(),true,machine(p,0).ledger,"Arcade prize cabinet",true);
            var f=com.cobbleserverutils.banner.BannerTestRuntime.class.getDeclaredField("CONFIG_FILE");f.setAccessible(true);var file=(java.nio.file.Path)f.get(null);String id=com.cobbleserverutils.banner.BannerTestRuntime.allBanners().stream().filter(b->!b.permanent).findFirst().orElseThrow().id;String prefix="banner."+id+".";
            java.nio.file.Files.writeString(file,java.nio.file.Files.readString(file)+"\n"+prefix+"rateUpPokemon=cobblemon:groudon,cobblemon:kyogre\n"+prefix+"rarityWeights.enabled=true\n"+prefix+"rarityWeights.common=70\n"+prefix+"rarityWeights.rare=20\n"+prefix+"rarityWeights.epic=7\n"+prefix+"rarityWeights.ultra=2.5\n"+prefix+"rarityWeights.legendary=0.5\n"+prefix+"shopPrice.pokemon={\"cobblemon:groudon\":650,\"cobblemon:kyogre\":750}\n");com.cobbleserverutils.banner.BannerTestRuntime.reload();
            scene(p,"hero");
        }catch(Exception e){e.printStackTrace();}
    }
    private static Item item(String id){return BuiltInRegistries.ITEM.get(ResourceLocation.parse("cobbleserverutils:"+id));}
    private static void camera(ServerPlayer p,double x,double y,double z,double tx,double ty,double tz){double dx=tx-x,dy=ty-(y+1.62),dz=tz-z;p.connection.teleport(x,y,z,(float)Math.toDegrees(Math.atan2(-dx,dz)),(float)-Math.toDegrees(Math.atan2(dy,Math.hypot(dx,dz))));}
    private static void editor(ServerPlayer p,int index,String section)throws Exception{
        var m=machine(p,index);var at=pos(index);camera(p,at.getX()+1,Y,at.getZ()+3,at.getX()+1,Y+1,at.getZ());MachineService.open(p,m,true);
        var sessions=MachineService.class.getDeclaredField("SESSIONS");sessions.setAccessible(true);var session=((Map<?,?>)sessions.get(null)).get(p);var nonce=session.getClass().getDeclaredField("nonce");nonce.setAccessible(true);
        if(index==18){var r=new MachineWire.Request();r.session=(String)nonce.get(session);r.action="OP_UNLOCK";MachineService.request(p,MachineWire.JSON.toJson(r));}
        if(!section.isBlank()){var r=new MachineWire.Request();r.session=(String)nonce.get(session);r.action="SECTION";r.value=section;MachineService.request(p,MachineWire.JSON.toJson(r));}
    }
    public static void scene(ServerPlayer p,String name){
        try{
            p.closeContainer();p.getAbilities().flying=true;p.onUpdateAbilities();
            switch(name){
                case "hero"->camera(p,11,110,-15,11,100.7,9);
                case "gacha"->camera(p,3.4,Y,-4.7,1,Y+1.5,1);
                case "gacha_play"->{var m=machine(p,0);if(m.ledger.pending!=null)m.ledger.pending=null;MachineService.play(p,m);}
                case "claw"->camera(p,3.4,Y,7.3,1,Y+1.5,13);
                case "claw_play"->{var m=machine(p,10);if(m.ledger.pending!=null)m.ledger.pending=null;MachineService.play(p,m);}
                case "prizes"->{camera(p,3.4,Y,7.3,1,Y+1.5,13);MachineService.open(p,machine(p,10),false);}
                case "service","supply"->editor(p,0,"LOOT");
                case "payment"->editor(p,0,"PAYMENT");
                case "payments"->{machine(p,18).ledger.proceeds=28;editor(p,18,"PROCEEDS");}
                case "pokemon"->editor(p,18,"POKEMON");
                case "templates"->editor(p,0,"TEMPLATES");
                case "manager"->{var r=new MachineWire.Request();r.action="MANAGER_LIST";MachineAdmin.handle(p,r);}
                case "rates","prices"->{var r=new MachineWire.Request();r.action="BANNER_OPEN";r.id=com.cobbleserverutils.banner.BannerTestRuntime.allBanners().stream().filter(b->!b.permanent).findFirst().orElseThrow().id;BannerTuning.handle(p,r);}
                case "setup"->editor(p,19,"");
                case "pin"->{var at=pos(18);camera(p,at.getX()+1,Y,at.getZ()+3,at.getX()+1,Y+1,at.getZ());MachineService.open(p,machine(p,18),true);}
                case "board","recipe","dye"->craft(p,name);
            }
        }catch(Exception e){e.printStackTrace();}
    }
    private static void craft(ServerPlayer p,String scene){
        var at=new BlockPos(25,Y,-5);p.serverLevel().setBlock(at,Blocks.CRAFTING_TABLE.defaultBlockState(),3);camera(p,25,Y,-6,25,Y, -5);
        p.openMenu(new net.minecraft.world.SimpleMenuProvider((id,inventory,player)->new net.minecraft.world.inventory.CraftingMenu(id,inventory,net.minecraft.world.inventory.ContainerLevelAccess.create(p.serverLevel(),at)),Component.translatable("container.crafting")));
        Item[] ingredients=scene.equals("board")?new Item[]{Items.GLASS,Items.GLASS,Items.GLASS,Items.GOLD_INGOT,Items.QUARTZ,Items.GOLD_INGOT,Items.REDSTONE,Items.REDSTONE,Items.REDSTONE}:scene.equals("recipe")?new Item[]{Items.IRON_BARS,Items.REDSTONE_LAMP,Items.IRON_BARS,Items.GLASS,item("raspberry_pi_pico_board"),Items.GLASS,Items.IRON_BLOCK,Items.IRON_BLOCK,Items.IRON_BLOCK}:new Item[]{Items.CYAN_DYE,Items.CYAN_DYE,Items.CYAN_DYE,Items.CYAN_DYE,item("wish_machine_claw"),Items.CYAN_DYE,Items.CYAN_DYE,Items.CYAN_DYE,Items.CYAN_DYE};
        for(int i=0;i<9;i++)p.containerMenu.getSlot(i+1).set(new ItemStack(ingredients[i]));p.containerMenu.slotsChanged(p.containerMenu.getSlot(1).container);p.containerMenu.broadcastChanges();
    }
}
