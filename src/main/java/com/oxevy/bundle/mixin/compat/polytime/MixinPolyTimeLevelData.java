package com.oxevy.bundle.mixin.compat.polytime;

import net.minecraft.client.multiplayer.ClientLevel;
import com.oxevy.bundle.client.lobby.LobbyScene;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(ClientLevel.ClientLevelData.class)
public class MixinPolyTimeLevelData {
    @Shadow private long dayTime;

    @Inject(method = "getDayTime", at = @At("HEAD"), cancellable = true)
    private void oxevybundle$lobbyClock(CallbackInfoReturnable<Long> cir) {
        if (LobbyScene.terrainActive()) cir.setReturnValue(this.dayTime);
    }
}
