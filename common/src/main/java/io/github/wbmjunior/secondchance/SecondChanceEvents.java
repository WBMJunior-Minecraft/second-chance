package io.github.wbmjunior.secondchance;

import io.github.wbmjunior.secondchance.grave.GravePlacer;
import io.github.wbmjunior.secondchance.grave.GraveService;
import io.github.wbmjunior.secondchance.waypoint.GraveMarkers;
import io.github.wbmjunior.secondchance.waypoint.PrivateWaypoints;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/** Loader-neutral event handlers; each loader forwards its events here. */
public final class SecondChanceEvents {
    /** Other mods that also keep items on death. Second Chance takes the items first, so these find nothing to save. */
    private static final Map<String, String> OTHER_GRAVE_MODS = Map.of(
            "gravestone", "Gravestone Mod",
            "gravestones", "Gravestones",
            "yigd", "You're in Grave Danger",
            "forgottengraves", "Forgotten Graves",
            "tombstone", "Corail Tombstone",
            "corpse", "Corpse",
            "universal_graves", "Universal Graves");

    private static List<String> otherGraveMods = List.of();

    private SecondChanceEvents() {}

    public static void serverStarted(MinecraftServer server) {
        List<String> found = new ArrayList<>();
        OTHER_GRAVE_MODS.forEach((id, name) -> {
            if (SecondChance.isModLoaded(id)) found.add(name);
        });
        otherGraveMods = List.copyOf(found);
        if (!found.isEmpty()) {
            SecondChance.LOG.warn("Other grave mods are installed ({}). Second Chance takes items first, so they will find nothing; "
                    + "consider removing them.", String.join(", ", found));
        }
    }

    public static void serverTick(MinecraftServer server) {
        if (server.getTickCount() % 20 != 0) return;
        for (ServerPlayer player : server.getPlayerList().getPlayers()) GravePlacer.trackSafeSpot(player);
    }

    public static void playerJoined(ServerPlayer player) {
        PrivateWaypoints.resend(player);
        GraveMarkers.update(player);
        if (!otherGraveMods.isEmpty() && GraveService.isOp(player)) {
            player.sendSystemMessage(Component.translatable("second_chance.other_mods", String.join(", ", otherGraveMods)).withStyle(ChatFormatting.YELLOW));
        }
    }

    public static void playerRespawned(ServerPlayer player) {
        PrivateWaypoints.resend(player);
        GraveService.onRespawn(player);
    }

    public static void playerChangedDimension(ServerPlayer player) {
        GraveMarkers.update(player);
    }

    public static void playerLeft(ServerPlayer player) {
        PrivateWaypoints.forget(player.getUUID());
        GravePlacer.forget(player.getUUID());
    }
}
