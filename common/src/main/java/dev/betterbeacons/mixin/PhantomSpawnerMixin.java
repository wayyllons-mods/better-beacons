package dev.betterbeacons.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import dev.betterbeacons.SpawnBlockers;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.PhantomSpawner;
import net.minecraft.world.level.material.FluidState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** Phantoms: veto the spawn position check (before any Phantom is constructed). */
@Mixin(PhantomSpawner.class)
public abstract class PhantomSpawnerMixin {
    @WrapOperation(
        method = "tick",
        at = @At(
            value = "INVOKE",
            target = "Lnet/minecraft/world/level/NaturalSpawner;isValidEmptySpawnBlock(Lnet/minecraft/world/level/BlockGetter;Lnet/minecraft/core/BlockPos;Lnet/minecraft/world/level/block/state/BlockState;Lnet/minecraft/world/level/material/FluidState;Lnet/minecraft/world/entity/EntityType;)Z"
        )
    )
    private boolean betterbeacons$blockPhantoms(
        BlockGetter getter, BlockPos pos, BlockState state, FluidState fluid, EntityType<?> type, Operation<Boolean> original, ServerLevel level, boolean spawnEnemies
    ) {
        return original.call(getter, pos, state, fluid, type) && !SpawnBlockers.isBlocked(level, pos);
    }
}
