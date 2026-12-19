package com.oxevy.bundle.mixin.client.ping;

import com.oxevy.bundle.client.gui.WheelOverlay;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.KeyboardHandler;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import net.minecraft.client.input.KeyEvent;

@Mixin(KeyboardHandler.class)
public class MixinPingWheelKeys {
    @Inject(method = "keyPress", at = @At("HEAD"), cancellable = true)
    private void oxevybundle$escapeWheel(long window, int action, KeyEvent event, CallbackInfo ci) {
        if (action == 1 && event.key() == InputConstants.KEY_ESCAPE && WheelOverlay.consumeEscape()) ci.cancel();
    }
}
