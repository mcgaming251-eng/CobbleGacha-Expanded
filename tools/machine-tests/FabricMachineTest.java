package machinetest;
public final class FabricMachineTest implements net.fabricmc.api.ModInitializer {
    @Override public void onInitialize() {
        net.minecraft.core.Registry.register(net.minecraft.core.registries.BuiltInRegistries.DATA_COMPONENT_TYPE,net.minecraft.resources.ResourceLocation.parse("machinetest:registry_type_component"),ComponentProbe.TYPE);
        net.minecraft.core.Registry.register(net.minecraft.core.registries.BuiltInRegistries.DATA_COMPONENT_TYPE,net.minecraft.resources.ResourceLocation.parse("machinetest:resource_location_component"),ComponentProbe.RESOURCE);
        net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents.SERVER_STARTED.register(s -> s.execute(() -> MachineProbe.run(s)));
        net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents.END_SERVER_TICK.register(MachineProbe::poll);
    }
}
