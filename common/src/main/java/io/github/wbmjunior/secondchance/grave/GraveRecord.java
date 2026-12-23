package io.github.wbmjunior.secondchance.grave;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.core.BlockPos;
import net.minecraft.core.UUIDUtil;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.ResolvableProfile;
import net.minecraft.world.level.Level;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

/**
 * Everything one death left behind. The saved file of records is the source of truth; the grave block only points at
 * its record. A record with {@code placed == false} has no block (no room was found, or the block was removed) and is
 * claimed with /secondchance claim.
 */
public final class GraveRecord {
    public static final Codec<GraveRecord> CODEC = RecordCodecBuilder.create(i -> i.group(
            UUIDUtil.CODEC.fieldOf("id").forGetter(r -> r.id),
            UUIDUtil.CODEC.fieldOf("owner").forGetter(r -> r.owner),
            Codec.STRING.fieldOf("owner_name").forGetter(r -> r.ownerName),
            // Left out when it can't be saved (a name longer than vanilla allows, on some offline servers); a head without a skin is no reason to lose a grave.
            ResolvableProfile.CODEC.optionalFieldOf("profile").forGetter(r -> Optional.ofNullable(r.profile).filter(GraveRecord::savable)),
            ResourceKey.codec(Registries.DIMENSION).fieldOf("dimension").forGetter(r -> r.dimension),
            BlockPos.CODEC.fieldOf("pos").forGetter(r -> r.pos),
            Codec.INT.optionalFieldOf("rotation", 0).forGetter(r -> r.rotation),
            Codec.LONG.fieldOf("died_at").forGetter(r -> r.diedAt),
            Codec.LONG.fieldOf("locked_until").forGetter(r -> r.lockedUntil),
            SavedStack.CODEC.listOf().fieldOf("items").forGetter(r -> r.items),
            Codec.INT.optionalFieldOf("xp", 0).forGetter(r -> r.xp),
            Codec.BOOL.optionalFieldOf("placed", false).forGetter(r -> r.placed)
    ).apply(i, (id, owner, name, profile, dim, pos, rot, died, lock, items, xp, placed) ->
            new GraveRecord(id, owner, name, profile.orElse(null), dim, pos, rot, died, lock, new ArrayList<>(items), xp, placed)));

    public final UUID id;
    public final UUID owner;
    public final String ownerName;
    public final ResolvableProfile profile;
    public final ResourceKey<Level> dimension;
    public BlockPos pos;
    public int rotation;
    public final long diedAt;
    public long lockedUntil;
    public final List<SavedStack> items;
    public int xp;
    public boolean placed;

    public GraveRecord(UUID id, UUID owner, String ownerName, ResolvableProfile profile, ResourceKey<Level> dimension,
                       BlockPos pos, int rotation, long diedAt, long lockedUntil, List<SavedStack> items, int xp, boolean placed) {
        this.id = id;
        this.owner = owner;
        this.ownerName = ownerName;
        this.profile = profile;
        this.dimension = dimension;
        this.pos = pos;
        this.rotation = rotation;
        this.diedAt = diedAt;
        this.lockedUntil = lockedUntil;
        this.items = items;
        this.xp = xp;
        this.placed = placed;
    }

    private static boolean savable(ResolvableProfile profile) {
        return ResolvableProfile.CODEC.encodeStart(com.mojang.serialization.JsonOps.INSTANCE, profile).isSuccess();
    }

    public boolean isEmpty() {
        return items.isEmpty() && xp <= 0;
    }

    public int itemCount() {
        int n = 0;
        for (SavedStack s : items) n += s.stack().getCount();
        return n;
    }

    /** Copies of the stacks, for showing. */
    public List<ItemStack> stacks() {
        List<ItemStack> out = new ArrayList<>(items.size());
        for (SavedStack s : items) out.add(s.stack().copy());
        return out;
    }
}
