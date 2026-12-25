package io.github.wbmjunior.secondchance.gametest;

import io.github.wbmjunior.secondchance.SecondChance;
import io.github.wbmjunior.secondchance.capture.DeathCapture;
import io.github.wbmjunior.secondchance.grave.GraveBlockEntity;
import io.github.wbmjunior.secondchance.grave.GravePlacer;
import io.github.wbmjunior.secondchance.grave.GraveRecord;
import io.github.wbmjunior.secondchance.grave.GraveService;
import io.github.wbmjunior.secondchance.grave.GraveStore;
import io.github.wbmjunior.secondchance.grave.SavedStack;
import io.github.wbmjunior.secondchance.menu.GraveMenu;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.NbtOps;
import net.minecraft.nbt.Tag;
import net.minecraft.resources.RegistryOps;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.gamerules.GameRules;
import net.minecraft.world.phys.AABB;
import net.minecraft.gametest.framework.GameTestHelper;

import java.util.List;

/** GameTests for dying, the grave block, claiming and the preview screen. */
final class GraveTests {
    private GraveTests() {}

    private static final BlockPos STAND = new BlockPos(4, 1, 4);

    /**
     * Mock players play in creative, like vanilla's. With Creative Discovery loaded (it only acts on creative
     * players) the whole suite runs in survival instead, so it checks that the two mods get along there.
     */
    private static net.minecraft.world.level.GameType defaultMode() {
        return SecondChance.isModLoaded("creativediscovery")
                ? net.minecraft.world.level.GameType.SURVIVAL : net.minecraft.world.level.GameType.CREATIVE;
    }

    /** A mock player standing in the middle of the test area. */
    private static ServerPlayer player(GameTestHelper h, BlockPos rel) {
        return player(h, rel, defaultMode());
    }

    private static ServerPlayer player(GameTestHelper h, BlockPos rel, net.minecraft.world.level.GameType mode) {
        return player(h, rel, mode, false);
    }

    /** With {@code failDuringDrops}, the player's drop step throws, the way another mod's bug inside the death would. */
    private static ServerPlayer player(GameTestHelper h, BlockPos rel, net.minecraft.world.level.GameType mode, boolean failDuringDrops) {
        return player(h, rel, mode, failDuringDrops, "test-mock-player");
    }

    private static ServerPlayer player(GameTestHelper h, BlockPos rel, net.minecraft.world.level.GameType mode, boolean failDuringDrops, String name) {
        return player(h, rel, mode, failDuringDrops, name, java.util.UUID.randomUUID());
    }

    private static ServerPlayer player(GameTestHelper h, BlockPos rel, net.minecraft.world.level.GameType mode, boolean failDuringDrops, String name, java.util.UUID id) {
        // Same as GameTestHelper.makeMockServerPlayerInLevel, but lets the loader set up the connection first:
        // mods like Curios send their own packets as a player joins, and NeoForge refuses them on a bare mock connection.
        net.minecraft.server.network.CommonListenerCookie cookie = net.minecraft.server.network.CommonListenerCookie.createInitial(
                new com.mojang.authlib.GameProfile(id, name), false);
        ServerPlayer p = new ServerPlayer(h.getLevel().getServer(), h.getLevel(), cookie.gameProfile(), cookie.clientInformation()) {
            @Override
            public net.minecraft.world.level.GameType gameMode() {
                return mode;
            }

            @Override
            public boolean isCreative() {
                return mode == net.minecraft.world.level.GameType.CREATIVE;
            }

            @Override
            public boolean isSpectator() {
                return mode == net.minecraft.world.level.GameType.SPECTATOR;
            }

            @Override
            protected void dropAllDeathLoot(ServerLevel level, net.minecraft.world.damagesource.DamageSource source) {
                if (failDuringDrops) throw new IllegalStateException("test: another mod failed during the death");
                super.dropAllDeathLoot(level, source);
            }
        };
        net.minecraft.network.Connection connection = new net.minecraft.network.Connection(net.minecraft.network.protocol.PacketFlow.SERVERBOUND);
        new io.netty.channel.embedded.EmbeddedChannel(connection);
        SecondChanceGameTests.mockConnectionSetup.accept(connection);
        h.getLevel().getServer().getPlayerList().placeNewPlayer(connection, p, cookie);
        BlockPos at = h.absolutePos(rel);
        p.snapTo(at.getX() + 0.5, at.getY(), at.getZ() + 0.5);
        // A mock player never sends "loaded", and players are invulnerable until they do.
        p.connection.handleAcceptPlayerLoad(new net.minecraft.network.protocol.game.ServerboundPlayerLoadedPacket());
        return p;
    }

    private static void cleanUp(GameTestHelper h, List<ServerPlayer> players) {
        GraveStore store = GraveStore.of(h.getLevel().getServer());
        for (ServerPlayer p : players) {
            for (GraveRecord r : store.ofOwner(p.getUUID())) {
                store.remove(r.id);
                if (r.placed && h.getLevel().getBlockState(r.pos).is(SecondChance.GRAVE)) {
                    r.placed = false;
                    h.getLevel().removeBlock(r.pos, false);
                }
            }
            h.getLevel().getServer().getPlayerList().remove(p);
        }
    }

    private static List<ItemEntity> looseItems(GameTestHelper h) {
        BlockPos min = h.absolutePos(BlockPos.ZERO);
        return h.getLevel().getEntitiesOfClass(ItemEntity.class, new AABB(min).inflate(16));
    }

    private static void check(GameTestHelper h, boolean ok, String message) {
        if (!ok) throw h.assertionException(net.minecraft.network.chat.Component.literal(message));
    }

    private static GraveRecord onlyGrave(GameTestHelper h, ServerPlayer p) {
        List<GraveRecord> graves = GraveStore.of(h.getLevel().getServer()).ofOwner(p.getUUID());
        check(h, graves.size() == 1, "expected one grave, found " + graves.size());
        return graves.getFirst();
    }

    static void deathMakesGrave(GameTestHelper h) {
        ServerPlayer p = player(h, STAND);
        Inventory inv = p.getInventory();
        inv.setItem(3, new ItemStack(Items.DIAMOND, 5));
        inv.setItem(20, new ItemStack(Items.STONE, 64));
        inv.setItem(Inventory.INVENTORY_SIZE + 3, new ItemStack(Items.IRON_HELMET));
        inv.setItem(Inventory.SLOT_OFFHAND, new ItemStack(Items.SHIELD));
        h.kill(p);
        GraveRecord r = onlyGrave(h, p);
        check(h, r.items.size() == 4, "grave holds " + r.items.size() + " stacks, expected 4");
        check(h, r.placed, "grave block was not placed");
        check(h, r.pos.equals(h.absolutePos(STAND)), "grave is at " + r.pos + ", not where the player stood (" + h.absolutePos(STAND) + ")");
        check(h, h.getLevel().getBlockState(r.pos).is(SecondChance.GRAVE), "no grave block at " + r.pos);
        check(h, h.getLevel().getBlockEntity(r.pos) instanceof GraveBlockEntity be && r.id.equals(be.graveId()), "block does not point at the grave");
        check(h, looseItems(h).isEmpty(), "items were dropped on the ground");
        check(h, p.getInventory().isEmpty(), "inventory still holds items");
        cleanUp(h, List.of(p));
        h.succeed();
    }

    static void keepInventoryMakesNoGrave(GameTestHelper h) {
        ServerLevel level = h.getLevel();
        boolean before = level.getGameRules().get(GameRules.KEEP_INVENTORY);
        level.getGameRules().set(GameRules.KEEP_INVENTORY, true, level.getServer());
        try {
            ServerPlayer p = player(h, STAND);
            p.getInventory().setItem(0, new ItemStack(Items.DIAMOND));
            h.kill(p);
            check(h, GraveStore.of(level.getServer()).ofOwner(p.getUUID()).isEmpty(), "a grave was made with keepInventory on");
            check(h, p.getInventory().getItem(0).is(Items.DIAMOND), "the item left the inventory");
            cleanUp(h, List.of(p));
        } finally {
            level.getGameRules().set(GameRules.KEEP_INVENTORY, before, level.getServer());
        }
        h.succeed();
    }

