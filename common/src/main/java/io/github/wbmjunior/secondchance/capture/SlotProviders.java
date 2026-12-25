package io.github.wbmjunior.secondchance.capture;

import io.github.wbmjunior.secondchance.Config;
import io.github.wbmjunior.secondchance.SecondChance;
import io.github.wbmjunior.secondchance.grave.SavedStack;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/** The slot providers in use. Mod providers are only built when their mod is loaded, and drop out if their API changed. */
public final class SlotProviders {
    private static List<SlotProvider> providers;

    private SlotProviders() {}

    public static synchronized List<SlotProvider> all() {
        if (providers == null) {
            List<SlotProvider> list = new ArrayList<>();
            list.add(new VanillaSlots());
            if (Config.modSlots) {
                tryAdd(list, "curios", "Curios", CuriosSlots::new);
                tryAdd(list, "trinkets_updated", "Trinkets Updated", TrinketsSlots::new);
                tryAdd(list, "ohmega", "Ohmega", OhmegaSlots::new);
            }
            providers = List.copyOf(list);
        }
        return providers;
    }

    private static void tryAdd(List<SlotProvider> list, String modId, String name, java.util.function.Supplier<SlotProvider> make) {
        // Trinkets Updated is "trinkets_updated"; on Fabric it also provides the old "trinkets" id.
        if (!SecondChance.isModLoaded(modId) && !(modId.equals("trinkets_updated") && SecondChance.isModLoaded("trinkets"))) return;
        try {
            SlotProvider p = make.get();
            if (p.available()) {
                list.add(p);
                SecondChance.LOG.info("Graves will keep {} slots", name);
            } else {
                SecondChance.LOG.warn("{} is loaded but its API looks different than expected; its items will drop as usual", name);
            }
        } catch (LinkageError | RuntimeException e) {
            SecondChance.LOG.warn("Could not hook into {}; its items will drop as usual", name, e);
        }
    }

    /**
     * Empties a provider's slots into {@code out}. If the provider throws part way, an item it listed but left in its
     * slot is taken off the list again, so it can't be both in the grave and still on the player.
     */
    public static void takeAllSafely(SlotProvider p, ServerPlayer player, List<SavedStack> out) {
        int before = out.size();
        try {
            p.takeAll(player, out);
        } catch (RuntimeException | LinkageError e) {
            SecondChance.LOG.warn("Could not empty {} slots of {}", p.id(), player.getScoreboardName(), e);
            List<SavedStack> added = out.subList(before, out.size());
            added.removeIf(s -> stillThere(p, player, s.slot()));
        }
    }

    /** Copies what a mod's slots hold into {@code out}, by slot key, and leaves the slots alone. Vanilla's own are left out. */
    static void peekAllSafely(SlotProvider p, ServerPlayer player, Map<String, ItemStack> out) {
        if (p instanceof VanillaSlots) return;
        try {
            for (String key : p.slotKeys(player)) {
                ItemStack s = p.peek(player, key);
                if (!s.isEmpty()) out.put(key, s.copy());
            }
        } catch (RuntimeException | LinkageError e) {
            SecondChance.LOG.warn("Could not look into {} slots of {}", p.id(), player.getScoreboardName(), e);
        }
    }

    /** Whether the slot this stack came from holds the same thing. */
    static boolean holds(ServerPlayer player, SavedStack s) {
        SlotProvider p = of(s);
        try {
            return p != null && ItemStack.matches(p.peek(player, s.slot()), s.stack());
        } catch (RuntimeException | LinkageError e) {
            return false;
        }
    }

    /**
     * Puts a stack back into its slot. If the provider throws, it may have taken the item already; the slot is checked
     * so the item isn't handed out a second time.
     */
    public static boolean putBackSafely(SlotProvider p, ServerPlayer player, SavedStack s) {
        try {
            return p.putBack(player, s);
        } catch (RuntimeException | LinkageError e) {
            SecondChance.LOG.warn("Could not put an item back into {} slots of {}", p.id(), player.getScoreboardName(), e);
            return stillThere(p, player, s.slot());
        }
    }

    private static boolean stillThere(SlotProvider p, ServerPlayer player, String key) {
        try {
            return !p.peek(player, key).isEmpty();
        } catch (RuntimeException | LinkageError e) {
            return false;
        }
    }

    public static SlotProvider of(SavedStack s) {
        String p = s.provider();
        for (SlotProvider provider : all()) if (provider.id().equals(p)) return provider;
        return null;
    }

    public static Component describe(SavedStack s) {
        if (SavedStack.LOOSE.equals(s.slot())) return Component.translatable("second_chance.slot.loose");
        SlotProvider p = of(s);
        return p == null ? Component.translatable("second_chance.slot.other") : p.describe(s);
    }

    /** For tests: adds a provider (once) to the list in use. */
    public static synchronized void addForTests(SlotProvider p) {
        List<SlotProvider> list = new ArrayList<>(all());
        if (!list.contains(p)) list.add(p);
        providers = List.copyOf(list);
    }

    /** For tests: rebuild the list on next use. */
    public static synchronized void reset() {
        providers = null;
    }
}
