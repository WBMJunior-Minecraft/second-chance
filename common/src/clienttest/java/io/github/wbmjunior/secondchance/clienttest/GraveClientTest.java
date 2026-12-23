package io.github.wbmjunior.secondchance.clienttest;

import io.github.wbmjunior.secondchance.SecondChance;
import io.github.wbmjunior.secondchance.client.MarkerBar;
import io.github.wbmjunior.secondchance.grave.GraveBlockEntity;
import io.github.wbmjunior.secondchance.grave.GraveRecord;
import io.github.wbmjunior.secondchance.grave.GraveService;
import io.github.wbmjunior.secondchance.grave.GraveStore;
import io.github.wbmjunior.secondchance.menu.GraveMenu;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.client.gui.screens.GenericMessageScreen;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.client.gui.screens.inventory.ContainerScreen;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Difficulty;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.ClickType;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.LevelSettings;
import net.minecraft.world.level.WorldDataConfiguration;
import net.minecraft.world.level.levelgen.WorldOptions;
import net.minecraft.world.level.levelgen.presets.WorldPresets;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.List;
import java.util.function.Function;

/**
 * The whole loop in a real client, for both loaders (neither has a client game test API on 1.21.1): die with gear, see
 * the head, its label and the skull above the hotbar, reopen the world, open the preview, take everything back. Runs
 * only with -Dsecond_chance.clienttest=true, one step per call of {@link #tick}, and quits the game when done.
 */
public final class GraveClientTest {
    private static final Logger LOG = LoggerFactory.getLogger("Second Chance client test");
    private static final int GIVE_UP_AFTER_MS = 5 * 60 * 1000;

    private final long started = System.currentTimeMillis();
    private final String world = "sc-clienttest-" + started;
    private int step;
    private int wait;
    private boolean done;
    private BlockPos grave;

    public static boolean wanted() {
        return Boolean.getBoolean("second_chance.clienttest");
    }

    /** Call at the end of every client tick. */
    public void tick(Minecraft mc) {
        if (done || wait-- > 0) return;
        try {
            if (System.currentTimeMillis() - started > GIVE_UP_AFTER_MS) throw new AssertionError("timed out");
            if (run(mc, step)) {
                LOG.info("SC CLIENTTEST step {} ok", step);
                step++;
            }
        } catch (Throwable t) {
            LOG.error("SC CLIENTTEST FAILED at step {}", step, t);
            done = true;
            mc.stop();
        }
    }

