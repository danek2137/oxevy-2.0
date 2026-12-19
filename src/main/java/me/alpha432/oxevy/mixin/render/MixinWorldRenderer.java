package me.alpha432.oxevy.mixin.render;

import com.llamalad7.mixinextras.sugar.Local;
//? if < 26.3
import com.mojang.blaze3d.buffers.GpuBufferSlice;
//? if >= 26.3
//import com.mojang.renderpearl.api.buffers.GpuBufferSlice;
import com.mojang.blaze3d.resource.GraphicsResourceAllocator;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import me.alpha432.oxevy.event.impl.render.Render3DEvent;
import net.minecraft.client.Camera;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.renderer.LevelRenderer;
//? if >= 26.3
/*import net.minecraft.client.renderer.state.level.CameraRenderState;*/
import net.minecraft.util.profiling.ProfilerFiller;
import org.joml.Matrix4f;
import org.joml.Vector4f;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import me.alpha432.oxevy.util.render.RenderUtil;
import static me.alpha432.oxevy.util.traits.Util.EVENT_BUS;
import static me.alpha432.oxevy.util.traits.Util.mc;

@Mixin(LevelRenderer.class)
public class MixinWorldRenderer {
    //? if < 26.3 {
    @Inject(method = "renderLevel", at = @At("HEAD"))
    private void preRender(CallbackInfo ci) {
        RenderUtil.invalidateCameraCache();
    }
    //?} else {
    /*
    @Inject(method = "render", at = @At("HEAD"))
    private void preRender(CallbackInfo ci) {
        RenderUtil.invalidateCameraCache();
    }
    *///?}

    //? if < 26.3 {
    @Inject(method = "renderLevel", at = @At("RETURN"))
    private void render(GraphicsResourceAllocator allocator, DeltaTracker tickCounter, boolean renderBlockOutline,
                        Camera camera, Matrix4f positionMatrix, Matrix4f matrix4f, Matrix4f projectionMatrix,
                        GpuBufferSlice fogBuffer, Vector4f fogColor, boolean renderSky, CallbackInfo ci, @Local ProfilerFiller profiler) {

        PoseStack stack = new PoseStack();
        stack.pushPose();
        stack.mulPose(Axis.XP.rotationDegrees(mc.gameRenderer.getMainCamera().xRot()));
        stack.mulPose(Axis.YP.rotationDegrees(mc.gameRenderer.getMainCamera().yRot() + 180f));

        profiler.push("oyvey-render-3d");

        Render3DEvent event = new Render3DEvent(stack, tickCounter.getGameTimeDeltaPartialTick(true), projectionMatrix, positionMatrix);
        EVENT_BUS.post(event);
        stack.popPose();
        profiler.pop();
    }
    //?} else {
    /*
    @Inject(method = "render", at = @At("HEAD"))
    private void render(GraphicsResourceAllocator allocator, boolean bl, CameraRenderState cameraRenderState,
                        GpuBufferSlice fogBuffer, Vector4f fogColor, boolean renderSky, boolean bl2,
                        CallbackInfo ci, @Local ProfilerFiller profiler) {

        PoseStack stack = new PoseStack();
        if (profiler != null) profiler.push("oxevy-render-3d");

        Render3DEvent event = new Render3DEvent(stack, 0.0f,
            cameraRenderState.projectionMatrix == null ? new Matrix4f() : new Matrix4f(cameraRenderState.projectionMatrix),
            cameraRenderState.viewRotationMatrix == null ? new Matrix4f() : new Matrix4f(cameraRenderState.viewRotationMatrix));
        EVENT_BUS.post(event);
        if (profiler != null) profiler.pop();
    }
    *///?}
}
