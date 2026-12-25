package io.github.wbmjunior.secondchance.grave;

import com.mojang.datafixers.util.Pair;
import com.mojang.serialization.Codec;
import com.mojang.serialization.DataResult;
import com.mojang.serialization.Dynamic;
import com.mojang.serialization.DynamicOps;
import io.github.wbmjunior.secondchance.SecondChance;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.datafix.DataFixTypes;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.level.saveddata.SavedDataType;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Stream;

/**
 * All graves of a world, saved in the world's data folder. Every grave is written and read by itself, so one that
 * can't be (an item from a mod that was removed, say) never takes the others, or the game's whole save, with it.
 */
public final class GraveStore extends SavedData {
    private static final Codec<GraveStore> CODEC = new Codec<>() {
        @Override
        public <T> DataResult<Pair<GraveStore, T>> decode(DynamicOps<T> ops, T input) {
            return ops.getStream(input).map(saved -> Pair.of(GraveStore.read(ops, saved), ops.empty()));
        }

        @Override
        public <T> DataResult<T> encode(GraveStore store, DynamicOps<T> ops, T prefix) {
            return DataResult.success(ops.createList(store.write(ops)));
        }
    };
    public static final SavedDataType<GraveStore> TYPE = new SavedDataType<>(
            SecondChance.id("graves"), GraveStore::new, CODEC, DataFixTypes.SAVED_DATA_COMMAND_STORAGE);

    private final Map<UUID, GraveRecord> graves = new LinkedHashMap<>();
    /** Saved graves this game could not read. They are kept as they are and written back, never thrown away. */
    private final List<Object> unreadable = new ArrayList<>();
    /** Every grave as the file has it now (or had it, for what changed since). In the form the game saves in, which is always the same one. */
    private final Map<UUID, Object> onDisk = new LinkedHashMap<>();
    /** Graves whose items moved from or to a player since the last save, by player. */
    private final Map<UUID, Set<UUID>> moved = new HashMap<>();
    /** The graves to bring up to date in the file, or null for all of them. */
    private Set<UUID> writing;

    public GraveStore() {}

    public static GraveStore of(MinecraftServer server) {
        return server.getDataStorage().computeIfAbsent(TYPE);
    }

    private static <T> GraveStore read(DynamicOps<T> ops, Stream<T> list) {
        GraveStore store = new GraveStore();
        list.forEach(saved -> {
            GraveRecord r = GraveRecord.CODEC.parse(ops, saved).result().orElseGet(() -> readWhatWeCan(ops, saved));
            if (r != null) {
                store.graves.put(r.id, r);
                store.onDisk.put(r.id, saved);
            } else {
                store.unreadable.add(saved);
                SecondChance.LOG.error("A saved grave could not be read and is kept unread in the file: {}", saved);
            }
        });
        return store;
    }

    /** Reads a grave without the items that no longer exist (their mod was removed), as vanilla does for chests. */
    private static <T> GraveRecord readWhatWeCan(DynamicOps<T> ops, T saved) {
        Dynamic<T> grave = new Dynamic<>(ops, saved);
        Stream<Dynamic<T>> good = grave.get("items").asStream().filter(item -> {
            if (SavedStack.CODEC.parse(item).result().isPresent()) return true;
            SecondChance.LOG.warn("Leaving out an item that no longer exists from a saved grave: {}", item.getValue());
            return false;
        });
        return GraveRecord.CODEC.parse(grave.set("items", grave.createList(good))).result().orElse(null);
    }

    @SuppressWarnings("unchecked") // One game always saves in the same form.
    private <T> Stream<T> write(DynamicOps<T> ops) {
        if (writing == null) {
            onDisk.clear();
            for (GraveRecord r : graves.values()) encode(r, ops);
            moved.clear();
        } else {
            for (UUID id : writing) {
                GraveRecord r = graves.get(id);
                if (r == null) onDisk.remove(id);
                else encode(r, ops);
            }
        }
        return (Stream<T>) Stream.concat(List.copyOf(onDisk.values()).stream(), List.copyOf(unreadable).stream());
    }

    private <T> void encode(GraveRecord r, DynamicOps<T> ops) {
        GraveRecord.CODEC.encodeStart(ops, r)
                .resultOrPartial(problem -> SecondChance.LOG.error("Part of the grave of {} could not be saved: {}", r.ownerName, problem))
                .ifPresent(saved -> onDisk.put(r.id, saved));
    }

    /**
     * Called whenever the game writes a player's own file. It does that the moment they leave, minutes before the next
     * save of the world, and a server that goes down hard in between would come back without their grave but with their
     * empty inventory (or with both, after a claim). So the graves this player filled or emptied go to the file now.
     * The other changed graves wait: their players still go back to their last save too.
     */
    public static void playerSaved(ServerPlayer player) {
        MinecraftServer server = player.level().getServer();
        GraveStore store = server.getDataStorage().get(TYPE);
        Set<UUID> ids = store == null ? null : store.moved.remove(player.getUUID());
        if (ids == null) return;
        store.writing = ids;
        try {
            store.setDirty();
            server.getDataStorage().scheduleSave();
        } catch (IllegalStateException e) {
            SecondChance.LOG.error("Could not save the graves of {}", player.getScoreboardName(), e);
        } finally {
            store.writing = null;
            // The next full save still writes the rest.
            store.setDirty();
        }
    }

    public GraveRecord get(UUID id) {
        return graves.get(id);
    }

    public void add(GraveRecord r) {
        graves.put(r.id, r);
        moved.computeIfAbsent(r.owner, u -> new HashSet<>()).add(r.id);
        setDirty();
    }

    /** Items or experience of the grave are going to this player. */
    public void changedWith(GraveRecord r, ServerPlayer player) {
        moved.computeIfAbsent(player.getUUID(), u -> new HashSet<>()).add(r.id);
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
