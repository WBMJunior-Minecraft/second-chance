package io.github.wbmjunior.secondchance.grave;

import io.github.wbmjunior.secondchance.Config;
import io.github.wbmjunior.secondchance.SecondChance;
import io.github.wbmjunior.secondchance.capture.SlotProvider;
import io.github.wbmjunior.secondchance.capture.SlotProviders;
import io.github.wbmjunior.secondchance.menu.GraveMenu;
import io.github.wbmjunior.secondchance.waypoint.GraveMarkers;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.permissions.Permissions;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.level.block.state.properties.RotationSegment;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.ResolvableProfile;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;

/** Making, opening and claiming graves. */
public final class GraveService {
    /** Players who died and have not been told where their grave is yet. */
    private static final Set<UUID> TELL_ON_RESPAWN = new HashSet<>();

    private GraveService() {}

    public static long now(MinecraftServer server) {
        return server.overworld().getGameTime();
    }

    public static GraveRecord create(ServerPlayer player, List<SavedStack> items, int xp) {
        if (items.isEmpty() && xp <= 0) return null;
        ServerLevel level = player.level();
        MinecraftServer server = level.getServer();
        BlockPos start = GravePlacer.start(player);
        BlockPos pos = start == null ? null : GravePlacer.find(level, start, Config.searchRadius);
        if (start == null) start = player.blockPosition().atY(level.getMinY());
        int rotation = RotationSegment.convertToSegment(player.getYRot() + 180.0F);
        long now = now(server);
        GraveRecord r = new GraveRecord(UUID.randomUUID(), player.getUUID(), player.getGameProfile().name(),
                ResolvableProfile.createResolved(player.getGameProfile()), level.dimension(), pos != null ? pos : start,
                rotation, now, now + Config.ownerLockSeconds * 20L, SavedStack.savable(items), xp, false);
        if (pos != null) r.placed = placeBlock(level, r);
        GraveStore.of(server).add(r);
        TELL_ON_RESPAWN.add(player.getUUID());
        SecondChance.LOG.info("Grave for {} at {} {} with {} stacks and {} xp{}", r.ownerName, r.dimension.identifier(), r.pos.toShortString(),
                r.items.size(), r.xp, r.placed ? "" : " (no room for the block; claim with /secondchance claim)");
        return r;
    }

    static boolean placeBlock(ServerLevel level, GraveRecord r) {
        BlockState state = SecondChance.GRAVE.defaultBlockState().setValue(GraveBlock.ROTATION, r.rotation);
        if (!level.setBlock(r.pos, state, 3)) return false;
        if (level.getBlockEntity(r.pos) instanceof GraveBlockEntity be) {
            be.setGrave(r.id, r.profile);
            level.sendBlockUpdated(r.pos, state, state, 3);
            return true;
        }
        return false;
    }

    /** Called by the block entity when its block goes away. If the grave still holds anything, it stays claimable by command. */
    static void blockRemoved(ServerLevel level, UUID graveId) {
        GraveStore store = GraveStore.of(level.getServer());
        GraveRecord r = store.get(graveId);
        if (r == null || !r.placed) return;
        r.placed = false;
        store.changed();
        SecondChance.LOG.info("Grave block of {} at {} was removed; its items are kept (claim with /secondchance claim)", r.ownerName, r.pos.toShortString());
    }

    public static void onRespawn(ServerPlayer player) {
        GraveMarkers.update(player);
        if (!TELL_ON_RESPAWN.remove(player.getUUID())) return;
        List<GraveRecord> mine = GraveStore.of(player.level().getServer()).ofOwner(player.getUUID());
        if (mine.isEmpty()) return;
        GraveRecord r = mine.getFirst();
        Component where = Component.literal(r.pos.getX() + " " + r.pos.getY() + " " + r.pos.getZ()).withStyle(ChatFormatting.YELLOW);
        Component msg = canVisit(player.level().getServer(), r)
                ? Component.translatable("second_chance.respawn.grave", where, dimensionName(r))
                : Component.translatable("second_chance.respawn.virtual", where, dimensionName(r));
        player.sendSystemMessage(msg);
    }

