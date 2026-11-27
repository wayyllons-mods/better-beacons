package dev.betterbeacons.gametest.mixin;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BeaconBlockEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;
import org.spongepowered.asm.mixin.gen.Invoker;

@Mixin(BeaconBlockEntity.class)
public interface BeaconBlockEntityTestAccess {
    @Accessor("levels")
    int betterbeaconsTest$getLevels();

    @Accessor("primaryPower")
    void betterbeaconsTest$setPrimaryPower(Holder<MobEffect> effect);

    @Invoker("applyEffects")
    static void betterbeaconsTest$applyEffects(Level level, BlockPos pos, int levels, Holder<MobEffect> primary, Holder<MobEffect> secondary) {
        throw new AssertionError();
    }
}
