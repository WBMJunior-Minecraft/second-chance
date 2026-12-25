package io.github.wbmjunior.secondchance.grave;

import com.mojang.serialization.DynamicOps;
import io.github.wbmjunior.secondchance.SecondChance;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.NbtIo;
import net.minecraft.nbt.NbtOps;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.nbt.Tag;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.datafix.DataFixTypes;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.level.storage.LevelResource;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * All graves of a world, saved in data/second_chance_graves.dat. Every grave is written and read by itself, so one
 * that can't be (an item from a mod that was removed, say) never takes the others with it.
 */
public final class GraveStore extends SavedData {
    private static final String FILE = "second_chance_graves";
    private static final String GRAVES = "graves";
    public static final SavedData.Factory<GraveStore> TYPE = new SavedData.Factory<>(
            GraveStore::new, GraveStore::load, DataFixTypes.SAVED_DATA_COMMAND_STORAGE);

    private final Map<UUID, GraveRecord> graves = new LinkedHashMap<>();
    /** Saved graves this game could not read. They are kept as they are and written back, never thrown away. */
    private final List<Tag> unreadable = new ArrayList<>();
    /** Every grave as the file has it now (or had it, for what changed since). */
    private final Map<UUID, Tag> onDisk = new LinkedHashMap<>();
    /** Graves whose items moved from or to a player since the last save, by player. */
    private final Map<UUID, Set<UUID>> moved = new HashMap<>();

    public GraveStore() {}

    public static GraveStore of(MinecraftServer server) {
        return server.overworld().getDataStorage().computeIfAbsent(TYPE, FILE);
    }

    public static GraveStore load(CompoundTag tag, HolderLookup.Provider registries) {
        DynamicOps<Tag> ops = registries.createSerializationContext(NbtOps.INSTANCE);
        GraveStore store = new GraveStore();
        for (Tag saved : tag.getList(GRAVES, Tag.TAG_COMPOUND)) {
            GraveRecord r = GraveRecord.CODEC.parse(ops, saved).result().orElseGet(() -> readWhatWeCan((CompoundTag) saved, ops));
            if (r != null) {
                store.graves.put(r.id, r);
                store.onDisk.put(r.id, saved);
            } else {
                store.unreadable.add(saved);
                SecondChance.LOG.error("A saved grave could not be read and is kept unread in the file: {}", saved);
            }
        }
        return store;
    }

    /** Reads a grave without the items that no longer exist (their mod was removed), as vanilla does for chests. */
    private static GraveRecord readWhatWeCan(CompoundTag saved, DynamicOps<Tag> ops) {
        ListTag good = new ListTag();
        for (Tag item : saved.getList("items", Tag.TAG_COMPOUND)) {
            if (SavedStack.CODEC.parse(ops, item).result().isPresent()) good.add(item);
            else SecondChance.LOG.warn("Leaving out an item that no longer exists from a saved grave: {}", item);
        }
        CompoundTag copy = saved.copy();
        copy.put("items", good);
        return GraveRecord.CODEC.parse(ops, copy).result().orElse(null);
    }

    @Override
    public CompoundTag save(CompoundTag tag, HolderLookup.Provider registries) {
        DynamicOps<Tag> ops = registries.createSerializationContext(NbtOps.INSTANCE);
        onDisk.clear();
        for (GraveRecord r : graves.values()) encode(r, ops);
        moved.clear();
        tag.put(GRAVES, list());
        return tag;
    }

    private void encode(GraveRecord r, DynamicOps<Tag> ops) {
        GraveRecord.CODEC.encodeStart(ops, r)
                .resultOrPartial(problem -> SecondChance.LOG.error("Part of the grave of {} could not be saved: {}", r.ownerName, problem))
                .ifPresent(tag -> onDisk.put(r.id, tag));
    }

    private ListTag list() {
        ListTag list = new ListTag();
        list.addAll(onDisk.values());
        list.addAll(unreadable);
        return list;
    }

    /**
     * Called whenever the game writes a player's own file. It does that the moment they leave, minutes before the next
     * save of the world, and a server that goes down hard in between would come back without their grave but with their
     * empty inventory (or with both, after a claim). So the graves this player filled or emptied go to the file now.
     * The other changed graves wait: their players still go back to their last save too.
     */
    public static void playerSaved(ServerPlayer player) {
        MinecraftServer server = player.server;
        GraveStore store = server.overworld().getDataStorage().get(TYPE, FILE);
        Set<UUID> ids = store == null ? null : store.moved.remove(player.getUUID());
        if (ids == null) return;
        DynamicOps<Tag> ops = server.registryAccess().createSerializationContext(NbtOps.INSTANCE);
        for (UUID id : ids) {
            GraveRecord r = store.graves.get(id);
            if (r == null) store.onDisk.remove(id);
            else store.encode(r, ops);
        }
        CompoundTag tag = new CompoundTag();
        tag.put(GRAVES, store.list());
        store.write(server.getWorldPath(LevelResource.ROOT).resolve("data").resolve(FILE + ".dat"), tag);
    }

    /** Like vanilla's, but through a temporary file: a crash in the middle of saving leaves the old file, not half a new one. */
    @Override
    public void save(File file, HolderLookup.Provider registries) {
        if (!isDirty()) return;
        // If it fails it stays marked for saving, so the next save tries again.
        if (write(file.toPath(), save(new CompoundTag(), registries))) setDirty(false);
    }

    private boolean write(Path target, CompoundTag data) {
        CompoundTag tag = new CompoundTag();
        tag.put("data", data);
        NbtUtils.addCurrentDataVersion(tag);
        Path temp = target.resolveSibling(target.getFileName() + ".tmp");
        try {
            Files.createDirectories(target.getParent());
            NbtIo.writeCompressed(tag, temp);
            try {
                Files.move(temp, target, StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING);
            } catch (java.nio.file.AtomicMoveNotSupportedException e) {
                Files.move(temp, target, StandardCopyOption.REPLACE_EXISTING);
            }
            return true;
        } catch (IOException e) {
            SecondChance.LOG.error("Could not save the graves", e);
            return false;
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
