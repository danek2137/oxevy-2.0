package me.alpha432.oxevy.features.gui;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.screens.Screen;

//? if >= 26.3 {
/*import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.platform.InputConstants;
import com.mojang.renderpearl.api.textures.FilterMode;
import com.mojang.renderpearl.api.textures.GpuTextureView;
import net.minecraft.client.gui.GuiGraphicsExtractor;
*///?}
//? if < 26.3 {
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.textures.FilterMode;
import com.mojang.blaze3d.textures.GpuTextureView;
import net.minecraft.client.gui.GuiGraphics;
import org.lwjgl.glfw.GLFW;
//?}

/** Bridges the 26.3 render-state GUI API to the calls the Oxevy screens already make. */
public final class GuiPortCompat {
    private GuiPortCompat() {}

    //? if >= 26.3 {
    /*
    public static final int KEY_ESCAPE = InputConstants.KEY_ESCAPE;
    public static final int KEY_ENTER = InputConstants.KEY_RETURN;
    public static final int KEY_KP_ENTER = InputConstants.KEY_NUMPADENTER;
    public static final int KEY_BACKSPACE = InputConstants.KEY_BACKSPACE;
    public static final int KEY_DELETE = InputConstants.KEY_DELETE;
    public static final int KEY_F12 = InputConstants.KEY_F12;
    public static final int KEY_1 = InputConstants.KEY_1;
    *///?}
    //? if < 26.3 {
    public static final int KEY_ESCAPE = GLFW.GLFW_KEY_ESCAPE;
    public static final int KEY_ENTER = GLFW.GLFW_KEY_ENTER;
    public static final int KEY_KP_ENTER = GLFW.GLFW_KEY_KP_ENTER;
    public static final int KEY_BACKSPACE = GLFW.GLFW_KEY_BACKSPACE;
    public static final int KEY_DELETE = GLFW.GLFW_KEY_DELETE;
    public static final int KEY_F12 = GLFW.GLFW_KEY_F12;
    public static final int KEY_1 = GLFW.GLFW_KEY_1;
    //?}

    //? if >= 26.3 {
    /*
    public static void text(GuiGraphicsExtractor g, Font font, String text, int x, int y, int color) {
        g.text(font, text, x, y, color);
    }

    public static void text(GuiGraphicsExtractor g, Font font, String text, int x, int y, int color, boolean shadow) {
        g.text(font, text, x, y, color, shadow);
    }

    public static void centeredText(GuiGraphicsExtractor g, Font font, String text, int x, int y, int color) {
        g.centeredText(font, text, x, y, color);
    }

    // 26.3's public blit has no colour argument, so emulate the closing fade with a fill.
    public static void blit(GuiGraphicsExtractor g, GpuTextureView view, int x, int y, int w, int h, int color) {
        g.blit(view, RenderSystem.getSamplerCache().getClampToEdge(FilterMode.LINEAR),
                x, y, w, h, 0.0f, 0.0f, 1.0f, 1.0f);
        int alpha = (color >>> 24) & 0xFF;
        if (alpha < 255) g.fill(x, y, x + w, y + h, (255 - alpha) << 24);
    }

    public static void setScreen(Minecraft mc, Screen screen) {
        mc.gui.setScreen(screen);
    }

    public static Screen screen(Minecraft mc) {
        return mc.gui.screen();
    }
    *///?}

    //? if < 26.3 {
    public static void text(GuiGraphics g, Font font, String text, int x, int y, int color) {
        g.drawString(font, text, x, y, color);
    }

    public static void text(GuiGraphics g, Font font, String text, int x, int y, int color, boolean shadow) {
        g.drawString(font, text, x, y, color, shadow);
    }

    public static void centeredText(GuiGraphics g, Font font, String text, int x, int y, int color) {
        g.drawCenteredString(font, text, x, y, color);
    }

    public static void blit(GuiGraphics g, GpuTextureView view, int x, int y, int w, int h, int color) {
        g.guiRenderState.submitGuiElement(new net.minecraft.client.gui.render.state.BlitRenderState(
                net.minecraft.client.renderer.RenderPipelines.GUI_TEXTURED,
                net.minecraft.client.gui.render.TextureSetup.singleTexture(
                        view, RenderSystem.getSamplerCache().getClampToEdge(FilterMode.LINEAR)),
                new org.joml.Matrix3x2f(g.pose()),
                x, y, x + w, y + h,
                0.0f, 0.0f, 1.0f, 1.0f,
                color,
                new net.minecraft.client.gui.navigation.ScreenRectangle(0, 0, w, h)));
    }

    public static void setScreen(Minecraft mc, Screen screen) {
        mc.setScreen(screen);
    }

    public static Screen screen(Minecraft mc) {
        return mc.screen;
    }
    //?}
}
