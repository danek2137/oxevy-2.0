package me.alpha432.oxevy.mixin.render;

import com.mojang.blaze3d.pipeline.RenderTarget;
import com.mojang.blaze3d.vertex.PoseStack;
import me.alpha432.oxevy.Oxevy;
import me.alpha432.oxevy.event.impl.render.RenderBlockOutlineEvent;
import me.alpha432.oxevy.features.modules.render.AntiBlindModule;
import me.alpha432.oxevy.features.modules.render.ShadersModule;
import me.alpha432.oxevy.util.render.EntityOutlineShaderRenderer;
import net.minecraft.client.Camera;
import net.minecraft.client.renderer.LevelRenderer;
//? if < 26.3
import net.minecraft.client.renderer.MultiBufferSource;
//? if >= 26.3
//import net.minecraft.client.renderer.SubmitNodeCollector;
//? if < 26.3
import net.minecraft.client.renderer.state.LevelRenderState;
//? if >= 26.3
//import net.minecraft.client.renderer.state.level.LevelRenderState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import static me.alpha432.oxevy.util.traits.Util.EVENT_BUS;

@Mixin(LevelRenderer.class)
public class MixinLevelRenderer {
    @Shadow
    private RenderTarget entityOutlineTarget;

    //? if < 26.3 {
    @Inject(method = "renderBlockOutline", at = @At("HEAD"), cancellable = true)
    public void renderBlockOutline(MultiBufferSource.BufferSource bufferSource, PoseStack poseStack, boolean bl, LevelRenderState levelRenderState, CallbackInfo ci) {
        if (EVENT_BUS.post(new RenderBlockOutlineEvent())) {
            ci.cancel();
        }
    }
    //?} else {
    /*
    @Inject(method = "submitBlockOutline", at = @At("HEAD"), cancellable = true)
    public void renderBlockOutline(PoseStack poseStack, SubmitNodeCollector collector, LevelRenderState levelRenderState, CallbackInfo ci) {
        if (EVENT_BUS.post(new RenderBlockOutlineEvent())) {
            ci.cancel();
        }
    }
    *///?}

    //? if < 26.3 {
    @Inject(method = "doesMobEffectBlockSky", at = @At("HEAD"), cancellable = true)
    private void onDoesMobEffectBlockSky(Camera camera, CallbackInfoReturnable<Boolean> cir) {
        AntiBlindModule antiBlind = Oxevy.moduleManager.getModuleByClass(AntiBlindModule.class);
        if (antiBlind.isEnabled())
            cir.setReturnValue(false);
    }
    //?}

    //? if < 26.3 {
    @Inject(method = "doEntityOutline()V", at = @At("HEAD"))
    private void oxevy$applyEntityOutlineShader(CallbackInfo ci) {
        if (entityOutlineTarget == null || Oxevy.moduleManager == null) return;
        ShadersModule shaders = Oxevy.moduleManager.getModuleByClass(ShadersModule.class);
        if (shaders != null && shaders.isEnabled()) EntityOutlineShaderRenderer.render(entityOutlineTarget, shaders);
    }
    //?} else {
    /*
    @Inject(method = "executeOutline", at = @At("HEAD"))
    private void oxevy$applyEntityOutlineShader(CallbackInfo ci) {
        if (entityOutlineTarget == null || Oxevy.moduleManager == null) return;
        ShadersModule shaders = Oxevy.moduleManager.getModuleByClass(ShadersModule.class);
        if (shaders != null && shaders.isEnabled()) EntityOutlineShaderRenderer.render(entityOutlineTarget, shaders);
    }
    *///?}
}
