package com.oxevy.bundle.mixin.client.lobby;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.world.entity.Entity;
import com.oxevy.bundle.client.gui.pausescreen.PauseAvatar;
import com.oxevy.bundle.client.lobby.LobbyHologram;
import com.oxevy.bundle.client.lobby.LobbyScene;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(EntityRenderer.class)
public class MixinEntityRenderer {
    @ModifyExpressionValue(method = "extractShadow", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/OptionInstance;get()Ljava/lang/Object;"))
    private Object oxevybundle$forceLobbyShadows(Object original) {
        if (LobbyHologram.extracting) return Boolean.FALSE;
        return LobbyScene.terrainActive() ? Boolean.TRUE : original;
    }

    @ModifyExpressionValue(method = "extractShadow", at = @At(value = "FIELD", target = "Lnet/minecraft/client/renderer/entity/state/EntityRenderState;distanceToCameraSq:D"))
    private double oxevybundle$extendLobbyShadows(double original) {
        return LobbyScene.shadowDistance(original);
    }


    @ModifyReturnValue(method = "getPackedLightCoords", at = @At("RETURN"))
    private int oxevybundle$keyLightLobbyCast(int original, Entity entity, float partialTickTime) {
        return PauseAvatar.light(entity, LobbyScene.lightFor(entity, original));
    }
}
