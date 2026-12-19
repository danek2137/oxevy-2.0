package com.oxevy.bundle.mixin.client;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.components.CommandSuggestions;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.components.events.GuiEventListener;
import net.minecraft.client.gui.screens.ChatScreen;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Style;
import net.minecraft.util.FormattedCharSequence;
import com.oxevy.bundle.client.emoji.EmojiChatPicker;
import com.oxevy.bundle.client.emoji.EmojiRegistry;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import java.util.Collections;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;


import net.minecraft.client.input.CharacterEvent;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;

//? if >= 26.3 {
/*import net.minecraft.client.gui.GuiGraphicsExtractor;
*///?} else {
import net.minecraft.client.gui.GuiGraphics;
//?}

@Mixin(ChatScreen.class)
public abstract class MixinChatScreen {
    @Shadow protected EditBox input;
    @Shadow private CommandSuggestions commandSuggestions;

    @Unique private static final Pattern OXEVYBUNDLE_TOKEN = Pattern.compile("(?<![A-Za-z0-9_:/.+\\-]):([a-z0-9_+\\-]{2,})$");
    @Unique private static final int OXEVYBUNDLE_MAX = 10;
    @Unique private static final int OXEVYBUNDLE_LINE_H = 12;
    @Unique private static final int OXEVYBUNDLE_CHAT_BACKGROUND = 0x80000000;

    @Unique private final EmojiChatPicker oxevybundle$picker = new EmojiChatPicker();

    @Unique private List<String> oxevybundle$suggestions = Collections.emptyList();
    @Unique private int oxevybundle$selected = 0;
    @Unique private int oxevybundle$tokenStart = -1;
    @Unique private String oxevybundle$token = null;

    @Inject(method = "init", at = @At("TAIL"))
    private void oxevybundle$installEmojiFormatter(CallbackInfo ci) {
        if (input == null) return;
        input.addFormatter((str, offset) -> oxevybundle$formatInput(str));
    }

    @Unique
    private FormattedCharSequence oxevybundle$formatInput(String str) {
        if (EmojiRegistry.enabled()) {
            FormattedCharSequence styled = EmojiRegistry.styleInput(str, Style.EMPTY);
            if (styled != null) return styled;
        }
        return FormattedCharSequence.forward(str, Style.EMPTY);
    }

    @Unique
    private void oxevybundle$refresh() {
        oxevybundle$suggestions = Collections.emptyList();
        oxevybundle$tokenStart = -1;
        if (input == null || !EmojiRegistry.enabled()) {
            oxevybundle$token = null;
            return;
        }
        if (commandSuggestions != null && commandSuggestions.isVisible()) {
            oxevybundle$token = null;
            return;
        }
        String value = input.getValue();
        int cursor = Math.min(input.getCursorPosition(), value.length());
        Matcher m = OXEVYBUNDLE_TOKEN.matcher(value.substring(0, cursor));
        if (!m.find()) {
            oxevybundle$token = null;
            return;
        }
        String prefix = m.group(1);
        List<String> found = EmojiRegistry.completions(prefix, OXEVYBUNDLE_MAX);
        if (found.isEmpty()) {
            oxevybundle$token = null;
            return;
        }
        if (!prefix.equals(oxevybundle$token)) {
            oxevybundle$selected = 0;
            oxevybundle$token = prefix;
        }
        oxevybundle$suggestions = found;
        oxevybundle$tokenStart = m.start();
        if (oxevybundle$selected >= found.size()) oxevybundle$selected = 0;
    }

    @Unique
    private boolean oxevybundle$accept() {
        if (oxevybundle$suggestions.isEmpty() || oxevybundle$tokenStart < 0) return false;
        String alias = oxevybundle$suggestions.get(oxevybundle$selected);
        String value = input.getValue();
        int cursor = Math.min(input.getCursorPosition(), value.length());
        String before = value.substring(0, oxevybundle$tokenStart);
        String after = value.substring(cursor);
        String insert = ":" + alias + ":";
        input.setValue(before + insert + after);
        input.setCursorPosition((before + insert).length());
        oxevybundle$suggestions = Collections.emptyList();
        oxevybundle$tokenStart = -1;
        oxevybundle$token = null;
        return true;
    }

    @Unique
    private boolean oxevybundle$handleKey(int key, boolean shiftDown) {
        if (oxevybundle$picker.handleKey(key, shiftDown, this::oxevybundle$insertEmoji)) return true;
        if (oxevybundle$suggestions.isEmpty()) return false;
        int n = oxevybundle$suggestions.size();
        switch (key) {
            case InputConstants.KEY_UP:
                oxevybundle$selected = (oxevybundle$selected - 1 + n) % n;
                return true;
            case InputConstants.KEY_DOWN:
                oxevybundle$selected = (oxevybundle$selected + 1) % n;
                return true;
            case InputConstants.KEY_TAB:
            case InputConstants.KEY_RETURN:
            case InputConstants.KEY_NUMPADENTER:
                return oxevybundle$accept();
            case InputConstants.KEY_ESCAPE:
                oxevybundle$suggestions = Collections.emptyList();
                oxevybundle$tokenStart = -1;
                oxevybundle$token = null;
                return true;
            default:
                return false;
        }
    }