    static void vanishingItemsVanish(GameTestHelper h) {
        ServerPlayer p = player(h, STAND);
        ItemStack cursed = new ItemStack(Items.GOLDEN_SWORD);
        cursed.enchant(h.getLevel().registryAccess().lookupOrThrow(Registries.ENCHANTMENT).getOrThrow(Enchantments.VANISHING_CURSE), 1);
        p.getInventory().setItem(0, cursed);
        p.getInventory().setItem(1, new ItemStack(Items.APPLE));
        h.kill(p);
        GraveRecord r = onlyGrave(h, p);
        check(h, r.items.size() == 1 && r.items.getFirst().stack().is(Items.APPLE), "the cursed sword reached the grave");
        cleanUp(h, List.of(p));
        h.succeed();
    }

    static void carriedItemGoesToGrave(GameTestHelper h) {
        ServerPlayer p = player(h, STAND);
        p.containerMenu.setCarried(new ItemStack(Items.EMERALD, 3));
        h.kill(p);
        GraveRecord r = onlyGrave(h, p);
        check(h, r.items.stream().anyMatch(s -> s.stack().is(Items.EMERALD) && s.stack().getCount() == 3), "the carried item was not saved");
        check(h, looseItems(h).isEmpty(), "the carried item was dropped");
        cleanUp(h, List.of(p));
        h.succeed();
    }

    /** A survival death: armor, hotbar, offhand and the item on the cursor all go into the grave and come back. */
    static void survivalDeathMakesGrave(GameTestHelper h) {
        ServerPlayer p = player(h, STAND, net.minecraft.world.level.GameType.SURVIVAL);
        check(h, !p.isCreative(), "the test player is not in survival");
        Inventory inv = p.getInventory();
        inv.setItem(0, new ItemStack(Items.IRON_SWORD));
        inv.setItem(12, new ItemStack(Items.COBBLESTONE, 40));
        inv.setItem(Inventory.INVENTORY_SIZE + 1, new ItemStack(Items.IRON_LEGGINGS));
        inv.setItem(Inventory.SLOT_OFFHAND, new ItemStack(Items.BREAD, 7));
        p.containerMenu.setCarried(new ItemStack(Items.EMERALD, 3));
        h.kill(p);
        GraveRecord r = onlyGrave(h, p);
        check(h, r.items.size() == 5, "grave holds " + r.items.size() + " stacks, expected 5: " + r.items);
        check(h, r.placed && h.getLevel().getBlockState(r.pos).is(SecondChance.GRAVE), "no grave block was placed");
        check(h, looseItems(h).isEmpty(), "items were dropped on the ground: " + looseItems(h));
        ServerPlayer back = h.getLevel().getServer().getPlayerList().respawn(p, false, net.minecraft.world.entity.Entity.RemovalReason.KILLED);
        GraveService.claim(back, r);
        Inventory after = back.getInventory();
        check(h, after.getItem(0).is(Items.IRON_SWORD), "the sword did not come back to its slot");
        check(h, after.getItem(12).is(Items.COBBLESTONE) && after.getItem(12).getCount() == 40, "the cobblestone did not come back");
        check(h, after.getItem(Inventory.INVENTORY_SIZE + 1).is(Items.IRON_LEGGINGS), "the leggings did not come back");
        check(h, after.getItem(Inventory.SLOT_OFFHAND).is(Items.BREAD), "the bread did not come back");
        check(h, after.countItem(Items.EMERALD) == 3, "the carried emeralds did not come back");
        cleanUp(h, List.of(back));
        h.succeed();
    }

    static void claimPutsItemsBack(GameTestHelper h) {
        ServerPlayer p = player(h, STAND);
        Inventory inv = p.getInventory();
        inv.setItem(7, new ItemStack(Items.DIAMOND, 2));
        inv.setItem(Inventory.INVENTORY_SIZE + 2, new ItemStack(Items.IRON_CHESTPLATE));
        inv.setItem(Inventory.SLOT_OFFHAND, new ItemStack(Items.TORCH, 10));
        h.kill(p);
        GraveRecord r = onlyGrave(h, p);
        ServerPlayer back = h.getLevel().getServer().getPlayerList().respawn(p, false, net.minecraft.world.entity.Entity.RemovalReason.KILLED);
        // Something already sits in the diamond's old slot: the diamonds must go to a free slot instead.
        back.getInventory().setItem(7, new ItemStack(Items.DIRT));
        GraveService.Plan plan = GraveService.plan(back, r);
        // Counted in items: chestplate 1 + torches 10 go back to their slots, the 2 diamonds to free space.
        check(h, plan.back() == 11 && plan.free() == 2 && plan.stay() == 0, "plan was " + plan);
        GraveService.claim(back, r);
        Inventory now = back.getInventory();
        check(h, now.getItem(Inventory.INVENTORY_SIZE + 2).is(Items.IRON_CHESTPLATE), "chestplate is not worn again");
        check(h, now.getItem(Inventory.SLOT_OFFHAND).is(Items.TORCH) && now.getItem(Inventory.SLOT_OFFHAND).getCount() == 10, "torches not in the offhand");
        check(h, now.countItem(Items.DIAMOND) == 2, "diamonds were lost");
        check(h, now.getItem(7).is(Items.DIRT), "the dirt was replaced");
        check(h, GraveStore.of(h.getLevel().getServer()).get(r.id) == null, "the empty grave is still stored");
        check(h, !h.getLevel().getBlockState(r.pos).is(SecondChance.GRAVE), "the empty grave block is still there");
        cleanUp(h, List.of(back));
        h.succeed();
    }

    static void fullInventoryLeavesTheRest(GameTestHelper h) {
        ServerPlayer p = player(h, STAND);
        p.getInventory().setItem(0, new ItemStack(Items.DIAMOND, 4));
        h.kill(p);
        GraveRecord r = onlyGrave(h, p);
        ServerPlayer back = h.getLevel().getServer().getPlayerList().respawn(p, false, net.minecraft.world.entity.Entity.RemovalReason.KILLED);
        for (int i = 0; i < Inventory.INVENTORY_SIZE; i++) back.getInventory().setItem(i, new ItemStack(Items.COBBLESTONE, 64));
        GraveService.claim(back, r);
        GraveRecord still = GraveStore.of(h.getLevel().getServer()).get(r.id);
        check(h, still != null && still.itemCount() == 4, "the diamonds should stay in the grave; player has " + back.getInventory().countItem(Items.DIAMOND)
                + ", offhand " + back.getInventory().getItem(Inventory.SLOT_OFFHAND) + ", grave " + (still == null ? "gone" : still.itemCount()));
        check(h, h.getLevel().getBlockState(r.pos).is(SecondChance.GRAVE), "the grave block went away with items left");
        check(h, looseItems(h).isEmpty(), "items were dropped while claiming");
        cleanUp(h, List.of(back));
        h.succeed();
    }

    static void ownerLockKeepsOthersOut(GameTestHelper h) {
        ServerPlayer owner = player(h, STAND);
        ServerPlayer other = player(h, STAND.east());
        owner.getInventory().setItem(0, new ItemStack(Items.GOLD_INGOT));
        h.kill(owner);
        GraveRecord r = onlyGrave(h, owner);
        check(h, GraveService.lockTicksLeft(h.getLevel().getServer(), r) > 5 * 60 * 20 - 40, "lock is not about five minutes");
        check(h, !GraveService.mayClaim(other, r), "another player may claim a locked grave");
        check(h, GraveService.claim(other, r) == 0, "another player took items from a locked grave");
        r.lockedUntil = GraveService.now(h.getLevel().getServer());
        check(h, GraveService.mayClaim(other, r), "another player may not claim after the lock ends");
        check(h, GraveService.claim(other, r) == 1, "another player could not claim after the lock");
        cleanUp(h, List.of(owner, other));
        h.succeed();
    }

    static void previewOpensAndClaims(GameTestHelper h) {
        ServerPlayer p = player(h, STAND);
        p.getInventory().setItem(0, new ItemStack(Items.BREAD, 6));
        h.kill(p);
        GraveRecord r = onlyGrave(h, p);
        ServerPlayer back = h.getLevel().getServer().getPlayerList().respawn(p, false, net.minecraft.world.entity.Entity.RemovalReason.KILLED);
        back.snapTo(r.pos.getX() + 1.5, r.pos.getY(), r.pos.getZ() + 0.5);
        GraveService.open(back, r.pos);
        check(h, back.containerMenu instanceof GraveMenu, "the preview did not open");
        GraveMenu menu = (GraveMenu) back.containerMenu;
        check(h, menu.getSlot(0).getItem().is(Items.BREAD), "the preview does not show the bread");
        // Taking an item out of the preview must not work: only the claim button gives items.
        menu.clicked(0, 0, ContainerInput.PICKUP, back);
        check(h, menu.getCarried().isEmpty() && back.getInventory().countItem(Items.BREAD) == 0, "an item could be taken out of the preview");
        menu.clicked(GraveMenu.CLAIM, 0, ContainerInput.PICKUP, back);
        check(h, back.getInventory().countItem(Items.BREAD) == 6, "the claim button did not give the bread");
        check(h, GraveStore.of(h.getLevel().getServer()).get(r.id) == null, "the grave is still stored after claiming");
        cleanUp(h, List.of(back));
        h.succeed();
    }

