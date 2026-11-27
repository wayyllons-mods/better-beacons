package dev.betterbeacons;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public final class BetterBeacons {
    public static final String MOD_ID = "betterbeacons";
    public static final String MOD_NAME = "Better Beacons";
    public static final Logger LOGGER = LoggerFactory.getLogger(MOD_NAME);

    private BetterBeacons() {
    }

    /** Called by each loader's entrypoint. Nothing needs registering; all behaviour lives in mixins. */
    public static void init(String loader) {
        LOGGER.info("{} initialised on {}", MOD_NAME, loader);
    }
}
