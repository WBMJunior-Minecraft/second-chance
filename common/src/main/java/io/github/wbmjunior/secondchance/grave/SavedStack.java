package io.github.wbmjunior.secondchance.grave;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.world.item.ItemStack;

import java.util.ArrayList;
import java.util.List;

/**
 * One stack in a grave and the slot it came from. Slot keys: "inv#12" (main inventory), "armor#36".."armor#39",
 * "offhand#40", "curios:ring#0", "curios:ring#c0" (cosmetic), "trinkets:hand/ring#0", "ohmega:#3", "loose" (dropped by
 * something else when you died).
 */
public record SavedStack(String slot, ItemStack stack) {
    public static final String LOOSE = "loose";

    public static final Codec<SavedStack> CODEC = RecordCodecBuilder.create(i -> i.group(
            Codec.STRING.fieldOf("slot").forGetter(SavedStack::slot),
            ItemStack.CODEC.fieldOf("item").forGetter(SavedStack::stack)
    ).apply(i, SavedStack::new));

    /** The most of one item vanilla can write to a file as one stack. */
    private static final int MAX_SAVED = 99;

    /** The same items, with stacks bigger than vanilla can save (some mods make them) cut into several. */
    public static List<SavedStack> savable(List<SavedStack> items) {
        List<SavedStack> out = new ArrayList<>(items.size());
        for (SavedStack s : items) {
            ItemStack rest = s.stack();
            boolean first = true;
            while (rest.getCount() > MAX_SAVED) {
                out.add(new SavedStack(first ? s.slot() : LOOSE, rest.split(MAX_SAVED)));
                first = false;
            }
            out.add(first ? s : new SavedStack(LOOSE, rest));
        }
        return out;
    }

    /** The part before the first ':' or '#', which names the provider that owns the slot. */
    public String provider() {
        int end = slot.length();
        int colon = slot.indexOf(':');
        int hash = slot.indexOf('#');
        if (colon >= 0) end = colon;
        if (hash >= 0 && hash < end) end = hash;
        return slot.substring(0, end);
    }
}
