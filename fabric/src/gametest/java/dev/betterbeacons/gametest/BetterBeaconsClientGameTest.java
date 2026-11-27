package dev.betterbeacons.gametest;

import dev.betterbeacons.BeaconExtension;
import dev.betterbeacons.client.SpawnToggleButton;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestServerContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.client.gui.screens.inventory.BeaconScreen;
import net.minecraft.core.BlockPos;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.entity.BeaconBlockEntity;

/**
 * Client game test: opens the beacon GUI (screenshots with the toggle on/off) and looks at the beam from far
 * above the build limit. Screenshots land in the client game test run directory.
 */
public class BetterBeaconsClientGameTest implements FabricClientGameTest {
    @Override
    public void runTest(ClientGameTestContext context) {
        try (TestSingleplayerContext singleplayer = context.worldBuilder().create()) {
            TestServerContext server = singleplayer.getServer();
            BlockPos playerPos = server.computeOnServer(s -> firstPlayer(s).blockPosition());
            BlockPos beaconPos = playerPos.offset(4, 0, 0);
            int x = beaconPos.getX();
            int y = beaconPos.getY();
            int z = beaconPos.getZ();
            server.runCommand("gamerule spawn_mobs false");
            server.runCommand("time set midnight");
            server.runCommand("weather clear");
            server.runCommand("fill " + (x - 1) + " " + (y - 1) + " " + (z - 1) + " " + (x + 1) + " " + (y - 1) + " " + (z + 1) + " iron_block");
            server.runCommand("fill " + x + " " + (y + 1) + " " + z + " " + x + " " + (y + 300) + " " + z + " air");
            server.runCommand("setblock " + x + " " + y + " " + z + " beacon");
            server.waitFor(s -> beacon(s, beaconPos) != null && beaconLevels(s, beaconPos) > 0, 400);
            server.runOnServer(s -> {
                var storage = ((BeaconExtension) beacon(s, beaconPos)).betterbeacons$getStorage();
                storage.setItem(0, new ItemStack(Items.IRON_BLOCK, 64));
                storage.setItem(1, new ItemStack(Items.GOLD_BLOCK, 64));
                storage.setItem(2, new ItemStack(Items.DIAMOND_BLOCK, 32));
                ServerPlayer player = firstPlayer(s);
                player.getInventory().setItem(0, new ItemStack(Items.IRON_INGOT, 3));
                player.getInventory().setItem(1, new ItemStack(Items.EMERALD_BLOCK, 64));
            });
            context.waitTicks(5);
            server.runOnServer(s -> firstPlayer(s).openMenu(beacon(s, beaconPos)));
            context.waitForScreen(BeaconScreen.class);
            context.waitTicks(10);
            context.takeScreenshot("betterbeacons-gui-on");

            context.runOnClient(mc -> mc.gui.screen().children().stream()
                .filter(w -> w instanceof SpawnToggleButton)
                .map(w -> (SpawnToggleButton) w)
                .findFirst()
                .orElseThrow(() -> new AssertionError("toggle button missing"))
                .onPress(null));
            server.waitFor(s -> !((BeaconExtension) beacon(s, beaconPos)).betterbeacons$isSpawnBlocking(), 40);
            context.waitTicks(5);
            context.takeScreenshot("betterbeacons-gui-off");
            context.runOnClient(mc -> mc.player.closeContainer());
            context.waitTicks(5);

            // Beam seen from far above the build limit
            for (int camY : new int[] {400, 3000, 10000}) {
                server.runOnServer(s -> {
                    ServerPlayer player = firstPlayer(s);
                    player.getAbilities().flying = true;
                    player.onUpdateAbilities();
                });
                server.runCommand("tp @p " + (x + 6.5) + " " + camY + " " + (z + 0.5) + " 90 -60");
                context.waitTicks(60);
                context.takeScreenshot("betterbeacons-beam-up-y" + camY);
                server.runCommand("tp @p " + (x + 6.5) + " " + camY + " " + (z + 0.5) + " 90 60");
                context.waitTicks(30);
                context.takeScreenshot("betterbeacons-beam-down-y" + camY);
            }
            // Far horizontally (beam radius scale > 1) and high up: piece boundaries must not show seams
            // Beam radius scale > 1 needs > 96 blocks horizontal distance; raise the (test-default 5 chunk) view distance.
            server.runOnServer(s -> s.getPlayerList().setViewDistance(12));
            context.runOnClient(mc -> {
                mc.options.renderDistance().set(12);
                mc.options.broadcastOptions();
            });
            for (int[] far : new int[][] {{150, 100}, {150, 3000}}) {
                server.runCommand("tp @p " + (x + far[0] + 0.5) + " " + far[1] + " " + (z + 0.5) + " 90 -20");
                context.waitTicks(150);
                context.takeScreenshot("betterbeacons-beam-far" + far[0] + "-y" + far[1]);
            }
        }
    }

    private static ServerPlayer firstPlayer(MinecraftServer server) {
        return server.getPlayerList().getPlayers().getFirst();
    }

    private static BeaconBlockEntity beacon(MinecraftServer server, BlockPos pos) {
        return server.overworld().getBlockEntity(pos) instanceof BeaconBlockEntity be ? be : null;
    }

    private static int beaconLevels(MinecraftServer server, BlockPos pos) {
        return ((dev.betterbeacons.gametest.mixin.BeaconBlockEntityTestAccess) beacon(server, pos)).betterbeaconsTest$getLevels();
    }
}
