package io.github.wbmjunior.secondchance.neoforge;

import io.github.wbmjunior.secondchance.SecondChance;
import io.github.wbmjunior.secondchance.client.GraveRenderer;
import io.github.wbmjunior.secondchance.grave.GraveBlockEntity;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;

/** NeoForge client entry point: draws graves as their owner's head. (Before 26.4 renderers are not a registry.) */
@Mod(value = SecondChance.MOD_ID, dist = Dist.CLIENT)
public final class SecondChanceNeoForgeClient {
    public SecondChanceNeoForgeClient(IEventBus modBus) {
        modBus.addListener(EntityRenderersEvent.RegisterRenderers.class, event -> {
            BlockEntityRendererProvider<GraveBlockEntity, GraveRenderer.State> provider = GraveRenderer::new;
            event.registerBlockEntityRenderer(SecondChance.GRAVE_ENTITY, provider);
        });
    }
}
