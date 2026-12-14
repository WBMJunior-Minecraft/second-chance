package io.github.wbmjunior.secondchance.fabric;

import io.github.wbmjunior.secondchance.ModContent;
import io.github.wbmjunior.secondchance.client.GraveRenderer;
import io.github.wbmjunior.secondchance.grave.GraveBlockEntity;
import net.fabricmc.api.ClientModInitializer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.blockentity.state.SkullBlockRenderState;
import net.minecraft.core.Registry;
import net.minecraft.client.core.registries.BuiltInClientRegistries;

/** Fabric client entry point: draws graves as their owner's head. */
public final class SecondChanceFabricClient implements ClientModInitializer {
    @Override
    public void onInitializeClient() {
        BlockEntityRendererProvider<GraveBlockEntity, SkullBlockRenderState> provider = GraveRenderer::new;
        Registry.register(BuiltInClientRegistries.BLOCK_ENTITY_RENDERER, ModContent.GRAVE_ID, provider);
    }
}
