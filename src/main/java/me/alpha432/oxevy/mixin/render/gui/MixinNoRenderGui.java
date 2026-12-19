package me.alpha432.oxevy.mixin.render.gui;

import me.alpha432.oxevy.Oxevy;
import me.alpha432.oxevy.features.modules.render.NoRenderModule;
import net.minecraft.client.DeltaTracker;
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

//? if < 26.3
@Mixin(Gui.class)
//? if >= 26.3
//@Mixin(Hud.class)
public class MixinNoRenderGui {

    //? if < 26.3 {
    @Inject(method = "renderCrosshair", at = @At("HEAD"), cancellable = true)
    private void onRenderCrosshair(GuiGraphics graphics, DeltaTracker delta, CallbackInfo ci) {
        NoRenderModule noRender = Oxevy.moduleManager.getModuleByClass(NoRenderModule.class);
        if (noRender.noCrosshair()) ci.cancel();
    }
    //?} else {
    /*
    @Inject(method = "extractCrosshair", at = @At("HEAD"), cancellable = true)
    private void onRenderCrosshair(GuiGraphicsExtractor graphics, DeltaTracker delta, CallbackInfo ci) {
        NoRenderModule noRender = Oxevy.moduleManager.getModuleByClass(NoRenderModule.class);
        if (noRender.noCrosshair()) ci.cancel();
    }
    *///?}

    //? if < 26.3 {
    @Inject(method = "renderTitle", at = @At("HEAD"), cancellable = true)
    private void onRenderTitle(GuiGraphics graphics, DeltaTracker delta, CallbackInfo ci) {
        NoRenderModule noRender = Oxevy.moduleManager.getModuleByClass(NoRenderModule.class);
        if (noRender.noTitle()) ci.cancel();
    }
    //?} else {
    /*
    @Inject(method = "extractTitle", at = @At("HEAD"), cancellable = true)
    private void onRenderTitle(GuiGraphicsExtractor graphics, DeltaTracker delta, CallbackInfo ci) {
        NoRenderModule noRender = Oxevy.moduleManager.getModuleByClass(NoRenderModule.class);
        if (noRender.noTitle()) ci.cancel();
    }
    *///?}

    //? if < 26.3 {
    @Inject(method = "renderBossOverlay", at = @At("HEAD"), cancellable = true)
    private void onRenderBossOverlay(GuiGraphics graphics, DeltaTracker delta, CallbackInfo ci) {
        NoRenderModule noRender = Oxevy.moduleManager.getModuleByClass(NoRenderModule.class);
        if (noRender.noBossBar()) ci.cancel();
    }
    //?} else {
    /*
    @Inject(method = "extractBossOverlay", at = @At("HEAD"), cancellable = true)
    private void onRenderBossOverlay(GuiGraphicsExtractor graphics, DeltaTracker delta, CallbackInfo ci) {
        NoRenderModule noRender = Oxevy.moduleManager.getModuleByClass(NoRenderModule.class);
        if (noRender.noBossBar()) ci.cancel();
    }
    *///?}

    //? if < 26.3 {
    @Inject(method = "renderScoreboardSidebar", at = @At("HEAD"), cancellable = true)
    private void onRenderScoreboardSidebar(GuiGraphics graphics, DeltaTracker delta, CallbackInfo ci) {
        NoRenderModule noRender = Oxevy.moduleManager.getModuleByClass(NoRenderModule.class);
        if (noRender.noScoreboard()) ci.cancel();
    }
    //?} else {
    /*
    @Inject(method = "extractScoreboardSidebar", at = @At("HEAD"), cancellable = true)
    private void onRenderScoreboardSidebar(GuiGraphicsExtractor graphics, DeltaTracker delta, CallbackInfo ci) {
        NoRenderModule noRender = Oxevy.moduleManager.getModuleByClass(NoRenderModule.class);
        if (noRender.noScoreboard()) ci.cancel();
    }
    *///?}

    //? if < 26.3 {
    @Inject(method = "renderSelectedItemName", at = @At("HEAD"), cancellable = true)
    private void onRenderSelectedItemName(GuiGraphics graphics, CallbackInfo ci) {
        NoRenderModule noRender = Oxevy.moduleManager.getModuleByClass(NoRenderModule.class);
        if (noRender.noHeldItemName()) ci.cancel();
    }
    //?} else {
    /*
    @Inject(method = "extractSelectedItemName", at = @At("HEAD"), cancellable = true)
    private void onRenderSelectedItemName(GuiGraphicsExtractor graphics, CallbackInfo ci) {
        NoRenderModule noRender = Oxevy.moduleManager.getModuleByClass(NoRenderModule.class);
        if (noRender.noHeldItemName()) ci.cancel();
    }
    *///?}

