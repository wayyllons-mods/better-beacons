package dev.betterbeacons.neoforge.mixin;

import dev.betterbeacons.client.BeamLimits;
import net.minecraft.client.renderer.blockentity.BeaconRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.state.BeaconRenderState;
import net.minecraft.world.level.block.entity.BeaconBeamOwner;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.phys.AABB;
import org.spongepowered.asm.mixin.Mixin;

/**
 * NeoForge-only: NeoForge frustum-culls block entity renderers using getRenderBoundingBox, which for
 * beacons ends at the absolute Y = BeaconRenderer.MAX_RENDER_Y (2048). Extend it up to the same limit the
 * beam itself uses so the (now unbounded) beam is not culled when the camera is far above that height.
 * Vanilla/Fabric does no frustum culling for globally rendered block entities, so no counterpart is needed.
 * <p>
 * Since NeoForge 26.4, BeaconRenderer no longer overrides getRenderBoundingBox; the beacon box comes from a
 * type switch in IBlockEntityRendererExtension's default method. This mixin therefore adds the override to
 * BeaconRenderer (only used for beacons) and widens NeoForge's default result.
 */
@Mixin(BeaconRenderer.class)
public abstract class BeaconRendererNeoForgeMixin<T extends BlockEntity & BeaconBeamOwner> implements BlockEntityRenderer<T, BeaconRenderState> {
    @Override
    public AABB getRenderBoundingBox(T blockEntity) {
        AABB original = BlockEntityRenderer.super.getRenderBoundingBox(blockEntity);
        return new AABB(original.minX, original.minY, original.minZ, original.maxX, Math.max(original.maxY, original.minY + BeamLimits.MAX_TOP_ABOVE_BEACON + 1.0), original.maxZ);
    }
}
