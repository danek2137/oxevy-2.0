package com.oxevy.bundle.mixin.client;

import net.minecraft.client.KeyboardHandler;
import com.oxevy.bundle.client.gui.screens.settings.KeyBindsPlatform;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(KeyboardHandler.class)
public class MixinKeyBindCaptureChar {
    //? if >= 26.3 {
    /*
    // 26.1+ blocks char capture through KeyBindsPlatform's allowCharType event, not this mixin.
    *///?} else {
    @Inject(method = "charTyped", at = @At("HEAD"), cancellable = true)
    private void oxevybundle$blockCaptureChar(CallbackInfo ci) {
        if (KeyBindsPlatform.blockChar()) ci.cancel();
    }
    //?}
}
