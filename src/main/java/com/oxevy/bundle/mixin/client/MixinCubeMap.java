package com.oxevy.bundle.mixin.client;

import net.minecraft.client.renderer.CubeMap;
import org.spongepowered.asm.mixin.Mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.client.renderer.texture.AbstractTexture;
import net.minecraft.client.renderer.texture.TextureManager;
import net.minecraft.resources.Identifier;
import com.oxevy.bundle.client.gui.panorama.CustomPanorama;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(CubeMap.class)
public class MixinCubeMap {
    @WrapOperation(
        method = "render",
        at = @At(
            value = "INVOKE",
            target = "Lnet/minecraft/client/renderer/texture/TextureManager;getTexture(Lnet/minecraft/resources/Identifier;)Lnet/minecraft/client/renderer/texture/AbstractTexture;"
        )
    )
    private AbstractTexture oxevybundle$swapPanoramaCubeMap(TextureManager manager, Identifier original, Operation<AbstractTexture> operation) {
        return operation.call(manager, CustomPanorama.cubeMapTexture(original));
    }
}
