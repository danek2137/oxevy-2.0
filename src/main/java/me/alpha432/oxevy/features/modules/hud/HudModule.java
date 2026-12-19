package me.alpha432.oxevy.features.modules.hud;

import me.alpha432.oxevy.event.impl.render.Render2DEvent;
import me.alpha432.oxevy.event.system.Subscribe;
import me.alpha432.oxevy.features.hud.HudRenderable;
import me.alpha432.oxevy.features.modules.Module;
import me.alpha432.oxevy.features.modules.client.ClickGuiModule;
import me.alpha432.oxevy.features.settings.Setting;
import me.alpha432.oxevy.util.ScreenUtil;
import me.alpha432.oxevy.util.render.RenderUtil;
//? if < 26.3 {
import net.minecraft.client.gui.GuiGraphics;
//?}
import net.minecraft.client.gui.screens.ChatScreen;
import org.joml.Vector2f;

public abstract class HudModule extends Module implements HudRenderable {
    // elements re-implemented as OneConfig Huds stop drawing here (set by OxevyHudBridge)
    public static final java.util.Set<String> BRIDGED = java.util.concurrent.ConcurrentHashMap.newKeySet();
    public final Setting<Vector2f> pos = vec2f("Position", 0.1f, 0.1f);
    public final Setting<Boolean> blur = bool("Blur", false);
    public final Setting<Boolean> background = bool("Background", true);
    public final Setting<Boolean> rounded = bool("Rounded", true);
    public final Setting<Float> radius = num("Radius", 4.0f, 0.0f, 10.0f);

    // Pose settings
    public final Setting<Boolean> modifyPose = bool("Modify Pose", false);
    public final Setting<Float> scale = num("Scale", 1.0f, 0.1f, 5.0f);
    public final Setting<Float> rotation = num("Rotation", 0.0f, -360.0f, 360.0f);
    public final Setting<Runnable> resetPose = button("Reset Pose", () -> {
        scale.setValue(1.0f);
        rotation.setValue(0.0f);
    });

    private float width, height;

    // Animation for hover and general state
    protected float hoverAnim = 0.0f;

    public HudModule(String name, String description, float width, float height) {
        super(name, description, Category.HUD);
        this.width = width;
        this.height = height;

        radius.setVisibility(v -> rounded.getValue());
        scale.setVisibility(v -> modifyPose.getValue());
        rotation.setVisibility(v -> modifyPose.getValue());
        resetPose.setVisibility(v -> modifyPose.getValue());
    }

    public float getX() {
        // Clamp X to 1%-99% to prevent modules from rendering off-screen
        float clampedX = Math.max(0.01f, Math.min(0.99f, pos.getValue().x()));
        return mc.getWindow().getGuiScaledWidth() * clampedX;
    }

    public float getY() {
        float heightWithChat = mc.getWindow().getGuiScaledHeight() - 14;
        // Clamp Y to minimum 1% from top to prevent modules from rendering off-screen
        float clampedY = Math.max(pos.getValue().y(), 0.01f);
        float baseY = mc.getWindow().getGuiScaledHeight() * clampedY;
        float combined = baseY + getHeight();

        if (ScreenUtil.current() instanceof ChatScreen) {
            baseY = Math.min(combined, heightWithChat) - getHeight();
        }
        return baseY;
    }

    public abstract void drawContent(Render2DEvent e);

    protected boolean showPanel() {
        return true;
    }

    protected int accentColor() {
        ClickGuiModule clickGui = ClickGuiModule.getInstance();
        if (clickGui != null && clickGui.theme.getValue() == ClickGuiModule.WebTheme.GLASS) {
            return 0xFF00FF66;
        }
        return clickGui != null && clickGui.color.getValue() != null
                ? clickGui.color.getValue().getRGB() : 0xFF0084FF;
    }

    @Subscribe
    public void onRender2DHud(Render2DEvent e) {
        if (BRIDGED.contains(getName())) return;
        if (nullCheck()) return;

        float x = getX();
        float y = getY();
        
        updateAnimations();

        var context = e.getContext();
        
        context.pose().pushMatrix();
        if (modifyPose.getValue()) {
            context.pose().translate(x + getWidth() / 2f, y + getHeight() / 2f);
            context.pose().scale(scale.getValue(), scale.getValue());
            context.pose().translate(-(x + getWidth() / 2f), -(y + getHeight() / 2f));
        }

        if (background.getValue() && showPanel()) {
            RenderUtil.roundRect(context, x - 3, y - 3, getWidth() + 6, getHeight() + 6,
                    rounded.getValue() ? radius.getValue() : 0.0f, 0xD60B0C0F);
        }

        drawContent(e);
        
        context.pose().popMatrix();
    }
    
    protected void updateAnimations() {
        float target = isHovering() ? 1.0f : 0.0f;
        hoverAnim = me.alpha432.oxevy.util.render.AnimationUtil.animate(hoverAnim, target, 0.1f);
    }
    
    public int getMouseX() {
        return (int) (mc.mouseHandler.xpos() / mc.getWindow().getGuiScale());
    }

    public int getMouseY() {
        return (int) (mc.mouseHandler.ypos() / mc.getWindow().getGuiScale());
    }

    public boolean isHovering() {
        float x = getX();
        float y = getY();
        int mouseX = getMouseX();
        int mouseY = getMouseY();

        return mouseX >= x - 2 && mouseX <= x + getWidth() + 2 &&
                mouseY >= y - 2 && mouseY <= y + getHeight() + 2;
    }

    public float getWidth() { return width; }
    public float getHeight() { return height; }
    public void setWidth(float width) { this.width = width; }
    public void setHeight(float height) { this.height = height; }
}