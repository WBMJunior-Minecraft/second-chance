package io.github.wbmjunior.secondchance.grave;

import io.github.wbmjunior.secondchance.SecondChance;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.component.ResolvableProfile;
import io.github.wbmjunior.secondchance.compat.GraveBlockEntityBase;
import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.Nullable;

import java.util.UUID;

/** Remembers which grave record this block belongs to, and whose head and name to draw. */
public class GraveBlockEntity extends GraveBlockEntityBase {
    private @Nullable UUID graveId;
    private @Nullable ResolvableProfile owner;

    public GraveBlockEntity(BlockPos pos, BlockState state) {
        super(SecondChance.GRAVE_ENTITY, pos, state);
    }

    public void setGrave(UUID graveId, @Nullable ResolvableProfile owner) {
        this.graveId = graveId;
        this.owner = owner;
        setChanged();
    }

    public @Nullable UUID graveId() {
        return graveId;
    }

    public @Nullable ResolvableProfile owner() {
        return owner;
    }

    /** The floating text above the head: "Grave of <name>", or null when the owner's name is unknown. */
    public @Nullable Component label() {
        if (owner == null) return null;
        return owner.name().map(name -> (Component) Component.translatable("second_chance.title", name)).orElse(null);
    }

    @Override
    protected void saveAdditional(CompoundTag output, HolderLookup.Provider registries) {
        super.saveAdditional(output, registries);
        if (graveId != null) output.putUUID("grave", graveId);
        // An unusual name (longer than vanilla allows, on some offline servers) can't be saved; the grave itself still can.
        if (owner != null) ResolvableProfile.CODEC.encodeStart(NbtOps.INSTANCE, owner).result().ifPresent(tag -> output.put("profile", tag));
    }

    @Override
    protected void loadAdditional(CompoundTag input, HolderLookup.Provider registries) {
        super.loadAdditional(input, registries);
        graveId = input.hasUUID("grave") ? input.getUUID("grave") : null;
        owner = input.contains("profile") ? ResolvableProfile.CODEC.parse(NbtOps.INSTANCE, input.get("profile")).result().orElse(null) : null;
    }

    @Override
    public ClientboundBlockEntityDataPacket getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create(this);
    }

    /** The block at this position is being replaced or broken. */
    public void blockRemoved() {
        if (graveId != null && level instanceof ServerLevel serverLevel) GraveService.blockRemoved(serverLevel, graveId);
    }
}
