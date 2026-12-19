package com.oxevy.bundle.mixin.client.lobby;

import net.minecraft.client.sounds.MusicManager;
import com.oxevy.bundle.client.lobby.LobbyAmbience;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(MusicManager.class)
public class MixinMusicManager {
    @Inject(method = "tick", at = @At("HEAD"), cancellable = true)
    private void oxevybundle$holdForLobbyAmbience(CallbackInfo ci) {
        if (LobbyAmbience.holdsMusic()) ci.cancel();
    }
}
