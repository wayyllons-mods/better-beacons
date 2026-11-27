package dev.betterbeacons;

/** Duck interface implemented by {@code BeaconMenu} through {@code BeaconMenuMixin}. */
public interface BeaconMenuExtension {
    int STORAGE_SLOT_START = 37;
    int STORAGE_SLOT_END = STORAGE_SLOT_START + BeaconStorage.SIZE;
    /** Menu button id used for the spawn-blocking toggle (clickMenuButton). */
    int BUTTON_TOGGLE_SPAWN_BLOCKING = 0;

    boolean betterbeacons$isSpawnBlocking();

    int betterbeacons$getPhysicalLevel();

    int betterbeacons$getStoredCount();
}