    /** /secondchance claim <n> opens the player's grave number n: from anywhere without a block, within 8 blocks with one. */
    static void claimByNumber(GameTestHelper h) {
        ServerPlayer p = player(h, STAND);
        p.getInventory().setItem(0, new ItemStack(Items.BREAD, 6));
        h.kill(p);
        GraveRecord r = onlyGrave(h, p);
        ServerPlayer back = h.getLevel().getServer().getPlayerList().respawn(p, false, net.minecraft.world.entity.Entity.RemovalReason.KILLED);
        check(h, io.github.wbmjunior.secondchance.command.SecondChanceCommand.claimNumber(back, 2) == 0, "grave 2 opened, but there is only one");
        back.snapTo(r.pos.getX() + 30.5, r.pos.getY(), r.pos.getZ() + 0.5);
        check(h, io.github.wbmjunior.secondchance.command.SecondChanceCommand.claimNumber(back, 1) == 0
                && !(back.containerMenu instanceof GraveMenu), "a grave with a block opened from 30 blocks away");
        // Next to it, through the real command as a player would type it.
        back.snapTo(r.pos.getX() + 1.5, r.pos.getY(), r.pos.getZ() + 0.5);
        h.getLevel().getServer().getCommands().performPrefixedCommand(back.createCommandSourceStack(), "secondchance claim 1");
        check(h, back.containerMenu instanceof GraveMenu, "/secondchance claim 1 did not open the grave next to the player");
        back.closeContainer();
        // A grave without a block opens from anywhere.
        h.getLevel().removeBlock(r.pos, false);
        r = onlyGrave(h, back);
        r.placed = false;
        back.snapTo(r.pos.getX() + 30.5, r.pos.getY(), r.pos.getZ() + 0.5);
        check(h, io.github.wbmjunior.secondchance.command.SecondChanceCommand.claimNumber(back, 1) == 1
                && back.containerMenu instanceof GraveMenu, "a grave without a block did not open from afar");
        GraveMenu menu = (GraveMenu) back.containerMenu;
        menu.clicked(GraveMenu.CLAIM, 0, ContainerInput.PICKUP, back);
        check(h, back.getInventory().countItem(Items.BREAD) == 6, "claiming by number did not give the bread back");
        cleanUp(h, List.of(back));
        h.succeed();
    }

    static void cancelledDeathGivesItemsBack(GameTestHelper h) {
        ServerPlayer p = player(h, STAND);
        p.getInventory().setItem(5, new ItemStack(Items.ARROW, 30));
        p.getInventory().setItem(Inventory.INVENTORY_SIZE, new ItemStack(Items.LEATHER_BOOTS));
        // What happens when another mod cancels the death after it started: nothing was committed, so all goes back.
        DeathCapture.begin(p, h.getLevel().damageSources().genericKill());
        check(h, p.getInventory().isEmpty(), "items were not taken at the start of the death");
        DeathCapture.finish(p);
        check(h, p.getInventory().getItem(5).is(Items.ARROW) && p.getInventory().getItem(5).getCount() == 30, "arrows not back in their slot");
        check(h, p.getInventory().getItem(Inventory.INVENTORY_SIZE).is(Items.LEATHER_BOOTS), "boots not back on");
        check(h, GraveStore.of(h.getLevel().getServer()).ofOwner(p.getUUID()).isEmpty(), "a grave was made for a cancelled death");
        cleanUp(h, List.of(p));
        h.succeed();
    }

    static void graveAvoidsBlocksAndPrefersDryLand(GameTestHelper h) {
        ServerLevel level = h.getLevel();
        BlockPos start = h.absolutePos(new BlockPos(4, 1, 4));
        level.setBlockAndUpdate(start, Blocks.STONE.defaultBlockState());
        level.setBlockAndUpdate(start.above(), Blocks.WATER.defaultBlockState());
        BlockPos found = GravePlacer.find(level, start, 8);
        check(h, found != null, "no place was found");
        check(h, !found.equals(start), "the grave would replace stone");
        check(h, level.getBlockState(found).isAir(), "the grave would go into " + level.getBlockState(found) + " though dry land is near");
        h.succeed();
    }

    /** Dying in a lava pool: the grave goes on the dry spot just above, not into the lava (lava is a last resort). */
    static void lavaDeathPutsGraveOnDryLand(GameTestHelper h) {
        ServerLevel level = h.getLevel();
        BlockPos from = h.absolutePos(new BlockPos(2, 1, 2));
        BlockPos to = h.absolutePos(new BlockPos(6, 2, 6));
        // A stone basin (floor and walls) full of lava, two blocks deep, with open air above.
        // Flags 2|16: no neighbour updates, so the lava doesn't start flowing during the test.
        BlockPos basinFrom = h.absolutePos(new BlockPos(1, 0, 1));
        BlockPos basinTo = h.absolutePos(new BlockPos(7, 2, 7));
        for (BlockPos at : BlockPos.betweenClosed(basinFrom, basinTo)) level.setBlock(at, Blocks.STONE.defaultBlockState(), 2 | 16);
        for (BlockPos at : BlockPos.betweenClosed(from, to)) level.setBlock(at, Blocks.LAVA.defaultBlockState(), 2 | 16);
        ServerPlayer p = player(h, STAND, net.minecraft.world.level.GameType.SURVIVAL);
        p.getInventory().setItem(0, new ItemStack(Items.DIAMOND_PICKAXE));
        h.kill(p);
        GraveRecord r = onlyGrave(h, p);
        boolean inLava = net.minecraft.world.level.levelgen.structure.BoundingBox.fromCorners(from, to).isInside(r.pos);
        for (BlockPos at : BlockPos.betweenClosed(basinFrom, basinTo)) {
            if (!at.equals(r.pos)) level.setBlock(at, Blocks.AIR.defaultBlockState(), 2 | 16);
        }
        check(h, !inLava, "the grave went into the lava at " + h.relativePos(r.pos) + " (lava fills " + h.relativePos(from) + " to " + h.relativePos(to)
                + ", player stood at " + STAND + ") though dry air is right above it");
        check(h, r.placed && r.itemCount() == 1, "the grave was not placed or lost the pickaxe");
        check(h, r.pos.getY() == to.getY() + 1, "the grave is at " + h.relativePos(r.pos) + ", not on top of the lava");
        cleanUp(h, List.of(p));
        h.succeed();
    }

    /** On the death screen a player can still type commands, and an op can restore to them: nothing may go to the dead body. */
    static void deadPlayerGetsNothingFromTheGrave(GameTestHelper h) {
        ServerPlayer p = player(h, STAND);
        p.getInventory().setItem(0, new ItemStack(Items.DIAMOND, 3));
        p.giveExperienceLevels(5);
        h.kill(p);
        GraveRecord r = onlyGrave(h, p);
        r.placed = false;
        check(h, p.isDeadOrDying(), "the test player is not dead");
        int xp = r.xp;
        io.github.wbmjunior.secondchance.command.SecondChanceCommand.claimNumber(p, 1);
        boolean previewOpened = p.containerMenu instanceof GraveMenu;
        GraveService.claim(p, r);
        GraveService.restore(p, r);
        ServerPlayer back = h.getLevel().getServer().getPlayerList().respawn(p, false, net.minecraft.world.entity.Entity.RemovalReason.KILLED);
        GraveRecord still = GraveStore.of(h.getLevel().getServer()).get(r.id);
        int have = back.getInventory().countItem(Items.DIAMOND);
        int kept = still == null ? 0 : still.itemCount();
        check(h, have + kept == 3, "the diamonds were lost: " + have + " in the inventory after respawn, " + kept + " in the grave");
        check(h, still != null && still.xp == xp, "the grave's experience went to the dead player");
        check(h, !previewOpened, "the preview opened for a dead player");
        cleanUp(h, List.of(back));
        h.succeed();
    }

