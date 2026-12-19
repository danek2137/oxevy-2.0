package com.oxevy.bundle.mixin.client.access;

import com.mojang.blaze3d.platform.Lighting;
//? if >= 26.3 {
/*import org.joml.Vector3fc;
*///?} else {
import org.joml.Vector3f;
//?}
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Invoker;

@Mixin(Lighting.class)
public interface LightingInvoker {
    //? if >= 26.3 {
    /*@Invoker("updateBuffer")
    void oxevybundle$updateBuffer(Lighting.Entry entry, Vector3fc first, Vector3fc second);
    *///?} else {
    @Invoker("updateBuffer")
    void oxevybundle$updateBuffer(Lighting.Entry entry, Vector3f first, Vector3f second);
    //?}
}
