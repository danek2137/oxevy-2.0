package com.oxevy.bundle.mixin.compat.iris;

import com.oxevy.bundle.compat.iris.IrisDepthModel;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Pseudo
@Mixin(targets = "net.irisshaders.iris.pipeline.IrisRenderingPipeline", remap = false)
public class MixinIrisFinalPass {
    @Inject(method = "finalizeLevelRendering()V", at = @At("TAIL"), remap = false, require = 0)
    private void oxevybundle$probeDepth(CallbackInfo ci) {
        IrisDepthModel.afterFinalPass();
    }
}
