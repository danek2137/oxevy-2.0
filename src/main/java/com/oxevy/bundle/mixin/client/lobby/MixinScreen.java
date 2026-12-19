package com.oxevy.bundle.mixin.client.lobby;

import net.minecraft.client.gui.screens.Screen;
import com.oxevy.bundle.client.lobby.LobbyScene;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

//? if >= 26.3 {
/*import net.minecraft.client.gui.GuiGraphicsExtractor;

@Mixin(Screen.class)
public class MixinScreen {
    @Inject(method = "extractPanorama", at = @At("HEAD"), cancellable = true)
    private void oxevybundle$keepLobbyBackdrop(GuiGraphicsExtractor graphics, float partialTick, CallbackInfo ci) {
        if (LobbyScene.showing()) ci.cancel();
    }
}
*///?} else {
import net.minecraft.client.gui.GuiGraphics;

@Mixin(Screen.class)
public class MixinScreen {
    @Inject(method = "renderPanorama", at = @At("HEAD"), cancellable = true)
    private void oxevybundle$keepLobbyBackdrop(GuiGraphics graphics, float partialTick, CallbackInfo ci) {
        if (LobbyScene.showing()) ci.cancel();
    }
}
//?}
