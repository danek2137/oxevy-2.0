package com.oxevy.bundle.mixin.client.lobby;

import net.minecraft.client.renderer.culling.Frustum;
import net.minecraft.client.renderer.debug.DebugRenderer;
import com.oxevy.bundle.client.lobby.LobbyScene;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(DebugRenderer.class)
public class MixinDebugRenderer {
    @Inject(method = "emitGizmos", at = @At("HEAD"), cancellable = true)
    private void oxevybundle$hideInLobby(Frustum frustum, double x, double y, double z, float partialTicks, CallbackInfo ci) {
        if (LobbyScene.terrainActive()) ci.cancel();
    }
}
