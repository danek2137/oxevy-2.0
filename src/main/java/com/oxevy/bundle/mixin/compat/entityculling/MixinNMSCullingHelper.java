package com.oxevy.bundle.mixin.compat.entityculling;

import com.oxevy.bundle.api.lobby.LobbyApi;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Pseudo
@Mixin(targets = {"dev.tr7zw.entityculling.NMSCullingHelper", "dev.tr7zw.entityculling.util.NMSCullingHelper"}, remap = false)
public class MixinNMSCullingHelper {
    @Inject(method = "ignoresCulling", at = @At("HEAD"), cancellable = true, remap = false, require = 0, expect = 0)
    private static void oxevybundle$keepLobbyEntities(CallbackInfoReturnable<Boolean> cir) {
        if (LobbyApi.isRendering()) cir.setReturnValue(true);
    }
}
