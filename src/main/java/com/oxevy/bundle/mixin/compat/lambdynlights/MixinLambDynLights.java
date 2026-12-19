package com.oxevy.bundle.mixin.compat.lambdynlights;

import net.minecraft.client.Minecraft;
import com.oxevy.bundle.api.lobby.LobbyApi;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Pseudo
@Mixin(targets = "dev.lambdaurora.lambdynlights.LambDynLights", remap = false)
public class MixinLambDynLights {
    @Inject(method = "onEndLevelTick", at = @At("HEAD"), cancellable = true, remap = false, require = 0, expect = 0)
    private void oxevybundle$skipLobbyTick(CallbackInfo ci) {
        if (oxevybundle$outsideWorld()) ci.cancel();
    }

    @Inject(method = "addLightSource", at = @At("HEAD"), cancellable = true, remap = false, require = 0, expect = 0)
    private void oxevybundle$skipLobbySource(CallbackInfo ci) {
        if (oxevybundle$outsideWorld()) ci.cancel();
    }

    @Inject(method = "getDynamicLightLevel", at = @At("HEAD"), cancellable = true, remap = false, require = 0, expect = 0)
    private void oxevybundle$noLobbyLight(CallbackInfoReturnable<Double> cir) {
        if (oxevybundle$outsideWorld()) cir.setReturnValue(0.0);
    }

    @Unique
    private static boolean oxevybundle$outsideWorld() {
        return LobbyApi.isRendering() || Minecraft.getInstance().level == null;
    }
}
