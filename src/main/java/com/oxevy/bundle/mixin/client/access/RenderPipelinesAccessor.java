package com.oxevy.bundle.mixin.client.access;

import net.minecraft.client.renderer.RenderPipelines;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

//? if >= 26.3 {
/*import com.mojang.renderpearl.api.pipeline.RenderPipeline;

@Mixin(RenderPipelines.class)
public interface RenderPipelinesAccessor {
    @Accessor("ENTITY_SNIPPET")
    static RenderPipeline.Snippet oxevybundle$entitySnippet() {
        throw new AssertionError();
    }

    @Accessor("TERRAIN_SNIPPET")
    static RenderPipeline.Snippet oxevybundle$terrainSnippet() {
        throw new AssertionError();
    }

    @Accessor("MULTIDRAW_TERRAIN_SNIPPET")
    static RenderPipeline.Snippet oxevybundle$multidrawTerrainSnippet() {
        throw new AssertionError();
    }
}
*///?} else {
import com.mojang.blaze3d.pipeline.RenderPipeline;

@Mixin(RenderPipelines.class)
public interface RenderPipelinesAccessor {
    @Accessor("ENTITY_SNIPPET")
    static RenderPipeline.Snippet oxevybundle$entitySnippet() {
        throw new AssertionError();
    }

    @Accessor("TERRAIN_SNIPPET")
    static RenderPipeline.Snippet oxevybundle$terrainSnippet() {
        throw new AssertionError();
    }

}
//?}
