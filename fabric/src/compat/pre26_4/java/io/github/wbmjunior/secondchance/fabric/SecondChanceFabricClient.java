package io.github.wbmjunior.secondchance.fabric;

import io.github.wbmjunior.secondchance.SecondChance;
import io.github.wbmjunior.secondchance.client.GraveRenderer;
import io.github.wbmjunior.secondchance.grave.GraveBlockEntity;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.rendering.v1.BlockEntityRendererRegistry;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;

/** Fabric client entry point: draws graves as their owner's head. (Before 26.4 renderers are not a registry.) */
public final class SecondChanceFabricClient implements ClientModInitializer {
    @Override
    public void onInitializeClient() {
        BlockEntityRendererProvider<GraveBlockEntity, GraveRenderer.State> provider = GraveRenderer::new;
        BlockEntityRendererRegistry.register(SecondChance.GRAVE_ENTITY, provider);
    }
}
