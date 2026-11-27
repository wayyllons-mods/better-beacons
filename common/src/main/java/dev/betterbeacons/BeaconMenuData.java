package dev.betterbeacons;

import net.minecraft.world.inventory.ContainerData;

/**
 * Wraps the beacon block entity's vanilla 3-value {@link ContainerData} and appends two values:
 * index 3 = spawn-blocking toggle (0/1), index 4 = physical pyramid level (0-4).
 * Also carries the beacon's storage container into the menu constructor.
 */
public final class BeaconMenuData implements ContainerData {
    public static final int DATA_SPAWN_BLOCKING = 3;
    public static final int DATA_PHYSICAL_LEVEL = 4;
    public static final int COUNT = 5;

    private final ContainerData vanilla;
    private final BeaconExtension beacon;

    public BeaconMenuData(ContainerData vanilla, BeaconExtension beacon) {
        this.vanilla = vanilla;
        this.beacon = beacon;
    }

    public BeaconStorage storage() {
        return this.beacon.betterbeacons$getStorage();
    }

    @Override
    public int get(int id) {
        return switch (id) {
            case DATA_SPAWN_BLOCKING -> this.beacon.betterbeacons$isSpawnBlocking() ? 1 : 0;
            case DATA_PHYSICAL_LEVEL -> this.beacon.betterbeacons$getPhysicalLevel();
            default -> this.vanilla.get(id);
        };
    }

    @Override
    public void set(int id, int value) {
        switch (id) {
            case DATA_SPAWN_BLOCKING -> this.beacon.betterbeacons$setSpawnBlocking(value != 0);
            case DATA_PHYSICAL_LEVEL -> {
                // derived value, read-only
            }
            default -> this.vanilla.set(id, value);
        }
    }

    @Override
    public int getCount() {
        return COUNT;
    }
}
