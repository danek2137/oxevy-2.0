package com.oxevy.bundle.mixin.client.access;

import net.minecraft.core.Holder;
import net.minecraft.resources.ResourceKey;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Invoker;

import java.util.Collection;

@Mixin(Holder.Reference.class)
public interface HolderReferenceInvoker {
    @Invoker("bindKey")
    void oxevybundle$bindKey(ResourceKey<?> key);

    @Invoker("bindTags")
    void oxevybundle$bindTags(Collection<?> tags);
}
