package com.oxevy.bundle.mixin.client;

import net.minecraft.client.renderer.GameRenderer;
import org.spongepowered.asm.mixin.Mixin;

import com.mojang.blaze3d.pipeline.RenderTarget;
import net.minecraft.client.Minecraft;
import com.oxevy.bundle.client.gui.preview.PlayerPreviewOffscreen;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

//? if >= 26.3 {
/*import net.minecraft.client.DeltaTracker;

@Mixin(GameRenderer.class)
public class MixinGameRenderer {
    @Inject(method = "render", at = @At("HEAD"))
    private void oxevybundle$renderPlayerPreviews(CallbackInfo ci) {
        RenderTarget rt = ((GameRenderer) (Object) this).mainRenderTarget();
        if (rt != null) PlayerPreviewOffscreen.renderAll(rt);
    }
}
*///?} else {
import net.minecraft.client.DeltaTracker;

@Mixin(GameRenderer.class)
public class MixinGameRenderer {
    @Inject(method = "render", at = @At("HEAD"))
    private void oxevybundle$renderPlayerPreviews(DeltaTracker deltaTracker, boolean advanceGameTime, CallbackInfo ci) {
        Minecraft mc = Minecraft.getInstance();
        if (mc == null) return;
        RenderTarget rt = mc.getMainRenderTarget();
        if (rt != null) PlayerPreviewOffscreen.renderAll(rt);
    }
}
//?}
