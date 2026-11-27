package dev.betterbeacons.gametest;

import dev.betterbeacons.BeaconExtension;
import dev.betterbeacons.BeaconLevels;
import dev.betterbeacons.BeaconMenuExtension;
import dev.betterbeacons.SpawnBlockers;
import dev.betterbeacons.gametest.mixin.BeaconBlockEntityTestAccess;
import dev.betterbeacons.gametest.mixin.NaturalSpawnerTestAccess;
import java.util.List;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.advancements.AdvancementHolder;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.valueproviders.ConstantInt;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.inventory.BeaconMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.biome.MobSpawnSettings;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BeaconBlockEntity;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.phys.AABB;

/** Server game tests. Common logic only, so running these on Fabric covers both loaders' shared code. */
public class BetterBeaconsGameTests {
    private static final BlockPos BEACON = new BlockPos(3, 2, 3);
    private static final int ACTIVATION_TICKS = 200;

    /** 3x3 iron base + beacon, beam open to the sky. */
    private static BeaconBlockEntity buildBeacon(GameTestHelper helper, boolean spawnBlocking) {
        for (int dx = -1; dx <= 1; dx++) {
            for (int dz = -1; dz <= 1; dz++) {
                helper.setBlock(BEACON.offset(dx, -1, dz), Blocks.IRON_BLOCK);
            }
        }
        helper.setBlock(BEACON, Blocks.BEACON);
        BeaconBlockEntity beacon = helper.getBlockEntity(BEACON, BeaconBlockEntity.class);
        ((BeaconExtension) beacon).betterbeacons$setSpawnBlocking(spawnBlocking);
        return beacon;
    }

    private static int levels(BeaconBlockEntity beacon) {
        return ((BeaconBlockEntityTestAccess) beacon).betterbeaconsTest$getLevels();
    }

    private static void expectLevel(GameTestHelper helper, BeaconBlockEntity beacon, int expected) {
        helper.assertValueEqual(levels(beacon), expected, "beacon level");
    }

    @GameTest
    public void levelFormula(GameTestHelper helper) {
        int[][] cases = {
            // phys, stored, expected
            {0, 1000, 0}, {1, 0, 1}, {1, 24, 1}, {1, 25, 2}, {1, 73, 2}, {1, 74, 3}, {1, 154, 3}, {1, 155, 4},
            {1, 275, 4}, {1, 276, 5}, {1, 444, 5}, {1, 445, 6}, {1, 576, 6},
            {2, 0, 2}, {3, 0, 3}, {4, 0, 4}, {4, 120, 4}, {4, 121, 5}, {4, 290, 6}, {2, 49, 3},
        };
        for (int[] c : cases) {
            helper.assertValueEqual(BeaconLevels.compute(c[0], c[1]), c[2], "level(phys=" + c[0] + ", stored=" + c[1] + ")");
        }
        int[] ranges = {0, 20, 30, 40, 50, 75, 100};
        for (int level = 0; level <= 6; level++) {
            helper.assertValueEqual(BeaconLevels.range(level), ranges[level], "range(" + level + ")");
        }
        helper.succeed();
    }

