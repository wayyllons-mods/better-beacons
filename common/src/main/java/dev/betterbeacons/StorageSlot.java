package dev.betterbeacons;

import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;

public class StorageSlot extends Slot {
    private final BeaconStorage storage;

    public StorageSlot(BeaconStorage storage, int slot, int x, int y) {
        super(storage, slot, x, y, Slot.Section.CONTAINER);
        this.storage = storage;
    }

    @Override
    public boolean mayPlace(ItemStack stack) {
        return BeaconStorage.isBaseBlock(stack) && this.storage.isOwnerValid();
    }

    @Override
    public boolean mayPickup(Player player) {
        return this.storage.stillValid(player) && super.mayPickup(player);
    }
}
