package io.github.wbmjunior.secondchance.fabric.gametest;

import io.github.wbmjunior.secondchance.gametest.SecondChanceGameTests;
import net.minecraft.gametest.framework.GameTestGenerator;
import net.minecraft.gametest.framework.TestFunction;

import java.util.Collection;

/** Hands the shared tests in SecondChanceGameTests to Fabric's game test runner. */
public class SecondChanceFabricGameTests {
    @GameTestGenerator
    public Collection<TestFunction> tests() {
        return SecondChanceGameTests.functions();
    }
}
