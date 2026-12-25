package io.github.wbmjunior.secondchance.neoforge;

import io.github.wbmjunior.secondchance.gametest.SecondChanceGameTests;
import net.minecraft.gametest.framework.GameTestGenerator;
import net.minecraft.gametest.framework.TestFunction;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.RegisterGameTestsEvent;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;
import net.neoforged.neoforge.network.registration.NetworkRegistry;

import java.util.Collection;

/** Registers the shared Second Chance GameTests (SecondChanceGameTests) with NeoForge. */
public final class SecondChanceNeoForgeGameTests {
    private SecondChanceNeoForgeGameTests() {}

    static void register(IEventBus modBus) {
        modBus.addListener((RegisterGameTestsEvent e) -> {
            SecondChanceGameTests.mockConnectionSetup = NetworkRegistry::configureMockConnection;
            NeoForge.EVENT_BUS.addListener((LivingDeathEvent death) -> {
                if (death.getEntity() instanceof ServerPlayer player && SecondChanceGameTests.reviver.test(player)) death.setCanceled(true);
            });
            e.register(SecondChanceNeoForgeGameTests.class);
        });
    }

    @GameTestGenerator
    public static Collection<TestFunction> tests() {
        return SecondChanceGameTests.functions();
    }
}
