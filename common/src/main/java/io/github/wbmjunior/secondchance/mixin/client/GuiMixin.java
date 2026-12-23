package io.github.wbmjunior.secondchance.mixin.client;

import io.github.wbmjunior.secondchance.client.MarkerBar;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.gui.Gui;
import net.minecraft.client.gui.GuiGraphics;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Draws the grave skull right after the experience level, so it is hidden with the rest of the HUD (F1) too. */
@Mixin(Gui.class)
abstract class GuiMixin {
    @Inject(method = "renderExperienceLevel", at = @At("TAIL"))
    private void secondChance$markers(GuiGraphics graphics, DeltaTracker delta, CallbackInfo ci) {
        MarkerBar.render(graphics);
    }
}
