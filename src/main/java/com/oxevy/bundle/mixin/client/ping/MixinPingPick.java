package com.oxevy.bundle.mixin.client.ping;

import net.minecraft.client.Minecraft;
import com.oxevy.bundle.client.ping.PingInput;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Minecraft.class)
public class MixinPingPick {
    @Inject(method = "pickBlock", at = @At("HEAD"), cancellable = true)
    private void oxevybundle$yieldToPing(CallbackInfo ci) {
        if (PingInput.takesPickBlock()) ci.cancel();
    }
}
