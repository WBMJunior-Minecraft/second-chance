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
import java.lang.reflect.Constructor;
import java.lang.reflect.Proxy;

/** Game names that changed between 26.x versions. One copy per version in src/compat; this is 26.1's. */
public final class Mc {
    public static final PermissionCheck GAMEMASTERS = Commands.LEVEL_GAMEMASTERS;

    /** Pistons can neither push nor pull it. */
    public static final PushReaction IMMOVABLE = PushReaction.BLOCK;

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

    /** Drops a stack from the player, the way a server-side drop does. */
    public static void drop(ServerPlayer player, ItemStack stack, boolean thrownFromHand) {
        player.drop(stack, false, thrownFromHand);
    }

    /** Black stained glass pane (26.1 has one item per color). */
    public static Item blackPane() {
        return Items.BLACK_STAINED_GLASS_PANE;
    }

    /** The lime or gray dye item. */
    public static Item dye(DyeColor color) {
        return color == DyeColor.LIME ? Items.LIME_DYE : Items.GRAY_DYE;
    }

    /**
     * Makes a block entity type. In 26.1 the constructor and its factory interface are private to the game,
     * so this calls them by reflection; later versions make them public.
     */
    @SuppressWarnings("unchecked")
    public static <T extends BlockEntity> BlockEntityType<T> blockEntityType(BiFunction<BlockPos, BlockState, T> factory, Block block) {
        try {
            Class<?> supplier = Class.forName(BlockEntityType.class.getName() + "$BlockEntitySupplier", false, BlockEntityType.class.getClassLoader());
            Object proxy = Proxy.newProxyInstance(supplier.getClassLoader(), new Class<?>[] {supplier}, (p, method, args) -> {
                if (method.getDeclaringClass() == Object.class) {
                    return switch (method.getName()) {
                        case "hashCode" -> System.identityHashCode(p);
                        case "equals" -> p == args[0];
                        default -> "GraveBlockEntitySupplier";
                    };
                }
                return factory.apply((BlockPos) args[0], (BlockState) args[1]);
            });
            Constructor<?> ctor = BlockEntityType.class.getDeclaredConstructor(supplier, Set.class);
            ctor.setAccessible(true);
            return (BlockEntityType<T>) ctor.newInstance(proxy, Set.of(block));
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException("Could not make the grave block entity type", e);
        }
    }
}
