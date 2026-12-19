package com.oxevy.bundle.mixin.client;

import org.polyfrost.oneconfig.internal.ui.keybind.MinecraftKeybindRegistrar;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

/** Vanilla Controls categories are built as "<mod> (OneConfig)" by OneConfig. */
@Mixin(value = MinecraftKeybindRegistrar.class, remap = false)
public class MixinKeybindCategory {
    @ModifyVariable(
        method = "scan(Lorg/polyfrost/oneconfig/api/config/v1/Tree;Z)V",
        at = @At("STORE"),
        ordinal = 0,
        argsOnly = false,
        require = 0
    )
    private static String oxevy$category(String category) {
        if (category == null) return null;
        String base = category.replaceAll("\\s*\\((?:OneConfig|Oxevy)\\)\\s*$", "").replace("OneConfig", "").trim();
        return base.isEmpty() || base.equalsIgnoreCase("Oxevy") ? "Oxevy" : base + " (Oxevy)";
    }
}
