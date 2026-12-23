package io.github.wbmjunior.secondchance.capture;

import io.github.wbmjunior.secondchance.grave.SavedStack;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;

import java.util.List;

/** Main inventory (0-35), armor (36-39), offhand (40) and any other slot vanilla keeps in the inventory. */
final class VanillaSlots implements SlotProvider {
    @Override
    public String id() {
        return "inv";
    }

    @Override
    public boolean available() {
        return true;
    }

    @Override
    public void takeAll(ServerPlayer player, List<SavedStack> out) {
        Inventory inv = player.getInventory();
        for (int i = 0; i < inv.getContainerSize(); i++) {
            ItemStack stack = inv.removeItemNoUpdate(i);
            if (!stack.isEmpty()) out.add(new SavedStack("inv#" + i, stack));
        }
        inv.setChanged();
    }

    @Override
    public boolean putBack(ServerPlayer player, SavedStack s) {
        int slot = index(s.slot());
        Inventory inv = player.getInventory();
        if (slot < 0 || slot >= inv.getContainerSize() || !inv.getItem(slot).isEmpty()) return false;
        inv.setItem(slot, s.stack());
        return true;
    }

    @Override
    public ItemStack peek(ServerPlayer player, String key) {
        int slot = index(key);
        Inventory inv = player.getInventory();
        return slot < 0 || slot >= inv.getContainerSize() ? ItemStack.EMPTY : inv.getItem(slot);
    }

    @Override
    public Component describe(SavedStack s) {
        int slot = index(s.slot());
        if (slot >= 0 && slot < 9) return Component.translatable("second_chance.slot.hotbar", slot + 1);
        if (slot >= 9 && slot < Inventory.INVENTORY_SIZE) return Component.translatable("second_chance.slot.inventory");
        if (slot == Inventory.SLOT_OFFHAND) return Component.translatable("second_chance.slot.offhand");
        if (slot >= Inventory.INVENTORY_SIZE && slot < Inventory.INVENTORY_SIZE + 4) return Component.translatable("second_chance.slot.armor");
        return Component.translatable("second_chance.slot.other");
    }

    static int index(String key) {
        int hash = key.indexOf('#');
        try {
            return hash < 0 ? -1 : Integer.parseInt(key.substring(hash + 1));
        } catch (NumberFormatException e) {
            return -1;
        }
    }
}
