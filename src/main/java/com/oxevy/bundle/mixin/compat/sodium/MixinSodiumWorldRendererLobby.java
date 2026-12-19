package com.oxevy.bundle.mixin.compat.sodium;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;

//? if >= 26.3 {
/*@Pseudo
@Mixin(targets = "net.caffeinemc.mods.sodium.client.render.SodiumWorldRenderer", remap = false)
public class MixinSodiumWorldRendererLobby {
}
*///?} else {
import it.unimi.dsi.fastutil.longs.Long2ObjectMap;
import net.minecraft.client.Camera;
import net.minecraft.client.renderer.state.LevelRenderState;
import com.oxevy.bundle.client.lobby.LobbyScene;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Pseudo
@Mixin(targets = "net.caffeinemc.mods.sodium.client.render.SodiumWorldRenderer", remap = false)
public class MixinSodiumWorldRendererLobby {
    @Inject(method = "extractBlockEntities", at = @At("TAIL"), remap = false, require = 0, expect = 0)
    private void oxevybundle$hideUnrevealedBlockEntities(Camera camera, float tickDelta, Long2ObjectMap<?> progression, LevelRenderState state, CallbackInfo ci) {
        if (LobbyScene.terrainActive()) LobbyScene.hideUnrevealedBlockEntities(state.blockEntityRenderStates);
    }
}
//?}
