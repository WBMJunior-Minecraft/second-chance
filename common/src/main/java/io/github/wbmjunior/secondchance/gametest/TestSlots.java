package io.github.wbmjunior.secondchance.gametest;

import io.github.wbmjunior.secondchance.capture.SlotProvider;
import io.github.wbmjunior.secondchance.grave.SavedStack;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * A slot provider for the tests that stands in for another mod's slots (one slot per player, key "sctest#0"), and
 * can be told to fail the way a buggy mod might: by throwing after it already moved the item.
 */
final class TestSlots implements SlotProvider {
    enum Fail { NONE, TAKE, PUT_BACK, DROP }

    static final TestSlots INSTANCE = new TestSlots();
    static final String KEY = "sctest#0";

    private final Map<UUID, ItemStack> slot = new HashMap<>();
    private final Map<UUID, Fail> fail = new HashMap<>();

    private TestSlots() {}

    void set(ServerPlayer player, ItemStack stack, Fail how) {
        slot.put(player.getUUID(), stack);
        fail.put(player.getUUID(), how);
    }

    void fail(ServerPlayer player, Fail how) {
        fail.put(player.getUUID(), how);
    }

    ItemStack held(ServerPlayer player) {
        return slot.getOrDefault(player.getUUID(), ItemStack.EMPTY);
    }

    void forget(ServerPlayer player) {
        slot.remove(player.getUUID());
        fail.remove(player.getUUID());
    }

    @Override
    public String id() {
        return "sctest";
    }

    @Override
    public boolean available() {
        return true;
    }

    @Override
    public void takeAll(ServerPlayer player, List<SavedStack> out) {
        ItemStack s = held(player);
        if (s.isEmpty()) return;
        out.add(new SavedStack(KEY, s.copy()));
        // A mod that fails while emptying its slot: the item is still there.
        if (fail.get(player.getUUID()) == Fail.TAKE) throw new IllegalStateException("test: a slot mod failed while emptying its slot");
        // A mod that throws something else on the ground as its slot empties.
        if (fail.get(player.getUUID()) == Fail.DROP) io.github.wbmjunior.secondchance.compat.Mc.drop(player, new ItemStack(Items.GOLD_NUGGET), false);
        slot.remove(player.getUUID());
    }

    @Override
    public boolean putBack(ServerPlayer player, SavedStack s) {
        if (!KEY.equals(s.slot()) || !held(player).isEmpty()) return false;
        slot.put(player.getUUID(), s.stack());
        // A mod that fails after it already took the item (for example in an equip callback).
        if (fail.get(player.getUUID()) == Fail.PUT_BACK) throw new IllegalStateException("test: a slot mod failed after taking the item back");
        return true;
    }

    @Override
    public List<String> slotKeys(ServerPlayer player) {
        return List.of(KEY);
    }

    @Override
    public ItemStack peek(ServerPlayer player, String key) {
        return KEY.equals(key) ? held(player) : ItemStack.EMPTY;
    }

    @Override
    public Component describe(SavedStack s) {
        return Component.literal("test slot");
    }
}
