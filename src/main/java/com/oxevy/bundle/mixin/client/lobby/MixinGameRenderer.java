package com.oxevy.bundle.mixin.client.lobby;

import net.minecraft.client.renderer.GameRenderer;
import com.oxevy.bundle.client.lobby.LobbyScene;
import com.oxevy.bundle.client.lobby.LobbySky;
import com.oxevy.bundle.mixin.client.access.GameRendererAccessor;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

//? if >= 26.3 {
/*@Mixin(GameRenderer.class)
public class MixinGameRenderer {

    @Inject(method = "render", at = @At("HEAD"))
    private void oxevybundle$beginLobbyRender(CallbackInfo ci) {
        LobbyScene.onRenderHead();
    }

    @Inject(method = "extract", at = @At("RETURN"))
    private void oxevybundle$extractLobby(net.minecraft.client.DeltaTracker deltaTracker, boolean renderLevel, CallbackInfo ci) {
        LobbyScene.onExtractEnd((GameRenderer) (Object) this, deltaTracker);
    }

    @Inject(method = "renderLevel", at = @At("RETURN"))
    private void oxevybundle$processLobbyPostFallback(CallbackInfo ci) {
        if (!oxevybundle$lobbyPostDone) oxevybundle$lobbyPost();
        oxevybundle$lobbyPostDone = false;
    }

    @Unique
    private boolean oxevybundle$lobbyPostDone;

    @Unique
    private void oxevybundle$lobbyPost() {
        GameRenderer renderer = (GameRenderer) (Object) this;
        if (!LobbyScene.terrainActive()) return;
        LobbyScene.drawHolograms(renderer);
        LobbyScene.onLevelRendered();
        // 26.3 publishes frames, shapes fog and queues the sky effect in LobbyScene.onExtractEnd; the old hooks are gone
    }
}
*///?} else {
@Mixin(GameRenderer.class)
public class MixinGameRenderer {

    @Inject(method = "render", at = @At("HEAD"))
    private void oxevybundle$beginLobbyRender(CallbackInfo ci) {
        LobbyScene.onRenderHead();
    }

    @Inject(method = "render", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/renderer/fog/FogRenderer;endFrame()V"))
    private void oxevybundle$endLobbyRender(CallbackInfo ci) {
        LobbyScene.onLevelRendered();
    }

    @Inject(method = "render", at = @At("RETURN"))
    private void oxevybundle$captureLobbyFrame(CallbackInfo ci) {
        LobbyScene.onLevelRendered();
    }


    @Inject(method = "renderLevel", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/renderer/LevelRenderer;renderLevel", shift = At.Shift.AFTER), require = 0)
    private void oxevybundle$processLobbyPost(CallbackInfo ci) {
        oxevybundle$lobbyPostDone = true;
        oxevybundle$lobbyPost();
    }

    @Inject(method = "renderLevel", at = @At("RETURN"))
    private void oxevybundle$processLobbyPostFallback(CallbackInfo ci) {
        if (!oxevybundle$lobbyPostDone) oxevybundle$lobbyPost();
        oxevybundle$lobbyPostDone = false;
    }

    @Unique
    private boolean oxevybundle$lobbyPostDone;

    @Unique
    private void oxevybundle$lobbyPost() {
        GameRenderer renderer = (GameRenderer) (Object) this;
        if (!LobbyScene.terrainActive()) return;
        LobbyScene.drawHolograms(renderer);
        LobbyScene.onLevelDrawn(renderer, true);
        LobbySky.INSTANCE.process(renderer, ((GameRendererAccessor) renderer).oxevybundle$resourcePool());
    }

    @Inject(method = "renderItemInHand", at = @At("HEAD"), cancellable = true)
    private void oxevybundle$hideLobbyHand(CallbackInfo ci) {
        if (LobbyScene.terrainActive()) ci.cancel();
    }

}
//?}
