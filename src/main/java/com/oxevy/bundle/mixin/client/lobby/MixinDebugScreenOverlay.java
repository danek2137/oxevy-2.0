package com.oxevy.bundle.mixin.client.lobby;

import net.minecraft.client.gui.components.DebugScreenOverlay;
import org.spongepowered.asm.mixin.Mixin;

// 26.3 folded the debug overlay into extractRenderState; there is no crosshair hook left.
//? if >= 26.3 {
/*@Mixin(DebugScreenOverlay.class)
public class MixinDebugScreenOverlay {
}
*///?} else {
import com.oxevy.bundle.client.lobby.LobbyScene;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(DebugScreenOverlay.class)
public class MixinDebugScreenOverlay {
    @Inject(method = "render3dCrosshair", at = @At("HEAD"), cancellable = true)
    private void oxevybundle$hideLobbyCrosshair(CallbackInfo ci) {
        if (LobbyScene.terrainActive()) ci.cancel();
    }
}
//?}
