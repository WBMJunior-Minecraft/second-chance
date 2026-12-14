package io.github.wbmjunior.secondchance.neoforge;

import io.github.wbmjunior.secondchance.SecondChance;
import io.github.wbmjunior.secondchance.client.GraveRenderer;
import io.github.wbmjunior.secondchance.grave.GraveBlockEntity;
import net.minecraft.client.core.registries.ClientRegistries;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.blockentity.state.SkullBlockRenderState;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.registries.DeferredRegister;

/** NeoForge client entry point: draws graves as their owner's head. */
@Mod(value = SecondChance.MOD_ID, dist = Dist.CLIENT)
public final class SecondChanceNeoForgeClient {
    public SecondChanceNeoForgeClient(IEventBus modBus) {
        DeferredRegister<BlockEntityRendererProvider<?, ?>> renderers = DeferredRegister.create(ClientRegistries.BLOCK_ENTITY_RENDERER, SecondChance.MOD_ID);
        renderers.register("grave", () -> (BlockEntityRendererProvider<GraveBlockEntity, SkullBlockRenderState>) GraveRenderer::new);
        renderers.register(modBus);
    }
}
