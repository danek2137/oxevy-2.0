package com.oxevy.bundle.mixin.client;

import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.MouseHandler;
import com.oxevy.bundle.client.gui.ClientWatermark;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import net.minecraft.client.input.MouseButtonInfo;

@Mixin(MouseHandler.class)
public class MixinWatermarkMouse {
    @Inject(method = "onButton", at = @At("HEAD"), cancellable = true)
    private void oxevybundle$dragWatermark(long window, MouseButtonInfo button, int action, CallbackInfo ci) {
        if (button.button() != InputConstants.MOUSE_BUTTON_LEFT) return;
        if (action == 1 ? ClientWatermark.onPress() : action == 0 && ClientWatermark.onRelease()) ci.cancel();
    }
}
