package machinetest;

@net.neoforged.fml.common.EventBusSubscriber(modid="machinetest",value=net.neoforged.api.distmarker.Dist.CLIENT)
public final class MachineUiProbe {
    private static boolean opened;
    @net.neoforged.bus.api.SubscribeEvent public static void tick(net.neoforged.neoforge.client.event.ClientTickEvent.Post event) {
        var mc=net.minecraft.client.Minecraft.getInstance();
        if(opened || !(mc.screen instanceof net.minecraft.client.gui.screens.TitleScreen))return;
        opened=true;
        var v=new com.cobbleserverutils.machine.MachineWire.View();v.session="ui-probe";v.mode="USER";v.op=true;v.editor=false;v.unlocked=false;v.owner=false;v.section="MAIN";v.message="";
        v.section="MANAGER";v.session="manager";v.editor=true;
        for(int i=0;i<4;i++){var e=new com.cobbleserverutils.machine.MachineAdmin.Entry();e.id=java.util.UUID.randomUUID().toString();e.mode=i%2==0?"ADMIN":"USER";e.model="wish_machine_claw_neon";e.dimension="minecraft:overworld";e.ownerName="Player"+i;e.x=200+i*20;e.y=64;e.z=-120;e.disabled=i==2;v.machines.add(e);}
        for(int i=0;i<40;i++){var r=new com.cobbleserverutils.machine.MachineWire.Row();r.id=""+i;r.label=i%2==0?"Custom item reward "+i:"Pikachu Lv.35";r.chance=1.0/18;r.count=i%4==0?0:i%3==0?-1:20-i%20;r.weight=1;r.icon="probe:"+i;r.pokemon=i%2!=0;r.stats.put("HP",104);r.stats.put("ATK IV",31);v.rows.add(r);}
        com.cobbleserverutils.machine.client.MachineScreen.sender=r->{
            v.message="Local menu layout probe";
            if(r.action.equals("CLOSE"))return;
            if(r.action.equals("REFRESH")){v.session="manager";v.section="MANAGER";v.editor=true;for(int i=0;i<4;i++){var e=new com.cobbleserverutils.machine.MachineAdmin.Entry();e.id=java.util.UUID.randomUUID().toString();e.mode=i%2==0?"ADMIN":"USER";e.model="wish_machine_claw_neon";e.dimension="minecraft:overworld";e.ownerName="Player"+i;e.x=200+i*20;e.y=64;e.z=-120;e.disabled=i==2;v.machines.add(e);}}
            if(r.action.equals("MANAGER_LIST")){v.session="banner-settings";v.section="BANNER_SETTINGS";v.tuning=new com.cobbleserverutils.machine.BannerTuning.Settings();v.tuning.banner="genetic_origins";v.tuning.pokemon=java.util.List.of("cobblemon:mewtwo","cobblemon:mew");v.tuning.tierPrices[4]=500;v.tuning.prices.put("cobblemon:mewtwo",750);}
            if(r.action.equals("MANAGER_GLOBAL"))v.machinesEnabled=r.group;
            if(r.action.equals("BANNER_SAVE")){mc.setScreen(new EditorLayoutProbe());return;}

            if(r.action.equals("SECTION"))v.section=r.value;
            if(r.action.equals("PICKER_GROUPS"))v.pickerGrouped=r.group;
            if(r.action.equals("POKEMON_OPTIONS"))v.options=java.util.List.of("","modest","jolly","hardy");
            if(r.action.equals("PREVIEW_POKEMON")){v.customPreview=new com.cobbleserverutils.machine.MachineWire.Row();v.customPreview.label="Lapras";v.customPreview.detail="Lv. 42 / Normal / Modest";v.customPreview.stats.put("HP",180);v.customPreview.stats.put("ATK IV",31);}
            if(r.action.equals("SETUP")){v.mode=r.value;v.unlocked=true;}
            if(r.action.equals("CLOSE")){mc.setScreen(new net.minecraft.client.gui.screens.TitleScreen());return;}
            com.cobbleserverutils.machine.client.MachineScreen.receive(com.cobbleserverutils.machine.MachineWire.JSON.toJson(v));
        };
        com.cobbleserverutils.machine.client.MachineScreen.receive(com.cobbleserverutils.machine.MachineWire.JSON.toJson(v));
        try{var f=mc.screen.getClass().getDeclaredField("icons");f.setAccessible(true);@SuppressWarnings("unchecked") var map=(java.util.Map<String,net.minecraft.world.item.ItemStack>)f.get(mc.screen);for(int i=0;i<40;i++)map.put("probe:"+i,new net.minecraft.world.item.ItemStack(i%2==0?net.minecraft.world.item.Items.DIAMOND:net.minecraft.world.item.Items.EMERALD));}catch(Exception ignored){}
    }
}
