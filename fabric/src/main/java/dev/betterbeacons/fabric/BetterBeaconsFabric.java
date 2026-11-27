package dev.betterbeacons.fabric;

import dev.betterbeacons.BetterBeacons;
import net.fabricmc.api.ModInitializer;

public final class BetterBeaconsFabric implements ModInitializer {
    @Override
    public void onInitialize() {
        BetterBeacons.init("Fabric");
    }
}
