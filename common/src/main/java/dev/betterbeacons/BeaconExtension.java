package dev.betterbeacons;

/** Duck interface implemented by {@code BeaconBlockEntity} through {@code BeaconBlockEntityMixin}. */
public interface BeaconExtension {
    BeaconStorage betterbeacons$getStorage();

    boolean betterbeacons$isSpawnBlocking();

    void betterbeacons$setSpawnBlocking(boolean value);

    /** Last vanilla pyramid scan result (0-4). */
    int betterbeacons$getPhysicalLevel();

    /** Request a prompt level re-evaluation (storage changed). */
    void betterbeacons$markLevelDirty();
}
