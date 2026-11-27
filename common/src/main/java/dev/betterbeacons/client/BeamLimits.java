package dev.betterbeacons.client;

/** Shared limits for the "endless" beacon beam (used by the common renderer mixin and the NeoForge bounding box). */
public final class BeamLimits {
    /**
     * Upper bound for the beam top, in blocks above the beacon. Players cannot get much beyond |Y| = 2e7, so
     * 4e7 above the beacon is out of reach for any camera while staying far below int overflow.
     */
    public static final int MAX_TOP_ABOVE_BEACON = 40_000_000;

    private BeamLimits() {
    }
}
