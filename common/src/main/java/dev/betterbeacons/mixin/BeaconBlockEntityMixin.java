package dev.betterbeacons.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import dev.betterbeacons.BeaconExtension;
import dev.betterbeacons.BeaconLevels;
import dev.betterbeacons.BeaconMenuData;
import dev.betterbeacons.BeaconStorage;
import dev.betterbeacons.SpawnBlockers;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.NonNullList;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.ContainerHelper;
import net.minecraft.world.Containers;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.EntitySelector;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BeaconBeamOwner;
import net.minecraft.world.level.block.entity.BeaconBlockEntity;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.AABB;
import org.jspecify.annotations.Nullable;
import org.objectweb.asm.Opcodes;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyArg;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(BeaconBlockEntity.class)
public abstract class BeaconBlockEntityMixin extends BlockEntity implements BeaconExtension {
    @Unique
    private static final String TAG_STORAGE = "betterbeacons:storage";
    @Unique
    private static final String TAG_SPAWN_BLOCKING = "betterbeacons:block_spawns";

    @Shadow
    private int levels;
    @Shadow
    private List<BeaconBeamOwner.Section> beamSections;

    @Unique
    private final BeaconStorage betterbeacons$storage = new BeaconStorage(this, this::betterbeacons$onStorageChanged);
    @Unique
    private boolean betterbeacons$spawnBlocking = true;
    @Unique
    private int betterbeacons$physLevel;
    @Unique
    private boolean betterbeacons$levelDirty = true;

    private BeaconBlockEntityMixin(BlockEntityType<?> type, BlockPos pos, BlockState state) {
        super(type, pos, state);
    }

    @Shadow
    private static int updateBase(Level level, int x, int y, int z) {
        throw new AssertionError();
    }

    @Unique
    private void betterbeacons$onStorageChanged() {
        this.betterbeacons$levelDirty = true;
        this.setChanged();
    }

    // ---- BeaconExtension -------------------------------------------------------------------

    @Override
    public BeaconStorage betterbeacons$getStorage() {
        return this.betterbeacons$storage;
    }

    @Override
    public boolean betterbeacons$isSpawnBlocking() {
        return this.betterbeacons$spawnBlocking;
    }

    @Override
    public void betterbeacons$setSpawnBlocking(boolean value) {
        if (this.betterbeacons$spawnBlocking != value) {
            this.betterbeacons$spawnBlocking = value;
            this.setChanged();
            if (!value && this.level instanceof ServerLevel serverLevel) {
                SpawnBlockers.remove(serverLevel, this.worldPosition);
            }
        }
    }

    @Override
    public int betterbeacons$getPhysicalLevel() {
        return this.betterbeacons$physLevel;
    }

    @Override
    public void betterbeacons$markLevelDirty() {
        this.betterbeacons$levelDirty = true;
    }

    // ---- Level calculation -----------------------------------------------------------------

    @Unique
    private int betterbeacons$computeLevel(int physLevel) {
        this.betterbeacons$physLevel = physLevel;
        return BeaconLevels.compute(physLevel, this.betterbeacons$storage.countBaseBlocks());
    }

    /** The periodic (every 80 ticks) vanilla pyramid scan: add stored blocks on top of the scanned pyramid. */
    @WrapOperation(
        method = "tick",
        at = @At(value = "INVOKE", target = "Lnet/minecraft/world/level/block/entity/BeaconBlockEntity;updateBase(Lnet/minecraft/world/level/Level;III)I")
    )
    private static int betterbeacons$addStoredBlocks(Level level, int x, int y, int z, Operation<Integer> original, Level l2, BlockPos pos, BlockState state, BeaconBlockEntity entity) {
        int phys = original.call(level, x, y, z);
        BeaconBlockEntityMixin self = (BeaconBlockEntityMixin) (Object) entity;
        self.betterbeacons$levelDirty = false;
        return self.betterbeacons$computeLevel(phys);
    }

    /**
     * Prompt re-evaluation after storage changes / load, instead of waiting for the 80-tick scan. Runs where a
     * beam scan has just completed, right after vanilla assigns the new beam sections and before it compares
     * the previous level (captured at the start of the tick) with the current one. Vanilla's
     * activation/deactivation sounds and the CONSTRUCT_BEACON trigger therefore see this change exactly like a
     * change made by the periodic pyramid scan, with the mod's effective level.
     */
    @Inject(
        method = "tick",
        at = @At(
            value = "FIELD",
            target = "Lnet/minecraft/world/level/block/entity/BeaconBlockEntity;beamSections:Ljava/util/List;",
            opcode = Opcodes.PUTFIELD,
            shift = At.Shift.AFTER
        )
    )
    private static void betterbeacons$recomputeOnScanComplete(Level level, BlockPos pos, BlockState state, BeaconBlockEntity entity, CallbackInfo ci) {
        BeaconBlockEntityMixin self = (BeaconBlockEntityMixin) (Object) entity;
        if (!level.isClientSide() && self.betterbeacons$levelDirty && !self.beamSections.isEmpty()) {
            self.betterbeacons$levelDirty = false;
            self.levels = self.betterbeacons$computeLevel(updateBase(level, pos.getX(), pos.getY(), pos.getZ()));
        }
    }

