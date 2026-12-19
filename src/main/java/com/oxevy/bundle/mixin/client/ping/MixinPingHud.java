package com.oxevy.bundle.mixin.client.ping;

import com.oxevy.bundle.client.gui.WheelOverlay;
import com.oxevy.bundle.client.ping.PingInput;
import com.oxevy.bundle.client.ping.PingMarkers;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import net.minecraft.client.DeltaTracker;
import net.minecraft.client.gui.Gui;

// 26.3's Gui.extractRenderState has no graphics extractor; HUD overlays need a different hook. Unregistered mixin.
//? if >= 26.3 {
/*@Mixin(Gui.class)
public class MixinPingHud {
}
*///?} else {
import net.minecraft.client.gui.GuiGraphics;

@Mixin(Gui.class)
public class MixinPingHud {
    @Inject(method = "render", at = @At("TAIL"))
    private void oxevybundle$drawPings(GuiGraphics graphics, DeltaTracker deltaTracker, CallbackInfo ci) {
        PingMarkers.render(graphics, deltaTracker.getGameTimeDeltaPartialTick(true));
        PingInput.renderHint(graphics);
        WheelOverlay.render(graphics);
    }
}
//?}
