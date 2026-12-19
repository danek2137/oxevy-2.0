package com.oxevy.bundle.mixin.client.access;

import net.minecraft.client.Camera;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(Camera.class)
public interface CameraAccessor {
    @Accessor("position")
    void oxevybundle$setPosition(Vec3 position);

    @Accessor("eyeHeight")
    void oxevybundle$setEyeHeight(float eyeHeight);

    @Accessor("eyeHeightOld")
    void oxevybundle$setEyeHeightOld(float eyeHeightOld);
}
