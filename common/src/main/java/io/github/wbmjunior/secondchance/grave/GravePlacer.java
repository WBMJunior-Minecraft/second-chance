package io.github.wbmjunior.secondchance.grave;

import io.github.wbmjunior.secondchance.compat.Mc;
import net.minecraft.core.BlockPos;
import net.minecraft.core.GlobalPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.FluidState;

import net.minecraft.world.level.Level;
import net.minecraft.world.level.levelgen.Heightmap;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/** Finds where a grave goes. */
public final class GravePlacer {
    private static final int[] RINGS = {0, 1, 2, 4, 8, 16, 32, 48, 64};

    private GravePlacer() {}

    /**
     * The block to start searching from: where the player died. For a fall into the void it is the same column,
     * on the ground below if there is any, else the lowest block of the world. Null when there is nowhere sensible,
     * which makes the grave one without a block.
     */
    public static BlockPos start(ServerPlayer player) {
        ServerLevel level = player.serverLevel();
        BlockPos pos = player.blockPosition();
        if (pos.getY() < level.getMinBuildHeight()) return voidStart(level, pos);
        int y = Math.max(level.getMinBuildHeight() + 1, Math.min(Mc.maxY(level) - 1, pos.getY()));
        return new BlockPos(pos.getX(), y, pos.getZ());
    }

    private static BlockPos voidStart(ServerLevel level, BlockPos pos) {
        BlockPos bottom = pos.atY(level.getMinBuildHeight());
        if (level.isLoaded(bottom)) {
            int top = level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, pos.getX(), pos.getZ());
            // Ground somewhere below: the grave sits on top of it. Nothing at all: the lowest block of the world.
            return top > level.getMinBuildHeight() ? new BlockPos(pos.getX(), Math.min(top, Mc.maxY(level) - 1), pos.getZ()) : bottom;
        }
        // The column isn't loaded (rare: the player was just in it). Use a known spot in that dimension.
        if (level.dimension().equals(Level.END)) return ServerLevel.END_SPAWN_POINT;
        GlobalPos spawn = GlobalPos.of(Level.OVERWORLD, level.getServer().overworld().getSharedSpawnPos());
        if (spawn.dimension().equals(level.dimension())) return spawn.pos();
        return null;
    }

    /**
     * Nearest place for the grave within {@code radius}: air or a replaceable block. In each ring a dry spot wins over
     * one in water; a spot in lava is used only when there is nothing else in the whole radius. Null if none.
     */
    public static BlockPos find(ServerLevel level, BlockPos start, int radius) {
        BlockPos lava = null;
        int done = -1;
        for (int ring : RINGS) {
            if (ring > radius) ring = radius;
            if (ring <= done) break;
            List<BlockPos> shell = new ArrayList<>();
            for (BlockPos p : BlockPos.betweenClosed(start.offset(-ring, -ring, -ring), start.offset(ring, ring, ring))) {
                int d = Math.max(Math.abs(p.getX() - start.getX()), Math.max(Math.abs(p.getY() - start.getY()), Math.abs(p.getZ() - start.getZ())));
                if (d > done) shell.add(p.immutable());
            }
            shell.sort(Comparator.comparingDouble(p -> p.distSqr(start)));
            BlockPos wet = null;
            for (BlockPos p : shell) {
                int fit = fits(level, p);
                if (fit == DRY) return p;
                if (fit == WET && wet == null) wet = p;
                if (fit == LAVA && lava == null) lava = p;
            }
            if (wet != null) return wet;
            done = ring;
        }
        return lava;
    }

    static final int NONE = 0, LAVA = 1, WET = 2, DRY = 3;

    /** DRY = free, WET = free but has water (or another fluid), LAVA = free but in lava, NONE = can't use. */
    static int fits(ServerLevel level, BlockPos p) {
        if (!level.isInWorldBounds(p) || p.getY() >= Mc.maxY(level) || !level.getWorldBorder().isWithinBounds(p) || !level.isLoaded(p)) return NONE;
        BlockState state = level.getBlockState(p);
        if (state.hasBlockEntity()) return NONE;
        if (!state.isAir() && !state.canBeReplaced()) return NONE;
        FluidState fluid = state.getFluidState();
        if (fluid.isEmpty()) return DRY;
        return fluid.is(FluidTags.LAVA) ? LAVA : WET;
    }
}