    @Inject(
        //? if >= 26.3 {
        /*method = "extractRenderState(Lnet/minecraft/client/gui/GuiGraphicsExtractor;IIF)V",
        *///?} else {
        method = "render(Lnet/minecraft/client/gui/GuiGraphics;IIF)V",
        //?}
        at = @At("TAIL")
    )
    private void oxevybundle$renderEmoji(
        //? if >= 26.3 {
        /*GuiGraphicsExtractor graphics,
        *///?} else {
        GuiGraphics graphics,
        //?}
        int mouseX, int mouseY, float delta, CallbackInfo ci
    ) {
        Font font = Minecraft.getInstance().font;
        if (input != null && EmojiRegistry.enabled()) {
            oxevybundle$picker.layout(input.getX(), input.getY(), input.getWidth());
            oxevybundle$picker.render(graphics, font, mouseX, mouseY);
        }
        oxevybundle$refresh();
        if (oxevybundle$suggestions.isEmpty() || oxevybundle$picker.isOpen()) return;
        int x = input.getX();
        int bottom = input.getY() - 2;
        int top = bottom - oxevybundle$suggestions.size() * OXEVYBUNDLE_LINE_H;
        int width = 0;
        for (String a : oxevybundle$suggestions) width = Math.max(width, font.width(EmojiRegistry.suggestionRow(a)));
        width += 6;
        graphics.fill(x, top, x + width, bottom, Minecraft.getInstance().options.getBackgroundColor(OXEVYBUNDLE_CHAT_BACKGROUND));
        for (int i = 0; i < oxevybundle$suggestions.size(); i++) {
            int rowY = top + i * OXEVYBUNDLE_LINE_H;
            if (i == oxevybundle$selected) graphics.fill(x, rowY, x + width, rowY + OXEVYBUNDLE_LINE_H, 0x40FFFFFF);
            int color = i == oxevybundle$selected ? 0xFFFFFF00 : 0xFFAAAAAA;
            //? if >= 26.3 {
            /*graphics.text(font, EmojiRegistry.suggestionRow(oxevybundle$suggestions.get(i)), x + 3, rowY + 2, color);
            *///?} else {
            graphics.drawString(font, EmojiRegistry.suggestionRow(oxevybundle$suggestions.get(i)), x + 3, rowY + 2, color);
            //?}
        }
    }

    public boolean charTyped(CharacterEvent event) {
        if (oxevybundle$picker.charTyped(event.codepoint())) return true;
        GuiEventListener focused = ((Screen) (Object) this).getFocused();
        return focused != null && focused.charTyped(event);
    }

    @WrapMethod(
        method = "keyPressed(Lnet/minecraft/client/input/KeyEvent;)Z"
    )
    private boolean oxevybundle$keyPressed(KeyEvent event, Operation<Boolean> original) {
        return oxevybundle$handleKey(event.key(), event.hasShiftDown()) || original.call(event);
    }

    @Unique
    private boolean oxevybundle$emojiClicked(double mouseX, double mouseY, int button, boolean shiftDown) {
        if (input == null || !EmojiRegistry.enabled()) return false;
        oxevybundle$picker.layout(input.getX(), input.getY(), input.getWidth());
        return oxevybundle$picker.mouseClicked(mouseX, mouseY, button, shiftDown, this::oxevybundle$insertEmoji);
    }

    @Unique
    private boolean oxevybundle$emojiScrolled(double mouseX, double mouseY, double deltaY) {
        if (input == null || !EmojiRegistry.enabled()) return false;
        oxevybundle$picker.layout(input.getX(), input.getY(), input.getWidth());
        return oxevybundle$picker.mouseScrolled(mouseX, mouseY, deltaY);
    }

    @Unique
    private void oxevybundle$insertEmoji(String alias) {
        String value = input.getValue();
        int cursor = Math.min(input.getCursorPosition(), value.length());
        String insert = ":" + alias + ":";
        input.setValue(value.substring(0, cursor) + insert + value.substring(cursor));
        input.setCursorPosition(cursor + insert.length());
    }

    @WrapMethod(
        method = "mouseClicked(Lnet/minecraft/client/input/MouseButtonEvent;Z)Z"
    )
    private boolean oxevybundle$mouseClicked(MouseButtonEvent event, boolean doubleClick, Operation<Boolean> original) {
        if (oxevybundle$emojiClicked(event.x(), event.y(), event.button(), event.hasShiftDown())) return true;
        return original.call(event, doubleClick);
    }

    @WrapMethod(method = "mouseScrolled(DDDD)Z")
    private boolean oxevybundle$mouseScrolled(double mouseX, double mouseY, double deltaX, double deltaY, Operation<Boolean> original) {
        if (oxevybundle$emojiScrolled(mouseX, mouseY, deltaY)) return true;
        return original.call(mouseX, mouseY, deltaX, deltaY);
    }
}
