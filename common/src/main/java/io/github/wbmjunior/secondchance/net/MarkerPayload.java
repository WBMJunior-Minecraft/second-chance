package io.github.wbmjunior.secondchance.net;

import io.github.wbmjunior.secondchance.SecondChance;
import net.minecraft.core.BlockPos;
import net.minecraft.core.UUIDUtil;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

import java.util.Optional;
import java.util.UUID;

/**
 * Server to client: show the marker with this id at a block, or take it away when there is no block. 26.x has the
 * locator bar and its own waypoint packet for this; 1.21.1 has neither, so the mod brings both.
 */
public record MarkerPayload(UUID id, Optional<BlockPos> pos) implements CustomPacketPayload {
    public static final Type<MarkerPayload> TYPE = new Type<>(SecondChance.id("marker"));
    public static final StreamCodec<RegistryFriendlyByteBuf, MarkerPayload> CODEC = StreamCodec.composite(
            UUIDUtil.STREAM_CODEC, MarkerPayload::id,
            BlockPos.STREAM_CODEC.apply(ByteBufCodecs::optional), MarkerPayload::pos,
            MarkerPayload::new);

    @Override
    public Type<MarkerPayload> type() {
        return TYPE;
    }
}
