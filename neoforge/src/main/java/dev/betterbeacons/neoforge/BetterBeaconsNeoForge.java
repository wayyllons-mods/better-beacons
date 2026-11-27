package dev.betterbeacons.neoforge;

import dev.betterbeacons.BetterBeacons;
import net.neoforged.fml.common.Mod;

@Mod(BetterBeacons.MOD_ID)
public final class BetterBeaconsNeoForge {
    public BetterBeaconsNeoForge() {
        BetterBeacons.init("NeoForge");
    }
}
