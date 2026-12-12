package com.cobbleserverutils.machine;

import net.minecraft.nbt.*;

/** NBT strings have a 64 KiB encoded limit. Chunk machine JSON and accept old string saves. */
public final class MachineData {
    public static void write(CompoundTag tag,String key,String json) {
        ListTag chunks=new ListTag();for(int i=0;i<json.length();i+=8192)chunks.add(StringTag.valueOf(json.substring(i,Math.min(json.length(),i+8192))));tag.put(key,chunks);
    }
    public static String read(CompoundTag tag,String key) {
        if(tag.contains(key,Tag.TAG_STRING))return tag.getString(key);
        if(!tag.contains(key,Tag.TAG_LIST))throw new IllegalArgumentException("Invalid machine JSON data");
        var chunks=tag.getList(key,Tag.TAG_STRING);StringBuilder value=new StringBuilder();
        for(int i=0;i<chunks.size();i++){value.append(chunks.getString(i));if(value.length()>16*1024*1024)throw new IllegalArgumentException("Machine data is too large");}return value.toString();
    }
}
