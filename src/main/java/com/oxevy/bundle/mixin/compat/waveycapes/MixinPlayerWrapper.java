package com.oxevy.bundle.mixin.compat.waveycapes;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;

import net.minecraft.resources.Identifier;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import com.oxevy.bundle.client.gui.preview.PlayerPreviewRenderer;
import org.spongepowered.asm.mixin.injection.At;


@Pseudo
@Mixin(targets = "dev.tr7zw.transition.mc.entitywrapper.PlayerWrapper", remap = false)
public class MixinPlayerWrapper {
    @ModifyReturnValue(method = "getCapeTexture", at = @At("RETURN"), remap = false, require = 0, expect = 0)
    private Identifier oxevybundle$previewCapeTexture(Identifier original) {
        if (!PlayerPreviewRenderer.isRenderingPreview()) {
            return original;
        }
        return (Identifier) PlayerPreviewRenderer.previewCapeOverride();
    }
}
