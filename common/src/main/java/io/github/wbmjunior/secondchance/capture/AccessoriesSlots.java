package io.github.wbmjunior.secondchance.capture;

import io.github.wbmjunior.secondchance.grave.SavedStack;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Container;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;

import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/** Accessories (Fabric and NeoForge). Keys: "accessories:&lt;slot&gt;#&lt;index&gt;", cosmetic slots "#c&lt;index&gt;". */
final class AccessoriesSlots implements SlotProvider {
    private static final String PREFIX = "accessories:";

    private final Method getCapability;
    private final Method getContainers;
    private final Method getAccessories;
    private final Method getCosmetics;

    AccessoriesSlots() {
        Class<?> capability = Reflect.type("io.wispforest.accessories.api.AccessoriesCapability");
        Class<?> container = Reflect.type("io.wispforest.accessories.api.AccessoriesContainer");
        getCapability = Reflect.method(capability, "get", LivingEntity.class);
        getContainers = Reflect.method(capability, "getContainers");
        getAccessories = Reflect.method(container, "getAccessories");
        getCosmetics = Reflect.method(container, "getCosmeticAccessories");
    }

    @Override
    public String id() {
        return "accessories";
    }

    @Override
    public boolean available() {
        return getCapability != null && getContainers != null && getAccessories != null && getCosmetics != null;
    }

    private Map<?, ?> containers(ServerPlayer player) {
        Object capability = Reflect.call(getCapability, null, player);
        if (capability == null) return Map.of();
        return Reflect.call(getContainers, capability) instanceof Map<?, ?> m ? m : Map.of();
    }

    @Override
    public void takeAll(ServerPlayer player, List<SavedStack> out) {
        for (Map.Entry<?, ?> e : containers(player).entrySet()) {
            drain(Reflect.call(getAccessories, e.getValue()), PREFIX + e.getKey() + "#", out);
            drain(Reflect.call(getCosmetics, e.getValue()), PREFIX + e.getKey() + "#c", out);
        }
    }

    private static void drain(Object slots, String prefix, List<SavedStack> out) {
        if (!(slots instanceof Container inv)) return;
        for (int i = 0; i < inv.getContainerSize(); i++) {
            ItemStack s = inv.getItem(i);
            if (s.isEmpty()) continue;
            ItemStack copy = s.copy();
            try {
                inv.setItem(i, ItemStack.EMPTY);
            } finally {
                // Keep it only if the slot really is empty now, even if emptying it threw.
                if (inv.getItem(i).isEmpty()) out.add(new SavedStack(prefix + i, copy));
            }
        }
    }

    @Override
    public List<String> slotKeys(ServerPlayer player) {
        List<String> keys = new ArrayList<>();
        for (Map.Entry<?, ?> e : containers(player).entrySet()) {
            if (!(Reflect.call(getAccessories, e.getValue()) instanceof Container inv)) continue;
            for (int i = 0; i < inv.getContainerSize(); i++) keys.add(PREFIX + e.getKey() + "#" + i);
        }
        return keys;
    }

    private record Spot(Container inv, int index) {}

    /** The slots and index a key points at, or null. */
    private Spot locate(ServerPlayer player, String key) {
        if (!key.startsWith(PREFIX)) return null;
        int hash = key.lastIndexOf('#');
        if (hash < 0) return null;
        String idx = key.substring(hash + 1);
        boolean cosmetic = idx.startsWith("c");
        int i;
        try {
            i = Integer.parseInt(cosmetic ? idx.substring(1) : idx);
        } catch (NumberFormatException e) {
            return null;
        }
        Object container = containers(player).get(key.substring(PREFIX.length(), hash));
        if (container == null) return null;
        if (!(Reflect.call(cosmetic ? getCosmetics : getAccessories, container) instanceof Container inv)) return null;
        return i < 0 || i >= inv.getContainerSize() ? null : new Spot(inv, i);
    }

    @Override
    public boolean putBack(ServerPlayer player, SavedStack s) {
        Spot at = locate(player, s.slot());
        if (at == null || !at.inv().getItem(at.index()).isEmpty()) return false;
        // Accessories cuts a stack down to what the slot allows, usually 1; a bigger one goes to the inventory whole.
        if (s.stack().getCount() > at.inv().getMaxStackSize(s.stack())) return false;
        at.inv().setItem(at.index(), s.stack());
        // Accessories quietly ignores a slot it thinks is out of range; then the item goes to the inventory instead.
        return !at.inv().getItem(at.index()).isEmpty();
    }

    @Override
    public ItemStack peek(ServerPlayer player, String key) {
        Spot at = locate(player, key);
        return at == null ? ItemStack.EMPTY : at.inv().getItem(at.index());
    }

    @Override
    public Component describe(SavedStack s) {
        String rest = s.slot().substring(PREFIX.length());
        int hash = rest.lastIndexOf('#');
        return Component.translatable("second_chance.slot.accessories", hash < 0 ? rest : rest.substring(0, hash));
    }
}
