package com.oxevy.bundle.mixin.compat.dynamicfps;

import com.oxevy.bundle.compat.DynamicFpsCompat;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Pseudo
@Mixin(targets = "dynamic_fps.impl.DynamicFPSMod", remap = false)
public class MixinDynamicFPSMod {

    @Inject(method = "checkForRender()Z", at = @At("HEAD"), remap = false, require = 0, expect = 0)
    private static void oxevybundle$trackAnimations(CallbackInfoReturnable<Boolean> cir) {
        DynamicFpsCompat.frame();
    }

    @Inject(method = "isDisabled", at = @At("HEAD"), cancellable = true, remap = false, require = 0, expect = 0)
    private static void oxevybundle$holdDuringAnimations(CallbackInfoReturnable<Boolean> cir) {
        if (DynamicFpsCompat.holding()) cir.setReturnValue(true);
    }
}
