package io.github.wbmjunior.secondchance.grave;

import io.github.wbmjunior.secondchance.SecondChance;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderGetter;
import net.minecraft.core.UUIDUtil;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.component.ResolvableProfile;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import org.jspecify.annotations.Nullable;

import java.util.UUID;

/** Remembers which grave record this block belongs to, and whose head and name to draw. */
public class GraveBlockEntity extends BlockEntity {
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
    protected void saveAdditional(ValueOutput output) {
        super.saveAdditional(output);
        output.storeNullable("grave", UUIDUtil.CODEC, graveId);
        output.storeNullable("profile", ResolvableProfile.CODEC, owner);
    }

    @Override
    protected void loadAdditional(ValueInput input) {
        super.loadAdditional(input);
        graveId = input.read("grave", UUIDUtil.CODEC).orElse(null);
        owner = input.read("profile", ResolvableProfile.CODEC).orElse(null);
    }

    @Override
    public ClientboundBlockEntityDataPacket getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create(this);
    }

    @Override
    public CompoundTag getUpdateTag(HolderGetter.Provider registries) {
        return saveCustomOnly(registries);
    }

    @Override
    public void preRemoveSideEffects(BlockPos pos, BlockState state) {
        super.preRemoveSideEffects(pos, state);
        if (graveId != null && level instanceof ServerLevel serverLevel) GraveService.blockRemoved(serverLevel, graveId);
    }
}
