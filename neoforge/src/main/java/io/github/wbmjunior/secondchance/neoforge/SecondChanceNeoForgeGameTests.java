package io.github.wbmjunior.secondchance.neoforge;

import io.github.wbmjunior.secondchance.SecondChance;
import io.github.wbmjunior.secondchance.gametest.SecondChanceGameTests;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.FunctionGameTestInstance;
import net.minecraft.gametest.framework.TestData;
import net.minecraft.gametest.framework.TestEnvironmentDefinition;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.RegisterGameTestsEvent;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;
import net.neoforged.neoforge.registries.RegisterEvent;

/** Registers the shared Second Chance GameTests (SecondChanceGameTests) with NeoForge. */
final class SecondChanceNeoForgeGameTests {
    private static boolean asked;

    private SecondChanceNeoForgeGameTests() {}

    static void register(IEventBus modBus) {
        modBus.addListener((RegisterEvent e) -> e.register(Registries.TEST_FUNCTION, helper -> {
            SecondChanceGameTests.mockConnectionSetup = net.neoforged.neoforge.network.registration.NetworkRegistry::configureMockConnection;
            for (SecondChanceGameTests.Test test : SecondChanceGameTests.all()) helper.register(test.id(), test::run);
        }));
        modBus.addListener((RegisterGameTestsEvent e) -> {
            if (!asked) {
                asked = true;
                NeoForge.EVENT_BUS.addListener((LivingDeathEvent death) -> {
                    if (death.getEntity() instanceof ServerPlayer player && SecondChanceGameTests.reviver.test(player)) death.setCanceled(true);
                });
            }
            Holder<TestEnvironmentDefinition<?>> env = e.registerEnvironment(
                    Identifier.fromNamespaceAndPath(SecondChance.MOD_ID, "default"), new TestEnvironmentDefinition.AllOf());
            for (SecondChanceGameTests.Test test : SecondChanceGameTests.all()) {
                e.registerTest(test.id(), new FunctionGameTestInstance(
                        ResourceKey.create(Registries.TEST_FUNCTION, test.id()),
                        new TestData<>(env, SecondChanceGameTests.STRUCTURE, test.maxTicks(), 0, true)));
            }
        });
    }
}
