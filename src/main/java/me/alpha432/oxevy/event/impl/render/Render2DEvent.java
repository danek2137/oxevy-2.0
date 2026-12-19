package me.alpha432.oxevy.event.impl.render;

import me.alpha432.oxevy.event.Event;
//? if >= 26.3 {
/*import net.minecraft.client.gui.GuiGraphicsExtractor;
*///?} else {
import net.minecraft.client.gui.GuiGraphics;
//?}

public class Render2DEvent extends Event {
    //? if >= 26.3 {
    /*private final GuiGraphicsExtractor context;
    *///?} else {
    private final GuiGraphics context;
    //?}
    private final float delta;

    //? if >= 26.3 {
    /*public Render2DEvent(GuiGraphicsExtractor context, float delta) {
    *///?} else {
    public Render2DEvent(GuiGraphics context, float delta) {
    //?}
        this.context = context;
        this.delta = delta;
    }

    //? if >= 26.3 {
    /*public GuiGraphicsExtractor getContext() {
    *///?} else {
    public GuiGraphics getContext() {
    //?}
        return context;
    }

    public float getDelta() {
        return delta;
    }
}
