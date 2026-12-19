package me.alpha432.oxevy.util;

import com.mojang.blaze3d.platform.InputConstants;
import me.alpha432.oxevy.features.settings.Bind;
import net.minecraft.client.Minecraft;
import net.minecraft.client.input.KeyEvent;
//? if < 26.3
import org.lwjgl.glfw.GLFW;

public class KeyboardUtil {
    public static String getKeyName(int key) {
        String str = new Bind(key).toString().toUpperCase();
        str = str.replace("KEY.KEYBOARD", "").replace(".", " ").trim();
        return str;
    }

    public static String getTypedCharacter(int key, boolean shiftDown) {
        if (key >= InputConstants.KEY_A && key <= InputConstants.KEY_Z) {
            char value = (char) ('a' + (key - InputConstants.KEY_A));
            return String.valueOf(shiftDown ? Character.toUpperCase(value) : value);
        }

        if (key >= InputConstants.KEY_0 && key <= InputConstants.KEY_9) {
            if (!shiftDown) {
                return String.valueOf((char) ('0' + (key - InputConstants.KEY_0)));
            }

            return switch (key) {
                case InputConstants.KEY_1 -> "!";
                case InputConstants.KEY_2 -> "@";
                case InputConstants.KEY_3 -> "#";
                case InputConstants.KEY_4 -> "$";
                case InputConstants.KEY_5 -> "%";
                case InputConstants.KEY_6 -> "^";
                case InputConstants.KEY_7 -> "&";
                case InputConstants.KEY_8 -> "*";
                case InputConstants.KEY_9 -> "(";
                case InputConstants.KEY_0 -> ")";
                default -> null;
            };
        }

        return switch (key) {
            case InputConstants.KEY_SPACE -> " ";
            case InputConstants.KEY_APOSTROPHE -> shiftDown ? "\"" : "'";
            case InputConstants.KEY_COMMA -> shiftDown ? "<" : ",";
            case InputConstants.KEY_MINUS -> shiftDown ? "_" : "-";
            case InputConstants.KEY_PERIOD -> shiftDown ? ">" : ".";
            case InputConstants.KEY_SLASH -> shiftDown ? "?" : "/";
            case InputConstants.KEY_SEMICOLON -> shiftDown ? ":" : ";";
            case InputConstants.KEY_EQUALS -> shiftDown ? "+" : "=";
            case InputConstants.KEY_LBRACKET -> shiftDown ? "{" : "[";
            case InputConstants.KEY_BACKSLASH -> shiftDown ? "|" : "\\";
            case InputConstants.KEY_RBRACKET -> shiftDown ? "}" : "]";
            case InputConstants.KEY_GRAVE -> shiftDown ? "~" : "`";
            default -> {
                //? if >= 26.3 {
                /*String name = InputConstants.getKey(new KeyEvent(key, 0, 0)).getName();
                *///?} else {
                String name = GLFW.glfwGetKeyName(key, 0);
                //?}
                if (name == null || name.isBlank()) {
                    yield null;
                }

                yield shiftDown ? name.toUpperCase() : name;
            }
        };
    }

    public static boolean isShiftDown() {
        //? if >= 26.3 {
        /*return InputConstants.isKeyDown(InputConstants.KEY_LSHIFT)
                || InputConstants.isKeyDown(InputConstants.KEY_RSHIFT);
        *///?} else {
        Minecraft mc = Minecraft.getInstance();
        long window = mc.getWindow().handle();
        return GLFW.glfwGetKey(window, GLFW.GLFW_KEY_LEFT_SHIFT) == GLFW.GLFW_PRESS
                || GLFW.glfwGetKey(window, GLFW.GLFW_KEY_RIGHT_SHIFT) == GLFW.GLFW_PRESS;
        //?}
    }

    public static boolean isControlDown() {
        //? if >= 26.3 {
        /*return InputConstants.isKeyDown(InputConstants.KEY_LCONTROL)
                || InputConstants.isKeyDown(InputConstants.KEY_RCONTROL);
        *///?} else {
        Minecraft mc = Minecraft.getInstance();
        long window = mc.getWindow().handle();
        return GLFW.glfwGetKey(window, GLFW.GLFW_KEY_LEFT_CONTROL) == GLFW.GLFW_PRESS
                || GLFW.glfwGetKey(window, GLFW.GLFW_KEY_RIGHT_CONTROL) == GLFW.GLFW_PRESS;
        //?}
    }
}
