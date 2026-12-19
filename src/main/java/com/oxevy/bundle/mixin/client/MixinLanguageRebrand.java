package com.oxevy.bundle.mixin.client;

import net.minecraft.locale.Language;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * OneConfig's UI strings are translated from its own lang file; swap the leftover
 * product names for Oxevy's so nothing user-visible says OneConfig or PolyGlass.
 */
@Mixin(Language.class)
public class MixinLanguageRebrand {
    @Inject(method = "getOrDefault(Ljava/lang/String;)Ljava/lang/String;", at = @At("RETURN"), cancellable = true, require = 0)
    private void oxevy$rebrand(String key, CallbackInfoReturnable<String> cir) {
        cir.setReturnValue(oxevy$replace(cir.getReturnValue()));
    }

    private static String oxevy$replace(String value) {
        if (value == null) return null;
        if (value.contains("PolyGlass")) value = value.replace("PolyGlass", "Oxevy Glass");
        if (value.contains("Polyfrosted")) value = value.replace("Polyfrosted", "Oxevy");
        if (value.contains("OneConfig")) value = value.replace("OneConfig", "Oxevy");
        return value;
    }
}
