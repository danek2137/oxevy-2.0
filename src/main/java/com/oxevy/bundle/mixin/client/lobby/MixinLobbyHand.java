package com.oxevy.bundle.mixin.client.lobby;

import com.oxevy.bundle.client.lobby.LobbyScene;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

//? if >= 26.3 {
/*import net.minecraft.client.renderer.FirstPersonHandsAndItemsRenderer;

@Mixin(FirstPersonHandsAndItemsRenderer.class)
public class MixinLobbyHand {
    @Inject(method = "submitHandsWithItems", at = @At("HEAD"), cancellable = true)
    private void oxevybundle$hideLobbyHand(CallbackInfo ci) {
        if (LobbyScene.terrainActive() || LobbyScene.ownsFrame()) ci.cancel();
    }
}
*///?} else {
import net.minecraft.client.renderer.ItemInHandRenderer;

@Mixin(ItemInHandRenderer.class)
public class MixinLobbyHand {
    @Inject(method = "renderHandsWithItems", at = @At("HEAD"), cancellable = true)
    private void oxevybundle$hideLobbyHand(CallbackInfo ci) {
        if (LobbyScene.terrainActive() || LobbyScene.ownsFrame()) ci.cancel();
    }
}
//?}
