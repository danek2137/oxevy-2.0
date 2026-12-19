package com.oxevy.bundle.mixin.client.lobby;

import net.minecraft.client.renderer.rendertype.RenderType;
import com.oxevy.bundle.client.lobby.LobbyPipelines;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;

// outranks VulkanMod's default-priority @Overwrite of draw, which otherwise rejects INVOKE injectors
// 26.3's RenderPass.setPipeline takes a CompiledRenderPipeline, so the pipeline swap has no arg to hook.
//? if >= 26.3 {
/*@Mixin(value = RenderType.class, priority = 1100)
public class MixinRenderTypeHologram {
}
*///?} else {
import com.mojang.blaze3d.pipeline.RenderPipeline;

@Mixin(value = RenderType.class, priority = 1100)
public class MixinRenderTypeHologram {
    @ModifyArg(method = "draw", at = @At(value = "INVOKE", target = "Lcom/mojang/blaze3d/systems/RenderPass;setPipeline(Lcom/mojang/blaze3d/pipeline/RenderPipeline;)V"))
    private RenderPipeline oxevybundle$hologram(RenderPipeline original) {
        return LobbyPipelines.hologram(original);
    }
}
//?}
