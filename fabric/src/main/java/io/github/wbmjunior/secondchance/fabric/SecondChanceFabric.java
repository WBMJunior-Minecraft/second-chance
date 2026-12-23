package io.github.wbmjunior.secondchance.fabric;

import io.github.wbmjunior.secondchance.ModContent;
import io.github.wbmjunior.secondchance.SecondChance;
import io.github.wbmjunior.secondchance.SecondChanceEvents;
import io.github.wbmjunior.secondchance.command.SecondChanceCommand;
import io.github.wbmjunior.secondchance.grave.GraveBlockEntity;
import io.github.wbmjunior.secondchance.net.MarkerPayload;
import io.github.wbmjunior.secondchance.waypoint.PrivateWaypoints;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.fabricmc.fabric.api.entity.event.v1.ServerEntityWorldChangeEvents;
import net.fabricmc.fabric.api.entity.event.v1.ServerPlayerEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.level.block.entity.BlockEntityType;

/** Fabric entry point: registers the grave and forwards Fabric events to the shared handlers. */
public final class SecondChanceFabric implements ModInitializer {
    @Override
    public void onInitialize() {
        FabricLoader loader = FabricLoader.getInstance();
        SecondChance.init(loader.getConfigDir(), loader::isModLoaded);

        Registry.register(BuiltInRegistries.BLOCK, ModContent.GRAVE_ID, ModContent.makeGrave());
        Registry.register(BuiltInRegistries.BLOCK_ENTITY_TYPE, ModContent.GRAVE_ID, ModContent.graveEntity(BlockEntityType.Builder.of(GraveBlockEntity::new, SecondChance.GRAVE).build(null)));

        PayloadTypeRegistry.playS2C().register(MarkerPayload.TYPE, MarkerPayload.CODEC);
        PrivateWaypoints.sender = ServerPlayNetworking::send;

        CommandRegistrationCallback.EVENT.register((dispatcher, context, selection) -> SecondChanceCommand.register(dispatcher));
        ServerLifecycleEvents.SERVER_STARTED.register(SecondChanceEvents::serverStarted);
        ServerPlayConnectionEvents.JOIN.register((handler, sender, server) -> SecondChanceEvents.playerJoined(handler.player));
        ServerPlayConnectionEvents.DISCONNECT.register((handler, server) -> SecondChanceEvents.playerLeft(handler.player));
        ServerPlayerEvents.AFTER_RESPAWN.register((oldPlayer, newPlayer, alive) -> SecondChanceEvents.playerRespawned(newPlayer));
        ServerEntityWorldChangeEvents.AFTER_PLAYER_CHANGE_WORLD.register((player, from, to) -> SecondChanceEvents.playerChangedDimension(player));
    }
}