    public static Component dimensionName(GraveRecord r) {
        // "the Overworld" for the three vanilla dimensions; a modded one shows its id unless a resource pack names it.
        var id = r.dimension.identifier();
        return Component.translatableWithFallback("second_chance.dimension." + id.getNamespace() + "." + id.getPath(), id.toString());
    }

    public static boolean isOp(ServerPlayer player) {
        return player.permissions().hasPermission(Permissions.COMMANDS_GAMEMASTER);
    }

    /**
     * Whether there is a grave block to walk to. Not when it never found room or was removed, and not when its whole
     * dimension is gone (its mod was removed, or it was a temporary one). Without one the owner may claim from anywhere.
     */
    public static boolean canVisit(MinecraftServer server, GraveRecord r) {
        return r.placed && server.getLevel(r.dimension) != null;
    }

    public static long lockTicksLeft(MinecraftServer server, GraveRecord r) {
        return Math.max(0, r.lockedUntil - now(server));
    }

    public static boolean mayClaim(ServerPlayer player, GraveRecord r) {
        return r.owner.equals(player.getUUID()) || lockTicksLeft(player.level().getServer(), r) == 0;
    }

    /** Right-click on a grave block. */
    public static void open(ServerPlayer player, BlockPos pos) {
        MinecraftServer server = player.level().getServer();
        GraveStore store = GraveStore.of(server);
        GraveRecord r = null;
        if (player.level().getBlockEntity(pos) instanceof GraveBlockEntity be && be.graveId() != null) r = store.get(be.graveId());
        if (r == null) r = store.at(player.level().dimension(), pos);
        if (r == null || r.isEmpty()) {
            player.level().removeBlock(pos, false);
            player.sendSystemMessage(Component.translatable("second_chance.empty"));
            return;
        }
        openPreview(player, r, false);
    }

    public static void openPreview(ServerPlayer player, GraveRecord r, boolean remote) {
        // A player on the death screen can still type commands; items given to them now would vanish on respawn.
        if (!player.isAlive()) {
            player.sendSystemMessage(Component.translatable("second_chance.dead").withStyle(ChatFormatting.RED));
            return;
        }
        boolean claim = mayClaim(player, r);
        if (!claim && !isOp(player)) {
            player.sendSystemMessage(Component.translatable("second_chance.locked", r.ownerName, formatTicks(lockTicksLeft(player.level().getServer(), r)))
                    .withStyle(ChatFormatting.RED));
            return;
        }
        GraveMenu.open(player, r, remote);
    }

    /** What claiming would do right now, for the preview. */
    public record Plan(int back, int free, int stay) {}

    public static Plan plan(ServerPlayer player, GraveRecord r) {
        Inventory inv = player.getInventory();
        boolean[] used = new boolean[inv.getContainerSize()];
        int[] room = new int[Inventory.INVENTORY_SIZE];
        for (int i = 0; i < inv.getContainerSize(); i++) used[i] = !inv.getItem(i).isEmpty();
        int back = 0, free = 0, stay = 0;
        List<ItemStack> pendingFree = new ArrayList<>();
        for (SavedStack s : r.items) {
            if (s.provider().equals("inv")) {
                int slot = slotIndex(s.slot());
                if (slot >= 0 && slot < used.length && !used[slot]) {
                    used[slot] = true;
                    back += s.stack().getCount();
                    continue;
                }
            } else if (!SavedStack.LOOSE.equals(s.slot()) && SlotProviders.of(s) != null) {
                back += s.stack().getCount();
                continue;
            }
            pendingFree.add(s.stack());
        }
        for (ItemStack stack : pendingFree) {
            int left = stack.getCount();
            for (int i = 0; i < Inventory.INVENTORY_SIZE && left > 0; i++) {
                ItemStack have = inv.getItem(i);
                if (!have.isEmpty() && ItemStack.isSameItemSameComponents(have, stack)) {
                    int space = Math.max(0, have.getMaxStackSize() - have.getCount() - room[i]);
                    int put = Math.min(space, left);
                    room[i] += put;
                    left -= put;
                }
            }
            for (int i = 0; i < Inventory.INVENTORY_SIZE && left > 0; i++) {
                if (!used[i]) {
                    used[i] = true;
                    left -= Math.min(left, stack.getMaxStackSize());
                }
            }
            free += stack.getCount() - left;
            stay += left;
        }
        return new Plan(back, free, stay);
    }

