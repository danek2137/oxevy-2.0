package me.alpha432.oxevy.util.render;

//? if < 26.3 {
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexFormat;
import com.mojang.math.Axis;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.client.renderer.rendertype.RenderSetup;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;

public class CaptureMark {
    private static float espValue = 1.0f;
    private static float prevEspValue;
    private static float espSpeed = 1.0f;
    private static boolean flipSpeed;
    private static final Identifier CAPTURE = Identifier.parse("oxevy:textures/hud/elements/capture.png");
    private static final RenderType CAPTURE_TYPE = RenderType.create("oxevy_capture",
            RenderSetup.builder(RenderPipelines.GUI_TEXTURED)
                    .withTexture("Sampler0", CAPTURE)
                    .createRenderSetup());

    public static void tick() {
        prevEspValue = espValue;
        espValue += espSpeed;
        if (espSpeed > 25.0f) {
            flipSpeed = true;
        }
        if (espSpeed < -25.0f) {
            flipSpeed = false;
        }
        espSpeed = flipSpeed ? espSpeed - 0.5f : espSpeed + 0.5f;
    }

    public static void render(Entity target, float delta, int color) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.gameRenderer == null) return;

        Camera camera = mc.gameRenderer.getMainCamera();
        Vec3 cameraPosition = camera.position();
        double tPosX = Mth.lerp(delta, target.xo, target.getX()) - cameraPosition.x;
        double tPosY = Mth.lerp(delta, target.yo, target.getY()) - cameraPosition.y;
        double tPosZ = Mth.lerp(delta, target.zo, target.getZ()) - cameraPosition.z;

        PoseStack matrices = new PoseStack();
        matrices.mulPose(Axis.XP.rotationDegrees(camera.xRot()));
        matrices.mulPose(Axis.YP.rotationDegrees(camera.yRot() + 180.0f));
        matrices.translate(tPosX, tPosY + target.getEyeHeight(target.getPose()) / 2.0, tPosZ);
        matrices.mulPose(Axis.YP.rotationDegrees(-camera.yRot()));
        matrices.mulPose(Axis.XP.rotationDegrees(camera.xRot()));
        matrices.mulPose(Axis.ZP.rotationDegrees(Mth.lerp(delta, prevEspValue, espValue)));
        matrices.translate(-0.75, -0.75, -0.01);

        PoseStack.Pose pose = matrices.last();
        BufferBuilder buffer = Tesselator.getInstance().begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_TEX_COLOR);
        buffer.addVertex(pose, 0.0f, 1.5f, 0.0f).setUv(0.0f, 1.0f).setColor(color);
        buffer.addVertex(pose, 1.5f, 1.5f, 0.0f).setUv(1.0f, 1.0f).setColor(color);
        buffer.addVertex(pose, 1.5f, 0.0f, 0.0f).setUv(1.0f, 0.0f).setColor(color);
        buffer.addVertex(pose, 0.0f, 0.0f, 0.0f).setUv(0.0f, 0.0f).setColor(color);
        CAPTURE_TYPE.draw(buffer.buildOrThrow());
    }
}
//?} else {
/*
import net.minecraft.world.entity.Entity;

public class CaptureMark {
    private static float espValue = 1.0f;

    public static void tick() {
        espValue += 1.0f;
    }

    public static void render(Entity target, float delta, int color) {
    }
}
*///?}
