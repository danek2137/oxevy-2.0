package com.oxevy.bundle.mixin.compat.oneconfig;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.client.Minecraft;
import com.oxevy.bundle.client.lobby.StartupSounds;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;

import java.util.concurrent.CompletableFuture;

@Pseudo
@Mixin(targets = "org.polyfrost.oneconfig.internal.ui.sound.ExternalSounds", remap = false)
public class MixinExternalSounds {
    @WrapOperation(
            method = "*",
            at = @At(value = "INVOKE", target = "Lnet/minecraft/client/Minecraft;reloadResourcePacks()Ljava/util/concurrent/CompletableFuture;", remap = true),
            remap = false,
            require = 0,
            expect = 0
    )
    private static CompletableFuture<Void> oxevybundle$reloadOnlySounds(Minecraft minecraft, Operation<CompletableFuture<Void>> original) {
        return StartupSounds.reload(minecraft, original);
    }
}