    @GameTest(maxTicks = 400, skyAccess = true)
    public void storedBlocksSetLevelAndPersist(GameTestHelper helper) {
        BeaconBlockEntity beacon = buildBeacon(helper, false);
        var storage = ((BeaconExtension) beacon).betterbeacons$getStorage();
        helper.startSequence()
            .thenWaitUntil(() -> expectLevel(helper, beacon, 1))
            .thenExecute(() -> storage.setItem(0, new ItemStack(Items.IRON_BLOCK, 24)))
            .thenExecuteAfter(3, () -> expectLevel(helper, beacon, 1))
            .thenExecute(() -> storage.setItem(1, new ItemStack(Items.GOLD_BLOCK, 1)))
            .thenExecuteAfter(3, () -> expectLevel(helper, beacon, 2))
            .thenExecute(() -> {
                // 445 stored, mixed types -> level 6
                storage.setItem(0, new ItemStack(Items.IRON_BLOCK, 64));
                storage.setItem(1, new ItemStack(Items.GOLD_BLOCK, 64));
                storage.setItem(2, new ItemStack(Items.DIAMOND_BLOCK, 64));
                storage.setItem(3, new ItemStack(Items.EMERALD_BLOCK, 64));
                storage.setItem(4, new ItemStack(Items.NETHERITE_BLOCK, 64));
                storage.setItem(5, new ItemStack(Items.IRON_BLOCK, 64));
                storage.setItem(6, new ItemStack(Items.IRON_BLOCK, 61));
            })
            .thenExecuteAfter(3, () -> expectLevel(helper, beacon, 6))
            .thenExecute(() -> {
                // Save / load round trip keeps storage and toggle
                ServerLevel level = helper.getLevel();
                CompoundTag tag = beacon.saveWithFullMetadata(level.registryAccess());
                BlockEntity loaded = BlockEntity.loadStatic(beacon.getBlockPos(), beacon.getBlockState(), tag, level.registryAccess());
                helper.assertTrue(loaded instanceof BeaconBlockEntity, "reloaded beacon");
                BeaconExtension ext = (BeaconExtension) loaded;
                helper.assertValueEqual(ext.betterbeacons$getStorage().countBaseBlocks(), 445, "stored count after reload");
                helper.assertFalse(ext.betterbeacons$isSpawnBlocking(), "toggle after reload");
                // vanilla beacon tag without our keys loads with defaults
                CompoundTag vanilla = tag.copy();
                vanilla.remove("betterbeacons:storage");
                vanilla.remove("betterbeacons:block_spawns");
                BeaconExtension plain = (BeaconExtension) BlockEntity.loadStatic(beacon.getBlockPos(), beacon.getBlockState(), vanilla, level.registryAccess());
                helper.assertValueEqual(plain.betterbeacons$getStorage().countBaseBlocks(), 0, "vanilla beacon storage");
                helper.assertTrue(plain.betterbeacons$isSpawnBlocking(), "vanilla beacon toggle default");
            })
            .thenExecute(() -> storage.removeItem(6, 61)) // 384 stored -> level 5
            .thenExecuteAfter(3, () -> expectLevel(helper, beacon, 5))
            .thenExecute(() -> helper.setBlock(BEACON.offset(0, -1, 0), Blocks.STONE)) // break the 3x3 base
            .thenWaitUntil(() -> expectLevel(helper, beacon, 0))
            .thenExecute(() -> helper.destroyBlock(BEACON))
            .thenExecuteAfter(2, () -> {
                helper.assertItemEntityPresent(Items.DIAMOND_BLOCK, BEACON, 3.0);
                helper.assertItemEntityPresent(Items.NETHERITE_BLOCK, BEACON, 3.0);
            })
            .thenSucceed();
    }

    @GameTest(maxTicks = 400, skyAccess = true)
    public void effectsFromBottomToSky(GameTestHelper helper) {
        BeaconBlockEntity beacon = buildBeacon(helper, false);
        ((BeaconBlockEntityTestAccess) beacon).betterbeaconsTest$setPrimaryPower(MobEffects.SPEED);
        helper.startSequence()
            .thenWaitUntil(() -> expectLevel(helper, beacon, 1))
            .thenExecute(() -> {
                ServerLevel level = helper.getLevel();
                BlockPos pos = beacon.getBlockPos();
                double cx = pos.getX() + 0.5;
                double cz = pos.getZ() + 0.5;
                ServerPlayer bottom = player(helper, cx, level.getMinY() + 0.5, cz);
                ServerPlayer sky = player(helper, cx, 5000.0, cz);
                ServerPlayer edge = player(helper, pos.getX() + 20.5, pos.getY(), cz); // bb.minX = x+20.2 < x+21
                ServerPlayer outside = player(helper, pos.getX() + 21.5, pos.getY(), cz); // bb.minX = x+21.2 >= x+21
                ServerPlayer below = player(helper, cx, level.getMinY() - 10.0, cz);
                try {
                    BeaconBlockEntityTestAccess.betterbeaconsTest$applyEffects(level, pos, 1, MobEffects.SPEED, null);
                    helper.assertTrue(bottom.hasEffect(MobEffects.SPEED), "player at min build height gets effect");
                    helper.assertTrue(sky.hasEffect(MobEffects.SPEED), "player at Y=5000 gets effect");
                    helper.assertTrue(edge.hasEffect(MobEffects.SPEED), "player at range edge gets effect");
                    helper.assertFalse(outside.hasEffect(MobEffects.SPEED), "player outside range gets no effect");
                    helper.assertFalse(below.hasEffect(MobEffects.SPEED), "player below min build height gets no effect");
                } finally {
                    for (ServerPlayer p : List.of(bottom, sky, edge, outside, below)) {
                        level.getServer().getPlayerList().remove(p);
                    }
                }
            })
            .thenSucceed();
    }