    /** Items left in the 2x2 crafting grid go into the grave too. */
    static void craftingGridGoesToGrave(GameTestHelper h) {
        ServerPlayer p = player(h, STAND);
        p.inventoryMenu.getInputGridSlots().get(0).set(new ItemStack(Items.OAK_PLANKS, 4));
        h.kill(p);
        GraveRecord r = onlyGrave(h, p);
        check(h, r.items.stream().anyMatch(s -> s.stack().is(Items.OAK_PLANKS) && s.stack().getCount() == 4), "the planks in the crafting grid were not saved: " + r.items);
        check(h, looseItems(h).isEmpty(), "items were dropped: " + looseItems(h));
        cleanUp(h, List.of(p));
        h.succeed();
    }

    /** Dying twice on the same block: two graves side by side, each with its own items. */
    static void twoDeathsInOneSpotMakeTwoGraves(GameTestHelper h) {
        ServerPlayer p = player(h, STAND, net.minecraft.world.level.GameType.SURVIVAL);
        p.getInventory().setItem(0, new ItemStack(Items.BREAD, 5));
        h.kill(p);
        ServerPlayer back = h.getLevel().getServer().getPlayerList().respawn(p, false, net.minecraft.world.entity.Entity.RemovalReason.KILLED);
        BlockPos at = h.absolutePos(STAND);
        back.snapTo(at.getX() + 0.5, at.getY(), at.getZ() + 0.5);
        back.getInventory().setItem(0, new ItemStack(Items.APPLE, 2));
        // The second death runs the same steps as ServerPlayer.die (a mock player that respawned can't be hurt again).
        DeathCapture.begin(back, h.getLevel().damageSources().genericKill());
        DeathCapture.commit(back);
        DeathCapture.finish(back);
        List<GraveRecord> graves = GraveStore.of(h.getLevel().getServer()).ofOwner(back.getUUID());
        check(h, graves.size() == 2, "expected two graves, found " + graves.size());
        GraveRecord a = graves.get(0), b = graves.get(1);
        check(h, !a.pos.equals(b.pos), "both graves are at " + a.pos);
        for (GraveRecord r : graves) check(h, r.placed && h.getLevel().getBlockState(r.pos).is(SecondChance.GRAVE), "a grave block is missing at " + r.pos);
        int bread = 0, apples = 0;
        for (GraveRecord r : graves) for (SavedStack s : r.items) {
            if (s.stack().is(Items.BREAD)) bread += s.stack().getCount();
            if (s.stack().is(Items.APPLE)) apples += s.stack().getCount();
        }
        check(h, bread == 5 && apples == 2, "graves hold " + bread + " bread and " + apples + " apples");
        cleanUp(h, List.of(back));
        h.succeed();
    }

    /** Another mod throws in the middle of the death: the items must still end up in a grave (or back with the player). */
    static void errorDuringDeathKeepsItems(GameTestHelper h) {
        ServerPlayer p = player(h, STAND, defaultMode(), true);
        p.getInventory().setItem(0, new ItemStack(Items.DIAMOND, 3));
        p.getInventory().setItem(Inventory.INVENTORY_SIZE + 3, new ItemStack(Items.IRON_HELMET));
        try {
            h.kill(p);
        } catch (RuntimeException expected) {
            // The test player's drop step fails on purpose.
        }
        int diamonds = p.getInventory().countItem(Items.DIAMOND), helmets = p.getInventory().countItem(Items.IRON_HELMET);
        for (GraveRecord r : GraveStore.of(h.getLevel().getServer()).ofOwner(p.getUUID())) {
            for (SavedStack s : r.items) {
                if (s.stack().is(Items.DIAMOND)) diamonds += s.stack().getCount();
                if (s.stack().is(Items.IRON_HELMET)) helmets += s.stack().getCount();
            }
        }
        check(h, diamonds == 3 && helmets == 1, "items were lost when the death failed: " + diamonds + " diamonds and " + helmets + " helmets left");
        check(h, !DeathCapture.isDying(p), "the failed death is still pending");
        check(h, looseItems(h).isEmpty(), "items were dropped as well");
        cleanUp(h, List.of(p));
        h.succeed();
    }

    private static int count(GameTestHelper h, ServerPlayer p, net.minecraft.world.item.Item item) {
        int n = p.getInventory().countItem(item);
        ItemStack held = TestSlots.INSTANCE.held(p);
        if (held.is(item)) n += held.getCount();
        for (GraveRecord r : GraveStore.of(h.getLevel().getServer()).ofOwner(p.getUUID())) {
            for (SavedStack s : r.items) if (s.stack().is(item)) n += s.stack().getCount();
        }
        for (ItemEntity e : looseItems(h)) if (e.getItem().is(item)) n += e.getItem().getCount();
        return n;
    }

    /** A slot mod fails while its slot is being emptied on death: the item must not end up both in the grave and in the slot. */
    static void slotErrorWhileTakingDoesNotCopy(GameTestHelper h) {
        io.github.wbmjunior.secondchance.capture.SlotProviders.addForTests(TestSlots.INSTANCE);
        ServerPlayer p = player(h, STAND);
        TestSlots.INSTANCE.set(p, new ItemStack(Items.TOTEM_OF_UNDYING), TestSlots.Fail.TAKE);
        h.kill(p);
        int totems = count(h, p, Items.TOTEM_OF_UNDYING);
        TestSlots.INSTANCE.forget(p);
        check(h, totems == 1, "there are " + totems + " totems after the death; expected 1");
        cleanUp(h, List.of(p));
        h.succeed();
    }

    /** A slot mod fails after it took an item back on claim: the item must not also go into the inventory. */
    static void slotErrorWhileClaimingDoesNotCopy(GameTestHelper h) {
        io.github.wbmjunior.secondchance.capture.SlotProviders.addForTests(TestSlots.INSTANCE);
        ServerPlayer p = player(h, STAND);
        TestSlots.INSTANCE.set(p, new ItemStack(Items.EMERALD, 4), TestSlots.Fail.NONE);
        h.kill(p);
        GraveRecord r = onlyGrave(h, p);
        check(h, r.items.stream().anyMatch(s -> s.slot().equals(TestSlots.KEY)), "the test slot's item is not in the grave: " + r.items);
        ServerPlayer back = h.getLevel().getServer().getPlayerList().respawn(p, false, net.minecraft.world.entity.Entity.RemovalReason.KILLED);
        TestSlots.INSTANCE.fail(back, TestSlots.Fail.PUT_BACK);
        GraveService.claim(back, r);
        int emeralds = count(h, back, Items.EMERALD);
        TestSlots.INSTANCE.forget(back);
        check(h, emeralds == 4, "there are " + emeralds + " emeralds after claiming; expected 4");
        cleanUp(h, List.of(back));
        h.succeed();
    }

    /** Every change to a grave marks the saved file as changed, so the next save (or the save on a crash) writes it. */
    static void graveChangesAreSaved(GameTestHelper h) {
        GraveStore store = GraveStore.of(h.getLevel().getServer());
        ServerPlayer p = player(h, STAND);
        p.getInventory().setItem(0, new ItemStack(Items.DIAMOND, 4));
        store.setDirty(false);
        h.kill(p);
        check(h, store.isDirty(), "a new grave was not marked for saving");
        GraveRecord r = onlyGrave(h, p);
        ServerPlayer back = h.getLevel().getServer().getPlayerList().respawn(p, false, net.minecraft.world.entity.Entity.RemovalReason.KILLED);
        for (int i = 1; i < Inventory.INVENTORY_SIZE; i++) back.getInventory().setItem(i, new ItemStack(Items.COBBLESTONE, 64));
        r.items.add(new SavedStack(SavedStack.LOOSE, new ItemStack(Items.GOLD_INGOT, 2)));
        store.setDirty(false);
        GraveService.claim(back, r);
        check(h, store.isDirty() && store.get(r.id) != null, "a partly claimed grave was not marked for saving");
        RegistryOps<Tag> ops = h.getLevel().registryAccess().createSerializationContext(NbtOps.INSTANCE);
        GraveStore loaded = GraveStore.TYPE.codec().parse(ops, GraveStore.TYPE.codec().encodeStart(ops, store).getOrThrow()).getOrThrow();
        GraveRecord after = loaded.get(r.id);
        check(h, after != null && after.itemCount() == r.itemCount(), "the saved grave holds " + (after == null ? "nothing" : after.itemCount()) + " items, not " + r.itemCount());
        check(h, back.getInventory().countItem(Items.DIAMOND) + r.items.stream().filter(s -> s.stack().is(Items.DIAMOND)).mapToInt(s -> s.stack().getCount()).sum() == 4,
                "diamonds were lost or copied by the partial claim");
        store.setDirty(false);
        h.getLevel().removeBlock(r.pos, false);
        check(h, store.isDirty() && !r.placed, "removing the grave block was not marked for saving");
        cleanUp(h, List.of(back));
        h.succeed();
    }

