package com.cobbleserverutils.client;

/** Marks an editor or admin screen, so the shared controls draw with the neon kit there and stay as they are for players. */
public interface NeonEditor {
    default boolean neon() { return true; }
}
