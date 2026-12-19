package com.oxevy.bundle.mixin.compat.wwaypoints;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;

import org.spongepowered.asm.mixin.gen.Invoker;

@Pseudo
@Mixin(targets = "com.wwaypoints.client.ServerFeaturePolicy", remap = false)
public interface ServerFeaturePolicyInvoker {
    @Invoker(value = "notifyListeners", remap = false)
    static void oxevybundle$notifyListeners() {
        throw new AssertionError();
    }
}
