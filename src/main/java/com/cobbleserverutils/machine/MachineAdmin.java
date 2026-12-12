package com.cobbleserverutils.machine;

import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.*;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.level.storage.LevelResource;
import java.nio.file.*;
import java.util.*;

/** World-local persistent index. Never force-load chunks merely to display the directory. */
public final class MachineAdmin {
    public static final class Entry {
        public String id="",dimension="",model="",mode="",owner="",ownerName="";
        public int x,y,z;
        public boolean disabled;
    }
    public static final class State {
        public boolean enabled=true;
        public Map<String,Entry> machines=new LinkedHashMap<>();
    }
    private static final Map<MinecraftServer,State> STATES=new WeakHashMap<>();
    private static Path path(MinecraftServer server){return server.getWorldPath(LevelResource.ROOT).resolve("data/cobblegacha-machines.json");}
    private static State state(MinecraftServer server){
        return STATES.computeIfAbsent(server,s->{try{Path file=path(s);if(!Files.exists(file))return new State();var data=MachineWire.JSON.fromJson(Files.readString(file),State.class);if(data==null||data.machines==null)throw new IllegalStateException();return data;}catch(Exception ex){throw new IllegalStateException("Machine directory could not be read; restore its backup before using machines",ex);}});
    }
    private static void save(MinecraftServer server,State state){
        try{Path file=path(server);Files.createDirectories(file.getParent());Path tmp=Files.createTempFile(file.getParent(),"machines-",".tmp");try{Files.writeString(tmp,MachineWire.JSON.toJson(state));Files.move(tmp,file,StandardCopyOption.REPLACE_EXISTING,StandardCopyOption.ATOMIC_MOVE);}finally{Files.deleteIfExists(tmp);}}
        catch(Exception ex){STATES.remove(server);throw new IllegalStateException("Machine directory could not be saved",ex);}
    }
    private static String key(MachineEntity m){return m.getLevel().dimension().location()+"@"+m.getBlockPos().asLong();}
    public static void track(MachineEntity m){
        if(m.getLevel()==null||m.getLevel().isClientSide)return;
        var server=m.getLevel().getServer();var state=state(server);String key=key(m);Entry previous=state.machines.get(key);var l=m.ledger;
        String model=BuiltInRegistries.BLOCK.getKey(m.getBlockState().getBlock()).toString(),owner=l.owner==null?"":l.owner.toString();
        if(previous!=null&&previous.model.equals(model)&&previous.mode.equals(l.mode.name())&&previous.owner.equals(owner))return;
        var e=new Entry();e.id=previous==null?UUID.randomUUID().toString():previous.id;e.disabled=previous!=null&&previous.disabled;e.dimension=m.getLevel().dimension().location().toString();e.x=m.getBlockPos().getX();e.y=m.getBlockPos().getY();e.z=m.getBlockPos().getZ();e.model=model;e.mode=l.mode.name();e.owner=owner;
        e.ownerName=previous==null?"":previous.ownerName;if(l.owner!=null){var p=server.getPlayerList().getPlayer(l.owner);if(p!=null)e.ownerName=p.getGameProfile().getName();}
        state.machines.put(key,e);save(server,state);
    }
    public static void remove(MachineEntity m){if(m.getLevel()!=null&&!m.getLevel().isClientSide){var server=m.getLevel().getServer();var state=state(server);if(state.machines.remove(key(m))!=null)save(server,state);}}
    private static boolean warned;
    public static void safeTrack(MachineEntity m){try{track(m);}catch(Exception ex){if(!warned){warned=true;System.getLogger("CobbleGacha/Machines").log(System.Logger.Level.ERROR,"Machine directory unavailable; new plays are disabled until it is repaired",ex);}}}
    public static boolean enabled(MachineEntity m){try{track(m);var s=state(m.getLevel().getServer());return s.enabled&&!s.machines.get(key(m)).disabled;}catch(Exception ex){safeTrack(m);return false;}}
    public static boolean handle(ServerPlayer p,MachineWire.Request request){
        if(request==null||!request.action.startsWith("MANAGER_"))return false;
        if(!com.cobbleserverutils.economy.ModPermissions.has(p,"machines.manage")){p.sendSystemMessage(net.minecraft.network.chat.Component.literal("Missing permission: cobblegacha.machines.manage"));return true;}
        String message="";
        try{
            var s=state(p.server);
            if(request.action.equals("MANAGER_GLOBAL")){s.enabled=request.group;save(p.server,s);message=s.enabled?"Machines enabled globally.":"New plays disabled globally. Paid rewards remain collectible.";}
            else if(Set.of("MANAGER_TOGGLE","MANAGER_TP").contains(request.action)){
                var entry=s.machines.values().stream().filter(e->e.id.equals(request.id)).findFirst().orElseThrow(()->new IllegalArgumentException("Machine no longer exists. Refresh the list."));
                if(request.action.equals("MANAGER_TOGGLE")){entry.disabled=request.group;save(p.server,s);message=entry.disabled?"Machine disabled.":"Machine enabled.";}
                else{
                    var level=p.server.getLevel(ResourceKey.create(Registries.DIMENSION,ResourceLocation.parse(entry.dimension)));if(level==null)throw new IllegalArgumentException("Dimension unavailable.");
                    var pos=new BlockPos(entry.x,entry.y,entry.z);level.getChunkAt(pos);
                    if(!(level.getBlockEntity(pos) instanceof MachineEntity)){s.machines.values().removeIf(e->e==entry);save(p.server,s);throw new IllegalArgumentException("Machine was removed; stale directory entry cleared.");}
                    BlockPos destination=null;
                    for(int dy=0;dy<=4&&destination==null;dy++)for(int dx=-3;dx<=3&&destination==null;dx++)for(int dz=-3;dz<=3;dz++){
                        var test=pos.offset(dx,dy,dz);if(level.getWorldBorder().isWithinBounds(test)&&level.getBlockState(test).getCollisionShape(level,test).isEmpty()&&level.getBlockState(test.above()).getCollisionShape(level,test.above()).isEmpty()&&level.getBlockState(test.below()).isFaceSturdy(level,test.below(),net.minecraft.core.Direction.UP)&&level.getFluidState(test).isEmpty()){destination=test;break;}
                    }
                    if(destination==null)throw new IllegalArgumentException("No safe standing space next to this machine.");
                    p.teleportTo(level,destination.getX()+.5,destination.getY(),destination.getZ()+.5,Set.of(),p.getYRot(),p.getXRot());message="Teleported beside machine.";
                }
            }else if(!request.action.equals("MANAGER_LIST"))throw new IllegalArgumentException("Unknown machine manager action");
        }catch(Exception ex){message=ex.getMessage();}
        var view=new MachineWire.View();view.session="manager";view.section="MANAGER";view.op=true;view.message=message;
        try{var s=state(p.server);view.machinesEnabled=s.enabled;String query=request.query==null?"":request.query.toLowerCase(Locale.ROOT);var all=s.machines.values().stream().filter(e->(e.mode+" "+e.model+" "+e.owner+" "+e.ownerName+" "+e.dimension+" "+e.x+", "+e.y+", "+e.z).toLowerCase(Locale.ROOT).contains(query)).sorted(Comparator.comparing(e->e.dimension+" "+e.x+" "+e.z)).toList();view.pages=Math.max(1,(all.size()+3)/4);view.page=Math.clamp(request.page,0,view.pages-1);view.machines=new ArrayList<>(all.subList(view.page*4,Math.min(all.size(),view.page*4+4)));}catch(Exception ex){view.message=ex.getMessage();}
        MachineWire.reply.accept(p,view);return true;
    }
}
