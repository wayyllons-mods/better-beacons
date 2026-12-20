package dev.betterbeacons.mixin.client;

import dev.betterbeacons.client.BeaconPanel;
import dev.betterbeacons.client.SpawnToggleButton;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.gui.screens.inventory.BeaconScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.BeaconMenu;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(BeaconScreen.class)
public abstract class BeaconScreenMixin extends AbstractContainerScreen<BeaconMenu> {
    private BeaconScreenMixin(BeaconMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title);
    }

    /** Right after super.init() computed leftPos: shift the vanilla GUI right so GUI + side panel stay centred. */
    @Inject(
        method = "init",
        at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/screens/inventory/AbstractContainerScreen;init()V", shift = At.Shift.AFTER)
    )
    private void betterbeacons$shiftGui(CallbackInfo ci) {
        this.leftPos += BeaconPanel.SHIFT;
        // 26.4: super.init() already built the slot widgets from the unshifted leftPos; move them along.
        this.updateScreenPositions();
    }

    @Inject(method = "init", at = @At("TAIL"))
    private void betterbeacons$addToggle(CallbackInfo ci) {
        this.addRenderableWidget(new SpawnToggleButton(
            this.leftPos + BeaconPanel.TOGGLE_REL_X,
            this.topPos + BeaconPanel.TOGGLE_REL_Y,
            BeaconPanel.TOGGLE_WIDTH,
            BeaconPanel.TOGGLE_HEIGHT,
            this.menu
        ));
    }

    /**
     * Vanilla draws its background at (width - imageWidth) / 2 instead of leftPos; translate the
     * vanilla part of the background by our shift (after the screen-wide background was drawn).
     */
    @Inject(
        method = "extractBackground",
        at = @At(
            value = "INVOKE",
            target = "Lnet/minecraft/client/gui/screens/inventory/AbstractContainerScreen;extractBackground(Lnet/minecraft/client/gui/GuiGraphicsExtractor;)V",
            shift = At.Shift.AFTER
        )
    )
    private void betterbeacons$beginShiftedBackground(GuiGraphicsExtractor graphics, CallbackInfo ci) {
        graphics.pose().pushMatrix();
        graphics.pose().translate(this.leftPos - (this.width - this.imageWidth) / 2, 0.0F);
    }

    @Inject(method = "extractBackground", at = @At("TAIL"))
    private void betterbeacons$endShiftedBackground(GuiGraphicsExtractor graphics, CallbackInfo ci) {
        graphics.pose().popMatrix();
        BeaconPanel.extractBackground(graphics, this.leftPos, this.topPos, this.menu);
    }

    @Inject(method = "extractLabels", at = @At("TAIL"))
    private void betterbeacons$extractPanelLabels(GuiGraphicsExtractor graphics, CallbackInfo ci) {
        BeaconPanel.extractLabels(graphics, this.font, this.menu);
    }

    /** Clicks on the side panel are not "outside" the GUI (otherwise a carried stack would be dropped). */
    @Override
    protected boolean hasClickedOutside(double mx, double my) {
        return super.hasClickedOutside(mx, my) && !BeaconPanel.contains(mx, my, this.leftPos, this.topPos);
    }
}
