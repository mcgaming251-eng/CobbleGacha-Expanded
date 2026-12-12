package com.cobbleserverutils.machine;
public final class MachineVariants {
    public record Variant(String id, String model, boolean claw) {}
    public static final Variant[] ALL = {
        new Variant("wish_machine", "classic", false),
        new Variant("wish_machine_neon", "neon", false),
        new Variant("wish_machine_solar", "solar", false),
        new Variant("wish_machine_lunar", "lunar", false),
        new Variant("wish_machine_verdant", "verdant", false),
        new Variant("wish_machine_glacial", "glacial", false),
        new Variant("wish_machine_rose", "rose", false),
        new Variant("wish_machine_crimson", "crimson", false),
        new Variant("wish_machine_obsidian", "obsidian", false),
        new Variant("wish_machine_copper", "copper", false),
        new Variant("wish_machine_claw", "claw", true),
        new Variant("wish_machine_claw_neon", "claw_neon", true),
        new Variant("wish_machine_claw_solar", "claw_solar", true),
        new Variant("wish_machine_claw_lunar", "claw_lunar", true),
        new Variant("wish_machine_claw_verdant", "claw_verdant", true),
        new Variant("wish_machine_claw_glacial", "claw_glacial", true),
        new Variant("wish_machine_claw_rose", "claw_rose", true),
        new Variant("wish_machine_claw_crimson", "claw_crimson", true),
        new Variant("wish_machine_claw_obsidian", "claw_obsidian", true),
        new Variant("wish_machine_claw_copper", "claw_copper", true)
    };
    public static Variant find(String id) {
        for (Variant v : ALL) if (v.id().equals(id)) return v;
        return ALL[0];
    }
    private MachineVariants() {}
}
