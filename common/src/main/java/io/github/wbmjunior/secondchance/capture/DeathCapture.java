package io.github.wbmjunior.secondchance.capture;

import io.github.wbmjunior.secondchance.Config;
import io.github.wbmjunior.secondchance.SecondChance;
import io.github.wbmjunior.secondchance.compat.Mc;
import io.github.wbmjunior.secondchance.grave.GraveService;
import io.github.wbmjunior.secondchance.grave.SavedStack;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.EnchantmentEffectComponents;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.level.GameRules;

import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Takes a dying player's items before anything else can, in these steps driven by a mixin on ServerPlayer.die:
 * <ol>
 * <li>{@link #watch} as die() starts: remembers what the slots of other mods hold. On NeoForge a mod can empty its own
 * slots onto the ground before the death is certain (Ohmega does), and those items are caught.</li>
 * <li>{@link #begin} early in die(), right after the point where another mod could still save the player: empties
 * every slot (vanilla and mod slots) into a pending list. Not sooner, or a mod that looks for a revive charm in the
 * player's slots would find them empty.</li>
 * <li>{@link #commit} just before vanilla drops death loot: the death is certain now. Experience is taken, and any
 * item that would still be spawned in the world during the drop step is caught instead.</li>
 * <li>{@link #finish} when die() returns: places the grave, or, if the death was cancelled before the drop step
 * (another mod stepped in late), gives everything back.</li>
 * </ol>
 */
public final class DeathCapture {
    private static final class Pending {
        final List<SavedStack> items = new ArrayList<>();
        final DamageSource source;
        boolean committed;
        int xp;

        Pending(DamageSource source) {
            this.source = source;
        }
    }

    /** What a dying player's mod slots held, and which of that has been caught since. */
    private record Watched(ServerPlayer player, Map<String, ItemStack> slots, List<SavedStack> caught) {}

    private static final Map<UUID, Pending> PENDING = new HashMap<>();
    /** The player whose dropped items are being caught right now, or null. Server thread only. */
    private static ServerPlayer catching;
    /** Set from the start of die() until the items are taken, or null. Server thread only. */
    private static Watched watched;

    private DeathCapture() {}

    public static void watch(ServerPlayer player) {
        if (player.isSpectator() || PENDING.containsKey(player.getUUID())) return;
        ServerLevel level = player.serverLevel();
        if (level.getGameRules().getBoolean(GameRules.RULE_KEEPINVENTORY)) return;
        Map<String, ItemStack> slots = new HashMap<>();
        for (SlotProvider provider : SlotProviders.all()) SlotProviders.peekAllSafely(provider, player, slots);
        watched = slots.isEmpty() ? null : new Watched(player, slots, new ArrayList<>());
    }

    /** Ends the watch. Returns what was caught, without anything that is still in its slot too. */
    private static List<SavedStack> endWatch(ServerPlayer player) {
        Watched w = watched;
        if (w == null || w.player != player) return List.of();
        watched = null;
        w.caught.removeIf(s -> SlotProviders.holds(player, s));
        return w.caught;
    }

    public static void begin(ServerPlayer player, DamageSource source) {
        List<SavedStack> caught = endWatch(player);
        if (player.isSpectator() || PENDING.containsKey(player.getUUID())) return;
        ServerLevel level = player.serverLevel();
        if (level.getGameRules().getBoolean(GameRules.RULE_KEEPINVENTORY)) return;
        Pending pending = new Pending(source);
        pending.items.addAll(caught);
        PENDING.put(player.getUUID(), pending);
        catching = player;
        try {
            // Close any open screen first: the item on the cursor and the crafting grid go back or drop, and we catch them.
            try {
                player.closeContainer();
            } catch (RuntimeException e) {
                SecondChance.LOG.warn("Closing {}'s screen on death failed", player.getScoreboardName(), e);
            }
            // Still catching: a slot mod may throw other items on the ground as its slots empty.
            for (SlotProvider provider : SlotProviders.all()) SlotProviders.takeAllSafely(provider, player, pending.items);
        } finally {
            catching = null;
        }
    }

    public static void commit(ServerPlayer player) {
        Pending pending = PENDING.get(player.getUUID());
        if (pending == null || pending.committed) return;
        pending.committed = true;
        // Vanilla destroys Curse of Vanishing items on death; so do we.
        pending.items.removeIf(s -> EnchantmentHelper.has(s.stack(), EnchantmentEffectComponents.PREVENT_EQUIPMENT_DROP));
        ServerLevel level = player.serverLevel();
        pending.xp = switch (Config.xp) {
            case VANILLA -> player.getExperienceReward(level, pending.source.getEntity());
            case ALL -> totalExperience(player);
            case NONE -> 0;
        };
        if (Config.xp != Config.XpMode.NONE) player.skipDropExperience();
        if (Config.captureOtherDrops) catching = player;
    }

    public static void endDrops(ServerPlayer player) {
        if (catching == player) catching = null;
    }

    public static void finish(ServerPlayer player) {
        if (catching == player) catching = null;
        Pending pending = PENDING.remove(player.getUUID());
        if (pending == null) {
            // Cancelled before the items were taken; what a mod already threw on the ground goes back.
            giveBack(player, endWatch(player));
            return;
        }
        if (pending.committed) {
            try {
                GraveService.create(player, pending.items, pending.xp);
            } catch (RuntimeException e) {
                SecondChance.LOG.error("Could not make a grave for {}; dropping the items instead", player.getScoreboardName(), e);
                for (SavedStack s : pending.items) Mc.drop(player, s.stack(), true);
            }
        } else {
            giveBack(player, pending.items);
        }
    }

    /**
     * Runs when die() threw (another mod's death handler failed, for example), so {@link #finish} never did. A player
     * who is dead gets a grave, also if it failed before the items were taken: the death happened, only part of it
     * failed, and respawning would wipe what they carry. A player who is alive gets everything back.
     */
    public static void failed(ServerPlayer player, DamageSource source) {
        SecondChance.LOG.warn("The death of {} did not finish (another mod failed during it); keeping its items safe", player.getScoreboardName());
        if (!player.isAlive()) {
            begin(player, source);
            commit(player);
        }
        finish(player);
    }

    /** Puts items back where they came from, or anywhere in the inventory, or drops them at the player's feet. */
    public static void giveBack(ServerPlayer player, List<SavedStack> items) {
        for (SavedStack s : items) {
            SlotProvider p = SlotProviders.of(s);
            boolean back = p != null && SlotProviders.putBackSafely(p, player, s);
            if (!back) {
                ItemStack rest = s.stack();
                InventoryInsert.insert(player.getInventory(), rest);
                if (!rest.isEmpty()) Mc.drop(player, rest, false);
            }
        }
    }

    /** Called for every entity added to a server level. Returns true when the entity was caught and must not be added. */
    public static boolean catchEntity(ServerLevel level, Entity entity) {
        if (watched != null && catching == null && entity instanceof ItemEntity item && catchWatched(level, item.getItem())) return true;
        ServerPlayer player = catching;
        if (player == null || player.serverLevel() != level || !(entity instanceof ItemEntity item)) return false;
        Pending pending = PENDING.get(player.getUUID());
        if (pending == null) return false;
        ItemStack stack = item.getItem();
        if (!stack.isEmpty()) pending.items.add(new SavedStack(SavedStack.LOOSE, stack.copy()));
        return true;
    }

    private static boolean catchWatched(ServerLevel level, ItemStack stack) {
        if (watched.player.serverLevel() != level) return false;
        for (Map.Entry<String, ItemStack> slot : watched.slots.entrySet()) {
            if (!ItemStack.matches(slot.getValue(), stack)) continue;
            watched.caught.add(new SavedStack(slot.getKey(), stack.copy()));
            watched.slots.remove(slot.getKey());
            return true;
        }
        return false;
    }

    /** For loaders that collect death drops in a list first (NeoForge): moves them into the grave. */
    public static void catchDrops(ServerPlayer player, Collection<ItemEntity> drops) {
        Pending pending = PENDING.get(player.getUUID());
        if (pending == null || !pending.committed || !Config.captureOtherDrops) return;
        for (Iterator<ItemEntity> it = drops.iterator(); it.hasNext(); ) {
            ItemStack stack = it.next().getItem();
            if (!stack.isEmpty()) pending.items.add(new SavedStack(SavedStack.LOOSE, stack.copy()));
            it.remove();
        }
    }

    public static boolean isDying(ServerPlayer player) {
        return PENDING.containsKey(player.getUUID());
    }

    static int totalExperience(ServerPlayer p) {
        int level = p.experienceLevel;
        long total;
        if (level <= 16) total = (long) level * level + 6L * level;
        else if (level <= 31) total = (long) (2.5 * level * level - 40.5 * level + 360);
        else total = (long) (4.5 * level * level - 162.5 * level + 2220);
        total += Math.round(p.experienceProgress * p.getXpNeededForNextLevel());
        return (int) Math.min(Integer.MAX_VALUE, total);
    }
}
