package com.oxevy.bundle.mixin.client;

import net.minecraft.client.MouseHandler;
import com.oxevy.bundle.client.gui.PauseMenuPanel;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import net.minecraft.client.input.MouseButtonInfo;

/**
 * Tracks the mouse buttons while a screen is open, which MouseHandler.isLeftPressed doesn't, for dragging the
 * vanilla pause menu's player preview.
 */
@Mixin(MouseHandler.class)
public class MixinMouseHandler {
    @Inject(method = "onButton", at = @At("HEAD"))
    private void oxevybundle$trackButton(long window, MouseButtonInfo button, int action, CallbackInfo ci) {
        PauseMenuPanel.onMouseButton(button.button(), action);
    }
}
