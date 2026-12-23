package io.github.wbmjunior.secondchance.waypoint;

import io.github.wbmjunior.secondchance.Config;
import io.github.wbmjunior.secondchance.SecondChance;
import io.github.wbmjunior.secondchance.grave.GraveRecord;
import io.github.wbmjunior.secondchance.grave.GraveStore;
import net.minecraft.server.level.ServerPlayer;

/** Points the skull above each player's hotbar at their newest unclaimed grave in the dimension they are in. */
public final class GraveMarkers {
    private static final String KEY = SecondChance.MOD_ID + ":grave";

    private GraveMarkers() {}

    public static void update(ServerPlayer player) {
        GraveRecord newest = null;
        if (Config.locatorSkull) {
            for (GraveRecord r : GraveStore.of(player.server).ofOwner(player.getUUID())) {
                if (r.dimension.equals(player.level().dimension())) {
                    newest = r;
                    break;
                }
            }
        }
        if (newest == null) {
            PrivateWaypoints.clear(player, KEY);
        } else {
            PrivateWaypoints.set(player, KEY, new PrivateWaypoints.Marker(newest.id, newest.dimension, newest.pos));
        }
    }

    /** Updates every online owner of the grave (after it moved, emptied or was removed). */
    public static void updateOwner(net.minecraft.server.MinecraftServer server, GraveRecord r) {
        ServerPlayer owner = server.getPlayerList().getPlayer(r.owner);
        if (owner != null) update(owner);
    }
}
