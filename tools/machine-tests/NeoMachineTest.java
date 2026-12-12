package machinetest;
@net.neoforged.fml.common.Mod("machinetest")
public final class NeoMachineTest {
    private static net.minecraft.server.MinecraftServer pending;
    public NeoMachineTest(net.neoforged.bus.api.IEventBus bus) {
        var registry=net.neoforged.neoforge.registries.DeferredRegister.create(net.minecraft.core.registries.Registries.DATA_COMPONENT_TYPE,"machinetest");
        registry.register("registry_type_component",()->ComponentProbe.TYPE);registry.register("resource_location_component",()->ComponentProbe.RESOURCE);registry.register(bus);
        net.neoforged.neoforge.common.NeoForge.EVENT_BUS.addListener((net.neoforged.neoforge.event.server.ServerStartedEvent e) -> pending=e.getServer());
        net.neoforged.neoforge.common.NeoForge.EVENT_BUS.addListener((net.neoforged.neoforge.event.tick.ServerTickEvent.Post e) -> {
            MachineProbe.poll(e.getServer());
            if(pending==e.getServer()){pending=null;MachineProbe.run(e.getServer());}
        });
    }
}