    /** /secondchance claim with no number opens a grave with a block that is within 4 blocks of the player (as the README says). */
    static void claimOpensGraveNearby(GameTestHelper h) {
        ServerPlayer p = player(h, STAND);
        p.getInventory().setItem(0, new ItemStack(Items.BREAD, 6));
        h.kill(p);
        GraveRecord r = onlyGrave(h, p);
        ServerPlayer back = h.getLevel().getServer().getPlayerList().respawn(p, false, net.minecraft.world.entity.Entity.RemovalReason.KILLED);
        net.minecraft.commands.Commands commands = h.getLevel().getServer().getCommands();
        back.snapTo(r.pos.getX() + 20.5, r.pos.getY(), r.pos.getZ() + 0.5);
        commands.performPrefixedCommand(back.createCommandSourceStack(), "secondchance claim");
        check(h, !(back.containerMenu instanceof GraveMenu), "the grave opened from 20 blocks away");
        // Two blocks away. The command source sits somewhere else, as when the console runs it as the player:
        // the player's own position is what counts.
        back.snapTo(r.pos.getX() + 2.5, r.pos.getY(), r.pos.getZ() + 0.5);
        commands.performPrefixedCommand(back.createCommandSourceStack().withPosition(new net.minecraft.world.phys.Vec3(r.pos.getX() + 50, r.pos.getY(), r.pos.getZ())), "secondchance claim");
        check(h, back.containerMenu instanceof GraveMenu, "/secondchance claim did not open the grave 2 blocks away");
        cleanUp(h, List.of(back));
        h.succeed();
    }

    static void voidDeathLandsInTheWorld(GameTestHelper h) {
        ServerPlayer p = player(h, STAND);
        ServerLevel level = h.getLevel();
        p.getInventory().setItem(0, new ItemStack(Items.NETHERITE_INGOT));
        p.snapTo(p.getX(), level.getMinY() - 40, p.getZ());
        h.kill(p);
        GraveRecord r = onlyGrave(h, p);
        check(h, r.pos.getY() >= level.getMinY() && r.pos.getY() < level.getMaxY(), "the grave is outside the world at y " + r.pos.getY());
        check(h, r.itemCount() == 1, "the ingot was lost");
        check(h, r.placed, "no grave block was placed for a void death above solid ground");
        BlockPos fell = h.absolutePos(STAND);
        check(h, r.pos.getX() == fell.getX() && r.pos.getZ() == fell.getZ(), "the grave is at " + r.pos + ", not above where the player fell");
        cleanUp(h, List.of(p));
        h.succeed();
    }

    /** A fall into the void with nothing at all below (like the End away from the islands): the grave goes at the world's lowest block. */
    static void voidDeathOverNothingLandsAtTheBottom(GameTestHelper h) {
        ServerLevel level = h.getLevel();
        BlockPos column = h.absolutePos(STAND.offset(2, 0, 2));
        for (int y = level.getMinY(); y < level.getMaxY(); y++) {
            BlockPos at = column.atY(y);
            if (!level.getBlockState(at).isAir()) level.setBlock(at, net.minecraft.world.level.block.Blocks.AIR.defaultBlockState(), 2 | 16);
        }
        ServerPlayer p = player(h, STAND.offset(2, 0, 2));
        p.getInventory().setItem(0, new ItemStack(Items.ELYTRA));
        p.getInventory().setItem(9, new ItemStack(Items.ENDER_PEARL, 16));
        p.snapTo(column.getX() + 0.5, level.getMinY() - 40, column.getZ() + 0.5);
        h.kill(p);
        GraveRecord r = onlyGrave(h, p);
        check(h, r.itemCount() == 17, "items were lost: the grave holds " + r.itemCount());
        check(h, r.placed && level.getBlockState(r.pos).is(SecondChance.GRAVE), "no grave block was placed");
        check(h, r.pos.equals(column.atY(level.getMinY())), "the grave is at " + r.pos + ", expected the lowest block above the fall, " + column.atY(level.getMinY()));
        check(h, looseItems(h).isEmpty(), "items were dropped");
        cleanUp(h, List.of(p));
        h.succeed();
    }

    /** The case from play testing: falling into the End's void far from the islands. */
    static void endVoidDeathLandsUnderTheFall(GameTestHelper h) {
        ServerLevel end = h.getLevel().getServer().getLevel(Level.END);
        if (end == null) {
            h.succeed();
            return;
        }
        BlockPos column = new BlockPos(-122, end.getMinY(), -499);
        end.getChunk(column.getX() >> 4, column.getZ() >> 4);
        // The test world's End is flat; clear the column so it is open void, as away from the islands.
        for (int y = end.getMinY(); y < end.getMaxY(); y++) {
            if (!end.getBlockState(column.atY(y)).isAir()) end.setBlock(column.atY(y), net.minecraft.world.level.block.Blocks.AIR.defaultBlockState(), 2 | 16);
        }
        ServerPlayer p = player(h, STAND, net.minecraft.world.level.GameType.SURVIVAL);
        p.getInventory().setItem(0, new ItemStack(Items.DIAMOND_PICKAXE));
        p.teleportTo(end, column.getX() + 0.5, end.getMinY() - 40, column.getZ() + 0.5, java.util.Set.of(), 0, 0, true);
        check(h, p.level() == end, "the test player did not reach the End");
        // Changing dimension makes a player invulnerable until the client confirms the move and says it has loaded.
        p.hasChangedDimension();
        p.connection.handleAcceptPlayerLoad(new net.minecraft.network.protocol.game.ServerboundPlayerLoadedPacket());
        p.hurtServer(end, end.damageSources().fellOutOfWorld(), Float.MAX_VALUE);
        check(h, p.isDeadOrDying(), "the test player did not die in the End");
        GraveRecord r = onlyGrave(h, p);
        check(h, r.dimension.equals(Level.END), "the grave is in " + r.dimension.identifier());
        check(h, r.itemCount() == 1, "the pickaxe was lost");
        check(h, r.placed && end.getBlockState(r.pos).is(SecondChance.GRAVE), "no grave block was placed in the End");
        check(h, r.pos.equals(column), "the grave is at " + r.pos + ", expected the lowest block under the fall, " + column);
        GraveStore.of(h.getLevel().getServer()).remove(r.id);
        end.removeBlock(r.pos, false);
        h.getLevel().getServer().getPlayerList().remove(p);
        h.succeed();
    }

    static void explosionsLeaveGravesAlone(GameTestHelper h) {
        ServerPlayer p = player(h, STAND);
        p.getInventory().setItem(0, new ItemStack(Items.TNT));
        h.kill(p);
        GraveRecord r = onlyGrave(h, p);
        h.getLevel().explode(null, r.pos.getX() + 0.5, r.pos.getY() + 0.5, r.pos.getZ() + 0.5, 6.0F, Level.ExplosionInteraction.TNT);
        check(h, h.getLevel().getBlockState(r.pos).is(SecondChance.GRAVE), "the explosion destroyed the grave");
        check(h, GraveStore.of(h.getLevel().getServer()).get(r.id).itemCount() == 1, "the grave lost items");
        cleanUp(h, List.of(p));
        h.succeed();
    }

    /**
     * Killed by a blast: the game picks the blocks the blast removes before it hurts anyone, so the grave placed in
     * the middle of it must refuse to go.
     */
    static void explosionDeathKeepsTheGrave(GameTestHelper h) {
        ServerPlayer p = player(h, STAND, net.minecraft.world.level.GameType.SURVIVAL);
        p.getInventory().setItem(0, new ItemStack(Items.DIAMOND, 5));
        p.setGameMode(net.minecraft.world.level.GameType.SURVIVAL);
        // A player who just joined can't be hurt for three seconds.
        h.runAfterDelay(70, () -> {
            h.getLevel().explode(null, p.getX(), p.getY() + 0.5, p.getZ(), 6.0F, Level.ExplosionInteraction.TNT);
            check(h, p.isDeadOrDying(), "the test player survived the blast");
            GraveRecord r = onlyGrave(h, p);
            check(h, r.placed && h.getLevel().getBlockState(r.pos).is(SecondChance.GRAVE), "the blast that killed the player removed the grave");
            check(h, r.itemCount() == 5, "the grave holds " + r.itemCount() + " items, expected 5");
            cleanUp(h, List.of(p));
            h.succeed();
        });
    }

