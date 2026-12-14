package io.github.wbmjunior.secondchance.neoforge;

import io.github.wbmjunior.secondchance.ModContent;
import io.github.wbmjunior.secondchance.SecondChance;
import io.github.wbmjunior.secondchance.SecondChanceEvents;
import io.github.wbmjunior.secondchance.capture.DeathCapture;
import io.github.wbmjunior.secondchance.command.SecondChanceCommand;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.level.ServerPlayer;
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
import net.neoforged.neoforge.event.tick.ServerTickEvent;
import net.neoforged.neoforge.registries.RegisterEvent;

/** NeoForge entry point: registers the grave and forwards NeoForge events to the shared handlers. */
@Mod(SecondChance.MOD_ID)
public final class SecondChanceNeoForge {
    public SecondChanceNeoForge(IEventBus modBus) {
        SecondChance.init(FMLPaths.CONFIGDIR.get(), id -> ModList.get().isLoaded(id));

        modBus.addListener((RegisterEvent e) -> {
            e.register(Registries.BLOCK, ModContent.GRAVE_ID, ModContent::makeGrave);
            e.register(Registries.BLOCK_ENTITY_TYPE, ModContent.GRAVE_ID, ModContent::makeGraveEntity);
        });
        SecondChanceNeoForgeGameTests.register(modBus);

        NeoForge.EVENT_BUS.addListener((RegisterCommandsEvent e) -> SecondChanceCommand.register(e.getDispatcher()));
        NeoForge.EVENT_BUS.addListener((ServerStartedEvent e) -> SecondChanceEvents.serverStarted(e.getServer()));
        NeoForge.EVENT_BUS.addListener((ServerTickEvent.Post e) -> SecondChanceEvents.serverTick(e.getServer()));
        NeoForge.EVENT_BUS.addListener((PlayerEvent.PlayerLoggedInEvent e) -> SecondChanceEvents.playerJoined(e.getEntity()));
        NeoForge.EVENT_BUS.addListener((PlayerEvent.PlayerLoggedOutEvent e) -> SecondChanceEvents.playerLeft(e.getEntity()));
        NeoForge.EVENT_BUS.addListener((PlayerEvent.PlayerRespawnEvent e) -> SecondChanceEvents.playerRespawned(e.getEntity()));
        NeoForge.EVENT_BUS.addListener((PlayerEvent.PlayerChangedDimensionEvent e) -> SecondChanceEvents.playerChangedDimension(e.getEntity()));
        // Drops that other mods add through this event come to the grave too, before anyone else sees them.
        NeoForge.EVENT_BUS.addListener(EventPriority.HIGHEST, (LivingDropsEvent e) -> {
            if (e.getEntity() instanceof ServerPlayer player) DeathCapture.catchDrops(player, e.getDrops());
        });
    }
}
