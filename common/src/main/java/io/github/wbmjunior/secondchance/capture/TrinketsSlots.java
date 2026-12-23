package io.github.wbmjunior.secondchance.capture;

import io.github.wbmjunior.secondchance.grave.SavedStack;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Container;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;

import java.lang.reflect.Method;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/** Trinkets (Fabric; Trinkets Updated, its successor on 26.x, has no 1.21.1 build). Keys: "trinkets:&lt;group&gt;/&lt;slot&gt;#&lt;index&gt;". */
final class TrinketsSlots implements SlotProvider {
    private final Method getComponent;
    private final Method getInventory;

    TrinketsSlots() {
        Class<?> api = Reflect.type("dev.emi.trinkets.api.TrinketsApi");
        Class<?> component = Reflect.type("dev.emi.trinkets.api.TrinketComponent");
        getComponent = Reflect.method(api, "getTrinketComponent", LivingEntity.class);
        getInventory = Reflect.method(component, "getInventory");
    }

    @Override
    public String id() {
        return "trinkets";
    }

    @Override
    public boolean available() {
        return getComponent != null && getInventory != null;
    }

    private Map<?, ?> groups(ServerPlayer player) {
        Object opt = Reflect.call(getComponent, null, player);
        if (!(opt instanceof Optional<?> o) || o.isEmpty()) return Map.of();
        return Reflect.call(getInventory, o.get()) instanceof Map<?, ?> m ? m : Map.of();
    }

    @Override
    public void takeAll(ServerPlayer player, List<SavedStack> out) {
        for (Map.Entry<?, ?> group : groups(player).entrySet()) {
            if (!(group.getValue() instanceof Map<?, ?> slots)) continue;
            for (Map.Entry<?, ?> slot : slots.entrySet()) {
                if (!(slot.getValue() instanceof Container inv)) continue;
                String prefix = "trinkets:" + group.getKey() + "/" + slot.getKey() + "#";
                for (int i = 0; i < inv.getContainerSize(); i++) {
                    ItemStack s = inv.getItem(i);
                    if (!s.isEmpty()) {
                        ItemStack copy = s.copy();
                        try {
                            inv.setItem(i, ItemStack.EMPTY);
                        } finally {
                            // Keep it only if the slot really is empty now, even if emptying it threw.
                            if (inv.getItem(i).isEmpty()) out.add(new SavedStack(prefix + i, copy));
                        }
                    }
                }
                inv.setChanged();
            }
        }
    }

    @Override
    public List<String> slotKeys(ServerPlayer player) {
        List<String> keys = new java.util.ArrayList<>();
        for (Map.Entry<?, ?> group : groups(player).entrySet()) {
            if (!(group.getValue() instanceof Map<?, ?> slots)) continue;
            for (Map.Entry<?, ?> slot : slots.entrySet()) {
                if (!(slot.getValue() instanceof Container inv)) continue;
                for (int i = 0; i < inv.getContainerSize(); i++) keys.add("trinkets:" + group.getKey() + "/" + slot.getKey() + "#" + i);
            }
        }
        return keys;
    }

    private record Spot(Container inv, int index) {}

    /** The trinket inventory and index a key points at, or null. */
    private Spot locate(ServerPlayer player, String key) {
        if (!key.startsWith("trinkets:")) return null;
        String rest = key.substring("trinkets:".length());
        int slash = rest.indexOf('/');
        int hash = rest.lastIndexOf('#');
        if (slash < 0 || hash < slash) return null;
        String group = rest.substring(0, slash);
        String name = rest.substring(slash + 1, hash);
        String idx = rest.substring(hash + 1);
        int i;
        try {
            i = Integer.parseInt(idx);
        } catch (NumberFormatException e) {
            return null;
        }
        if (!(groups(player).get(group) instanceof Map<?, ?> slots) || !(slots.get(name) instanceof Container inv)) return null;
        if (i < 0 || i >= inv.getContainerSize()) return null;
        return new Spot(inv, i);
    }

    private ItemStack get(Spot at) {
        return at.inv().getItem(at.index());
    }

    @Override
    public boolean putBack(ServerPlayer player, SavedStack s) {
        Spot at = locate(player, s.slot());
        if (at == null || !get(at).isEmpty()) return false;
        at.inv().setItem(at.index(), s.stack());
        at.inv().setChanged();
        return true;
    }

    @Override
    public ItemStack peek(ServerPlayer player, String key) {
        Spot at = locate(player, key);
        return at == null ? ItemStack.EMPTY : get(at);
    }

    @Override
    public Component describe(SavedStack s) {
        String rest = s.slot().substring("trinkets:".length());
        int hash = rest.lastIndexOf('#');
        return Component.translatable("second_chance.slot.trinkets", hash < 0 ? rest : rest.substring(0, hash));
    }
}
