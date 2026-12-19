package com.oxevy.bundle.mixin.client;

import net.minecraft.client.DeltaTracker;
import net.minecraft.client.renderer.GameRenderer;
import com.oxevy.bundle.client.gui.screens.connection.TerrainCard;
import com.oxevy.bundle.client.utils.ClientPlatform;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

//? if >= 26.3 {
/*@Mixin(GameRenderer.class)
public class MixinGameRendererShellScene {
    @Inject(method = "render", at = @At("HEAD"))
    private void oxevybundle$sweepTerrainCard(CallbackInfo ci) {
        TerrainCard.sweep(ClientPlatform.INSTANCE.currentScreen());
    }
}
*///?} else {
@Mixin(GameRenderer.class)
public class MixinGameRendererShellScene {
    @Inject(method = "render", at = @At("HEAD"))
    private void oxevybundle$sweepTerrainCard(DeltaTracker deltaTracker, boolean renderLevel, CallbackInfo ci) {
        TerrainCard.sweep(ClientPlatform.INSTANCE.currentScreen());
    }
}
//?}