    /** Drowning, or dying beside a stream: water that flows into the grave's block must not wash it away. */
    static void waterLeavesGravesAlone(GameTestHelper h) {
        ServerPlayer p = player(h, STAND);
        p.getInventory().setItem(0, new ItemStack(Items.SPONGE));
        h.kill(p);
        GraveRecord r = onlyGrave(h, p);
        h.getLevel().setBlock(r.pos.east(), Blocks.WATER.defaultBlockState(), 3);
        h.getLevel().setBlock(r.pos.above(), Blocks.WATER.defaultBlockState(), 3);
        h.runAfterDelay(30, () -> {
            boolean there = h.getLevel().getBlockState(r.pos).is(SecondChance.GRAVE);
            h.getLevel().removeBlock(r.pos.east(), false);
            h.getLevel().removeBlock(r.pos.above(), false);
            check(h, there && r.placed, "water washed the grave away");
            cleanUp(h, List.of(p));
            h.succeed();
        });
    }

    /**
     * Another mod saves a dying player because of something they carry (a revive charm). It has to find the item, and
     * the player must keep everything, Curse of Vanishing or not: nobody died.
     */
    static void reviveItemsAreFound(GameTestHelper h) {
        ServerPlayer p = player(h, STAND, net.minecraft.world.level.GameType.SURVIVAL);
        ItemStack cursed = new ItemStack(Items.GOLDEN_SWORD);
        cursed.enchant(h.getLevel().registryAccess().lookupOrThrow(Registries.ENCHANTMENT).getOrThrow(Enchantments.VANISHING_CURSE), 1);
        p.getInventory().setItem(3, new ItemStack(Items.NETHER_STAR));
        p.getInventory().setItem(4, cursed);
        SecondChanceGameTests.reviver = dying -> {
            if (dying != p || dying.getInventory().countItem(Items.NETHER_STAR) == 0) return false;
            dying.setHealth(4);
            return true;
        };
        try {
            h.kill(p);
        } finally {
            SecondChanceGameTests.reviver = dying -> false;
        }
        check(h, p.isAlive(), "the revive charm was not found, so the player died");
        check(h, p.getInventory().getItem(3).is(Items.NETHER_STAR), "the charm left its slot");
        check(h, p.getInventory().getItem(4).is(Items.GOLDEN_SWORD), "the cursed sword vanished although nobody died");
        check(h, GraveStore.of(h.getLevel().getServer()).ofOwner(p.getUUID()).isEmpty(), "a grave was made for a cancelled death");
        cleanUp(h, List.of(p));
        h.succeed();
    }

    /** A death another mod fails in the middle of keeps the experience too, not only the items. */
    static void errorDuringDeathKeepsExperience(GameTestHelper h) {
        ServerPlayer p = player(h, STAND, defaultMode(), true);
        p.getInventory().setItem(0, new ItemStack(Items.DIAMOND));
        p.giveExperienceLevels(10);
        try {
            h.kill(p);
        } catch (RuntimeException expected) {
            // The test player's drop step fails on purpose.
        }
        GraveRecord r = onlyGrave(h, p);
        check(h, r.xp == 70, "the grave holds " + r.xp + " experience, expected 70");
        cleanUp(h, List.of(p));
        h.succeed();
    }

    /** Whatever a slot mod throws on the ground while its slots are being emptied belongs in the grave as well. */
    static void dropsWhileTakingGoToTheGrave(GameTestHelper h) {
        io.github.wbmjunior.secondchance.capture.SlotProviders.addForTests(TestSlots.INSTANCE);
        ServerPlayer p = player(h, STAND);
        TestSlots.INSTANCE.set(p, new ItemStack(Items.EMERALD), TestSlots.Fail.DROP);
        h.kill(p);
        TestSlots.INSTANCE.forget(p);
        GraveRecord r = onlyGrave(h, p);
        check(h, r.itemCount() == 2, "the grave holds " + r.itemCount() + " items, expected the emerald and the gold nugget: " + r.items);
        check(h, looseItems(h).isEmpty(), "a slot mod's item was left on the ground");
        cleanUp(h, List.of(p));
        h.succeed();
    }

    /** On NeoForge a slot mod can throw its items on the ground before the death is certain, as Ohmega does. */
    static void slotModThatDropsEarly(GameTestHelper h) {
        if (!SecondChance.isModLoaded("neoforge")) { // Fabric asks before die() starts, so there is nothing in between.
            h.succeed();
            return;
        }
        io.github.wbmjunior.secondchance.capture.SlotProviders.addForTests(TestSlots.INSTANCE);
        ServerPlayer p = player(h, STAND, net.minecraft.world.level.GameType.SURVIVAL);
        boolean[] save = {true};
        SecondChanceGameTests.reviver = dying -> {
            if (dying != p) return false;
            ItemStack out = TestSlots.INSTANCE.held(p);
            TestSlots.INSTANCE.forget(p);
            io.github.wbmjunior.secondchance.compat.Mc.drop(p, out, false);
            if (save[0]) p.setHealth(4);
            return save[0];
        };
        try {
            TestSlots.INSTANCE.set(p, new ItemStack(Items.EMERALD, 5), TestSlots.Fail.NONE);
            h.kill(p);
            check(h, p.isAlive() && TestSlots.INSTANCE.held(p).getCount() == 5, "the item did not go back to its slot when the death was cancelled");
            check(h, looseItems(h).isEmpty(), "the item is on the ground after a cancelled death");
            save[0] = false;
            p.setHealth(0); // Hurting them a second time within half a second does nothing.
            p.die(h.getLevel().damageSources().genericKill());
        } finally {
            SecondChanceGameTests.reviver = dying -> false;
        }
        GraveRecord r = onlyGrave(h, p);
        check(h, r.items.size() == 1 && r.items.get(0).slot().equals(TestSlots.KEY) && r.itemCount() == 5, "the grave holds " + r.items);
        check(h, looseItems(h).isEmpty(), "the slot mod's item is on the ground");
        TestSlots.INSTANCE.forget(p);
        cleanUp(h, List.of(p));
        h.succeed();
    }

    /** A grave in a dimension that is gone (its mod was removed, or it was a temporary one) can't be walked to, so it opens from anywhere. */
    static void graveInAGoneDimensionCanBeClaimed(GameTestHelper h) {
        ServerPlayer p = player(h, STAND, net.minecraft.world.level.GameType.SURVIVAL);
        GraveStore store = GraveStore.of(h.getLevel().getServer());
        List<SavedStack> items = new java.util.ArrayList<>(List.of(new SavedStack("inv#2", new ItemStack(Items.BEACON))));
        GraveRecord r = new GraveRecord(java.util.UUID.randomUUID(), p.getUUID(), "test", null,
                net.minecraft.resources.ResourceKey.create(Registries.DIMENSION, SecondChance.id("gone")), new BlockPos(5000, 70, 5000), 0,
                GraveService.now(h.getLevel().getServer()), 0, items, 0, true);
        store.add(r);
        io.github.wbmjunior.secondchance.command.SecondChanceCommand.claimNumber(p, 1);
        check(h, p.containerMenu instanceof GraveMenu, "the grave in a dimension that is gone did not open");
        p.containerMenu.clicked(GraveMenu.CLAIM, 0, ContainerInput.PICKUP, p);
        check(h, p.getInventory().getItem(2).is(Items.BEACON) && store.get(r.id) == null, "the beacon did not come back");
        store.add(r);
        r.items.add(new SavedStack("inv#3", new ItemStack(Items.BREAD)));
        h.getLevel().getServer().getCommands().performPrefixedCommand(p.createCommandSourceStack(), "secondchance claim");
        check(h, p.containerMenu instanceof GraveMenu, "/secondchance claim did not open the grave in a dimension that is gone");
        cleanUp(h, List.of(p));
        h.succeed();
    }

