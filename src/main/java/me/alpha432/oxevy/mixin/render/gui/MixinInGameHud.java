package me.alpha432.oxevy.mixin.render.gui;

import me.alpha432.oxevy.event.impl.render.Render2DEvent;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
//? if < 26.3
import net.minecraft.client.gui.Gui;
//? if >= 26.3
//import net.minecraft.client.gui.GuiGraphicsExtractor;
//? if >= 26.3
//import net.minecraft.client.gui.Hud;
//? if < 26.3
import net.minecraft.client.gui.GuiGraphics;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import static me.alpha432.oxevy.util.traits.Util.EVENT_BUS;

//? if < 26.3
@Mixin(Gui.class)
//? if >= 26.3
//@Mixin(Hud.class)
public class MixinInGameHud {

    //? if < 26.3 {
    @Inject(method = "render", at = @At("RETURN"))
    public void render(GuiGraphics context, DeltaTracker tickCounter, CallbackInfo ci) {
        if (Minecraft.getInstance().gui.getDebugOverlay().showDebugScreen()) return;

        Render2DEvent event = new Render2DEvent(context, tickCounter.getGameTimeDeltaPartialTick(true));
        EVENT_BUS.post(event);
    }
    //?} else {
    /*
    @Inject(method = "extractRenderState", at = @At("RETURN"))
    public void render(GuiGraphicsExtractor context, DeltaTracker tickCounter, CallbackInfo ci) {
        if (Minecraft.getInstance().getDebugOverlay().showDebugScreen()) return;

        Render2DEvent event = new Render2DEvent(context, tickCounter.getGameTimeDeltaPartialTick(true));
        EVENT_BUS.post(event);
    }
    *///?}

}
