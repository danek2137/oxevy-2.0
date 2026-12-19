package com.oxevy.bundle.mixin.client;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** The built-in HUD card title is a bare literal, not a translation. */
@Mixin(targets = "org.polyfrost.oneconfig.internal.ui.hud.BuiltinHudConfigData", remap = false)
public class MixinBuiltinHudTitle {
    @Inject(method = "getTitle()Ljava/lang/String;", at = @At("RETURN"), cancellable = true, require = 0)
    private void oxevy$title(CallbackInfoReturnable<String> cir) {
        if ("OneConfig".equals(cir.getReturnValue())) cir.setReturnValue("Oxevy");
    }
}
