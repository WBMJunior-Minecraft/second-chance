package io.github.wbmjunior.secondchance.grave;

import net.minecraft.core.BlockPos;
import net.minecraft.core.GlobalPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.block.state.BlockState;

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
        ServerLevel level = player.level();
        BlockPos pos = player.blockPosition();
        if (pos.getY() < level.getMinY()) return voidStart(level, pos);
        int y = Math.max(level.getMinY() + 1, Math.min(level.getMaxY() - 1, pos.getY()));
        return new BlockPos(pos.getX(), y, pos.getZ());
    }

    private static BlockPos voidStart(ServerLevel level, BlockPos pos) {
        BlockPos bottom = pos.atY(level.getMinY());
        if (level.isLoaded(bottom)) {
            int top = level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, pos.getX(), pos.getZ());
            // Ground somewhere below: the grave sits on top of it. Nothing at all: the lowest block of the world.
            return top > level.getMinY() ? new BlockPos(pos.getX(), Math.min(top, level.getMaxY() - 1), pos.getZ()) : bottom;
        }
        // The column isn't loaded (rare: the player was just in it). Use a known spot in that dimension.
        if (level.dimension().equals(Level.END)) return ServerLevel.END_SPAWN_POINT;
        GlobalPos spawn = level.getRespawnData().globalPos();
        if (spawn.dimension().equals(level.dimension())) return spawn.pos();
        return null;
    }

    /** Nearest place for the grave within {@code radius}: air or a replaceable block, dry spots first. Null if none. */
    public static BlockPos find(ServerLevel level, BlockPos start, int radius) {
        BlockPos wet = null;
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
            for (BlockPos p : shell) {
                int fit = fits(level, p);
                if (fit == 2) return p;
                if (fit == 1 && wet == null) wet = p;
            }
            if (wet != null) return wet;
            done = ring;
        }
        return wet;
    }

    /** 2 = dry and free, 1 = free but has fluid, 0 = can't use. */
    static int fits(ServerLevel level, BlockPos p) {
        if (!level.isInWorldBounds(p) || p.getY() >= level.getMaxY() || !level.getWorldBorder().isWithinBounds(p) || !level.isLoaded(p)) return 0;
        BlockState state = level.getBlockState(p);
        if (state.hasBlockEntity()) return 0;
        if (!state.isAir() && !state.canBeReplaced()) return 0;
        return state.getFluidState().isEmpty() ? 2 : 1;
    }
}
