package dev.betterbeacons.mixin;

import dev.betterbeacons.SpawnBlockers;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.level.NaturalSpawner;
import net.minecraft.world.level.StructureManager;
import net.minecraft.world.level.biome.MobSpawnSettings;
import net.minecraft.world.level.chunk.ChunkGenerator;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Natural MONSTER-category spawning goes through spawnCategoryForPosition, which checks every candidate
 * position with isValidSpawnPostitionForType before any entity is constructed. Chunk-generation spawns
 * (spawnMobsForChunkGeneration) only ever use the CREATURE category, so nothing is needed there.
 */
@Mixin(NaturalSpawner.class)
public abstract class NaturalSpawnerMixin {
    @Inject(method = "isValidSpawnPostitionForType", at = @At("HEAD"), cancellable = true)
    private static void betterbeacons$blockHostileSpawns(
        ServerLevel level,
        MobCategory mobCategory,
        StructureManager structureManager,
        ChunkGenerator generator,
        MobSpawnSettings.SpawnerData currentSpawnData,
        BlockPos.MutableBlockPos pos,
        double nearestPlayerDistanceSqr,
        CallbackInfoReturnable<Boolean> cir
    ) {
        if (mobCategory == MobCategory.MONSTER && SpawnBlockers.isBlocked(level, pos)) {
            cir.setReturnValue(false);
        }
    }
}
