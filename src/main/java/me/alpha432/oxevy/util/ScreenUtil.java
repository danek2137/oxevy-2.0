package me.alpha432.oxevy.util;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;

/** Bridges the 26.3 move of screen state from Minecraft to Minecraft.gui. */
public final class ScreenUtil {
    private ScreenUtil() {
    }

    public static Screen current() {
        //? if >= 26.3 {
        /*return Minecraft.getInstance().gui.screen();
        *///?} else {
        return Minecraft.getInstance().screen;
        //?}
    }

    public static void open(Screen screen) {
        //? if >= 26.3 {
        /*Minecraft.getInstance().gui.setScreen(screen);
        *///?} else {
        Minecraft.getInstance().setScreen(screen);
        //?}
    }

    public static void close() {
        open(null);
    }

    public static boolean isOpen() {
        return current() != null;
    }
}
