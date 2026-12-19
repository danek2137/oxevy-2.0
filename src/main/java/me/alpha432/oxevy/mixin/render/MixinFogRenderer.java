package me.alpha432.oxevy.mixin.render;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import me.alpha432.oxevy.Oxevy;
import me.alpha432.oxevy.event.impl.render.SkyEvent;
import me.alpha432.oxevy.features.modules.render.NoFogModule;
import net.minecraft.client.renderer.fog.FogRenderer;
//? if >= 26.3
//import net.minecraft.client.Camera;
//? if >= 26.3
//import net.minecraft.client.multiplayer.ClientLevel;
import org.joml.Vector4f;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
//? if >= 26.3
//import org.spongepowered.asm.mixin.injection.Inject;
//? if >= 26.3
//import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(FogRenderer.class)
public class MixinFogRenderer {
    //? if < 26.3 {
    @ModifyReturnValue(method = "setupFog(Lnet/minecraft/client/Camera;ILnet/minecraft/client/DeltaTracker;FLnet/minecraft/client/multiplayer/ClientLevel;)Lorg/joml/Vector4f;", at = @At("RETURN"))
    private Vector4f modifyFogColor(Vector4f fog) {
        SkyEvent sky = SkyEvent.INSTANCE;
        if (sky.isCancelled() && sky.hasFogColor()) {
            int c = sky.getFogColor();
            return new Vector4f((c >> 16 & 0xFF) / 255.0f, (c >> 8 & 0xFF) / 255.0f, (c & 0xFF) / 255.0f, 1.0f);
        }
        NoFogModule noFog = Oxevy.moduleManager.getModuleByClass(NoFogModule.class);
        if (noFog.isEnabled()) {
            return new Vector4f(0, 0, 0, 0);
        }
        return fog;
    }
    //?} else {
    /*
    @Inject(method = "computeFogColor(Lnet/minecraft/client/Camera;FLnet/minecraft/client/multiplayer/ClientLevel;IFLorg/joml/Vector4f;)V", at = @At("TAIL"))
    private void modifyFogColor(Camera camera, float partialTick, ClientLevel level, int renderDistance, float darken, Vector4f fog, CallbackInfo ci) {
        SkyEvent sky = SkyEvent.INSTANCE;
        if (sky.isCancelled() && sky.hasFogColor()) {
            int c = sky.getFogColor();
            fog.set((c >> 16 & 0xFF) / 255.0f, (c >> 8 & 0xFF) / 255.0f, (c & 0xFF) / 255.0f, 1.0f);
            return;
        }
        NoFogModule noFog = Oxevy.moduleManager.getModuleByClass(NoFogModule.class);
        if (noFog.isEnabled()) {
            fog.set(0.0f, 0.0f, 0.0f, 0.0f);
        }
    }
    *///?}
}
