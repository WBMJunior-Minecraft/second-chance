package io.github.wbmjunior.secondchance.compat;

import com.mojang.brigadier.arguments.ArgumentType;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.context.CommandContext;
import net.minecraft.commands.Commands;
import net.minecraft.server.permissions.PermissionCheck;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.PushReaction;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.util.Prediction;

import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.state.BlockState;
import java.util.Set;
import java.util.function.BiFunction;

/** Game names that changed between 26.x versions. One copy per version in src/compat; this is 26.3's. */
public final class Mc {
    public static final PermissionCheck GAMEMASTERS = Commands.LEVEL_GAMEMASTERS;

    /** Pistons can neither push nor pull it. */
    public static final PushReaction IMMOVABLE = PushReaction.IMMOVEABLE;

    private Mc() {}

    public static ArgumentType<Integer> atLeast(int min) {
        return IntegerArgumentType.integer(min);
    }

    public static int getInt(CommandContext<?> c, String name) {
        return IntegerArgumentType.getInteger(c, name);
    }

    public static BlockBehaviour.Properties stoneSound(BlockBehaviour.Properties p) {
        return p.sound(SoundType.STONE);
    }

    /** Drops a stack from the player, the way a server-side drop does (no client prediction). */
    public static void drop(ServerPlayer player, ItemStack stack, boolean thrownFromHand) {
        player.drop(stack, thrownFromHand, Prediction.SERVER_ONLY);
    }

    /** Black stained glass pane. */
    public static Item blackPane() {
        return Items.STAINED_GLASS_PANE.pick(DyeColor.BLACK);
    }

    /** The dye item of a color. */
    public static Item dye(DyeColor color) {
        return Items.DYE.pick(color);
    }

    /** Makes a block entity type. */
    public static <T extends BlockEntity> BlockEntityType<T> blockEntityType(BiFunction<BlockPos, BlockState, T> factory, Block block) {
        return new BlockEntityType<>(factory::apply, Set.of(block));
    }
}
