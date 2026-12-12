package com.cobbleserverutils.machine;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundSource;

/** Short positional cues, emitted once per animation stage on the server. No idle loops. */
public final class MachineSounds {
    public static final String[] EVENTS={"machine.token","machine.motor","machine.drop","machine.ready","machine.collect"};
    public static void play(MachineEntity machine,String event,float volume,float pitch){
        var level=machine.getLevel();if(level==null||level.isClientSide)return;
        var sound=BuiltInRegistries.SOUND_EVENT.get(ResourceLocation.fromNamespaceAndPath("cobbleserverutils",event));
        if(sound!=null)level.playSound(null,machine.getBlockPos(),sound,SoundSource.BLOCKS,volume,pitch);
    }
    public static String eventAt(boolean claw,int tick){
        if(tick==(claw?16:10))return "machine.motor";
        if(claw&&tick==55)return "machine.motor";
        if(tick==88)return "machine.drop";
        if(tick==120)return "machine.ready";
        return "";
    }
    public static void tick(MachineEntity machine,long began){
        var level=machine.getLevel();if(level==null||level.isClientSide||began==Long.MIN_VALUE)return;
        long elapsed=level.getGameTime()-began;if(elapsed<1||elapsed>120)return;
        boolean claw=BuiltInRegistries.BLOCK.getKey(machine.getBlockState().getBlock()).getPath().contains("_claw");
        String event=eventAt(claw,(int)elapsed);if(!event.isEmpty())play(machine,event,event.equals("machine.motor")?.42f:.6f,claw?.94f:1.05f);
    }
}
