package io.github.wbmjunior.secondchance.mixin;

import io.github.wbmjunior.secondchance.grave.GraveStore;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.players.PlayerList;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Keeps the file of graves in step with the players' own files. */
@Mixin(PlayerList.class)
abstract class PlayerListMixin {
    @Inject(method = "save", at = @At("TAIL"))
    private void secondChance$saveGraves(ServerPlayer player, CallbackInfo ci) {
        GraveStore.playerSaved(player);
    }
}