    @Inject(method = "tick", at = @At("TAIL"))
    private static void betterbeacons$afterTick(Level level, BlockPos pos, BlockState state, BeaconBlockEntity entity, CallbackInfo ci) {
        if (!(level instanceof ServerLevel serverLevel)) {
            return;
        }
        BeaconBlockEntityMixin self = (BeaconBlockEntityMixin) (Object) entity;
        // Same condition under which vanilla applies effects.
        boolean active = self.levels > 0 && !self.beamSections.isEmpty();
        if (active && self.betterbeacons$spawnBlocking) {
            SpawnBlockers.refresh(serverLevel, pos, BeaconLevels.range(self.levels));
        } else {
            SpawnBlockers.remove(serverLevel, pos);
        }
    }

    // ---- Effects: extended ranges, min build height upward with no upper bound ---------------

    @Inject(method = "applyEffects", at = @At("HEAD"), cancellable = true)
    private static void betterbeacons$applyEffects(
        Level level, BlockPos pos, int levels, @Nullable Holder<MobEffect> primaryPower, @Nullable Holder<MobEffect> secondaryPower, CallbackInfo ci
    ) {
        ci.cancel();
        if (level.isClientSide() || primaryPower == null) {
            return;
        }
        int range = BeaconLevels.range(levels);
        int baseAmp = levels >= 4 && Objects.equals(primaryPower, secondaryPower) ? 1 : 0;
        int durationTicks = (9 + levels * 2) * 20;
        // Vanilla: AABB(pos).inflate(range) tested by bounding-box intersection. Keep its exact
        // horizontal bounds; vertically from the world's min build height with no upper bound.
        double minX = pos.getX() - range;
        double maxX = pos.getX() + 1 + range;
        double minZ = pos.getZ() - range;
        double maxZ = pos.getZ() + 1 + range;
        double minY = level.getMinY();
        List<Player> players = new ArrayList<>();
        for (Player player : level.players()) {
            // Vanilla's getEntitiesOfClass(Player.class, box) applies EntitySelector.NO_SPECTATORS.
            if (!EntitySelector.NO_SPECTATORS.test(player)) {
                continue;
            }
            AABB bb = player.getBoundingBox();
            if (bb.minX < maxX && bb.maxX > minX && bb.minZ < maxZ && bb.maxZ > minZ && bb.maxY > minY) {
                players.add(player);
            }
        }
        for (Player player : players) {
            player.addEffect(new MobEffectInstance(primaryPower, durationTicks, baseAmp, true, true));
        }
        if (levels >= 4 && !Objects.equals(primaryPower, secondaryPower) && secondaryPower != null) {
            for (Player player : players) {
                player.addEffect(new MobEffectInstance(secondaryPower, durationTicks, 0, true, true));
            }
        }
    }

    // ---- Menu: pass storage + extra data to the menu ----------------------------------------

    @ModifyArg(
        method = "createMenu",
        at = @At(
            value = "INVOKE",
            target = "Lnet/minecraft/world/inventory/BeaconMenu;<init>(ILnet/minecraft/world/Container;Lnet/minecraft/world/inventory/ContainerData;Lnet/minecraft/world/inventory/ContainerLevelAccess;)V"
        ),
        index = 2
    )
    private ContainerData betterbeacons$extendMenuData(ContainerData original) {
        return new BeaconMenuData(original, this);
    }

    // ---- Persistence ------------------------------------------------------------------------

    @Inject(method = "saveAdditional", at = @At("TAIL"))
    private void betterbeacons$save(ValueOutput output, CallbackInfo ci) {
        NonNullList<ItemStack> items = NonNullList.withSize(BeaconStorage.SIZE, ItemStack.EMPTY);
        for (int i = 0; i < BeaconStorage.SIZE; i++) {
            items.set(i, this.betterbeacons$storage.getItem(i));
        }
        ContainerHelper.saveAllItems(output.child(TAG_STORAGE), items);
        output.putBoolean(TAG_SPAWN_BLOCKING, this.betterbeacons$spawnBlocking);
    }

    @Inject(method = "loadAdditional", at = @At("TAIL"))
    private void betterbeacons$load(ValueInput input, CallbackInfo ci) {
        NonNullList<ItemStack> items = NonNullList.withSize(BeaconStorage.SIZE, ItemStack.EMPTY);
        ContainerHelper.loadAllItems(input.childOrEmpty(TAG_STORAGE), items);
        for (int i = 0; i < BeaconStorage.SIZE; i++) {
            // setItem on the underlying list without triggering setChanged() during load
            this.betterbeacons$storage.getItems().set(i, items.get(i));
        }
        this.betterbeacons$spawnBlocking = input.getBooleanOr(TAG_SPAWN_BLOCKING, true);
        this.betterbeacons$levelDirty = true;
    }

    // ---- Removal ------------------------------------------------------------------------------

    @Inject(method = "setRemoved", at = @At("HEAD"))
    private void betterbeacons$unregister(CallbackInfo ci) {
        if (this.level instanceof ServerLevel serverLevel) {
            SpawnBlockers.remove(serverLevel, this.worldPosition);
        }
    }

    /** Drop stored blocks when the beacon is broken (BeaconBlockEntity does not override this in vanilla). */
    @Override
    public void preRemoveSideEffects(BlockPos pos, BlockState state) {
        super.preRemoveSideEffects(pos, state);
        if (this.level != null) {
            // dropItemStack already splits every stack down to empty; clearing makes that explicit so a menu
            // still pointing at this container can never hand the items out again. Only reached when the block
            // is actually removed with side effects (server, LevelChunk.setBlockState), never on chunk unload.
            Containers.dropContents(this.level, pos, this.betterbeacons$storage);
            this.betterbeacons$storage.clearContent();
        }
    }
}
