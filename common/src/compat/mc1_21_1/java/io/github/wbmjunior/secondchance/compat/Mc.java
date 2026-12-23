package io.github.wbmjunior.secondchance.compat;

import com.mojang.brigadier.arguments.ArgumentType;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.context.CommandContext;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.DyeItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.LevelHeightAccessor;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.PushReaction;

import java.util.function.Predicate;

/** Game names that differ from 26.x. The main branch has the same class for each 26.x version; this is 1.21.1's. */
public final class Mc {
    /** For Commands' requires(): operators of level 2 and up. */
    public static final Predicate<CommandSourceStack> GAMEMASTERS = s -> s.hasPermission(Commands.LEVEL_GAMEMASTERS);

    /** Pistons can neither push nor pull it. */
    public static final PushReaction IMMOVABLE = PushReaction.BLOCK;

    private Mc() {}

    /** The highest y a block can have (26.x's getMaxY; 1.21.1 only has the first y above it). */
    public static int maxY(LevelHeightAccessor level) {
        return level.getMaxBuildHeight() - 1;
    }

    public static ArgumentType<Integer> atLeast(int min) {
        return IntegerArgumentType.integer(min);
    }

    public static int getInt(CommandContext<?> c, String name) {
        return IntegerArgumentType.getInteger(c, name);
    }

    public static BlockBehaviour.Properties stoneSound(BlockBehaviour.Properties p) {
        return p.sound(SoundType.STONE);
    }

    /** Drops a stack from the player. */
    public static void drop(ServerPlayer player, ItemStack stack, boolean thrownFromHand) {
        player.drop(stack, thrownFromHand);
    }

    /** Black stained glass pane. */
    public static Item blackPane() {
        return Items.BLACK_STAINED_GLASS_PANE;
    }

    /** The dye item of a color. */
    public static Item dye(DyeColor color) {
        return DyeItem.byColor(color);
    }
}
