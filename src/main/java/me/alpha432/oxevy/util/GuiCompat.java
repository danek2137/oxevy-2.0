package me.alpha432.oxevy.util;

import net.minecraft.client.gui.Font;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
//? if >= 26.3 {
/*import net.minecraft.client.gui.GuiGraphicsExtractor;
*///?} else {
import net.minecraft.client.gui.GuiGraphics;
//?}

/** Bridges 26.3's GuiGraphics replacement and the drawString/renderItem renames. */
public final class GuiCompat {
    private GuiCompat() {
    }

    public static void text(Object g, Font font, String text, int x, int y, int color) {
        //? if >= 26.3 {
        /*((GuiGraphicsExtractor) g).text(font, text, x, y, color);
        *///?} else {
        ((GuiGraphics) g).drawString(font, text, x, y, color);
        //?}
    }

    public static void text(Object g, Font font, String text, int x, int y, int color, boolean shadow) {
        //? if >= 26.3 {
        /*((GuiGraphicsExtractor) g).text(font, text, x, y, color, shadow);
        *///?} else {
        ((GuiGraphics) g).drawString(font, text, x, y, color, shadow);
        //?}
    }

    public static void text(Object g, Font font, Component text, int x, int y, int color, boolean shadow) {
        //? if >= 26.3 {
        /*((GuiGraphicsExtractor) g).text(font, text, x, y, color, shadow);
        *///?} else {
        ((GuiGraphics) g).drawString(font, text, x, y, color, shadow);
        //?}
    }

    public static void item(Object g, ItemStack stack, int x, int y) {
        //? if >= 26.3 {
        /*((GuiGraphicsExtractor) g).item(stack, x, y);
        *///?} else {
        ((GuiGraphics) g).renderItem(stack, x, y);
        //?}
    }
}