    private static ServerPlayer player(GameTestHelper helper, double x, double y, double z) {
        ServerPlayer player = helper.makeMockServerPlayerInLevel();
        player.snapTo(x, y, z);
        return player;
    }

    @GameTest(maxTicks = 400, skyAccess = true)
    public void spawnBlockingToggle(GameTestHelper helper) {
        BeaconBlockEntity beacon = buildBeacon(helper, true);
        BeaconExtension ext = (BeaconExtension) beacon;
        helper.startSequence()
            .thenWaitUntil(() -> expectLevel(helper, beacon, 1))
            .thenIdle(2)
            .thenExecute(() -> {
                ServerLevel level = helper.getLevel();
                BlockPos pos = beacon.getBlockPos();
                helper.assertTrue(SpawnBlockers.isBlocked(level, pos.getX() + 20, pos.getZ() - 20), "corner inside range blocked");
                helper.assertTrue(SpawnBlockers.isBlocked(level, pos.above(4000)), "column far above blocked");
                helper.assertFalse(SpawnBlockers.isBlocked(level, pos.getX() + 21, pos.getZ()), "outside range not blocked");
                // Hook in NaturalSpawner vetoes MONSTER spawns inside the area before any entity exists
                BlockPos.MutableBlockPos spawnPos = pos.offset(5, 0, 5).mutable();
                boolean valid = NaturalSpawnerTestAccess.betterbeaconsTest$isValidSpawnPositionForType(
                    level, MobCategory.MONSTER, level.structureManager(), level.getChunkSource().getGenerator(),
                    new MobSpawnSettings.SpawnerData(EntityTypes.ZOMBIE, ConstantInt.of(1)), spawnPos, 1000.0
                );
                helper.assertFalse(valid, "monster spawn inside range vetoed");
                ext.betterbeacons$setSpawnBlocking(false);
                helper.assertFalse(SpawnBlockers.isBlocked(level, pos), "toggle off unblocks immediately");
            })
            .thenExecuteAfter(5, () -> helper.assertFalse(SpawnBlockers.isBlocked(helper.getLevel(), beacon.getBlockPos()), "stays unblocked while off"))
            .thenExecute(() -> ext.betterbeacons$setSpawnBlocking(true))
            .thenExecuteAfter(2, () -> helper.assertTrue(SpawnBlockers.isBlocked(helper.getLevel(), beacon.getBlockPos()), "toggle on blocks again"))
            .thenExecute(() -> helper.setBlock(BEACON.above(), Blocks.STONE)) // obstruct the beam
            .thenWaitUntil(() -> helper.assertFalse(SpawnBlockers.isBlocked(helper.getLevel(), beacon.getBlockPos()), "obstructed beacon does not block"))
            .thenExecute(() -> {
                helper.setBlock(BEACON.above(), Blocks.AIR);
                helper.destroyBlock(BEACON);
                helper.assertFalse(SpawnBlockers.isBlocked(helper.getLevel(), beacon.getBlockPos()), "removed beacon does not block");
            })
            .thenSucceed();
    }

