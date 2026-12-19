package com.oxevy.bundle.mixin.client.ping;

import com.oxevy.bundle.client.gui.WheelOverlay;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

import net.minecraft.client.MouseHandler;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import net.minecraft.client.input.MouseButtonInfo;

@Mixin(MouseHandler.class)
public class MixinPingWheelMouse {
    @Shadow
    private double accumulatedDX;

    @Shadow
    private double accumulatedDY;

    @Inject(method = "turnPlayer", at = @At("HEAD"), cancellable = true)
    private void oxevybundle$steerWheel(double movementTime, CallbackInfo ci) {
        if (!WheelOverlay.consumeLook(accumulatedDX, accumulatedDY)) return;
        accumulatedDX = 0.0;
        accumulatedDY = 0.0;
        ci.cancel();
    }

    @Inject(method = "onScroll", at = @At("HEAD"), cancellable = true)
    private void oxevybundle$scrollWheel(long window, double xOffset, double yOffset, CallbackInfo ci) {
        if (WheelOverlay.consumeScroll(yOffset)) ci.cancel();
    }

    @Inject(method = "onButton", at = @At("HEAD"), cancellable = true)
    private void oxevybundle$clickWheel(long window, MouseButtonInfo button, int action, CallbackInfo ci) {
        if (WheelOverlay.consumeButton(button.button(), action == 1)) ci.cancel();
    }
}
