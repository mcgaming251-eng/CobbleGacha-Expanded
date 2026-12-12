package machinetest;

import net.minecraft.core.component.DataComponentType;
import net.minecraft.resources.ResourceLocation;

public final class ComponentProbe {
    public static final DataComponentType<String> TYPE=DataComponentType.<String>builder().persistent(com.mojang.serialization.Codec.STRING).networkSynchronized(net.minecraft.network.codec.ByteBufCodecs.STRING_UTF8).build();
    public static final DataComponentType<ResourceLocation> RESOURCE=DataComponentType.<ResourceLocation>builder().persistent(ResourceLocation.CODEC).networkSynchronized(ResourceLocation.STREAM_CODEC).build();
}
