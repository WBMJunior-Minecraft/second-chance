package io.github.wbmjunior.secondchance.capture;

import io.github.wbmjunior.secondchance.grave.SavedStack;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;

import java.util.List;

/** One kind of slot a player can carry items in (vanilla inventory, Curios, Trinkets, Accessories, Ohmega). */
public interface SlotProvider {
    /** Prefix of this provider's slot keys, e.g. "curios". */
    String id();

    /** False when the mod behind it is missing or its API could not be read. */
    boolean available();

    /** Moves every item out of the player's slots into {@code out}, leaving the slots empty. */
    void takeAll(ServerPlayer player, List<SavedStack> out);

    /** Puts the stack back in the slot it came from, if that slot exists and is empty. Returns true if it went in. */
    boolean putBack(ServerPlayer player, SavedStack stack);

    /** Keys of every (non-cosmetic) slot the player has right now, full or empty. Used by the tests. */
    default List<String> slotKeys(ServerPlayer player) {
        return List.of();
    }

    /** What the slot with this key holds right now, without changing it; empty if unknown. */
    default ItemStack peek(ServerPlayer player, String key) {
        return ItemStack.EMPTY;
    }

    /** Short name of the slot, for the preview. */
    Component describe(SavedStack stack);
}