    /** An operator gives a grave back while nobody is near it: the head must not stay behind. */
    static void restoreRemovesAFarGrave(GameTestHelper h) {
        ServerLevel level = h.getLevel();
        ServerPlayer p = player(h, STAND, net.minecraft.world.level.GameType.SURVIVAL);
        BlockPos far = new BlockPos(6000 + 16 * (int) (level.getGameTime() % 1000), 100, 6000);
        level.getChunk(far);
        p.getInventory().setItem(0, new ItemStack(Items.COMPASS));
        p.snapTo(far.getX() + 0.5, far.getY(), far.getZ() + 0.5);
        h.kill(p);
        GraveRecord r = onlyGrave(h, p);
        check(h, r.placed && level.getBlockState(r.pos).is(SecondChance.GRAVE), "no far grave was placed");
        // Leaves and joins again: NeoForge's server doesn't get through a tick with a respawned test player.
        level.getServer().getPlayerList().remove(p);
        ServerPlayer back = player(h, STAND, net.minecraft.world.level.GameType.SURVIVAL, false, "test-mock-player", p.getUUID());
        back.setHealth(20);
        h.onEachTick(() -> {
            if (level.isLoaded(r.pos) || GraveStore.of(level.getServer()).get(r.id) == null) return;
            GraveService.restore(back, r);
            check(h, back.getInventory().getItem(0).is(Items.COMPASS), "the compass did not come back");
            check(h, !level.getBlockState(r.pos).is(SecondChance.GRAVE), "an empty head stayed behind");
            cleanUp(h, List.of(back));
            h.succeed();
        });
    }

    /**
     * The game writes a player's own file when they leave, long before the next save of the world. A server that then
     * goes down hard must come back with the grave, or the items would be in neither place. Players who are still
     * there go back to their last save, so their graves must too.
     */
    static void leavingSavesYourGraves(GameTestHelper h) {
        net.minecraft.server.MinecraftServer server = h.getLevel().getServer();
        ServerPlayer leaver = player(h, STAND, net.minecraft.world.level.GameType.SURVIVAL, false, "leaver");
        ServerPlayer stayer = player(h, STAND.offset(2, 0, 0), net.minecraft.world.level.GameType.SURVIVAL, false, "stayer");
        stayer.getInventory().setItem(0, new ItemStack(Items.GOLD_INGOT, 3));
        h.kill(stayer);
        GraveRecord claimed = onlyGrave(h, stayer);
        server.getDataStorage().saveAndJoin();
        stayer = server.getPlayerList().respawn(stayer, false, net.minecraft.world.entity.Entity.RemovalReason.KILLED);
        GraveService.claim(stayer, claimed);
        leaver.getInventory().setItem(0, new ItemStack(Items.DIAMOND, 7));
        h.kill(leaver);
        GraveRecord r = onlyGrave(h, leaver);
        java.util.UUID id = leaver.getUUID();
        server.getPlayerList().remove(leaver);
        GraveStore onDisk = readFile(server);
        check(h, onDisk.get(r.id) != null && onDisk.get(r.id).itemCount() == 7, "the grave of a player who left is not in the file");
        check(h, onDisk.get(claimed.id) != null, "the file already says a grave was claimed whose items its owner's own file does not have yet");
        leaver = player(h, STAND, net.minecraft.world.level.GameType.SURVIVAL, false, "leaver", id);
        check(h, leaver.getInventory().isEmpty(), "the player came back with items that are in the grave too");
        leaver.setHealth(20); // They left on the death screen, and come back to it.
        GraveService.claim(leaver, r);
        server.getPlayerList().remove(leaver);
        check(h, readFile(server).get(r.id) == null, "a grave claimed by a player who left is still in the file");
        server.getDataStorage().saveAndJoin();
        check(h, readFile(server).get(claimed.id) == null, "the next full save did not write the other player's claim");
        cleanUp(h, List.of(stayer));
        h.succeed();
    }

    private static GraveStore readFile(net.minecraft.server.MinecraftServer server) {
        java.nio.file.Path file = server.getWorldPath(net.minecraft.world.level.storage.LevelResource.DATA).resolve("second_chance/graves.dat");
        try {
            Thread.sleep(500); // The game writes the file in the background.
        } catch (InterruptedException e) {
            throw new IllegalStateException(e);
        }
        if (!java.nio.file.Files.exists(file)) return new GraveStore();
        try {
            net.minecraft.nbt.CompoundTag tag = net.minecraft.nbt.NbtIo.readCompressed(file, net.minecraft.nbt.NbtAccounter.unlimitedHeap());
            return GraveStore.TYPE.codec().parse(server.registryAccess().createSerializationContext(NbtOps.INSTANCE), tag.get("data")).getOrThrow();
        } catch (java.io.IOException e) {
            throw new java.io.UncheckedIOException(e);
        }
    }

    /** The head shows "Grave of <name>" above it, and the name reaches the client in the block's update data. */
    static void graveShowsOwnerName(GameTestHelper h) {
        ServerPlayer p = player(h, STAND);
        p.getInventory().setItem(0, new ItemStack(Items.DIAMOND));
        h.kill(p);
        GraveRecord r = onlyGrave(h, p);
        String name = p.getGameProfile().name();
        check(h, h.getLevel().getBlockEntity(r.pos) instanceof GraveBlockEntity, "no grave block entity at " + r.pos);
        GraveBlockEntity be = (GraveBlockEntity) h.getLevel().getBlockEntity(r.pos);
        checkLabel(h, be.label(), name, "server");
        // What the client gets: a fresh block entity loaded from the update tag, like the client builds it.
        net.minecraft.nbt.CompoundTag sent = be.getUpdateTag(h.getLevel().registryAccess());
        GraveBlockEntity client = new GraveBlockEntity(r.pos, be.getBlockState());
        client.loadCustomOnly(net.minecraft.world.level.storage.TagValueInput.create(
                net.minecraft.util.ProblemReporter.DISCARDING, h.getLevel().registryAccess(), sent));
        checkLabel(h, client.label(), name, "client copy");
        cleanUp(h, List.of(p));
        h.succeed();
    }

    private static void checkLabel(GameTestHelper h, net.minecraft.network.chat.@org.jspecify.annotations.Nullable Component label, String name, String where) {
        check(h, label != null, "no name label on the " + where);
        check(h, label.getContents() instanceof net.minecraft.network.chat.contents.TranslatableContents t
                && t.getKey().equals("second_chance.title") && t.getArgs().length == 1 && String.valueOf(t.getArgs()[0]).equals(name),
                "label on the " + where + " is " + label + ", expected Grave of " + name);
    }

    static void gravesSurviveSaving(GameTestHelper h) {
        ServerPlayer p = player(h, STAND);
        ItemStack named = new ItemStack(Items.DIAMOND_SWORD);
        named.set(net.minecraft.core.component.DataComponents.CUSTOM_NAME, net.minecraft.network.chat.Component.literal("Old Faithful"));
        p.getInventory().setItem(0, named);
        p.getInventory().setItem(Inventory.SLOT_OFFHAND, new ItemStack(Items.SHIELD));
        h.kill(p);
        GraveRecord r = onlyGrave(h, p);
        RegistryOps<Tag> ops = h.getLevel().registryAccess().createSerializationContext(NbtOps.INSTANCE);
        Tag saved = GraveRecord.CODEC.encodeStart(ops, r).getOrThrow();
        GraveRecord loaded = GraveRecord.CODEC.parse(ops, saved).getOrThrow();
        check(h, loaded.id.equals(r.id) && loaded.owner.equals(r.owner) && loaded.pos.equals(r.pos), "ids or position changed");
        check(h, loaded.lockedUntil == r.lockedUntil && loaded.placed == r.placed && loaded.xp == r.xp, "lock, placement or xp changed");
        for (int i = 0; i < r.items.size(); i++) {
            check(h, loaded.items.get(i).slot().equals(r.items.get(i).slot()), "slot keys changed");
            check(h, ItemStack.matches(loaded.items.get(i).stack(), r.items.get(i).stack()), "item changed: " + loaded.items.get(i).stack());
        }
        cleanUp(h, List.of(p));
        h.succeed();
    }

