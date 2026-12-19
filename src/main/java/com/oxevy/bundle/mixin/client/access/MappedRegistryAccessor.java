package com.oxevy.bundle.mixin.client.access;

import net.minecraft.core.MappedRegistry;
//import net.minecraft.util.registry.MappedRegistry;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

import java.util.Map;

@Mixin(MappedRegistry.class)
public interface MappedRegistryAccessor {
    @Accessor("frozen")
    boolean oxevybundle$isFrozen();

    @Accessor("frozen")
    void oxevybundle$setFrozen(boolean frozen);

    @Accessor("unregisteredIntrusiveHolders")
    Map<?, ?> oxevybundle$getIntrusiveHolders();

    @Accessor("unregisteredIntrusiveHolders")
    void oxevybundle$setIntrusiveHolders(Map<?, ?> holders);
}
