package com.cobbleserverutils.machine;

import net.minecraft.core.BlockPos;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;

public final class MachineEntity extends BlockEntity {
    /** Assigned by the loader's registry before worlds can create instances. */
    public static BlockEntityType<MachineEntity> TYPE;
    public MachineLedger ledger=new MachineLedger();
    public boolean brokenData;
    private String unreadableData="";
    public java.util.List<MachineWire.Row> display=new java.util.ArrayList<>();
    public void tickStock() {
        MachineSounds.tick(this,openingTick);
        if(level!=null && !level.isClientSide && level.getGameTime()%20==0){MachineAdmin.safeTrack(this);if(!brokenData && ledger.refreshStock(System.currentTimeMillis()))changed();}
    }
    public void changed() {
        setChanged();
        if(level!=null && !level.isClientSide){MachineAdmin.safeTrack(this);level.sendBlockUpdated(worldPosition,getBlockState(),getBlockState(),3);}
    }
    @Override protected void saveAdditional(net.minecraft.nbt.CompoundTag tag, net.minecraft.core.HolderLookup.Provider registries) {
        super.saveAdditional(tag,registries);
        tag.putInt("MachineDataVersion",2);
        tag.putLong("MachineAnimation",openingTick);tag.putInt("MachinePick",animationPick);
        MachineData.write(tag,"MachineLedger",brokenData?unreadableData:MachineWire.JSON.toJson(ledger));
    }
    @Override protected void loadAdditional(net.minecraft.nbt.CompoundTag tag, net.minecraft.core.HolderLookup.Provider registries) {
        super.loadAdditional(tag,registries);
        if(tag.contains("MachineLedger")) {
            try {
                unreadableData=MachineData.read(tag,"MachineLedger");
                ledger=MachineWire.JSON.fromJson(unreadableData,MachineLedger.class);
                if(ledger==null || ledger.mode==null || ledger.rewards==null || ledger.rewards.size()>256 || ledger.paymentCount<1)throw new IllegalStateException();
                brokenData=false;
            }catch(Exception ex){brokenData=true;ledger=new MachineLedger();}
        }
        if(tag.contains("MachineDisplay")) {
            try{display=new java.util.ArrayList<>(java.util.Arrays.asList(MachineWire.JSON.fromJson(MachineData.read(tag,"MachineDisplay"),MachineWire.Row[].class)));}catch(Exception ex){display=new java.util.ArrayList<>();}
        }
        if(tag.contains("MachineAnimation")){openingTick=tag.getLong("MachineAnimation");animationPick=tag.getInt("MachinePick");}
    }
    @Override public net.minecraft.nbt.CompoundTag getUpdateTag(net.minecraft.core.HolderLookup.Provider registries) {
        var tag=new net.minecraft.nbt.CompoundTag();var rows=new java.util.ArrayList<MachineWire.Row>();
        for(var e:ledger.rewards){if(!ledger.offered(e) || ledger.mode==MachineLedger.Mode.USER && e.stock.isEmpty() || ledger.mode==MachineLedger.Mode.ADMIN && e.limit>=0 && e.remaining<=0)continue;var r=new MachineWire.Row();r.label=e.label;r.icon=e.icon;r.pokemon=e.kind==MachineLedger.Kind.POKEMON;rows.add(r);}
        MachineData.write(tag,"MachineDisplay",MachineWire.JSON.toJson(rows));tag.putLong("MachineAnimation",openingTick);tag.putInt("MachinePick",animationPick);return tag;
    }
    @Override public net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket getUpdatePacket(){return net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket.create(this);}
    private long openingTick = Long.MIN_VALUE;
    private int animationPick = 6;
    public int animationPick() { return animationPick; }
    public MachineEntity(BlockPos pos, BlockState state) { super(TYPE, pos, state); }
    public void dispense() {
        if (level == null || level.isClientSide || opening(level.getGameTime()) >= 0) return;
        openingTick = level.getGameTime();
        // Avoid repeating the previous pick; the block event synchronizes all viewers.
        animationPick = (animationPick + 1 + level.random.nextInt(6)) % 7;
        level.blockEvent(worldPosition, getBlockState().getBlock(), 1, animationPick);
        MachineSounds.play(this,"machine.token",.6f,1f);
    }
    @Override public boolean triggerEvent(int event, int value) {
        if (event == 1) {
            animationPick = Math.clamp(value,0,6);
            if (level != null && level.isClientSide) openingTick = level.getGameTime();
            return true;
        }
        return super.triggerEvent(event, value);
    }
    public float opening(double tick) {
        if (openingTick == Long.MIN_VALUE) return -1;
        double elapsed = (tick - openingTick) / 20;
        return elapsed >= 0 && elapsed < 6 ? (float) elapsed : -1;
    }
}
