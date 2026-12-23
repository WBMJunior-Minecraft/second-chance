package io.github.wbmjunior.secondchance.waypoint;

import io.github.wbmjunior.secondchance.net.MarkerPayload;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.Level;

import java.util.HashMap;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.function.BiConsumer;

/**
 * Markers above the hotbar that only one player sees (26.x puts them on the locator bar), pinned to a block in one dimension. A marker is shown while the
 * player is in its dimension and hidden otherwise. Reusable: anything that wants "point this player at that block"
 * calls {@link #set} and {@link #clear}, and the loader glue calls {@link #refresh} on login, respawn and dimension
 * change and {@link #forget} on logout.
 */
public final class PrivateWaypoints {
    public record Marker(UUID id, ResourceKey<Level> dimension, BlockPos pos) {}

    private static final class State {
        final Map<String, Marker> wanted = new HashMap<>();
        final Map<String, Marker> shown = new HashMap<>();
    }

    private static final Map<UUID, State> PLAYERS = new HashMap<>();

    /** Sends a payload to a player whose game knows it. Set by each loader. */
    public static BiConsumer<ServerPlayer, MarkerPayload> sender = (player, payload) -> {};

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
                sender.accept(player, new MarkerPayload(shown.id(), Optional.empty()));
                s.shown.remove(key);
            }
        }
        for (Map.Entry<String, Marker> e : s.wanted.entrySet()) {
            Marker m = e.getValue();
            if (!m.dimension().equals(here) || s.shown.containsKey(e.getKey())) continue;
            sender.accept(player, new MarkerPayload(m.id(), Optional.of(m.pos())));
            s.shown.put(e.getKey(), m);
        }
    }

    /** After a respawn or login the client may have dropped what it had; send everything again. */
    public static void resend(ServerPlayer player) {
        State s = PLAYERS.get(player.getUUID());
        if (s == null) return;
        for (Marker m : s.shown.values()) sender.accept(player, new MarkerPayload(m.id(), Optional.empty()));
        s.shown.clear();
        refresh(player);
    }

    public static void forget(UUID player) {
        PLAYERS.remove(player);
    }
}
