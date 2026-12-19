package com.oxevy.bundle.mixin.client;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import net.minecraft.client.Minecraft;
import org.objectweb.asm.Opcodes;
import com.oxevy.bundle.client.features.DefaultSettings;
import com.oxevy.bundle.client.gui.MenuPanorama;
import com.oxevy.bundle.client.utils.ClientPlatform;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;


@Mixin(value = Minecraft.class, priority = 1500)
public class MixinMinecraft {
    @Inject(method = "<init>", at = @At(value = "FIELD", target = "Lnet/minecraft/client/Minecraft;options:Lnet/minecraft/client/Options;", opcode = Opcodes.PUTFIELD, shift = At.Shift.AFTER))
    private void oxevybundle$applyVsyncDefaultBeforeWindow(CallbackInfo ci) {
        DefaultSettings.applyVsyncBeforeWindow();
    }

    @Inject(method = "runTick", at = @At("HEAD"))
    private void oxevybundle$beginMenuBackdropFrame(boolean renderLevel, CallbackInfo ci) {
        MenuPanorama.beginPass();
    }

    //? if < 26.3 {
    @ModifyExpressionValue(method = "runTick", at = @At(value = "INVOKE", target = "Lcom/mojang/blaze3d/platform/FramerateLimitTracker;getFramerateLimit()I"))
    private int oxevybundle$throttleMinimizedMenu(int limit) {
        return ClientPlatform.INSTANCE.menuFrameLimit(limit);
    }
    //?}
}
