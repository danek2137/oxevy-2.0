package me.alpha432.oxevy.util.render;

//? if < 26.3 {
import com.mojang.blaze3d.opengl.GlStateManager;
import com.mojang.blaze3d.opengl.GlTexture;
import com.mojang.blaze3d.pipeline.RenderTarget;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.textures.GpuTexture;
import me.alpha432.oxevy.Oxevy;
import me.alpha432.oxevy.features.modules.render.ShadersModule;
import net.minecraft.client.Minecraft;
import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL15;
import org.lwjgl.opengl.GL20;
import org.lwjgl.opengl.GL30;

import java.nio.ByteBuffer;

public final class EntityOutlineShaderRenderer {
    private static ShaderUtil.ShaderProgram shader;
    private static boolean shaderLoadFailed;
    private static ShaderUtil.ShaderProgram copyShader;
    private static boolean copyShaderFailed;
    private static int maskFramebuffer;
    private static int outputFramebuffer;
    private static int outputTexture;
    private static int quadVao;
    private static int quadVbo;
    private static int width;
    private static int height;

    private EntityOutlineShaderRenderer() {
    }

    public static boolean render(RenderTarget outlineTarget, ShadersModule settings) {
        if (outlineTarget == null || settings == null || outlineTarget.width <= 0 || outlineTarget.height <= 0) {
            return false;
        }
        RenderSystem.assertOnRenderThread();
        ShaderUtil.ShaderProgram effect = getShader();
        GpuTexture targetTexture = outlineTarget.getColorTexture();
        if (effect == null || !(targetTexture instanceof GlTexture)) {
            return false;
        }
        GlTexture glTexture = (GlTexture) targetTexture;
        int maskTexture = glTexture.glId();
        if (maskTexture <= 0) {
            return false;
        }
        GlState state = GlState.capture();
        try {
            if (!ensureResources(outlineTarget.width, outlineTarget.height)) {
                return false;
            }
            GL30.glBindFramebuffer(36160, maskFramebuffer);
            GL30.glFramebufferTexture2D(36160, 36064, 3553, maskTexture, 0);
            if (GL30.glCheckFramebufferStatus(36160) != 36053) {
                Oxevy.LOGGER.warn("Entity shader mask framebuffer is incomplete; keeping vanilla outline");
                return false;
            }
            GL30.glBindFramebuffer(36009, outputFramebuffer);
            GL30.glViewport(0, 0, width, height);
            GlStateManager._disableScissorTest();
            GlStateManager._disableDepthTest();
            GlStateManager._disableBlend();
            GlStateManager._disableCull();
            GlStateManager._depthMask(false);
            GlStateManager._activeTexture(33984);
            GlStateManager._bindTexture(maskTexture);
            effect.bind();
            effect.setUniform1i("MaskTexture", 0);
            effect.setUniform2f("resolution", width, height);
            effect.setUniform1i("shaderMode", settings.mode.getValue().ordinal());
            effect.setUniform1f("time", ShaderUtil.getGameTime());
            effect.setUniform1i("lineWidth", settings.lineWidth.getValue());
            effect.setUniform1i("quality", settings.quality.getValue());
            effect.setUniform1i("smokeOctaves", settings.smokeOctaves.getValue());
            effect.setUniform1f("gradientFactor", settings.factor.getValue().floatValue());
            effect.setUniform1f("gradient", settings.gradient.getValue().floatValue());
            effect.setUniform1f("gradientAlpha", (float) settings.gradientAlpha.getValue().intValue() / 255.0f);
            effect.setUniform1f("fillAlpha", (float) settings.fillAlpha.getValue().intValue() / 255.0f);
            effect.setUniformBool("glow", settings.glow.getValue());
            effect.setUniform3f("outlineColor", settings.outlineColor.getValue());
            effect.setUniform1f("outlineOpacity", (float) settings.outlineColor.getValue().getAlpha() / 255.0f);
            effect.setUniform3f("smokeOutline1", settings.smokeOutline.getValue());
            effect.setUniform1f("smokeOutline1Alpha", (float) settings.smokeOutline.getValue().getAlpha() / 255.0f);
            effect.setUniform3f("smokeOutline2", settings.smokeOutline2.getValue());
            effect.setUniform1f("smokeOutline2Alpha", (float) settings.smokeOutline2.getValue().getAlpha() / 255.0f);
            effect.setUniform3f("fillColor1", settings.fillColor.getValue());
            effect.setUniform1f("fillColor1Alpha", (float) settings.fillColor.getValue().getAlpha() / 255.0f);
            effect.setUniform3f("fillColor2", settings.smokeFill.getValue());
            effect.setUniform1f("fillColor2Alpha", (float) settings.smokeFill.getValue().getAlpha() / 255.0f);
            effect.setUniform3f("fillColor3", settings.smokeFill2.getValue());
            effect.setUniform1f("fillColor3Alpha", (float) settings.smokeFill2.getValue().getAlpha() / 255.0f);
            GL30.glBindVertexArray(quadVao);
            GL11.glDrawArrays(4, 0, 6);
            effect.unbind();
            GL30.glBindFramebuffer(36008, outputFramebuffer);
            GL30.glBindFramebuffer(36009, maskFramebuffer);
            GL30.glBlitFramebuffer(0, 0, width, height, 0, 0, width, height, 16384, 9728);
            compositeFill();
            return true;
        } catch (RuntimeException e) {
            Oxevy.LOGGER.error("Failed to render entity outline shader; keeping vanilla outline", (Throwable) e);
            return false;
        } finally {
            state.restore();
        }
    }