    //? if < 26.3 {
    @Inject(method = "renderEffects", at = @At("HEAD"), cancellable = true)
    private void onRenderEffects(GuiGraphics graphics, DeltaTracker delta, CallbackInfo ci) {
        NoRenderModule noRender = Oxevy.moduleManager.getModuleByClass(NoRenderModule.class);
        if (noRender.noPotionIcons()) ci.cancel();
    }
    //?} else {
    /*
    @Inject(method = "extractEffects", at = @At("HEAD"), cancellable = true)
    private void onRenderEffects(GuiGraphicsExtractor graphics, DeltaTracker delta, CallbackInfo ci) {
        NoRenderModule noRender = Oxevy.moduleManager.getModuleByClass(NoRenderModule.class);
        if (noRender.noPotionIcons()) ci.cancel();
    }
    *///?}

    //? if < 26.3 {
    @Inject(method = "renderVignette", at = @At("HEAD"), cancellable = true)
    private void onRenderVignette(GuiGraphics graphics, net.minecraft.world.entity.Entity entity, CallbackInfo ci) {
        NoRenderModule noRender = Oxevy.moduleManager.getModuleByClass(NoRenderModule.class);
        if (noRender.noVignette()) ci.cancel();
    }
    //?} else {
    /*
    @Inject(method = "extractVignette", at = @At("HEAD"), cancellable = true)
    private void onRenderVignette(GuiGraphicsExtractor graphics, net.minecraft.world.entity.Entity entity, CallbackInfo ci) {
        NoRenderModule noRender = Oxevy.moduleManager.getModuleByClass(NoRenderModule.class);
        if (noRender.noVignette()) ci.cancel();
    }
    *///?}

    //? if < 26.3 {
    @Inject(method = "renderPortalOverlay", at = @At("HEAD"), cancellable = true)
    private void onRenderPortalOverlay(GuiGraphics graphics, float f, CallbackInfo ci) {
        NoRenderModule noRender = Oxevy.moduleManager.getModuleByClass(NoRenderModule.class);
        if (noRender.noPortalOverlay()) ci.cancel();
    }
    //?} else {
    /*
    @Inject(method = "extractPortalOverlay", at = @At("HEAD"), cancellable = true)
    private void onRenderPortalOverlay(GuiGraphicsExtractor graphics, float f, CallbackInfo ci) {
        NoRenderModule noRender = Oxevy.moduleManager.getModuleByClass(NoRenderModule.class);
        if (noRender.noPortalOverlay()) ci.cancel();
    }
    *///?}

    //? if < 26.3 {
    @Inject(method = "renderConfusionOverlay", at = @At("HEAD"), cancellable = true)
    private void onRenderConfusionOverlay(GuiGraphics graphics, float f, CallbackInfo ci) {
        NoRenderModule noRender = Oxevy.moduleManager.getModuleByClass(NoRenderModule.class);
        if (noRender.noNausea()) ci.cancel();
    }
    //?} else {
    /*
    @Inject(method = "extractConfusionOverlay", at = @At("HEAD"), cancellable = true)
    private void onRenderConfusionOverlay(GuiGraphicsExtractor graphics, float f, CallbackInfo ci) {
        NoRenderModule noRender = Oxevy.moduleManager.getModuleByClass(NoRenderModule.class);
        if (noRender.noNausea()) ci.cancel();
    }
    *///?}

    //? if < 26.3 {
    @Inject(method = "renderSpyglassOverlay", at = @At("HEAD"), cancellable = true)
    private void onRenderSpyglassOverlay(GuiGraphics graphics, float f, CallbackInfo ci) {
        NoRenderModule noRender = Oxevy.moduleManager.getModuleByClass(NoRenderModule.class);
        if (noRender.noSpyglassOverlay()) ci.cancel();
    }
    //?} else {
    /*
    @Inject(method = "extractSpyglassOverlay", at = @At("HEAD"), cancellable = true)
    private void onRenderSpyglassOverlay(GuiGraphicsExtractor graphics, float f, CallbackInfo ci) {
        NoRenderModule noRender = Oxevy.moduleManager.getModuleByClass(NoRenderModule.class);
        if (noRender.noSpyglassOverlay()) ci.cancel();
    }
    *///?}

    //? if < 26.3 {
    @Inject(method = "renderTextureOverlay", at = @At("HEAD"), cancellable = true)
    private void onRenderTextureOverlay(GuiGraphics graphics, net.minecraft.resources.Identifier identifier, float f, CallbackInfo ci) {
        NoRenderModule noRender = Oxevy.moduleManager.getModuleByClass(NoRenderModule.class);
        if (noRender.noPumpkinOverlay() || noRender.noPowderedSnowOverlay()) ci.cancel();
    }
    //?} else {
    /*
    @Inject(method = "extractTextureOverlay", at = @At("HEAD"), cancellable = true)
    private void onRenderTextureOverlay(GuiGraphicsExtractor graphics, net.minecraft.resources.Identifier identifier, float f, CallbackInfo ci) {
        NoRenderModule noRender = Oxevy.moduleManager.getModuleByClass(NoRenderModule.class);
        if (noRender.noPumpkinOverlay() || noRender.noPowderedSnowOverlay()) ci.cancel();
    }
    *///?}
}
