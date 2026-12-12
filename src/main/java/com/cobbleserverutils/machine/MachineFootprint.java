package com.cobbleserverutils.machine;

/** Stable persisted indices for a two by two by three block cabinet. */
public final class MachineFootprint {
    public static final int PARTS = 12;
    public static int x(int part) { return part % 2; }
    public static int z(int part) { return (part / 2) % 2; }
    public static int y(int part) { return part / 4; }
    private MachineFootprint() {}
}