    /**
     * Every grave is read by itself. A grave with an item from a removed mod keeps its other items, one that makes no
     * sense at all stays in the file untouched, and neither takes the good graves with it.
     */
    static void oneBadGraveDoesNotLoseTheOthers(GameTestHelper h) {
        ServerPlayer p = player(h, STAND);
        p.getInventory().setItem(0, new ItemStack(Items.DIAMOND, 2));
        p.getInventory().setItem(1, new ItemStack(Items.BREAD, 3));
        h.kill(p);
        GraveRecord r = onlyGrave(h, p);
        RegistryOps<Tag> ops = h.getLevel().registryAccess().createSerializationContext(NbtOps.INSTANCE);
        net.minecraft.nbt.CompoundTag good = (net.minecraft.nbt.CompoundTag) GraveRecord.CODEC.encodeStart(ops, r).getOrThrow();
        java.util.UUID other = java.util.UUID.randomUUID();
        net.minecraft.nbt.CompoundTag removedMod = good.copy();
        removedMod.store("id", net.minecraft.core.UUIDUtil.CODEC, other);
        removedMod.getListOrEmpty("items").getCompoundOrEmpty(0).getCompoundOrEmpty("item").putString("id", "removedmod:gem");
        net.minecraft.nbt.CompoundTag nonsense = new net.minecraft.nbt.CompoundTag();
        nonsense.putString("from", "a newer version");
        net.minecraft.nbt.ListTag list = new net.minecraft.nbt.ListTag();
        list.add(removedMod);
        list.add(nonsense);
        list.add(good);
        GraveStore loaded = GraveStore.TYPE.codec().parse(ops, list).resultOrPartial(problem -> {}).orElseGet(GraveStore::new);
        check(h, loaded.all().size() == 2, "read " + loaded.all().size() + " graves, expected 2");
        check(h, loaded.get(r.id) != null && loaded.get(r.id).itemCount() == 5, "the good grave lost items");
        check(h, loaded.get(other).itemCount() == 3, "the grave with a removed mod's item should still hold the bread");
        net.minecraft.nbt.ListTag again = (net.minecraft.nbt.ListTag) GraveStore.TYPE.codec().encodeStart(ops, loaded).getOrThrow();
        check(h, again.size() == 3 && again.contains(nonsense), "the unreadable grave was thrown away");
        cleanUp(h, List.of(p));
        h.succeed();
    }

    /**
     * A stack bigger than the game can save, or a player name longer than it allows, must not stop a grave from being
     * saved. The game stops the whole save when one thing in it fails.
     */
    static void oddItemsAndNamesAreSaved(GameTestHelper h) {
        ServerPlayer p = player(h, STAND, defaultMode(), false, "a-name-longer-than-sixteen");
        ItemStack pile = new ItemStack(Items.COBBLESTONE, 64);
        pile.setCount(250);
        p.getInventory().setItem(4, pile);
        h.kill(p);
        GraveRecord r = onlyGrave(h, p);
        GraveStore mine = new GraveStore();
        mine.add(r);
        RegistryOps<Tag> ops = h.getLevel().registryAccess().createSerializationContext(NbtOps.INSTANCE);
        try {
            var saved = GraveStore.TYPE.codec().encodeStart(ops, mine);
            check(h, saved.isSuccess(), "the graves can't be saved: " + saved.error().map(e -> e.message()).orElse(""));
            GraveRecord loaded = GraveStore.TYPE.codec().parse(ops, saved.getOrThrow()).getOrThrow().get(r.id);
            check(h, loaded != null, "the grave could not be saved and read again");
            check(h, loaded.itemCount() == 250, "250 cobblestone went in, " + loaded.itemCount() + " came back from the file");
        } finally {
            cleanUp(h, List.of(p));
        }
        h.succeed();
    }

    /** Mods may add their own data to an item when it is equipped (Ohmega does), so compare item and count only. */
    private static boolean sameItemAndCount(ItemStack a, ItemStack b) {
        return ItemStack.isSameItem(a, b) && a.getCount() == b.getCount();
    }

    /**
     * Ohmega only takes items that are registered accessories, and only in a slot of the item's accessory type.
     * Registers a test accessory for the item (through Ohmega's own API) and returns a slot it fits in.
     */
    private static String ohmegaTestSlot(GameTestHelper h, net.minecraft.world.item.Item item) {
        try {
            Class<?> helper = Class.forName("com.swacky.ohmega.api.AccessoryHelper");
            Class<?> accessory = Class.forName("com.swacky.ohmega.api.IAccessory");
            if (!(Boolean) helper.getMethod("isItemAccessoryBound", net.minecraft.world.item.Item.class).invoke(null, item)) {
                Object impl = java.lang.reflect.Proxy.newProxyInstance(accessory.getClassLoader(), new Class<?>[] {accessory},
                        (proxy, method, args) -> switch (method.getName()) {
                            case "hashCode" -> System.identityHashCode(proxy);
                            case "equals" -> proxy == args[0];
                            case "toString" -> "SecondChanceTestAccessory";
                            default -> java.lang.reflect.InvocationHandler.invokeDefault(proxy, method, args);
                        });
                helper.getMethod("bindAccessory", net.minecraft.world.item.Item.class, accessory).invoke(null, item, impl);
            }
            Object type = helper.getMethod("getType", net.minecraft.world.item.Item.class).invoke(null, item);
            List<?> slotTypes = (List<?>) helper.getMethod("getSlotTypes").invoke(null);
            for (int i = 0; i < slotTypes.size(); i++) if (slotTypes.get(i) == type) return "ohmega#" + i;
            throw h.assertionException(net.minecraft.network.chat.Component.literal("no Ohmega slot of type " + type + " among " + slotTypes));
        } catch (ReflectiveOperationException e) {
            throw h.assertionException(net.minecraft.network.chat.Component.literal("could not set up an Ohmega test accessory: " + e));
        }
    }

    /** Curios, Trinkets Updated and Ohmega: an item in a mod slot goes to the grave, nothing drops, and claiming puts it back in that slot. */
    static void modSlotsRoundTrip(GameTestHelper h) {
        ServerPlayer p = player(h, STAND);
        List<net.minecraft.world.item.Item> items = List.of(Items.GOLD_INGOT, Items.EMERALD, Items.AMETHYST_SHARD, Items.LAPIS_LAZULI);
        java.util.Map<io.github.wbmjunior.secondchance.capture.SlotProvider, SavedStack> placed = new java.util.LinkedHashMap<>();
        for (io.github.wbmjunior.secondchance.capture.SlotProvider provider : io.github.wbmjunior.secondchance.capture.SlotProviders.all()) {
            // The test-only provider is no real mod: other tests add it, and it holds nothing for this player.
            if (provider.id().equals("inv") || provider == TestSlots.INSTANCE) continue;
            List<String> keys = provider.slotKeys(p);
            check(h, !keys.isEmpty(), provider.id() + " is loaded but the player has no slots from it");
            net.minecraft.world.item.Item item = items.get(placed.size() % items.size());
            String key = provider.id().equals("ohmega") ? ohmegaTestSlot(h, item) : keys.getFirst();
            SavedStack s = new SavedStack(key, new ItemStack(item, provider.id().equals("ohmega") ? 1 : 3));
            check(h, provider.putBack(p, new SavedStack(s.slot(), s.stack().copy())), provider.id() + " would not take an item into " + s.slot());
            check(h, provider.peek(p, s.slot()).is(item), provider.id() + " does not show the item it holds in " + s.slot());
            placed.put(provider, s);
        }
        SecondChance.LOG.info("Mod slot round trip covers: {}", placed.keySet().stream().map(io.github.wbmjunior.secondchance.capture.SlotProvider::id).toList());
        if (placed.isEmpty()) {
            cleanUp(h, List.of(p));
            h.succeed();
            return;
        }
        h.kill(p);
        GraveRecord r = onlyGrave(h, p);
        for (SavedStack s : placed.values()) {
            check(h, r.items.stream().anyMatch(g -> g.slot().equals(s.slot()) && sameItemAndCount(g.stack(), s.stack())), "the grave does not hold " + s.slot() + "; it holds " + r.items + ", loose items: " + looseItems(h).stream().map(e -> e.getItem().toString()).toList());
        }
        check(h, looseItems(h).isEmpty(), "mod slot items were dropped on the ground");
        for (var provider : placed.keySet()) {
            List<SavedStack> left = new java.util.ArrayList<>();
            provider.takeAll(p, left);
            check(h, left.isEmpty(), provider.id() + " slots still hold items after death: " + left);
        }
        ServerPlayer back = h.getLevel().getServer().getPlayerList().respawn(p, false, net.minecraft.world.entity.Entity.RemovalReason.KILLED);
        GraveService.claim(back, r);
        for (var e : placed.entrySet()) {
            List<SavedStack> now = new java.util.ArrayList<>();
            e.getKey().takeAll(back, now);
            SavedStack s = e.getValue();
            check(h, now.stream().anyMatch(g -> g.slot().equals(s.slot()) && sameItemAndCount(g.stack(), s.stack())), s.slot() + " did not get its item back, it holds " + now);
        }
        check(h, back.getInventory().isEmpty(), "mod slot items went to the main inventory instead of their slots");
        cleanUp(h, List.of(back));
        h.succeed();
    }
}
