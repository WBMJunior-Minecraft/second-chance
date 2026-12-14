package io.github.wbmjunior.secondchance.grave;

import com.mojang.serialization.Codec;
import io.github.wbmjunior.secondchance.SecondChance;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.util.datafix.DataFixTypes;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.level.saveddata.SavedDataType;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/** All graves of a world, saved in the world's data folder. */
public final class GraveStore extends SavedData {
    private static final Codec<GraveStore> CODEC = GraveRecord.CODEC.listOf().xmap(GraveStore::new, s -> List.copyOf(s.graves.values()));
    public static final SavedDataType<GraveStore> TYPE = new SavedDataType<>(
            SecondChance.id("graves"), GraveStore::new, CODEC, DataFixTypes.SAVED_DATA_COMMAND_STORAGE);

    private final Map<UUID, GraveRecord> graves = new LinkedHashMap<>();

    public GraveStore() {}

    private GraveStore(List<GraveRecord> list) {
        for (GraveRecord r : list) graves.put(r.id, r);
    }

    public static GraveStore of(MinecraftServer server) {
        return server.getDataStorage().computeIfAbsent(TYPE);
    }

    public GraveRecord get(UUID id) {
        return graves.get(id);
    }

    public void add(GraveRecord r) {
        graves.put(r.id, r);
        setDirty();
    }

    public void remove(UUID id) {
        if (graves.remove(id) != null) setDirty();
    }

    public void changed() {
        setDirty();
    }

    public List<GraveRecord> all() {
        return List.copyOf(graves.values());
    }

    /** The owner's graves, newest first. */
    public List<GraveRecord> ofOwner(UUID owner) {
        List<GraveRecord> out = new ArrayList<>();
        for (GraveRecord r : graves.values()) if (r.owner.equals(owner)) out.add(r);
        out.sort(Comparator.comparingLong((GraveRecord r) -> r.diedAt).reversed());
        return out;
    }

    public GraveRecord at(ResourceKey<Level> dimension, BlockPos pos) {
        for (GraveRecord r : graves.values()) if (r.placed && r.dimension.equals(dimension) && r.pos.equals(pos)) return r;
        return null;
    }
}