    private static void compositeFill() {
        ShaderUtil.ShaderProgram copy = getCopyShader();
        if (copy == null || outputTexture <= 0 || quadVao == -1) {
            return;
        }
        RenderTarget mainTarget = Minecraft.getInstance().getMainRenderTarget();
        GpuTexture mainColor = mainTarget == null ? null : mainTarget.getColorTexture();
        if (!(mainColor instanceof GlTexture) || ((GlTexture) mainColor).glId() <= 0) {
            return;
        }
        GlTexture mainGl = (GlTexture) mainColor;
        int compositeFbo = GL30.glGenFramebuffers();
        try {
            GL30.glBindFramebuffer(36009, compositeFbo);
            GL30.glFramebufferTexture2D(36009, 36064, 3553, mainGl.glId(), 0);
            if (GL30.glCheckFramebufferStatus(36009) != 36053) {
                Oxevy.LOGGER.warn("Entity fill composite framebuffer incomplete; skipping fill");
                return;
            }
            GL30.glBindFramebuffer(36008, compositeFbo);
            GL11.glViewport(0, 0, width, height);
            GlStateManager._disableDepthTest();
            GlStateManager._disableCull();
            GlStateManager._depthMask(false);
            GlStateManager._enableBlend();
            GL11.glBlendFunc(770, 771);
            GlStateManager._activeTexture(33984);
            GlStateManager._bindTexture(outputTexture);
            copy.bind();
            copy.setUniform1i("ColorTexture", 0);
            GL30.glBindVertexArray(quadVao);
            GL11.glDrawArrays(4, 0, 6);
            copy.unbind();
        } finally {
            GL30.glDeleteFramebuffers(compositeFbo);
        }
    }

    private static ShaderUtil.ShaderProgram getCopyShader() {
        if (copyShader != null || copyShaderFailed) {
            return copyShader;
        }
        try {
            copyShader = new ShaderUtil.ShaderProgram("#version 330 core\nlayout(location = 0) in vec3 Position;\nout vec2 uv;\nvoid main() { gl_Position = vec4(Position, 1.0); uv = (Position.xy + 1.0) / 2.0; }\n", "#version 330 core\nin vec2 uv;\nout vec4 outColor;\nuniform sampler2D ColorTexture;\nvoid main() { outColor = texture(ColorTexture, uv); }\n", true);
        } catch (RuntimeException e) {
            copyShaderFailed = true;
            Oxevy.LOGGER.error("Failed to compile entity fill copy shader", (Throwable) e);
        }
        return copyShader;
    }

    private static ShaderUtil.ShaderProgram getShader() {
        if (shader != null || shaderLoadFailed) {
            return shader;
        }
        try {
            shader = new ShaderUtil.ShaderProgram("oxevy", "entity/outline");
        } catch (RuntimeException e) {
            shaderLoadFailed = true;
            Oxevy.LOGGER.error("Failed to compile entity outline shader", (Throwable) e);
        }
        return shader;
    }

    private static boolean ensureResources(int requestedWidth, int requestedHeight) {
        if (maskFramebuffer != -1 && outputFramebuffer != -1 && outputTexture != -1 && width == requestedWidth && height == requestedHeight) {
            return true;
        }
        destroyResources();
        width = requestedWidth;
        height = requestedHeight;
        outputTexture = GL11.glGenTextures();
        GlStateManager._activeTexture(33984);
        GlStateManager._bindTexture(outputTexture);
        GL11.glTexImage2D(3553, 0, 32856, width, height, 0, 6408, 5121, (ByteBuffer) null);
        GL11.glTexParameteri(3553, 10241, 9729);
        GL11.glTexParameteri(3553, 10240, 9729);
        GL11.glTexParameteri(3553, 10242, 33071);
        GL11.glTexParameteri(3553, 10243, 33071);
        outputFramebuffer = GL30.glGenFramebuffers();
        GL30.glBindFramebuffer(36160, outputFramebuffer);
        GL30.glFramebufferTexture2D(36160, 36064, 3553, outputTexture, 0);
        maskFramebuffer = GL30.glGenFramebuffers();
        boolean complete = GL30.glCheckFramebufferStatus(36160) == 36053;
        ensureQuad();
        if (!complete) {
            Oxevy.LOGGER.warn("Entity shader output framebuffer is incomplete; keeping vanilla outline");
            destroyResources();
            return false;
        }
        return complete;
    }