    private static int slotIndex(String key) {
        int hash = key.indexOf('#');
        try {
            return hash < 0 ? -1 : Integer.parseInt(key.substring(hash + 1));
        } catch (NumberFormatException e) {
            return -1;
        }
    }

    /**
     * Gives the grave's contents to the player: back into the slot each item came from when it is free, otherwise
     * into free inventory space. What does not fit stays in the grave. Returns the number of items taken.
     */
    public static int claim(ServerPlayer player, GraveRecord r) {
        MinecraftServer server = player.level().getServer();
        GraveStore store = GraveStore.of(server);
        if (store.get(r.id) != r || !mayClaim(player, r) || !player.isAlive()) return 0;
        store.changedWith(r, player);
        List<SavedStack> left = new ArrayList<>();
        int taken = 0;
        // First everything that has a slot to go back to, so free space doesn't get used up by loose items first.
        List<SavedStack> later = new ArrayList<>();
        for (SavedStack s : r.items) {
            SlotProvider p = SavedStack.LOOSE.equals(s.slot()) ? null : SlotProviders.of(s);
            ItemStack copy = s.stack().copy();
            boolean back = p != null && SlotProviders.putBackSafely(p, player, new SavedStack(s.slot(), copy));
            if (back) taken += copy.getCount();
            else later.add(s);
        }
        for (SavedStack s : later) {
            ItemStack copy = s.stack().copy();
            int before = copy.getCount();
            io.github.wbmjunior.secondchance.capture.InventoryInsert.insert(player.getInventory(), copy);
            taken += before - copy.getCount();
            if (!copy.isEmpty()) left.add(new SavedStack(s.slot(), copy));
        }
        if (r.xp > 0) {
            player.giveExperiencePoints(r.xp);
            r.xp = 0;
        }
        r.items.clear();
        r.items.addAll(left);
        player.getInventory().setChanged();
        player.containerMenu.broadcastChanges();
        ServerLevel level = server.getLevel(r.dimension);
        if (r.isEmpty()) {
            store.remove(r.id);
            if (r.placed && level != null && level.getBlockState(r.pos).is(SecondChance.GRAVE)) {
                r.placed = false;
                level.removeBlock(r.pos, false);
            }
            player.sendSystemMessage(Component.translatable("second_chance.claimed").withStyle(ChatFormatting.GREEN));
        } else {
            player.sendSystemMessage(Component.translatable("second_chance.claimed_some", r.itemCount()).withStyle(ChatFormatting.GOLD));
        }
        player.level().playSound(null, player.blockPosition(), SoundEvents.ARMOR_EQUIP_GENERIC.value(), SoundSource.PLAYERS, 1.0F, 1.0F);
        GraveMarkers.updateOwner(server, r);
        if (!r.owner.equals(player.getUUID())) {
            SecondChance.LOG.info("{} claimed {} items from the grave of {} at {}", player.getScoreboardName(), taken, r.ownerName, r.pos.toShortString());
        }
        return taken;
    }

    /** Gives a grave's contents straight to a player (op command), wherever both are. */
    public static int restore(ServerPlayer target, GraveRecord r) {
        MinecraftServer server = target.level().getServer();
        GraveStore store = GraveStore.of(server);
        if (store.get(r.id) != r || !target.isAlive()) return 0;
        store.changedWith(r, target);
        int count = r.itemCount();
        io.github.wbmjunior.secondchance.capture.DeathCapture.giveBack(target, r.items);
        if (r.xp > 0) target.giveExperiencePoints(r.xp);
        store.remove(r.id);
        ServerLevel level = server.getLevel(r.dimension);
        // Loads the chunk if it has to; otherwise an empty head would wait there for the next visitor.
        if (r.placed && level != null && level.getBlockState(r.pos).is(SecondChance.GRAVE)) {
            r.placed = false;
            level.removeBlock(r.pos, false);
        }
        GraveMarkers.updateOwner(server, r);
        return count;
    }

    public static String formatTicks(long ticks) {
        long s = (ticks + 19) / 20;
        return String.format("%d:%02d", s / 60, s % 60);
    }
}
