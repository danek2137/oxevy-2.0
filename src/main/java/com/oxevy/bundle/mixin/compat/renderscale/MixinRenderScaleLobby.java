package com.oxevy.bundle.mixin.compat.renderscale;

import com.oxevy.bundle.client.lobby.LobbyScene;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Pseudo
@Mixin(targets = "dev.zelo.renderscale.RenderScale", remap = false)
public abstract class MixinRenderScaleLobby {
    @Unique private boolean oxevybundle$lobbyNative;
    @Unique private boolean oxevybundle$targetReady;
    @Unique private boolean oxevybundle$skippedScale;

    @Shadow public abstract void resizeRenderTarget();

    @Inject(method = "getRenderScaleFactor", at = @At("HEAD"), cancellable = true, require = 0)
    private void oxevybundle$nativeLobby(CallbackInfoReturnable<Double> cir) {
        if (LobbyScene.showing()) cir.setReturnValue(1.0);
    }

    @Inject(method = "setShouldScale", at = @At("HEAD"), cancellable = true, require = 0)
    private void oxevybundle$keepLobbyTarget(boolean shouldScale, CallbackInfo ci) {
        if (shouldScale) {
            oxevybundle$skippedScale = oxevybundle$targetReady && LobbyScene.showing();
            oxevybundle$targetReady = true;
            if (oxevybundle$skippedScale) ci.cancel();
        } else if (oxevybundle$skippedScale) {
            oxevybundle$skippedScale = false;
            ci.cancel();
        }
    }

    @Inject(method = "updateDynamicScale", at = @At("RETURN"), require = 0)
    private void oxevybundle$resizeForLobby(CallbackInfo ci) {
        boolean lobby = LobbyScene.showing();
        if (lobby == oxevybundle$lobbyNative) return;
        oxevybundle$lobbyNative = lobby;
        resizeRenderTarget();
    }
}
