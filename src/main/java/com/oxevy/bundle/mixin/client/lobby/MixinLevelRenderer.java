package com.oxevy.bundle.mixin.client.lobby;

import net.minecraft.client.Camera;
import net.minecraft.client.renderer.LevelRenderer;
import com.oxevy.bundle.client.lobby.LobbyScene;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

//? if >= 26.3 {
/*import net.minecraft.client.renderer.state.level.LevelRenderState;
import org.spongepowered.asm.mixin.Shadow;

@Mixin(LevelRenderer.class)
public class MixinLevelRenderer {
    @Shadow private LevelRenderState levelRenderState;

    @Inject(method = "render", at = @At("RETURN"))
    private void oxevybundle$hideLobbyBlockEntities(CallbackInfo ci) {
        LobbyScene.hideUnrevealedBlockEntities(levelRenderState.blockEntityRenderStates);
    }
}
*///?} else {
import net.minecraft.client.renderer.state.LevelRenderState;

@Mixin(LevelRenderer.class)
public class MixinLevelRenderer {
    @Inject(method = "extractVisibleBlockEntities", at = @At("RETURN"))
    private void oxevybundle$hideLobbyBlockEntities(Camera camera, float partialTick, LevelRenderState state, CallbackInfo ci) {
        LobbyScene.hideUnrevealedBlockEntities(state.blockEntityRenderStates);
    }
}
//?}
