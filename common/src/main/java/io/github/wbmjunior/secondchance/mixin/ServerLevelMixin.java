package io.github.wbmjunior.secondchance.mixin;

import io.github.wbmjunior.secondchance.capture.DeathCapture;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Catches items spawned while a player's death drops are being made, so they go in the grave instead. */
@Mixin(ServerLevel.class)
abstract class ServerLevelMixin {
    @Inject(method = "addFreshEntity", at = @At("HEAD"), cancellable = true)
    private void secondChance$catchDeathDrop(Entity entity, CallbackInfoReturnable<Boolean> cir) {
        if (DeathCapture.catchEntity((ServerLevel) (Object) this, entity)) cir.setReturnValue(false);
    }
}
