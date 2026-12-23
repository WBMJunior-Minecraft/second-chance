package io.github.wbmjunior.secondchance.capture;

import io.github.wbmjunior.secondchance.grave.SavedStack;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;

import java.lang.reflect.Method;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/** Curios (NeoForge). Keys: "curios:&lt;slot type&gt;#&lt;index&gt;", cosmetic slots "#c&lt;index&gt;". */
final class CuriosSlots implements SlotProvider {
    private final Method getInventory;
    private final Method getCurios;
    private final Method getStacks;
    private final Method getCosmeticStacks;
    private final Method getSlots;
    private final Method getStack;
    private final Method setStack;

    CuriosSlots() {
        Class<?> api = Reflect.type("top.theillusivec4.curios.api.CuriosApi");
        Class<?> handler = Reflect.type("top.theillusivec4.curios.api.type.capability.ICuriosItemHandler");
        Class<?> stacksHandler = Reflect.type("top.theillusivec4.curios.api.type.inventory.ICurioStacksHandler");
        Class<?> dynamic = Reflect.type("top.theillusivec4.curios.api.type.inventory.IDynamicStackHandler");
        getInventory = Reflect.method(api, "getCuriosInventory", LivingEntity.class);
        getCurios = Reflect.method(handler, "getCurios");
        getStacks = Reflect.method(stacksHandler, "getStacks");
        getCosmeticStacks = Reflect.method(stacksHandler, "getCosmeticStacks");
        getSlots = Reflect.method(dynamic, "getSlots");
        getStack = Reflect.method(dynamic, "getStackInSlot", int.class);
        setStack = Reflect.method(dynamic, "setStackInSlot", int.class, ItemStack.class);
    }

    @Override
    public String id() {
        return "curios";
    }

    @Override
    public boolean available() {
        return getInventory != null && getCurios != null && getStacks != null && getCosmeticStacks != null
                && getSlots != null && getStack != null && setStack != null;
    }

    private Map<?, ?> curios(ServerPlayer player) {
        Object opt = Reflect.call(getInventory, null, player);
        if (!(opt instanceof Optional<?> o) || o.isEmpty()) return Map.of();
        return Reflect.call(getCurios, o.get()) instanceof Map<?, ?> m ? m : Map.of();
    }

    @Override
    public void takeAll(ServerPlayer player, List<SavedStack> out) {
        for (Map.Entry<?, ?> e : curios(player).entrySet()) {
            String type = String.valueOf(e.getKey());
            drain(Reflect.call(getStacks, e.getValue()), "curios:" + type + "#", out);
            drain(Reflect.call(getCosmeticStacks, e.getValue()), "curios:" + type + "#c", out);
        }
    }

    private void drain(Object stacks, String prefix, List<SavedStack> out) {
        if (stacks == null || !(Reflect.call(getSlots, stacks) instanceof Integer n)) return;
        for (int i = 0; i < n; i++) {
            if (Reflect.call(getStack, stacks, i) instanceof ItemStack s && !s.isEmpty()) {
                ItemStack copy = s.copy();
                Reflect.call(setStack, stacks, i, ItemStack.EMPTY);
                // Only keep it if the slot really is empty now; otherwise it would be in the grave and in the slot.
                if (Reflect.call(getStack, stacks, i) instanceof ItemStack now && now.isEmpty()) out.add(new SavedStack(prefix + i, copy));
            }
        }
    }

    @Override
    public List<String> slotKeys(ServerPlayer player) {
        List<String> keys = new java.util.ArrayList<>();
        for (Map.Entry<?, ?> e : curios(player).entrySet()) {
            Object stacks = Reflect.call(getStacks, e.getValue());
            if (stacks != null && Reflect.call(getSlots, stacks) instanceof Integer n) {
                for (int i = 0; i < n; i++) keys.add("curios:" + e.getKey() + "#" + i);
            }
        }
        return keys;
    }

    /** The stack handler and index a key points at, or null. */
    private Object[] locate(ServerPlayer player, String key) {
        if (!key.startsWith("curios:")) return null;
        String rest = key.substring("curios:".length());
        int hash = rest.lastIndexOf('#');
        if (hash < 0) return null;
        String type = rest.substring(0, hash);
        String idx = rest.substring(hash + 1);
        boolean cosmetic = idx.startsWith("c");
        int i;
        try {
            i = Integer.parseInt(cosmetic ? idx.substring(1) : idx);
        } catch (NumberFormatException e) {
            return null;
        }
        Object handler = curios(player).get(type);
        if (handler == null) return null;
        Object stacks = Reflect.call(cosmetic ? getCosmeticStacks : getStacks, handler);
        if (stacks == null || !(Reflect.call(getSlots, stacks) instanceof Integer n) || i < 0 || i >= n) return null;
        return new Object[] {stacks, i};
    }

    @Override
    public boolean putBack(ServerPlayer player, SavedStack s) {
        Object[] at = locate(player, s.slot());
        if (at == null) return false;
        if (!(Reflect.call(getStack, at[0], at[1]) instanceof ItemStack cur) || !cur.isEmpty()) return false;
        Reflect.call(setStack, at[0], at[1], s.stack());
        return true;
    }

    @Override
    public ItemStack peek(ServerPlayer player, String key) {
        Object[] at = locate(player, key);
        return at != null && Reflect.call(getStack, at[0], at[1]) instanceof ItemStack cur ? cur : ItemStack.EMPTY;
    }

    @Override
    public Component describe(SavedStack s) {
        String rest = s.slot().substring("curios:".length());
        int hash = rest.lastIndexOf('#');
        return Component.translatable("second_chance.slot.curios", hash < 0 ? rest : rest.substring(0, hash));
    }
}
