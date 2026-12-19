package com.oxevy.bundle.mixin.compat.oneconfig;

import org.polyfrost.oneconfig.api.event.v1.EventManager;
import org.polyfrost.oneconfig.api.event.v1.events.Event;
import org.polyfrost.oneconfig.api.event.v1.events.WorldEvent;
import com.oxevy.bundle.client.gui.preview.PlayerPreviewRenderer;
import com.oxevy.bundle.api.lobby.LobbyApi;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(value = EventManager.class, remap = false)
public class MixinEventManager {
    @Inject(method = "post", at = @At("HEAD"), cancellable = true, remap = false)
    private void oxevybundle$hideSceneLevels(Event event, CallbackInfo ci) {
        if (!(event instanceof WorldEvent.Load)) return;
        boolean building = LobbyApi.isBuilding() || PlayerPreviewRenderer.isBuildingLevel();
        if (building) ci.cancel();
    }
}