    @GameTest(maxTicks = 400, skyAccess = true)
    public void menuShiftClickAndToggle(GameTestHelper helper) {
        BeaconBlockEntity beacon = buildBeacon(helper, false);
        helper.startSequence()
            .thenWaitUntil(() -> expectLevel(helper, beacon, 1))
            .thenExecute(() -> {
                ServerLevel level = helper.getLevel();
                BlockPos pos = beacon.getBlockPos();
                ServerPlayer player = player(helper, pos.getX() + 0.5, pos.getY() + 1, pos.getZ() + 0.5);
                try {
                    player.getInventory().clearContent();
                    player.getInventory().setItem(9, new ItemStack(Items.IRON_BLOCK, 64)); // menu slot 1
                    player.getInventory().setItem(10, new ItemStack(Items.IRON_BLOCK, 64)); // menu slot 2
                    player.getInventory().setItem(0, new ItemStack(Items.IRON_INGOT, 1)); // hotbar -> menu slot 28 (vanilla only shift-moves single items)
                    BeaconMenu menu = (BeaconMenu) beacon.createMenu(1, player.getInventory(), player);
                    helper.assertTrue(menu != null, "menu created");
                    helper.assertValueEqual(menu.slots.size(), 46, "slot count");

                    menu.quickMoveStack(player, 1);
                    helper.assertValueEqual(((BeaconExtension) beacon).betterbeacons$getStorage().countBaseBlocks(), 64, "stored after shift-click");
                    helper.assertTrue(player.getInventory().getItem(9).isEmpty(), "source slot emptied");

                    // Payment item still goes to the payment slot (one item)
                    menu.quickMoveStack(player, 28);
                    helper.assertValueEqual(menu.slots.get(0).getItem().getCount(), 1, "payment slot");
                    helper.assertTrue(player.getInventory().getItem(0).isEmpty(), "ingot moved");

                    // Storage -> inventory
                    menu.quickMoveStack(player, BeaconMenuExtension.STORAGE_SLOT_START);
                    helper.assertValueEqual(((BeaconExtension) beacon).betterbeacons$getStorage().countBaseBlocks(), 0, "storage emptied");
                    int ironInInventory = player.getInventory().countItem(Items.IRON_BLOCK);
                    helper.assertValueEqual(ironInInventory, 128, "no iron lost or duplicated");

                    // Toggle via menu button
                    helper.assertFalse(((BeaconMenuExtension) menu).betterbeacons$isSpawnBlocking(), "toggle initially off");
                    helper.assertTrue(menu.clickMenuButton(player, BeaconMenuExtension.BUTTON_TOGGLE_SPAWN_BLOCKING), "button accepted");
                    helper.assertTrue(((BeaconExtension) beacon).betterbeacons$isSpawnBlocking(), "toggle on after click");
                    helper.assertTrue(menu.clickMenuButton(player, BeaconMenuExtension.BUTTON_TOGGLE_SPAWN_BLOCKING), "button accepted again");
                    helper.assertFalse(((BeaconExtension) beacon).betterbeacons$isSpawnBlocking(), "toggle off after second click");
                    helper.assertFalse(menu.clickMenuButton(player, 7), "unknown button rejected");
                    // Fill storage completely then shift-click more: must fall back to vanilla move without looping
                    for (int i = 0; i < 9; i++) {
                        ((BeaconExtension) beacon).betterbeacons$getStorage().setItem(i, new ItemStack(Items.GOLD_BLOCK, 64));
                    }
                    menu.quickMoveStack(player, 1);
                    helper.assertValueEqual(player.getInventory().countItem(Items.IRON_BLOCK), 128, "full storage: iron stays in inventory");
                    helper.assertValueEqual(((BeaconExtension) beacon).betterbeacons$getStorage().countBaseBlocks(), 576, "full storage unchanged");
                    menu.removed(player);
                } finally {
                    level.getServer().getPlayerList().remove(player);
                }
            })
            .thenSucceed();
    }

    private static boolean hasAdvancement(ServerPlayer player, String path) {
        AdvancementHolder holder = player.level().getServer().getAdvancements().get(Identifier.withDefaultNamespace(path));
        return holder != null && player.getAdvancements().getOrStartProgress(holder).isDone();
    }

    private static void buildBase(GameTestHelper helper) {
        for (int dx = -1; dx <= 1; dx++) {
            for (int dz = -1; dz <= 1; dz++) {
                helper.setBlock(BEACON.offset(dx, -1, dz), Blocks.IRON_BLOCK);
            }
        }
    }

    /** Base first, beacon placed last: vanilla fires CONSTRUCT_BEACON (advancement) on activation. */
    @GameTest(maxTicks = 400, skyAccess = true)
    public void baseFirstGrantsAdvancement(GameTestHelper helper) {
        BlockPos abs = helper.absolutePos(BEACON);
        ServerPlayer player = player(helper, abs.getX() + 1.5, abs.getY(), abs.getZ() + 1.5);
        buildBase(helper);
        helper.setBlock(BEACON, Blocks.BEACON);
        BeaconBlockEntity beacon = helper.getBlockEntity(BEACON, BeaconBlockEntity.class);
        ((BeaconExtension) beacon).betterbeacons$setSpawnBlocking(false);
        helper.startSequence()
            .thenWaitUntil(() -> expectLevel(helper, beacon, 1))
            .thenExecute(() -> {
                try {
                    helper.assertTrue(hasAdvancement(player, "nether/create_beacon"), "create_beacon granted for base-first placement");
                    helper.assertFalse(hasAdvancement(player, "nether/create_full_beacon"), "create_full_beacon not granted at level 1");
                } finally {
                    helper.getLevel().getServer().getPlayerList().remove(player);
                }
            })
            .thenSucceed();
    }

