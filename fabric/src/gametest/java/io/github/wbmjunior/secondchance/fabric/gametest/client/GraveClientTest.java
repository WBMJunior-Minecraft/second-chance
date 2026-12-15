package io.github.wbmjunior.secondchance.fabric.gametest.client;

import io.github.wbmjunior.secondchance.SecondChance;
import io.github.wbmjunior.secondchance.grave.GraveBlockEntity;
import io.github.wbmjunior.secondchance.grave.GraveRecord;
import io.github.wbmjunior.secondchance.grave.GraveService;
import io.github.wbmjunior.secondchance.grave.GraveStore;
import io.github.wbmjunior.secondchance.menu.GraveMenu;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.fabricmc.fabric.api.client.gametest.v1.world.TestWorldSave;
import net.minecraft.client.gui.screens.inventory.ContainerScreen;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.item.Items;

import java.util.List;

/**
 * The whole loop in a real client: die with gear, see the head and the locator skull, restart the world,
 * open the preview, take everything back. The head carries a "Grave of <name>" label. Screenshots land in fabric/build/run/clientGameTest/screenshots.
 */
public class GraveClientTest implements FabricClientGameTest {
    @Override
    public void runTest(ClientGameTestContext context) {
        TestWorldSave save;
        BlockPos gravePos;
        try (TestSingleplayerContext world = context.worldBuilder().create()) {
            save = world.getWorldSave();
            context.waitTicks(40);
            var server = world.getServer();
            server.runCommand("gamemode survival @a");
            server.runCommand("tp @a 0.5 -60 0.5 0 0");
            server.runCommand("give @a diamond_sword");
            server.runCommand("give @a cooked_beef 32");
            server.runCommand("give @a oak_log 64");
            server.runCommand("item replace entity @a armor.head with iron_helmet");
            server.runCommand("item replace entity @a armor.chest with iron_chestplate");
            server.runCommand("item replace entity @a weapon.offhand with shield");
            context.waitTicks(30);
            server.runCommand("kill @a");
            context.waitTicks(20);
            context.takeScreenshot("second-chance-death-screen");
            context.runOnClient(client -> client.player.respawn());
            context.waitTicks(40);
            context.setScreen(() -> null);
            gravePos = server.computeOnServer(s -> {
                List<GraveRecord> all = GraveStore.of(s).all();
                if (all.size() != 1) throw new AssertionError("expected one grave, found " + all.size());
                GraveRecord r = all.getFirst();
                if (!r.placed || !s.overworld().getBlockState(r.pos).is(SecondChance.GRAVE)) throw new AssertionError("no grave block");
                if (r.itemCount() != 1 + 32 + 64 + 3) throw new AssertionError("grave holds " + r.itemCount() + " items");
                return r.pos;
            });
            // Walk away and look back at the grave: the head should show, and the skull on the locator bar.
            server.runCommand("tp @a " + (gravePos.getX() + 0.5) + " -60 " + (gravePos.getZ() + 4.5) + " 180 25");
            context.waitTicks(60);
            BlockPos seen = gravePos;
            String label = context.computeOnClient(client -> client.level.getBlockEntity(seen) instanceof GraveBlockEntity be && be.label() != null
                    ? be.label().getString() : null);
            if (!("Grave of " + context.computeOnClient(client -> client.player.getGameProfile().name())).equals(label))
                throw new AssertionError("the client shows the label " + label);
            context.takeScreenshot("second-chance-head-and-skull");
            server.runCommand("tp @a " + (gravePos.getX() + 20.5) + " -60 " + (gravePos.getZ() + 0.5) + " 120 0");
            context.waitTicks(40);
            context.takeScreenshot("second-chance-skull-to-the-side");
        }

        // Graves must survive a restart: block, items and lock all come back.
        try (TestSingleplayerContext world = save.open()) {
            context.waitTicks(40);
            var server = world.getServer();
            server.runCommand("tp @a " + (gravePos.getX() + 1.5) + " -60 " + (gravePos.getZ() + 0.5) + " 90 30");
            context.waitTicks(20);
            BlockPos at = gravePos;
            server.runOnServer(s -> {
                ServerPlayer p = s.getPlayerList().getPlayers().getFirst();
                if (GraveStore.of(s).all().size() != 1) throw new AssertionError("grave lost on restart");
                if (!s.overworld().getBlockState(at).is(SecondChance.GRAVE)) throw new AssertionError("grave block lost on restart");
                GraveService.open(p, at);
            });
            context.waitForScreen(ContainerScreen.class);
            context.waitTicks(10);
            context.takeScreenshot("second-chance-preview");
            server.runOnServer(s -> {
                ServerPlayer p = s.getPlayerList().getPlayers().getFirst();
                if (!(p.containerMenu instanceof GraveMenu menu)) throw new AssertionError("preview not open on the server");
                menu.clicked(GraveMenu.CLAIM, 0, ContainerInput.PICKUP, p);
                if (!GraveStore.of(s).all().isEmpty()) throw new AssertionError("grave still there after claiming");
                if (!p.getInventory().getItem(net.minecraft.world.entity.player.Inventory.SLOT_OFFHAND).is(Items.SHIELD)) throw new AssertionError("shield not back in the offhand");
                if (p.getInventory().countItem(Items.OAK_LOG) != 64) throw new AssertionError("logs missing");
            });
            context.waitTicks(20);
            context.setScreen(() -> null);
            context.waitTicks(10);
            context.takeScreenshot("second-chance-after-claim");
        }
    }
}
