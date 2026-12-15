package io.github.wbmjunior.secondchance.capture;

import io.github.wbmjunior.secondchance.Config;
import io.github.wbmjunior.secondchance.SecondChance;
import io.github.wbmjunior.secondchance.grave.SavedStack;
import net.minecraft.network.chat.Component;

import java.util.ArrayList;
import java.util.List;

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

    /** For tests: rebuild the list on next use. */
    public static synchronized void reset() {
        providers = null;
    }
}
