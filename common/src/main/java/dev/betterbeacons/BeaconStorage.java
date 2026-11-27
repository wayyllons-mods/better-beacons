package dev.betterbeacons;

import net.minecraft.tags.BlockTags;
import net.minecraft.world.Container;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntity;
import org.jspecify.annotations.Nullable;

/** The beacon's 9-slot block storage. Accepts only items whose block is in {@code #minecraft:beacon_base_blocks}. */
public class BeaconStorage extends SimpleContainer {
    public static final int SIZE = 9;
    /** Owning block entity on the server; null for the client-side menu mirror. */
    private final @Nullable BlockEntity owner;
    private final Runnable onChange;

    public BeaconStorage(@Nullable BlockEntity owner, Runnable onChange) {
        super(SIZE);
        this.owner = owner;
        this.onChange = onChange;
    }

    public static boolean isBaseBlock(ItemStack stack) {
        return !stack.isEmpty()
            && stack.getItem() instanceof BlockItem blockItem
            && blockItem.getBlock().defaultBlockState().is(BlockTags.BEACON_BASE_BLOCKS);
    }

    /** True while the owning block entity is still the live block entity at its position (always true for the client mirror). */
    public boolean isOwnerValid() {
        if (this.owner == null) {
            return true;
        }
        return !this.owner.isRemoved()
            && this.owner.getLevel() != null
            && this.owner.getLevel().getBlockEntity(this.owner.getBlockPos()) == this.owner;
    }

    @Override
    public boolean stillValid(Player player) {
        return this.owner == null || (!this.owner.isRemoved() && Container.stillValidBlockEntity(this.owner, player));
    }

    @Override
    public boolean canPlaceItem(int slot, ItemStack stack) {
        return isBaseBlock(stack) && this.isOwnerValid();
    }

    @Override
    public void setChanged() {
        super.setChanged();
        this.onChange.run();
    }

    /** Number of valid base blocks currently stored. */
    public int countBaseBlocks() {
        int count = 0;
        for (int i = 0; i < this.getContainerSize(); i++) {
            ItemStack stack = this.getItem(i);
            if (isBaseBlock(stack)) {
                count += stack.getCount();
            }
        }
        return count;
    }
}
