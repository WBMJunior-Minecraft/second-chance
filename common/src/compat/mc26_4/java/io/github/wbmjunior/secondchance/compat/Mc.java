package io.github.wbmjunior.secondchance.compat;

import com.mojang.brigadier.arguments.ArgumentType;
import com.mojang.brigadier.context.CommandContext;
import net.minecraft.commands.CommandPermissionLevels;
import net.minecraft.commands.arguments.IntegerArgument;
import net.minecraft.server.permissions.PermissionCheck;
import net.minecraft.world.level.block.sounds.BlockSoundSets;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.PushReaction;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.util.Prediction;

/** Game names that changed between 26.x versions. One copy per version in src/compat; this is 26.4's. */
public final class Mc {
    public static final PermissionCheck GAMEMASTERS = CommandPermissionLevels.LEVEL_GAMEMASTERS;

    /** Pistons can neither push nor pull it. */
    public static final PushReaction IMMOVABLE = PushReaction.IMMOVEABLE;

    private Mc() {}

    public static ArgumentType<Integer> atLeast(int min) {
        return IntegerArgument.integer(min);
    }

    public static int getInt(CommandContext<?> c, String name) {
        return IntegerArgument.getInteger(c, name);
    }

    public static BlockBehaviour.Properties stoneSound(BlockBehaviour.Properties p) {
        return p.sound(BlockSoundSets.STONE);
    }

    /** Drops a stack from the player, the way a server-side drop does (no client prediction). */
    public static void drop(ServerPlayer player, ItemStack stack, boolean thrownFromHand) {
        player.drop(stack, thrownFromHand, Prediction.SERVER_ONLY);
    }
}
