package com.oxevy.bundle.mixin.client.lobby;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import net.minecraft.client.renderer.GameRenderer;
import com.oxevy.bundle.client.gui.pausescreen.PauseStage;
import com.oxevy.bundle.client.lobby.LobbyScene;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(value = GameRenderer.class, priority = 2000)
public class MixinCamera {
    @ModifyReturnValue(method = "getFov", at = @At("RETURN"))
    private float oxevybundle$lobbyFov(float original) {
        return PauseStage.fov(LobbyScene.cameraFov(original));
    }

    @Inject(method = "getFov", at = @At("HEAD"), cancellable = true)
    private void oxevybundle$holdLobbyFov(CallbackInfoReturnable<Float> cir) {
        if (LobbyScene.terrainActive()) cir.setReturnValue(PauseStage.fov(LobbyScene.cameraFov(0f)));
    }

    @ModifyExpressionValue(method = "getProjectionMatrixForCulling", at = @At(value = "INVOKE", target = "Ljava/lang/Math;max(FF)F"))
    private float oxevybundle$lobbyCullingFov(float original) {
        return LobbyScene.cullingFov(original);
    }
}
