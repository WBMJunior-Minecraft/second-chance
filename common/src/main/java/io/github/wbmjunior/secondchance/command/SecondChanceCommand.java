package io.github.wbmjunior.secondchance.command;

import com.mojang.brigadier.CommandDispatcher;
import net.minecraft.commands.arguments.IntegerArgument;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import io.github.wbmjunior.secondchance.grave.GraveRecord;
import io.github.wbmjunior.secondchance.grave.GraveService;
import io.github.wbmjunior.secondchance.grave.GraveStore;
import net.minecraft.ChatFormatting;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.arguments.EntityArgument;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.commands.CommandPermissionLevels;

import java.util.List;

/**
 * /secondchance list            your graves
 * /secondchance claim           open your grave that has no block, or a grave you may open within 4 blocks
 * /secondchance claim &lt;n&gt;       open your grave number n from /secondchance list (walk to it if it has a block)
 * /secondchance list &lt;player&gt;   (op) someone's graves
 * /secondchance open &lt;player&gt; [n]    (op) look into someone's grave from anywhere
 * /secondchance restore &lt;player&gt; [n] (op) give a grave's contents straight back
 */
public final class SecondChanceCommand {
    private SecondChanceCommand() {}

    public static void register(CommandDispatcher<CommandSourceStack> dispatcher) {
        dispatcher.register(Commands.literal("secondchance")
                .then(Commands.literal("list")
                        .executes(c -> list(c.getSource(), c.getSource().getPlayerOrException()))
                        .then(Commands.argument("player", EntityArgument.player())
                                .requires(Commands.hasPermission(CommandPermissionLevels.LEVEL_GAMEMASTERS))
                                .executes(c -> list(c.getSource(), EntityArgument.getPlayer(c, "player")))))
                .then(Commands.literal("claim")
                        .executes(c -> claimNear(c.getSource().getPlayerOrException()))
                        .then(Commands.argument("n", IntegerArgument.integer(1))
                                .executes(c -> claimNumber(c.getSource().getPlayerOrException(), IntegerArgument.getInteger(c, "n")))))
                .then(Commands.literal("open")
                        .requires(Commands.hasPermission(CommandPermissionLevels.LEVEL_GAMEMASTERS))
                        .then(Commands.argument("player", EntityArgument.player())
                                .executes(c -> open(c, 1))
                                .then(Commands.argument("n", IntegerArgument.integer(1))
                                        .executes(c -> open(c, IntegerArgument.getInteger(c, "n"))))))
                .then(Commands.literal("restore")
                        .requires(Commands.hasPermission(CommandPermissionLevels.LEVEL_GAMEMASTERS))
                        .then(Commands.argument("player", EntityArgument.player())
                                .executes(c -> restore(c, 1))
                                .then(Commands.argument("n", IntegerArgument.integer(1))
                                        .executes(c -> restore(c, IntegerArgument.getInteger(c, "n")))))));
    }

    private static int list(CommandSourceStack source, ServerPlayer owner) {
        List<GraveRecord> graves = GraveStore.of(source.getServer()).ofOwner(owner.getUUID());
        if (graves.isEmpty()) {
            source.sendSuccess(() -> Component.translatable("second_chance.cmd.none", owner.getScoreboardName()), false);
            return 0;
        }
        source.sendSuccess(() -> Component.translatable("second_chance.cmd.header", owner.getScoreboardName(), graves.size()).withStyle(ChatFormatting.GOLD), false);
        int n = 1;
        for (GraveRecord r : graves) {
            int index = n++;
            long lock = GraveService.lockTicksLeft(source.getServer(), r);
            Component line = Component.translatable("second_chance.cmd.line", index, r.pos.getX(), r.pos.getY(), r.pos.getZ(),
                    r.dimension.identifier().toString(), r.itemCount(), r.xp,
                    lock > 0 ? Component.translatable("second_chance.cmd.locked", GraveService.formatTicks(lock)) : Component.empty(),
                    r.placed ? Component.empty() : Component.translatable("second_chance.cmd.noblock"));
            source.sendSuccess(() -> line, false);
        }
        return graves.size();
    }

