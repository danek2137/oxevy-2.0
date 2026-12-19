package com.oxevy.bundle.mixin.client;

import net.minecraft.realms.RealmsConnect;
import com.oxevy.bundle.client.gui.screens.connection.ConnectionTarget;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(RealmsConnect.class)
public class MixinRealmsConnect {
    @Inject(method = "connect", at = @At("HEAD"))
    private void oxevybundle$forgetServer(CallbackInfo ci) {
        ConnectionTarget.note(null, null);
    }
}
