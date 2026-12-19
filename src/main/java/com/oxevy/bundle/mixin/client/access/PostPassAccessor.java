package com.oxevy.bundle.mixin.client.access;

import java.util.Map;
import net.minecraft.client.renderer.PostPass;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

//? if >= 26.3 {
/*import com.mojang.renderpearl.api.buffers.GpuBuffer;

@Mixin(PostPass.class)
public interface PostPassAccessor {
    @Accessor("customUniforms")
    Map<String, GpuBuffer> oxevybundle$customUniforms();
}
*///?} else {
import com.mojang.blaze3d.buffers.GpuBuffer;

@Mixin(PostPass.class)
public interface PostPassAccessor {
    @Accessor("customUniforms")
    Map<String, GpuBuffer> oxevybundle$customUniforms();
}
//?}
