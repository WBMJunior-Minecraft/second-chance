package io.github.wbmjunior.secondchance.waypoint;

import io.github.wbmjunior.secondchance.Config;
import io.github.wbmjunior.secondchance.SecondChance;
import io.github.wbmjunior.secondchance.grave.GraveRecord;
import io.github.wbmjunior.secondchance.grave.GraveStore;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.gamerules.GameRules;
import net.minecraft.world.waypoints.WaypointStyleAssets;
import net.minecraft.world.waypoints.WaypointStyleAsset;

/** Points each player's locator bar at their newest unclaimed grave in the dimension they are in. */
public final class GraveMarkers {
    public static final ResourceKey<WaypointStyleAsset> STYLE = ResourceKey.create(WaypointStyleAssets.ROOT_ID, SecondChance.id("grave"));
    private static final String KEY = SecondChance.MOD_ID + ":grave";

    private GraveMarkers() {}

    public static void update(ServerPlayer player) {
        GraveRecord newest = null;
        if (Config.locatorSkull && player.level().getGameRules().get(GameRules.LOCATOR_BAR)) {
            for (GraveRecord r : GraveStore.of(player.level().getServer()).ofOwner(player.getUUID())) {
                if (r.dimension.equals(player.level().dimension())) {
                    newest = r;
                    break;
                }
            }
        }
        if (newest == null) {
            PrivateWaypoints.clear(player, KEY);
        } else {
            PrivateWaypoints.set(player, KEY, new PrivateWaypoints.Marker(newest.id, newest.dimension, newest.pos, STYLE, 0xFFFFFF));
        }
    }

    /** Updates every online owner of the grave (after it moved, emptied or was removed). */
    public static void updateOwner(net.minecraft.server.MinecraftServer server, GraveRecord r) {
        ServerPlayer owner = server.getPlayerList().getPlayer(r.owner);
        if (owner != null) update(owner);
    }
}
