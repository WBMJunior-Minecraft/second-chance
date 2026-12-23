package io.github.wbmjunior.secondchance.mixin;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import io.github.wbmjunior.secondchance.capture.DeathCapture;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ServerPlayer.class)
abstract class ServerPlayerMixin {
    /**
     * If anything throws inside die() (another mod's death handler, for example), the RETURN hook below never runs.
     * This makes sure the items taken at the start still end up in a grave, or back with the player.
     */
    @WrapMethod(method = "die")
    private void secondChance$guard(DamageSource source, Operation<Void> original) {
        try {
            original.call(source);
        } finally {
            DeathCapture.afterDie((ServerPlayer) (Object) this);
        }
    }

    @Inject(method = "die", at = @At("HEAD"))
    private void secondChance$begin(DamageSource source, CallbackInfo ci) {
        DeathCapture.begin((ServerPlayer) (Object) this, source);
    }

    @Inject(method = "die", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/server/level/ServerPlayer;dropAllDeathLoot(Lnet/minecraft/server/level/ServerLevel;Lnet/minecraft/world/damagesource/DamageSource;)V"))
    private void secondChance$commit(DamageSource source, CallbackInfo ci) {
        DeathCapture.commit((ServerPlayer) (Object) this);
    }

    @Inject(method = "die", at = @At(value = "INVOKE", shift = At.Shift.AFTER,
            target = "Lnet/minecraft/server/level/ServerPlayer;dropAllDeathLoot(Lnet/minecraft/server/level/ServerLevel;Lnet/minecraft/world/damagesource/DamageSource;)V"))
    private void secondChance$endDrops(DamageSource source, CallbackInfo ci) {
        DeathCapture.endDrops((ServerPlayer) (Object) this);
    }

    @Inject(method = "die", at = @At("RETURN"))
    private void secondChance$finish(DamageSource source, CallbackInfo ci) {
        DeathCapture.finish((ServerPlayer) (Object) this);
    }
}
