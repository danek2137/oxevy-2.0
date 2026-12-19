package com.oxevy.bundle.mixin.client;

import com.llamalad7.mixinextras.injector.WrapWithCondition;
import org.apache.logging.log4j.Logger;
import org.polyfrost.oneconfig.internal.OneConfig;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** Drop the "Loading OneConfig v..." info line so the log is Oxevy-only. */
@Mixin(value = OneConfig.class, remap = false)
public class MixinOneConfigBranding {
    @WrapWithCondition(
        method = "init",
        at = @At(value = "INVOKE", target = "Lorg/apache/logging/log4j/Logger;info(Ljava/lang/String;[Ljava/lang/Object;)V")
    )
    private boolean oxevy$silenceLoading(Logger logger, String message, Object[] params) {
        return !"Loading OneConfig v{}".equals(message);
    }
}
