package dev.betterbeacons.mixin.client;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.blockentity.BeaconRenderer;
import net.minecraft.client.renderer.blockentity.state.BeaconRenderState;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import dev.betterbeacons.client.BeamLimits;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;

/**
 * Makes the top beam segment of a beacon appear infinitely tall: it always reaches at least the camera's
 * far plane above the camera. Tall segments are drawn as stacked 2048-block pieces (vanilla's top segment
 * height), so UVs stay in vanilla's range. Pieces entirely out of vertical view range are skipped.
 * <p>
 * Seamless tiling: per piece the glow's V span is 2048 (whole repeats) and the core's is 2048 * 2.5 / s, where
 * s is the distance-based beam radius scale. The radius scale is quantised so that 5120 / s is a whole number
 * (a width change below 0.1% at render distances), which makes both spans integral, so piece boundaries
 * are invisible.
 * <p>
 * Only {@code BeaconRenderer.submit} is touched, so End gateway beams (which call submitBeaconBeam directly)
 * keep vanilla behaviour.
 */
@Mixin(BeaconRenderer.class)
public abstract class BeaconRendererMixin {
    @Unique
    private static final int PIECE = 2048;
    @Unique
    private static final int MARGIN = 64;

    @Unique
    private static int betterbeacons$reach(CameraRenderState camera) {
        return (int) Math.ceil(Math.max(camera.depthFar, 256.0F)) + MARGIN;
    }

    /** Height of the last (open-ended) section: vanilla 2048, or up to the far plane above the camera. */
    @ModifyExpressionValue(method = "submit", at = @At(value = "CONSTANT", args = "intValue=2048"))
    private int betterbeacons$unboundedTopSegment(
        int vanillaHeight, @Local(argsOnly = true) BeaconRenderState state, @Local(argsOnly = true) CameraRenderState camera
    ) {
        int lastStart = 0;
        for (int i = 0; i < state.sections.size() - 1; i++) {
            lastStart += state.sections.get(i).height();
        }
        double cameraRelY = camera.pos.y - state.blockPos.getY();
        double top = Math.max(lastStart + (double) vanillaHeight, cameraRelY + betterbeacons$reach(camera));
        top = Math.min(top, (double) BeamLimits.MAX_TOP_ABOVE_BEACON);
        return (int) Math.max(vanillaHeight, Math.ceil(top - lastStart));
    }

    @WrapOperation(
        method = "submit",
        at = @At(
            value = "INVOKE",
            target = "Lnet/minecraft/client/renderer/blockentity/BeaconRenderer;submitBeaconBeam(Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/SubmitNodeCollector;FFIII)V"
        )
    )
    private void betterbeacons$submitInPieces(
        PoseStack poseStack, SubmitNodeCollector collector, float radiusScale, float animationTime, int beamStart, int height, int color,
        Operation<Void> original, @Local(argsOnly = true) BeaconRenderState state, @Local(argsOnly = true) CameraRenderState camera
    ) {
        // Quantise so that the core's V span per 2048-block piece (2048 * 2.5 / s) is a whole number.
        float repeats = Math.max(1, Math.round(PIECE * 2.5F / radiusScale));
        radiusScale = PIECE * 2.5F / repeats;
        if (height <= PIECE) {
            original.call(poseStack, collector, radiusScale, animationTime, beamStart, height, color);
            return;
        }
        double cameraRelY = camera.pos.y - state.blockPos.getY();
        int reach = betterbeacons$reach(camera);
        long end = (long) beamStart + height;
        for (long start = beamStart; start < end; start += PIECE) {
            long pieceEnd = Math.min(end, start + PIECE);
            if (pieceEnd < cameraRelY - reach) {
                continue; // entirely below the visible vertical range
            }
            if (start > cameraRelY + reach) {
                break;
            }
            original.call(poseStack, collector, radiusScale, animationTime, (int) start, (int) (pieceEnd - start), color);
        }
    }
}
