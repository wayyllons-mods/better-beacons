package dev.betterbeacons.gametest.mixin;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.level.NaturalSpawner;
import net.minecraft.world.level.StructureManager;
import net.minecraft.world.level.biome.MobSpawnSettings;
import net.minecraft.world.level.chunk.ChunkGenerator;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Invoker;

@Mixin(NaturalSpawner.class)
public interface NaturalSpawnerTestAccess {
    @Invoker("isValidSpawnPostitionForType")
    static boolean betterbeaconsTest$isValidSpawnPositionForType(
        ServerLevel level, MobCategory category, StructureManager structureManager, ChunkGenerator generator,
        MobSpawnSettings.SpawnerData data, BlockPos.MutableBlockPos pos, double nearestPlayerDistanceSqr
    ) {
        throw new AssertionError();
    }
}
