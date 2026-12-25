package io.github.wbmjunior.secondchance.gametest;

import io.github.wbmjunior.secondchance.SecondChance;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;

import java.util.List;
import java.util.function.Consumer;

/** Every Second Chance GameTest, shared by both loaders (SecondChanceFabricGameTests and SecondChanceNeoForgeGameTests). */
public final class SecondChanceGameTests {
    /** Loaders can set up a mock player's connection before it joins (NeoForge: mark every mod channel as open). */
    public static java.util.function.Consumer<net.minecraft.network.Connection> mockConnectionSetup = c -> {};

    /** Stands in for another mod that can save a dying player. Each loader asks it where such mods hook in; true cancels the death. */
    public static java.util.function.Predicate<net.minecraft.server.level.ServerPlayer> reviver = player -> false;

    /** 9x6x9 area with a smooth stone floor at y=0. */
    public static final ResourceLocation STRUCTURE = SecondChance.id("empty");

    public record Test(String name, int maxTicks, Consumer<GameTestHelper> body) {
        public ResourceLocation id() { return SecondChance.id(name); }
        public void run(GameTestHelper helper) { body.accept(helper); }
    }

    private static final List<Test> TESTS = List.of(
            new Test("death_makes_grave", 40, GraveTests::deathMakesGrave),
            new Test("survival_death_makes_grave", 40, GraveTests::survivalDeathMakesGrave),
            new Test("keep_inventory_makes_no_grave", 40, GraveTests::keepInventoryMakesNoGrave),
            new Test("vanishing_items_vanish", 40, GraveTests::vanishingItemsVanish),
            new Test("carried_item_goes_to_grave", 40, GraveTests::carriedItemGoesToGrave),
            new Test("claim_puts_items_back", 40, GraveTests::claimPutsItemsBack),
            new Test("full_inventory_leaves_the_rest", 40, GraveTests::fullInventoryLeavesTheRest),
            new Test("owner_lock_keeps_others_out", 40, GraveTests::ownerLockKeepsOthersOut),
            new Test("preview_opens_and_claims", 40, GraveTests::previewOpensAndClaims),
            new Test("claim_by_number", 40, GraveTests::claimByNumber),
            new Test("cancelled_death_gives_items_back", 40, GraveTests::cancelledDeathGivesItemsBack),
            new Test("grave_avoids_blocks_and_prefers_dry_land", 40, GraveTests::graveAvoidsBlocksAndPrefersDryLand),
            new Test("void_death_lands_in_the_world", 40, GraveTests::voidDeathLandsInTheWorld),
            new Test("void_death_over_nothing_lands_at_the_bottom", 40, GraveTests::voidDeathOverNothingLandsAtTheBottom),
            new Test("end_void_death_lands_under_the_fall", 40, GraveTests::endVoidDeathLandsUnderTheFall),
            new Test("explosions_leave_graves_alone", 40, GraveTests::explosionsLeaveGravesAlone),
            new Test("grave_shows_owner_name", 40, GraveTests::graveShowsOwnerName),
            new Test("graves_survive_saving", 40, GraveTests::gravesSurviveSaving),
            new Test("mod_slots_round_trip", 40, GraveTests::modSlotsRoundTrip),
            new Test("lava_death_puts_grave_on_dry_land", 40, GraveTests::lavaDeathPutsGraveOnDryLand),
            new Test("dead_player_gets_nothing_from_the_grave", 40, GraveTests::deadPlayerGetsNothingFromTheGrave),
            new Test("crafting_grid_goes_to_grave", 40, GraveTests::craftingGridGoesToGrave),
            new Test("two_deaths_in_one_spot_make_two_graves", 40, GraveTests::twoDeathsInOneSpotMakeTwoGraves),
            new Test("error_during_death_keeps_items", 40, GraveTests::errorDuringDeathKeepsItems),
            new Test("slot_error_while_taking_does_not_copy", 40, GraveTests::slotErrorWhileTakingDoesNotCopy),
            new Test("slot_error_while_claiming_does_not_copy", 40, GraveTests::slotErrorWhileClaimingDoesNotCopy),
            new Test("grave_changes_are_saved", 40, GraveTests::graveChangesAreSaved),
            new Test("claim_opens_grave_nearby", 40, GraveTests::claimOpensGraveNearby),
            new Test("one_bad_grave_does_not_lose_the_others", 40, GraveTests::oneBadGraveDoesNotLoseTheOthers),
            new Test("odd_items_and_names_are_saved", 40, GraveTests::oddItemsAndNamesAreSaved),
            new Test("explosion_death_keeps_the_grave", 120, GraveTests::explosionDeathKeepsTheGrave),
            new Test("water_leaves_graves_alone", 80, GraveTests::waterLeavesGravesAlone),
            new Test("revive_items_are_found", 40, GraveTests::reviveItemsAreFound),
            new Test("error_during_death_keeps_experience", 40, GraveTests::errorDuringDeathKeepsExperience),
            new Test("drops_while_taking_go_to_the_grave", 40, GraveTests::dropsWhileTakingGoToTheGrave),
            new Test("slot_mod_that_drops_early", 40, GraveTests::slotModThatDropsEarly),
            new Test("grave_in_a_gone_dimension_can_be_claimed", 40, GraveTests::graveInAGoneDimensionCanBeClaimed),
            new Test("restore_removes_a_far_grave", 1200, GraveTests::restoreRemovesAFarGrave),
            new Test("leaving_saves_your_graves", 40, GraveTests::leavingSavesYourGraves));

    private SecondChanceGameTests() {}

    public static List<Test> all() { return TESTS; }

    /** The tests as 1.21.1's game test runner wants them. */
    public static java.util.Collection<net.minecraft.gametest.framework.TestFunction> functions() {
        return TESTS.stream().map(t -> new net.minecraft.gametest.framework.TestFunction("defaultBatch", SecondChance.MOD_ID + "." + t.name(),
                STRUCTURE.toString(), t.maxTicks(), 0L, true, t.body())).toList();
    }

    public static Test get(String name) {
        return TESTS.stream().filter(t -> t.name().equals(name)).findFirst()
                .orElseThrow(() -> new IllegalArgumentException("No test " + name));
    }
}
