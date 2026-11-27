package dev.betterbeacons;

import it.unimi.dsi.fastutil.longs.Long2ObjectMap;
import it.unimi.dsi.fastutil.longs.Long2ObjectOpenHashMap;
import it.unimi.dsi.fastutil.objects.ObjectIterator;
import java.util.Map;
import java.util.WeakHashMap;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;

/**
 * Per-level registry of active, spawn-blocking beacons. Beacons refresh their entry every tick;
 * entries are removed when the block entity is removed, and ignored/dropped if not refreshed for
 * {@link #STALE_TICKS} (e.g. the beacon's chunk stopped ticking). Lookups are a scan over the
 * (small) number of registered beacons, with no world access.
 */
public final class SpawnBlockers {
    public static final long STALE_TICKS = 100L;
    private static final Map<ServerLevel, Long2ObjectMap<Entry>> LEVELS = new WeakHashMap<>();

    private SpawnBlockers() {
    }

    private record Entry(int x, int z, int range, long lastRefresh) {
    }

    public static synchronized void refresh(ServerLevel level, BlockPos pos, int range) {
        LEVELS.computeIfAbsent(level, l -> new Long2ObjectOpenHashMap<>())
            .put(pos.asLong(), new Entry(pos.getX(), pos.getZ(), range, level.getGameTime()));
    }

    public static synchronized void remove(ServerLevel level, BlockPos pos) {
        Long2ObjectMap<Entry> map = LEVELS.get(level);
        if (map != null) {
            map.remove(pos.asLong());
        }
    }

    /** True if a fresh, active, toggled-on beacon covers this block column (any Y). */
    public static synchronized boolean isBlocked(ServerLevel level, int x, int z) {
        Long2ObjectMap<Entry> map = LEVELS.get(level);
        if (map == null || map.isEmpty()) {
            return false;
        }
        long now = level.getGameTime();
        boolean blocked = false;
        ObjectIterator<Entry> it = map.values().iterator();
        while (it.hasNext()) {
            Entry e = it.next();
            long age = now - e.lastRefresh;
            if (age > STALE_TICKS || age < 0) {
                it.remove();
                continue;
            }
            // Same horizontal footprint as the effect box: AABB(pos).inflate(range) covers blocks
            // [pos - range, pos + range] inclusive.
            if (!blocked && Math.abs(x - e.x) <= e.range && Math.abs(z - e.z) <= e.range) {
                blocked = true;
            }
        }
        return blocked;
    }

    public static boolean isBlocked(ServerLevel level, BlockPos pos) {
        return isBlocked(level, pos.getX(), pos.getZ());
    }
}
