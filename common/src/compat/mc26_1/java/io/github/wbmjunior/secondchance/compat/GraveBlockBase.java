package io.github.wbmjunior.secondchance.compat;

import com.mojang.serialization.MapCodec;
import io.github.wbmjunior.secondchance.grave.GraveBlock;
import net.minecraft.world.level.block.BaseEntityBlock;

/** The grave block's base class for this version (26.1 and 26.2 blocks need a codec). */
public abstract class GraveBlockBase extends BaseEntityBlock {
    private static final MapCodec<GraveBlock> CODEC = simpleCodec(GraveBlock::new);

    protected GraveBlockBase(Properties properties) {
        super(properties);
    }

    @Override
    protected MapCodec<? extends BaseEntityBlock> codec() {
        return CODEC;
    }
}
