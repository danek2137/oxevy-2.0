package com.oxevy.bundle.mixin.client;

import net.minecraft.client.gui.screens.Screen;
import com.oxevy.bundle.client.gui.MainMenuReplacement;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import com.oxevy.bundle.client.gui.screens.connection.TerrainCard;
import org.spongepowered.asm.mixin.Unique;

import net.minecraft.client.multiplayer.LevelLoadTracker;
import net.minecraft.util.Util;

import net.minecraft.client.gui.screens.LevelLoadingScreen;

//? if >= 26.3 {
/*import net.minecraft.client.gui.GuiGraphicsExtractor;

@Mixin(LevelLoadingScreen.class)
public abstract class MixinLevelLoadingScreen {
    @Shadow private LevelLoadingScreen.Reason reason;

    @Unique
    private TerrainCard.Claim oxevybundle$card;

    @Shadow private LevelLoadTracker loadTracker;

    @Shadow private float smoothedProgress;

    @Shadow private long lastNarration;

    @Inject(method = "<init>", at = @At("RETURN"))
    private void oxevybundle$claimCard(LevelLoadTracker tracker, LevelLoadingScreen.Reason reason, CallbackInfo ci) {
        oxevybundle$card = TerrainCard.claim(reason == LevelLoadingScreen.Reason.OTHER);
    }

    @Inject(
        method = "extractRenderState",
        at = @At("HEAD"),
        cancellable = true
    )
    private void oxevybundle$drawCard(
        GuiGraphicsExtractor graphics,
        int mouseX, int mouseY, float tickDelta, CallbackInfo ci
    ) {
        TerrainCard.Claim card = oxevybundle$card;
        if (card == null || reason != LevelLoadingScreen.Reason.OTHER) return;
        if (TerrainCard.draw(graphics, card, loadTracker.hasProgress() ? smoothedProgress : -1f)) {
            long now = Util.getMillis();
            if (now - lastNarration > 2000L) {
                lastNarration = now;
                ((Screen) (Object) this).triggerImmediateNarration(true);
            }
            ci.cancel();
        }
    }

    @Inject(method = "onClose", at = @At("HEAD"))
    private void oxevybundle$releaseCard(CallbackInfo ci) {
        oxevybundle$card = null;
        TerrainCard.release();
    }

    @Inject(
        method = "extractBackground",
        at = @At("HEAD"),
        cancellable = true
    )
    private void oxevybundle$darkJoinBackground(
        GuiGraphicsExtractor graphics,
        int mouseX, int mouseY, float tickDelta, CallbackInfo ci
    ) {
        if (!MainMenuReplacement.enabled() || reason != LevelLoadingScreen.Reason.OTHER) return;
        Screen self = (Screen) (Object) this;
        graphics.fill(0, 0, self.width, self.height, 0xFF0B1013);
        ci.cancel();
    }
}
*///?} else {
import net.minecraft.client.gui.GuiGraphics;

@Mixin(LevelLoadingScreen.class)
public abstract class MixinLevelLoadingScreen {
    @Shadow private LevelLoadingScreen.Reason reason;

    @Unique
    private TerrainCard.Claim oxevybundle$card;

    @Shadow private LevelLoadTracker loadTracker;

    @Shadow private float smoothedProgress;

    @Shadow private long lastNarration;

    @Inject(method = "<init>", at = @At("RETURN"))
    private void oxevybundle$claimCard(LevelLoadTracker tracker, LevelLoadingScreen.Reason reason, CallbackInfo ci) {
        oxevybundle$card = TerrainCard.claim(reason == LevelLoadingScreen.Reason.OTHER);
    }

    @Inject(
        method = "render",
        at = @At("HEAD"),
        cancellable = true
    )
    private void oxevybundle$drawCard(
        GuiGraphics graphics,
        int mouseX, int mouseY, float tickDelta, CallbackInfo ci
    ) {
        TerrainCard.Claim card = oxevybundle$card;
        if (card == null || reason != LevelLoadingScreen.Reason.OTHER) return;
        if (TerrainCard.draw(graphics, card, loadTracker.hasProgress() ? smoothedProgress : -1f)) {
            long now = Util.getMillis();
            if (now - lastNarration > 2000L) {
                lastNarration = now;
                ((Screen) (Object) this).triggerImmediateNarration(true);
            }
            ci.cancel();
        }
    }

    @Inject(method = "onClose", at = @At("HEAD"))
    private void oxevybundle$releaseCard(CallbackInfo ci) {
        oxevybundle$card = null;
        TerrainCard.release();
    }

    @Inject(
        method = "renderBackground",
        at = @At("HEAD"),
        cancellable = true
    )
    private void oxevybundle$darkJoinBackground(
        GuiGraphics graphics,
        int mouseX, int mouseY, float tickDelta, CallbackInfo ci
    ) {
        if (!MainMenuReplacement.enabled() || reason != LevelLoadingScreen.Reason.OTHER) return;
        Screen self = (Screen) (Object) this;
        graphics.fill(0, 0, self.width, self.height, 0xFF0B1013);
        ci.cancel();
    }
}
//?}
