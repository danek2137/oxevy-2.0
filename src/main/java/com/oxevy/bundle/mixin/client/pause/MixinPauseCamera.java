package com.oxevy.bundle.mixin.client.pause;

import net.minecraft.client.Camera;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;
import com.oxevy.bundle.client.gui.pausescreen.PauseStage;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import net.minecraft.world.level.Level;

@Mixin(Camera.class)
public abstract class MixinPauseCamera {
    @Shadow
    private Entity entity;

    @Shadow
    private Vec3 position;

    @Shadow
    private float xRot;

    @Shadow
    private float yRot;

    @Shadow
    private float eyeHeight;

    @Shadow
    private float eyeHeightOld;

    @Shadow
    protected abstract void setRotation(float yRot, float xRot);

    @Shadow
    protected abstract void setPosition(Vec3 position);

    @Inject(method = "setup", at = @At("TAIL"))
    private void oxevybundle$pauseStage(Level level, Entity entity, boolean detached, boolean mirrored, float partialTicks, CallbackInfo ci) {
        oxevybundle$applyStage(partialTicks);
    }

    @Unique
    private void oxevybundle$applyStage(float partialTicks) {
        if (!(this.entity instanceof LivingEntity living)) return;
        PauseStage.Pose pose = PauseStage.pose(living, partialTicks, this.position.x, this.position.y, this.position.z, this.yRot, this.xRot, Mth.lerp(partialTicks, this.eyeHeightOld, this.eyeHeight));
        if (pose == null) return;
        this.setRotation(pose.yaw, pose.pitch);
        this.setPosition(new Vec3(pose.x, pose.y, pose.z));
    }
}
