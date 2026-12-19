package com.oxevy.bundle.mixin.client.lobby;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import net.minecraft.client.renderer.chunk.ChunkSectionLayer;
import com.oxevy.bundle.client.lobby.LobbyPipelines;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

//? if >= 26.3 {
/*import com.mojang.renderpearl.api.pipeline.RenderPipeline;

@Mixin(ChunkSectionLayer.class)
public class MixinChunkSectionLayer {
    @ModifyReturnValue(method = "pipeline", at = @At("RETURN"))
    private RenderPipeline oxevybundle$lobbyTerrain(RenderPipeline original) {
        // 26.3 RenderPearl terrain snippets require a ChunkSection uniform our ported shaders
        // don't provide; use vanilla pipelines so the lobby level still renders.
        return original;
    }
}
*///?} else {
import com.mojang.blaze3d.pipeline.RenderPipeline;

@Mixin(ChunkSectionLayer.class)
public class MixinChunkSectionLayer {
    @ModifyReturnValue(method = "pipeline", at = @At("RETURN"))
    private RenderPipeline oxevybundle$lobbyTerrain(RenderPipeline original) {
        return LobbyPipelines.select((ChunkSectionLayer) (Object) this, false, original);
    }
}
//?}
