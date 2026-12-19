package com.oxevy.bundle.mixin.client;

//? if >= 1.21.11 {
import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.oxevy.bundle.client.resourcepack.ServerShaderFilter;
import net.minecraft.server.packs.PackLocationInfo;
import net.minecraft.server.packs.PackResources;
import net.minecraft.server.packs.repository.Pack;
import net.minecraft.server.packs.repository.PackSource;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;

@Mixin(Pack.class)
public abstract class MixinPack {
    @Shadow
    @Final
    private PackLocationInfo location;

    @WrapMethod(method = "open")
    private PackResources oxevybundle$hideServerShaders(Operation<PackResources> original) {
        PackResources resources = original.call();
        return location.source() == PackSource.SERVER ? new ServerShaderFilter(resources) : resources;
    }
}
//?}
