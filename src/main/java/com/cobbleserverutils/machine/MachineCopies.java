package com.cobbleserverutils.machine;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.entity.player.Player;

/** Copies only definitions. Stock, payments, reserved prizes, PINs and ownership never enter the item. */
public final class MachineCopies {
    private static final String KEY="CobbleGachaMachineCopy";
    public static ItemStack create(MachineEntity machine) {
        var item=new ItemStack(machine.getBlockState().getBlock().asItem());
        CompoundTag data=new CompoundTag(),copy=new CompoundTag();
        String json=MachineWire.JSON.toJson(machine.ledger.template());
        if(json.getBytes(java.nio.charset.StandardCharsets.UTF_8).length>1024*1024)throw new IllegalStateException("This configuration is too large for a physical copy. Save it as a template instead.");
        copy.putString("Mode",machine.ledger.mode.name());MachineData.write(copy,"Settings",json);data.put(KEY,copy);
        item.set(DataComponents.CUSTOM_DATA,CustomData.of(data));return item;
    }
    public static boolean present(ItemStack item){var data=item.get(DataComponents.CUSTOM_DATA);return data!=null && data.copyTag().contains(KEY);}
    private static CompoundTag data(ItemStack item){return item.get(DataComponents.CUSTOM_DATA).copyTag().getCompound(KEY);}
    public static boolean mayPlace(ItemStack item,Player player) {
        if(!present(item))return true;
        try{var mode=MachineLedger.Mode.valueOf(data(item).getString("Mode"));return mode==MachineLedger.Mode.USER||mode==MachineLedger.Mode.UNCONFIGURED||player!=null&&com.cobbleserverutils.economy.ModPermissions.has(player,"machines.manage");}catch(Exception ex){return false;}
    }
    public static MachineLedger restore(ItemStack item,Player placer) {
        if(!mayPlace(item,placer))throw new SecurityException("Operator permission is required to place this configured copy");
        var copy=data(item);var definition=MachineWire.JSON.fromJson(MachineData.read(copy,"Settings"),MachineLedger.class);
        if(definition==null||definition.rewards==null||definition.rewards.size()>256)throw new IllegalArgumentException("Invalid machine copy");
        MachineLedger ledger=definition.template();ledger.owner=placer.getUUID();
        var mode=MachineLedger.Mode.valueOf(copy.getString("Mode"));
        if(mode==MachineLedger.Mode.ADMIN||mode==MachineLedger.Mode.GACHA_UI)ledger.configure(placer.getUUID(),true,mode,"");
        // User copies keep their definitions but need a fresh owner PIN and real stock.
        ledger.refreshStock(System.currentTimeMillis());return ledger;
    }
}
