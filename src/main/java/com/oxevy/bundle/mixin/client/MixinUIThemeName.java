package com.oxevy.bundle.mixin.client;

import org.polyfrost.oneconfig.internal.ui.themes.UITheme;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Theme cards are titled with these literals, which bypass the language file. */
@Mixin(value = UITheme.class, remap = false)
public class MixinUIThemeName {
    @Inject(method = "getName", at = @At("RETURN"), cancellable = true)
    private void oxevy$rename(CallbackInfoReturnable<String> cir) {
        String name = cir.getReturnValue();
        if (name == null) return;
        String renamed = switch (name) {
            case "PolyGlass Dark" -> "Oxevy Glass Dark";
            case "PolyGlass Light" -> "Oxevy Glass Light";
            case "Polyfrosted Dark" -> "Oxevy Dark";
            case "Polyfrosted Light" -> "Oxevy Light";
            default -> name;
        };
        if (!renamed.equals(name)) cir.setReturnValue(renamed);
    }
}