    /**
     * With no number: the player's own grave without a block (from anywhere), or any grave they may open that is
     * within 4 blocks of where they stand, block or not. Their own graves come first, then the nearest.
     */
    private static int claimNear(ServerPlayer player) {
        GraveRecord best = null;
        boolean bestOwn = false;
        double bestDist = Double.MAX_VALUE;
        for (GraveRecord r : GraveStore.of(player.level().getServer()).all()) {
            boolean own = r.owner.equals(player.getUUID());
            double dist = r.dimension.equals(player.level().dimension()) ? r.pos.distSqr(player.blockPosition()) : Double.MAX_VALUE;
            // A grave without a block has nothing to walk to: its owner may claim it from anywhere.
            if (!(own && !r.placed) && dist > 16) continue;
            if (!GraveService.mayClaim(player, r)) continue;
            if (best == null || own && !bestOwn || own == bestOwn && dist < bestDist) {
                best = r;
                bestOwn = own;
                bestDist = dist;
            }
        }
        if (best == null) {
            player.sendSystemMessage(Component.translatable("second_chance.cmd.nothing_near").withStyle(ChatFormatting.RED));
            return 0;
        }
        // A grave with a block works like right-clicking it: the preview stays open while the player is near.
        GraveService.openPreview(player, best, !best.placed);
        return 1;
    }

    /**
     * Opens the player's own grave number n, counted as /secondchance list shows them. A grave with a block
     * still has to be visited, so from farther than 8 blocks this only says where it is.
     */
    public static int claimNumber(ServerPlayer player, int n) {
        List<GraveRecord> graves = GraveStore.of(player.level().getServer()).ofOwner(player.getUUID());
        if (n > graves.size()) {
            player.sendSystemMessage(Component.translatable("second_chance.cmd.no_such", player.getScoreboardName(), n).withStyle(ChatFormatting.RED));
            return 0;
        }
        GraveRecord r = graves.get(n - 1);
        if (!r.placed) {
            GraveService.openPreview(player, r, true);
            return 1;
        }
        boolean near = player.level().dimension().equals(r.dimension)
                && player.distanceToSqr(r.pos.getX() + 0.5, r.pos.getY() + 0.5, r.pos.getZ() + 0.5) <= 64.0;
        if (!near) {
            player.sendSystemMessage(Component.translatable("second_chance.cmd.go_to", n, r.pos.getX(), r.pos.getY(), r.pos.getZ(),
                    r.dimension.identifier().toString()).withStyle(ChatFormatting.YELLOW));
            return 0;
        }
        GraveService.openPreview(player, r, false);
        return 1;
    }

    private static GraveRecord pick(CommandContext<CommandSourceStack> c, int n) throws CommandSyntaxException {
        ServerPlayer owner = EntityArgument.getPlayer(c, "player");
        List<GraveRecord> graves = GraveStore.of(c.getSource().getServer()).ofOwner(owner.getUUID());
        if (n > graves.size()) {
            c.getSource().sendFailure(Component.translatable("second_chance.cmd.no_such", owner.getScoreboardName(), n));
            return null;
        }
        return graves.get(n - 1);
    }

    private static int open(CommandContext<CommandSourceStack> c, int n) throws CommandSyntaxException {
        GraveRecord r = pick(c, n);
        if (r == null) return 0;
        GraveService.openPreview(c.getSource().getPlayerOrException(), r, true);
        return 1;
    }

    private static int restore(CommandContext<CommandSourceStack> c, int n) throws CommandSyntaxException {
        GraveRecord r = pick(c, n);
        if (r == null) return 0;
        ServerPlayer owner = EntityArgument.getPlayer(c, "player");
        if (!owner.isAlive()) {
            c.getSource().sendFailure(Component.translatable("second_chance.cmd.dead", owner.getScoreboardName()));
            return 0;
        }
        int count = GraveService.restore(owner, r);
        c.getSource().sendSuccess(() -> Component.translatable("second_chance.cmd.restored", count, owner.getScoreboardName()), true);
        return count;
    }
}
