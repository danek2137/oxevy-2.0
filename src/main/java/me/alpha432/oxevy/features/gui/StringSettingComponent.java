package me.alpha432.oxevy.features.gui;

import me.alpha432.oxevy.features.settings.Setting;
import me.alpha432.oxevy.features.modules.client.ClickGuiModule;
import me.alpha432.oxevy.util.KeyboardUtil;
import me.alpha432.oxevy.util.render.CustomFont;
import me.alpha432.oxevy.util.render.RenderUtil;
import net.minecraft.client.Minecraft;
//? if >= 26.3
//import net.minecraft.client.gui.GuiGraphicsExtractor;
//? if < 26.3
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.input.KeyEvent;

import java.awt.Color;


public class StringSettingComponent extends SettingComponent {
    private static final Minecraft mc = Minecraft.getInstance();
    private boolean listening = false;
    private String buffer;
    
    public StringSettingComponent(Setting<?> setting, int x, int y, int width, int height) {
        super(setting, x, y, width, height);
        this.buffer = setting.getValueAsString();
    }
    
    @Override
    //? if >= 26.3
    //public void render(GuiGraphicsExtractor context, int mouseX, int mouseY, float delta) {
    //? if < 26.3
    public void render(GuiGraphics context, int mouseX, int mouseY, float delta) {
        Color accent = ClickGuiModule.getInstance().color.getValue();
        boolean hovered = isHovered(mouseX, mouseY);
        RenderUtil.rect(context, x, y, x + width, y + height, hovered ? 0xFF1E1E30 : 0xFF1A1A28);
        int textY = y + (height - 8) / 2;
        GuiPortCompat.text(context, CustomFont.font(), setting.getName(), x + 6, textY, 0xFFE6E6E6);

        String baseText = listening ? buffer : setting.getValueAsString();
        String cursor = listening && (System.currentTimeMillis() / 400L) % 2L == 0L ? "_" : "";
        String valueText = baseText + cursor;
        int textColor = listening
                ? new Color(accent.getRed(), accent.getGreen(), accent.getBlue(), 235).getRGB()
                : 0xFFD4D4D8;
        GuiPortCompat.text(context, CustomFont.font(), valueText, x + width - 6 - CustomFont.font().width(valueText), textY, textColor);
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (!isHovered(mouseX, mouseY)) {
            return false;
        }

        if (button == 0) {
            listening = true;
            buffer = String.valueOf(setting.getValue());
        } else if (button == 1) {
            setting.reset();
            buffer = String.valueOf(setting.getValue());
            listening = false;
        }

        return true;
    }

    @Override
    public boolean keyPressed(KeyEvent input) {
        if (!listening) {
            return false;
        }

        int key = input.key();
        if (key == GuiPortCompat.KEY_ESCAPE) {
            listening = false;
            buffer = String.valueOf(setting.getValue());
            return true;
        }
        if (key == GuiPortCompat.KEY_ENTER || key == GuiPortCompat.KEY_KP_ENTER) {
            commit();
            return true;
        }
        if (key == GuiPortCompat.KEY_BACKSPACE) {
            if (!buffer.isEmpty()) {
                buffer = buffer.substring(0, buffer.length() - 1);
            }
            return true;
        }

        String typed = KeyboardUtil.getTypedCharacter(key, KeyboardUtil.isShiftDown());
        if (typed != null && !typed.isEmpty()) {
            buffer += typed;
        }
        return true;
    }

    private void commit() {
        setting.setValue(buffer.isEmpty() ? setting.getDefaultValue() : buffer);
        buffer = String.valueOf(setting.getValue());
        listening = false;
    }

    @Override
    public boolean isCapturingInput() {
        return listening;
    }
}
