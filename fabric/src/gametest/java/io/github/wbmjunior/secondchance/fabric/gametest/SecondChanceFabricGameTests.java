package io.github.wbmjunior.secondchance.fabric.gametest;

import io.github.wbmjunior.secondchance.gametest.SecondChanceGameTests;
import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.fabricmc.fabric.impl.networking.RegistrationPayload;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.gametest.framework.GameTestGenerator;
import net.minecraft.gametest.framework.TestFunction;
import net.minecraft.network.protocol.common.ServerboundCustomPayloadPacket;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;

import java.util.Collection;
import java.util.List;

/** Hands the shared tests in SecondChanceGameTests to Fabric's game test runner. */
public class SecondChanceFabricGameTests {
    static {
        ServerLivingEntityEvents.ALLOW_DEATH.register((entity, source, amount) ->
                !(entity instanceof ServerPlayer player && SecondChanceGameTests.reviver.test(player)));
        // Trinkets' library kicks a player whose game doesn't say it has that library too. The tests' players have no
        // game behind them, so this says it for them, as a real game with Trinkets does while joining.
        if (FabricLoader.getInstance().isModLoaded("cardinal-components-entity")) {
            ServerPlayConnectionEvents.INIT.register((handler, server) -> handler.handleCustomPayload(new ServerboundCustomPayloadPacket(
                    new RegistrationPayload(RegistrationPayload.REGISTER, List.of(ResourceLocation.fromNamespaceAndPath("cardinal-components", "entity_sync"))))));
        }
    }

    @GameTestGenerator
    public Collection<TestFunction> tests() {
        return SecondChanceGameTests.functions();
    }
}
