package dev.betterbeacons;

/**
 * Level / range rules. "Cumulative" is the number of base blocks a full vanilla-style pyramid of that
 * many layers contains (9, 34, 83, 164, ...); stored blocks count as additional pyramid blocks.
 */
public final class BeaconLevels {
    public static final int MAX_LEVEL = 6;
    /** CUMULATIVE[L] = blocks needed for level L. Index 0 is unused (0). */
    private static final int[] CUMULATIVE = {0, 9, 34, 83, 164, 285, 454};
    private static final int[] RANGE = {0, 20, 30, 40, 50, 75, 100};

    private BeaconLevels() {
    }

    public static int cumulative(int level) {
        return CUMULATIVE[Math.max(0, Math.min(MAX_LEVEL, level))];
    }

    /**
     * @param physLevel vanilla pyramid scan result (0-4)
     * @param stored    number of base blocks held in the beacon's storage
     */
    public static int compute(int physLevel, int stored) {
        if (physLevel <= 0) {
            return 0;
        }
        int phys = Math.min(physLevel, 4);
        long total = (long) CUMULATIVE[phys] + Math.max(0, stored);
        int level = phys;
        while (level < MAX_LEVEL && CUMULATIVE[level + 1] <= total) {
            level++;
        }
        return level;
    }

    /** Effect / spawn-blocking range in blocks (horizontal half-width). */
    public static int range(int level) {
        if (level <= 0) {
            return 0;
        }
        return RANGE[Math.min(MAX_LEVEL, level)];
    }

    /** Stored blocks required (on top of the given pyramid) to reach {@code level}. */
    public static int storedNeededFor(int physLevel, int level) {
        return Math.max(0, cumulative(level) - cumulative(Math.min(physLevel, 4)));
    }
}
