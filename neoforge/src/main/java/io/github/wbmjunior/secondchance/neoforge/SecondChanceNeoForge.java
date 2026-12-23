package io.github.wbmjunior.secondchance.neoforge;

import io.github.wbmjunior.secondchance.ModContent;
import io.github.wbmjunior.secondchance.SecondChance;
import io.github.wbmjunior.secondchance.SecondChanceEvents;
import io.github.wbmjunior.secondchance.capture.DeathCapture;
import io.github.wbmjunior.secondchance.client.MarkerBar;
import io.github.wbmjunior.secondchance.command.SecondChanceCommand;
import io.github.wbmjunior.secondchance.grave.GraveBlockEntity;
import io.github.wbmjunior.secondchance.net.MarkerPayload;
import io.github.wbmjunior.secondchance.waypoint.PrivateWaypoints;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModList;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.loading.FMLPaths;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.RegisterCommandsEvent;
import net.neoforged.neoforge.event.entity.living.LivingDropsEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.server.ServerStartedEvent;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import net.neoforged.neoforge.registries.RegisterEvent;

/** NeoForge entry point: registers the grave and forwards NeoForge events to the shared handlers. */
@Mod(SecondChance.MOD_ID)
public final class SecondChanceNeoForge {
    public SecondChanceNeoForge(IEventBus modBus) {
        SecondChance.init(FMLPaths.CONFIGDIR.get(), id -> ModList.get().isLoaded(id));

        modBus.addListener((RegisterEvent e) -> {
            e.register(Registries.BLOCK, ModContent.GRAVE_ID, ModContent::makeGrave);
            e.register(Registries.BLOCK_ENTITY_TYPE, ModContent.GRAVE_ID, () -> ModContent.graveEntity(BlockEntityType.Builder.of(GraveBlockEntity::new, SecondChance.GRAVE).build(null)));
        });
        SecondChanceNeoForgeGameTests.register(modBus);
        // The handler is only ever run on the client, so MarkerBar (client code) is never loaded on a server.
        modBus.addListener((RegisterPayloadHandlersEvent e) -> e.registrar("1")
                .playToClient(MarkerPayload.TYPE, MarkerPayload.CODEC, (payload, context) -> MarkerBar.receive(payload)));
        PrivateWaypoints.sender = PacketDistributor::sendToPlayer;

        NeoForge.EVENT_BUS.addListener((RegisterCommandsEvent e) -> SecondChanceCommand.register(e.getDispatcher()));
        NeoForge.EVENT_BUS.addListener((ServerStartedEvent e) -> SecondChanceEvents.serverStarted(e.getServer()));
        NeoForge.EVENT_BUS.addListener((PlayerEvent.PlayerLoggedInEvent e) -> SecondChanceEvents.playerJoined((ServerPlayer) e.getEntity()));
        NeoForge.EVENT_BUS.addListener((PlayerEvent.PlayerLoggedOutEvent e) -> SecondChanceEvents.playerLeft((ServerPlayer) e.getEntity()));
        NeoForge.EVENT_BUS.addListener((PlayerEvent.PlayerRespawnEvent e) -> SecondChanceEvents.playerRespawned((ServerPlayer) e.getEntity()));
        NeoForge.EVENT_BUS.addListener((PlayerEvent.PlayerChangedDimensionEvent e) -> SecondChanceEvents.playerChangedDimension((ServerPlayer) e.getEntity()));
        // Drops that other mods add through this event come to the grave too, before anyone else sees them.
        NeoForge.EVENT_BUS.addListener(EventPriority.HIGHEST, (LivingDropsEvent e) -> {
            if (e.getEntity() instanceof ServerPlayer player) DeathCapture.catchDrops(player, e.getDrops());
        });
    }
}
