package dev.betterbeacons.neoforge.mixin;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import dev.betterbeacons.client.BeamLimits;
import net.minecraft.client.renderer.blockentity.BeaconRenderer;
import net.minecraft.world.phys.AABB;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/**
 * NeoForge-only: NeoForge frustum-culls block entity renderers using getRenderBoundingBox, which for
 * beacons ends at the absolute Y = BeaconRenderer.MAX_RENDER_Y (2048). Extend it up to the same limit the
 * beam itself uses so the (now unbounded) beam is not culled when the camera is far above that height.
 * Vanilla/Fabric does no frustum culling for globally rendered block entities, so no counterpart is needed.
 */
@Mixin(BeaconRenderer.class)
public abstract class BeaconRendererNeoForgeMixin {
    @ModifyReturnValue(method = "getRenderBoundingBox", at = @At("RETURN"))
    private AABB betterbeacons$unboundedBox(AABB original) {
        return new AABB(original.minX, original.minY, original.minZ, original.maxX, Math.max(original.maxY, original.minY + BeamLimits.MAX_TOP_ABOVE_BEACON + 1.0), original.maxZ);
    }
}
