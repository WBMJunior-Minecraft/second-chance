package io.github.wbmjunior.secondchance.clienttest;

import net.minecraft.client.Minecraft;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.common.NeoForge;

/** Runs GraveClientTest on NeoForge: ./gradlew :neoforge:runClientTest (needs a display; see scripts/run-client-xvfb.sh). */
@Mod(value = "second_chance_clienttest", dist = Dist.CLIENT)
public final class NeoForgeClientTest {
    public NeoForgeClientTest() {
        if (!GraveClientTest.wanted()) return;
        GraveClientTest test = new GraveClientTest();
        NeoForge.EVENT_BUS.addListener((ClientTickEvent.Post e) -> test.tick(Minecraft.getInstance()));
    }
}
