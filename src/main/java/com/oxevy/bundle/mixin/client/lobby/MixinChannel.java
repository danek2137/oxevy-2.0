package com.oxevy.bundle.mixin.client.lobby;

import com.mojang.blaze3d.audio.Channel;
import com.oxevy.bundle.client.lobby.LobbySoundGate;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Channel.class)
public class MixinChannel {
    @Inject(method = "play", at = @At("HEAD"), cancellable = true)
    private void oxevybundle$holdLobbyStart(CallbackInfo ci) {
        if (LobbySoundGate.play((Channel) (Object) this)) ci.cancel();
    }
}
