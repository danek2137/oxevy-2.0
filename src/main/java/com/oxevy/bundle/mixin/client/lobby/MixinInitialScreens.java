package com.oxevy.bundle.mixin.client.lobby;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import net.minecraft.client.gui.screens.Overlay;
import com.oxevy.bundle.client.gui.lobbyshell.StartupAccessibility;
import com.oxevy.bundle.client.lobby.StartupOverlay;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

//? if >= 26.3 {
/*import net.minecraft.client.gui.Gui;

@Mixin(Gui.class)
public class MixinInitialScreens {
    @ModifyExpressionValue(method = "addInitialScreens", at = @At(value = "FIELD", target = "Lnet/minecraft/client/Options;onboardAccessibility:Z"))
    private boolean oxevybundle$keepAccessibilityOnCard(boolean pending) {
        return pending && !StartupAccessibility.replacesVanilla();
    }

    @Inject(method = "setOverlay", at = @At("HEAD"), cancellable = true)
    private void oxevybundle$keepStartupOverlay(Overlay overlay, CallbackInfo ci) {
        if (overlay == null && StartupOverlay.holdsOverlay()) ci.cancel();
    }
}
*///?} else {
import net.minecraft.client.Minecraft;

@Mixin(Minecraft.class)
public class MixinInitialScreens {
    @ModifyExpressionValue(method = "addInitialScreens", at = @At(value = "FIELD", target = "Lnet/minecraft/client/Options;onboardAccessibility:Z"))
    private boolean oxevybundle$keepAccessibilityOnCard(boolean pending) {
        return pending && !StartupAccessibility.replacesVanilla();
    }

    @Inject(method = "setOverlay", at = @At("HEAD"), cancellable = true)
    private void oxevybundle$keepStartupOverlay(Overlay overlay, CallbackInfo ci) {
        if (overlay == null && StartupOverlay.holdsOverlay()) ci.cancel();
    }
}
//?}
