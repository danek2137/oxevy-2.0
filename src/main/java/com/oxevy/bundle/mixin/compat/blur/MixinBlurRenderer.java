package com.oxevy.bundle.mixin.compat.blur;

import org.polyfrost.compose.minecraft.screen.ComposeScreen;
import com.oxevy.bundle.client.lobby.LobbyScene;
import com.oxevy.bundle.client.utils.ClientPlatform;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Pseudo
@Mixin(targets = "eu.midnightdust.blur.BlurRenderer", remap = false)
public class MixinBlurRenderer {
    @Inject(method = "shouldBlur", at = @At("HEAD"), cancellable = true, remap = false, require = 0, expect = 0)
    private static void oxevybundle$keepOwnScreensSharp(CallbackInfoReturnable<Boolean> cir) {
        if (LobbyScene.showing() || ClientPlatform.INSTANCE.currentScreen() instanceof ComposeScreen) cir.setReturnValue(false);
    }
}