    private static void ensureQuad() {
        if (quadVao != -1) {
            return;
        }
        float[] vertices = new float[]{-1.0f, -1.0f, 0.0f, 1.0f, -1.0f, 0.0f, 1.0f, 1.0f, 0.0f, -1.0f, -1.0f, 0.0f, 1.0f, 1.0f, 0.0f, -1.0f, 1.0f, 0.0f};
        int previousVao = GL11.glGetInteger(34229);
        int previousArrayBuffer = GL11.glGetInteger(34964);
        quadVao = GL30.glGenVertexArrays();
        quadVbo = GL15.glGenBuffers();
        GL30.glBindVertexArray(quadVao);
        GL15.glBindBuffer(34962, quadVbo);
        GL15.glBufferData(34962, vertices, 35044);
        GL20.glVertexAttribPointer(0, 3, 5126, false, 0, 0L);
        GL20.glEnableVertexAttribArray(0);
        GL30.glBindVertexArray(previousVao);
        GL15.glBindBuffer(34962, previousArrayBuffer);
    }

    private static void destroyResources() {
        if (maskFramebuffer != -1) {
            GL30.glDeleteFramebuffers(maskFramebuffer);
        }
        if (outputFramebuffer != -1) {
            GL30.glDeleteFramebuffers(outputFramebuffer);
        }
        if (outputTexture != -1) {
            GL11.glDeleteTextures(outputTexture);
        }
        maskFramebuffer = -1;
        outputFramebuffer = -1;
        outputTexture = -1;
        width = -1;
        height = -1;
    }

    static {
        maskFramebuffer = -1;
        outputFramebuffer = -1;
        outputTexture = -1;
        quadVao = -1;
        quadVbo = -1;
        width = -1;
        height = -1;
    }

    private record GlState(int drawFramebuffer, int readFramebuffer, int[] viewport, int program, int vertexArray, int arrayBuffer, int activeTexture, int texture0, boolean depthTest, boolean blend, boolean cull, boolean scissor, boolean depthMask) {
        private static GlState capture() {
            int activeTexture = GL11.glGetInteger(34016);
            GlStateManager._activeTexture(33984);
            int texture0 = GL11.glGetInteger(32873);
            GlStateManager._activeTexture(activeTexture);
            int[] viewport = new int[4];
            GL11.glGetIntegerv(2978, viewport);
            return new GlState(GL11.glGetInteger(36006), GL11.glGetInteger(36010), viewport, GL11.glGetInteger(35725), GL11.glGetInteger(34229), GL11.glGetInteger(34964), activeTexture, texture0, GL11.glIsEnabled(2929), GL11.glIsEnabled(3042), GL11.glIsEnabled(2884), GL11.glIsEnabled(3089), GL11.glGetBoolean(2930));
        }

        private void restore() {
            GL30.glBindFramebuffer(36009, this.drawFramebuffer);
            GL30.glBindFramebuffer(36008, this.readFramebuffer);
            GL11.glViewport(this.viewport[0], this.viewport[1], this.viewport[2], this.viewport[3]);
            GL20.glUseProgram(this.program);
            GL30.glBindVertexArray(this.vertexArray);
            GL15.glBindBuffer(34962, this.arrayBuffer);
            GlStateManager._activeTexture(33984);
            GlStateManager._bindTexture(this.texture0);
            GlStateManager._activeTexture(this.activeTexture);
            if (this.depthTest) {
                GlStateManager._enableDepthTest();
            } else {
                GlStateManager._disableDepthTest();
            }
            if (this.blend) {
                GlStateManager._enableBlend();
            } else {
                GlStateManager._disableBlend();
            }
            if (this.cull) {
                GlStateManager._enableCull();
            } else {
                GlStateManager._disableCull();
            }
            if (this.scissor) {
                GlStateManager._enableScissorTest();
            } else {
                GlStateManager._disableScissorTest();
            }
            GlStateManager._depthMask(this.depthMask);
        }
    }
}
//?} else {
/*
import com.mojang.blaze3d.pipeline.RenderTarget;
import me.alpha432.oxevy.features.modules.render.ShadersModule;

public final class EntityOutlineShaderRenderer {
    private EntityOutlineShaderRenderer() {
    }

    public static boolean render(RenderTarget outlineTarget, ShadersModule settings) {
        return false;
    }
}
*///?}
