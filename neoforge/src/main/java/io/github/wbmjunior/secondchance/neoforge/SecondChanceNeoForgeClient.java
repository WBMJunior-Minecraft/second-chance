package io.github.wbmjunior.secondchance.neoforge;

import io.github.wbmjunior.secondchance.SecondChance;
import io.github.wbmjunior.secondchance.client.GraveRenderer;
import io.github.wbmjunior.secondchance.client.MarkerBar;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import net.neoforged.neoforge.common.NeoForge;

/** NeoForge client entry point: draws graves as their owner's head, and the skull that points to the newest one. */
@Mod(value = SecondChance.MOD_ID, dist = Dist.CLIENT)
public final class SecondChanceNeoForgeClient {
    public SecondChanceNeoForgeClient(IEventBus modBus) {
        modBus.addListener(EntityRenderersEvent.RegisterRenderers.class,
                event -> event.registerBlockEntityRenderer(SecondChance.GRAVE_ENTITY, GraveRenderer::new));
        // Fired while the login packet is handled, so before the server's first markers arrive.
        NeoForge.EVENT_BUS.addListener(ClientPlayerNetworkEvent.LoggingIn.class, event -> MarkerBar.reset());
    }
}
