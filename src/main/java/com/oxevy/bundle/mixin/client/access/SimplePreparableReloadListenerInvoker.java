package com.oxevy.bundle.mixin.client.access;

import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.server.packs.resources.SimplePreparableReloadListener;
import net.minecraft.util.profiling.ProfilerFiller;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Invoker;

@Mixin(SimplePreparableReloadListener.class)
public interface SimplePreparableReloadListenerInvoker {
    @Invoker("prepare")
    Object oxevybundle$prepare(ResourceManager manager, ProfilerFiller profiler);

    @Invoker("apply")
    void oxevybundle$apply(Object prepared, ResourceManager manager, ProfilerFiller profiler);
}