    /** Does one step. False: not ready yet, try again next tick. */
    private boolean run(Minecraft mc, int step) {
        switch (step) {
            case 0 -> {
                if (mc.getOverlay() != null || !(mc.screen instanceof TitleScreen)) return false;
                LevelSettings settings = new LevelSettings(world, GameType.SURVIVAL, false, Difficulty.PEACEFUL, true, new GameRules(), WorldDataConfiguration.DEFAULT);
                mc.createWorldOpenFlows().createFreshLevel(world, settings, new WorldOptions(1L, false, false),
                        r -> r.registryOrThrow(Registries.WORLD_PRESET).getHolderOrThrow(WorldPresets.FLAT).value().createWorldDimensions(), mc.screen);
            }
            case 1 -> {
                if (!inWorld(mc)) return false;
                commands(mc, "tp @a 0.5 -60 0.5 0 0", "give @a diamond_sword", "give @a cooked_beef 32", "give @a oak_log 64",
                        "item replace entity @a armor.head with iron_helmet", "item replace entity @a armor.chest with iron_chestplate",
                        "item replace entity @a weapon.offhand with shield");
                wait = 20;
            }
            case 2 -> {
                commands(mc, "kill @a");
                wait = 30;
            }
            case 3 -> {
                shot(mc, "1-death-screen");
                mc.player.respawn();
                wait = 40;
            }
            case 4 -> {
                if (!mc.player.isAlive()) return false;
                mc.setScreen(null);
                grave = server(mc, s -> {
                    List<GraveRecord> all = GraveStore.of(s).all();
                    check(all.size() == 1, "expected one grave, found " + all.size());
                    GraveRecord r = all.getFirst();
                    check(r.placed && s.overworld().getBlockState(r.pos).is(SecondChance.GRAVE), "no grave block");
                    check(r.itemCount() == 1 + 32 + 64 + 3, "the grave holds " + r.itemCount() + " items");
                    return r.pos;
                });
                // Walk away and look back: the head should show, and the skull above the hotbar.
                commands(mc, "tp @a " + (grave.getX() + 0.5) + " -60 " + (grave.getZ() + 4.5) + " 180 25");
                wait = 60;
            }
            case 5 -> {
                String label = mc.level.getBlockEntity(grave) instanceof GraveBlockEntity be && be.label() != null ? be.label().getString() : null;
                check(("Grave of " + mc.player.getGameProfile().getName()).equals(label), "the client shows the label " + label);
                check(List.copyOf(MarkerBar.shown().values()).equals(List.of(grave)), "the skull points to " + MarkerBar.shown() + ", not " + grave);
                shot(mc, "2-head-and-skull");
                commands(mc, "tp @a " + (grave.getX() + 20.5) + " -60 " + (grave.getZ() + 0.5) + " 120 0");
                wait = 40;
            }
            case 6 -> {
                shot(mc, "3-skull-to-the-side");
                mc.level.disconnect();
                mc.disconnect(new GenericMessageScreen(Component.literal("Saving")));
                check(mc.getSingleplayerServer() == null, "the world is still open");
                mc.setScreen(new TitleScreen());
                wait = 20;
            }
            // Graves must survive a restart: block, items and skull all come back.
            case 7 -> mc.createWorldOpenFlows().openWorld(world, () -> {});
            case 8 -> {
                if (!inWorld(mc)) return false;
                commands(mc, "tp @a " + (grave.getX() + 1.5) + " -60 " + (grave.getZ() + 0.5) + " 90 30");
                wait = 40;
            }
            case 9 -> {
                check(List.copyOf(MarkerBar.shown().values()).equals(List.of(grave)), "the skull did not come back after rejoining: " + MarkerBar.shown());
                server(mc, s -> {
                    check(GraveStore.of(s).all().size() == 1, "the grave was lost on restart");
                    check(s.overworld().getBlockState(grave).is(SecondChance.GRAVE), "the grave block was lost on restart");
                    GraveService.open(player(s), grave);
                    return null;
                });
                wait = 10;
            }
            case 10 -> {
                if (!(mc.screen instanceof ContainerScreen)) return false;
                shot(mc, "4-preview");
                mc.gameMode.handleInventoryMouseClick(mc.player.containerMenu.containerId, 0, 0, ClickType.QUICK_MOVE, mc.player);
                mc.gameMode.handleInventoryMouseClick(mc.player.containerMenu.containerId, 1, 0, ClickType.PICKUP, mc.player);
                wait = 10;
            }
            case 11 -> {
                server(mc, s -> {
                    check(player(s).getInventory().isEmpty() && player(s).containerMenu.getCarried().isEmpty(), "an item could be taken out of the preview");
                    check(GraveStore.of(s).all().getFirst().itemCount() == 100, "the preview changed the grave");
                    return null;
                });
                mc.gameMode.handleInventoryMouseClick(mc.player.containerMenu.containerId, GraveMenu.CLAIM, 0, ClickType.PICKUP, mc.player);
                wait = 20;
            }
            case 12 -> {
                server(mc, s -> {
                    Inventory inv = player(s).getInventory();
                    check(GraveStore.of(s).all().isEmpty(), "the grave is still there after claiming");
                    check(inv.getItem(Inventory.SLOT_OFFHAND).is(Items.SHIELD), "the shield is not back in the offhand");
                    check(inv.getArmor(3).is(Items.IRON_HELMET), "the helmet is not worn again");
                    check(inv.countItem(Items.OAK_LOG) == 64 && inv.countItem(Items.COOKED_BEEF) == 32, "logs or steak missing");
                    return null;
                });
                check(mc.screen == null, "the preview is still open");
                check(MarkerBar.shown().isEmpty(), "the skull still shows after claiming: " + MarkerBar.shown());
                check(mc.level.getBlockState(grave).isAir(), "the client still shows the grave");
                shot(mc, "5-after-claim");
                wait = 10;
            }
            default -> {
                LOG.info("SC CLIENTTEST PASSED");
                done = true;
                mc.stop();
            }
        }
        return true;
    }

    private static boolean inWorld(Minecraft mc) {
        if (mc.player == null || mc.level == null || mc.getSingleplayerServer() == null) return false;
        if (mc.screen != null) return false;
        return !mc.getSingleplayerServer().getPlayerList().getPlayers().isEmpty();
    }

    private static ServerPlayer player(MinecraftServer s) {
        return s.getPlayerList().getPlayers().getFirst();
    }

    private static void commands(Minecraft mc, String... commands) {
        server(mc, s -> {
            for (String c : commands) s.getCommands().performPrefixedCommand(s.createCommandSourceStack().withSuppressedOutput(), c);
            return null;
        });
    }

    private static <T> T server(Minecraft mc, Function<MinecraftServer, T> what) {
        MinecraftServer s = mc.getSingleplayerServer();
        return s.submit(() -> what.apply(s)).join();
    }

    private static void shot(Minecraft mc, String name) {
        Screenshot.grab(mc.gameDirectory, name + ".png", mc.getMainRenderTarget(), message -> {});
    }

    private static void check(boolean ok, String message) {
        if (!ok) throw new AssertionError(message);
    }
}
