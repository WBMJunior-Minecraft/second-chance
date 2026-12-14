package io.github.wbmjunior.secondchance.capture;

import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;

/**
 * Puts a stack into the main inventory (hotbar and the 27 slots above it), shrinking it by what fit.
 * Vanilla's Inventory.add deletes whatever does not fit when the player is in creative mode, which would
 * lose grave items; this never deletes anything.
 */
public final class InventoryInsert {
    private InventoryInsert() {}

    public static void insert(Inventory inv, ItemStack stack) {
        for (int i = 0; i < Inventory.INVENTORY_SIZE && !stack.isEmpty(); i++) {
            ItemStack have = inv.getItem(i);
            if (!have.isEmpty() && ItemStack.isSameItemSameComponents(have, stack)) {
                int space = Math.min(have.getMaxStackSize(), inv.getMaxStackSize(have)) - have.getCount();
                if (space > 0) {
                    int put = Math.min(space, stack.getCount());
                    have.grow(put);
                    stack.shrink(put);
                }
            }
        }
        for (int i = 0; i < Inventory.INVENTORY_SIZE && !stack.isEmpty(); i++) {
            if (inv.getItem(i).isEmpty()) {
                int put = Math.min(stack.getCount(), Math.min(stack.getMaxStackSize(), inv.getMaxStackSize(stack)));
                inv.setItem(i, stack.split(put));
            }
        }
        inv.setChanged();
    }
}
