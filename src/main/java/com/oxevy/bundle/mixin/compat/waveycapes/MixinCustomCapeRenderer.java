package com.oxevy.bundle.mixin.compat.waveycapes;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.mojang.blaze3d.vertex.PoseStack;
import org.joml.Quaternionf;
import com.oxevy.bundle.client.gui.preview.PlayerPreviewRenderer;
import org.spongepowered.asm.mixin.injection.Coerce;

@Pseudo
@Mixin(targets = "dev.tr7zw.waveycapes.render.CustomCapeRenderer", remap = false)
public class MixinCustomCapeRenderer {
    @WrapMethod(method = "modifyPoseStack", remap = false, require = 0, expect = 0)
    private void oxevybundle$staticCapeForPreview(PoseStack poseStack, @Coerce Object capeRenderInfo, float delta, int part, Operation<Void> original) {
        if (!PlayerPreviewRenderer.isRenderingPreview()) {
            original.call(poseStack, capeRenderInfo, delta, part);
            return;
        }
        poseStack.pushPose();
        poseStack.translate(0.0D, 0.0D, 0.125D);
        //? if >= 26.3 {
        /*poseStack.rotate(new Quaternionf().rotateX((float) Math.toRadians(6.0)));
        poseStack.rotate(new Quaternionf().rotateY((float) Math.toRadians(180.0)));
        *///?} else {
        poseStack.mulPose(new Quaternionf().rotateX((float) Math.toRadians(6.0)));
        poseStack.mulPose(new Quaternionf().rotateY((float) Math.toRadians(180.0)));
        //?}
    }
}
