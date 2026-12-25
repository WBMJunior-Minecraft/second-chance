package io.github.wbmjunior.secondchance.fabric.gametest;

import io.github.wbmjunior.secondchance.gametest.SecondChanceGameTests;
import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;

/** Fabric wrappers for the shared tests in SecondChanceGameTests: one method per test. */
public class SecondChanceFabricGameTests {
    static {
        ServerLivingEntityEvents.ALLOW_DEATH.register((entity, source, amount) ->
                !(entity instanceof ServerPlayer player && SecondChanceGameTests.reviver.test(player)));
    }

    @GameTest(structure = "second_chance:empty", maxTicks = 40)
    public void deathMakesGrave(GameTestHelper helper) {
        SecondChanceGameTests.get("death_makes_grave").run(helper);
    }

    @GameTest(structure = "second_chance:empty", maxTicks = 40)
    public void survivalDeathMakesGrave(GameTestHelper helper) {
        SecondChanceGameTests.get("survival_death_makes_grave").run(helper);
    }

    @GameTest(structure = "second_chance:empty", maxTicks = 40)
    public void keepInventoryMakesNoGrave(GameTestHelper helper) {
        SecondChanceGameTests.get("keep_inventory_makes_no_grave").run(helper);
    }

    @GameTest(structure = "second_chance:empty", maxTicks = 40)
    public void vanishingItemsVanish(GameTestHelper helper) {
        SecondChanceGameTests.get("vanishing_items_vanish").run(helper);
    }

    @GameTest(structure = "second_chance:empty", maxTicks = 40)
    public void carriedItemGoesToGrave(GameTestHelper helper) {
        SecondChanceGameTests.get("carried_item_goes_to_grave").run(helper);
    }

    @GameTest(structure = "second_chance:empty", maxTicks = 40)
    public void claimPutsItemsBack(GameTestHelper helper) {
        SecondChanceGameTests.get("claim_puts_items_back").run(helper);
    }

    @GameTest(structure = "second_chance:empty", maxTicks = 40)
    public void fullInventoryLeavesTheRest(GameTestHelper helper) {
        SecondChanceGameTests.get("full_inventory_leaves_the_rest").run(helper);
    }

    @GameTest(structure = "second_chance:empty", maxTicks = 40)
    public void ownerLockKeepsOthersOut(GameTestHelper helper) {
        SecondChanceGameTests.get("owner_lock_keeps_others_out").run(helper);
    }

    @GameTest(structure = "second_chance:empty", maxTicks = 40)
    public void previewOpensAndClaims(GameTestHelper helper) {
        SecondChanceGameTests.get("preview_opens_and_claims").run(helper);
    }

    @GameTest(structure = "second_chance:empty", maxTicks = 40)
    public void cancelledDeathGivesItemsBack(GameTestHelper helper) {
        SecondChanceGameTests.get("cancelled_death_gives_items_back").run(helper);
    }

    @GameTest(structure = "second_chance:empty", maxTicks = 40)
    public void graveAvoidsBlocksAndPrefersDryLand(GameTestHelper helper) {
        SecondChanceGameTests.get("grave_avoids_blocks_and_prefers_dry_land").run(helper);
    }

    @GameTest(structure = "second_chance:empty", maxTicks = 40)
    public void voidDeathLandsInTheWorld(GameTestHelper helper) {
        SecondChanceGameTests.get("void_death_lands_in_the_world").run(helper);
    }

    @GameTest(structure = "second_chance:empty", maxTicks = 40)
    public void voidDeathOverNothingLandsAtTheBottom(GameTestHelper helper) {
        SecondChanceGameTests.get("void_death_over_nothing_lands_at_the_bottom").run(helper);
    }

    @GameTest(structure = "second_chance:empty", maxTicks = 40)
    public void endVoidDeathLandsUnderTheFall(GameTestHelper helper) {
        SecondChanceGameTests.get("end_void_death_lands_under_the_fall").run(helper);
    }

    @GameTest(structure = "second_chance:empty", maxTicks = 40)
    public void explosionsLeaveGravesAlone(GameTestHelper helper) {
        SecondChanceGameTests.get("explosions_leave_graves_alone").run(helper);
    }

    @GameTest(structure = "second_chance:empty", maxTicks = 40)
    public void graveShowsOwnerName(GameTestHelper helper) {
        SecondChanceGameTests.get("grave_shows_owner_name").run(helper);
    }

    @GameTest(structure = "second_chance:empty", maxTicks = 40)
    public void claimByNumber(GameTestHelper helper) {
        SecondChanceGameTests.get("claim_by_number").run(helper);
    }

    @GameTest(structure = "second_chance:empty", maxTicks = 40)
    public void gravesSurviveSaving(GameTestHelper helper) {
        SecondChanceGameTests.get("graves_survive_saving").run(helper);
    }

    @GameTest(structure = "second_chance:empty", maxTicks = 40)
    public void modSlotsRoundTrip(GameTestHelper helper) {
        SecondChanceGameTests.get("mod_slots_round_trip").run(helper);
    }

