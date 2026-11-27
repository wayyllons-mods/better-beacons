package dev.betterbeacons.mixin;

import dev.betterbeacons.BeaconMenuData;
import dev.betterbeacons.BeaconMenuExtension;
import dev.betterbeacons.BeaconStorage;
import dev.betterbeacons.StorageSlot;
import net.minecraft.world.Container;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.BeaconMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.inventory.ContainerLevelAccess;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import org.jspecify.annotations.Nullable;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyArg;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(BeaconMenu.class)
public abstract class BeaconMenuMixin extends AbstractContainerMenu implements BeaconMenuExtension {
    /** Menu-relative position of the side panel's 3x3 grid (the panel sits left of the vanilla GUI). */
    @Unique
    private static final int STORAGE_X = -71;
    @Unique
    private static final int STORAGE_Y = 19;

    @Shadow
    @Final
    private ContainerData beaconData;

    @Unique
    private BeaconStorage betterbeacons$storage;

    private BeaconMenuMixin(@Nullable MenuType<?> menuType, int containerId) {
        super(menuType, containerId);
    }

    /** Client-side constructor: make room for the two extra synced data values. */
    @ModifyArg(
        method = "<init>(ILnet/minecraft/world/Container;)V",
        at = @At(value = "INVOKE", target = "Lnet/minecraft/world/inventory/SimpleContainerData;<init>(I)V")
    )
    private static int betterbeacons$clientDataCount(int count) {
        return BeaconMenuData.COUNT;
    }

    @Inject(
        method = "<init>(ILnet/minecraft/world/Container;Lnet/minecraft/world/inventory/ContainerData;Lnet/minecraft/world/inventory/ContainerLevelAccess;)V",
        at = @At("TAIL")
    )
    private void betterbeacons$addStorageSlots(int containerId, Container inventory, ContainerData data, ContainerLevelAccess access, CallbackInfo ci) {
        // Server: the block entity's real storage. Client: a local mirror filled by slot sync.
        this.betterbeacons$storage = data instanceof BeaconMenuData menuData ? menuData.storage() : new BeaconStorage(null, () -> {});
        for (int row = 0; row < 3; row++) {
            for (int col = 0; col < 3; col++) {
                this.addSlot(new StorageSlot(this.betterbeacons$storage, col + row * 3, STORAGE_X + col * 18, STORAGE_Y + row * 18));
            }
        }
    }

    /**
     * Shift-click from the player inventory: beacon base blocks go into storage first. Payment items are
     * left to vanilla (the two tags are disjoint in vanilla; overlapping modded items keep vanilla behaviour).
     * Storage -> player inventory is already handled by vanilla's final "else" branch (slots 1..37).
     */
    @Inject(method = "quickMoveStack", at = @At("HEAD"), cancellable = true)
    private void betterbeacons$quickMoveToStorage(Player player, int slotIndex, CallbackInfoReturnable<ItemStack> cir) {
        if (slotIndex < 1 || slotIndex >= STORAGE_SLOT_START) {
            return;
        }
        Slot slot = this.slots.get(slotIndex);
        if (!slot.hasItem()) {
            return;
        }
        ItemStack stack = slot.getItem();
        if (!BeaconStorage.isBaseBlock(stack) || this.slots.get(0).mayPlace(stack)) {
            return;
        }
        ItemStack before = stack.copy();
        if (!this.moveItemStackTo(stack, STORAGE_SLOT_START, STORAGE_SLOT_END, false)) {
            return; // storage full: fall through to vanilla inventory <-> hotbar behaviour
        }
        if (stack.isEmpty()) {
            slot.setByPlayer(ItemStack.EMPTY);
        } else {
            slot.setChanged();
        }
        slot.onTake(player, stack);
        cir.setReturnValue(before);
    }

    /** The menu is only valid while the beacon block entity that owns the storage is still the live one at its position. */
    @Inject(method = "stillValid", at = @At("RETURN"), cancellable = true)
    private void betterbeacons$requireSameBlockEntity(Player player, CallbackInfoReturnable<Boolean> cir) {
        if (cir.getReturnValueZ() && this.betterbeacons$storage != null && !this.betterbeacons$storage.stillValid(player)) {
            cir.setReturnValue(false);
        }
    }

    /** Spawn-blocking toggle, sent via the vanilla container-button packet. */
    @Override
    public boolean clickMenuButton(Player player, int buttonId) {
        if (buttonId == BUTTON_TOGGLE_SPAWN_BLOCKING && this.stillValid(player)) {
            int current = this.beaconData.get(BeaconMenuData.DATA_SPAWN_BLOCKING);
            this.beaconData.set(BeaconMenuData.DATA_SPAWN_BLOCKING, current != 0 ? 0 : 1);
            return true;
        }
        return super.clickMenuButton(player, buttonId);
    }

    @Override
    public boolean betterbeacons$isSpawnBlocking() {
        return this.beaconData.get(BeaconMenuData.DATA_SPAWN_BLOCKING) != 0;
    }

    @Override
    public int betterbeacons$getPhysicalLevel() {
        return this.beaconData.get(BeaconMenuData.DATA_PHYSICAL_LEVEL);
    }

    @Override
    public int betterbeacons$getStoredCount() {
        return this.betterbeacons$storage != null ? this.betterbeacons$storage.countBaseBlocks() : 0;
    }
}
