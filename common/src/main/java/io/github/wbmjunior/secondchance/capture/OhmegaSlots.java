package io.github.wbmjunior.secondchance.capture;

import io.github.wbmjunior.secondchance.grave.SavedStack;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

import java.lang.reflect.Method;
import java.util.List;

/** Ohmega (Fabric and NeoForge). Keys: "ohmega#&lt;index&gt;". */
final class OhmegaSlots implements SlotProvider {
    private final Method getContainer;
    private final Method getSlots;
    private final Method getStack;
    private final Method setStack;
    private final Object generic;

    OhmegaSlots() {
        Class<?> helper = Reflect.type("com.swacky.ohmega.api.AccessoryHelper");
        Class<?> container = Reflect.type("com.swacky.ohmega.common.dataattachment.AccessoryContainer");
        Class<?> context = Reflect.type("com.swacky.ohmega.api.event.EquipContext");
        getContainer = Reflect.method(helper, "getContainer", Player.class);
        getSlots = Reflect.method(container, "getSlots");
        getStack = Reflect.method(container, "getStackInSlot", int.class);
        setStack = context == null ? null : Reflect.method(container, "setStackInSlot", Player.class, int.class, ItemStack.class, context);
        Object g = null;
        if (context != null && context.isEnum()) {
            for (Object c : context.getEnumConstants()) if (((Enum<?>) c).name().equals("GENERIC")) g = c;
        }
        generic = g;
    }

    @Override
    public String id() {
        return "ohmega";
    }

    @Override
    public boolean available() {
        return getContainer != null && getSlots != null && getStack != null && setStack != null && generic != null;
    }

    @Override
    public void takeAll(ServerPlayer player, List<SavedStack> out) {
        Object c = Reflect.call(getContainer, null, player);
        if (c == null || !(Reflect.call(getSlots, c) instanceof Integer n)) return;
        for (int i = 0; i < n; i++) {
            if (Reflect.call(getStack, c, i) instanceof ItemStack s && !s.isEmpty()) {
                ItemStack copy = s.copy();
                Reflect.call(setStack, c, player, i, ItemStack.EMPTY, generic);
                // Keep it only if the slot really is empty now (Ohmega can refuse, or fail part way).
                if (Reflect.call(getStack, c, i) instanceof ItemStack now && now.isEmpty()) out.add(new SavedStack("ohmega#" + i, copy));
            }
        }
    }

    @Override
    public List<String> slotKeys(ServerPlayer player) {
        Object c = Reflect.call(getContainer, null, player);
        if (c == null || !(Reflect.call(getSlots, c) instanceof Integer n)) return List.of();
        List<String> keys = new java.util.ArrayList<>();
        for (int i = 0; i < n; i++) keys.add("ohmega#" + i);
        return keys;
    }

    @Override
    public boolean putBack(ServerPlayer player, SavedStack s) {
        int i = VanillaSlots.index(s.slot());
        Object c = Reflect.call(getContainer, null, player);
        if (i < 0 || c == null || !(Reflect.call(getSlots, c) instanceof Integer n) || i >= n) return false;
        if (!(Reflect.call(getStack, c, i) instanceof ItemStack cur) || !cur.isEmpty()) return false;
        return Boolean.TRUE.equals(Reflect.call(setStack, c, player, i, s.stack(), generic));
    }

    @Override
    public ItemStack peek(ServerPlayer player, String key) {
        int i = VanillaSlots.index(key);
        Object c = Reflect.call(getContainer, null, player);
        if (i < 0 || c == null || !(Reflect.call(getSlots, c) instanceof Integer n) || i >= n) return ItemStack.EMPTY;
        return Reflect.call(getStack, c, i) instanceof ItemStack cur ? cur : ItemStack.EMPTY;
    }

    @Override
    public Component describe(SavedStack s) {
        return Component.translatable("second_chance.slot.ohmega");
    }
}
