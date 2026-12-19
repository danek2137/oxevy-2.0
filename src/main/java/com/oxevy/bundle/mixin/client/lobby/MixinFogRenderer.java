package com.oxevy.bundle.mixin.client.lobby;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.sugar.Local;
import net.minecraft.client.renderer.fog.FogData;
import net.minecraft.client.renderer.fog.FogRenderer;
import com.oxevy.bundle.client.lobby.LobbyScene;
import com.oxevy.bundle.client.lobby.LobbySky;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import org.joml.Vector4f;

//? if >= 26.3 {
/*@Mixin(FogRenderer.class)
public class MixinFogRenderer {
    // 26.3 shapes lobby fog in LobbyScene.extractScene via the camera render state; onFogBuilt() is gone
}
*///?} else {
@Mixin(FogRenderer.class)
public class MixinFogRenderer {
    @Inject(method = "setupFog", at = @At(value = "INVOKE", target = "Lcom/mojang/blaze3d/systems/RenderSystem;getDevice()Lcom/mojang/blaze3d/systems/GpuDevice;"))
    private void oxevybundle$shapeLobbyFog(CallbackInfoReturnable<Vector4f> cir, @Local FogData fog) {
        LobbyScene.onFogBuilt(fog);
    }

}
//?}