    @GameTest(structure = "second_chance:empty", maxTicks = 40)
    public void lavaDeathPutsGraveOnDryLand(GameTestHelper helper) {
        SecondChanceGameTests.get("lava_death_puts_grave_on_dry_land").run(helper);
    }

    @GameTest(structure = "second_chance:empty", maxTicks = 40)
    public void deadPlayerGetsNothingFromTheGrave(GameTestHelper helper) {
        SecondChanceGameTests.get("dead_player_gets_nothing_from_the_grave").run(helper);
    }

    @GameTest(structure = "second_chance:empty", maxTicks = 40)
    public void craftingGridGoesToGrave(GameTestHelper helper) {
        SecondChanceGameTests.get("crafting_grid_goes_to_grave").run(helper);
    }

    @GameTest(structure = "second_chance:empty", maxTicks = 40)
    public void twoDeathsInOneSpotMakeTwoGraves(GameTestHelper helper) {
        SecondChanceGameTests.get("two_deaths_in_one_spot_make_two_graves").run(helper);
    }

    @GameTest(structure = "second_chance:empty", maxTicks = 40)
    public void errorDuringDeathKeepsItems(GameTestHelper helper) {
        SecondChanceGameTests.get("error_during_death_keeps_items").run(helper);
    }

    @GameTest(structure = "second_chance:empty", maxTicks = 40)
    public void slotErrorWhileTakingDoesNotCopy(GameTestHelper helper) {
        SecondChanceGameTests.get("slot_error_while_taking_does_not_copy").run(helper);
    }

    @GameTest(structure = "second_chance:empty", maxTicks = 40)
    public void slotErrorWhileClaimingDoesNotCopy(GameTestHelper helper) {
        SecondChanceGameTests.get("slot_error_while_claiming_does_not_copy").run(helper);
    }

    @GameTest(structure = "second_chance:empty", maxTicks = 40)
    public void graveChangesAreSaved(GameTestHelper helper) {
        SecondChanceGameTests.get("grave_changes_are_saved").run(helper);
    }

    @GameTest(structure = "second_chance:empty", maxTicks = 40)
    public void claimOpensGraveNearby(GameTestHelper helper) {
        SecondChanceGameTests.get("claim_opens_grave_nearby").run(helper);
    }

    @GameTest(structure = "second_chance:empty", maxTicks = 120)
    public void explosionDeathKeepsTheGrave(GameTestHelper helper) {
        SecondChanceGameTests.get("explosion_death_keeps_the_grave").run(helper);
    }

    @GameTest(structure = "second_chance:empty", maxTicks = 80)
    public void waterLeavesGravesAlone(GameTestHelper helper) {
        SecondChanceGameTests.get("water_leaves_graves_alone").run(helper);
    }

    @GameTest(structure = "second_chance:empty", maxTicks = 40)
    public void reviveItemsAreFound(GameTestHelper helper) {
        SecondChanceGameTests.get("revive_items_are_found").run(helper);
    }

    @GameTest(structure = "second_chance:empty", maxTicks = 40)
    public void errorDuringDeathKeepsExperience(GameTestHelper helper) {
        SecondChanceGameTests.get("error_during_death_keeps_experience").run(helper);
    }

    @GameTest(structure = "second_chance:empty", maxTicks = 40)
    public void dropsWhileTakingGoToTheGrave(GameTestHelper helper) {
        SecondChanceGameTests.get("drops_while_taking_go_to_the_grave").run(helper);
    }

    @GameTest(structure = "second_chance:empty", maxTicks = 40)
    public void slotModThatDropsEarly(GameTestHelper helper) {
        SecondChanceGameTests.get("slot_mod_that_drops_early").run(helper);
    }

    @GameTest(structure = "second_chance:empty", maxTicks = 40)
    public void graveInAGoneDimensionCanBeClaimed(GameTestHelper helper) {
        SecondChanceGameTests.get("grave_in_a_gone_dimension_can_be_claimed").run(helper);
    }

    @GameTest(structure = "second_chance:empty", maxTicks = 1200)
    public void restoreRemovesAFarGrave(GameTestHelper helper) {
        SecondChanceGameTests.get("restore_removes_a_far_grave").run(helper);
    }

    @GameTest(structure = "second_chance:empty", maxTicks = 40)
    public void leavingSavesYourGraves(GameTestHelper helper) {
        SecondChanceGameTests.get("leaving_saves_your_graves").run(helper);
    }

    @GameTest(structure = "second_chance:empty", maxTicks = 40)
    public void oneBadGraveDoesNotLoseTheOthers(GameTestHelper helper) {
        SecondChanceGameTests.get("one_bad_grave_does_not_lose_the_others").run(helper);
    }

    @GameTest(structure = "second_chance:empty", maxTicks = 40)
    public void oddItemsAndNamesAreSaved(GameTestHelper helper) {
        SecondChanceGameTests.get("odd_items_and_names_are_saved").run(helper);
    }
}
