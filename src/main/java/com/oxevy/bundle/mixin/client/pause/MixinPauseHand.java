package com.oxevy.bundle.mixin.client.pause;

import com.oxevy.bundle.client.gui.pausescreen.PauseStage;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import com.llamalad7.mixinextras.sugar.Local;
import com.mojang.blaze3d.vertex.PoseStack;

//? if >= 26.3 {
/*import net.minecraft.client.renderer.FirstPersonHandsAndItemsRenderer;

@Mixin(FirstPersonHandsAndItemsRenderer.class)
public class MixinPauseHand {
    @Unique
    private static final float OXEVYBUNDLE_SINK = 0.7F;

    @Inject(method = "submitHandsWithItems", at = @At("HEAD"))
    private void oxevybundle$sinkHand(CallbackInfo ci, @Local(argsOnly = true) PoseStack poseStack) {
        poseStack.translate(0.0F, -PauseStage.handSink() * OXEVYBUNDLE_SINK, 0.0F);
    }
}
*///?} else {
import net.minecraft.client.renderer.ItemInHandRenderer;

@Mixin(ItemInHandRenderer.class)
public class MixinPauseHand {
    @Unique
    private static final float OXEVYBUNDLE_SINK = 0.7F;

    @Inject(method = "renderHandsWithItems", at = @At("HEAD"))
    private void oxevybundle$sinkHand(CallbackInfo ci, @Local(argsOnly = true) PoseStack poseStack) {
        poseStack.translate(0.0F, -PauseStage.handSink() * OXEVYBUNDLE_SINK, 0.0F);
    }
}
//?}
