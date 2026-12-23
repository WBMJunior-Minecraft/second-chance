package io.github.wbmjunior.secondchance.clienttest;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;

/** Runs GraveClientTest on Fabric: ./gradlew :fabric:runClientTest (needs a display; see scripts/run-client-xvfb.sh). */
public final class FabricClientTest implements ClientModInitializer {
    @Override
    public void onInitializeClient() {
        if (!GraveClientTest.wanted()) return;
        GraveClientTest test = new GraveClientTest();
        ClientTickEvents.END_CLIENT_TICK.register(test::tick);
    }
}
