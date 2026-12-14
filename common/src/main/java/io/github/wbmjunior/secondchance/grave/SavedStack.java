package io.github.wbmjunior.secondchance.grave;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.world.item.ItemStack;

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
