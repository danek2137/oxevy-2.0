package me.alpha432.oxevy.util.render;

//? if < 26.3 {
import com.mojang.blaze3d.pipeline.BlendFunction;
import com.mojang.blaze3d.pipeline.RenderPipeline;
import com.mojang.blaze3d.platform.DepthTestFunction;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexFormat;
import com.mojang.blaze3d.vertex.VertexFormatElement;
import java.nio.ByteBuffer;
import me.alpha432.oxevy.Oxevy;
//? if = 1.21.11 {
import me.x150.renderer.util.DirectVertexConsumer;
//?}
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.client.renderer.rendertype.RenderSetup;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.resources.Identifier;

public final class SkyRender {
    private static RenderPipeline pipeline;
    private static RenderType layer;
    private static VertexFormat format;
    private static boolean failed;

    private SkyRender() {
    }

    public static void draw(float time, int topColor, float density, float brightness, int mode) {
        if (!init()) {
            return;
        }
        float renderDistance = Minecraft.getInstance().gameRenderer.getRenderDistance();
        float r = Math.max(128.0f, renderDistance * 0.9f);
        float[][] cube = new float[][]{{-1.0f, -1.0f, -1.0f}, {1.0f, -1.0f, -1.0f}, {1.0f, -1.0f, 1.0f}, {-1.0f, -1.0f, 1.0f}, {-1.0f, 1.0f, -1.0f}, {1.0f, 1.0f, -1.0f}, {1.0f, 1.0f, 1.0f}, {-1.0f, 1.0f, 1.0f}};
        float[][] c = new float[8][3];
        for (int i = 0; i < 8; ++i) {
            float len = (float) Math.sqrt(cube[i][0] * cube[i][0] + cube[i][1] * cube[i][1] + cube[i][2] * cube[i][2]);
            c[i][0] = cube[i][0] / len * r;
            c[i][1] = cube[i][1] / len * r;
            c[i][2] = cube[i][2] / len * r;
        }
        int[][] faces = new int[][]{{0, 1, 2, 3}, {7, 6, 5, 4}, {0, 4, 5, 1}, {1, 5, 6, 2}, {2, 6, 7, 3}, {3, 7, 4, 0}};
        BufferBuilder builder = Tesselator.getInstance().begin(VertexFormat.Mode.QUADS, format);
        //? if = 1.21.11 {
        DirectVertexConsumer dvc = new DirectVertexConsumer(builder, false);
        int argb = 0xFF000000 | topColor & 0xFFFFFF;
        for (int[] face : faces) {
            for (int idx : face) {
                ByteBuffer v = dvc.getCurrentVertexData();
                v.putFloat(c[idx][0]).putFloat(c[idx][1]).putFloat(c[idx][2]);
                v.putFloat(time).putFloat(density).putFloat(brightness).putFloat(mode);
                v.putInt(argb);
            }
        }
        layer.draw(builder.build());
        //?}
    }

    private static synchronized boolean init() {
        if (pipeline != null) {
            return true;
        }
        if (failed) {
            return false;
        }
        try {
            VertexFormatElement params = VertexFormatElement.register(nextFreeElementId(), 0, VertexFormatElement.Type.FLOAT, VertexFormatElement.Usage.UV, 4);
            format = VertexFormat.builder().add("Position", VertexFormatElement.POSITION).add("SkyParams", params).add("Color", VertexFormatElement.COLOR).build();
            pipeline = RenderPipeline.builder(RenderPipelines.DEBUG_FILLED_SNIPPET)
                    .withLocation("pipeline/oxevy_sky")
                    .withVertexShader(Identifier.fromNamespaceAndPath("oxevy", "core/sky"))
                    .withFragmentShader(Identifier.fromNamespaceAndPath("oxevy", "core/sky"))
                    .withVertexFormat(format, VertexFormat.Mode.QUADS)
                    .withDepthTestFunction(DepthTestFunction.LEQUAL_DEPTH_TEST)
                    .withDepthWrite(false)
                    .withBlend(BlendFunction.TRANSLUCENT)
                    .withCull(false)
                    .build();
            layer = RenderType.create("oxevy_sky", RenderSetup.builder(pipeline).createRenderSetup());
            Oxevy.LOGGER.info("[SkyShader] world pipeline created");
            return true;
        } catch (Throwable t) {
            failed = true;
            Oxevy.LOGGER.error("[SkyShader] pipeline creation failed", t);
            return false;
        }
    }

    private static int nextFreeElementId() {
        for (int i = 0; i < 32; ++i) {
            if (VertexFormatElement.byId(i) != null) continue;
            return i;
        }
        throw new IllegalStateException("No free VertexFormatElement slots");
    }
}
//?} else {
/*
public final class SkyRender {
    private SkyRender() {
    }

    public static void draw(float time, int topColor, float density, float brightness, int mode) {
    }
}
*///?}
