package me.alpha432.oxevy.mixin.render;

import me.alpha432.oxevy.event.impl.render.SkyEvent;
import me.alpha432.oxevy.features.modules.render.CustomSkyModule;
import me.alpha432.oxevy.util.render.ShaderUtil;
//? if = 1.21.11 {
import me.alpha432.oxevy.util.render.SkyRender;
//?}
import me.alpha432.oxevy.util.traits.Util;
import net.minecraft.client.Camera;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.SkyRenderer;
//? if < 26.3
import net.minecraft.client.renderer.state.SkyRenderState;
//? if >= 26.3
//import net.minecraft.client.renderer.state.level.SkyRenderState;
//? if >= 26.3
//import com.mojang.renderpearl.api.commands.RenderPass;
//? if >= 26.3
//import org.joml.Vector3fc;
//? if >= 26.3
//import org.joml.Vector3f;
//? if >= 26.3
//import org.joml.Vector4f;
import net.minecraft.world.level.MoonPhase;
import com.mojang.blaze3d.vertex.PoseStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(SkyRenderer.class)
public class MixinSkyRenderer {

    private CustomSkyModule oxevy$getSky() {
        return me.alpha432.oxevy.Oxevy.moduleManager == null
                ? null
                : me.alpha432.oxevy.Oxevy.moduleManager.getModuleByClass(CustomSkyModule.class);
    }

    //? if < 26.3 {
    @Inject(method = "renderSkyDisc(I)V", at = @At("RETURN"))
    private void onRenderSkyDisc(int skyColor, CallbackInfo ci) {
        CustomSkyModule sky = oxevy$getSky();
        if (sky == null || !sky.isEnabled()) return;
        //? if = 1.21.11 {
        SkyRender.draw(ShaderUtil.getGameTime(), sky.getSkyColor(), sky.starDensity.getValue(), sky.starBrightness.getValue(), sky.mode.getValue().ordinal());
        //?}
    }
    //?} else {
    /*
    @Inject(method = "renderSkyDisc(Lcom/mojang/renderpearl/api/commands/RenderPass;Lorg/joml/Vector3fc;)V", at = @At("RETURN"))
    private void onRenderSkyDisc(RenderPass pass, Vector3fc skyColor, CallbackInfo ci) {
        CustomSkyModule sky = oxevy$getSky();
        if (sky == null || !sky.isEnabled()) return;
    }
    *///?}

    //? if < 26.3 {
    @Inject(method = "extractRenderState(Lnet/minecraft/client/multiplayer/ClientLevel;FLnet/minecraft/client/Camera;Lnet/minecraft/client/renderer/state/SkyRenderState;)V", at = @At("TAIL"))
    private void onExtractRenderState(ClientLevel level, float tickDelta, Camera camera, SkyRenderState state, CallbackInfo ci) {
        SkyEvent event = SkyEvent.INSTANCE.reset();
        Util.EVENT_BUS.post(event);
        if (event.isCancelled() && event.hasSkyColor()) {
            state.skyColor = event.getSkyColor();
            state.sunriseAndSunsetColor = event.getSkyColor();
        }
        if (event.isCancelled() && event.shouldHideStars()) {
            state.starBrightness = 0.0f;
        }
    }
    //?} else {
    /*
    @Inject(method = "extractRenderState(Lnet/minecraft/client/multiplayer/ClientLevel;FLnet/minecraft/client/Camera;Lnet/minecraft/client/renderer/state/level/SkyRenderState;)V", at = @At("TAIL"))
    private void onExtractRenderState(ClientLevel level, float tickDelta, Camera camera, SkyRenderState state, CallbackInfo ci) {
        SkyEvent event = SkyEvent.INSTANCE.reset();
        Util.EVENT_BUS.post(event);
        if (event.isCancelled() && event.hasSkyColor()) {
            int c = event.getSkyColor();
            float r = (c >> 16 & 0xFF) / 255.0f;
            float g = (c >> 8 & 0xFF) / 255.0f;
            float b = (c & 0xFF) / 255.0f;
            state.skyColor = new Vector3f(r, g, b);
            state.sunriseAndSunsetColor = new Vector4f(r, g, b, 1.0f);
        }
        if (event.isCancelled() && event.shouldHideStars()) {
            state.starBrightness = 0.0f;
        }
    }
    *///?}

    //? if < 26.3 {
    @Inject(method = "renderSunMoonAndStars(Lcom/mojang/blaze3d/vertex/PoseStack;FFFLnet/minecraft/world/level/MoonPhase;FF)V", at = @At("HEAD"), cancellable = true)
    private void onRenderSunMoonAndStars(PoseStack pose, float sunAngle, float moonAngle, float starAngle, MoonPhase moonPhase, float starBrightness, float skyDarkness, CallbackInfo ci) {
        if (SkyEvent.INSTANCE.isCancelled() && SkyEvent.INSTANCE.shouldHideCelestial()) {
            ci.cancel();
        }
    }
    //?} else {
    /*
    @Inject(method = "renderSunMoonAndStars(Lcom/mojang/renderpearl/api/commands/RenderPass;Lcom/mojang/blaze3d/vertex/PoseStack;FFFLnet/minecraft/world/level/MoonPhase;FF)V", at = @At("HEAD"), cancellable = true)
    private void onRenderSunMoonAndStars(RenderPass pass, PoseStack pose, float sunAngle, float moonAngle, float starAngle, MoonPhase moonPhase, float starBrightness, float skyDarkness, CallbackInfo ci) {
        if (SkyEvent.INSTANCE.isCancelled() && SkyEvent.INSTANCE.shouldHideCelestial()) {
            ci.cancel();
        }
    }
    *///?}
}
