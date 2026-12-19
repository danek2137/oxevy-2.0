package com.oxevy.bundle.mixin.client.pause;

import com.oxevy.bundle.client.gui.pausescreen.PauseStage;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import com.llamalad7.mixinextras.sugar.Local;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.GameRenderer;
import org.joml.Matrix3f;
import org.joml.Matrix4f;

import net.minecraft.client.Camera;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(GameRenderer.class)
public class MixinPauseRenderer {
    @Unique
    private static final Matrix4f oxevybundle$bobPose = new Matrix4f();

    @Unique
    private static final Matrix3f oxevybundle$bobNormal = new Matrix3f();

    //? if >= 26.3 {
    /*@Inject(method = "render", at = @At("HEAD"))
    private void oxevybundle$stepPauseStage(CallbackInfo ci) {
        PauseStage.frame();
    }
    *///?} else {
    @Inject(method = "render", at = @At("HEAD"))
    private void oxevybundle$stepPauseStage(CallbackInfo ci) {
        PauseStage.frame();
    }
    //?}

    @Inject(method = {"bobHurt", "bobView"}, at = @At("HEAD"))
    private void oxevybundle$keepPauseBob(CallbackInfo ci, @Local(argsOnly = true) PoseStack poseStack) {
        oxevybundle$bobPose.set(poseStack.last().pose());
        oxevybundle$bobNormal.set(poseStack.last().normal());
    }

    @Inject(method = {"bobHurt", "bobView"}, at = @At("RETURN"))
    private void oxevybundle$fadePauseBob(CallbackInfo ci, @Local(argsOnly = true) PoseStack poseStack) {
        float keep = PauseStage.bobKeep();
        if (keep >= 1.0F) return;
        PoseStack.Pose last = poseStack.last();
        oxevybundle$bobPose.lerp(last.pose(), keep, last.pose());
        oxevybundle$bobNormal.lerp(last.normal(), keep, last.normal());
    }

    // 26.3 removed GameRenderer.getFov; the pause FOV pass is skipped there.
    //? if < 26.3 {
    @Inject(method = "getFov", at = @At("HEAD"))
    private void oxevybundle$pauseFovPass(Camera camera, float partialTick, boolean useFovSetting, CallbackInfoReturnable<?> cir) {
        PauseStage.fovPass(useFovSetting);
    }
    //?}
}