    /** Stored blocks present when the beacon first activates: the trigger receives the effective level (4). */
    @GameTest(maxTicks = 400, skyAccess = true)
    public void storedBlocksGrantFullBeaconAdvancement(GameTestHelper helper) {
        BlockPos abs = helper.absolutePos(BEACON);
        ServerPlayer player = player(helper, abs.getX() + 1.5, abs.getY(), abs.getZ() + 1.5);
        buildBase(helper);
        helper.setBlock(BEACON, Blocks.BEACON);
        BeaconBlockEntity beacon = helper.getBlockEntity(BEACON, BeaconBlockEntity.class);
        ((BeaconExtension) beacon).betterbeacons$setSpawnBlocking(false);
        var storage = ((BeaconExtension) beacon).betterbeacons$getStorage();
        storage.setItem(0, new ItemStack(Items.IRON_BLOCK, 64));
        storage.setItem(1, new ItemStack(Items.IRON_BLOCK, 64));
        storage.setItem(2, new ItemStack(Items.IRON_BLOCK, 27)); // 155 stored + 9 = 164 -> level 4
        helper.startSequence()
            .thenWaitUntil(() -> expectLevel(helper, beacon, 4))
            .thenExecute(() -> {
                try {
                    helper.assertTrue(hasAdvancement(player, "nether/create_beacon"), "create_beacon granted");
                    helper.assertTrue(hasAdvancement(player, "nether/create_full_beacon"), "create_full_beacon granted with effective level 4");
                } finally {
                    helper.getLevel().getServer().getPlayerList().remove(player);
                }
            })
            .thenSucceed();
    }

    /** Break and re-place the beacon while a menu is open: the old menu is invalid and nothing can be withdrawn twice. */
    @GameTest(maxTicks = 400, skyAccess = true)
    public void replacedBeaconInvalidatesOpenMenu(GameTestHelper helper) {
        BeaconBlockEntity beacon = buildBeacon(helper, false);
        helper.startSequence()
            .thenWaitUntil(() -> expectLevel(helper, beacon, 1))
            .thenExecute(() -> {
                ServerLevel level = helper.getLevel();
                BlockPos pos = beacon.getBlockPos();
                ServerPlayer player = player(helper, pos.getX() + 0.5, pos.getY() + 1, pos.getZ() + 0.5);
                try {
                    player.getInventory().clearContent();
                    ((BeaconExtension) beacon).betterbeacons$getStorage().setItem(0, new ItemStack(Items.DIAMOND_BLOCK, 64));
                    BeaconMenu menu = (BeaconMenu) beacon.createMenu(1, player.getInventory(), player);
                    helper.assertTrue(menu.stillValid(player), "menu valid before break");
                    var slot = menu.slots.get(BeaconMenuExtension.STORAGE_SLOT_START);
                    helper.assertValueEqual(slot.getItem().getCount(), 64, "slot shows stored blocks");

                    helper.destroyBlock(BEACON);
                    helper.setBlock(BEACON, Blocks.BEACON);
                    BeaconBlockEntity replacement = helper.getBlockEntity(BEACON, BeaconBlockEntity.class);
                    helper.assertTrue(replacement != beacon, "new block entity");

                    helper.assertFalse(menu.stillValid(player), "old menu invalid after replacement");
                    helper.assertTrue(slot.getItem().isEmpty(), "old storage slot empty");
                    helper.assertFalse(slot.mayPickup(player), "old storage slot cannot be picked up");
                    helper.assertFalse(slot.mayPlace(new ItemStack(Items.IRON_BLOCK)), "old storage slot rejects items");
                    menu.quickMoveStack(player, BeaconMenuExtension.STORAGE_SLOT_START);
                    helper.assertValueEqual(player.getInventory().countItem(Items.DIAMOND_BLOCK), 0, "nothing withdrawn from old storage");
                    helper.assertValueEqual(((BeaconExtension) replacement).betterbeacons$getStorage().countBaseBlocks(), 0, "new beacon storage empty");
                    int dropped = 0;
                    for (ItemEntity item : level.getEntitiesOfClass(ItemEntity.class, new AABB(pos).inflate(3.0))) {
                        if (item.getItem().is(Items.DIAMOND_BLOCK)) {
                            dropped += item.getItem().getCount();
                        }
                    }
                    helper.assertValueEqual(dropped, 64, "dropped diamond blocks (item count conserved)");
                    menu.removed(player);
                } finally {
                    level.getServer().getPlayerList().remove(player);
                }
            })
            .thenSucceed();
    }
}
