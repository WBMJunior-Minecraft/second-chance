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

/** Trinkets Updated (Fabric and NeoForge). Keys: "trinkets:&lt;group&gt;/&lt;slot&gt;#&lt;index&gt;", cosmetic "#c&lt;index&gt;". */
final class TrinketsSlots implements SlotProvider {
    private final Method getAttachment;
    private final Method getInventory;
    private final Method getCosmetic;
    private final Method setCosmetic;

    TrinketsSlots() {
        Class<?> api = Reflect.type("eu.pb4.trinkets.api.TrinketsApi");
        Class<?> attachment = Reflect.type("eu.pb4.trinkets.api.TrinketAttachment");
        Class<?> inventory = Reflect.type("eu.pb4.trinkets.api.TrinketInventory");
        getAttachment = Reflect.method(api, "getAttachment", LivingEntity.class);
        getInventory = Reflect.method(attachment, "getInventory");
        getCosmetic = Reflect.method(inventory, "getCosmeticItem", int.class);
        setCosmetic = Reflect.method(inventory, "setCosmeticItem", int.class, ItemStack.class);
    }

    @Override
    public String id() {
        return "trinkets";
    }

    @Override
    public boolean available() {
        return getAttachment != null && getInventory != null && getCosmetic != null && setCosmetic != null;
    }

    private Map<?, ?> groups(ServerPlayer player) {
        Object attachment = Reflect.call(getAttachment, null, player);
        if (attachment == null) return Map.of();
        return Reflect.call(getInventory, attachment) instanceof Map<?, ?> m ? m : Map.of();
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
                        out.add(new SavedStack(prefix + i, s.copy()));
                        inv.setItem(i, ItemStack.EMPTY);
                    }
                    if (Reflect.call(getCosmetic, inv, i) instanceof ItemStack c && !c.isEmpty()) {
                        out.add(new SavedStack(prefix + "c" + i, c.copy()));
                        Reflect.call(setCosmetic, inv, i, ItemStack.EMPTY);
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

    @Override
    public boolean putBack(ServerPlayer player, SavedStack s) {
        String rest = s.slot().substring("trinkets:".length());
        int slash = rest.indexOf('/');
        int hash = rest.lastIndexOf('#');
        if (slash < 0 || hash < slash) return false;
        String group = rest.substring(0, slash);
        String name = rest.substring(slash + 1, hash);
        String idx = rest.substring(hash + 1);
        boolean cosmetic = idx.startsWith("c");
        int i;
        try {
            i = Integer.parseInt(cosmetic ? idx.substring(1) : idx);
        } catch (NumberFormatException e) {
            return false;
        }
        if (!(groups(player).get(group) instanceof Map<?, ?> slots) || !(slots.get(name) instanceof Container inv)) return false;
        if (i >= inv.getContainerSize()) return false;
        if (cosmetic) {
            if (!(Reflect.call(getCosmetic, inv, i) instanceof ItemStack c) || !c.isEmpty()) return false;
            return Boolean.TRUE.equals(Reflect.call(setCosmetic, inv, i, s.stack()));
        }
        if (!inv.getItem(i).isEmpty()) return false;
        inv.setItem(i, s.stack());
        inv.setChanged();
        return true;
    }

    @Override
    public Component describe(SavedStack s) {
        String rest = s.slot().substring("trinkets:".length());
        int hash = rest.lastIndexOf('#');
        return Component.translatable("second_chance.slot.trinkets", hash < 0 ? rest : rest.substring(0, hash));
    }
}
