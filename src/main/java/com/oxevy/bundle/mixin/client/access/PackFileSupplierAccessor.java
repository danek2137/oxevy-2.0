package com.oxevy.bundle.mixin.client.access;

import java.io.File;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(targets = "net.minecraft.server.packs.FilePackResources$FileResourcesSupplier")
public interface PackFileSupplierAccessor {
    @Accessor("content")
    File oxevybundle$content();
}
