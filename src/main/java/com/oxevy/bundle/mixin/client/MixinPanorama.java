package com.oxevy.bundle.mixin.client;

import org.spongepowered.asm.mixin.Mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import net.minecraft.resources.Identifier;
import org.objectweb.asm.Opcodes;
import com.oxevy.bundle.client.gui.panorama.CustomPanorama;
import org.spongepowered.asm.mixin.injection.At;

//? if >= 26.3 {
/*import net.minecraft.client.renderer.Panorama;

@Mixin(Panorama.class)
public class MixinPanorama {
    @ModifyExpressionValue(
        method = "extractRenderState",
        at = @At(
            value = "FIELD",
            target = "Lnet/minecraft/client/renderer/Panorama;PANORAMA_OVERLAY:Lnet/minecraft/resources/Identifier;",
            opcode = Opcodes.GETSTATIC
        )
    )
    private Identifier oxevybundle$swapPanoramaOverlay(Identifier original) {
        return CustomPanorama.overlayTexture(original);
    }
}
*///?} else {
import net.minecraft.client.renderer.PanoramaRenderer;

@Mixin(PanoramaRenderer.class)
public class MixinPanorama {
    @ModifyExpressionValue(
        method = "render",
        at = @At(
            value = "FIELD",
            target = "Lnet/minecraft/client/renderer/PanoramaRenderer;PANORAMA_OVERLAY:Lnet/minecraft/resources/Identifier;",
            opcode = Opcodes.GETSTATIC
        )
    )
    private Identifier oxevybundle$swapPanoramaOverlay(Identifier original) {
        return CustomPanorama.overlayTexture(original);
    }
}
//?}
