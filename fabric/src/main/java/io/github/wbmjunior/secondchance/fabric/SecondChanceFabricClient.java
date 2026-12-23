package io.github.wbmjunior.secondchance.fabric;

import io.github.wbmjunior.secondchance.SecondChance;
import io.github.wbmjunior.secondchance.client.GraveRenderer;
import io.github.wbmjunior.secondchance.client.MarkerBar;
import io.github.wbmjunior.secondchance.net.MarkerPayload;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderers;

/** Fabric client entry point: draws graves as their owner's head, and the skull that points to the newest one. */
public final class SecondChanceFabricClient implements ClientModInitializer {
    @Override
    public void onInitializeClient() {
        BlockEntityRenderers.register(SecondChance.GRAVE_ENTITY, GraveRenderer::new);
        // INIT runs before the server's first markers can arrive; JOIN could run after them.
        ClientPlayConnectionEvents.INIT.register((handler, client) -> client.execute(MarkerBar::reset));
        ClientPlayNetworking.registerGlobalReceiver(MarkerPayload.TYPE, (payload, context) -> MarkerBar.receive(payload));
    }
}
