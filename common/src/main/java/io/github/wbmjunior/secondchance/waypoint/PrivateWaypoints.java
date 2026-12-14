package io.github.wbmjunior.secondchance.waypoint;

import net.minecraft.core.BlockPos;
import net.minecraft.network.protocol.game.ClientboundTrackedWaypointPacket;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.Level;
import net.minecraft.world.waypoints.Waypoint;
import net.minecraft.world.waypoints.WaypointStyleAsset;

import java.util.HashMap;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

/**
 * Locator-bar markers that only one player sees, pinned to a block in one dimension. A marker is shown while the
 * player is in its dimension and hidden otherwise. Reusable: anything that wants "point this player at that block"
 * calls {@link #set} and {@link #clear}, and the loader glue calls {@link #refresh} on login, respawn and dimension
 * change and {@link #forget} on logout.
 */
public final class PrivateWaypoints {
    public record Marker(UUID id, ResourceKey<Level> dimension, BlockPos pos, ResourceKey<WaypointStyleAsset> style, int rgb) {}

    private static final class State {
        final Map<String, Marker> wanted = new HashMap<>();
        final Map<String, Marker> shown = new HashMap<>();
    }

    private static final Map<UUID, State> PLAYERS = new HashMap<>();

    private PrivateWaypoints() {}

    /** Sets (or moves) the player's marker under {@code key}. */
    public static void set(ServerPlayer player, String key, Marker marker) {
        PLAYERS.computeIfAbsent(player.getUUID(), u -> new State()).wanted.put(key, marker);
        refresh(player);
    }

    public static void clear(ServerPlayer player, String key) {
        State s = PLAYERS.get(player.getUUID());
        if (s == null) return;
        s.wanted.remove(key);
        refresh(player);
    }

    public static Marker get(ServerPlayer player, String key) {
        State s = PLAYERS.get(player.getUUID());
        return s == null ? null : s.wanted.get(key);
    }

    /** Makes what the player's client shows match what is wanted for the player's current dimension. */
    public static void refresh(ServerPlayer player) {
        State s = PLAYERS.get(player.getUUID());
        if (s == null) return;
        ResourceKey<Level> here = player.level().dimension();
        for (String key : Map.copyOf(s.shown).keySet()) {
            Marker shown = s.shown.get(key);
            Marker want = s.wanted.get(key);
            if (want == null || !want.equals(shown) || !shown.dimension().equals(here)) {
                player.connection.send(ClientboundTrackedWaypointPacket.removeWaypoint(shown.id()));
                s.shown.remove(key);
            }
        }
        for (Map.Entry<String, Marker> e : s.wanted.entrySet()) {
            Marker m = e.getValue();
            if (!m.dimension().equals(here) || s.shown.containsKey(e.getKey())) continue;
            Waypoint.Icon icon = new Waypoint.Icon();
            icon.style = m.style();
            icon.color = Optional.of(m.rgb());
            player.connection.send(ClientboundTrackedWaypointPacket.addWaypointPosition(m.id(), icon, m.pos()));
            s.shown.put(e.getKey(), m);
        }
    }

    /** After a respawn or login the client may have dropped what it had; send everything again. */
    public static void resend(ServerPlayer player) {
        State s = PLAYERS.get(player.getUUID());
        if (s == null) return;
        for (Marker m : s.shown.values()) player.connection.send(ClientboundTrackedWaypointPacket.removeWaypoint(m.id()));
        s.shown.clear();
        refresh(player);
    }

    public static void forget(UUID player) {
        PLAYERS.remove(player);
    }
}
