package io.github.wbmjunior.secondchance.compat;

import com.mojang.serialization.MapCodec;
import io.github.wbmjunior.secondchance.grave.GraveBlock;
import io.github.wbmjunior.secondchance.grave.GraveBlockEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Explosion;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.state.BlockState;

import java.util.function.BiConsumer;

/** The grave block's base class for this version. */
public abstract class GraveBlockBase extends BaseEntityBlock {
    private static final MapCodec<GraveBlock> CODEC = simpleCodec(GraveBlock::new);

    protected GraveBlockBase(Properties properties) {
        super(properties);
    }

    @Override
    protected MapCodec<? extends BaseEntityBlock> codec() {
        return CODEC;
    }

    /** 26.x asks the block entity (preRemoveSideEffects); 1.21.1 asks the block, before the block entity goes away. */
    @Override
    protected void onRemove(BlockState state, Level level, BlockPos pos, BlockState next, boolean moved) {
        if (!state.is(next.getBlock()) && level.getBlockEntity(pos) instanceof GraveBlockEntity grave) grave.blockRemoved();
        super.onRemove(state, level, pos, next, moved);
    }

    /**
     * An explosion lists the blocks it removes before it hurts anyone, without asking again. The grave of a player it
     * killed appears in between, on a spot that was still empty when the list was made, so it has to say no here.
     */
    @Override
    protected void onExplosionHit(BlockState state, Level level, BlockPos pos, Explosion explosion, BiConsumer<ItemStack, BlockPos> drops) {}

    @Override
    public ItemStack getCloneItemStack(LevelReader level, BlockPos pos, BlockState state) {
        return pickedItem(level, pos);
    }

    /** What creative pick-block gives. */
    protected abstract ItemStack pickedItem(LevelReader level, BlockPos pos);
}
