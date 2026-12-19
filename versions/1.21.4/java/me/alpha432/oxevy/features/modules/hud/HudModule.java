package me.alpha432.oxevy.features.modules.hud;

import me.alpha432.oxevy.event.impl.render.Render2DEvent;
import me.alpha432.oxevy.event.system.Subscribe;
import me.alpha432.oxevy.features.modules.Module;
import me.alpha432.oxevy.features.settings.Setting;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.ChatScreen;
import org.joml.Vector2f;

public abstract class HudModule extends Module {
    public final Setting<Vector2f> pos = vec2f("Position", 0.1f, 0.1f);
    public final Setting<Boolean> blur = bool("Blur", false);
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
        return mc.getWindow().getGuiScaledWidth() * pos.getValue().x();
    }

    public float getY() {
        float heightWithChat = mc.getWindow().getGuiScaledHeight() - 14;
        float baseY = mc.getWindow().getGuiScaledHeight() * pos.getValue().y();
        float combined = baseY + getHeight();

        if (mc.screen instanceof ChatScreen) {
            baseY = Math.min(combined, heightWithChat) - getHeight();
        }
        return baseY;
    }

    public abstract void drawContent(Render2DEvent e);

    @Subscribe
    public void onRender2DHud(Render2DEvent e) {
        if (nullCheck()) return;

        float x = getX();
        float y = getY();
        
        updateAnimations();

        GuiGraphics context = e.getContext();
        
        context.pose().pushPose();
        if (modifyPose.getValue()) {
            context.pose().translate(x + width / 2f, y + height / 2f,0.0F);
            context.pose().scale(scale.getValue(), scale.getValue(), 1.0F);
            context.pose().translate(-(x + width / 2f), -(y + height / 2f), 0.0F);
        }

        drawContent(e);
        
        context.pose().popPose();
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

        return mouseX >= x - 2 && mouseX <= x + width + 2 &&
                mouseY >= y - 2 && mouseY <= y + height + 2;
    }

    public float getWidth() { return width; }
    public float getHeight() { return height; }
    public void setWidth(float width) { this.width = width; }
    public void setHeight(float height) { this.height = height; }
}